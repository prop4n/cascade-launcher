package io.github.prop4n.cascade.theme

import android.graphics.Typeface
import android.os.Build
import io.github.prop4n.cascade.settings.FavoritesPosition
import io.github.prop4n.cascade.settings.FontFamily
import io.github.prop4n.cascade.settings.IconStyle
import io.github.prop4n.cascade.settings.Settings
import io.github.prop4n.cascade.settings.TextAlignment
import io.github.prop4n.cascade.settings.TextCase
import io.github.prop4n.cascade.settings.TileShape
import io.github.prop4n.cascade.settings.TileStyle

/** Everything a view needs to draw itself, resolved once from [Settings]. */
data class Appearance(
    val palette: Palette,
    val typeface: Typeface,
    val letterSpacingEm: Float,
    val textCase: TextCase,
    val favoritesSizeSp: Int,
    val drawerSizeSp: Int,
    val rowHeightDp: Int,
    val sideMarginDp: Int,
    val alignment: TextAlignment,
    val position: FavoritesPosition,
    val iconStyle: IconStyle,
    val iconSizeDp: Int,
    val showClock: Boolean,
    val tileStyle: TileStyle,
    val tileShape: TileShape,
) {
    companion object {
        fun from(settings: Settings, systemIsNight: Boolean, seed: WallpaperSeed? = null) = Appearance(
            palette = Palette.resolve(settings.themeMode, systemIsNight, settings.themePalette, seed),
            typeface = typeface(settings.fontFamily, settings.fontWeight),
            letterSpacingEm = settings.letterSpacingPercent / 100f,
            textCase = settings.textCase,
            favoritesSizeSp = settings.favoritesTextSizeSp,
            drawerSizeSp = settings.drawerTextSizeSp,
            rowHeightDp = settings.rowHeightDp,
            sideMarginDp = settings.sideMarginDp,
            alignment = settings.textAlignment,
            position = settings.favoritesPosition,
            iconStyle = settings.iconStyle,
            iconSizeDp = settings.iconSizeDp,
            showClock = settings.showClock,
            tileStyle = settings.tileStyle,
            tileShape = settings.tileShape,
        )

        private fun typeface(family: FontFamily, weight: Int): Typeface {
            val base = Typeface.create(family.systemName, Typeface.NORMAL)
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Typeface.create(base, weight, false)
            } else {
                Typeface.create(base, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
            }
        }
    }
}
