package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astrology.VedicConstants
import com.example.domain.model.ComputedChart
import com.example.domain.model.TimeAccuracy
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.bi
import com.example.ui.theme.LocalDeskColors
import com.example.ui.theme.MonoDataFamily

private data class HouseAnchor(
    val rx: Float,
    val ry: Float,
    val px: Float,
    val py: Float,
    val maxPerLine: Int
)

private val HOUSE_ANCHORS = listOf(
    HouseAnchor(0.50f, 0.41f, 0.50f, 0.23f, 3), // 1 Top diamond
    HouseAnchor(0.25f, 0.20f, 0.25f, 0.09f, 3), // 2 Top-left
    HouseAnchor(0.20f, 0.25f, 0.09f, 0.25f, 1), // 3 Upper-left side
    HouseAnchor(0.41f, 0.50f, 0.23f, 0.50f, 3), // 4 Left diamond
    HouseAnchor(0.20f, 0.75f, 0.09f, 0.75f, 1), // 5 Lower-left side
    HouseAnchor(0.25f, 0.80f, 0.25f, 0.90f, 3), // 6 Bottom-left
    HouseAnchor(0.50f, 0.59f, 0.50f, 0.77f, 3), // 7 Bottom diamond
    HouseAnchor(0.75f, 0.80f, 0.75f, 0.90f, 3), // 8 Bottom-right
    HouseAnchor(0.80f, 0.75f, 0.91f, 0.75f, 1), // 9 Lower-right side
    HouseAnchor(0.59f, 0.50f, 0.77f, 0.50f, 3), // 10 Right diamond
    HouseAnchor(0.80f, 0.25f, 0.91f, 0.25f, 1), // 11 Upper-right side
    HouseAnchor(0.75f, 0.20f, 0.75f, 0.09f, 3)  // 12 Top-right
)

/**
 * Traditional North Indian diamond D1 / Lagna chart.
 * Houses run anti-clockwise starting from House 1 (top center diamond):
 * 1: top diamond, 2: top-left upper triangle, 3: top-left side triangle,
 * 4: left diamond, 5: bottom-left side triangle, 6: bottom-left lower triangle,
 * 7: bottom diamond, 8: bottom-right lower triangle, 9: bottom-right side triangle,
 * 10: right diamond, 11: top-right side triangle, 12: top-right upper triangle.
 *
 * Uses DrawScope size exclusively for responsive scaling without flickering.
 * When birth time is UNKNOWN, never displays a synthetic noon Lagna.
 */
