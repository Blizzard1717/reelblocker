package de.reelblocker

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionTrackerTest {

    private var clock = 100_000L
    private val tracker = SessionTracker { clock }
    private val ig = "com.instagram.android"
    private val screenH = 2400

    private fun pager(from: Int, to: Int) =
        ScrollInfo(fromIndex = from, toIndex = to, itemCount = 10, scrollY = -1, scrollerHeight = 2300, screenHeight = screenH)

    @Test fun videoNotFromChatIsBlocked() {
        assertEquals(Decision.EXIT_TO_INBOX, tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna")))
    }

    @Test fun videoFromChatIsAllowed() {
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        clock += 800
        assertEquals(Decision.NONE, tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna")))
        clock += 10_000 // langes Video schauen ist ok
        assertEquals(Decision.NONE, tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna")))
    }

    @Test fun videoTooLongAfterChatIsBlocked() {
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        clock += Rules.CHAT_TO_VIDEO_GRACE_MS + 1
        assertEquals(Decision.EXIT_TO_INBOX, tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna")))
    }

    @Test fun swipeDetectedByAuthorChange() {
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        clock += 500
        tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna"))
        clock += 3000
        assertEquals(Decision.BACK_TO_CHAT, tracker.onScreen(ig, ScreenType.VIDEO, setOf("bob")))
    }

    @Test fun authorLearnedLateStillWorks() {
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        clock += 500
        tracker.onScreen(ig, ScreenType.VIDEO, emptySet()) // Urheber noch nicht geladen
        clock += 500
        assertEquals(Decision.NONE, tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna")))
        clock += 500
        assertEquals(Decision.BACK_TO_CHAT, tracker.onScreen(ig, ScreenType.VIDEO, setOf("bob")))
    }

    @Test fun swipeDetectedByPagerIndex() {
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        clock += 500
        tracker.onScreen(ig, ScreenType.VIDEO, emptySet())
        assertEquals(Decision.NONE, tracker.onScroll(ig, pager(0, 0)))
        assertEquals(Decision.NONE, tracker.onScroll(ig, pager(0, 1))) // mitten im Wischen
        assertEquals(Decision.BACK_TO_CHAT, tracker.onScroll(ig, pager(1, 1)))
    }

    @Test fun smallScrollerLikeCommentsIsIgnored() {
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        clock += 500
        tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna"))
        val comments = ScrollInfo(0, 5, 40, -1, scrollerHeight = 1400, screenHeight = screenH)
        tracker.onScroll(ig, comments)
        assertEquals(Decision.NONE, tracker.onScroll(ig, comments.copy(fromIndex = 6, toIndex = 6)))
    }

    @Test fun backInChatThenNewVideoIsAllowedAgain() {
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        clock += 500
        tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna"))
        assertEquals(Decision.BACK_TO_CHAT, tracker.onScreen(ig, ScreenType.VIDEO, setOf("bob")))
        clock += 500
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        clock += 1000
        assertEquals(Decision.NONE, tracker.onScreen(ig, ScreenType.VIDEO, setOf("carl")))
    }

    @Test fun briefLoadingFrameDoesNotEndSession() {
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        clock += 500
        tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna"))
        clock += 7000
        tracker.onScreen(ig, ScreenType.OTHER, emptySet()) // kurz nicht erkannt
        clock += 300
        assertEquals(Decision.NONE, tracker.onScreen(ig, ScreenType.VIDEO, setOf("anna")))
    }

    @Test fun blockedAreaAlwaysExits() {
        tracker.onScreen(ig, ScreenType.CHAT, emptySet())
        assertEquals(Decision.EXIT_TO_INBOX, tracker.onScreen(ig, ScreenType.BLOCK, emptySet()))
    }
}
