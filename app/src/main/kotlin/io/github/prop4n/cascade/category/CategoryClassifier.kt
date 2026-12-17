package io.github.prop4n.cascade.category

import io.github.prop4n.cascade.search.AppSearch

/**
 * Guesses which glyph suits an app. Android only knows a handful of categories and has none
 * for banks, so the name and the package carry most of the work: a keyword table, then the
 * category the app declares, then the generic app glyph.
 */
object CategoryClassifier {

    // Values of ApplicationInfo.CATEGORY_*, kept as numbers so this stays free of Android.
    private const val DECLARED_GAME = 0
    private const val DECLARED_AUDIO = 1
    private const val DECLARED_VIDEO = 2
    private const val DECLARED_IMAGE = 3
    private const val DECLARED_SOCIAL = 4
    private const val DECLARED_NEWS = 5
    private const val DECLARED_MAPS = 6
    private const val DECLARED_PRODUCTIVITY = 7

    /** Keywords this short must match a whole word, or "bus" would match "business". */
    private const val WHOLE_WORD_MAX = 4

    /** The first matching row wins, so specific rows come before general ones. */
    private val rules: List<Pair<AppCategory, List<String>>> = listOf(
        AppCategory.GAME to listOf("games", "game", "jeu", "jeux", "minecraft", "chess", "echecs"),
        AppCategory.BANK to listOf(
            "bank", "banque", "bnp", "boursorama", "revolut", "qonto", "n26", "lcl", "fortuneo",
            "monabanq", "credit agricole", "caisse d'epargne", "societe generale", "banxo",
        ),
        AppCategory.COIN to listOf("crypto", "bitcoin", "binance", "coinbase", "ledger", "ethereum"),
        AppCategory.WALLET to listOf("wallet", "portefeuille", "paypal", "lydia", "pay", "paiement", "edenred"),
        AppCategory.FOOD to listOf(
            "uber eats", "deliveroo", "just eat", "recette", "recipe", "cuisine", "food", "restaurant",
            "thefork", "too good to go",
        ),
        AppCategory.SHOPPING to listOf(
            "amazon", "aliexpress", "vinted", "leboncoin", "cdiscount", "ebay", "shop", "store",
            "boutique", "courses", "carrefour", "back market",
        ),
        AppCategory.MAPS to listOf("maps", "waze", "navigation", "gps", "itineraire", "citymapper", "plans"),
        AppCategory.PLANE to listOf("airbnb", "booking", "skyscanner", "kayak", "flight", "vol", "voyage", "travel", "navily"),
        AppCategory.CAR to listOf("uber", "bolt", "taxi", "blablacar", "vtc", "parking", "voiture", "car"),
        AppCategory.TRANSPORT to listOf("sncf", "ratp", "transport", "metro", "bus", "train", "velo", "velam", "tram"),
        AppCategory.CHAT to listOf(
            "whatsapp", "telegram", "signal", "messenger", "messages", "message", "sms", "discord",
            "chat", "slack", "teams",
        ),
        AppCategory.PEOPLE to listOf(
            "facebook", "instagram", "twitter", "snapchat", "tiktok", "linkedin", "reddit", "social",
            "community",
        ),
        AppCategory.PHONE to listOf("phone", "telephone", "dialer", "contacts", "appel"),
        AppCategory.MAIL to listOf("mail", "gmail", "outlook", "courrier", "proton mail"),
        AppCategory.CAMERA to listOf("camera", "appareil photo"),
        AppCategory.PHOTOS to listOf("photos", "photo", "galerie", "gallery", "mosaique"),
        AppCategory.PODCAST to listOf("podcast", "radio", "enregistreur", "recorder", "dictaphone"),
        AppCategory.MUSIC to listOf("music", "musique", "spotify", "deezer", "symfonium", "shazam", "tidal", "soundcloud", "playing"),
        AppCategory.VIDEO to listOf("youtube", "netflix", "video", "twitch", "disney", "cinema", "vlc", "crunchyroll", "tv"),
        AppCategory.BOOKS to listOf("books", "livres", "kindle", "kobo", "bibliotheque", "audible", "lecture"),
        AppCategory.NEWS to listOf("news", "actu", "journal", "monde", "figaro", "presse", "rss"),
        AppCategory.LEARN to listOf("anki", "duolingo", "learn", "cours", "ecole", "education", "quiz", "babbel", "khan"),
        AppCategory.CALENDAR to listOf("calendar", "agenda"),
        AppCategory.CLOCK to listOf("clock", "horloge", "alarm", "reveil", "minuteur", "chrono"),
        AppCategory.NOTES to listOf("notes", "keep", "notion", "memo", "bloc-notes", "notebook"),
        AppCategory.WORK to listOf(
            "excel", "word", "powerpoint", "docs", "sheets", "slides", "zoom", "entreprise", "business",
            "urssaf", "facture", "compta", "autoentrepreneur", "office",
        ),
        AppCategory.HEALTH to listOf("health", "sante", "doctolib", "fitness", "ameli", "pharmacie", "sleep", "sommeil"),
        AppCategory.SPORT to listOf("sport", "strava", "gym", "football", "basic-fit", "decathlon", "running"),
        AppCategory.HOME to listOf("home", "maison", "domotique", "smart"),
        AppCategory.WEATHER to listOf("weather", "meteo"),
        AppCategory.BROWSER to listOf("chrome", "firefox", "browser", "navigateur", "brave", "edge", "opera"),
        AppCategory.SECURITY to listOf(
            "authenticator", "authentificateur", "vpn", "password", "motdepasse", "bitwarden", "1password",
            "keepass", "security", "securite", "antivirus",
        ),
        AppCategory.FILES to listOf("files", "fichiers", "drive", "documents", "folder", "manager"),
        AppCategory.CLOUD to listOf("cloud", "dropbox", "onedrive", "icloud", "mega"),
        AppCategory.SETTINGS to listOf("settings", "parametres", "reglages"),
        AppCategory.ASSISTANT to listOf("assistant", "gemini", "chatgpt", "claude", "copilot"),
        AppCategory.TOOLS to listOf("calculator", "calculatrice", "tools", "outils", "scanner", "torch", "lampe", "converter", "anydesk"),
    )

    fun classify(label: String, packageName: String, declaredCategory: Int? = null): AppCategory {
        val text = AppSearch.normalize("$label $packageName")
        val words = text.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        rules.firstOrNull { (_, keywords) -> keywords.any { matches(it, text, words) } }
            ?.let { return it.first }
        return fromDeclared(declaredCategory)
    }

    private fun matches(keyword: String, text: String, words: List<String>): Boolean = when {
        ' ' in keyword || '-' in keyword || '\'' in keyword -> text.contains(keyword)
        keyword.length <= WHOLE_WORD_MAX -> keyword in words
        else -> words.any { it.contains(keyword) }
    }

    private fun fromDeclared(declared: Int?): AppCategory = when (declared) {
        DECLARED_GAME -> AppCategory.GAME
        DECLARED_AUDIO -> AppCategory.MUSIC
        DECLARED_VIDEO -> AppCategory.VIDEO
        DECLARED_IMAGE -> AppCategory.PHOTOS
        DECLARED_SOCIAL -> AppCategory.PEOPLE
        DECLARED_NEWS -> AppCategory.NEWS
        DECLARED_MAPS -> AppCategory.MAPS
        DECLARED_PRODUCTIVITY -> AppCategory.WORK
        else -> AppCategory.APP
    }
}
