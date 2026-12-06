package de.reelblocker

/**
 * ═══════════════════════════════════════════════════════════════════════════
 *  ALLE ERKENNUNGSREGELN AN EINEM ORT
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * Wenn Instagram oder TikTok nach einem Update etwas umbenennen, muss in der Regel
 * NUR diese Datei angepasst werden. Grundlage dafür ist eine Diagnose-Aufzeichnung
 * aus der App (Knopf "Diagnose aufzeichnen").
 *
 * Aufbau einer Regel (siehe Model.kt):
 *   ScreenRule(name, Typ, all = […], any = […], minAny = n, none = […])
 *   - all:  jedes dieser Signale muss auf dem Bildschirm sein
 *   - any:  mindestens minAny dieser Signale müssen da sein
 *   - none: keins dieser Signale darf da sein
 *   Die ERSTE passende Regel gewinnt, die Reihenfolge ist also wichtig.
 *
 * Ein Signal beschreibt ein sichtbares Element:
 *   id    = Teil der View-ID          (z. B. "clips_tab")
 *   label = Regex auf Text/Beschreibung/Hint (Deutsch UND Englisch)
 *   selected = true, wenn das Element (z. B. ein Tab) aktiv sein muss
 *
 * Achtung Instagram-Eigenheit: intern heißen STORIES "reel" (reel_viewer …),
 * echte Reels heißen "clips". Darum nie auf "reel" in View-IDs prüfen.
 */
object Rules {

    /** Nach so vielen Millisekunden seit dem letzten Chat gilt ein geöffnetes Video nicht mehr als "aus dem Chat". */
    const val CHAT_TO_VIDEO_GRACE_MS = 6_000L

    /** So lange muss ein Nicht-Video-Bildschirm stabil sein, bevor die Einzelvideo-Erlaubnis endet. */
    const val SESSION_END_AFTER_OTHER_MS = 1_500L

    /** Pause nach jeder Aktion, damit die App Zeit hat zu reagieren. */
    const val ACTION_COOLDOWN_MS = 900L

    /** Wie lange ein erlaubter Bildschirm stabil sein muss, bis der Ausstiegsplan wieder von vorn beginnt. */
    const val EXIT_PLAN_RESET_MS = 3_000L

    /** Länge der Diagnose-Aufzeichnung. */
    const val DIAGNOSE_DURATION_MS = 30_000L

    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    // ───────────────────────────── Instagram ─────────────────────────────

    private val igChatSignals = listOf(
        Signal(id = "row_thread_composer"),          // Eingabefeld im Chat
        Signal(id = "thread_composer"),
        Signal(id = "direct_thread"),
        Signal(id = "direct_inbox"),
        Signal(id = "inbox_refreshable"),            // Liste im Posteingang
        Signal(id = "direct_tab", selected = true),  // Nachrichten-Tab unten (neuere Versionen)
        Signal(hint = rx("^(Nachricht|Message)")),   // "Nachricht …" / "Message…"
        Signal(label = rx("^(Nachrichten|Messages|Chats)$"), selected = true),
    )

    private val igSearchActive = listOf(
        Signal(editable = true, focused = true),     // Suchfeld angetippt
        Signal(editable = true, hasTypedText = true),// Suchbegriff eingegeben
        Signal(id = "row_search"),                   // Trefferliste (Konten)
        Signal(id = "search_result"),
        Signal(label = rx("^(Zuletzt gesucht|Recent searches|Recent)$")),
    )

    private val igProfileSignals = listOf(
        Signal(id = "profile_header"),
        Signal(id = "row_profile_header"),
        Signal(label = rx("^(Follower|Followers|Gefolgt|Following|Beiträge|Posts)$")),
    )

    // Home-Feed: erlaubt, aber nicht endlos.
    private val igHomeTabActive = Signal(id = "feed_tab", selected = true)

    /** Am Ende des Home-Feeds: Home-Tab antippen (Instagram springt dann nach oben), sonst in den Posteingang. */
    private val igHomeFeedExit = listOf(
        Exit.Tap(listOf(Signal(id = "feed_tab"), Signal(label = rx("^(Startseite|Home)$")))),
        Exit.DeepLink("instagram://direct-inbox"),
        Exit.Back, Exit.Back,
        Exit.Home,
    )

