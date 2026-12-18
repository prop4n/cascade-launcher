package io.github.prop4n.relauncher.icons

import io.github.prop4n.relauncher.core.Text

/** The kinds of app that have a generic glyph. */
enum class Category {
    BANK, WALLET, COIN, SHOPPING, FOOD, MAPS, TRANSPORT, CAR, PLANE, CHAT, PEOPLE, PHONE, MAIL,
    CAMERA, PHOTOS, VIDEO, MUSIC, PODCAST, GAME, NEWS, BOOKS, LEARN, NOTES, CALENDAR, CLOCK,
    WORK, HEALTH, SPORT, HOME, WEATHER, BROWSER, CLOUD, FILES, SECURITY, TOOLS, SETTINGS,
    ASSISTANT, APP,
}

/**
 * Tells what kind of app something is. Android knows only a few kinds and none for banks, so
 * the name and the package do most of the work: a keyword table read in order, then the kind
 * the app declares, then the generic [Category.APP].
 */
object Categories {

    /** Keywords this short must be a whole word: "bus" must not catch "business". */
    private const val WHOLE_WORD_MAX = 4

    private val keywords: List<Pair<Category, List<String>>> = listOf(
        Category.GAME to listOf("game", "games", "jeu", "jeux", "chess", "echecs", "puzzle", "minesweeper", "demineur"),
        Category.BANK to listOf("bank", "banque", "banking", "boursorama", "revolut", "qonto", "n26", "lcl", "fortuneo", "bnp", "banxo", "credit agricole", "caisse d'epargne", "societe generale"),
        Category.COIN to listOf("crypto", "bitcoin", "binance", "coinbase", "ledger", "bitstack"),
        Category.WALLET to listOf("wallet", "pay", "paypal", "lydia", "edenred", "paiement"),
        Category.FOOD to listOf("eats", "deliveroo", "restaurant", "recipe", "recette", "cuisine", "food", "thefork", "too good to go"),
        Category.SHOPPING to listOf("amazon", "aliexpress", "vinted", "leboncoin", "ebay", "shop", "store", "boutique", "shein", "back market", "carrefour"),
        Category.MAPS to listOf("maps", "map", "waze", "mappy", "plans", "gps", "citymapper", "navigation"),
        Category.PLANE to listOf("airbnb", "booking", "skyscanner", "flight", "airline", "voyage", "travel", "yescapa"),
        Category.CAR to listOf("uber", "bolt", "taxi", "blablacar", "parking", "car"),
        Category.TRANSPORT to listOf("sncf", "ratp", "transport", "metro", "bus", "train", "tram", "velo"),
        Category.CHAT to listOf("whatsapp", "telegram", "signal", "messenger", "messages", "sms", "discord", "chat", "slack", "teams"),
        Category.PEOPLE to listOf("facebook", "instagram", "snapchat", "tiktok", "linkedin", "reddit", "bluesky", "twitter", "social"),
        Category.PHONE to listOf("phone", "telephone", "dialer", "contacts"),
        Category.MAIL to listOf("mail", "gmail", "outlook", "courrier"),
        Category.CAMERA to listOf("camera", "appareil photo"),
        Category.PHOTOS to listOf("photos", "photo", "gallery", "galerie", "lightroom"),
        Category.PODCAST to listOf("podcast", "radio", "recorder", "enregistreur", "mic"),
        Category.MUSIC to listOf("music", "musique", "spotify", "deezer", "shazam", "soundcloud", "tidal", "symfonium"),
        Category.VIDEO to listOf("youtube", "netflix", "video", "twitch", "disney", "crunchyroll", "cinema", "vlc", "tv"),
        Category.BOOKS to listOf("books", "livres", "kindle", "kobo", "audible", "lecture"),
        Category.NEWS to listOf("news", "actu", "journal", "presse", "rss"),
        Category.LEARN to listOf("anki", "ankidroid", "duolingo", "busuu", "babbel", "learn", "cours", "quiz"),
        Category.CALENDAR to listOf("calendar", "agenda"),
        Category.CLOCK to listOf("clock", "horloge", "alarm", "reveil", "timer", "minuteur"),
        Category.NOTES to listOf("notes", "keep", "notion", "notebook", "memo"),
        Category.WORK to listOf("docs", "sheets", "slides", "word", "excel", "powerpoint", "office", "zoom", "business", "entrepreneur", "urssaf", "linear"),
        Category.HEALTH to listOf("health", "sante", "doctolib", "ameli", "pharmacie", "sleep", "fitness"),
        Category.SPORT to listOf("sport", "strava", "gym", "basic-fit", "decathlon", "running"),
        Category.HOME to listOf("home", "maison", "smart", "meross"),
        Category.WEATHER to listOf("weather", "meteo"),
        Category.BROWSER to listOf("chrome", "firefox", "browser", "navigateur", "brave", "opera", "edge"),
        Category.SECURITY to listOf("authenticator", "authentificateur", "vpn", "password", "bitwarden", "keepass", "security", "securite"),
        Category.FILES to listOf("files", "fichiers", "drive", "documents"),
        Category.CLOUD to listOf("cloud", "dropbox", "onedrive", "mega"),
        Category.SETTINGS to listOf("settings", "parametres", "reglages"),
        Category.ASSISTANT to listOf("assistant", "gemini", "chatgpt", "claude", "copilot"),
        Category.TOOLS to listOf("calculator", "calculatrice", "scanner", "tools", "outils", "anydesk", "macrodroid", "torch"),
    )

    /** [declared] is ApplicationInfo.category, or null when unknown. */
    fun classify(label: String, packageName: String, declared: Int? = null): Category {
        val text = Text.fold("$label $packageName")
        val words = text.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        keywords.firstOrNull { (_, list) -> list.any { matches(it, text, words) } }?.let { return it.first }
        return when (declared) {
            DECLARED_GAME -> Category.GAME
            DECLARED_AUDIO -> Category.MUSIC
            DECLARED_VIDEO -> Category.VIDEO
            DECLARED_IMAGE -> Category.PHOTOS
            DECLARED_SOCIAL -> Category.PEOPLE
            DECLARED_NEWS -> Category.NEWS
            DECLARED_MAPS -> Category.MAPS
            DECLARED_PRODUCTIVITY -> Category.WORK
            else -> Category.APP
        }
    }

    private fun matches(keyword: String, text: String, words: List<String>) = when {
        keyword.any { !it.isLetterOrDigit() } -> text.contains(keyword)
        keyword.length <= WHOLE_WORD_MAX -> keyword in words
        else -> words.any { it.startsWith(keyword) }
    }

    // ApplicationInfo.CATEGORY_* values, kept as numbers so this stays free of Android.
    private const val DECLARED_GAME = 0
    private const val DECLARED_AUDIO = 1
    private const val DECLARED_VIDEO = 2
    private const val DECLARED_IMAGE = 3
    private const val DECLARED_SOCIAL = 4
    private const val DECLARED_NEWS = 5
    private const val DECLARED_MAPS = 6
    private const val DECLARED_PRODUCTIVITY = 7
}
