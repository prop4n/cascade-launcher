package io.github.prop4n.relauncher.settings

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * The language reLauncher is shown in: the phone's, or one picked for this app alone. Picking
 * one goes through the system (Android 13 and later), which keeps it and redraws the app.
 */
object Languages {

    /** The translations shipped, by language tag; keep in step with the values-xx folders. */
    val SUPPORTED = listOf("en", "fr")

    fun canChoose(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** The tag picked for the app, or null when it follows the phone. */
    fun current(context: Context): String? {
        if (!canChoose()) return null
        val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
        return if (locales.isEmpty) null else locales[0].language
    }

    fun choose(context: Context, tag: String?) {
        if (!canChoose()) return
        context.getSystemService(LocaleManager::class.java).applicationLocales =
            if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
    }

    /** A language's name in that language, as language pickers show them: "English", "Français". */
    fun nameOf(tag: String): String {
        val locale = Locale.forLanguageTag(tag)
        return locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
    }
}
