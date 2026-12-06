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
        // Anfang der ID, damit "row_feed_profile_header" (Kopfzeile eines Feed-Beitrags) NICHT passt.
        Signal(idRegex = rx("^(row_)?profile_header")),
        Signal(id = "row_profile_header"),
        Signal(label = rx("^(Follower|Followers|Gefolgt|Following|Beiträge|Posts)$")),
    )

    // ── Instagram-Home-Feed: vorgeschlagene Beiträge begrenzen ──
    // Beiträge von Accounts, denen du folgst, sind unbegrenzt erlaubt.
    // Gezählt werden nur VORGESCHLAGENE Beiträge (jeder einmal). Ab dem (Limit+1)-ten geht es
    // in die Nachrichten, und der vorgeschlagene Feed bleibt gesperrt, bis 10 Minuten lang
    // kein vorgeschlagener Beitrag mehr sichtbar war. Der Zustand überlebt Neustarts.

    /** So viele vorgeschlagene Beiträge sind erlaubt; der nächste löst den Sprung aus. */
    const val IG_SUGGESTED_LIMIT = 4

    /** Ruhezeit ohne sichtbaren vorgeschlagenen Beitrag, nach der Sperre und Zähler zurückgesetzt werden. */
    const val IG_SUGGESTED_QUIET_MS = 10 * 60_000L

    val IG_SUGGESTED = SuggestedPostRules(
        // Nur im Home-Feed zählen (Home-Tab aktiv), nicht in Profilen oder Chats.
        feedScreen = ScreenRule(
            name = "Instagram: Home-Feed",
            type = ScreenType.OTHER,
            all = listOf(Signal(id = "feed_tab", selected = true)),
            none = igProfileSignals + igChatSignals,
        ),
        // Kopfzeile eines Beitrags (Profilbild, Name, ggf. "Für dich vorgeschlagen" + "Folgen").
        postHeader = Signal(id = "row_feed_profile_header"),
        // Innerhalb der Kopfzeile: woran man einen vorgeschlagenen Beitrag erkennt.
        suggestedMarkers = listOf(
            Signal(id = "secondary_label", label = rx("(vorgeschlagen|suggested)")),
            Signal(label = rx("^(Für dich vorgeschlagen|Suggested for you)$")),
            Signal(id = "inline_follow_button", label = rx("^(Folgen|Follow)$")),
        ),
        // Innerhalb der Kopfzeile: der Benutzername (für Diagnose und zum Wiedererkennen).
        usernameSignals = listOf(
            Signal(id = "row_feed_photo_profile_name"),
            Signal(id = "profile_name"),
            Signal(id = "username"),
        ),
        limit = IG_SUGGESTED_LIMIT,
        quietMs = IG_SUGGESTED_QUIET_MS,
    )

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
        // Raus = direkt in die Nachrichten: zuerst den Nachrichten-Tab unten antippen
        // (laut Diagnose: FrameLayout id=direct_tab desc="Nachricht" in tab_bar), dann Deep Link.
        exitPlan = listOf(
            Exit.Tap(
                listOf(
                    Signal(id = "direct_tab"),
                    Signal(label = rx("^(Nachricht|Nachrichten|Message|Messages|Direct|Messenger)$"), cls = "FrameLayout"),
                    Signal(id = "action_bar_inbox_button"),
                    Signal(label = rx("^(Nachricht|Nachrichten|Message|Messages|Direct|Messenger)$")),
                )
            ),
            Exit.DeepLink("instagram://direct-inbox"),
            Exit.Back, Exit.Back, Exit.Back,
            Exit.Home,
        ),
        suggested = IG_SUGGESTED,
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
