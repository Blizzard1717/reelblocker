package de.reelblocker

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.FileProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Einzige Activity: nur Einrichtung und Diagnose. Absichtlich ohne Ausschalter,
 * Pause oder Einstellungen.
 */
class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var batteryButton: Button
    private lateinit var diagButton: Button
    private lateinit var diagStatus: TextView
    private lateinit var shareButton: Button

    private val refresher = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = dp(20)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }

        col.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 28f
            setTypeface(typeface, Typeface.BOLD)
        })

        status = TextView(this).apply {
            textSize = 18f
            setPadding(0, dp(12), 0, dp(12))
        }
        col.addView(status)

        col.addView(text(
            "1. Tippe auf „Bedienungshilfen öffnen“, wähle „ReelBlocker“ und schalte es ein. " +
                "2. Schalte danach die Akku-Optimierung für ReelBlocker aus, damit Android den Dienst nicht beendet. " +
                "3. Fertig: Reels, Entdecken und die TikTok-Feeds schicken dich ab jetzt sofort in deine Nachrichten zurück."
        ))

        col.addView(button("Bedienungshilfen öffnen") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        batteryButton = button("Akku-Optimierung ausschalten") { openBatterySettings() }
        col.addView(batteryButton)

        col.addView(View(this).apply {
            setBackgroundColor(Color.LTGRAY)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
                topMargin = dp(24); bottomMargin = dp(16)
            }
        })

        col.addView(TextView(this).apply {
            text = "Diagnose"
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
        })
        col.addView(text(
            "Wenn nach einem Instagram- oder TikTok-Update etwas nicht mehr erkannt wird: " +
                "Tippe auf „Diagnose aufzeichnen“, öffne dann Instagram oder TikTok und zeig die Stelle, " +
                "die falsch behandelt wird. Die Aufzeichnung läuft ${Rules.DIAGNOSE_DURATION_MS / 1000} Sekunden " +
                "ab dem Öffnen der App; das Blockieren bleibt dabei aktiv. Danach hier „Letzte Diagnose teilen“ tippen.\n\n" +
                "Hinweis: Die Datei enthält sichtbare Texte vom Bildschirm (auf 40 Zeichen gekürzt), " +
                "also evtl. auch Chat-Nachrichten. Öffne möglichst einen unverfänglichen Chat."
        ))
        diagButton = button("Diagnose aufzeichnen") {
            Diagnostics.arm()
            refresh()
        }
        col.addView(diagButton)
        diagStatus = text("")
        col.addView(diagStatus)
        shareButton = button("Letzte Diagnose teilen") { shareLatest() }
        col.addView(shareButton)

        col.addView(text("Version ${BuildConfig.VERSION_NAME}").apply {
            setTextColor(Color.GRAY)
            setPadding(0, dp(24), 0, 0)
        })

        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(col)
        })
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresher)
    }

    override fun onPause() {
        handler.removeCallbacks(refresher)
        super.onPause()
    }

    private fun refresh() {
        val enabled = isServiceEnabled()
        status.text = if (enabled) {
            "✅ Aktiv – Reels und Endlos-Feeds werden blockiert."
        } else {
            "❌ Nicht aktiv – bitte in den Bedienungshilfen einschalten."
        }
        status.setTextColor(if (enabled) Color.rgb(0, 130, 60) else Color.rgb(200, 30, 30))

        val pm = getSystemService(POWER_SERVICE) as PowerManager
        val ignoring = pm.isIgnoringBatteryOptimizations(packageName)
        batteryButton.text = if (ignoring) "Akku-Optimierung ist aus ✓" else "Akku-Optimierung ausschalten"

        diagButton.isEnabled = enabled && Diagnostics.state == Diagnostics.State.IDLE
        val latest = Diagnostics.latestFile(this)
        diagStatus.text = when (Diagnostics.state) {
            Diagnostics.State.ARMED -> "Bereit. Öffne jetzt Instagram oder TikTok – die Aufzeichnung startet dann automatisch."
            Diagnostics.State.RECORDING -> "Aufzeichnung läuft noch ${Diagnostics.remainingSeconds()} s …"
            Diagnostics.State.IDLE -> when {
                !enabled -> "Diagnose geht erst, wenn der Dienst aktiv ist."
                latest != null -> "Letzte Aufzeichnung: " +
                    SimpleDateFormat("dd.MM. HH:mm", Locale.GERMANY).format(Date(latest.lastModified()))
                else -> "Noch keine Aufzeichnung."
            }
        }
        shareButton.isEnabled = latest != null && Diagnostics.state == Diagnostics.State.IDLE
    }

    private fun isServiceEnabled(): Boolean {
        val expected = ComponentName(this, BlockerService::class.java)
        val setting = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(setting)
        for (s in splitter) {
            if (ComponentName.unflattenFromString(s) == expected) return true
        }
        return false
    }

    private fun openBatterySettings() {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
        val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        for (i in listOf(direct, list, details)) {
            try {
                startActivity(i)
                return
            } catch (_: Exception) {
            }
        }
    }

    private fun shareLatest() {
        val file = Diagnostics.latestFile(this) ?: return
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ReelBlocker Diagnose ${file.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, "Diagnose teilen"))
    }

    private fun text(s: String) = TextView(this).apply {
        text = s
        textSize = 16f
        setPadding(0, dp(4), 0, dp(8))
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

}
