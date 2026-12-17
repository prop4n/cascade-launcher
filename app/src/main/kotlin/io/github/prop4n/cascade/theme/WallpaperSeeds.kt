package io.github.prop4n.cascade.theme

import android.app.WallpaperManager
import android.content.Context
import android.os.Build

object WallpaperSeeds {

    /** The wallpaper's dominant colors, or null where the system cannot tell (before Android 8.1). */
    fun read(context: Context): WallpaperSeed? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        val colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            ?: return null
        return WallpaperSeed(colors.primaryColor.toArgb(), colors.secondaryColor?.toArgb())
    }
}
