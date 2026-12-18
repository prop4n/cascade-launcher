package io.github.prop4n.relauncher.icons

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AppGlyphsTest {

    @Test
    fun wellKnownAppsHaveTheirOwnGlyph() {
        assertNotNull(AppGlyphs.of("com.discord"))
        assertNotNull(AppGlyphs.of("com.waze"))
    }

    @Test
    fun otherAppsFallBackToTheirCategory() {
        assertNull(AppGlyphs.of("com.example.unknown"))
    }
}
