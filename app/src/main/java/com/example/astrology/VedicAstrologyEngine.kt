package com.example.astrology

import com.example.domain.model.AntardashaPeriod
import com.example.domain.model.ApproximateDriftCheck
import com.example.domain.model.AyanamsaType
import com.example.domain.model.BhavInfo
import com.example.domain.model.BirthDetails
import com.example.domain.model.CalculationSettings
import com.example.domain.model.ComputedChart
import com.example.domain.model.DashaTimeline
import com.example.domain.model.GrahPosition
import com.example.domain.model.HouseConvention
import com.example.domain.model.MahadashaPeriod
import com.example.domain.model.NodeMode
import com.example.domain.model.TimeAccuracy
import com.example.domain.model.UnknownTimeGrahRange
import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.geoVector
import io.github.cosinekitty.astronomy.rotationEqjEqd
import io.github.cosinekitty.astronomy.siderealTime
import io.github.cosinekitty.astronomy.sunPosition
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Deterministic Vedic (sidereal) Jyotish calculation engine backed by Astronomy Engine
 * (VSOP87 planetary theory, IAU precession/nutation, NOVAS/ELP2000-based Moon, and Delta-T).
 * Never uses heuristics or LLMs. Never substitutes noon when birth time is UNKNOWN.
 */
object VedicAstrologyEngine {
    const val ENGINE_NAME = "Astronomy Engine 2.1.19 (VSOP87 / IAU Nutation & Precession)"
    private const val JD_J2000 = 2451545.0
    private const val SECONDS_PER_DAY = 86_400.0
    private val DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE

    fun calculate(
        birthDetails: BirthDetails,
        settings: CalculationSettings,
        calculatedAtUtc: Instant = Instant.now()
    ): ComputedChart {
        val zone = parseZone(birthDetails.timeZoneId)
        val localDate = parseDate(birthDetails.dateOfBirth)
        require(birthDetails.latitude in -90.0..90.0) { "Latitude must be between -90 and +90." }
        require(birthDetails.longitude in -180.0..180.0) { "Longitude must be between -180 and +180." }

        if (birthDetails.timeAccuracy == TimeAccuracy.UNKNOWN) {
            return calculateUnknownTime(birthDetails, settings, localDate, zone, calculatedAtUtc)
        }

        val localTime = parseTime(birthDetails.localTime)
        val zoned = ZonedDateTime.of(localDate, localTime, zone)
        val instant = zoned.toInstant()
        val astroTime = toAstroTime(instant)
        val ayanamsaDeg = computeTrueAyanamsaDegrees(astroTime, settings.ayanamsa)
        val trueOblDeg = trueObliquityDegrees(astroTime)
        val highLat = abs(birthDetails.latitude) >= 66.5

        val lagnaTrop = computeTropicalAscendant(astroTime, birthDetails.latitude, birthDetails.longitude)
        val mcTrop = computeTropicalMc(astroTime, birthDetails.longitude)
        val lagnaSid = VedicConstants.normalize360(lagnaTrop - ayanamsaDeg)
        val mcSid = VedicConstants.normalize360(mcTrop - ayanamsaDeg)

        val rawGrahas = computeAllGrahas(astroTime, ayanamsaDeg, settings.nodeMode)
        val bhavBoundaries = computeBhavBoundaries(lagnaSid, mcSid, settings.houseConvention)
        val lagnaPos = buildPosition(
            id = VedicConstants.LAGNA,
            sidLon = lagnaSid,
            tropLon = lagnaTrop,
            bhav = 1,
            isRetro = false,
            speed = null
        )
        val grahasWithBhav = rawGrahas.map { g ->
            g.copy(bhav = findBhav(g.siderealLongitude, lagnaPos.rashiIndex, bhavBoundaries, settings.houseConvention))
        }
        val bhavs = buildBhavList(lagnaPos.rashiIndex, bhavBoundaries, grahasWithBhav, settings.houseConvention)

        val moon = grahasWithBhav.first { it.id == VedicConstants.CHANDRA }
        val dasha = computeVimshottariDasha(
            moonSiderealLon = moon.siderealLongitude,
            birthInstant = instant,
            zone = zone,
            daysPerYear = settings.dashaYearMode.daysPerYear
        )

        val uncertaintyNotes = mutableListOf<String>()
        var driftCheck: ApproximateDriftCheck? = null

        if (highLat) {
            uncertaintyNotes += "High-latitude birthplace (|lat| >= 66.5°): ascendant calculation near polar circles may be mathematically unstable."
        }
        if (birthDetails.timeAccuracy == TimeAccuracy.APPROXIMATE) {
            val window = birthDetails.uncertaintyMinutes.coerceIn(5, 360)
            driftCheck = checkApproximateDrift(
                centerInstant = instant,
                windowMinutes = window,
                lat = birthDetails.latitude,
                lon = birthDetails.longitude,
                ayanamsa = settings.ayanamsa
            )
            uncertaintyNotes += "Birth time marked Approximate (±${window} min): Lagna, bhav cusps, Moon nakshatra/pada near boundaries, and exact dasha start dates may shift."
            if (driftCheck.lagnaRashiChanges) {
                uncertaintyNotes += "Lagna changes sign within ±${window} min (${driftCheck.lagnaRashiRange})."
            }
            if (driftCheck.moonNakshatraChanges) {
                uncertaintyNotes += "Chandra changes nakshatra within ±${window} min (${driftCheck.moonNakshatraRange}); starting Vimshottari Mahadasha would change."
            }
        }
        if (settings.nodeMode == NodeMode.TRUE) {
            uncertaintyNotes += "Rahu/Ketu use the instantaneous osculating True Node from lunar orbital angular momentum."
        }

        return ComputedChart(
            engineName = ENGINE_NAME,
            calculatedAtUtc = calculatedAtUtc.toString(),
            resolvedUtcInstant = instant.toString(),
            resolvedUtcOffset = zoned.offset.id,
            julianDayUt = astroTime.ut + JD_J2000,
            ayanamsaDegrees = ayanamsaDeg,
            ayanamsaDms = VedicConstants.formatDms(ayanamsaDeg),
            trueObliquityDeg = trueOblDeg,
            timeAccuracy = birthDetails.timeAccuracy,
            lagna = lagnaPos,
            mcSiderealLongitude = mcSid,
            grahas = grahasWithBhav,
            unknownTimeRanges = emptyList(),
            bhavs = bhavs,
            dasha = dasha,
            unknownTimePossibleNakshatras = emptyList(),
            approximateDriftCheck = driftCheck,
            highLatitudeWarning = highLat,
            uncertaintyNotes = uncertaintyNotes
        )
    }

