package io.github.prop4n.cascade.home

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.PopupMenu
import android.widget.Toast
import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.apps.AppEntry
import io.github.prop4n.cascade.apps.AppRepository
import io.github.prop4n.cascade.drawer.DrawerView
import io.github.prop4n.cascade.settings.Settings
import io.github.prop4n.cascade.settings.SharedPrefsStore
import io.github.prop4n.cascade.settings.ThemeMode
import io.github.prop4n.cascade.theme.Palette
import kotlin.math.abs

class HomeActivity : Activity() {

    private lateinit var repository: AppRepository
    private lateinit var settings: Settings
    private lateinit var favorites: FavoritesView
    private lateinit var drawer: DrawerView
    private lateinit var gestures: GestureDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = AppRepository(this)
        settings = Settings(SharedPrefsStore(this))

        favorites = FavoritesView(this, repository::launch) { entry, anchor -> showMenu(entry, anchor) }
        drawer = DrawerView(
            this,
            ::launchFromDrawer,
            { entry, anchor -> showMenu(entry, anchor) },
            { open -> favorites.visibility = if (open) View.INVISIBLE else View.VISIBLE },
        )

        val root = FrameLayout(this).apply {
            addView(favorites, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ))
            addView(drawer, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ))
            setOnLongClickListener {
                showThemeDialog()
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

    private fun palette(): Palette {
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        return Palette.resolve(settings.themeMode, night)
    }

    private fun render() {
        val palette = palette()
        favorites.submit(settings.favorites.mapNotNull(repository::find), palette)
        drawer.setPalette(palette)
    }

    private fun launchFromDrawer(entry: AppEntry) {
        repository.launch(entry)
        drawer.close()
    }

    private fun showMenu(entry: AppEntry, anchor: View) {
        val pinned = entry.key in settings.favorites
        PopupMenu(this, anchor).apply {
            menu.add(if (pinned) R.string.unpin else R.string.pin)
            setOnMenuItemClickListener {
                when {
                    pinned -> settings.removeFavorite(entry.key)
                    !settings.addFavorite(entry.key) ->
                        Toast.makeText(this@HomeActivity, R.string.home_full, Toast.LENGTH_SHORT).show()
                }
                true
            }
            show()
        }
    }

    private fun showThemeDialog() {
        val modes = ThemeMode.entries
        val labels = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark),
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.theme_title)
            .setSingleChoiceItems(labels, modes.indexOf(settings.themeMode)) { dialog, which ->
                settings.themeMode = modes[which]
                dialog.dismiss()
            }
            .show()
    }
}
