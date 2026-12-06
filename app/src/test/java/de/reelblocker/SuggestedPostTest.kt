package de.reelblocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testfälle nach der Diagnose vom 06.12.2026 (ReelBlocker 0.2.0, Instagram 457.0.0.55.73, Android 16).
 * Baum-Reihenfolge wie im Snapshot (Tiefensuche), Tiefe = Einrückung.
 */
class SuggestedPostTest {

    private val sp = Rules.IG_SUGGESTED

    private fun tabBar(selected: String = "feed_tab") = listOf(
        Node(id = "tab_bar", cls = "LinearLayout", depth = 2),
        Node(id = "feed_tab", cls = "FrameLayout", desc = "Startseite", selected = selected == "feed_tab", clickable = true, depth = 3),
        Node(id = "search_tab", cls = "FrameLayout", desc = "Suchen und entdecken", selected = selected == "search_tab", clickable = true, depth = 3),
        Node(id = "clips_tab", cls = "FrameLayout", desc = "Reels", selected = selected == "clips_tab", clickable = true, depth = 3),
        Node(id = "direct_tab", cls = "FrameLayout", desc = "Nachricht", selected = selected == "direct_tab", clickable = true, depth = 3),
        Node(id = "profile_tab", cls = "FrameLayout", desc = "Profil", selected = selected == "profile_tab", clickable = true, depth = 3),
    )

    private val title = listOf(Node(id = "title_text", cls = "TextView", text = "Für dich", depth = 3))

    private val demarcator = listOf(
        Node(id = "end_of_feed_demarcator_container", cls = "LinearLayout", depth = 4),
        Node(cls = "TextView", text = "Du hast jetzt alle aktuellen Beiträge gesehen", depth = 5),
        Node(id = "title", cls = "TextView", text = "Für dich vorgeschlagen", depth = 5),
    )

    /** Kopfzeile eines vorgeschlagenen Beitrags wie in der Aufzeichnung. */
    private fun suggestedHeader(user: String, desc: String? = null, label: Boolean = true, follow: Boolean = true, visible: Boolean = true) =
        listOfNotNull(
            Node(id = "row_feed_profile_header", cls = "ViewGroup", desc = desc, visible = visible, depth = 5),
            Node(id = "row_feed_photo_profile_imageview", cls = "ImageView", desc = "Profilbild von $user", visible = visible, depth = 6),
            Node(id = "row_feed_photo_profile_name", cls = "TextView", text = user, visible = visible, depth = 6),
            if (label) Node(id = "secondary_label", cls = "Button", text = "Für dich vorgeschlagen", visible = visible, depth = 6) else null,
            if (follow) Node(id = "inline_follow_button", cls = "Button", text = "Folgen", visible = visible, clickable = true, depth = 6) else null,
        )

    /** Kopfzeile eines Beitrags von jemandem, dem man folgt (kein Vorschlag, kein "Folgen"). */
    private fun followedHeader(user: String) = listOf(
        Node(id = "row_feed_profile_header", cls = "ViewGroup", depth = 5),
        Node(id = "row_feed_photo_profile_name", cls = "TextView", text = user, depth = 6),
    )

    private fun postBody() = listOf(
        Node(id = "video_container", cls = "FrameLayout", depth = 5),
        Node(id = "row_feed_view_group_buttons", cls = "LinearLayout", depth = 5),
        Node(id = "row_feed_button_like", cls = "ImageView", desc = "Gefällt mir", depth = 6),
    )

    private fun feed(vararg posts: List<Node>) = tabBar() + title + posts.flatMap { it + postBody() }

    @Test fun suggestedPostIsCountedFollowedIsNot() {
        val nodes = feed(followedHeader("freund"), suggestedHeader("anna"))
        assertEquals(listOf("anna"), Classifier.suggestedPosts(sp, nodes).map { it.username })
    }

    @Test fun endOfFeedDemarcatorTitleIsNotAPost() {
        val nodes = tabBar() + title + demarcator
        assertEquals(emptyList<SuggestedPost>(), Classifier.suggestedPosts(sp, nodes))
    }

    @Test fun onlySecondaryLabelIsEnough() {
        val nodes = feed(suggestedHeader("bea", follow = false))
        assertEquals(listOf("bea"), Classifier.suggestedPosts(sp, nodes).map { it.username })
    }

    @Test fun onlyFollowButtonIsEnough() {
        val nodes = feed(suggestedHeader("carl", label = false))
        assertEquals(listOf("carl"), Classifier.suggestedPosts(sp, nodes).map { it.username })
    }