    private fun calculateUnknownTime(
        birthDetails: BirthDetails,
        settings: CalculationSettings,
        localDate: LocalDate,
        zone: ZoneId,
        calculatedAtUtc: Instant
    ): ComputedChart {
        val startZoned = ZonedDateTime.of(localDate, LocalTime.of(0, 0, 0), zone)
        val endZoned = ZonedDateTime.of(localDate, LocalTime.of(23, 59, 59), zone)
        val midZoned = ZonedDateTime.of(localDate, LocalTime.of(12, 0, 0), zone)
        val startTime = toAstroTime(startZoned.toInstant())
        val midTime = toAstroTime(midZoned.toInstant())
        val endTime = toAstroTime(endZoned.toInstant())

        // Sample 00:00, 12:00, 23:59 solely to determine full-day range and boundary crossings;
        // NEVER present noon as a substitute birth chart.
        val ayStart = computeTrueAyanamsaDegrees(startTime, settings.ayanamsa)
        val ayMid = computeTrueAyanamsaDegrees(midTime, settings.ayanamsa)
        val ayEnd = computeTrueAyanamsaDegrees(endTime, settings.ayanamsa)

        val gStart = computeAllGrahas(startTime, ayStart, settings.nodeMode).associateBy { it.id }
        val gEnd = computeAllGrahas(endTime, ayEnd, settings.nodeMode).associateBy { it.id }

        val ranges = VedicConstants.GRAHA_ORDER.map { id ->
            val s = gStart.getValue(id)
            val e = gEnd.getValue(id)
            UnknownTimeGrahRange(
                id = id,
                startSiderealLongitude = s.siderealLongitude,
                endSiderealLongitude = e.siderealLongitude,
                startRashiIndex = s.rashiIndex,
                endRashiIndex = e.rashiIndex,
                startDms = s.dmsInRashi,
                endDms = e.dmsInRashi,
                startNakshatraIndex = s.nakshatraIndex,
                endNakshatraIndex = e.nakshatraIndex,
                rashiChangesDuringDay = s.rashiIndex != e.rashiIndex,
                nakshatraChangesDuringDay = s.nakshatraIndex != e.nakshatraIndex,
                isRetrograde = s.isRetrograde || e.isRetrograde
            )
        }

        // Sample Moon hourly to list all possible nakshatras occurring during the local date.
        val possibleMoonNakshatras = linkedSetOf<Int>()
        for (hour in 0..24) {
            val z = if (hour == 24) endZoned else ZonedDateTime.of(localDate, LocalTime.of(hour, 0), zone)
            val t = toAstroTime(z.toInstant())
            val ay = computeTrueAyanamsaDegrees(t, settings.ayanamsa)
            val moonTrop = eclipticGeoMoon(t).lon
            possibleMoonNakshatras += VedicConstants.nakshatraIndexOf(VedicConstants.normalize360(moonTrop - ay))
        }

        val notes = listOf(
            "Birth time is UNKNOWN. Noon has NOT been substituted.",
            "Lagna (Ascendant), bhav cusps, house placements, and exact Vimshottari Dasha balance/dates cannot be determined without birth time.",
            "Planetary longitudes below show the full local-day span (00:00 to 23:59 ${startZoned.offset.id}). Planets crossing a rashi or nakshatra boundary on this date are flagged."
        )

        return ComputedChart(
            engineName = ENGINE_NAME,
            calculatedAtUtc = calculatedAtUtc.toString(),
            resolvedUtcInstant = "Date span ${startZoned.toInstant()} .. ${endZoned.toInstant()}",
            resolvedUtcOffset = if (startZoned.offset == endZoned.offset) startZoned.offset.id else "${startZoned.offset.id}/${endZoned.offset.id}",
            julianDayUt = null,
            ayanamsaDegrees = ayMid,
            ayanamsaDms = VedicConstants.formatDms(ayMid),
            trueObliquityDeg = null,
            timeAccuracy = TimeAccuracy.UNKNOWN,
            lagna = null,
            mcSiderealLongitude = null,
            grahas = emptyList(),
            unknownTimeRanges = ranges,
            bhavs = emptyList(),
            dasha = null,
            unknownTimePossibleNakshatras = possibleMoonNakshatras.toList(),
            approximateDriftCheck = null,
            highLatitudeWarning = abs(birthDetails.latitude) >= 66.5,
            uncertaintyNotes = notes
        )
    }

