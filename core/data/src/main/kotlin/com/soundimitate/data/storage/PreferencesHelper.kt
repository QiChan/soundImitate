package com.soundimitate.data.storage

import android.content.Context
import androidx.core.content.edit

/**
 * App-wide SharedPreferences wrapper (single file). Holds UI/runtime settings.
 */
class PreferencesHelper(context: Context) {
    private val prefs = context.getSharedPreferences("soundimitate", Context.MODE_PRIVATE)

    var omnivoiceLicenceAccepted: Boolean
        get() = prefs.getBoolean(KEY_LICENCE, false)
        set(value) = prefs.edit { putBoolean(KEY_LICENCE, value) }

    var autoDownloadModels: Boolean
        get() = prefs.getBoolean(KEY_AUTO_DL, false)
        set(value) = prefs.edit { putBoolean(KEY_AUTO_DL, value) }

    /** "zh" (default) or "en" */
    var appLanguage: String
        get() = prefs.getString(KEY_LANGUAGE, "zh") ?: "zh"
        set(value) = prefs.edit { putString(KEY_LANGUAGE, value) }

    /** Dark mode (default true — the purple gradient look). */
    var darkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, true)
        set(value) = prefs.edit { putBoolean(KEY_DARK_MODE, value) }

    /** Display-only audio quality setting (not yet wired into the engine). */
    var audioQuality: String
        get() = prefs.getString(KEY_AUDIO_QUALITY, "high") ?: "high"
        set(value) = prefs.edit { putString(KEY_AUDIO_QUALITY, value) }

    /** MaskGIT sample steps (16/24/32). Defaults to the engine default 32. */
    var sampleSteps: Int
        get() = prefs.getInt(KEY_SAMPLE_STEPS, DEFAULT_STEPS).takeIf { it in VALID_STEPS } ?: DEFAULT_STEPS
        set(value) = if (value in VALID_STEPS) prefs.edit { putInt(KEY_SAMPLE_STEPS, value) } else Unit

    companion object {
        const val DEFAULT_STEPS = 32
        val VALID_STEPS = setOf(16, 24, 32)

        private const val KEY_LICENCE = "omnivoice_licence_accepted"
        private const val KEY_AUTO_DL = "auto_download_models"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_AUDIO_QUALITY = "audio_quality"
        private const val KEY_SAMPLE_STEPS = "sample_steps"
    }
}
