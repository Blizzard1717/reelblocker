package de.reelblocker

import android.content.Context
import android.os.Build
import android.os.SystemClock
import java.io.BufferedWriter
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diagnose-Aufzeichnung: schreibt für [Rules.DIAGNOSE_DURATION_MS] den Accessibility-Baum
 * von Instagram/TikTok, die erkannte Bildschirm-Art und jede Aktion in eine Textdatei.
 * Das Blockieren läuft währenddessen ganz normal weiter.
 *
 * Die Aufzeichnung wird in der App "scharf geschaltet" und beginnt erst, sobald
 * Instagram oder TikTok das erste Mal im Vordergrund ist.
 */
object Diagnostics {

    enum class State { IDLE, ARMED, RECORDING }

    @Volatile var state: State = State.IDLE
        private set

    @Volatile private var startedAt = 0L
    private var writer: BufferedWriter? = null
    private var lastTreeDumpAt = 0L
    private var bytes = 0L

    private const val TREE_DUMP_MIN_INTERVAL_MS = 600L
    private const val MAX_BYTES = 8L * 1024 * 1024
    private const val MAX_TEXT = 40
    private const val KEEP_FILES = 5

    private val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.GERMANY)

    fun dir(context: Context): File = File(context.cacheDir, "diagnose").apply { mkdirs() }

    fun latestFile(context: Context): File? =
        dir(context).listFiles { f -> f.name.endsWith(".txt") }?.maxByOrNull { it.lastModified() }

    fun remainingSeconds(): Long =
        if (state != State.RECORDING) 0
        else ((Rules.DIAGNOSE_DURATION_MS - (SystemClock.elapsedRealtime() - startedAt)) / 1000).coerceAtLeast(0)

    /** Aus der App aufgerufen. */
    fun arm() {
        if (state == State.IDLE) state = State.ARMED
    }

    /** Vom Dienst aufgerufen, sobald ein Ereignis aus Instagram/TikTok kommt. Liefert true, wenn gerade gestartet. */
    @Synchronized
    fun startIfArmed(context: Context, pkg: String): Boolean {
        if (state != State.ARMED) return false
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.GERMANY).format(Date())
        val file = File(dir(context), "reelblocker-diagnose-$stamp.txt")
        writer = file.bufferedWriter()
        startedAt = SystemClock.elapsedRealtime()
        lastTreeDumpAt = 0L
        bytes = 0L
        state = State.RECORDING
        write("ReelBlocker Diagnose")
        write("Zeit: ${Date()}")
        write("ReelBlocker: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        write("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}), Gerät: ${Build.MANUFACTURER} ${Build.MODEL}")
        write("Sprache: ${Locale.getDefault()}")
        for (p in Rules.ALL_PACKAGES) {
            val v = try {
                context.packageManager.getPackageInfo(p, 0).versionName
            } catch (_: Exception) { null }
            if (v != null) write("App: $p Version $v")
        }
        write("Erste App: $pkg")
        write("Texte sind auf $MAX_TEXT Zeichen gekürzt.")
        write("Legende Baum: Einrückung=Tiefe, S=selected F=focused E=editable C=clickable  (unsichtbar)=nicht sichtbar")
        write("=".repeat(70))
        return true
    }

    @Synchronized
    fun log(line: String) {
        if (state != State.RECORDING) return
        write("${timeFmt.format(Date())} $line")
    }

    /** Baum schreiben – gedrosselt, außer [force] (z. B. wenn gerade blockiert wurde). */
    @Synchronized
    fun dumpTree(pkg: String, nodes: List<Node>, force: Boolean) {
        if (state != State.RECORDING) return
        val t = SystemClock.elapsedRealtime()
        if (!force && t - lastTreeDumpAt < TREE_DUMP_MIN_INTERVAL_MS) return
        lastTreeDumpAt = t
        write("${timeFmt.format(Date())} ---- BAUM $pkg (${nodes.size} Knoten) ----")
        for (n in nodes) write(formatNode(n))
        write("---- ENDE BAUM ----")
    }

    /** Liefert true, wenn die Aufzeichnung gerade beendet wurde. */
    @Synchronized
    fun finishIfDue(context: Context): Boolean {
        if (state != State.RECORDING) return false
        val over = SystemClock.elapsedRealtime() - startedAt >= Rules.DIAGNOSE_DURATION_MS || bytes > MAX_BYTES
        if (!over) return false
        write("=".repeat(70))
        write("Ende der Aufzeichnung")
        try { writer?.close() } catch (_: Exception) {}
        writer = null
        state = State.IDLE
        cleanup(context)
        return true
    }

    private fun cleanup(context: Context) {
        val files = dir(context).listFiles()?.sortedByDescending { it.lastModified() } ?: return
        files.drop(KEEP_FILES).forEach { it.delete() }
    }

    private fun write(s: String) {
        val w = writer ?: return
        try {
            w.write(s)
            w.newLine()
            bytes += s.length + 1
        } catch (_: Exception) {}
    }

    private fun clip(s: String?): String? =
        s?.replace('\n', ' ')?.let { if (it.length > MAX_TEXT) it.take(MAX_TEXT) + "…(+${it.length - MAX_TEXT})" else it }

    fun formatNode(n: Node): String = buildString {
        append("  ".repeat(n.depth.coerceAtMost(40)))
        append(n.cls ?: "?")
        n.id?.let { append(" id=").append(it) }
        clip(n.text)?.let { append(" text=\"").append(it).append('"') }
        clip(n.desc)?.let { append(" desc=\"").append(it).append('"') }
        clip(n.hint)?.let { append(" hint=\"").append(it).append('"') }
        val flags = buildString {
            if (n.selected) append('S')
            if (n.focused) append('F')
            if (n.editable) append('E')
            if (n.clickable) append('C')
        }
        if (flags.isNotEmpty()) append(" [").append(flags).append(']')
        n.bounds?.let { append(" (").append(it.joinToString(",")).append(')') }
        if (!n.visible) append(" (unsichtbar)")
    }
}
