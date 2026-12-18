package io.github.prop4n.relauncher.apps

/** Picks which of an app's shortcuts to offer, in the order its developer meant. */
object ShortcutOrder {

    const val LIMIT = 5

    /** Shortcuts declared in the manifest come first, then the ones the app added at runtime; each by rank. */
    fun <T> pick(items: List<T>, declared: (T) -> Boolean, rank: (T) -> Int, limit: Int = LIMIT): List<T> =
        items.sortedWith(compareBy<T>({ !declared(it) }, rank)).take(limit)
}
