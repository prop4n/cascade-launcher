package io.github.prop4n.cascade.category

/** What the user picked for one app's icon, overriding the global style. */
sealed class IconChoice {

    /** The app's own icon, in the common rounded square. */
    data object Own : IconChoice()

    /** A generic glyph. */
    data class Glyph(val category: AppCategory) : IconChoice()

    fun encode(): String = when (this) {
        Own -> OWN
        is Glyph -> "$GLYPH_PREFIX${category.name}"
    }

    companion object {
        private const val OWN = "own"
        private const val GLYPH_PREFIX = "glyph:"

        /** Returns null for anything that is not a value written by [encode]. */
        fun decode(text: String): IconChoice? = when {
            text == OWN -> Own
            text.startsWith(GLYPH_PREFIX) ->
                AppCategory.entries.firstOrNull { it.name == text.removePrefix(GLYPH_PREFIX) }?.let(::Glyph)
            else -> null
        }
    }
}
