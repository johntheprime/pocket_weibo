package com.pocketweibo.data.prefs

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.uiPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "ui_prefs")

private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
private val KEY_DIAGNOSTIC_LOG_CAPTURE = booleanPreferencesKey("diagnostic_log_capture")
private val KEY_CALENDAR_SYNC_ENABLED = booleanPreferencesKey("calendar_sync_enabled")
private val KEY_FEED_THUMBNAILS = booleanPreferencesKey("feed_thumbnails")
private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
private val KEY_UI_FONT_SCALE = intPreferencesKey("ui_font_scale_percent")
private val KEY_POST_FONT_SCALE = intPreferencesKey("post_font_scale_percent")
private val KEY_COMPOSE_BACK_ACTION = stringPreferencesKey("compose_back_action")

private val KEY_SHAKE_EV_H = intPreferencesKey("shake_rem_evening_h")
private val KEY_SHAKE_EV_M = intPreferencesKey("shake_rem_evening_m")
private val KEY_SHAKE_MO_H = intPreferencesKey("shake_rem_morning_h")
private val KEY_SHAKE_MO_M = intPreferencesKey("shake_rem_morning_m")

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
}
