package com.psyberition.indexium.data

/**
 * What the demo drawer may show. Edit this file to change the screenshot set.
 *
 * [allowPackages] is the broad mainstream list (one launcher icon per installed package). If fewer
 * than [MIN_DRAWER_APPS] of those are installed, [choose] fills the rest from other launchable apps
 * that are not [isDenied]. The denylist always wins, including over the allowlist.
 *
 * On a 1344×2992 phone (about 440×979 dp, two columns) one drawer screen is about [CARDS_PER_SCREEN]
 * apps, so [MIN_DRAWER_APPS] is roughly 1.8 screens.
 */
object DemoApps {
    /** Cards on one drawer screen for that phone: 10 rows × 2 columns. See [cardsPerScreen]. */
    const val CARDS_PER_SCREEN = 20

    /** Floor so a sparse phone still fills about 1.8 screens. Allowlisted apps above this are all shown. */
    const val MIN_DRAWER_APPS = 36

    data class Listed(val packageName: String, val label: String)

    private val google = listOf(
        "com.google.android.dialer",
        "com.google.android.apps.messaging",
        "com.google.android.GoogleCamera",
        "com.google.android.apps.cameralite",
        "com.google.android.apps.photos",
        "com.google.android.apps.photosgo",
        "com.android.chrome",
        "com.chrome.beta",
        "com.google.android.gm",
        "com.google.android.apps.maps",
        "com.google.android.apps.navlite",
        "com.google.android.youtube",
        "com.google.android.apps.youtube.music",
        "com.google.android.apps.youtube.creator",
        "com.google.android.calendar",
        "com.google.android.deskclock",
        "com.android.settings",
        "com.android.vending",
        "com.google.android.calculator",
        "com.google.android.apps.nbu.files",
        "com.google.android.contacts",
        "com.google.android.apps.docs",
        "com.google.android.apps.docs.editors.docs",
        "com.google.android.apps.docs.editors.sheets",
        "com.google.android.apps.docs.editors.slides",
        "com.google.android.keep",
        "com.google.android.apps.tasks",
        "com.google.android.apps.tachyon",
        "com.google.android.apps.dynamite",
        "com.google.android.apps.translate",
        "com.google.android.apps.authenticator2",
        "com.google.android.apps.walletnfcrel",
        "com.google.android.apps.weather",
        "com.google.android.apps.fitness",
        "com.google.android.videos",
        "com.google.android.apps.magazines",
        "com.google.android.apps.podcasts",
        "com.google.android.apps.books",
        "com.google.android.apps.recorder",
        "com.google.android.apps.wellbeing",
        "com.google.android.apps.turbo",
        "com.google.android.apps.tips",
        "com.google.android.apps.adm",
        "com.google.android.markup",
        "com.google.android.apps.safetyhub",
        "com.google.android.apps.bard",
        "com.google.android.googlequicksearchbox",
        "com.google.android.apps.searchlite",
        "com.google.android.play.games",
        "com.google.android.apps.chromecast.app",
        "com.google.android.projection.gearhead",
        "com.google.android.apps.wallpaper",
        "com.google.android.apps.subscriptions.red",
        "com.google.android.apps.cultural",
        "com.google.android.apps.kids.familylink",
        "com.google.android.apps.classroom",
        "com.google.android.apps.googlevoice",
        "com.google.earth",
        "com.google.ar.lens",
        "com.fitbit.FitbitMobile",
    )

    private val oem = listOf(
        "com.android.dialer",
        "com.samsung.android.dialer",
        "com.oneplus.dialer",
        "com.android.messaging",
        "com.android.mms",
        "com.samsung.android.messaging",
        "com.android.camera2",
        "com.android.camera",
        "com.sec.android.app.camera",
        "com.sec.android.gallery3d",
        "com.android.gallery3d",
        "com.sec.android.app.sbrowser",
        "com.android.calendar",
        "com.samsung.android.calendar",
        "com.android.deskclock",
        "com.sec.android.app.clockpackage",
        "com.android.calculator2",
        "com.sec.android.app.popupcalculator",
        "com.sec.android.app.myfiles",
        "com.android.documentsui",
        "com.android.contacts",
        "com.samsung.android.app.contacts",
        "com.motorola.contacts",
        "com.oplus.contacts",
        "com.oneplus.contacts",
        "com.samsung.android.app.notes",
        "com.samsung.android.app.reminder",
        "com.sec.android.app.shealth",
        "com.samsung.android.oneconnect",
        "com.sec.android.app.voicenote",
        "com.sec.android.app.music",
        "com.sec.android.daemonapp",
        "com.sec.android.app.samsungapps",
        "com.samsung.android.app.tips",
        "com.samsung.android.spay",
        "com.samsung.android.email.provider",
    )

    private val social = listOf(
        "com.instagram.android",
        "com.instagram.barcelona",
        "com.whatsapp",
        "org.telegram.messenger",
        "org.thoughtcrime.securesms",
        "com.discord",
        "com.reddit.frontpage",
        "com.twitter.android",
        "com.facebook.katana",
        "com.facebook.orca",
        "com.snapchat.android",
        "com.zhiliaoapp.musically",
        "com.pinterest",
        "com.linkedin.android",
        "com.tumblr",
        "com.bereal.ft",
    )

