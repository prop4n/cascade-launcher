package io.github.prop4n.cascade.theme

import io.github.prop4n.cascade.settings.ThemePalette
import io.github.prop4n.cascade.settings.TileStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TilePaintTest {

    private val palette = Palettes.of(ThemePalette.MIST, night = true)

    @Test
    fun aFilledTileHasASolidFillAndAContrastingGlyph() {
        val paint = TilePaint.of(TileStyle.FILLED, palette)
        assertEquals(palette.badge, paint.fill)
        assertEquals(palette.onBadge, paint.glyph)
    }

    @Test
    fun aSoftTileIsFainterThanAFilledOne() {
        val soft = TilePaint.of(TileStyle.SOFT, palette)
        assertEquals(0x33, soft.fill ushr 24)
        assertEquals(0xFF, soft.glyph ushr 24)
    }

    @Test
    fun anOutlinedTileHasNoFillButAStroke() {
        val outline = TilePaint.of(TileStyle.OUTLINE, palette)
        assertEquals(0, outline.fill)
        assertNotEquals(0, outline.stroke)
        assertEquals(1.5f, outline.strokeDp, 0f)
    }

    @Test
    fun aGlyphAloneHasNothingAroundIt() {
        val bare = TilePaint.of(TileStyle.NONE, palette)
        assertEquals(0, bare.fill)
        assertEquals(0, bare.stroke)
    }

    @Test
    fun aBareGlyphIsDrawnLargerThanOneInATile() {
        val bare = TilePaint.of(TileStyle.NONE, palette)
        val filled = TilePaint.of(TileStyle.FILLED, palette)
        assertEquals(true, bare.glyphInset < filled.glyphInset)
    }
}
