package de.reelblocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryStore : KeyValueStore {
    val map = mutableMapOf<String, Any>()
    override fun getLong(key: String, default: Long) = map[key] as? Long ?: default
    override fun putLong(key: String, value: Long) { map[key] = value }
    override fun getInt(key: String, default: Int) = map[key] as? Int ?: default
    override fun putInt(key: String, value: Int) { map[key] = value }
    override fun getBoolean(key: String, default: Boolean) = map[key] as? Boolean ?: default
    override fun putBoolean(key: String, value: Boolean) { map[key] = value }
    override fun getString(key: String) = map[key] as? String
    override fun putString(key: String, value: String) { map[key] = value }
}

class FakeTime(var wall: Long = 1_800_000_000_000L, var elapsed: Long = 50_000L, var boot: Int = 7) : TimeSource {
    override fun wallMs() = wall
    override fun elapsedMs() = elapsed
    override fun bootCount() = boot
    fun advance(ms: Long) { wall += ms; elapsed += ms }
}

class SuggestedFeedLimiterTest {

    private val store = MemoryStore()
    private val time = FakeTime()
    private fun limiter() = SuggestedFeedLimiter(store, time, limit = 4, quietMs = 10 * 60_000L)
    private val l = limiter()

    private fun post(n: Int) = SuggestedPost("key$n", "user$n")
    private val min = 60_000L

    /** Zeigt nacheinander die Beiträge [from]..[to] (je einer pro Bildschirm). */
    private fun scroll(lim: SuggestedFeedLimiter, from: Int, to: Int): List<SuggestedFeedLimiter.Result> =
        (from..to).map { time.advance(2_000); lim.observe(listOf(post(it))) }

    @Test fun fourSuggestedAreAllowedFifthTriggers() {
        val r = scroll(l, 1, 4)
        assertTrue(r.none { it.trigger })
        assertEquals(4, l.count)
        time.advance(2_000)
        val fifth = l.observe(listOf(post(5)))
        assertTrue(fifth.trigger)
        assertTrue(fifth.locked)
        assertEquals(listOf("user5"), fifth.newlyCounted)
    }

    @Test fun samePostIsCountedOnlyOnce() {
        repeat(20) { time.advance(500); l.observe(listOf(post(1))) }
        assertEquals(1, l.count)
        time.advance(500)
        l.observe(listOf(post(1), post(2), post(2)))
        assertEquals(2, l.count)
    }

    @Test fun emptyScreenDoesNotCount() {
        repeat(10) { time.advance(1_000); l.observe(emptyList()) }
        assertEquals(0, l.count)
    }

    @Test fun twoNewAtOnceCanTrigger() {
        scroll(l, 1, 3)
        time.advance(1_000)
        assertTrue(l.observe(listOf(post(4), post(5))).trigger)
    }

    @Test fun whileLockedAnySuggestedPostTriggersAgainEvenOldOnes() {
        scroll(l, 1, 5)
        time.advance(3 * min)
        assertTrue(l.observe(listOf(post(1))).trigger) // schon gesehener Beitrag
        time.advance(3 * min)
        assertTrue(l.observe(listOf(post(99))).trigger)
    }

    @Test fun lockEndsAfterTenQuietMinutesAndCounterIsZero() {
        scroll(l, 1, 5)
        time.advance(10 * min)
        val r = l.observe(listOf(post(6)))
        assertFalse(r.trigger)
        assertTrue(r.wasReset)
        assertFalse(r.locked)
        assertEquals(1, l.count) // nach dem Reset frisch gezählt
    }

    @Test fun attemptDuringLockRestartsTheTenMinutes() {
        scroll(l, 1, 5)
        time.advance(9 * min)
        assertTrue(l.observe(listOf(post(1))).trigger) // Versuch nach 9 min -> Uhr startet neu
        time.advance(9 * min)
        assertTrue(l.observe(listOf(post(2))).trigger) // erst 9 min ruhig -> noch gesperrt
        time.advance(10 * min)
        assertFalse(l.observe(listOf(post(3))).trigger)
    }

    @Test fun lookingAtFollowedPostsDuringLockDoesNotExtendIt() {
        scroll(l, 1, 5)
        repeat(9) { time.advance(min); l.observe(emptyList()) } // nur Beiträge von Freunden
        time.advance(min)
        assertFalse(l.observe(listOf(post(7))).trigger)
    }

    @Test fun counterResetsAfterTenQuietMinutesWithoutTrigger() {
        scroll(l, 1, 3)
        time.advance(10 * min)
        l.observe(emptyList())
        assertEquals(0, l.count)
        scroll(l, 10, 13)
        assertEquals(4, l.count)
        assertFalse(l.locked)
    }

    @Test fun nineQuietMinutesDoNotResetCounter() {
        scroll(l, 1, 3)
        time.advance(9 * min)
        scroll(l, 4, 4)
        assertEquals(4, l.count)
        time.advance(2_000)
        assertTrue(l.observe(listOf(post(5))).trigger)
    }

    // ── Persistenz ──

    @Test fun counterSurvivesNewInstance() {
        scroll(l, 1, 4)
        val restarted = limiter() // App/Dienst neu gestartet, gleicher Speicher
        assertEquals(4, restarted.count)
        time.advance(2_000)
        assertTrue(restarted.observe(listOf(post(5))).trigger)
    }

    @Test fun seenPostsSurviveNewInstance() {
        scroll(l, 1, 4)
        val restarted = limiter()
        time.advance(2_000)
        assertFalse(restarted.observe(listOf(post(2))).trigger) // schon gezählt, zählt nicht doppelt
        assertEquals(4, restarted.count)
    }

    @Test fun lockSurvivesNewInstance() {
        scroll(l, 1, 5)
        val restarted = limiter()
        time.advance(min)
        assertTrue(restarted.locked)
        assertTrue(restarted.observe(listOf(post(1))).trigger)
    }

    @Test fun lockSurvivesPhoneRebootViaWallClock() {
        scroll(l, 1, 5)
        // Neustart: Laufzeit beginnt bei 0, Startzähler +1, Wanduhr läuft weiter
        time.boot += 1
        time.elapsed = 10_000
        time.wall += 2 * min
        assertTrue(limiter().observe(listOf(post(1))).trigger)
        time.boot += 1
        time.elapsed = 10_000
        time.wall += 11 * min
        assertFalse(limiter().observe(listOf(post(1))).trigger)
    }

    @Test fun movingTheClockForwardDoesNotUnlock() {
        scroll(l, 1, 5)
        time.wall += 60 * min // Uhrzeit verstellt, gleicher Start
        time.elapsed += min
        assertTrue(l.observe(listOf(post(1))).trigger)
    }

    @Test fun lockedUntilIsTenMinutesAfterLastAttempt() {
        val r = scroll(l, 1, 5).last()
        assertEquals(time.wall + 10 * min, r.lockedUntilWallMs)
    }
}
