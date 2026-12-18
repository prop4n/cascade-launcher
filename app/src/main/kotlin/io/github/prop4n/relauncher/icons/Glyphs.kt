package io.github.prop4n.relauncher.icons

import io.github.prop4n.relauncher.R

/** The line drawing of each category. Exhaustive, so a new category cannot ship without one. */
fun Category.glyph(): Int = when (this) {
    Category.BANK -> R.drawable.ic_cat_bank
    Category.WALLET -> R.drawable.ic_cat_wallet
    Category.COIN -> R.drawable.ic_cat_coin
    Category.SHOPPING -> R.drawable.ic_cat_shopping
    Category.FOOD -> R.drawable.ic_cat_food
    Category.MAPS -> R.drawable.ic_cat_maps
    Category.TRANSPORT -> R.drawable.ic_cat_transport
    Category.CAR -> R.drawable.ic_cat_car
    Category.PLANE -> R.drawable.ic_cat_plane
    Category.CHAT -> R.drawable.ic_cat_chat
    Category.PEOPLE -> R.drawable.ic_cat_people
    Category.PHONE -> R.drawable.ic_cat_phone
    Category.MAIL -> R.drawable.ic_cat_mail
    Category.CAMERA -> R.drawable.ic_cat_camera
    Category.PHOTOS -> R.drawable.ic_cat_photos
    Category.VIDEO -> R.drawable.ic_cat_video
    Category.MUSIC -> R.drawable.ic_cat_music
    Category.PODCAST -> R.drawable.ic_cat_podcast
    Category.GAME -> R.drawable.ic_cat_game
    Category.NEWS -> R.drawable.ic_cat_news
    Category.BOOKS -> R.drawable.ic_cat_books
    Category.LEARN -> R.drawable.ic_cat_learn
    Category.NOTES -> R.drawable.ic_cat_notes
    Category.CALENDAR -> R.drawable.ic_cat_calendar
    Category.CLOCK -> R.drawable.ic_cat_clock
    Category.WORK -> R.drawable.ic_cat_work
    Category.HEALTH -> R.drawable.ic_cat_health
    Category.SPORT -> R.drawable.ic_cat_sport
    Category.HOME -> R.drawable.ic_cat_home
    Category.WEATHER -> R.drawable.ic_cat_weather
    Category.BROWSER -> R.drawable.ic_cat_browser
    Category.CLOUD -> R.drawable.ic_cat_cloud
    Category.FILES -> R.drawable.ic_cat_files
    Category.SECURITY -> R.drawable.ic_cat_security
    Category.TOOLS -> R.drawable.ic_cat_tools
    Category.SETTINGS -> R.drawable.ic_cat_settings
    Category.ASSISTANT -> R.drawable.ic_cat_assistant
    Category.APP -> R.drawable.ic_cat_app
}
