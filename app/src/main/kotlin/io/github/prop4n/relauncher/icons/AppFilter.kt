package io.github.prop4n.relauncher.icons

/** One start tag of an icon pack's appfilter.xml: its name and attributes. */
data class FilterTag(val name: String, val attributes: Map<String, String>)

/**
 * What an icon pack declares: an icon for each app it covers, and, for the others, backgrounds,
 * a mask, an overlay and a scale to dress the app's own icon in the pack's style.
 */
data class AppFilter(
    /** Drawable names by component, as "package/full.ClassName". */
    val icons: Map<String, String>,
    val backs: List<String> = emptyList(),
    val mask: String? = null,
    val upon: String? = null,
    val scale: Float = 1f,
) {
    fun iconFor(packageName: String, className: String): String? = icons["$packageName/$className"]

    /** Whether apps the pack does not cover can still be drawn in its style. */
    val dressesOthers: Boolean get() = backs.isNotEmpty()

    /** The same background for the same app every time, picked from the pack's few. */
    fun backFor(packageName: String): String? =
        if (backs.isEmpty()) null else backs[Math.floorMod(packageName.hashCode(), backs.size)]

    companion object {

        /** Reads the tags of an appfilter.xml, in document order. Unknown tags are skipped. */
        fun parse(tags: Sequence<FilterTag>): AppFilter {
            val icons = LinkedHashMap<String, String>()
            val backs = mutableListOf<String>()
            var mask: String? = null
            var upon: String? = null
            var scale = 1f
            tags.forEach { tag ->
                when (tag.name) {
                    "item" -> {
                        val component = tag.attributes["component"]?.let(::component)
                        val drawable = tag.attributes["drawable"]?.trim()
                        if (component != null && !drawable.isNullOrEmpty()) icons.putIfAbsent(component, drawable)
                    }
                    "iconback" -> backs += images(tag)
                    "iconmask" -> mask = images(tag).firstOrNull() ?: mask
                    "iconupon" -> upon = images(tag).firstOrNull() ?: upon
                    "scale" -> scale = tag.attributes["factor"]?.toFloatOrNull()?.takeIf { it > 0f } ?: scale
                }
            }
            return AppFilter(icons, backs, mask, upon, scale)
        }

        /** img1, img2… in order. */
        private fun images(tag: FilterTag): List<String> =
            tag.attributes.filterKeys { it.startsWith("img") }
                .toSortedMap(compareBy { it.removePrefix("img").toIntOrNull() ?: Int.MAX_VALUE })
                .values.map { it.trim() }.filter { it.isNotEmpty() }

        /**
         * "ComponentInfo{com.app/com.app.Main}" or "ComponentInfo{com.app/.Main}" as
         * "com.app/com.app.Main"; anything else is not a component.
         */
        fun component(raw: String): String? {
            val inner = raw.trim().removePrefix("ComponentInfo{").removeSuffix("}")
            val slash = inner.indexOf('/')
            if (slash <= 0 || slash == inner.length - 1) return null
            val pkg = inner.substring(0, slash).trim()
            val cls = inner.substring(slash + 1).trim()
            return "$pkg/${if (cls.startsWith(".")) pkg + cls else cls}"
        }
    }
}
