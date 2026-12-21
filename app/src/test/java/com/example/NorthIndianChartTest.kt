package com.example

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.astrology.VedicAstrologyEngine
import com.example.domain.model.BirthDetails
import com.example.domain.model.CalculationSettings
import com.example.domain.model.TimeAccuracy
import com.example.ui.components.NorthIndianChart
import com.example.ui.theme.CaseDeskTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class NorthIndianChartTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersSafelyAtZeroAndNarrowSizes() {
        val chart = VedicAstrologyEngine.calculate(
            BirthDetails(
                dateOfBirth = "1990-05-15",
                localTime = "06:42:00",
                timeAccuracy = TimeAccuracy.EXACT,
                locationName = "New Delhi, India",
                latitude = 28.6139,
                longitude = 77.2090,
                timeZoneId = "Asia/Kolkata",
                locationConfirmed = true
            ),
            CalculationSettings()
        )
        composeRule.setContent {
            CaseDeskTheme {
                NorthIndianChart(chart = chart, modifier = Modifier.size(0.dp), compact = true)
                NorthIndianChart(chart = chart, modifier = Modifier.size(16.dp), compact = true)
                NorthIndianChart(chart = chart, modifier = Modifier.size(64.dp), compact = true)
                NorthIndianChart(chart = chart, modifier = Modifier.size(280.dp), compact = false)
            }
        }
        composeRule.waitForIdle()
    }
}