    private fun checkApproximateDrift(
        centerInstant: Instant,
        windowMinutes: Int,
        lat: Double,
        lon: Double,
        ayanamsa: AyanamsaType
    ): ApproximateDriftCheck {
        val steps = 4
        val lagnaRashis = linkedSetOf<Int>()
        val moonRashis = linkedSetOf<Int>()
        val moonNaks = linkedSetOf<Int>()
        for (i in -steps..steps) {
            val offsetSec = (i.toDouble() / steps) * windowMinutes * 60.0
            val inst = centerInstant.plusSeconds(offsetSec.toLong())
            val t = toAstroTime(inst)
            val ay = computeTrueAyanamsaDegrees(t, ayanamsa)
            val lSid = VedicConstants.normalize360(computeTropicalAscendant(t, lat, lon) - ay)
            val mSid = VedicConstants.normalize360(eclipticGeoMoon(t).lon - ay)
            lagnaRashis += VedicConstants.rashiIndexOf(lSid)
            moonRashis += VedicConstants.rashiIndexOf(mSid)
            moonNaks += VedicConstants.nakshatraIndexOf(mSid)
        }
        return ApproximateDriftCheck(
            windowMinutes = windowMinutes,
            lagnaRashiChanges = lagnaRashis.size > 1,
            lagnaRashiRange = lagnaRashis.joinToString(" → ") { VedicConstants.rashi(it).sanskrit },
            moonRashiChanges = moonRashis.size > 1,
            moonNakshatraChanges = moonNaks.size > 1,
            moonNakshatraRange = moonNaks.joinToString(" → ") { VedicConstants.nakshatra(it).nameEn }
        )
    }

    /**
     * Converts Instant to Astronomy Engine Time using exact UTC epoch milliseconds.
     */
    fun toAstroTime(instant: Instant): Time {
        val utc = LocalDateTime.ofInstant(instant, ZoneOffset.UTC)
        val sec = utc.second + utc.nano / 1_000_000_000.0
        return Time(utc.year, utc.monthValue, utc.dayOfMonth, utc.hour, utc.minute, sec)
    }

    /**
     * Apparent geocentric tropical ecliptic longitude (true equinox & true ecliptic of date) in degrees.
     * Uses EQJ -> EQD (precession + nutation) followed by rotation around X by true obliquity (tobl).
     */
    fun computeTropicalLongitude(id: String, time: Time, nodeMode: NodeMode): Double {
        return when (id) {
            VedicConstants.SURYA -> VedicConstants.normalize360(sunPosition(time).elon)
            VedicConstants.CHANDRA -> VedicConstants.normalize360(eclipticGeoMoon(time).lon)
            VedicConstants.MANGAL -> planetTrueEclipticLon(Body.Mars, time)
            VedicConstants.BUDH -> planetTrueEclipticLon(Body.Mercury, time)
            VedicConstants.GURU -> planetTrueEclipticLon(Body.Jupiter, time)
            VedicConstants.SHUKRA -> planetTrueEclipticLon(Body.Venus, time)
            VedicConstants.SHANI -> planetTrueEclipticLon(Body.Saturn, time)
            VedicConstants.RAHU -> if (nodeMode == NodeMode.TRUE) computeTrueRahuTropicalLon(time) else computeMeanRahuTropicalLon(time)
            VedicConstants.KETU -> VedicConstants.normalize360(computeTropicalLongitude(VedicConstants.RAHU, time, nodeMode) + 180.0)
            else -> throw IllegalArgumentException("Unknown grah id: $id")
        }
    }