    /**
     * Zeichen dafür, dass die neuen Beiträge der Leute, denen du folgst, zu Ende sind
     * und Instagram nur noch Vorschläge bzw. Älteres nachschiebt.
     */
    private val igFeedEndMarkers = listOf(
        Signal(label = rx("^(Du bist auf dem neuesten Stand|Du bist auf dem Laufenden|You['’]re all caught up)")),
        Signal(label = rx("^(Du hast alle neuen Beiträge|You['’]ve seen all new posts)")),
        Signal(label = rx("^(Vorgeschlagene Beiträge|Suggested posts)$")),
        Signal(label = rx("^(Ältere Beiträge ansehen|View older posts)$")),
    )

    /**
     * Fallback, falls Instagram keine Ende-Markierung zeigt: ab dieser Position in der Feed-Liste ist Schluss.
     * Erster Schätzwert – je nach Instagram-Version ist ein Beitrag 1 bis ~5 Listeneinträge.
     * Mit einer Diagnose (im Home-Feed lange scrollen) lässt sich der Wert genau einstellen.
     */
    const val IG_HOME_FEED_MAX_ITEM_INDEX = 100

    val INSTAGRAM = AppRules(
        name = "Instagram",
        packages = setOf("com.instagram.android"),
        screens = listOf(
            ScreenRule(
                name = "Instagram: Reels-Tab",
                type = ScreenType.BLOCK,
                any = listOf(
                    Signal(id = "clips_tab", selected = true),
                    Signal(label = rx("^Reels$"), selected = true),
                ),
            ),
            ScreenRule(
                name = "Instagram: Entdecken-Raster",
                type = ScreenType.BLOCK,
                any = listOf(
                    Signal(id = "search_tab", selected = true),
                    Signal(
                        label = rx("^(Suchen und entdecken|Search and explore|Suche|Suchen|Search|Entdecken|Explore)$"),
                        selected = true,
                    ),
                ),
                // Erlaubt bleiben: aktive Suche nach Personen, Profile, Chats.
                none = igSearchActive + igProfileSignals + igChatSignals,
            ),
            ScreenRule(
                name = "Instagram: Ende des Home-Feeds",
                type = ScreenType.BLOCK,
                all = listOf(igHomeTabActive),
                any = igFeedEndMarkers,
                exit = igHomeFeedExit,
            ),
            ScreenRule(
                name = "Instagram: Reel im Vollbild",
                type = ScreenType.VIDEO,
                any = listOf(
                    Signal(id = "clips_viewer"),             // u. a. clips_viewer_view_pager
                    Signal(id = "clips_video_container"),
                    Signal(id = "clips_ufi"),                // Like/Kommentar-Leiste am Reel
                ),
                // Im normalen Home-Feed (Startseite-Tab aktiv) laufen Reels inline – der bleibt erlaubt.
                none = listOf(Signal(id = "feed_tab", selected = true)) + igChatSignals.take(3),
            ),
            ScreenRule(
                name = "Instagram: Chat/Posteingang",
                type = ScreenType.CHAT,
                any = igChatSignals,
            ),
        ),
        authorSignals = listOf(
            Signal(id = "clips_author_username"),
            Signal(id = "clips_author"),
            Signal(id = "author_username"),
            Signal(label = rx("^(Profilbild von .+|Profile picture of .+|.+'s profile picture)$")),
        ),
        authorExtract = rx("^(?:Profilbild von (.+)|Profile picture of (.+)|(.+)'s profile picture)$"),
        exitPlan = listOf(
            Exit.DeepLink("instagram://direct-inbox"),
            Exit.Tap(
                listOf(
                    Signal(id = "direct_tab"),
                    Signal(id = "action_bar_inbox_button"),
                    Signal(label = rx("^(Messenger|Direct|Nachrichten|Messages)$")),
                )
            ),
            Exit.Back, Exit.Back, Exit.Back,
            Exit.Home,
        ),
        feedLimit = FeedLimit(
            screen = listOf(igHomeTabActive),
            maxItemIndex = IG_HOME_FEED_MAX_ITEM_INDEX,
            exit = igHomeFeedExit,
        ),
    )

