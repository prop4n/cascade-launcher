package io.github.prop4n.relauncher.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build

object WallpaperReader {

    private const val PALE = 0.5

    /** The wallpaper's main color and whether dark text reads better on it, when the system knows. */
    fun read(context: Context): WallpaperLook {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return WallpaperLook(null, false)
        val colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            ?: return WallpaperLook(null, false)
        val seed = colors.primaryColor.toArgb()
        val darkText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
        } else {
            ColorMath.luminance(seed) > PALE
        }
        return WallpaperLook(seed, darkText)
    }
}