    private fun planetTrueEclipticLon(body: Body, time: Time): Double {
        val eqj = geoVector(body, time, Aberration.Corrected)
        val eqd = rotationEqjEqd(time).rotate(eqj)
        val oblRad = Math.toRadians(trueObliquityDegrees(time))
        // Rotate equatorial of date -> true ecliptic of date around +X by +obliquity
        val xEcl = eqd.x
        val yEcl = eqd.y * cos(oblRad) + eqd.z * sin(oblRad)
        return VedicConstants.normalize360(Math.toDegrees(atan2(yEcl, xEcl)))
    }

    /**
     * Mean ascending lunar node (Meeus Astronomical Algorithms, 2nd ed., Ch. 47, p. 338) plus nutation in longitude.
     */
    fun computeMeanRahuTropicalLon(time: Time): Double {
        val t = time.tt / 36525.0
        val omegaMean = 125.0445479 -
            1934.1362891 * t +
            0.0020754 * t * t +
            (t * t * t) / 467441.0 -
            (t * t * t * t) / 60616000.0
        val dpsiDeg = nutationInLongitudeDegrees(time)
        return VedicConstants.normalize360(omegaMean + dpsiDeg)
    }

    /**
     * Instantaneous osculating ascending lunar node (True Rahu) in the true ecliptic plane of date,
     * derived from the cross product h = r x v of the Moon's geocentric state vector.
     */
    fun computeTrueRahuTropicalLon(time: Time): Double {
        val dtDays = 60.0 / SECONDS_PER_DAY // 60 seconds central difference
        val tMinus = time.addDays(-dtDays)
        val tPlus = time.addDays(dtDays)
        val r = moonTrueEclipticVector(time)
        val rMinus = moonTrueEclipticVector(tMinus)
        val rPlus = moonTrueEclipticVector(tPlus)
        val vx = rPlus.first - rMinus.first
        val vy = rPlus.second - rMinus.second
        val vz = rPlus.third - rMinus.third
        // Orbital angular momentum h = r x v
        val hx = r.second * vz - r.third * vy
        val hy = r.third * vx - r.first * vz
        // Ascending node line n = k x h = (-hy, hx, 0)
        return VedicConstants.normalize360(Math.toDegrees(atan2(hx, -hy)))
    }

    private fun moonTrueEclipticVector(time: Time): Triple<Double, Double, Double> {
        val eqj = geoVector(Body.Moon, time, Aberration.None)
        val eqd = rotationEqjEqd(time).rotate(eqj)
        val oblRad = Math.toRadians(trueObliquityDegrees(time))
        val x = eqd.x
        val y = eqd.y * cos(oblRad) + eqd.z * sin(oblRad)
        val z = -eqd.y * sin(oblRad) + eqd.z * cos(oblRad)
        return Triple(x, y, z)
    }

    /**
     * Nutation in longitude Δψ in degrees using the IAU 1980 / Meeus (Ch. 22)
     * principal nutation series (accurate to ~0.3").
     */
    fun nutationInLongitudeDegrees(time: Time): Double {
        val t = time.tt / 36525.0
        val t2 = t * t
        val t3 = t2 * t
        // Meeus Ch. 22 (degrees -> radians)
        val d = Math.toRadians(297.85036 + 445267.111480 * t - 0.0019142 * t2 + t3 / 189474.0)
        val m = Math.toRadians(357.52772 + 35999.050340 * t - 0.0001603 * t2 - t3 / 300000.0)
        val mp = Math.toRadians(134.96298 + 477198.867398 * t + 0.0086972 * t2 + t3 / 56250.0)
        val f = Math.toRadians(93.27191 + 483202.017538 * t - 0.0036825 * t2 + t3 / 327270.0)
        val omega = Math.toRadians(125.04452 - 1934.136261 * t + 0.0020708 * t2 + t3 / 450000.0)
        val l = Math.toRadians(280.4665 + 36000.7698 * t)
        val lp = Math.toRadians(218.3165 + 481267.8813 * t)

        // Principal Meeus Ch. 22 terms (arcseconds) — accurate to ~0.3"
        val dpsiArcsec = (-17.1996 - 0.01742 * t) * sin(omega) +
            (-1.3187 - 0.00016 * t) * sin(2.0 * l) -
            0.2274 * sin(2.0 * lp) +
            0.2062 * sin(2.0 * omega) +
            (0.1426 - 0.00034 * t) * sin(m) +
            0.0712 * sin(mp) +
            (-0.0517 + 0.00012 * t) * sin(2.0 * l + m) -
            0.0386 * sin(2.0 * lp - omega) -
            0.0301 * sin(2.0 * lp + mp) +
            0.0217 * sin(2.0 * l - m) -
            0.0158 * sin(mp - 2.0 * d) +
            0.0129 * sin(2.0 * f + 2.0 * omega - 2.0 * d - omega) +
            0.0123 * sin(2.0 * lp - mp)
        return dpsiArcsec / 3600.0
    }

