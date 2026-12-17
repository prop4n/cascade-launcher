package io.github.prop4n.cascade.home

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.apps.AppRepository
import io.github.prop4n.cascade.drawer.DrawerView
import io.github.prop4n.cascade.icons.IconLoader
import io.github.prop4n.cascade.prefsui.SettingsActivity
import io.github.prop4n.cascade.settings.Settings
import io.github.prop4n.cascade.settings.SharedPrefsStore
import io.github.prop4n.cascade.sheet.SheetMenu
import io.github.prop4n.cascade.theme.Appearance
import kotlin.math.abs

class HomeActivity : Activity() {

    private lateinit var repository: AppRepository
    private lateinit var settings: Settings
    private lateinit var icons: IconLoader
    private lateinit var favorites: FavoritesView
    private lateinit var drawer: DrawerView
    private lateinit var gestures: GestureDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = AppRepository(this)
        settings = Settings(SharedPrefsStore(this))
        icons = IconLoader(this)

        favorites = FavoritesView(this, icons, repository::launch) { entry, _ -> showAppMenu(entry) }
        drawer = DrawerView(
            this,
            onLaunch = ::launchFromDrawer,
            onLongClick = { entry, _ -> showAppMenu(entry) },
            onOpenChanged = { open -> favorites.visibility = if (open) View.INVISIBLE else View.VISIBLE },
            onMenu = ::showHomeMenu,
            icons = icons,
        )

        val root = FrameLayout(this).apply {
            val fill = ViewGroup.LayoutParams.MATCH_PARENT
            addView(favorites, FrameLayout.LayoutParams(fill, fill))
            addView(drawer, FrameLayout.LayoutParams(fill, fill))
            setOnLongClickListener {
                showHomeMenu()
                true
            }
        }
        setContentView(root)

        gestures = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 == null) return false
                val dy = e2.y - e1.y
                if (abs(dy) < abs(e2.x - e1.x)) return false
                if (dy < 0 && !drawer.isOpen) {
                    drawer.open()
                    return true
                }
                if (dy > 0 && drawer.isOpen && drawer.isScrolledToTop) {
                    drawer.close()
                    return true
                }
                return false
            }
        })

        settings.addListener { render() }
        repository.addListener { apps ->
            drawer.submit(apps)
            render()
        }
        render()
        repository.start()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        gestures.onTouchEvent(event)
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
        drawer.close()
    }

    override fun onDestroy() {
        repository.stop()
        super.onDestroy()
    }

    private fun appearance(): Appearance {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        return Appearance.from(settings, night)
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
        val info = SheetMenu.Item(R.drawable.ic_info, getString(R.string.app_info)) { repository.showAppInfo(entry) }
        SheetMenu(this, appearance.palette).show(
            entry.label,
            icons.load(entry, appearance, sizeDp = MENU_ICON_DP),
            listOf(pin, info),
        )
    }

    private fun showHomeMenu() {
        val settingsItem = SheetMenu.Item(R.drawable.ic_settings, getString(R.string.menu_settings)) {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        SheetMenu(this, appearance().palette).show(getString(R.string.app_name), null, listOf(settingsItem))
    }

    private companion object {
        const val MENU_ICON_DP = 40
    }
}
