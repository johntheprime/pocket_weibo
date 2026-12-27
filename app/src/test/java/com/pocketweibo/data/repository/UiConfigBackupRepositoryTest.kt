package com.pocketweibo.data.repository

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pocketweibo.data.local.AppDatabase
import com.pocketweibo.data.prefs.ActionButtonStyle
import com.pocketweibo.data.prefs.AppearanceMode
import com.pocketweibo.data.prefs.ChromeStyle
import com.pocketweibo.data.prefs.CommentCtaStyle
import com.pocketweibo.data.prefs.DiscoverDensity
import com.pocketweibo.data.prefs.DiscoverStyle
import com.pocketweibo.data.prefs.IconTextMode
import com.pocketweibo.data.prefs.PostDetailStyle
import com.pocketweibo.data.prefs.ShakeReminderSettings
import com.pocketweibo.data.prefs.RemindActionPosition
import com.pocketweibo.data.prefs.HomeTitleMode
import com.pocketweibo.data.prefs.SurfaceStyle
import com.pocketweibo.data.prefs.SurfaceTone
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.data.prefs.PhotoLayoutStyle
import com.pocketweibo.data.prefs.PhotoStyle
import com.pocketweibo.data.prefs.PostCardStyle
import com.pocketweibo.data.prefs.TabBarItemStyle
import com.pocketweibo.data.prefs.ThemeIds
import com.pocketweibo.data.prefs.UiConfigBackupCodec
import com.pocketweibo.data.prefs.UiConfigSnapshot
import com.pocketweibo.data.prefs.UiPreferences
import com.pocketweibo.data.prefs.UiStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * F-103 backup contract (docs/RULES.md §5): appearance/UI customization survives full export,
 * auto text backup and import; old backups without `uiPreferences` stay compatible.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [34])
class UiConfigBackupRepositoryTest {

    private lateinit var ctx: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: WeiboRepository

    @Before
    fun setUp() = runBlocking {
        ctx = ApplicationProvider.getApplicationContext()
        UiPreferences.restoreUiConfig(ctx, UiConfigSnapshot.Default)
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = WeiboRepository(
            db, db.identityDao(), db.identityScheduleDao(), db.postDao(), db.commentDao(),
            db.postReminderDao(), db.postReminderFiringDao(), db.topicDao(), ctx
        )
    }

    @After
    fun tearDown() = runBlocking {
        db.close()
        UiPreferences.restoreUiConfig(ctx, UiConfigSnapshot.Default)
    }

    private val customStyle = UiStyle(
        postCard = PostCardStyle(
            showAvatar = false,
            showCommentAction = false,
            actionButtonStyle = ActionButtonStyle.ICON_WITH_LABEL,
        ),
        chrome = ChromeStyle(
            tabBarItemStyle = TabBarItemStyle.LABEL_ONLY,
            showHomeSearch = false,
            showHomeTitle = true,
            showHomeQuickAccessMenu = false,
            showHomeMoreMenu = false,
            homeTitleMode = HomeTitleMode.CUSTOM,
            homeCustomTitle = "Pocket Note",
            showPhotoTab = false,
            showDiscoverTab = false,
        ),
        photo = PhotoStyle(
            layout = PhotoLayoutStyle.GRID,
            showCaption = false,
        ),
        postDetail = PostDetailStyle(
            showAvatar = false,
            actionButtonStyle = IconTextMode.ICON_ONLY,
            menuStyle = IconTextMode.TEXT_ONLY,
            commentCtaStyle = CommentCtaStyle.HIDDEN,
            commentHeaderStyle = IconTextMode.ICON_AND_TEXT,
            remindActionPosition = RemindActionPosition.TRAILING,
        ),
        discover = DiscoverStyle(
            density = DiscoverDensity.COMPACT,
            showTodoFooter = false,
        ),
        surface = SurfaceStyle(
            postList = SurfaceTone.WARM,
            postDetail = SurfaceTone.SKY,
            comment = SurfaceTone.ROSE,
        ),
    )

    @Test
    fun fullExportIncludesUiPreferencesAndRestoresOnImport() = runBlocking {
        UiPreferences.setThemeId(ctx, ThemeIds.OCEAN)
        UiPreferences.setAppearanceMode(ctx, AppearanceMode.DARK)
        UiPreferences.setDynamicColor(ctx, true)
        UiPreferences.setFeedThumbnails(ctx, false)
        UiPreferences.setUiFontScalePercent(ctx, 130)
        UiPreferences.setPostFontScalePercent(ctx, 85)
        UiPreferences.setOrientationMode(ctx, UiPreferences.ORIENTATION_LANDSCAPE)
        UiPreferences.setComposeBackAction(ctx, UiPreferences.COMPOSE_BACK_ASK)
        UiPreferences.setComposeReminderAutoPublish(ctx, false)
        UiPreferences.setComposeRecentTopicsEnabled(ctx, true)
        UiPreferences.setComposeTodoShortcutEnabled(ctx, false)
        UiPreferences.setShakeReminderEvening(ctx, 21, 30)
        UiPreferences.setShakeReminderMorning(ctx, 7, 15)
        UiPreferences.setUiStyle(ctx, customStyle)
        UiPreferences.setCalendarSyncEnabled(ctx, true)
        UiPreferences.setDiagnosticLogCaptureEnabled(ctx, true)
        UiPreferences.setExportHeaderAppName(ctx, false)
        UiPreferences.setExportFooterAppName(ctx, true)
        UiPreferences.setExportPngResolution(ctx, PngResolution.HIGH)
        UiPreferences.setExportShowAuthor(ctx, false)
        UiPreferences.setExportTimeFormat(ctx, ExportTimeFormat.DATE_ONLY)
        val expected = UiPreferences.readUiConfig(ctx)

        val exported = repo.exportAllData()
        val root = JSONObject(exported)
        assertEquals(7, root.getInt("version"))
        val prefsJson = root.getJSONObject(UiConfigBackupCodec.JSON_KEY)
        assertEquals("ocean", prefsJson.getString("themeId"))
        assertEquals("dark", prefsJson.getString("appearanceMode"))
        assertFalse(prefsJson.getBoolean("composeReminderAutoPublish"))
        assertTrue(prefsJson.getBoolean("composeRecentTopicsEnabled"))
        assertFalse(prefsJson.getBoolean("composeTodoShortcutEnabled"))
        assertFalse(prefsJson.has("reminderQuickTimes"))
        assertEquals(21, prefsJson.getJSONObject("shakeReminder").getInt("eveningHour"))
        assertEquals("label", prefsJson.getJSONObject("uiStyle").getJSONObject("chrome")
            .getString("tabBarItemStyle"))
        assertEquals("1620", prefsJson.getJSONObject("exportSettings").getString("pngResolution"))
        assertEquals("rose", prefsJson.getJSONObject("uiStyle").getJSONObject("surface")
            .getString("comment"))
        assertFalse(prefsJson.getJSONObject("uiStyle").getJSONObject("chrome")
            .getBoolean("showPhotoTab"))

        UiPreferences.restoreUiConfig(ctx, UiConfigSnapshot.Default)
        assertEquals(UiConfigSnapshot.Default, UiPreferences.readUiConfig(ctx))

        assertTrue(repo.importData(exported, override = true))
        assertEquals(expected, UiPreferences.readUiConfig(ctx))
    }

