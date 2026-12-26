package com.pocketweibo.data.prefs

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pocketweibo.data.export.ExportTimeFormat
import com.pocketweibo.data.export.PngResolution
import com.pocketweibo.ui.reminder.isChineseLocale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.uiPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "ui_prefs")

private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
private val KEY_DIAGNOSTIC_LOG_CAPTURE = booleanPreferencesKey("diagnostic_log_capture")
private val KEY_CALENDAR_SYNC_ENABLED = booleanPreferencesKey("calendar_sync_enabled")
private val KEY_LUNAR_CALENDAR_ENABLED = booleanPreferencesKey("lunar_calendar_enabled")
private val KEY_FEED_THUMBNAILS = booleanPreferencesKey("feed_thumbnails")
private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
private val KEY_UI_FONT_SCALE = intPreferencesKey("ui_font_scale_percent")
private val KEY_POST_FONT_SCALE = intPreferencesKey("post_font_scale_percent")
private val KEY_COMPOSE_BACK_ACTION = stringPreferencesKey("compose_back_action")
private val KEY_COMPOSE_REMINDER_AUTO_PUBLISH = booleanPreferencesKey("compose_reminder_auto_publish")
private val KEY_COMPOSE_RECENT_TOPICS_ENABLED = booleanPreferencesKey("compose_recent_topics_enabled")
private val KEY_ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
private val KEY_EXPORT_HEADER_APP_NAME = booleanPreferencesKey("export_header_app_name")
private val KEY_EXPORT_FOOTER_APP_NAME = booleanPreferencesKey("export_footer_app_name")
private val KEY_EXPORT_PNG_RESOLUTION = stringPreferencesKey("export_png_resolution")
private val KEY_EXPORT_SHOW_AUTHOR = booleanPreferencesKey("export_show_author")
private val KEY_EXPORT_TIME_FORMAT = stringPreferencesKey("export_time_format")

// F-102: appearance & UI style.
private val KEY_THEME_ID = stringPreferencesKey("theme_id")
private val KEY_APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
private val KEY_UI_STYLE = stringPreferencesKey("ui_style_v1")

private val KEY_SHAKE_EV_H = intPreferencesKey("shake_rem_evening_h")
private val KEY_SHAKE_EV_M = intPreferencesKey("shake_rem_evening_m")
private val KEY_SHAKE_MO_H = intPreferencesKey("shake_rem_morning_h")
private val KEY_SHAKE_MO_M = intPreferencesKey("shake_rem_morning_m")

// F-140: configurable quick reminder times (defaults 20:00 / tomorrow 09:00).
private val KEY_REMINDER_QUICK_EV_H = intPreferencesKey("reminder_quick_evening_h")
private val KEY_REMINDER_QUICK_EV_M = intPreferencesKey("reminder_quick_evening_m")
private val KEY_REMINDER_QUICK_MO_H = intPreferencesKey("reminder_quick_morning_h")
private val KEY_REMINDER_QUICK_MO_M = intPreferencesKey("reminder_quick_morning_m")

/** Stored codes: `system`, `zh`, `zh-TW`, `en`. */
object UiPreferences {

    suspend fun getLanguageCode(context: Context): String =
        context.uiPreferencesDataStore.data
            .map { prefs -> prefs[KEY_APP_LANGUAGE] ?: "system" }
            .first()

    suspend fun setLanguageCode(context: Context, code: String) {
        context.uiPreferencesDataStore.edit { it[KEY_APP_LANGUAGE] = code }
        writeLanguageMirror(context, code)
    }

    // Roadmap P1: a tiny SharedPreferences mirror of the language code so Activity.onCreate can
    // apply it synchronously (needed before super.onCreate to avoid a recreate) without
    // runBlocking on DataStore. DataStore stays the source of truth.
    private const val SYNC_PREFS = "ui_prefs_sync"
    private const val SYNC_KEY_LANGUAGE = "app_language"
    private const val SYNC_KEY_ORIENTATION = "orientation_mode"

    private fun writeLanguageMirror(context: Context, code: String) {
        context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
            .edit().putString(SYNC_KEY_LANGUAGE, code).apply()
    }