@Composable
fun NorthIndianChart(
    chart: ComputedChart,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val desk = LocalDeskColors.current

    if (chart.timeAccuracy == TimeAccuracy.UNKNOWN || chart.lagna == null) {
        Surface(
            modifier = modifier.fillMaxWidth().aspectRatio(1.15f),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, desk.hairline),
            shape = MaterialTheme.shapes.small
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CalculatedBadge(bi(lang, "LAGNA UNDETERMINED", "लग्न अनिर्धारित"))
                Text(
                    text = bi(
                        lang,
                        "Birth time is marked Unknown.\nNoon has not been substituted.\nSee the daily planetary range table below.",
                        "जन्म समय 'अज्ञात' है।\nदोपहर का समय स्वतः नहीं लिया गया है।\nकृपया नीचे दैनिक ग्रह स्थिति सीमा तालिका देखें।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
        return
    }

    val lagnaRashiIdx = chart.lagna.rashiIndex
    val textMeasurer = rememberTextMeasurer()

    // Group D1 grahas by Whole Sign house relative to Lagna rashi (North Indian D1 Rashi layout)
    val planetsByHouse = remember(chart, lang) {
        val map = (1..12).associateWith { mutableListOf<String>() }
        chart.grahas.forEach { g ->
            val house = ((g.rashiIndex - lagnaRashiIdx + 12) % 12) + 1
            val meta = VedicConstants.grah(g.id)
            val retroSuffix = if (g.isRetrograde) {
                if (lang == AppLanguage.HI) "(व)" else "(R)"
            } else ""
            map.getValue(house).add("${meta.chartAbbr(lang)}$retroSuffix")
        }
        map
    }

    val borderColor = cs.secondary.copy(alpha = 0.75f)
    val lineColor = cs.secondary.copy(alpha = 0.45f)
    val lagnaFill = cs.secondaryContainer.copy(alpha = 0.55f)
    val bgFill = cs.surfaceContainerLowest
    val rashiNumColor = cs.secondary
    val planetColor = cs.onSurface
    val lagnaTagColor = cs.onSecondaryContainer

    val rashiStyle = remember(compact, rashiNumColor) {
        TextStyle(
            fontFamily = MonoDataFamily,
            fontSize = if (compact) 11.sp else 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = rashiNumColor
        )
    }
    val planetStyle = remember(compact, planetColor) {
        TextStyle(
            fontFamily = MonoDataFamily,
            fontSize = if (compact) 11.sp else 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = planetColor,
            lineHeight = if (compact) 13.sp else 15.sp,
            textAlign = TextAlign.Center
        )
    }
    val lagnaPlanetStyle = remember(planetStyle, lagnaTagColor) {
        planetStyle.copy(color = lagnaTagColor, fontWeight = FontWeight.SemiBold)
    }

    val measuredHouses = remember(planetsByHouse, lagnaRashiIdx, lang, rashiStyle, planetStyle, lagnaPlanetStyle, textMeasurer) {
        HOUSE_ANCHORS.mapIndexed { idx, anchor ->
            val houseNum = idx + 1
            val rashiNum = ((lagnaRashiIdx + idx) % 12) + 1
            val rLayout = textMeasurer.measure(rashiNum.toString(), style = rashiStyle)
            val items = buildList {
                if (houseNum == 1) add(if (lang == AppLanguage.HI) "लग्न" else "Asc")
                addAll(planetsByHouse.getValue(houseNum))
            }
            val pLayout = if (items.isNotEmpty()) {
                val lines = items.chunked(anchor.maxPerLine).joinToString("\n") { it.joinToString(" ") }
                textMeasurer.measure(lines, style = if (houseNum == 1) lagnaPlanetStyle else planetStyle)
            } else null
            rLayout to pLayout
        }
    }

    val lagnaPath = remember { Path() }
    val diamondPath = remember { Path() }
    val desc = remember(lagnaRashiIdx) {
        "North Indian D1 Lagna chart, Lagna ${VedicConstants.rashi(lagnaRashiIdx).sanskrit}"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = desc }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val pad = 2.dp.toPx()
            val left = pad
            val top = pad
            val right = w - pad
            val bottom = h - pad
            val midX = w / 2f
            val midY = h / 2f
            val innerW = right - left
            val innerH = bottom - top
            if (innerW <= 8f || innerH <= 8f) return@Canvas

            // Paper fill
            drawRect(color = bgFill, topLeft = Offset(left, top), size = androidx.compose.ui.geometry.Size(innerW, innerH))

            // Subtle highlight on House 1 (Lagna) top diamond
            lagnaPath.reset()
            lagnaPath.moveTo(midX, top)
            lagnaPath.lineTo(midX + innerW * 0.25f, top + innerH * 0.25f)
            lagnaPath.lineTo(midX, midY)
            lagnaPath.lineTo(midX - innerW * 0.25f, top + innerH * 0.25f)
            lagnaPath.close()
            drawPath(lagnaPath, color = lagnaFill)

            // Outer frame
            drawRect(
                color = borderColor,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(innerW, innerH),
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Diagonals
            val strokeW = 1.1.dp.toPx()
            drawLine(lineColor, Offset(left, top), Offset(right, bottom), strokeW)
            drawLine(lineColor, Offset(right, top), Offset(left, bottom), strokeW)

            // Inscribed diamond
            diamondPath.reset()
            diamondPath.moveTo(midX, top)
            diamondPath.lineTo(right, midY)
            diamondPath.lineTo(midX, bottom)
            diamondPath.lineTo(left, midY)
            diamondPath.close()
            drawPath(diamondPath, color = lineColor, style = Stroke(width = strokeW))

            for (idx in HOUSE_ANCHORS.indices) {
                val anchor = HOUSE_ANCHORS[idx]
                val (rLayout, pLayout) = measuredHouses[idx]
                val rX = left + innerW * anchor.rx - rLayout.size.width / 2f
                val rY = top + innerH * anchor.ry - rLayout.size.height / 2f
                drawText(rLayout, topLeft = Offset(rX, rY))

                if (pLayout != null) {
                    val maxPX = maxOf(left + 2f, right - pLayout.size.width - 2f)
                    val maxPY = maxOf(top + 2f, bottom - pLayout.size.height - 2f)
                    val pX = (left + innerW * anchor.px - pLayout.size.width / 2f).coerceIn(left + 2f, maxPX)
                    val pY = (top + innerH * anchor.py - pLayout.size.height / 2f).coerceIn(top + 2f, maxPY)
                    drawText(pLayout, topLeft = Offset(pX, pY))
                }
            }
        }
    }
}
