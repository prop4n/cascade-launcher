package io.github.prop4n.cascade.category

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconChoiceTest {

    @Test
    fun everyChoiceSurvivesAnEncodeDecodeRoundTrip() {
        val choices = listOf(IconChoice.Own) + AppCategory.entries.map { IconChoice.Glyph(it) }
        choices.forEach { assertEquals(it, IconChoice.decode(it.encode())) }
    }

    @Test
    fun unknownTextDecodesToNull() {
        assertNull(IconChoice.decode(""))
        assertNull(IconChoice.decode("glyph:NOPE"))
        assertNull(IconChoice.decode("something"))
    }
}
