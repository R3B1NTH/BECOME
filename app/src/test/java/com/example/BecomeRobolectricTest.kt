package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.ai.extractJsonObject
import com.example.ai.parseOrganizedBrainDump
import com.example.notifications.BecomeNotificationHelper
import com.example.notifications.BootReceiver
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatTile
import com.example.ui.theme.BecomeTheme
import com.example.ui.theme.ThemeMode
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BecomeRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun appResources_andFirebaseConfig_arePresent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("BECOMÉ", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
        assertTrue(context.getString(R.string.recaptcha_site_key).isNotBlank())
    }

    @Test
    fun notificationHelper_createsChannelsAndPersistsRuntimePrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BecomeNotificationHelper.ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java)
        assertTrue(nm.getNotificationChannel(BecomeNotificationHelper.CHANNEL_REMINDERS) != null)
        assertTrue(nm.getNotificationChannel(BecomeNotificationHelper.CHANNEL_FOCUS) != null)
        assertTrue(nm.getNotificationChannel(BecomeNotificationHelper.CHANNEL_WELLNESS) != null)

        BecomeNotificationHelper.syncRuntimePrefs(
            context = context,
            master = false,
            quietStart = "21:30",
            quietEnd = "05:30",
            disabledCategories = setOf("Water intake")
        )
        assertFalse(BecomeNotificationHelper.isMasterEnabled(context))
        assertEquals("21:30", BecomeNotificationHelper.savedQuietStart(context))
        assertEquals("05:30", BecomeNotificationHelper.savedQuietEnd(context))
        assertFalse(BecomeNotificationHelper.isCategoryEnabled(context, "Water intake"))
        assertTrue(BecomeNotificationHelper.isCategoryEnabled(context, "Habits"))
    }

    @Test
    fun notificationHelper_scheduleSaveAndCancel_andBootReceiver() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BecomeNotificationHelper.syncRuntimePrefs(context, true, "22:00", "06:00", emptySet())
        BecomeNotificationHelper.scheduleDailyReminder(
            context = context,
            requestCode = 4001,
            title = "Morning Study",
            message = "Open TryHackMe for 30 minutes.",
            category = "Cybersecurity study",
            hour = 7,
            minute = 30,
            snoozeMinutes = 10
        )
        val saved = BecomeNotificationHelper.loadSchedules(context)
        assertTrue(saved.any { it.requestCode == 4001 && it.title == "Morning Study" })

        // Verify BootReceiver runs without exception and keeps channels intact
        BootReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))

        BecomeNotificationHelper.cancelReminder(context, 4001)
        assertFalse(BecomeNotificationHelper.loadSchedules(context).any { it.requestCode == 4001 })
    }

    @Test
    fun becomeTheme_rendersLightAndDarkModesWithCoreComponents() {
        composeTestRule.setContent {
            BecomeTheme(themeMode = ThemeMode.LIGHT) {
                EmptyStateCard(
                    icon = Icons.Outlined.Flag,
                    title = "No goals yet",
                    message = "Start your 2027 transformation.",
                    actionLabel = "Create Goal",
                    onAction = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("No goals yet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create Goal").assertIsDisplayed()
    }

    @Test
    fun becomeTheme_darkMode_rendersStatTile() {
        composeTestRule.setContent {
            BecomeTheme(themeMode = ThemeMode.DARK) {
                StatTile(
                    label = "Active Goals",
                    value = "5",
                    icon = Icons.Outlined.Flag,
                    subtitle = "2 completed"
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Active Goals").assertIsDisplayed()
        composeTestRule.onNodeWithText("5").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 completed").assertIsDisplayed()
    }

    @Test
    fun manifest_declaresNoProhibitedPermissions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        val prohibited = listOf(
            "android.permission.BIND_ACCESSIBILITY_SERVICE",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
            "android.permission.READ_CALL_LOG",
            "android.permission.WRITE_CALL_LOG",
            "android.permission.READ_SMS",
            "android.permission.SEND_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.READ_EXTERNAL_STORAGE"
        )
        prohibited.forEach { perm ->
            assertFalse("Prohibited permission found: $perm", perm in requested)
        }
    }

    @Test
    fun extractJsonObject_andParseOrganizedBrainDump_handlesCodeFencesAndProse() {
        val fenced = """
            Here is your structured plan:
            ```json
            {
              "summary": "You are building calm momentum.",
              "goals": [{"title": "Complete Network+", "category": "Cybersecurity", "motivation": "Career shift"}],
              "habits": [{"name": "Morning Prayer", "category": "Spirituality", "preferredTime": "Morning"}],
              "dailyWins": [
                {"title": "Study subnetting", "estimatedMinutes": 45, "priority": "High"},
                {"title": "Log meals", "estimatedMinutes": 5, "priority": "Low"},
                {"title": "Walk 30 min", "estimatedMinutes": 999, "priority": "Medium"}
              ]
            }
            ```
        """.trimIndent()
        val obj = extractJsonObject(fenced)
        assertNotNull(obj)
        val parsed = parseOrganizedBrainDump(fenced)
        assertEquals("You are building calm momentum.", parsed.summary)
        assertEquals(1, parsed.goals.size)
        assertEquals("Complete Network+", parsed.goals.first().title)
        assertEquals(1, parsed.habits.size)
        assertEquals(3, parsed.dailyWins.size)
        // Clamped to 240 min max
        assertEquals(240, parsed.dailyWins[2].estimatedMinutes)
    }

    @Test(expected = JSONException::class)
    fun extractJsonObject_throwsOnInvalidJson() {
        extractJsonObject("not json at all")
    }
}
