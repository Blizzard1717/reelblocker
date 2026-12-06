package de.reelblocker

import kotlin.math.abs

enum class Decision {
    /** Nichts tun. */
    NONE,
    /** Gesperrter Bereich: raus, bevorzugt in den Posteingang. */
    EXIT_TO_INBOX,
    /** Aus einem erlaubten Einzelvideo weitergewischt: zurück in den Chat. */
    BACK_TO_CHAT,
    /** Zu viele vorgeschlagene Beiträge im Home-Feed: in die Nachrichten. */
    FEED_LIMIT,
}

/** Ein Scroll-Ereignis, auf das Nötigste reduziert. */
data class ScrollInfo(
    val fromIndex: Int,
    val toIndex: Int,
    val itemCount: Int,
    val scrollY: Int,
    /** Höhe des scrollenden Elements in Pixeln. */
    val scrollerHeight: Int,
    val screenHeight: Int,
) {
    /** Nur ein (fast) bildschirmhoher Scroller ist ein Video-Pager – nicht z. B. die Kommentarliste. */
    val isFullscreenPager: Boolean
        get() = screenHeight > 0 && scrollerHeight >= screenHeight * 0.85
}

/**
 * Merkt sich, ob ein Video direkt aus einem Chat geöffnet wurde, und erkennt,
 * wenn danach zu einem anderen Video weitergewischt wird. Reine Logik, ohne Android.
 *
 * "Weitergewischt" wird an mehreren Signalen erkannt:
 *  1. Der Urheber (@name) des sichtbaren Videos ändert sich.
 *  2. Der bildschirmfüllende Pager meldet eine andere Position.
 *  3. Der Pager ist um mehr als ~eine halbe Bildschirmhöhe gescrollt.
 */
class SessionTracker(private val now: () -> Long = System::currentTimeMillis) {

    private class Session(val pkg: String) {
        var baseAuthors: Set<String> = emptySet()
        var basePagerIndex: Int? = null
        var baseScrollY: Int? = null
        var swipeReason: String? = null
    }

    private var session: Session? = null
    private var lastChatAt: Long = Long.MIN_VALUE / 2
    private var lastChatPkg: String? = null
    private var otherSince: Long? = null

    /** Letzte Begründung, für die Diagnose. */
    var note: String = ""
        private set

    val hasSession: Boolean get() = session != null

    fun onScreen(pkg: String, type: ScreenType, authors: Set<String>): Decision {
        val t = now()
        val s = session
        if (s != null && s.pkg != pkg) session = null

        return when (type) {
            ScreenType.BLOCK -> {
                session = null
                otherSince = null
                note = "gesperrter Bereich"
                Decision.EXIT_TO_INBOX
            }

            ScreenType.CHAT -> {
                lastChatAt = t
                lastChatPkg = pkg
                session = null
                otherSince = null
                note = "Chat"
                Decision.NONE
            }

            ScreenType.VIDEO -> {
                otherSince = null
                val cur = session
                if (cur != null) {
                    if (cur.baseAuthors.isEmpty()) {
                        cur.baseAuthors = authors
                    } else if (authors.isNotEmpty() && authors.none { it in cur.baseAuthors }) {
                        cur.swipeReason = cur.swipeReason
                            ?: "Urheber gewechselt ${cur.baseAuthors} -> $authors"
                    }
                    if (cur.swipeReason != null) {
                        note = "weitergewischt: ${cur.swipeReason}"
                        Decision.BACK_TO_CHAT
                    } else {
                        note = "Einzelvideo aus Chat (Urheber ${cur.baseAuthors})"
                        Decision.NONE
                    }
                } else if (lastChatPkg == pkg && t - lastChatAt <= Rules.CHAT_TO_VIDEO_GRACE_MS) {
                    session = Session(pkg).also { it.baseAuthors = authors }
                    note = "Einzelvideo aus Chat geöffnet (Urheber $authors)"
                    Decision.NONE
                } else {
                    note = "Video nicht aus einem Chat geöffnet"
                    Decision.EXIT_TO_INBOX
                }
            }

            ScreenType.OTHER -> {
                val cur = session
                if (cur != null) {
                    val since = otherSince ?: t.also { otherSince = it }
                    if (t - since >= Rules.SESSION_END_AFTER_OTHER_MS) {
                        session = null
                        otherSince = null
                        note = "Einzelvideo verlassen"
                    }
                }
                Decision.NONE
            }
        }
    }

    fun onScroll(pkg: String, info: ScrollInfo): Decision {
        val s = session ?: return Decision.NONE
        if (s.pkg != pkg || !info.isFullscreenPager) return Decision.NONE

        if (info.fromIndex >= 0 && info.toIndex >= 0) {
            val base = s.basePagerIndex
            if (base == null) {
                s.basePagerIndex = info.fromIndex
            } else if (info.fromIndex == info.toIndex && info.fromIndex != base) {
                s.swipeReason = s.swipeReason ?: "Pager-Position $base -> ${info.fromIndex}"
            }
        }
        if (info.scrollY >= 0 && info.screenHeight > 0) {
            val baseY = s.baseScrollY
            if (baseY == null) {
                s.baseScrollY = info.scrollY
            } else if (abs(info.scrollY - baseY) >= info.screenHeight * 0.6) {
                s.swipeReason = s.swipeReason ?: "Pager gescrollt $baseY -> ${info.scrollY}"
            }
        }
        return if (s.swipeReason != null) {
            note = "weitergewischt: ${s.swipeReason}"
            Decision.BACK_TO_CHAT
        } else Decision.NONE
    }
}
