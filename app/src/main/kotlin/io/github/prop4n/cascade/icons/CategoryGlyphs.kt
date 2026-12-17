package io.github.prop4n.cascade.icons

import io.github.prop4n.cascade.R
import io.github.prop4n.cascade.category.AppCategory

/** The drawable of each category glyph. An exhaustive `when`, so a new category cannot be forgotten. */
internal fun AppCategory.drawableRes(): Int = when (this) {
    AppCategory.BANK -> R.drawable.ic_cat_bank
    AppCategory.WALLET -> R.drawable.ic_cat_wallet
    AppCategory.COIN -> R.drawable.ic_cat_coin
    AppCategory.SHOPPING -> R.drawable.ic_cat_shopping
    AppCategory.FOOD -> R.drawable.ic_cat_food
    AppCategory.MAPS -> R.drawable.ic_cat_maps
    AppCategory.TRANSPORT -> R.drawable.ic_cat_transport
    AppCategory.CAR -> R.drawable.ic_cat_car
    AppCategory.PLANE -> R.drawable.ic_cat_plane
    AppCategory.CHAT -> R.drawable.ic_cat_chat
    AppCategory.PEOPLE -> R.drawable.ic_cat_people
    AppCategory.PHONE -> R.drawable.ic_cat_phone
    AppCategory.MAIL -> R.drawable.ic_cat_mail
    AppCategory.CAMERA -> R.drawable.ic_cat_camera
    AppCategory.PHOTOS -> R.drawable.ic_cat_photos
    AppCategory.VIDEO -> R.drawable.ic_cat_video
    AppCategory.MUSIC -> R.drawable.ic_cat_music
    AppCategory.PODCAST -> R.drawable.ic_cat_podcast
    AppCategory.GAME -> R.drawable.ic_cat_game
    AppCategory.NEWS -> R.drawable.ic_cat_news
    AppCategory.BOOKS -> R.drawable.ic_cat_books
    AppCategory.LEARN -> R.drawable.ic_cat_learn
    AppCategory.NOTES -> R.drawable.ic_cat_notes
    AppCategory.CALENDAR -> R.drawable.ic_cat_calendar
    AppCategory.CLOCK -> R.drawable.ic_cat_clock
    AppCategory.WORK -> R.drawable.ic_cat_work
    AppCategory.HEALTH -> R.drawable.ic_cat_health
    AppCategory.SPORT -> R.drawable.ic_cat_sport
    AppCategory.HOME -> R.drawable.ic_cat_home
    AppCategory.WEATHER -> R.drawable.ic_cat_weather
    AppCategory.BROWSER -> R.drawable.ic_cat_browser
    AppCategory.CLOUD -> R.drawable.ic_cat_cloud
    AppCategory.FILES -> R.drawable.ic_cat_files
    AppCategory.SECURITY -> R.drawable.ic_cat_security
    AppCategory.TOOLS -> R.drawable.ic_cat_tools
    AppCategory.SETTINGS -> R.drawable.ic_cat_settings
    AppCategory.ASSISTANT -> R.drawable.ic_cat_assistant
    AppCategory.APP -> R.drawable.ic_cat_app
}
