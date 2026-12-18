package io.github.prop4n.relauncher.icons

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

/** An installed icon pack, read once: its resources and its appfilter. */
class IconPack private constructor(
    val packageName: String,
    private val resources: Resources,
    val filter: AppFilter,
) {
    /** The pack's own icon for this app, if it has one. */
    fun iconFor(component: ComponentName, densityDpi: Int): Drawable? =
        filter.iconFor(component.packageName, component.className)?.let { drawable(it, densityDpi) }

    fun drawable(name: String, densityDpi: Int): Drawable? {
        @android.annotation.SuppressLint("DiscouragedApi") // Icon packs are only addressable by name.
        val id = resources.getIdentifier(name, "drawable", packageName)
        if (id == 0) return null
        return try {
            resources.getDrawableForDensity(id, densityDpi, null)
        } catch (_: Resources.NotFoundException) {
            null
        }
    }

    companion object {

        /** The intents icon packs answer to, from the launchers that made the format common. */
        private val PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.gau.go.launcherex.theme",
            "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME",
        )

        class Installed(val packageName: String, val label: String)

        fun installed(context: Context): List<Installed> {
            val pm = context.packageManager
            return PACK_ACTIONS.flatMap { action -> pm.queryIntentActivities(Intent(action), 0) }
                .map { it.activityInfo.packageName }
                .distinct()
                .filter { it != context.packageName }
                .map { pkg ->
                    val label = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    } catch (_: PackageManager.NameNotFoundException) {
                        pkg
                    }
                    Installed(pkg, label)
                }
                .sortedBy { it.label.lowercase() }
        }

        /** Reads a pack; null when it is gone or has no readable appfilter. Slow: call off the main thread. */
        fun load(context: Context, packageName: String): IconPack? {
            val resources = try {
                context.packageManager.getResourcesForApplication(packageName)
            } catch (_: PackageManager.NameNotFoundException) {
                return null
            }
            val tags = try {
                readTags(resources, packageName)
            } catch (_: Exception) {
                // A broken appfilter is the pack's problem; the launcher falls back to its own icons.
                return null
            } ?: return null
            return IconPack(packageName, resources, AppFilter.parse(tags.asSequence()))
        }

        private fun readTags(resources: Resources, packageName: String): List<FilterTag>? {
            @android.annotation.SuppressLint("DiscouragedApi")
            val id = resources.getIdentifier("appfilter", "xml", packageName)
            if (id != 0) return resources.getXml(id).use(::tags)
            return try {
                resources.assets.open("appfilter.xml").use { stream ->
                    val parser = Xml.newPullParser()
                    parser.setInput(stream, null)
                    tags(parser)
                }
            } catch (_: java.io.IOException) {
                null
            }
        }

        private fun tags(parser: XmlPullParser): List<FilterTag> = buildList {
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType != XmlPullParser.START_TAG) continue
                val attributes = (0 until parser.attributeCount).associate { parser.getAttributeName(it) to parser.getAttributeValue(it) }
                add(FilterTag(parser.name, attributes))
            }
        }
    }
}
