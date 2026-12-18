package io.github.prop4n.relauncher.home

import io.github.prop4n.relauncher.settings.FavoritesPosition

/** One block of the home screen, in the order the user arranged them. */
sealed interface Block {
    data object Clock : Block

    /** Room that grows to fill the screen, pushing what follows it down. */
    data object Space : Block

    /** A widget stack, known by all its widgets' ids so it survives losing any one of them. */
    data class Stack(val ids: List<Int>) : Block

    /** A pinned app, by its pin key. */
    data class App(val key: String) : Block
}

object HomeLayout {

    const val MAX_SPACES = 3

    /**
     * The blocks to show, from what was saved and what exists now. Blocks whose app was unpinned
     * or whose widgets are gone are dropped; anything new finds a sensible place: the clock on top,
     * new widget stacks before the apps, new apps after the last one. With nothing saved, the
     * layout follows the favorites position.
     */
    fun arrange(saved: List<Block>, pins: List<String>, stacks: List<List<Int>>, position: FavoritesPosition): List<Block> {
        if (saved.isEmpty()) return preset(listOf(Block.Clock) + stacks.map(Block::Stack) + pins.map(Block::App), position)
        val result = mutableListOf<Block>()
        val placedStacks = mutableSetOf<List<Int>>()
        var spaces = 0
        saved.forEach { block ->
            when (block) {
                Block.Clock -> if (Block.Clock !in result) result += block
                Block.Space -> if (spaces < MAX_SPACES) {
                    spaces++
                    result += block
                }
                is Block.App -> if (block.key in pins && block !in result) result += block
                is Block.Stack -> stacks.firstOrNull { live -> live !in placedStacks && live.any { it in block.ids } }?.let { live ->
                    placedStacks += live
                    result += Block.Stack(live)
                }
            }
        }
        if (Block.Clock !in result) result.add(0, Block.Clock)
        stacks.filter { it !in placedStacks }.forEach { stack ->
            val firstApp = result.indexOfFirst { it is Block.App }
            if (firstApp >= 0) result.add(firstApp, Block.Stack(stack)) else result += Block.Stack(stack)
        }
        pins.filter { Block.App(it) !in result }.forEach { key ->
            val lastApp = result.indexOfLast { it is Block.App }
            result.add(if (lastApp >= 0) lastApp + 1 else result.size, Block.App(key))
        }
        return result
    }

    /**
     * The same blocks with spaces set for a favorites position: none at the top, one under the
     * clock to bring the rest down to the thumb, or one on each side to center it.
     */
    fun preset(blocks: List<Block>, position: FavoritesPosition): List<Block> {
        val rest = blocks.filter { it != Block.Space }.toMutableList()
        val clockFirst = rest.firstOrNull() == Block.Clock
        val head = if (clockFirst) 1 else 0
        when (position) {
            FavoritesPosition.TOP -> Unit
            FavoritesPosition.BOTTOM -> rest.add(head, Block.Space)
            FavoritesPosition.MIDDLE -> {
                rest.add(head, Block.Space)
                rest.add(Block.Space)
            }
        }
        return rest
    }

    fun move(blocks: List<Block>, from: Int, to: Int): List<Block> {
        if (from !in blocks.indices || to !in blocks.indices) return blocks
        return blocks.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun encode(blocks: List<Block>): String = blocks.joinToString("\n") {
        when (it) {
            Block.Clock -> "clock"
            Block.Space -> "space"
            is Block.Stack -> "stack:" + it.ids.joinToString(",")
            is Block.App -> "app:" + it.key
        }
    }

    fun decode(text: String?): List<Block> = text.orEmpty().split("\n").mapNotNull { line ->
        when {
            line == "clock" -> Block.Clock
            line == "space" -> Block.Space
            line.startsWith("stack:") -> line.removePrefix("stack:").split(",").mapNotNull { it.toIntOrNull() }
                .takeIf { it.isNotEmpty() }?.let(Block::Stack)
            line.startsWith("app:") && line.length > 4 -> Block.App(line.removePrefix("app:"))
            else -> null
        }
    }
}