    /**
     * True obliquity of the ecliptic ε = ε₀ + Δε in degrees (IAU 1980 / Meeus Ch. 22, accurate to ~0.1").
     */
    fun trueObliquityDegrees(time: Time): Double {
        val t = time.tt / 36525.0
        val t2 = t * t
        val t3 = t2 * t
        val meanOblArcsec = 84381.448 - 46.8150 * t - 0.00059 * t2 + 0.001813 * t3
        val omega = Math.toRadians(125.04452 - 1934.136261 * t + 0.0020708 * t2 + t3 / 450000.0)
        val l = Math.toRadians(280.4665 + 36000.7698 * t)
        val lp = Math.toRadians(218.3165 + 481267.8813 * t)
        val depsArcsec = (9.2025 + 0.00089 * t) * cos(omega) +
            (0.5736 - 0.00031 * t) * cos(2.0 * l) +
            0.0977 * cos(2.0 * lp) -
            0.0895 * cos(2.0 * omega)
        return (meanOblArcsec + depsArcsec) / 3600.0
    }

    /**
     * Mean ayanamsa in degrees at `time` using IAU 2006 general precession polynomial along ecliptic
     * (Capitaine et al., 5028.796195"/cy + 1.1054348"/cy^2 + 0.00007964"/cy^3).
     */
    fun computeMeanAyanamsaDegrees(time: Time, type: AyanamsaType): Double {
        val t = time.tt / 36525.0 // Julian centuries since J2000.0 TT
        val precessionArcsec = 5028.796195 * t + 1.1054348 * t * t + 0.00007964 * t * t * t
        return when (type) {
            AyanamsaType.LAHIRI_CHITRAPAKSHA -> 23.85709233 + precessionArcsec / 3600.0
            AyanamsaType.KP_NEW -> 23.8550 + precessionArcsec / 3600.0 - (6.0 / 60.0)
            AyanamsaType.RAMAN -> {
                // 21° 00' 55" at J1900.0 (t = -1.0) -> 22.4109° at J2000.0 with 50.2388"/yr
                val yearsFrom1900 = (t + 1.0) * 100.0
                (21.0 + 0.0 / 60.0 + 55.0 / 3600.0) + (50.2388475 * yearsFrom1900) / 3600.0
            }
            AyanamsaType.TRUE_CHITRA -> {
                computeSpicaTrueEclipticLon(time) - 180.0 - nutationInLongitudeDegrees(time)
            }
        }
    }

    /**
     * True (apparent) ayanamsa including nutation in longitude Δψ so subtracting from true-of-date
     * tropical longitude cancels nutation cleanly and matches Swiss Ephemeris / JHora true-Chitrapaksha.
     */
    fun computeTrueAyanamsaDegrees(time: Time, type: AyanamsaType): Double {
        return if (type == AyanamsaType.TRUE_CHITRA) {
            VedicConstants.normalize360(computeSpicaTrueEclipticLon(time) - 180.0)
        } else {
            computeMeanAyanamsaDegrees(time, type) + nutationInLongitudeDegrees(time)
        }
    }

    private fun computeSpicaTrueEclipticLon(time: Time): Double {
        // Hipparcos/ICRS J2000.0 coordinates of α Virginis (Spica)
        val years = time.tt / 365.25
        val raDeg = (13.0 + 25.0 / 60.0 + 11.579 / 3600.0) * 15.0 + (-42.35e-3 * years) / (3600.0 * cos(Math.toRadians(-11.16132)))
        val decDeg = -(11.0 + 9.0 / 60.0 + 40.75 / 3600.0) + (-30.67e-3 * years) / 3600.0
        val raRad = Math.toRadians(raDeg)
        val decRad = Math.toRadians(decDeg)
        val eqj = Vector(cos(decRad) * cos(raRad), cos(decRad) * sin(raRad), sin(decRad), time)
        val eqd = rotationEqjEqd(time).rotate(eqj)
        val oblRad = Math.toRadians(trueObliquityDegrees(time))
        val yEcl = eqd.y * cos(oblRad) + eqd.z * sin(oblRad)
        return VedicConstants.normalize360(Math.toDegrees(atan2(yEcl, eqd.x)))
    }

    /**
     * Tropical Ascendant (Lagna) longitude in degrees using Greenwich Apparent Sidereal Time (GAST)
     * and true obliquity ε.
     * Formula: λ = atan2(cos(θ), -(sin(θ)cos(ε) + tan(φ)sin(ε))) where θ = LAST (East positive).
     */
    fun computeTropicalAscendant(time: Time, latitudeDeg: Double, longitudeDeg: Double): Double {
        val gastHours = siderealTime(time)
        val lastDeg = VedicConstants.normalize360(gastHours * 15.0 + longitudeDeg)
        val theta = Math.toRadians(lastDeg)
        val eps = Math.toRadians(trueObliquityDegrees(time))
        val phi = Math.toRadians(latitudeDeg.coerceIn(-89.9, 89.9))
        val y = cos(theta)
        val x = -(sin(theta) * cos(eps) + tan(phi) * sin(eps))
        return VedicConstants.normalize360(Math.toDegrees(atan2(y, x)))
    }