    @Test fun englishLabelsWork() {
        val nodes = tabBar() + listOf(
            Node(id = "row_feed_profile_header", depth = 5),
            Node(id = "row_feed_photo_profile_name", text = "dan", depth = 6),
            Node(id = "secondary_label", cls = "Button", text = "Suggested for you", depth = 6),
            Node(id = "inline_follow_button", cls = "Button", text = "Follow", depth = 6),
        )
        assertEquals(listOf("dan"), Classifier.suggestedPosts(sp, nodes).map { it.username })
    }

    @Test fun invisibleHeaderIsNotCounted() {
        val nodes = feed(suggestedHeader("eva", visible = false))
        assertEquals(emptyList<SuggestedPost>(), Classifier.suggestedPosts(sp, nodes))
    }

    @Test fun markersOfNextSiblingDoNotLeakIntoFollowedHeader() {
        // Die Kopfzeile von "freund" endet vor dem Video; der folgende Vorschlag gehört nicht dazu.
        val nodes = feed(followedHeader("freund"), suggestedHeader("anna"))
        val posts = Classifier.suggestedPosts(sp, nodes)
        assertEquals(1, posts.size)
        assertFalse(posts.any { it.username == "freund" })
    }

    @Test fun keyUsesHeaderDescriptionWhenPresent() {
        val a = Classifier.suggestedPosts(sp, feed(suggestedHeader("anna", desc = "anna, vor 2 Tagen")))
        val b = Classifier.suggestedPosts(sp, feed(suggestedHeader("anna", desc = "anna, vor 5 Tagen")))
        assertEquals(1, a.size)
        assertTrue(a[0].key != b[0].key) // zwei Beiträge desselben Accounts zählen getrennt
    }

    @Test fun keyWithoutDescriptionIgnoresSuggestionLabels() {
        val p = Classifier.suggestedPosts(sp, feed(suggestedHeader("anna"))).single()
        assertFalse(p.key.contains("vorgeschlagen"))
        assertFalse(p.key.contains("Folgen"))
        assertTrue(p.key.contains("anna"))
    }

    @Test fun homeFeedIsTheCountingScreen() {
        assertTrue(Classifier.isSuggestedFeed(sp, feed(suggestedHeader("anna"))))
    }

    @Test fun otherTabsAreNotCounted() {
        val nodes = tabBar(selected = "profile_tab") + suggestedHeader("anna")
        assertFalse(Classifier.isSuggestedFeed(sp, nodes))
    }

    @Test fun profileOpenedFromHomeIsNotCounted() {
        val nodes = tabBar() + Node(id = "profile_header_container", depth = 4) + suggestedHeader("anna")
        assertFalse(Classifier.isSuggestedFeed(sp, nodes))
    }

    @Test fun homeFeedItselfIsAllowedScreen() {
        // Der Feed wird nicht pauschal gesperrt – nur der Zähler entscheidet.
        assertEquals(ScreenType.OTHER, Classifier.classify(Rules.INSTAGRAM, feed(suggestedHeader("anna")) + demarcator).type)
    }

    // ── Sprung in die Nachrichten ──

    @Test fun instagramExitTapsDirectTabFirst() {
        val first = Rules.INSTAGRAM.exitPlan.first()
        assertTrue(first is Exit.Tap)
        val tapSignals = (first as Exit.Tap).signals
        val hit = tapSignals.firstNotNullOf { s -> tabBar().firstOrNull { s.matches(it) } }
        assertEquals("direct_tab", hit.id)
        // Fallback ohne ID: Beschreibung "Nachricht" im Tab
        val noId = tabBar().map { if (it.id == "direct_tab") it.copy(id = null) else it }
        val hit2 = tapSignals.firstNotNullOf { s -> noId.firstOrNull { s.matches(it) } }
        assertEquals("Nachricht", hit2.desc)
        // Danach der Deep Link, nicht mehr feed_tab
        assertEquals(Exit.DeepLink("instagram://direct-inbox"), Rules.INSTAGRAM.exitPlan[1])
        assertFalse(Rules.INSTAGRAM.exitPlan.any { it is Exit.Tap && it.signals.any { s -> s.id == "feed_tab" } })
    }

    @Test fun tiktokPackagesAreCovered() {
        assertEquals(Rules.TIKTOK, Rules.forPackage("com.zhiliaoapp.musically"))
        assertEquals(Rules.TIKTOK, Rules.forPackage("com.ss.android.ugc.trill"))
    }

    @Test fun tiktokExitGoesToInboxBeforeBack() {
        val plan = Rules.TIKTOK.exitPlan
        assertTrue(plan.first() is Exit.Tap)
        val firstBack = plan.indexOfFirst { it is Exit.Back }
        val lastDeepLink = plan.indexOfLast { it is Exit.DeepLink }
        assertTrue(lastDeepLink in 0 until firstBack)
    }
}
