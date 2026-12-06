package de.reelblocker

/** Ordnet einen Bildschirm-Schnappschuss einer [ScreenRule] zu. Reine Logik, ohne Android. */
object Classifier {

    fun classify(app: AppRules, nodes: List<Node>): Classification {
        for (rule in app.screens) {
            val reasons = matchRule(rule, nodes) ?: continue
            return Classification(rule.type, rule.name, reasons, rule.exit)
        }
        return Classification(ScreenType.OTHER, null)
    }

    /** Liefert die Begründung, wenn die Regel greift, sonst null. */
    fun matchRule(rule: ScreenRule, nodes: List<Node>): List<String>? {
        val reasons = mutableListOf<String>()
        for (s in rule.all) {
            val hit = s.findIn(nodes) ?: return null
            reasons += "all $s -> ${describe(hit)}"
        }
        if (rule.any.isNotEmpty()) {
            var count = 0
            for (s in rule.any) {
                val hit = s.findIn(nodes) ?: continue
                count++
                reasons += "any $s -> ${describe(hit)}"
            }
            if (count < rule.minAny) return null
        }
        for (s in rule.none) {
            if (s.findIn(nodes) != null) return null
        }
        return reasons
    }

    /** Urheber (z. B. "@name") des gerade sichtbaren Videos – zur Erkennung von "weitergewischt". */
    fun authors(app: AppRules, nodes: List<Node>): Set<String> {
        val out = linkedSetOf<String>()
        for (s in app.authorSignals) {
            for (n in nodes) {
                if (!s.matches(n)) continue
                val raw = (n.text?.takeIf { it.isNotBlank() } ?: n.desc)?.trim() ?: continue
                val name = app.authorExtract?.find(raw)?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() } ?: raw
                if (name.length in 2..60) out += name.removePrefix("@").lowercase()
            }
        }
        return out
    }

    /** Ist gerade der Bildschirm zu sehen, auf dem vorgeschlagene Beiträge gezählt werden? */
    fun isSuggestedFeed(rules: SuggestedPostRules, nodes: List<Node>): Boolean =
        matchRule(rules.feedScreen, nodes) != null

    /**
     * Alle sichtbaren vorgeschlagenen Beiträge. Die Knotenliste ist in Baum-Reihenfolge (Tiefensuche),
     * deshalb gehören alle direkt folgenden Knoten mit größerer Tiefe zur Kopfzeile.
     */
    fun suggestedPosts(rules: SuggestedPostRules, nodes: List<Node>): List<SuggestedPost> {
        val out = mutableListOf<SuggestedPost>()
        for ((i, header) in nodes.withIndex()) {
            if (!rules.postHeader.matches(header)) continue
            var end = i + 1
            while (end < nodes.size && nodes[end].depth > header.depth) end++
            val group = nodes.subList(i, end)

            val markerNodes = group.filter { n -> rules.suggestedMarkers.any { it.matches(n) } }
            if (markerNodes.isEmpty()) continue

            val username = rules.usernameSignals.firstNotNullOfOrNull { s ->
                group.firstOrNull { s.matches(it) }?.let { it.text ?: it.desc }
            } ?: group.firstNotNullOfOrNull { n ->
                n.text?.takeIf { it.isNotBlank() && n !in markerNodes }
            } ?: "?"

            // Wiedererkennung: Beschreibung der Kopfzeile (enthält meist Name + Zeit),
            // sonst alle Texte der Kopfzeile außer "Für dich vorgeschlagen"/"Folgen".
            val key = header.desc?.takeIf { it.isNotBlank() }
                ?: group.filter { it !in markerNodes }
                    .flatMap { listOfNotNull(it.text, it.desc) }
                    .filter { it.isNotBlank() }
                    .joinToString(" | ")
                    .ifBlank { username }
            val cleanKey = key.replace('\n', ' ').take(200)
            if (out.none { it.key == cleanKey }) out += SuggestedPost(cleanKey, username.trim())
        }
        return out
    }

    fun describe(n: Node): String = buildList {
        n.id?.let { add("id=$it") }
        n.text?.let { add("text=\"${it.take(40)}\"") }
        n.desc?.let { add("desc=\"${it.take(40)}\"") }
        if (n.selected) add("selected")
    }.joinToString(" ")
}