    /**
     * Tropical Midheaven (MC / Dashama Madhya) longitude in degrees.
     */
    fun computeTropicalMc(time: Time, longitudeDeg: Double): Double {
        val gastHours = siderealTime(time)
        val lastDeg = VedicConstants.normalize360(gastHours * 15.0 + longitudeDeg)
        val theta = Math.toRadians(lastDeg)
        val eps = Math.toRadians(trueObliquityDegrees(time))
        return VedicConstants.normalize360(Math.toDegrees(atan2(sin(theta), cos(theta) * cos(eps))))
    }

    private fun computeAllGrahas(time: Time, ayanamsaDeg: Double, nodeMode: NodeMode): List<GrahPosition> {
        val dtDays = 1.0 / 24.0 // 1 hour central difference for instantaneous daily speed
        val tMinus = time.addDays(-dtDays)
        val tPlus = time.addDays(dtDays)
        return VedicConstants.GRAHA_ORDER.map { id ->
            val trop = computeTropicalLongitude(id, time, nodeMode)
            val sid = VedicConstants.normalize360(trop - ayanamsaDeg)
            val speed = when (id) {
                VedicConstants.SURYA, VedicConstants.CHANDRA -> {
                    angularDeltaDeg(
                        computeTropicalLongitude(id, tMinus, nodeMode),
                        computeTropicalLongitude(id, tPlus, nodeMode)
                    ) / (2.0 * dtDays)
                }
                else -> {
                    angularDeltaDeg(
                        computeTropicalLongitude(id, tMinus, nodeMode),
                        computeTropicalLongitude(id, tPlus, nodeMode)
                    ) / (2.0 * dtDays)
                }
            }
            buildPosition(
                id = id,
                sidLon = sid,
                tropLon = trop,
                bhav = null,
                isRetro = speed < 0.0,
                speed = speed
            )
        }
    }

    private fun buildPosition(
        id: String,
        sidLon: Double,
        tropLon: Double,
        bhav: Int?,
        isRetro: Boolean,
        speed: Double?
    ): GrahPosition {
        val rashiIdx = VedicConstants.rashiIndexOf(sidLon)
        val degInRashi = VedicConstants.normalize360(sidLon) - rashiIdx * 30.0
        return GrahPosition(
            id = id,
            siderealLongitude = sidLon,
            tropicalLongitude = tropLon,
            rashiIndex = rashiIdx,
            degreeInRashi = degInRashi,
            dmsInRashi = VedicConstants.formatDms(degInRashi),
            bhav = bhav,
            nakshatraIndex = VedicConstants.nakshatraIndexOf(sidLon),
            pada = VedicConstants.padaOf(sidLon),
            isRetrograde = isRetro,
            speedDegPerDay = speed
        )
    }

    private data class BhavSpan(val start: Double, val mid: Double, val end: Double)

    private fun computeBhavBoundaries(
        lagnaSid: Double,
        mcSid: Double,
        convention: HouseConvention
    ): List<BhavSpan> {
        return when (convention) {
            HouseConvention.WHOLE_SIGN -> {
                val lagnaRashi = VedicConstants.rashiIndexOf(lagnaSid)
                (0..11).map { i ->
                    val start = ((lagnaRashi + i) % 12) * 30.0
                    BhavSpan(start, VedicConstants.normalize360(start + 15.0), VedicConstants.normalize360(start + 30.0))
                }
            }
            HouseConvention.EQUAL_HOUSE -> {
                (0..11).map { i ->
                    val start = VedicConstants.normalize360(lagnaSid + i * 30.0)
                    BhavSpan(start, VedicConstants.normalize360(start + 15.0), VedicConstants.normalize360(start + 30.0))
                }
            }
            HouseConvention.SRIPATI -> {
                val asc = lagnaSid
                val desc = VedicConstants.normalize360(asc + 180.0)
                val mc = mcSid
                val ic = VedicConstants.normalize360(mc + 180.0)
                val arcAscIc = positiveArc(asc, ic)
                val arcIcDesc = positiveArc(ic, desc)
                val arcDescMc = positiveArc(desc, mc)
                val arcMcAsc = positiveArc(mc, asc)
                // Bhava madhyas (1..12)
                val mids = listOf(
                    asc,
                    VedicConstants.normalize360(asc + arcAscIc / 3.0),
                    VedicConstants.normalize360(asc + 2.0 * arcAscIc / 3.0),
                    ic,
                    VedicConstants.normalize360(ic + arcIcDesc / 3.0),
                    VedicConstants.normalize360(ic + 2.0 * arcIcDesc / 3.0),
                    desc,
                    VedicConstants.normalize360(desc + arcDescMc / 3.0),
                    VedicConstants.normalize360(desc + 2.0 * arcDescMc / 3.0),
                    mc,
                    VedicConstants.normalize360(mc + arcMcAsc / 3.0),
                    VedicConstants.normalize360(mc + 2.0 * arcMcAsc / 3.0)
                )
                // Bhava sandhis = midpoints between consecutive madhyas
                val starts = (0..11).map { i ->
                    val prev = mids[(i + 11) % 12]
                    val curr = mids[i]
                    VedicConstants.normalize360(prev + positiveArc(prev, curr) / 2.0)
                }
                (0..11).map { i ->
                    BhavSpan(starts[i], mids[i], starts[(i + 1) % 12])
                }
            }
        }
    }

