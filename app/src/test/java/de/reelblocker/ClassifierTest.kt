package de.reelblocker

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Prüft die Regeln gegen nachgebaute Bildschirme. Sobald echte Diagnose-Aufzeichnungen
 * vorliegen, sollten hier Ausschnitte daraus als Testfälle landen.
 */
class ClassifierTest {

    private val ig = Rules.INSTAGRAM
    private val tt = Rules.TIKTOK

    private fun igNav(selected: String) = listOf("feed_tab", "search_tab", "clips_tab", "direct_tab", "profile_tab")
        .map { Node(id = it, selected = it == selected, clickable = true) }

    private fun type(app: AppRules, nodes: List<Node>) = Classifier.classify(app, nodes).type

    // ── Instagram ──

    @Test fun igReelsTabIsBlocked() =
        assertEquals(ScreenType.BLOCK, type(ig, igNav("clips_tab") + Node(id = "clips_viewer_view_pager")))

    @Test fun igReelsTabByGermanLabelIsBlocked() =
        assertEquals(ScreenType.BLOCK, type(ig, listOf(Node(desc = "Reels", selected = true))))

    @Test fun igExploreGridIsBlocked() =
        assertEquals(ScreenType.BLOCK, type(ig, igNav("search_tab") + Node(id = "action_bar_search_edit_text", editable = true, hint = "Suchen")))

    @Test fun igActiveSearchIsAllowed() = assertEquals(
        ScreenType.OTHER,
        type(ig, igNav("search_tab") + Node(id = "action_bar_search_edit_text", editable = true, focused = true, hint = "Suchen"))
    )

    @Test fun igProfileFromSearchIsAllowed() =
        assertEquals(ScreenType.OTHER, type(ig, igNav("search_tab") + Node(id = "profile_header_container")))

    @Test fun igHomeFeedWithInlineReelIsAllowed() =
        assertEquals(ScreenType.OTHER, type(ig, igNav("feed_tab") + Node(id = "clips_video_container")))

    @Test fun igFullscreenReelWithoutNavIsVideo() =
        assertEquals(ScreenType.VIDEO, type(ig, listOf(Node(id = "clips_viewer_view_pager"), Node(id = "clips_author_username", text = "anna"))))

    @Test fun igHomeFeedEndMarkerIsBlockedWithOwnExit() {
        val c = Classifier.classify(ig, igNav("feed_tab") + Node(text = "Du bist auf dem neuesten Stand"))
        assertEquals(ScreenType.BLOCK, c.type)
        assertEquals("Instagram: Ende des Home-Feeds", c.ruleName)
        assertEquals(true, c.exit?.first() is Exit.Tap)
    }

    @Test fun igEnglishCaughtUpWithCurlyApostropheIsBlocked() =
        assertEquals(ScreenType.BLOCK, type(ig, igNav("feed_tab") + Node(text = "You’re all caught up")))

    @Test fun igSuggestedPostsHeaderIsBlocked() =
        assertEquals(ScreenType.BLOCK, type(ig, igNav("feed_tab") + Node(text = "Vorgeschlagene Beiträge")))

    @Test fun igSuggestedPostsOutsideHomeFeedIsAllowed() =
        assertEquals(ScreenType.OTHER, type(ig, igNav("profile_tab") + Node(text = "Vorgeschlagene Beiträge")))

    @Test fun igNormalHomeFeedIsAllowedAndRecognizedAsFeed() {
        val nodes = igNav("feed_tab") + Node(id = "row_feed_photo_profile_name", text = "anna")
        assertEquals(ScreenType.OTHER, type(ig, nodes))
        assertEquals(true, ig.feedLimit!!.isFeed(nodes))
    }

    @Test fun igFeedLimitTriggersOnlyDeepInTallList() {
        val limit = ig.feedLimit!!
        val h = 2400
        fun scroll(from: Int, scrollerHeight: Int = 2000) = ScrollInfo(from, from + 2, 300, -1, scrollerHeight, h)
        assertEquals(false, limit.exceeded(scroll(10)))
        assertEquals(false, limit.exceeded(scroll(Rules.IG_HOME_FEED_MAX_ITEM_INDEX)))
        assertEquals(true, limit.exceeded(scroll(Rules.IG_HOME_FEED_MAX_ITEM_INDEX + 1)))
        // Story-Leiste oben (flach) zählt nicht
        assertEquals(false, limit.exceeded(scroll(Rules.IG_HOME_FEED_MAX_ITEM_INDEX + 50, scrollerHeight = 300)))
    }

    @Test fun igChatThreadIsChat() =
        assertEquals(ScreenType.CHAT, type(ig, listOf(Node(id = "row_thread_composer_edittext", editable = true, hint = "Nachricht …"))))

    @Test fun igStoriesAreAllowed() =
        assertEquals(ScreenType.OTHER, type(ig, listOf(Node(id = "reel_viewer_media_container"))))

    @Test fun igInvisibleNodesAreIgnored() =
        assertEquals(ScreenType.OTHER, type(ig, listOf(Node(id = "clips_tab", selected = true, visible = false))))

    // ── TikTok ──

    private val ttNav = listOf(
        Node(desc = "Startseite"), Node(desc = "Freunde"), Node(desc = "Posteingang"), Node(desc = "Profil"),
    )
    private val ttRail = listOf(
        Node(desc = "Video liken"), Node(desc = "Kommentare lesen oder hinzufügen"), Node(desc = "Video teilen"),
        Node(text = "@someone"),
    )

    @Test fun ttForYouIsBlocked() =
        assertEquals(ScreenType.BLOCK, type(tt, listOf(Node(text = "Folge ich"), Node(text = "Für dich")) + ttRail + ttNav))

    @Test fun ttEnglishForYouIsBlocked() =
        assertEquals(ScreenType.BLOCK, type(tt, listOf(Node(text = "Following"), Node(text = "For You"))))

    @Test fun ttFriendsFeedViaNavIsBlocked() =
        assertEquals(ScreenType.BLOCK, type(tt, ttRail + ttNav))

    @Test fun ttSelectedHomeTabIsBlocked() =
        assertEquals(ScreenType.BLOCK, type(tt, listOf(Node(desc = "Startseite", selected = true))))

    @Test fun ttSingleVideoIsVideo() =
        assertEquals(ScreenType.VIDEO, type(tt, ttRail))

    @Test fun ttInboxIsChat() = assertEquals(
        ScreenType.CHAT,
        type(tt, listOf(Node(desc = "Startseite"), Node(desc = "Posteingang", selected = true), Node(text = "Aktivität"), Node(text = "Kommentare")))
    )

    @Test fun ttOwnProfileIsAllowed() = assertEquals(
        ScreenType.OTHER,
        type(tt, ttNav + listOf(Node(text = "Profil teilen"), Node(desc = "Favoriten"), Node(desc = "Gefällt mir")))
    )

    @Test fun ttAuthorIsExtracted() =
        assertEquals(setOf("someone"), Classifier.authors(tt, ttRail))

    @Test fun igAuthorIsExtractedFromProfilePicture() =
        assertEquals(setOf("anna.b"), Classifier.authors(ig, listOf(Node(desc = "Profilbild von anna.b"))))
}