    @Test
    fun autoBackupIncludesUiPreferencesAndRestoresOnImport() = runBlocking {
        UiPreferences.setThemeId(ctx, ThemeIds.PINE)
        UiPreferences.setAppearanceMode(ctx, AppearanceMode.LIGHT)
        UiPreferences.setComposeReminderAutoPublish(ctx, false)
        UiPreferences.setComposeRecentTopicsEnabled(ctx, true)
        UiPreferences.setShakeReminderEvening(ctx, 22, 5)
        UiPreferences.setShakeReminderMorning(ctx, 8, 45)
        UiPreferences.setUiStyle(ctx, customStyle)
        val expected = UiPreferences.readUiConfig(ctx)

        val autoJson = repo.exportTextOnlyForAutoBackup()
        val root = JSONObject(autoJson)
        assertEquals(6, root.getInt("version"))
        assertTrue(root.has(UiConfigBackupCodec.JSON_KEY))

        UiPreferences.restoreUiConfig(ctx, UiConfigSnapshot.Default)
        assertTrue(repo.importData(autoJson, override = false))
        assertEquals(expected, UiPreferences.readUiConfig(ctx))
    }

    @Test
    fun composeRecentTopicsDefaultsOffAndToggles() = runBlocking {
        assertFalse(UiConfigSnapshot.Default.composeRecentTopicsEnabled)
        assertFalse(UiPreferences.isComposeRecentTopicsEnabled(ctx))
        UiPreferences.setComposeRecentTopicsEnabled(ctx, true)
        assertTrue(UiPreferences.isComposeRecentTopicsEnabled(ctx))
        assertTrue(UiPreferences.readUiConfig(ctx).composeRecentTopicsEnabled)
    }

    @Test
    fun composeTodoShortcutDefaultsOnAndToggles() = runBlocking {
        assertTrue(UiConfigSnapshot.Default.composeTodoShortcutEnabled)
        assertTrue(UiPreferences.readUiConfig(ctx).composeTodoShortcutEnabled)
        UiPreferences.setComposeTodoShortcutEnabled(ctx, false)
        assertFalse(UiPreferences.composeTodoShortcutEnabledFlow(ctx).first())
        assertFalse(UiPreferences.readUiConfig(ctx).composeTodoShortcutEnabled)
    }

    @Test
    fun quickChipsShareShakeReminderTimesRoundTrip() = runBlocking {
        assertEquals(ShakeReminderSettings(20, 0, 9, 0), ShakeReminderSettings.Default)
        assertEquals(ShakeReminderSettings.Default, UiPreferences.getShakeReminderSettings(ctx))
        UiPreferences.setShakeReminderEvening(ctx, 21, 30)
        UiPreferences.setShakeReminderMorning(ctx, 7, 15)
        val expected = ShakeReminderSettings(21, 30, 7, 15)
        assertEquals(expected, UiPreferences.getShakeReminderSettings(ctx))
        assertEquals(expected.eveningHour, UiPreferences.readUiConfig(ctx).shakeEveningHour)
        assertEquals(expected.morningMinute, UiPreferences.readUiConfig(ctx).shakeMorningMinute)
    }

    @Test
    fun oldBackupWithoutUiPreferencesLeavesCurrentConfigUntouched() = runBlocking {
        UiPreferences.setThemeId(ctx, ThemeIds.INK)
        UiPreferences.setAppearanceMode(ctx, AppearanceMode.DARK)
        UiPreferences.setUiStyle(ctx, customStyle)
        val before = UiPreferences.readUiConfig(ctx)

        val oldFull = """{"version":5,"identities":[],"posts":[],"comments":[]}"""
        assertTrue(repo.importData(oldFull, override = true))
        assertEquals(before, UiPreferences.readUiConfig(ctx))

        val oldAuto = """{"kind":"pocket_weibo_text_auto_backup","version":4,"identities":[],
            "posts":[],"comments":[],"postReminders":[],"identitySchedules":[]}"""
        assertTrue(repo.importData(oldAuto, override = true))
        assertEquals(before, UiPreferences.readUiConfig(ctx))
        assertFalse(before.uiStyle.chrome.showHomeSearch)
    }
}