    private fun findBhav(
        sidLon: Double,
        lagnaRashiIndex: Int,
        spans: List<BhavSpan>,
        convention: HouseConvention
    ): Int {
        if (convention == HouseConvention.WHOLE_SIGN) {
            val r = VedicConstants.rashiIndexOf(sidLon)
            return ((r - lagnaRashiIndex + 12) % 12) + 1
        }
        val lon = VedicConstants.normalize360(sidLon)
        for (i in spans.indices) {
            val s = spans[i]
            val spanLen = positiveArc(s.start, s.end)
            val dist = positiveArc(s.start, lon)
            if (dist < spanLen) return i + 1
        }
        return 1
    }

    private fun buildBhavList(
        lagnaRashiIndex: Int,
        spans: List<BhavSpan>,
        grahas: List<GrahPosition>,
        convention: HouseConvention
    ): List<BhavInfo> {
        return (0..11).map { i ->
            val bhavNum = i + 1
            val span = spans[i]
            val rashiIdx = when (convention) {
                HouseConvention.WHOLE_SIGN -> (lagnaRashiIndex + i) % 12
                else -> VedicConstants.rashiIndexOf(span.mid)
            }
            val rashi = VedicConstants.rashi(rashiIdx)
            val occupants = grahas.filter { it.bhav == bhavNum }.map { it.id }
            BhavInfo(
                bhavNumber = bhavNum,
                rashiIndex = rashiIdx,
                cuspStartDeg = span.start,
                cuspMidDeg = span.mid,
                cuspEndDeg = span.end,
                lordId = rashi.lordId,
                occupantIds = occupants
            )
        }
    }

    /**
     * Exact Vimshottari Mahadasha and Antardasha timeline from Moon's sidereal longitude.
     * For the opening (balance) Mahadasha, Antardashas are anchored at the theoretical start
     * (before birth) and those ending prior to birth are flagged, matching JHora / Drik Panchang.
     */
    fun computeVimshottariDasha(
        moonSiderealLon: Double,
        birthInstant: Instant,
        zone: ZoneId,
        daysPerYear: Double
    ): DashaTimeline {
        val lon = VedicConstants.normalize360(moonSiderealLon)
        val nakIdx = VedicConstants.nakshatraIndexOf(lon)
        val offsetInNak = lon - nakIdx * VedicConstants.NAKSHATRA_SPAN_DEG
        val elapsedFraction = (offsetInNak / VedicConstants.NAKSHATRA_SPAN_DEG).coerceIn(0.0, 1.0)
        val remainingFraction = 1.0 - elapsedFraction

        val cycle = VedicConstants.VIMSHOTTARI_CYCLE
        val startCycleIdx = nakIdx % cycle.size
        val startLord = cycle[startCycleIdx]
        val balanceYears = remainingFraction * startLord.years
        val birthDateStr = LocalDateTime.ofInstant(birthInstant, zone).toLocalDate().format(DATE_FMT)

        val theoreticalStartSec = -(elapsedFraction * startLord.years * daysPerYear * SECONDS_PER_DAY)
        var cursorSec = theoreticalStartSec
        val mahadashas = mutableListOf<MahadashaPeriod>()

        for (step in 0 until cycle.size) {
            val mdLord = cycle[(startCycleIdx + step) % cycle.size]
            val mdDurationSec = mdLord.years * daysPerYear * SECONDS_PER_DAY
            val mdStartSec = cursorSec
            val mdEndSec = cursorSec + mdDurationSec

            var adCursorSec = mdStartSec
            val antardashas = mutableListOf<AntardashaPeriod>()
            val mdIdxInCycle = (startCycleIdx + step) % cycle.size
            for (adStep in 0 until cycle.size) {
                val adLord = cycle[(mdIdxInCycle + adStep) % cycle.size]
                val adDurationSec = (mdLord.years.toDouble() * adLord.years.toDouble() / 120.0) *
                    daysPerYear * SECONDS_PER_DAY
                val adStartSec = adCursorSec
                val adEndSec = adCursorSec + adDurationSec
                val endedBeforeBirth = adEndSec <= 0.0
                val startsAtBirth = adStartSec < 0.0 && adEndSec > 0.0
                antardashas += AntardashaPeriod(
                    lordId = adLord.lordId,
                    startDate = if (startsAtBirth) birthDateStr else formatOffsetDate(birthInstant, adStartSec, zone),
                    endDate = formatOffsetDate(birthInstant, adEndSec, zone),
                    endedBeforeBirth = endedBeforeBirth,
                    startsAtBirth = startsAtBirth
                )
                adCursorSec = adEndSec
            }

            mahadashas += MahadashaPeriod(
                lordId = mdLord.lordId,
                startDate = if (step == 0) birthDateStr else formatOffsetDate(birthInstant, mdStartSec, zone),
                endDate = formatOffsetDate(birthInstant, mdEndSec, zone),
                years = mdLord.years,
                antardashas = antardashas
            )
            cursorSec = mdEndSec
        }

        val balanceSummary = "${VedicConstants.grah(startLord.lordId).sanskrit} balance: ${VedicConstants.formatBalanceYears(balanceYears)}"
        return DashaTimeline(
            startingNakshatraIndex = nakIdx,
            startingLordId = startLord.lordId,
            balanceRemainingFraction = remainingFraction,
            balanceSummary = balanceSummary,
            mahadashas = mahadashas
        )
    }

