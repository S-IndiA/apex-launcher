package com.apex.launcher.data

import android.content.pm.ApplicationInfo
import android.os.Build
import com.apex.launcher.model.AppInfo

object SmartCategoryEngine {

    private val oemPrefixes: Map<String, List<String>> = linkedMapOf(
        "Google" to listOf("com.google.android.", "com.android.chrome", "com.android.vending"),
        "Samsung" to listOf("com.samsung.", "com.sec.android."),
        "Microsoft" to listOf("com.microsoft.", "com.skype."),
        "Motorola" to listOf("com.motorola.", "com.moto."),
        "OnePlus" to listOf("com.oneplus.", "net.oneplus."),
        "Xiaomi" to listOf("com.xiaomi.", "com.miui.", "com.mi."),
    )

    private val travelKeywords = listOf(
        "maps", "navigation", "nav", "waze", "uber", "lyft", "ola", "rapido", "transit",
        "hyundai", "myhyundai", "kia", "tata", "mahindra", "river", "ather", "tesla",
        "androidauto", "gearhead", "auto", "car", "ride", "flight", "train", "irctc",
        "redbus", "makemytrip", "booking", "airbnb", "trip", "expedia", "google.android.apps.maps",
        "projection", "evcharge", "plugshare"
    )

    private val entertainmentKeywords = listOf(
        "youtube", "netflix", "primevideo", "disney", "hotstar", "jio", "hulu", "max",
        "twitch", "vlc", "mxplayer", "plex", "kodi", "spotify", "music", "podcast",
        "soundcloud", "deezer", "tidal", "gaana", "wynk", "saavn", "audible", "radio",
        "video", "media", "gallery", "tv", "cinema", "movie", "stream", "audio", "player"
    )

    private val communicationKeywords = listOf(
        "dialer", "phone", "contacts", "messaging", "messages", "mms", "sms", "whatsapp",
        "telegram", "signal", "viber", "line", "wechat", "discord", "slack", "teams",
        "zoom", "meet", "mail", "gmail", "outlook", "thunderbird", "email", "call"
    )

    private val socialKeywords = listOf(
        "instagram", "facebook", "fb.", "twitter", "x.com", "tiktok", "snapchat",
        "reddit", "linkedin", "threads", "pinterest", "tumblr", "mastodon", "bluesky",
        "quora", "dating", "tinder", "bumble", "hinge", "social"
    )

    private val productivityKeywords = listOf(
        "docs", "sheets", "slides", "drive", "notion", "obsidian", "evernote", "keep",
        "notes", "calendar", "tasks", "todo", "office", "word", "excel", "powerpoint",
        "onenote", "acrobat", "pdf", "scanner", "dropbox", "box", "trello", "jira",
        "asana", "linear", "github", "gitlab", "termux", "editor", "writer", "clock",
        "alarm", "timer"
    )

    private val financeKeywords = listOf(
        "bank", "pay", "gpay", "phonepe", "paytm", "upi", "wallet", "venmo", "cashapp",
        "paypal", "stripe", "coin", "crypto", "binance", "zerodha", "groww", "robinhood",
        "stocks", "invest", "finance", "money", "budget", "expense", "credit", "card",
        "hdfc", "icici", "sbi", "axis", "kotak", "amex", "chase", "citi", "revolut"
    )

    private val shoppingKeywords = listOf(
        "amazon", "flipkart", "myntra", "ajio", "meesho", "ebay", "etsy", "shopify",
        "walmart", "target", "bestbuy", "ikea", "zara", "nike", "adidas", "blinkit",
        "zepto", "instamart", "swiggy", "zomato", "doordash", "ubereats", "grubhub",
        "shop", "store", "market", "mall", "cart", "deal"
    )

    private val creativityKeywords = listOf(
        "adobe", "lightroom", "photoshop", "canva", "figma", "sketch", "snapseed",
        "vsco", "capcut", "inshot", "picsart", "draw", "paint", "camera", "studio",
        "design", "edit", "photo", "editor", "art", "procreate", "blender"
    )

    private val toolsKeywords = listOf(
        "calculator", "calc", "settings", "files", "filemanager", "explorer", "compass",
        "flashlight", "torch", "recorder", "weather", "vpn", "authenticator", "bitwarden",
        "1password", "lastpass", "translate", "qr", "barcode", "speedtest", "wifi",
        "bluetooth", "backup", "cleaner", "utility", "tools", "tool", "launcher"
    )

    private val gamesKeywords = listOf(
        "game", "games", "gaming", "play.games", "steam", "epicgames", "roblox",
        "minecraft", "pubg", "bgmi", "codm", "chess", "sudoku", "puzzle", "clash",
        "supercell", "niantic", "pokemon", "unity", "unreal"
    )

    val categoryOrder = listOf(
        "Google",
        "Samsung",
        "Microsoft",
        "Motorola",
        "OnePlus",
        "Xiaomi",
        "Productivity",
        "Communication",
        "Social",
        "Entertainment",
        "Travel",
        "Utilities & Tools",
        "Creativity",
        "Finance",
        "Shopping",
        "Games",
        "Other",
    )

