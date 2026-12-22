package com.example

import com.example.data.BecomeCatalogs
import com.example.data.LocalPrefsState
import com.example.data.computeSensorStepsToday
import com.example.data.currentMonthKey
import com.example.data.dateKeyForOffsetDays
import com.example.data.todayDateKey
import com.example.notifications.BecomeNotificationHelper
import com.example.ui.components.calendarCategoryColor
import com.example.ui.components.formatMoney
import com.example.ui.theme.CategoryFamily
import com.example.ui.theme.CategoryFitness
import com.example.ui.theme.CategoryGeneral
import com.example.ui.theme.CategoryGoals
import com.example.ui.theme.CategorySpirit
import com.example.ui.theme.CategoryStudy
import com.example.ui.theme.CategoryWellness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BecomeUnitTest {

    @Test
    fun dateKeys_matchExpectedFormat() {
        assertTrue(todayDateKey().matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        assertTrue(currentMonthKey().matches(Regex("\\d{4}-\\d{2}")))
        assertTrue(dateKeyForOffsetDays(-7).matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        assertEquals(todayDateKey(), dateKeyForOffsetDays(0))
    }

    @Test
    fun formatMoney_formatsKesIntegersAndDecimals() {
        assertEquals("KES 85,000", formatMoney(85000.0, "KES"))
        assertEquals("KES 1,250.5", formatMoney(1250.5, "KES"))
        assertEquals("USD 0", formatMoney(0.0, "USD"))
    }

    @Test
    fun calendarCategoryColor_mapsAllKnownCategories() {
        assertEquals(CategoryGoals, calendarCategoryColor("goals"))
        assertEquals(CategoryWellness, calendarCategoryColor("WELLNESS"))
        assertEquals(CategoryFitness, calendarCategoryColor("Fitness"))
        assertEquals(CategoryStudy, calendarCategoryColor("STUDY"))
        assertEquals(CategoryStudy, calendarCategoryColor("Cybersecurity"))
        assertEquals(CategoryFamily, calendarCategoryColor("FAMILY"))
        assertEquals(CategorySpirit, calendarCategoryColor("SPIRIT"))
        assertEquals(CategoryGeneral, calendarCategoryColor("OTHER"))
    }

    @Test
    fun computeSensorStepsToday_handlesBaselineRolloverAndReboot() {
        val today = "2026-12-22"
        val valid = LocalPrefsState(
            sensorBaselineDate = today,
            sensorBaselineCount = 1000f,
            lastSensorTotal = 3450f
        )
        assertEquals(2450L, computeSensorStepsToday(valid, today))

        // Day rollover resets to 0
        assertEquals(0L, computeSensorStepsToday(valid, "2026-12-23"))

        // Reboot where hardware counter dropped below baseline returns 0
        val rebooted = valid.copy(lastSensorTotal = 120f)
        assertEquals(0L, computeSensorStepsToday(rebooted, today))

        // Uninitialized baseline returns 0
        val uninit = LocalPrefsState(sensorBaselineDate = today, sensorBaselineCount = -1f, lastSensorTotal = 500f)
        assertEquals(0L, computeSensorStepsToday(uninit, today))
    }

    @Test
    fun parseTimeHm_validates24HourClockStrictly() {
        assertEquals(8 to 0, BecomeNotificationHelper.parseTimeHm("08:00"))
        assertEquals(23 to 59, BecomeNotificationHelper.parseTimeHm("23:59"))
        assertEquals(0 to 5, BecomeNotificationHelper.parseTimeHm("0:05"))
        assertNull(BecomeNotificationHelper.parseTimeHm("24:00"))
        assertNull(BecomeNotificationHelper.parseTimeHm("12:60"))
        assertNull(BecomeNotificationHelper.parseTimeHm("8am"))
        assertNull(BecomeNotificationHelper.parseTimeHm(""))
    }

    @Test
    fun isWithinQuietHours_handlesDaytimeOvernightAndEqualRanges() {
        // Overnight 22:00 - 06:00
        assertTrue(BecomeNotificationHelper.isWithinQuietHours("22:00", "06:00", nowMinutesOfDay = 23 * 60))
        assertTrue(BecomeNotificationHelper.isWithinQuietHours("22:00", "06:00", nowMinutesOfDay = 3 * 60))
        assertFalse(BecomeNotificationHelper.isWithinQuietHours("22:00", "06:00", nowMinutesOfDay = 6 * 60))
        assertFalse(BecomeNotificationHelper.isWithinQuietHours("22:00", "06:00", nowMinutesOfDay = 12 * 60))

        // Daytime 09:00 - 17:00
        assertTrue(BecomeNotificationHelper.isWithinQuietHours("09:00", "17:00", nowMinutesOfDay = 10 * 60))
        assertFalse(BecomeNotificationHelper.isWithinQuietHours("09:00", "17:00", nowMinutesOfDay = 18 * 60))

        // Equal start/end means disabled
        assertFalse(BecomeNotificationHelper.isWithinQuietHours("22:00", "22:00", nowMinutesOfDay = 22 * 60))
        // Invalid input returns false
        assertFalse(BecomeNotificationHelper.isWithinQuietHours("bad", "06:00", nowMinutesOfDay = 10))
    }

    @Test
    fun catalogs_haveExpectedCoverage() {
        assertEquals(15, BecomeCatalogs.goalCategories.size)
        assertEquals(15, BecomeCatalogs.cyberRoadmapDefaults.size)
        assertTrue(BecomeCatalogs.currencies.contains("KES"))
        assertTrue(BecomeCatalogs.paymentMethods.contains("M-Pesa"))
        assertTrue(BecomeCatalogs.kenyanMeals.isNotEmpty())
        assertTrue(BecomeCatalogs.digitalSafetyDefaults.isNotEmpty())
    }
}