    fun findActiveDasha(timeline: DashaTimeline?, onDate: LocalDate = LocalDate.now()): Pair<MahadashaPeriod, AntardashaPeriod?>? {
        if (timeline == null) return null
        val iso = onDate.format(DATE_FMT)
        val md = timeline.mahadashas.firstOrNull { iso >= it.startDate && iso < it.endDate } ?: return null
        val ad = md.antardashas.firstOrNull { !it.endedBeforeBirth && iso >= it.startDate && iso < it.endDate }
        return md to ad
    }

    private fun formatOffsetDate(base: Instant, offsetSeconds: Double, zone: ZoneId): String {
        val inst = base.plusSeconds(kotlin.math.round(offsetSeconds).toLong())
        return LocalDateTime.ofInstant(inst, zone).toLocalDate().format(DATE_FMT)
    }

    private fun angularDeltaDeg(fromDeg: Double, toDeg: Double): Double {
        var d = (toDeg - fromDeg) % 360.0
        if (d > 180.0) d -= 360.0
        if (d < -180.0) d += 360.0
        return d
    }

    private fun positiveArc(fromDeg: Double, toDeg: Double): Double {
        val d = (toDeg - fromDeg) % 360.0
        return if (d < 0.0) d + 360.0 else d
    }

    fun parseDate(value: String): LocalDate = try {
        LocalDate.parse(value.trim(), DATE_FMT)
    } catch (_: DateTimeParseException) {
        throw IllegalArgumentException("Enter date as YYYY-MM-DD (e.g. 1989-07-14).")
    }

    fun parseTime(value: String): LocalTime {
        val trimmed = value.trim()
        require(trimmed.isNotEmpty()) { "Enter local birth time as HH:MM or HH:MM:SS, or mark time as Unknown." }
        return try {
            when (trimmed.count { it == ':' }) {
                1 -> LocalTime.parse(trimmed, DateTimeFormatter.ofPattern("H:mm"))
                2 -> LocalTime.parse(trimmed, DateTimeFormatter.ofPattern("H:mm:ss"))
                else -> LocalTime.parse(trimmed)
            }
        } catch (_: DateTimeParseException) {
            throw IllegalArgumentException("Enter local birth time in 24-hour format HH:MM or HH:MM:SS (e.g. 06:42 or 18:15:30).")
        }
    }

    fun parseZone(zoneId: String): ZoneId = try {
        ZoneId.of(zoneId.trim())
    } catch (_: Exception) {
        throw IllegalArgumentException("Invalid IANA time zone ID (e.g. Asia/Kolkata, Europe/London).")
    }

    fun previewUtcOffset(dateStr: String, timeStr: String, zoneId: String): String? {
        return runCatching {
            val d = parseDate(dateStr)
            val z = parseZone(zoneId)
            fun fmt(zdt: ZonedDateTime): String =
                "UTC${if (zdt.offset.id == "Z") "+00:00" else zdt.offset.id}"
            if (timeStr.isBlank()) {
                val zStart = ZonedDateTime.of(d, LocalTime.MIDNIGHT, z)
                val zEnd = ZonedDateTime.of(d, LocalTime.of(23, 59, 59), z)
                return@runCatching if (zStart.offset == zEnd.offset) {
                    val dst = if (z.rules.isDaylightSavings(zStart.toInstant())) " (DST active)" else ""
                    "${fmt(zStart)}$dst"
                } else {
                    "${fmt(zStart)} / ${fmt(zEnd)} (DST transition date)"
                }
            }
            val zdt = ZonedDateTime.of(d, parseTime(timeStr), z)
            val dst = if (z.rules.isDaylightSavings(zdt.toInstant())) " (DST active)" else ""
            "${fmt(zdt)}$dst"
        }.getOrNull()
    }
}
