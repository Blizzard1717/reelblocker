package de.reelblocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

/**
 * Der eigentliche Blocker. Er bekommt (laut accessibility_service_config.xml) nur Ereignisse
 * von Instagram und TikTok, wertet den Bildschirm aus und schickt dich bei Bedarf zurück.
 * Es gibt absichtlich keinen Ausschalter: aus ist er nur, wenn du die Bedienungshilfe
 * deaktivierst oder die App deinstallierst.
 */
class BlockerService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val tracker = SessionTracker { SystemClock.elapsedRealtime() }

    private var pendingPkg: String? = null
    private var evalScheduled = false

    private var cooldownUntil = 0L
    private var exitStep = 0
    private var currentPlan: List<Exit>? = null
    private var onHomeFeed = false
    private var feedLimitQuietUntil = 0L
    private var allowedSince: Long? = null
    private var lastEvalAt = 0L

    private val evalRunnable = Runnable {
        evalScheduled = false
        pendingPkg?.let { evaluate(it) }
    }

    private val diagTick = object : Runnable {
        override fun run() {
            if (Diagnostics.finishIfDue(this@BlockerService)) {
                toast("ReelBlocker: Diagnose fertig. Öffne ReelBlocker zum Teilen.")
            } else if (Diagnostics.state == Diagnostics.State.RECORDING) {
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        running = true
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        Rules.forPackage(pkg) ?: return

        if (Diagnostics.startIfArmed(this, pkg)) {
            toast("ReelBlocker: Diagnose läuft (${Rules.DIAGNOSE_DURATION_MS / 1000} s)")
            handler.postDelayed(diagTick, 1000)
        }

        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> onScroll(pkg, event)
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ->
                Diagnostics.log("EVENT Fensterwechsel $pkg ${event.className}")
        }

        // Fensterwechsel schnell prüfen, Inhaltsänderungen gebündelt und höchstens ~2x pro Sekunde
        // (laufende Videos lösen ständig Inhaltsänderungen aus – das schont den Akku).
        val delay = if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            60L
        } else {
            maxOf(180L, lastEvalAt + MIN_CONTENT_EVAL_INTERVAL_MS - SystemClock.elapsedRealtime())
        }
        scheduleEval(pkg, delay)
    }

    private fun scheduleEval(pkg: String, delayMs: Long) {
        pendingPkg = pkg
        if (evalScheduled) return
        evalScheduled = true
        handler.postDelayed(evalRunnable, delayMs)
    }

    private fun onScroll(pkg: String, event: AccessibilityEvent) {
        val src = event.source
        val rect = Rect()
        src?.getBoundsInScreen(rect)
        val info = ScrollInfo(
            fromIndex = event.fromIndex,
            toIndex = event.toIndex,
            itemCount = event.itemCount,
            scrollY = event.scrollY,
            scrollerHeight = rect.height(),
            screenHeight = resources.displayMetrics.heightPixels,
        )
        var decision = tracker.onScroll(pkg, info)
        val limit = Rules.forPackage(pkg)?.feedLimit
        if (decision == Decision.NONE && onHomeFeed && limit != null && limit.exceeded(info) &&
            SystemClock.elapsedRealtime() >= feedLimitQuietUntil
        ) {
            decision = Decision.FEED_LIMIT
            // Instagram braucht einen Moment, um nach oben zu springen; Scrolls währenddessen nicht erneut werten.
            feedLimitQuietUntil = SystemClock.elapsedRealtime() + FEED_LIMIT_QUIET_MS
        }
        Diagnostics.log(
            "EVENT Scroll $pkg cls=${event.className} id=${src?.viewIdResourceName} " +
                "from=${info.fromIndex} to=${info.toIndex} count=${info.itemCount} scrollY=${info.scrollY} " +
                "h=${info.scrollerHeight}/${info.screenHeight} pager=${info.isFullscreenPager} " +
                "homeFeed=$onHomeFeed -> $decision ${tracker.note}"
        )
        if (decision != Decision.NONE) act(pkg, decision, null, null)
    }

    private fun evaluate(eventPkg: String) {
        lastEvalAt = SystemClock.elapsedRealtime()
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: eventPkg
        val app = Rules.forPackage(pkg) ?: return

        val snap = Snapshotter.capture(root)
        val cls = Classifier.classify(app, snap.nodes)
        val authors = if (cls.type == ScreenType.VIDEO) Classifier.authors(app, snap.nodes) else emptySet()
        val decision = tracker.onScreen(pkg, cls.type, authors)
        onHomeFeed = cls.type == ScreenType.OTHER && app.feedLimit?.isFeed(snap.nodes) == true

        if (Diagnostics.state == Diagnostics.State.RECORDING) {
            Diagnostics.log(
                "BEWERTUNG $pkg: ${cls.type} (${cls.ruleName ?: "keine Regel"}) -> $decision | ${tracker.note}" +
                    (if (authors.isNotEmpty()) " | Urheber=$authors" else "") +
                    (if (onHomeFeed) " | Home-Feed" else "")
            )
            cls.reasons.forEach { Diagnostics.log("   grund: $it") }
            Diagnostics.dumpTree(pkg, snap.nodes, force = decision != Decision.NONE)
        }

        act(pkg, decision, snap, cls.exit)
    }

    private fun act(pkg: String, decision: Decision, snap: Snapshot?, ruleExit: List<Exit>?) {
        val now = SystemClock.elapsedRealtime()
        if (decision == Decision.NONE) {
            val since = allowedSince ?: now.also { allowedSince = it }
            if (now - since >= Rules.EXIT_PLAN_RESET_MS) {
                exitStep = 0
                currentPlan = null
            }
            return
        }
        allowedSince = null

        if (now < cooldownUntil) {
            // Gleich noch einmal nachsehen, ob die letzte Aktion gewirkt hat.
            scheduleEval(pkg, cooldownUntil - now + 50)
            return
        }

        val app = Rules.forPackage(pkg) ?: return
        val plan: List<Exit> = when (decision) {
            Decision.BACK_TO_CHAT -> listOf(Exit.Back, Exit.Back) + app.exitPlan
            Decision.FEED_LIMIT -> app.feedLimit?.exit ?: app.exitPlan
            else -> ruleExit ?: app.exitPlan
        }
        if (currentPlan != plan) {
            currentPlan = plan
            exitStep = 0
        }

        val snapshot = snap ?: rootInActiveWindow?.let { Snapshotter.capture(it) }
        var done = false
        while (!done && exitStep < plan.size) {
            val step = plan[exitStep]
            exitStep++
            done = perform(pkg, step, snapshot)
            Diagnostics.log("AKTION $step -> ${if (done) "ausgeführt" else "nicht möglich"}")
        }
        if (!done) {
            // Plan erschöpft: letzten Schritt (Startbildschirm) wiederholen.
            exitStep = plan.size - 1
            perform(pkg, plan.last(), snapshot)
            Diagnostics.log("AKTION ${plan.last()} (Wiederholung)")
        }

        cooldownUntil = SystemClock.elapsedRealtime() + Rules.ACTION_COOLDOWN_MS
        scheduleEval(pkg, Rules.ACTION_COOLDOWN_MS + 100)
    }

    private fun perform(pkg: String, step: Exit, snap: Snapshot?): Boolean = when (step) {
        is Exit.Back -> performGlobalAction(GLOBAL_ACTION_BACK)
        is Exit.Home -> performGlobalAction(GLOBAL_ACTION_HOME)
        is Exit.DeepLink -> openDeepLink(pkg, step.uri)
        is Exit.Tap -> snap != null && tap(step.signals, snap)
    }

    private fun openDeepLink(pkg: String, uri: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
            .setPackage(pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(packageManager) == null) return false
        return try {
            startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun tap(signals: List<Signal>, snap: Snapshot): Boolean {
        for (s in signals) {
            val idx = snap.nodes.indexOfFirst { s.matches(it) }
            if (idx < 0) continue
            var target: AccessibilityNodeInfo? = snap.refs[idx]
            var hops = 0
            while (target != null && !target.isClickable && hops < 5) {
                target = target.parent
                hops++
            }
            if (target != null && target.isClickable && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
        }
        return false
    }

    private fun toast(msg: String) {
        handler.post { Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show() }
    }

    companion object {
        private const val MIN_CONTENT_EVAL_INTERVAL_MS = 450L
        private const val FEED_LIMIT_QUIET_MS = 2_000L

        /** Für die Anzeige in der App: läuft der Dienst gerade? */
        @Volatile var running: Boolean = false
            private set
    }
}
