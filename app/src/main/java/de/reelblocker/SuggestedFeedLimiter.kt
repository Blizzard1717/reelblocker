package de.reelblocker

/** Einfacher dauerhafter Speicher (auf dem Handy: SharedPreferences; in Tests: eine Map). */
interface KeyValueStore {
    fun getLong(key: String, default: Long): Long
    fun putLong(key: String, value: Long)
    fun getInt(key: String, default: Int): Int
    fun putInt(key: String, value: Int)
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}

/**
 * Zeitquelle. Wanduhr allein ließe sich durch Verstellen der Uhrzeit austricksen,
 * die Laufzeit seit dem Start ([elapsedMs]) nicht – die springt aber bei einem Neustart auf 0.
 * Darum: innerhalb desselben Starts ([bootCount]) zählt die Laufzeit, nach einem Neustart die Wanduhr.
 */
interface TimeSource {
    fun wallMs(): Long
    fun elapsedMs(): Long
    fun bootCount(): Int
}

/**
 * Zählt vorgeschlagene Beiträge im Instagram-Home-Feed und sperrt den vorgeschlagenen Feed.
 *
 *  - Jeder vorgeschlagene Beitrag zählt einmal.
 *  - Sobald mehr als [limit] gezählt sind: Sprung in die Nachrichten, und gesperrt.
 *  - Gesperrt: jeder sichtbare vorgeschlagene Beitrag löst sofort wieder den Sprung aus
 *    und startet die Ruhezeit neu.
 *  - Waren [quietMs] lang keine vorgeschlagenen Beiträge sichtbar: Sperre aus, Zähler auf 0.
 *  - Alles wird sofort in [store] gespeichert und überlebt App-/Dienst-/Handy-Neustarts.
 */
class SuggestedFeedLimiter(
    private val store: KeyValueStore,
    private val time: TimeSource,
    private val limit: Int = Rules.IG_SUGGESTED_LIMIT,
    private val quietMs: Long = Rules.IG_SUGGESTED_QUIET_MS,
) {
    data class Result(
        /** true = jetzt in die Nachrichten springen. */
        val trigger: Boolean,
        val count: Int,
        val limit: Int,
        /** Benutzernamen der Beiträge, die bei diesem Aufruf neu gezählt wurden. */
        val newlyCounted: List<String>,
        val locked: Boolean,
        /** Wanduhr-Zeitpunkt, an dem die Sperre frühestens endet (falls gesperrt). */
        val lockedUntilWallMs: Long?,
        /** true, wenn wegen der Ruhezeit gerade alles zurückgesetzt wurde. */
        val wasReset: Boolean,
    )

    val count: Int get() = store.getInt(K_COUNT, 0)
    val locked: Boolean get() = store.getBoolean(K_LOCKED, false)

    fun observe(visible: List<SuggestedPost>): Result {
        var reset = false
        if (hasLastSeen() && msSinceLastSeen() >= quietMs) {
            clear()
            reset = true
        }
        if (visible.isEmpty()) return result(trigger = false, newly = emptyList(), reset = reset)

        markSeenNow()

        if (locked) return result(trigger = true, newly = emptyList(), reset = reset)

        val seen = loadSeen()
        val newly = mutableListOf<String>()
        var c = count
        for (p in visible) {
            if (p.key in seen) continue
            seen += p.key
            newly += p.username
            c++
        }
        if (newly.isNotEmpty()) {
            store.putInt(K_COUNT, c)
            saveSeen(seen)
        }
        val trigger = c > limit
        if (trigger) store.putBoolean(K_LOCKED, true)
        return result(trigger = trigger, newly = newly, reset = reset)
    }

    /** Kurzbeschreibung für die Diagnose. */
    fun status(): String {
        val until = lockedUntilWallMs()
        return "Zähler $count/$limit" + if (locked && until != null) ", gesperrt bis ${fmt(until)}" else ", nicht gesperrt"
    }

    // ── intern ──

    private fun result(trigger: Boolean, newly: List<String>, reset: Boolean) = Result(
        trigger = trigger,
        count = count,
        limit = limit,
        newlyCounted = newly,
        locked = locked,
        lockedUntilWallMs = if (locked) lockedUntilWallMs() else null,
        wasReset = reset,
    )

    private fun hasLastSeen() = store.getLong(K_LAST_WALL, -1L) >= 0

    private fun lockedUntilWallMs(): Long? =
        store.getLong(K_LAST_WALL, -1L).takeIf { it >= 0 }?.plus(quietMs)

    private fun msSinceLastSeen(): Long {
        val sameBoot = store.getInt(K_LAST_BOOT, Int.MIN_VALUE) == time.bootCount()
        val lastElapsed = store.getLong(K_LAST_ELAPSED, -1L)
        val now = time.elapsedMs()
        return if (sameBoot && lastElapsed >= 0 && now >= lastElapsed) {
            now - lastElapsed
        } else {
            // Nach einem Neustart: Wanduhr. Zurückgestellte Uhr zählt als "keine Zeit vergangen".
            (time.wallMs() - store.getLong(K_LAST_WALL, 0L)).coerceAtLeast(0L)
        }
    }

    private fun markSeenNow() {
        store.putLong(K_LAST_WALL, time.wallMs())
        store.putLong(K_LAST_ELAPSED, time.elapsedMs())
        store.putInt(K_LAST_BOOT, time.bootCount())
    }

    private fun clear() {
        store.putInt(K_COUNT, 0)
        store.putBoolean(K_LOCKED, false)
        store.putString(K_SEEN, "")
        store.putLong(K_LAST_WALL, -1L)
        store.putLong(K_LAST_ELAPSED, -1L)
    }

    private fun loadSeen(): LinkedHashSet<String> =
        store.getString(K_SEEN)?.split(SEP)?.filter { it.isNotEmpty() }?.toCollection(LinkedHashSet()) ?: LinkedHashSet()

    private fun saveSeen(seen: LinkedHashSet<String>) {
        store.putString(K_SEEN, seen.toList().takeLast(MAX_SEEN).joinToString(SEP))
    }


    companion object {
        fun fmt(wall: Long): String =
            java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.GERMANY).format(java.util.Date(wall))

        private const val SEP = "\u0001"
        private const val MAX_SEEN = 300
        private const val K_COUNT = "ig_suggested_count"
        private const val K_LOCKED = "ig_suggested_locked"
        private const val K_SEEN = "ig_suggested_seen"
        private const val K_LAST_WALL = "ig_suggested_last_wall"
        private const val K_LAST_ELAPSED = "ig_suggested_last_elapsed"
        private const val K_LAST_BOOT = "ig_suggested_last_boot"
    }
}
