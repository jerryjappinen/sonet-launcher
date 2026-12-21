package com.lateralnord.sonetlauncher.data

/** Out-of-the-box organization. Users can change all of it by dragging. */
object DefaultApps {
    /**
     * Hidden the first time the launcher runs: reached in other ways (Settings from the
     * notification shade) or hardly ever opened. They're in Hidden apps, from the launcher
     * preferences.
     */
    val HIDDEN_PACKAGES = setOf(
        "com.android.settings",                             // Settings
        "com.google.android.apps.safetyhub",                // Safety
        "com.google.android.apps.accessibility.voiceaccess", // Voice Access
        "com.android.stk",                                  // SIM toolkit
    )

    /**
     * Start in the Google folder, whatever else they can do; see [DefaultFolder]. Google's other
     * apps do too, unless they're in another list here: see [isGoogle].
     */
    val GOOGLE_GROUP_PACKAGES = setOf(
        "com.android.chrome",                      // Chrome, when it's not the main browser
        "com.google.android.apps.docs",            // Drive
        "com.android.vending",                     // Play Store
        "com.google.android.gm",                   // Gmail
        "com.google.android.apps.maps",            // Maps
        "com.google.android.apps.photos",          // Photos
        "com.google.android.googlequicksearchbox", // Google
        "com.google.android.calendar",             // Calendar
        "com.google.android.keep",                 // Keep
        "com.google.android.apps.tachyon",         // Meet
        "com.google.android.apps.bard",            // Gemini
        "com.google.android.apps.translate",       // Translate
        "com.google.android.apps.docs.editors.docs",   // Docs
        "com.google.android.apps.docs.editors.sheets", // Sheets
        "com.google.android.apps.docs.editors.slides", // Slides
    )

    /** Start in the Social folder, whatever category they report. */
    val SOCIAL_PACKAGES = setOf(
        "com.instagram.android",    // Instagram
        "com.instagram.barcelona",  // Threads
        "com.facebook.katana",      // Facebook
        "com.facebook.lite",        // Facebook Lite
        "com.twitter.android",      // X
        "com.zhiliaoapp.musically", // TikTok
        "com.snapchat.android",     // Snapchat
        "com.reddit.frontpage",     // Reddit
        "com.pinterest",            // Pinterest
        "com.linkedin.android",     // LinkedIn
        "com.tumblr",               // Tumblr
        "com.discord",              // Discord
        "com.bereal.ft",            // BeReal
        "xyz.blueskyweb.app",       // Bluesky
        "org.joinmastodon.android", // Mastodon
        "com.vkontakte.android",    // VK
        "com.sina.weibo",           // Weibo
        "com.quora.android",        // Quora
        "com.nextdoor",             // Nextdoor
        "com.tellm.android.app",    // Jodel
    )

    /** In the Media folder, or with Google's apps when there are too few for it: see [defaultFallbackOf]. */
    val YOUTUBE_PACKAGES = setOf(
        "com.google.android.youtube",              // YouTube
        "com.google.android.apps.youtube.music",   // YouTube Music
        "com.google.android.apps.youtube.kids",    // YouTube Kids
    )

    /** Start in the Media folder, whatever category they report. */
    val MEDIA_PACKAGES = YOUTUBE_PACKAGES + setOf(
        "com.spotify.music",                       // Spotify
        "com.google.android.videos",               // Google TV
        "com.amazon.mp3",                          // Amazon Music
        "com.apple.android.music",                 // Apple Music
        "com.aspiro.tidal",                        // TIDAL
        "deezer.android.app",                      // Deezer
        "com.soundcloud.android",                  // SoundCloud
        "com.bandcamp.android",                    // Bandcamp
        "com.pandora.android",                     // Pandora
        "com.clearchannel.iheartradio.controller", // iHeart
        "tunein.player",                           // TuneIn Radio
        "com.shazam.android",                      // Shazam
        "com.bbc.sounds",                          // BBC Sounds
        "com.miui.player",                         // Mi Music
        "fm.castbox.audiobook.radio.podcast",      // Castbox
        "au.com.shiftyjelly.pocketcasts",          // Pocket Casts
        "com.bambuna.podcastaddict",               // Podcast Addict
        "com.audible.application",                 // Audible
        "grit.storytel.app",                       // Storytel
        "com.bookbeat.android",                    // BookBeat
        "com.gtl.nextory",                         // Nextory
        "com.sanomaentertainment.supla",           // Supla
        "com.netflix.mediaclient",                 // Netflix
        "com.disney.disneyplus",                   // Disney+
        "com.amazon.avod.thirdpartyclient",        // Prime Video
        "com.wbd.stream",                          // HBO Max
        "com.hulu.plus",                           // Hulu
        "com.apple.atve.androidtv.appletv",        // Apple TV
        "com.cbs.app",                             // Paramount+
        "com.peacocktv.peacockandroid",            // Peacock
        "com.skyshowtime.skyshowtime.google",      // SkyShowtime
        "com.viaplay.android",                     // Viaplay
        "com.crunchyroll.crunchyroid",             // Crunchyroll
        "com.tubitv",                              // Tubi
        "com.plexapp.android",                     // Plex
        "tv.twitch.android.app",                   // Twitch
        "com.vimeo.android.videoapp",              // Vimeo
        "com.dailymotion.dailymotion",             // Dailymotion
        "bbc.iplayer.android",                     // BBC iPlayer
        "com.yle.webtv",                           // Yle Areena
        "com.thirdpresence.ruutu",                 // Ruutu
        "fi.mtvkatsomo",                           // MTV Katsomo
        "se.svt.android.svtplay",                  // SVT Play
        "no.nrk.tv",                               // NRK TV
        "dk.dr.webplayer",                         // DRTV
        "org.videolan.vlc",                        // VLC
        "com.mxtech.videoplayer.ad",               // MX Player
    )

