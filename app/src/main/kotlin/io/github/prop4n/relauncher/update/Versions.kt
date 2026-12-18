package io.github.prop4n.relauncher.update

/** Release versions as tagged: "v1.4.2" or "1.4.2", with an optional "-beta" style suffix. */
object Versions {

    private const val DEV_SUFFIX = "-dev"

    /** The numbers of a version, or null when it is not one ("0.0.0-dev" builds are not releases). */
    fun parse(text: String): List<Int>? {
        val core = text.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')
        val parts = core.split('.').map { it.toIntOrNull() ?: return null }
        return parts.takeIf { it.isNotEmpty() && it.size <= 3 }
    }

    /**
     * Whether [latest] is a newer release than [current]. Development builds ("-dev") never ask
     * for an update, and anything unreadable is never newer.
     */
    fun isNewer(latest: String, current: String): Boolean {
        if (current.endsWith(DEV_SUFFIX)) return false
        val a = parse(latest) ?: return false
        val b = parse(current) ?: return false
        val width = maxOf(a.size, b.size)
        for (i in 0 until width) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
