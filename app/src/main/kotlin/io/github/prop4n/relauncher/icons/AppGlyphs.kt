package io.github.prop4n.relauncher.icons

import io.github.prop4n.relauncher.R

/**
 * Line glyphs for well-known apps, drawn after their own logos the way themed icons are, so
 * these apps stay recognizable in the Glyphs style. Every other app gets its category's glyph.
 */
object AppGlyphs {

    private val glyphs = mapOf(
        "com.airbnb.android" to R.drawable.ic_app_com_airbnb_android,
        "com.amazon.mShop.android.shopping" to R.drawable.ic_app_com_amazon_mshop_android_shopping,
        "com.android.chrome" to R.drawable.ic_app_com_android_chrome,
        "com.android.settings" to R.drawable.ic_app_com_android_settings,
        "com.android.vending" to R.drawable.ic_app_com_android_vending,
        "com.binance.dev" to R.drawable.ic_app_com_binance_dev,
        "com.booking" to R.drawable.ic_app_com_booking,
        "com.crunchyroll.crunchyroid" to R.drawable.ic_app_com_crunchyroll_crunchyroid,
        "com.discord" to R.drawable.ic_app_com_discord,
        "com.duolingo" to R.drawable.ic_app_com_duolingo,
        "com.github.android" to R.drawable.ic_app_com_github_android,
        "com.google.android.GoogleCamera" to R.drawable.ic_app_com_google_android_googlecamera,
        "com.google.android.apps.bard" to R.drawable.ic_app_com_google_android_apps_bard,
        "com.google.android.apps.docs" to R.drawable.ic_app_com_google_android_apps_docs,
        "com.google.android.apps.maps" to R.drawable.ic_app_com_google_android_apps_maps,
        "com.google.android.apps.messaging" to R.drawable.ic_app_com_google_android_apps_messaging,
        "com.google.android.apps.photos" to R.drawable.ic_app_com_google_android_apps_photos,
        "com.google.android.apps.translate" to R.drawable.ic_app_com_google_android_apps_translate,
        "com.google.android.apps.walletnfcrel" to R.drawable.ic_app_com_google_android_apps_walletnfcrel,
        "com.google.android.apps.weather" to R.drawable.ic_app_com_google_android_apps_weather,
        "com.google.android.apps.youtube.music" to R.drawable.ic_app_com_google_android_apps_youtube_music,
        "com.google.android.calculator" to R.drawable.ic_app_com_google_android_calculator,
        "com.google.android.calendar" to R.drawable.ic_app_com_google_android_calendar,
        "com.google.android.contacts" to R.drawable.ic_app_com_google_android_contacts,
        "com.google.android.deskclock" to R.drawable.ic_app_com_google_android_deskclock,
        "com.google.android.dialer" to R.drawable.ic_app_com_google_android_dialer,
        "com.google.android.gm" to R.drawable.ic_app_com_google_android_gm,
        "com.google.android.googlequicksearchbox" to R.drawable.ic_app_com_google_android_googlequicksearchbox,
        "com.google.android.keep" to R.drawable.ic_app_com_google_android_keep,
        "com.google.android.youtube" to R.drawable.ic_app_com_google_android_youtube,
        "com.instagram.android" to R.drawable.ic_app_com_instagram_android,
        "com.letterboxd.letterboxd" to R.drawable.ic_app_com_letterboxd_letterboxd,
        "com.linkedin.android" to R.drawable.ic_app_com_linkedin_android,
        "com.md.mcdonalds.gomcdo" to R.drawable.ic_app_com_md_mcdonalds_gomcdo,
        "com.microsoft.office.outlook" to R.drawable.ic_app_com_microsoft_office_outlook,
        "com.microsoft.teams" to R.drawable.ic_app_com_microsoft_teams,
        "com.netflix.mediaclient" to R.drawable.ic_app_com_netflix_mediaclient,
        "com.pinterest" to R.drawable.ic_app_com_pinterest,
        "com.reddit.frontpage" to R.drawable.ic_app_com_reddit_frontpage,
        "com.revolut.revolut" to R.drawable.ic_app_com_revolut_revolut,
        "com.snapchat.android" to R.drawable.ic_app_com_snapchat_android,
        "com.spotify.music" to R.drawable.ic_app_com_spotify_music,
        "com.strava" to R.drawable.ic_app_com_strava,
        "com.tailscale.ipn" to R.drawable.ic_app_com_tailscale_ipn,
        "com.termux" to R.drawable.ic_app_com_termux,
        "com.twitter.android" to R.drawable.ic_app_com_twitter_android,
        "com.ubercab" to R.drawable.ic_app_com_ubercab,
        "com.ubercab.eats" to R.drawable.ic_app_com_ubercab_eats,
        "com.waze" to R.drawable.ic_app_com_waze,
        "com.whatsapp" to R.drawable.ic_app_com_whatsapp,
        "com.x8bit.bitwarden" to R.drawable.ic_app_com_x8bit_bitwarden,
        "fr.leboncoin" to R.drawable.ic_app_fr_leboncoin,
        "fr.vinted" to R.drawable.ic_app_fr_vinted,
        "org.fdroid.fdroid" to R.drawable.ic_app_org_fdroid_fdroid,
        "org.telegram.messenger" to R.drawable.ic_app_org_telegram_messenger,
        "org.wikipedia" to R.drawable.ic_app_org_wikipedia,
        "tv.twitch.android.app" to R.drawable.ic_app_tv_twitch_android_app,
        "us.zoom.videomeetings" to R.drawable.ic_app_us_zoom_videomeetings,
        "xyz.blueskyweb.app" to R.drawable.ic_app_xyz_blueskyweb_app,
    )

    fun of(packageName: String): Int? = glyphs[packageName]
}