    /** Start in the Games folder: companion apps and games that may not report being games. */
    val GAMES_PACKAGES = setOf(
        "com.google.android.play.games",             // Google Play Games
        "com.valvesoftware.android.steam.community", // Steam
        "com.microsoft.xboxone.smartglass",          // Xbox
        "com.scee.psxandroid",                       // PlayStation
        "com.nintendo.znca",                         // Nintendo Switch
        "com.roblox.client",                         // Roblox
        "com.mojang.minecraftpe",                    // Minecraft
        "com.chess",                                 // Chess.com
        "org.lichess.mobileV2",                      // Lichess
    )

    /** Start in the Utility folder. Android has no category for these. */
    val UTILITY_PACKAGES = setOf(
        "com.google.android.apps.recorder",                // Recorder
        "com.google.android.apps.nbu.files",               // Files by Google
        "com.google.android.documentsui",                  // Files
        "com.google.android.apps.accessibility.magnifier", // Magnifier
        "com.google.ar.lens",                              // Lens
        "com.google.android.apps.adm",                     // Find Hub
        "com.android.documentsui",                         // Files (several phone makers)
        "com.mi.android.globalFileexplorer",               // Xiaomi File Manager
        "com.coloros.filemanager",                         // Oppo My Files
        "com.google.android.calculator",                   // Calculator
        "com.android.calculator2",                         // Calculator (several phone makers)
        "com.sec.android.app.popupcalculator",             // Samsung Calculator
        "com.miui.calculator",                             // Xiaomi Calculator
    )

    /**
     * Clock and weather apps start in the main list. Others are found by what they do: see
     * [AppRepository.appRoles]. (Calculators are in [UTILITY_PACKAGES].)
     */
    val EVERYDAY_PACKAGES = setOf(
        "com.google.android.deskclock",        // Clock
        "com.google.android.apps.weather",     // Weather
        "com.android.deskclock",               // Clock (several phone makers)
        "com.sec.android.app.clockpackage",    // Samsung Clock
        "com.sec.android.daemonapp",           // Samsung Weather
        "com.miui.weather2",                   // Xiaomi Weather
        "com.oneplus.deskclock",               // OnePlus Clock
        "net.oneplus.weather",                 // OnePlus Weather
        "com.coloros.alarmclock",              // Oppo Clock
        "com.nothing.weather",                 // Nothing Weather
    )

    /** What the package names of Google's own apps start with; the second is for Chrome's test versions. */
    private val GOOGLE_PREFIXES = listOf("com.google.", "com.chrome.")

    /** Whether the app is one of Google's own. */
    fun isGoogle(packageName: String): Boolean =
        packageName in GOOGLE_GROUP_PACKAGES || GOOGLE_PREFIXES.any(packageName::startsWith)

    /** What the package names of Samsung's own apps start with. */
    val SAMSUNG_PREFIXES = listOf("com.samsung.", "com.sec.")

    /** Messaging apps start in the main list: they're opened often, but Android counts them as social. */
    val MESSAGING_PACKAGES = setOf(
        "com.whatsapp",                      // WhatsApp
        "com.whatsapp.w4b",                  // WhatsApp Business
        "com.facebook.orca",                 // Messenger
        "org.thoughtcrime.securesms",        // Signal
        "org.telegram.messenger",            // Telegram
        "com.google.android.apps.messaging", // Google Messages
        "com.viber.voip",                    // Viber
        "jp.naver.line.android",             // LINE
        "com.tencent.mm",                    // WeChat
        "com.kakao.talk",                    // KakaoTalk
        "ch.threema.app",                    // Threema
        "com.imo.android.imoim",             // imo
        "com.zing.zalo",                     // Zalo
        "com.beeper.android",                // Beeper
        "im.vector.app",                     // Element
    )

    /** Wallet apps the round buttons start with (see ButtonSlotsStore), in order of preference. */
    val WALLET_PACKAGES = listOf(
        "com.google.android.apps.walletnfcrel", // Google Wallet
        "com.samsung.android.spay",             // Samsung Wallet
    )
}