    fun categorizeAll(
        apps: List<AppInfo>,
        appInfoMap: Map<String, ApplicationInfo>,
        customOverrides: Map<String, String> = emptyMap(),
    ): List<AppInfo> {
        // Count OEM suite apps on device first; only create an OEM group if >= 2 apps exist
        val oemCounts = mutableMapOf<String, Int>()
        val detectedOem = mutableMapOf<String, String>()

        for (app in apps) {
            val pkg = app.packageName.lowercase()
            val oem = oemPrefixes.entries.firstOrNull { (_, prefixes) ->
                prefixes.any { pkg.startsWith(it) }
            }?.key
            if (oem != null) {
                detectedOem[app.componentKey] = oem
                oemCounts[oem] = (oemCounts[oem] ?: 0) + 1
            }
        }

        val validOems = oemCounts.filterValues { it >= 2 }.keys

        return apps.map { app ->
            val override = customOverrides[app.componentKey]
            if (!override.isNullOrBlank()) {
                return@map app.copy(category = override)
            }

            val oem = detectedOem[app.componentKey]
            val pkg = app.packageName.lowercase()
            val label = app.label.lowercase()
            val combined = "$pkg $label"
            val androidCategory = appInfoMap[app.packageName]?.category ?: ApplicationInfo.CATEGORY_UNDEFINED

            // Always put Travel (vehicle OEM & navigation) and Entertainment together
            // even if from an OEM unless it's a core non-media/non-maps suite app.
            val category = when {
                isTravelApp(combined, androidCategory) -> "Travel"
                oem != null && oem in validOems && !isEntertainmentKeywordOnly(combined, pkg) -> oem
                isEntertainmentApp(combined, androidCategory) -> "Entertainment"
                oem != null && oem in validOems -> oem
                isGamesApp(combined, androidCategory) -> "Games"
                isCommunicationApp(combined, androidCategory) -> "Communication"
                isSocialApp(combined, androidCategory) -> "Social"
                isFinanceApp(combined) -> "Finance"
                isShoppingApp(combined) -> "Shopping"
                isProductivityApp(combined, androidCategory) -> "Productivity"
                isCreativityApp(combined, androidCategory) -> "Creativity"
                isToolsApp(combined, androidCategory) -> "Utilities & Tools"
                else -> "Other"
            }

            app.copy(category = category)
        }
    }

    private fun isTravelApp(combined: String, androidCat: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && androidCat == ApplicationInfo.CATEGORY_MAPS) {
            return true
        }
        return travelKeywords.any { combined.contains(it) }
    }

    private fun isEntertainmentKeywordOnly(combined: String, pkg: String): Boolean {
        return pkg.contains("youtube") || pkg.contains("spotify") || pkg.contains("netflix") ||
            pkg.contains("primevideo") || combined.contains("music")
    }

    private fun isEntertainmentApp(combined: String, androidCat: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            (androidCat == ApplicationInfo.CATEGORY_VIDEO || androidCat == ApplicationInfo.CATEGORY_AUDIO)
        ) {
            return true
        }
        return entertainmentKeywords.any { combined.contains(it) }
    }

    private fun isGamesApp(combined: String, androidCat: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && androidCat == ApplicationInfo.CATEGORY_GAME) {
            return true
        }
        return gamesKeywords.any { combined.contains(it) }
    }

    private fun isCommunicationApp(combined: String, androidCat: Int): Boolean {
        if (combined.contains("gmail") || combined.contains("whatsapp") || combined.contains("telegram")) {
            return true
        }
        if (androidCat == ApplicationInfo.CATEGORY_SOCIAL && combined.contains("message")) {
            return true
        }
        return communicationKeywords.any { combined.contains(it) }
    }

    private fun isSocialApp(combined: String, androidCat: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && androidCat == ApplicationInfo.CATEGORY_SOCIAL) {
            return true
        }
        return socialKeywords.any { combined.contains(it) }
    }

    private fun isFinanceApp(combined: String): Boolean = financeKeywords.any { combined.contains(it) }

    private fun isShoppingApp(combined: String): Boolean = shoppingKeywords.any { combined.contains(it) }

    private fun isProductivityApp(combined: String, androidCat: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && androidCat == ApplicationInfo.CATEGORY_PRODUCTIVITY) {
            return true
        }
        return productivityKeywords.any { combined.contains(it) }
    }

    private fun isCreativityApp(combined: String, androidCat: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && androidCat == ApplicationInfo.CATEGORY_IMAGE) {
            return true
        }
        return creativityKeywords.any { combined.contains(it) }
    }

    private fun isToolsApp(combined: String, androidCat: Int): Boolean {
        return toolsKeywords.any { combined.contains(it) }
    }

    fun sortCategories(categories: Set<String>): List<String> {
        return categories.sortedWith(
            compareBy<String> {
                val idx = categoryOrder.indexOf(it)
                if (idx >= 0) idx else Int.MAX_VALUE - 1
            }.thenBy { it }
        )
    }
}
