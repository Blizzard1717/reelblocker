package de.reelblocker

/**
 * Reine Datenmodelle ohne Android-Abhängigkeit, damit die Erkennung in Unit-Tests
 * (und später mit echten Diagnose-Aufzeichnungen) geprüft werden kann.
 */

/** Ein Element aus dem Accessibility-Baum, auf das Wesentliche reduziert. */
data class Node(
    /** View-ID ohne Paketpräfix, z. B. "clips_tab" statt "com.instagram.android:id/clips_tab". */
    val id: String? = null,
    val cls: String? = null,
    val text: String? = null,
    val desc: String? = null,
    val hint: String? = null,
    val selected: Boolean = false,
    val focused: Boolean = false,
    val editable: Boolean = false,
    val clickable: Boolean = false,
    val visible: Boolean = true,
    val depth: Int = 0,
    /** left, top, right, bottom in Bildschirmpixeln. */
    val bounds: IntArray? = null,
)

/** Was auf dem Bildschirm gerade zu sehen ist. */
enum class ScreenType {
    /** Endlos-Feed: sofort raus (Reels-Tab, Explore, TikTok-Startseite …). */
    BLOCK,
    /** Einzelne Vollbild-Video-Ansicht: erlaubt nur, wenn direkt aus einem Chat geöffnet. */
    VIDEO,
    /** Chat oder Posteingang. */
    CHAT,
    /** Alles andere (Profil, Home-Feed, Stories, Kamera …): erlaubt. */
    OTHER,
}

/**
 * Ein einzelnes Erkennungsmerkmal. Ein Knoten passt, wenn ALLE gesetzten Felder passen.
 * Es zählen nur Knoten, die gerade sichtbar sind.
 */
data class Signal(
    /** Teilstring der View-ID (ohne Paketpräfix), Groß-/Kleinschreibung egal. */
    val id: String? = null,
    /** Regex auf die View-ID (ohne Paketpräfix), wenn ein Teilstring nicht genau genug ist. */
    val idRegex: Regex? = null,
    /** Regex auf Text ODER Content-Description ODER Hint. */
    val label: Regex? = null,
    /** Regex nur auf den Hint (Platzhaltertext in Eingabefeldern). */
    val hint: Regex? = null,
    /** Teilstring des Klassennamens, z. B. "EditText". */
    val cls: String? = null,
    val selected: Boolean? = null,
    val focused: Boolean? = null,
    val editable: Boolean? = null,
    /** true: Text muss gesetzt sein und darf nicht gleich dem Hint sein (= jemand hat getippt). */
    val hasTypedText: Boolean? = null,
) {
    fun matches(n: Node): Boolean {
        if (!n.visible) return false
        if (id != null && (n.id == null || !n.id.contains(id, ignoreCase = true))) return false
        if (idRegex != null && (n.id == null || !idRegex.containsMatchIn(n.id))) return false
        if (label != null) {
            val hit = listOfNotNull(n.text, n.desc, n.hint).any { label.containsMatchIn(it) }
            if (!hit) return false
        }
        if (hint != null && (n.hint == null || !hint.containsMatchIn(n.hint))) return false
        if (cls != null && (n.cls == null || !n.cls.contains(cls, ignoreCase = true))) return false
        if (selected != null && n.selected != selected) return false
        if (focused != null && n.focused != focused) return false
        if (editable != null && n.editable != editable) return false
        if (hasTypedText != null) {
            val typed = !n.text.isNullOrBlank() && n.text != n.hint
            if (typed != hasTypedText) return false
        }
        return true
    }

    fun findIn(nodes: List<Node>): Node? = nodes.firstOrNull { matches(it) }

    override fun toString(): String = buildList {
        id?.let { add("id~$it") }
        idRegex?.let { add("id~/${it.pattern}/") }
        label?.let { add("label~/${it.pattern}/") }
        hint?.let { add("hint~/${it.pattern}/") }
        cls?.let { add("cls~$it") }
        selected?.let { add("selected=$it") }
        focused?.let { add("focused=$it") }
        editable?.let { add("editable=$it") }
        hasTypedText?.let { add("typed=$it") }
    }.joinToString(" ", "[", "]")
}

/**
 * Eine Bildschirm-Regel. Sie greift, wenn
 *  - alle Signale in [all] gefunden werden,
 *  - mindestens [minAny] Signale aus [any] gefunden werden (falls [any] nicht leer ist),
 *  - kein Signal aus [none] gefunden wird.
 * Mehrere Signale werden so kombiniert, damit eine geänderte View-ID nicht alles kaputt macht.
 */
data class ScreenRule(
    val name: String,
    val type: ScreenType,
    val all: List<Signal> = emptyList(),
    val any: List<Signal> = emptyList(),
    val minAny: Int = 1,
    val none: List<Signal> = emptyList(),
    /** Optional: eigener Ausstiegsplan statt des allgemeinen [AppRules.exitPlan]. */
    val exit: List<Exit>? = null,
)

/** Wie die App den Nutzer aus einem gesperrten Bereich holt. */
sealed class Exit {
    /** Einen Knopf in der App antippen (z. B. den Posteingang-Tab). */
    data class Tap(val signals: List<Signal>) : Exit()
    /** Einen Deep Link öffnen, z. B. instagram://direct-inbox. */
    data class DeepLink(val uri: String) : Exit()
    /** Android-Zurück-Taste. */
    data object Back : Exit()
    /** Letzter Ausweg: Startbildschirm. */
    data object Home : Exit()
}

data class AppRules(
    val name: String,
    val packages: Set<String>,
    /** Reihenfolge zählt: die erste passende Regel gewinnt. */
    val screens: List<ScreenRule>,
    /** Knoten, deren Text/Beschreibung den Urheber des gerade gezeigten Videos nennt. */
    val authorSignals: List<Signal>,
    /** Optional: Regex mit einer Gruppe, um aus dem Treffer den Namen herauszuschneiden. */
    val authorExtract: Regex? = null,
    /** Reihenfolge der Ausstiegs-Versuche, wenn ein gesperrter Bereich erkannt wurde. */
    val exitPlan: List<Exit>,
    /** Optional: Begrenzung vorgeschlagener Beiträge im Home-Feed. */
    val suggested: SuggestedPostRules? = null,
)

data class Classification(
    val type: ScreenType,
    val ruleName: String?,
    /** Für die Diagnose: welche Signale gegriffen haben. */
    val reasons: List<String> = emptyList(),
    /** Eigener Ausstiegsplan der Regel, falls gesetzt. */
    val exit: List<Exit>? = null,
)

/**
 * Erkennung vorgeschlagener Beiträge im Home-Feed (Instagram).
 * Ein Beitrag zählt, wenn seine Kopfzeile [postHeader] sichtbar ist UND darin
 * eines der [suggestedMarkers] steckt.
 */
data class SuggestedPostRules(
    /** Nur auf diesem Bildschirm wird gezählt. */
    val feedScreen: ScreenRule,
    val postHeader: Signal,
    val suggestedMarkers: List<Signal>,
    val usernameSignals: List<Signal>,
    val limit: Int,
    val quietMs: Long,
)

/** Ein sichtbarer vorgeschlagener Beitrag. [key] dient zum Wiedererkennen (jeder zählt nur einmal). */
data class SuggestedPost(val key: String, val username: String)
