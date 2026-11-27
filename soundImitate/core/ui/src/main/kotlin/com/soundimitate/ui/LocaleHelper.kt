package com.soundimitate.ui

import android.app.Activity
import com.soundimitate.data.storage.PreferencesHelper
import java.util.Locale

/**
 * Applies the user-chosen language (zh, the default, or en) to the Activity
 * before any Compose content is built. Does not recreate the Activity — it
 * mutates the live Resources configuration in place.
 */
object LocaleHelper {
    fun targetLocale(appLanguage: String): Locale =
        if (appLanguage == "en") Locale.ENGLISH else Locale.SIMPLIFIED_CHINESE

    /** Returns true if the configuration was changed (caller proceeds to compose content). */
    fun ensureLocale(activity: Activity): Boolean {
        val prefs = PreferencesHelper(activity)
        val target = targetLocale(prefs.appLanguage)
        val resources = activity.resources
        val config = resources.configuration
        val current = if (config.locales.size() > 0) config.locales[0] else null
        if (current == target) return false
        config.setLocale(target)
        resources.updateConfiguration(config, resources.displayMetrics)
        return true
    }
}
