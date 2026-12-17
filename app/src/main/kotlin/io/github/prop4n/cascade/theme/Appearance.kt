package io.github.prop4n.cascade.theme

import android.graphics.Typeface
import android.os.Build
import io.github.prop4n.cascade.settings.FavoritesPosition
import io.github.prop4n.cascade.settings.FontFamily
import io.github.prop4n.cascade.settings.IconStyle
import io.github.prop4n.cascade.settings.Settings
import io.github.prop4n.cascade.settings.TextAlignment
import io.github.prop4n.cascade.settings.TextCase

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
) {
    companion object {
        fun from(settings: Settings, systemIsNight: Boolean) = Appearance(
            palette = Palette.resolve(settings.themeMode, systemIsNight),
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