    private val media = listOf(
        "com.spotify.music",
        "com.netflix.mediaclient",
        "com.disney.disneyplus",
        "com.hulu.plus",
        "com.wbd.stream",
        "com.amazon.avod.thirdpartyclient",
        "com.apple.android.music",
        "com.aspiro.tidal",
        "deezer.android.app",
        "com.amazon.mp3",
        "com.soundcloud.android",
        "com.pandora.android",
        "com.audible.application",
        "com.amazon.kindle",
        "org.videolan.vlc",
        "com.mxtech.videoplayer.ad",
        "tv.twitch.android.app",
        "com.imdb.mobile",
        "com.shazam.android",
        "com.lemon.lvoverseas",
    )

    private val shoppingTravel = listOf(
        "com.amazon.mShop.android.shopping",
        "com.amazon.venezia",
        "com.ebay.mobile",
        "com.etsy.android",
        "com.target.ui",
        "com.walmart.android",
        "com.alibaba.aliexpresshd",
        "com.ubercab",
        "com.ubercab.eats",
        "me.lyft.android",
        "com.airbnb.android",
        "com.booking",
        "com.expedia.bookings",
        "com.tripadvisor.tripadvisor",
        "com.waze",
        "com.citymapper.app",
        "com.dd.doordash",
        "com.instacart.client",
        "com.starbucks.mobilecard",
        "com.mcdonalds.app",
    )

    private val productivity = listOf(
        "org.mozilla.firefox",
        "com.brave.browser",
        "com.microsoft.emmx",
        "com.opera.browser",
        "com.duckduckgo.mobile.android",
        "md.obsidian",
        "notion.id",
        "com.Slack",
        "com.todoist",
        "com.microsoft.todos",
        "com.evernote",
        "com.microsoft.teams",
        "us.zoom.videomeetings",
        "com.microsoft.office.word",
        "com.microsoft.office.excel",
        "com.microsoft.office.powerpoint",
        "com.microsoft.office.outlook",
        "com.microsoft.office.officehubrow",
        "com.dropbox.android",
        "com.microsoft.skydrive",
        "com.adobe.reader",
        "com.adobe.lrmobile",
        "com.canva.editor",
        "com.openai.chatgpt",
        "org.fdroid.fdroid",
        "com.duolingo",
        "com.strava",
        "com.myfitnesspal.android",
        "com.azure.authenticator",
    )

    val allowPackages: Set<String> = (google + oem + social + media + shoppingTravel + productivity).toSet()

    /** Substrings of the package or label that are never shown (owner, this launcher). */
    val ownerFragments: List<String> = listOf("psy", "berition", "vibliminal", "demiarch", "indexium")

    /** Package prefixes for banking, brokerage, crypto, and password managers. */
    val denyPackagePrefixes: List<String> = listOf(
        "com.chase.",
        "com.wf.wellsfargo",
        "com.bankofamerica",
        "com.citi.",
        "com.usbank.",
        "com.capitalone.",
        "com.usaa.",
        "com.venmo",
        "com.paypal.",
        "com.squareup.cash",
        "com.coinbase.",
        "com.binance.",
        "com.robinhood.",
        "com.schwab.",
        "com.fidelity.",
        "com.etrade.",
        "com.tdameritrade",
        "com.revolut.",
        "com.monzo.",
        "com.sofi.",
        "com.creditkarma",
        "com.experian",
        "com.equifax",
        "com.transunion",
        "com.americanexpress",
        "com.x8bit.bitwarden",
        "com.lastpass.",
        "com.onepassword",
        "com.agilebits.onepassword",
        "com.dashlane",
        "com.keepersecurity",
        "piuk.blockchain",
        "io.metamask",
    )

    private val denyFragments = listOf(
        "bank", "brokerage", "bitcoin", "crypto", "coinbase", "binance", "paypal", "venmo",
        "robinhood", "schwab", "fidelity", "etrade", "wellsfargo", "capitalone", "creditkarma",
        "bitwarden", "lastpass", "1password", "onepassword", "dashlane",
    )

    private val devPackages = setOf(
        "com.android.shell",
        "com.android.traceur",
        "com.android.development",
    )

    fun cardsPerScreen(
        availableDp: Float = 800f,
        cardDp: Float = 68f,
        spacingDp: Float = 6f,
        columns: Int = 2,
    ): Int = History.fitCount(availableDp, cardDp, spacingDp, columns)

    /** True for banking, passwords, Indexium, the owner's names, and dev/test packages. */
    fun isDenied(packageName: String, label: String = ""): Boolean {
        val pkg = packageName.lowercase()
        val text = "$pkg ${label.lowercase()}"
        if (ownerFragments.any { it in text }) return true
        if (packageName in devPackages || pkg.startsWith("com.example.")) return true
        if (".debug" in pkg || "androidtest" in pkg || ".uitest" in pkg || "androidx.test" in pkg) return true
        if (denyPackagePrefixes.any { packageName.startsWith(it) }) return true
        if (denyFragments.any { it in text }) return true
        return false
    }

    /**
     * Packages to show: every installed allowlisted app that is not denied, plus other installed
     * apps that are not denied when that set is under [minCount]. One entry per package.
     */
    fun choose(installed: List<Listed>, minCount: Int = MIN_DRAWER_APPS): List<String> {
        val unique = installed.distinctBy { it.packageName }
        val allowed = unique.filter { it.packageName in allowPackages && !isDenied(it.packageName, it.label) }
        if (allowed.size >= minCount) return allowed.map { it.packageName }
        val extras = unique.filter { it.packageName !in allowPackages && !isDenied(it.packageName, it.label) }
        return (allowed + extras).take(minCount).map { it.packageName }
    }
}
