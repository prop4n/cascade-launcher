package io.github.prop4n.cascade.home

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.apps.AppRepository
import io.github.prop4n.cascade.category.AppCategory
import io.github.prop4n.cascade.drawer.DrawerMotion
import io.github.prop4n.cascade.drawer.DrawerView
import io.github.prop4n.cascade.icons.IconLoader
import io.github.prop4n.cascade.prefsui.SettingsActivity
import io.github.prop4n.cascade.settings.Settings
import io.github.prop4n.cascade.settings.SharedPrefsStore
import io.github.prop4n.cascade.sheet.SheetMenu
import io.github.prop4n.cascade.settings.ThemePalette
import io.github.prop4n.cascade.theme.Appearance
import io.github.prop4n.cascade.theme.WallpaperSeeds

class HomeActivity : Activity() {

    private lateinit var repository: AppRepository
    private lateinit var settings: Settings
    private lateinit var icons: IconLoader
    private lateinit var favorites: FavoritesView
    private lateinit var drawer: DrawerView
    private lateinit var dragHandler: DrawerDragHandler
    private lateinit var root: FrameLayout
    private var sheet: SheetMenu? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = AppRepository(this)
        settings = Settings(SharedPrefsStore(this))
        icons = IconLoader(this, settings::iconChoice)

        favorites = FavoritesView(this, icons, repository::launch) { entry, _ -> showAppMenu(entry) }
        drawer = DrawerView(
            this,
            onLaunch = ::launchFromDrawer,
            onLongClick = { entry, _ -> showAppMenu(entry) },
            onMenu = ::showHomeMenu,
            icons = icons,
        )

        root = FrameLayout(this).apply {
            val fill = ViewGroup.LayoutParams.MATCH_PARENT
            addView(favorites, FrameLayout.LayoutParams(fill, fill))
            addView(drawer, FrameLayout.LayoutParams(fill, fill))
            setOnLongClickListener {
                showHomeMenu()
                true
            }
        }
        setContentView(root)

        val shiftPx = HOME_SHIFT_DP * resources.displayMetrics.density
        drawer.onProgress = { p ->
            favorites.alpha = DrawerMotion.homeAlpha(p)
            favorites.translationY = DrawerMotion.homeShift(p) * shiftPx
        }
        dragHandler = DrawerDragHandler(this, drawer) { event ->
            val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
        }

        settings.addListener { render() }
        repository.addListener { apps ->
            drawer.submit(apps)
            render()
        }
        render()
        repository.start()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (sheet?.isShowing == true) return super.dispatchTouchEvent(event)
        if (dragHandler.onTouch(event)) return true
        return super.dispatchTouchEvent(event)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        drawer.close()
    }

    @Deprecated("Back only closes the drawer; a launcher has nowhere else to go.")
    override fun onBackPressed() {
        if (sheet?.isShowing == true) sheet?.dismiss() else drawer.close()
    }

    override fun onDestroy() {
        repository.stop()
        super.onDestroy()
    }

    private fun appearance(): Appearance {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val seed = if (settings.themePalette == ThemePalette.WALLPAPER) WallpaperSeeds.read(this) else null
        return Appearance.from(settings, night, seed)
    }

    private fun render() {
        val appearance = appearance()
        favorites.submit(settings.favorites.mapNotNull(repository::find), appearance)
        drawer.setAppearance(appearance)
    }

    private fun launchFromDrawer(entry: AppEntry) {
        repository.launch(entry)
        drawer.close()
    }

    private fun showAppMenu(entry: AppEntry) {
        val appearance = appearance()
        val pinned = entry.key in settings.favorites
        val pin = if (pinned) {
            SheetMenu.Item(R.drawable.ic_star_off, getString(R.string.unpin)) { settings.removeFavorite(entry.key) }
        } else {
            SheetMenu.Item(R.drawable.ic_star, getString(R.string.pin)) {
                if (!settings.addFavorite(entry.key)) {
                    Toast.makeText(this, R.string.home_full, Toast.LENGTH_SHORT).show()
                }
            }
        }
        val change = SheetMenu.Item(R.drawable.ic_apps, getString(R.string.change_icon)) { showIconPicker(entry) }
        val info = SheetMenu.Item(R.drawable.ic_info, getString(R.string.app_info)) { repository.showAppInfo(entry) }
        openSheet(appearance).show(
            entry.label,
            icons.load(entry, appearance, sizeDp = MENU_ICON_DP),
            listOf(pin, change, info),
        )
    }

    private fun showIconPicker(entry: AppEntry) {
        val appearance = appearance()
        val glyphs = AppCategory.entries.map { it to icons.glyph(it, appearance, SheetMenu.glyphTilePx(root)) }
        openSheet(appearance).showIconPicker(
            entry.label,
            icons.load(entry, appearance, sizeDp = MENU_ICON_DP),
            settings.iconChoice(entry.key),
            glyphs,
        ) { choice -> settings.setIconChoice(entry.key, choice) }
    }

    private fun showHomeMenu() {
        val settingsItem = SheetMenu.Item(R.drawable.ic_settings, getString(R.string.menu_settings)) {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        openSheet(appearance()).show(getString(R.string.app_name), null, listOf(settingsItem))
    }

    private fun openSheet(appearance: Appearance): SheetMenu =
        SheetMenu(root, appearance.palette).also { sheet = it }

    private companion object {
        const val MENU_ICON_DP = 40
        const val HOME_SHIFT_DP = 48
    }
}