    /** Language code from the sync mirror, or null if it has never been written. */
    fun languageCodeFromMirror(context: Context): String? =
        context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
            .getString(SYNC_KEY_LANGUAGE, null)

    /** Re-syncs the mirror from DataStore and applies it if it changed (call off the main thread). */
    suspend fun refreshLanguageMirror(context: Context) {
        val code = getLanguageCode(context)
        if (languageCodeFromMirror(context) != code) {
            writeLanguageMirror(context, code)
            applyLanguageCode(code)
        }
    }

    fun applyLanguageCode(code: String) {
        val locales = when (code) {
            "en" -> LocaleListCompat.forLanguageTags("en")
            "zh" -> LocaleListCompat.forLanguageTags("zh-CN")
            "zh-TW" -> LocaleListCompat.forLanguageTags("zh-TW")
            else -> LocaleListCompat.getEmptyLocaleList()
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    suspend fun applyStored(context: Context) {
        applyLanguageCode(getLanguageCode(context))
    }

    fun diagnosticLogCaptureFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs -> prefs[KEY_DIAGNOSTIC_LOG_CAPTURE] == true }

    suspend fun isDiagnosticLogCaptureEnabled(context: Context): Boolean =
        context.uiPreferencesDataStore.data.map { it[KEY_DIAGNOSTIC_LOG_CAPTURE] == true }.first()

    suspend fun setDiagnosticLogCaptureEnabled(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_DIAGNOSTIC_LOG_CAPTURE] = enabled }
    }

    /** Mirror post reminders into system calendar events (requires calendar permissions). */
    fun calendarSyncEnabledFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs -> prefs[KEY_CALENDAR_SYNC_ENABLED] == true }

    suspend fun isCalendarSyncEnabled(context: Context): Boolean =
        context.uiPreferencesDataStore.data.map { it[KEY_CALENDAR_SYNC_ENABLED] == true }.first()

    suspend fun setCalendarSyncEnabled(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_CALENDAR_SYNC_ENABLED] = enabled }
    }

    /**
     * F-135: show lunar dates under the solar day in the reminder date-selection calendar.
     * Defaults ON when the UI language is Chinese (zh-CN / zh-TW), OFF otherwise, until the
     * user explicitly toggles it in Settings → Advanced.
     */
    fun lunarCalendarEnabledFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs ->
            prefs[KEY_LUNAR_CALENDAR_ENABLED] ?: defaultLunarCalendarEnabled(context)
        }

    /** Default for [lunarCalendarEnabledFlow]: on for Chinese UI locales, off otherwise. */
    fun defaultLunarCalendarEnabled(context: Context): Boolean {
        val appLocale = AppCompatDelegate.getApplicationLocales().get(0)
        val locale = appLocale ?: context.resources.configuration.locales[0] ?: Locale.getDefault()
        return isChineseLocale(locale)
    }

    suspend fun isLunarCalendarEnabled(context: Context): Boolean =
        lunarCalendarEnabledFlow(context).first()

    suspend fun setLunarCalendarEnabled(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_LUNAR_CALENDAR_ENABLED] = enabled }
    }

    /** FP-P3: show up to 3 image thumbnails on home feed cards (default on). */
    fun feedThumbnailsFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs -> prefs[KEY_FEED_THUMBNAILS] ?: true }

    suspend fun setFeedThumbnails(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_FEED_THUMBNAILS] = enabled }
    }

    /** FP-P3: Material You wallpaper colors on Android 12+ (default off). */
    fun dynamicColorFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs -> prefs[KEY_DYNAMIC_COLOR] == true }

    suspend fun setDynamicColor(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    /** F-090: show the app name as a small eyebrow header on exported PDFs/PNGs (default on). */
    fun exportHeaderAppNameFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs -> prefs[KEY_EXPORT_HEADER_APP_NAME] ?: true }

    suspend fun setExportHeaderAppName(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_EXPORT_HEADER_APP_NAME] = enabled }
    }

    /** F-090: optional app-name footnote on exported PDFs/PNGs (default off). */
    fun exportFooterAppNameFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs -> prefs[KEY_EXPORT_FOOTER_APP_NAME] == true }

    suspend fun setExportFooterAppName(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_EXPORT_FOOTER_APP_NAME] = enabled }
    }

    /** F-091: PNG long-image pixel width (default ultra 2160 px). */
    fun exportPngResolutionFlow(context: Context): Flow<PngResolution> =
        context.uiPreferencesDataStore.data.map { prefs ->
            PngResolution.fromStorage(prefs[KEY_EXPORT_PNG_RESOLUTION])
        }

    suspend fun setExportPngResolution(context: Context, resolution: PngResolution) {
        context.uiPreferencesDataStore.edit { it[KEY_EXPORT_PNG_RESOLUTION] = resolution.storageValue }
    }

    /** F-092: show the post author in exported PDFs/PNGs (default on). */
    fun exportShowAuthorFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs -> prefs[KEY_EXPORT_SHOW_AUTHOR] ?: true }

    suspend fun setExportShowAuthor(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_EXPORT_SHOW_AUTHOR] = enabled }
    }

    /** F-092: export timestamp format (full date-time by default; can be hidden). */
    fun exportTimeFormatFlow(context: Context): Flow<ExportTimeFormat> =
        context.uiPreferencesDataStore.data.map { prefs ->
            ExportTimeFormat.fromStorage(prefs[KEY_EXPORT_TIME_FORMAT])
        }

    suspend fun setExportTimeFormat(context: Context, format: ExportTimeFormat) {
        context.uiPreferencesDataStore.edit { it[KEY_EXPORT_TIME_FORMAT] = format.storageValue }
    }

    /** UI text size (percent). Scales every `sp` value through the root LocalDensity. */
    fun uiFontScalePercentFlow(context: Context): Flow<Int> =
        context.uiPreferencesDataStore.data.map { prefs -> FontScale.normalize(prefs[KEY_UI_FONT_SCALE]) }

    suspend fun setUiFontScalePercent(context: Context, percent: Int) {
        val value = FontScale.normalize(percent)
        context.uiPreferencesDataStore.edit { it[KEY_UI_FONT_SCALE] = value }
    }

    /** Post-body and comment text size (percent), independent of the UI scale. */
    fun postFontScalePercentFlow(context: Context): Flow<Int> =
        context.uiPreferencesDataStore.data.map { prefs -> FontScale.normalize(prefs[KEY_POST_FONT_SCALE]) }

    suspend fun setPostFontScalePercent(context: Context, percent: Int) {
        val value = FontScale.normalize(percent)
        context.uiPreferencesDataStore.edit { it[KEY_POST_FONT_SCALE] = value }
    }

    /** Compose screen: what Back/swipe-back does when there is unsent content. Default: discard. */
    fun composeBackActionFlow(context: Context): Flow<String> =
        context.uiPreferencesDataStore.data.map { prefs ->
            normalizeComposeBackAction(prefs[KEY_COMPOSE_BACK_ACTION])
        }

    suspend fun getComposeBackAction(context: Context): String =
        composeBackActionFlow(context).first()

    suspend fun setComposeBackAction(context: Context, action: String) {
        context.uiPreferencesDataStore.edit { it[KEY_COMPOSE_BACK_ACTION] = normalizeComposeBackAction(action) }
    }

    fun normalizeComposeBackAction(value: String?): String = when (value) {
        COMPOSE_BACK_ASK, COMPOSE_BACK_SAVE_DRAFT -> value
        else -> COMPOSE_BACK_DISCARD
    }

    const val COMPOSE_BACK_DISCARD = "discard"
    const val COMPOSE_BACK_ASK = "ask"
    const val COMPOSE_BACK_SAVE_DRAFT = "save_draft"

    /**
     * F-129: picking a reminder time in the composer publishes the post immediately by default.
     * When false, the reminder is only attached and the user taps Send manually.
     */
    fun composeReminderAutoPublishFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs ->
            prefs[KEY_COMPOSE_REMINDER_AUTO_PUBLISH] ?: true
        }

    suspend fun setComposeReminderAutoPublish(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_COMPOSE_REMINDER_AUTO_PUBLISH] = enabled }
    }

    /**
     * F-138: show the optional recent-hashtag quick-insert strip above the compose action bar.
     * Off by default; enable it in Settings → Advanced.
     */
    fun composeRecentTopicsEnabledFlow(context: Context): Flow<Boolean> =
        context.uiPreferencesDataStore.data.map { prefs ->
            prefs[KEY_COMPOSE_RECENT_TOPICS_ENABLED] == true
        }

    suspend fun isComposeRecentTopicsEnabled(context: Context): Boolean =
        composeRecentTopicsEnabledFlow(context).first()

    suspend fun setComposeRecentTopicsEnabled(context: Context, enabled: Boolean) {
        context.uiPreferencesDataStore.edit { it[KEY_COMPOSE_RECENT_TOPICS_ENABLED] = enabled }
    }

    // Screen orientation. Stored as `system` (auto-rotate), `portrait`, or `landscape`.
    const val ORIENTATION_SYSTEM = "system"
    const val ORIENTATION_PORTRAIT = "portrait"
    const val ORIENTATION_LANDSCAPE = "landscape"

    /** Locked orientation choice for the main window; default follows the system. */
    fun orientationModeFlow(context: Context): Flow<String> =
        context.uiPreferencesDataStore.data.map { prefs ->
            normalizeOrientationMode(prefs[KEY_ORIENTATION_MODE])
        }

    suspend fun getOrientationMode(context: Context): String = orientationModeFlow(context).first()

    suspend fun setOrientationMode(context: Context, mode: String) {
        val value = normalizeOrientationMode(mode)
        // Mirror first: MainActivity reads it synchronously in onCreate and the activity may be
        // recreated by this change before the DataStore edit finishes.
        writeOrientationMirror(context, value)
        context.uiPreferencesDataStore.edit { it[KEY_ORIENTATION_MODE] = value }
    }

    fun normalizeOrientationMode(value: String?): String = when (value) {
        ORIENTATION_PORTRAIT -> ORIENTATION_PORTRAIT
        ORIENTATION_LANDSCAPE -> ORIENTATION_LANDSCAPE
        else -> ORIENTATION_SYSTEM
    }

    private fun writeOrientationMirror(context: Context, value: String) {
        context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
            .edit().putString(SYNC_KEY_ORIENTATION, value).apply()
    }

    /** Orientation from the sync mirror; `system` when unset. Safe to call on the main thread. */
    fun orientationModeFromMirror(context: Context): String =
        normalizeOrientationMode(
            context.getSharedPreferences(SYNC_PREFS, Context.MODE_PRIVATE)
                .getString(SYNC_KEY_ORIENTATION, null)
        )

    /** Applies a stored orientation to [activity] (no-op when it already matches). */
    fun applyScreenOrientation(activity: Activity, mode: String) {
        val requested = when (normalizeOrientationMode(mode)) {
            ORIENTATION_PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ORIENTATION_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        if (activity.requestedOrientation != requested) {
            activity.requestedOrientation = requested
        }
    }

    /** Shake on post detail: default “today evening” and “next morning” reminder anchors. */
    fun shakeReminderSettingsFlow(context: Context): Flow<ShakeReminderSettings> =
        context.uiPreferencesDataStore.data.map { prefs ->
            ShakeReminderSettings(
                eveningHour = (prefs[KEY_SHAKE_EV_H] ?: 20).coerceIn(0, 23),
                eveningMinute = (prefs[KEY_SHAKE_EV_M] ?: 0).coerceIn(0, 59),
                morningHour = (prefs[KEY_SHAKE_MO_H] ?: 9).coerceIn(0, 23),
                morningMinute = (prefs[KEY_SHAKE_MO_M] ?: 0).coerceIn(0, 59),
            )
        }

    suspend fun getShakeReminderSettings(context: Context): ShakeReminderSettings =
        shakeReminderSettingsFlow(context).first()

    suspend fun setShakeReminderEvening(context: Context, hour: Int, minute: Int) {
        context.uiPreferencesDataStore.edit {
            it[KEY_SHAKE_EV_H] = hour.coerceIn(0, 23)
            it[KEY_SHAKE_EV_M] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setShakeReminderMorning(context: Context, hour: Int, minute: Int) {
        context.uiPreferencesDataStore.edit {
            it[KEY_SHAKE_MO_H] = hour.coerceIn(0, 23)
            it[KEY_SHAKE_MO_M] = minute.coerceIn(0, 59)
        }
    }

    /** F-140: configurable quick reminder times; defaults to 20:00 today / 09:00 tomorrow. */
    fun reminderQuickTimesFlow(context: Context): Flow<ReminderQuickTimes> =
        context.uiPreferencesDataStore.data.map { prefs ->
            ReminderQuickTimes(
                eveningHour = (prefs[KEY_REMINDER_QUICK_EV_H] ?: 20).coerceIn(0, 23),
                eveningMinute = (prefs[KEY_REMINDER_QUICK_EV_M] ?: 0).coerceIn(0, 59),
                morningHour = (prefs[KEY_REMINDER_QUICK_MO_H] ?: 9).coerceIn(0, 23),
                morningMinute = (prefs[KEY_REMINDER_QUICK_MO_M] ?: 0).coerceIn(0, 59),
            )
        }

    suspend fun getReminderQuickTimes(context: Context): ReminderQuickTimes =
        reminderQuickTimesFlow(context).first()

    suspend fun setReminderQuickEveningTime(context: Context, hour: Int, minute: Int) {
        context.uiPreferencesDataStore.edit {
            it[KEY_REMINDER_QUICK_EV_H] = hour.coerceIn(0, 23)
            it[KEY_REMINDER_QUICK_EV_M] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setReminderQuickMorningTime(context: Context, hour: Int, minute: Int) {
        context.uiPreferencesDataStore.edit {
            it[KEY_REMINDER_QUICK_MO_H] = hour.coerceIn(0, 23)
            it[KEY_REMINDER_QUICK_MO_M] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setReminderQuickTimes(context: Context, times: ReminderQuickTimes) {
        context.uiPreferencesDataStore.edit {
            it[KEY_REMINDER_QUICK_EV_H] = times.eveningHour.coerceIn(0, 23)
            it[KEY_REMINDER_QUICK_EV_M] = times.eveningMinute.coerceIn(0, 59)
            it[KEY_REMINDER_QUICK_MO_H] = times.morningHour.coerceIn(0, 23)
            it[KEY_REMINDER_QUICK_MO_M] = times.morningMinute.coerceIn(0, 59)
        }
    }

    /** F-102: selected built-in theme ID (`paper` default; unknown values fall back). */
    fun themeIdFlow(context: Context): Flow<String> =
        context.uiPreferencesDataStore.data.map { prefs -> ThemeIds.normalize(prefs[KEY_THEME_ID]) }

    suspend fun setThemeId(context: Context, themeId: String) {
        context.uiPreferencesDataStore.edit { it[KEY_THEME_ID] = ThemeIds.normalize(themeId) }
    }

    /** F-102: light/dark override (`system` default; `light`; `dark`). */
    fun appearanceModeFlow(context: Context): Flow<String> =
        context.uiPreferencesDataStore.data.map { prefs -> AppearanceMode.normalize(prefs[KEY_APPEARANCE_MODE]) }

    suspend fun setAppearanceMode(context: Context, mode: String) {
        context.uiPreferencesDataStore.edit { it[KEY_APPEARANCE_MODE] = AppearanceMode.normalize(mode) }
    }

    /** F-102: per-user UI style overrides (post card visibility, action button presentation). */
    fun uiStyleFlow(context: Context): Flow<UiStyle> =
        context.uiPreferencesDataStore.data.map { prefs -> UiStyleCodec.decode(prefs[KEY_UI_STYLE]) }

    suspend fun setUiStyle(context: Context, style: UiStyle) {
        context.uiPreferencesDataStore.edit { it[KEY_UI_STYLE] = UiStyleCodec.encode(style) }
    }

    /** F-103: one-shot snapshot of all portable appearance/UI customization preferences. */
    suspend fun readUiConfig(context: Context): UiConfigSnapshot {
        val prefs = context.uiPreferencesDataStore.data.first()
        return UiConfigSnapshot(
            themeId = ThemeIds.normalize(prefs[KEY_THEME_ID]),
            appearanceMode = AppearanceMode.normalize(prefs[KEY_APPEARANCE_MODE]),
            dynamicColor = prefs[KEY_DYNAMIC_COLOR] == true,
            feedThumbnails = prefs[KEY_FEED_THUMBNAILS] ?: true,
            uiFontScalePercent = FontScale.normalize(prefs[KEY_UI_FONT_SCALE]),
            postFontScalePercent = FontScale.normalize(prefs[KEY_POST_FONT_SCALE]),
            orientationMode = normalizeOrientationMode(prefs[KEY_ORIENTATION_MODE]),
            composeBackAction = normalizeComposeBackAction(prefs[KEY_COMPOSE_BACK_ACTION]),
            composeReminderAutoPublish = prefs[KEY_COMPOSE_REMINDER_AUTO_PUBLISH] ?: true,
            composeRecentTopicsEnabled = prefs[KEY_COMPOSE_RECENT_TOPICS_ENABLED] == true,
            shakeEveningHour = (prefs[KEY_SHAKE_EV_H] ?: 20).coerceIn(0, 23),
            shakeEveningMinute = (prefs[KEY_SHAKE_EV_M] ?: 0).coerceIn(0, 59),
            shakeMorningHour = (prefs[KEY_SHAKE_MO_H] ?: 9).coerceIn(0, 23),
            shakeMorningMinute = (prefs[KEY_SHAKE_MO_M] ?: 0).coerceIn(0, 59),
            reminderQuickTimes = ReminderQuickTimes(
                eveningHour = (prefs[KEY_REMINDER_QUICK_EV_H] ?: 20).coerceIn(0, 23),
                eveningMinute = (prefs[KEY_REMINDER_QUICK_EV_M] ?: 0).coerceIn(0, 59),
                morningHour = (prefs[KEY_REMINDER_QUICK_MO_H] ?: 9).coerceIn(0, 23),
                morningMinute = (prefs[KEY_REMINDER_QUICK_MO_M] ?: 0).coerceIn(0, 59),
            ),
            uiStyle = UiStyleCodec.decode(prefs[KEY_UI_STYLE]),
            languageCode = UiConfigBackupCodec.normalizeLanguageCode(prefs[KEY_APP_LANGUAGE]),
            calendarSyncEnabled = prefs[KEY_CALENDAR_SYNC_ENABLED] == true,
            lunarCalendarEnabled = prefs[KEY_LUNAR_CALENDAR_ENABLED] ?: defaultLunarCalendarEnabled(context),
            diagnosticLogCapture = prefs[KEY_DIAGNOSTIC_LOG_CAPTURE] == true,
            exportHeaderAppName = prefs[KEY_EXPORT_HEADER_APP_NAME] ?: true,
            exportFooterAppName = prefs[KEY_EXPORT_FOOTER_APP_NAME] == true,
            exportPngResolution = PngResolution.fromStorage(prefs[KEY_EXPORT_PNG_RESOLUTION]).storageValue,
            exportShowAuthor = prefs[KEY_EXPORT_SHOW_AUTHOR] ?: true,
            exportTimeFormat = ExportTimeFormat.fromStorage(prefs[KEY_EXPORT_TIME_FORMAT]).storageValue,
        )
    }

    /** F-103: atomically writes every field of [config] back into the UI preferences store. */
    suspend fun restoreUiConfig(context: Context, config: UiConfigSnapshot) {
        val orientation = normalizeOrientationMode(config.orientationMode)
        val style = config.uiStyle
        val language = UiConfigBackupCodec.normalizeLanguageCode(config.languageCode)
        val previousLanguage = getLanguageCode(context)
        context.uiPreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_ID] = ThemeIds.normalize(config.themeId)
            prefs[KEY_APPEARANCE_MODE] = AppearanceMode.normalize(config.appearanceMode)
            prefs[KEY_DYNAMIC_COLOR] = config.dynamicColor
            prefs[KEY_FEED_THUMBNAILS] = config.feedThumbnails
            prefs[KEY_UI_FONT_SCALE] = FontScale.normalize(config.uiFontScalePercent)
            prefs[KEY_POST_FONT_SCALE] = FontScale.normalize(config.postFontScalePercent)
            prefs[KEY_ORIENTATION_MODE] = orientation
            prefs[KEY_COMPOSE_BACK_ACTION] = normalizeComposeBackAction(config.composeBackAction)
            prefs[KEY_COMPOSE_REMINDER_AUTO_PUBLISH] = config.composeReminderAutoPublish
            prefs[KEY_COMPOSE_RECENT_TOPICS_ENABLED] = config.composeRecentTopicsEnabled
            prefs[KEY_SHAKE_EV_H] = config.shakeEveningHour.coerceIn(0, 23)
            prefs[KEY_SHAKE_EV_M] = config.shakeEveningMinute.coerceIn(0, 59)
            prefs[KEY_SHAKE_MO_H] = config.shakeMorningHour.coerceIn(0, 23)
            prefs[KEY_SHAKE_MO_M] = config.shakeMorningMinute.coerceIn(0, 59)
            prefs[KEY_REMINDER_QUICK_EV_H] = config.reminderQuickTimes.eveningHour.coerceIn(0, 23)
            prefs[KEY_REMINDER_QUICK_EV_M] = config.reminderQuickTimes.eveningMinute.coerceIn(0, 59)
            prefs[KEY_REMINDER_QUICK_MO_H] = config.reminderQuickTimes.morningHour.coerceIn(0, 23)
            prefs[KEY_REMINDER_QUICK_MO_M] = config.reminderQuickTimes.morningMinute.coerceIn(0, 59)
            prefs[KEY_UI_STYLE] = UiStyleCodec.encode(style)
            prefs[KEY_APP_LANGUAGE] = language
            prefs[KEY_CALENDAR_SYNC_ENABLED] = config.calendarSyncEnabled
            prefs[KEY_LUNAR_CALENDAR_ENABLED] = config.lunarCalendarEnabled
            prefs[KEY_DIAGNOSTIC_LOG_CAPTURE] = config.diagnosticLogCapture
            prefs[KEY_EXPORT_HEADER_APP_NAME] = config.exportHeaderAppName
            prefs[KEY_EXPORT_FOOTER_APP_NAME] = config.exportFooterAppName
            prefs[KEY_EXPORT_PNG_RESOLUTION] =
                PngResolution.fromStorage(config.exportPngResolution).storageValue
            prefs[KEY_EXPORT_SHOW_AUTHOR] = config.exportShowAuthor
            prefs[KEY_EXPORT_TIME_FORMAT] =
                ExportTimeFormat.fromStorage(config.exportTimeFormat).storageValue
        }
        writeOrientationMirror(context, orientation)
        writeLanguageMirror(context, language)
        if (previousLanguage != language) {
            runCatching { applyLanguageCode(language) }
        }
    }

    /** F-111: restores every preference on Settings → Display & Reading to its default. */
    suspend fun resetDisplaySettings(context: Context) {
        context.uiPreferencesDataStore.edit { prefs ->
            prefs[KEY_FEED_THUMBNAILS] = true
            prefs[KEY_DYNAMIC_COLOR] = false
            prefs[KEY_UI_FONT_SCALE] = FontScale.DEFAULT
            prefs[KEY_POST_FONT_SCALE] = FontScale.DEFAULT
            prefs[KEY_ORIENTATION_MODE] = ORIENTATION_SYSTEM
        }
        writeOrientationMirror(context, ORIENTATION_SYSTEM)
    }

    /**
     * F-103: overlays a backup's `uiPreferences` object onto the current UI configuration.
     * Missing/invalid fields keep current values; old backups without the object are no-ops.
     */
    suspend fun applyUiConfigBackup(context: Context, json: org.json.JSONObject?): Boolean {
        if (json == null) return false
        val current = readUiConfig(context)
        val merged = UiConfigBackupCodec.decode(current, json)
        restoreUiConfig(context, merged)
        return true
    }
}