    // ───────────────────────────── TikTok ─────────────────────────────
    // TikTok verschleiert seine View-IDs (sie ändern sich mit fast jedem Update).
    // Deshalb arbeiten die Regeln hier fast nur mit sichtbaren Texten/Beschreibungen.

    private val ttNavInbox = Signal(label = rx("^(Posteingang|Inbox)\\b"))
    private val ttNavProfile = Signal(label = rx("^(Profil|Profile|Ich|Me)\\b"))
    private val ttComment = Signal(label = rx("(Kommentar|comment)"))
    private val ttLike = Signal(label = rx("(\\blike\\b|liken|Gefällt mir)"))
    private val ttShare = Signal(label = rx("(\\bshare\\b|teilen)"))
    private val ttFavorite = Signal(label = rx("(Favorit|favorite)"))
    /** Elemente der Posteingang-Seite, damit deren Filter ("Kommentare", "Gefällt mir") nicht als Video gelten. */
    private val ttInboxPage = listOf(
        Signal(label = rx("^(Aktivität|Activity|Neue Follower|New followers|Systembenachrichtigungen|System notifications)\\b")),
    )

    val TIKTOK = AppRules(
        name = "TikTok",
        packages = setOf(
            "com.zhiliaoapp.musically",   // TikTok in Deutschland/Europa/USA
            "com.ss.android.ugc.trill",   // TikTok in Teilen Asiens
            "com.zhiliad.trill",          // wie gewünscht zusätzlich abgedeckt
        ),
        screens = listOf(
            ScreenRule(
                name = "TikTok: Für dich / Folge ich",
                type = ScreenType.BLOCK,
                all = listOf(
                    Signal(label = rx("^(Für dich|For You)$")),
                    Signal(label = rx("^(Folge ich|Following)$")),
                ),
            ),
            ScreenRule(
                name = "TikTok: Feed-Tab aktiv",
                type = ScreenType.BLOCK,
                any = listOf(
                    Signal(label = rx("^(Startseite|Home|Freunde|Friends|Entdecken|Discover|Explore)\\b"), selected = true),
                ),
            ),
            ScreenRule(
                // Video + untere Navigationsleiste = man ist in einem Feed, nicht in einem einzelnen Video.
                name = "TikTok: Video-Feed mit Navigationsleiste",
                type = ScreenType.BLOCK,
                all = listOf(ttNavInbox, ttNavProfile, ttComment),
                any = listOf(ttLike, ttShare, ttFavorite),
                none = listOf(Signal(label = rx("^(Posteingang|Inbox)\\b"), selected = true)) + ttInboxPage,
            ),
            ScreenRule(
                name = "TikTok: Video im Vollbild",
                type = ScreenType.VIDEO,
                all = listOf(ttComment),
                any = listOf(ttLike, ttShare, ttFavorite),
                none = ttInboxPage,
            ),
            ScreenRule(
                name = "TikTok: Chat/Posteingang",
                type = ScreenType.CHAT,
                any = listOf(
                    Signal(label = rx("^(Posteingang|Inbox)\\b"), selected = true),
                    Signal(hint = rx("(Nachricht|message)")),
                    Signal(label = rx("^(Nachrichten|Messages)$")),
                ),
            ),
        ),
        authorSignals = listOf(
            Signal(label = rx("^@[\\w.]+$")),
        ),
        exitPlan = listOf(
            Exit.Tap(listOf(ttNavInbox)),
            // Unbestätigte Deep Links; schlagen sie fehl, geht es mit "Zurück" weiter.
            Exit.DeepLink("snssdk1233://inbox"),
            Exit.DeepLink("snssdk1180://inbox"),
            Exit.Back, Exit.Back, Exit.Back,
            Exit.Home,
        ),
    )

    val ALL: List<AppRules> = listOf(INSTAGRAM, TIKTOK)

    fun forPackage(pkg: String?): AppRules? = ALL.firstOrNull { pkg != null && pkg in it.packages }

    val ALL_PACKAGES: Set<String> = ALL.flatMap { it.packages }.toSet()
}
