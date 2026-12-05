package de.reelblocker

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

/** Ein Schnappschuss des Bildschirms: reine Daten + die zugehörigen Android-Knoten (zum Antippen). */
class Snapshot(val nodes: List<Node>, val refs: List<AccessibilityNodeInfo>)

object Snapshotter {

    private const val MAX_NODES = 4000
    private const val MAX_DEPTH = 80

    /** Wie viele Ebenen ein "selected" an Kind-Elemente vererbt wird (Tabs: Rahmen ist ausgewählt, Text darin nicht). */
    private const val SELECTED_INHERIT_LEVELS = 3

    fun capture(root: AccessibilityNodeInfo): Snapshot {
        val nodes = ArrayList<Node>(512)
        val refs = ArrayList<AccessibilityNodeInfo>(512)
        // Tiefensuche ohne Rekursion: (Knoten, Tiefe, geerbte Auswahl-Ebenen)
        val stack = ArrayDeque<Triple<AccessibilityNodeInfo, Int, Int>>()
        stack.addLast(Triple(root, 0, 0))
        val rect = Rect()
        while (stack.isNotEmpty() && nodes.size < MAX_NODES) {
            val (info, depth, inherit) = stack.removeLast()
            info.getBoundsInScreen(rect)
            val ownSelected = info.isSelected
            val node = Node(
                id = info.viewIdResourceName?.substringAfter(":id/"),
                cls = info.className?.toString()?.substringAfterLast('.'),
                text = info.text?.toString(),
                desc = info.contentDescription?.toString(),
                hint = info.hintText?.toString(),
                selected = ownSelected || inherit > 0,
                focused = info.isFocused,
                editable = info.isEditable,
                clickable = info.isClickable,
                visible = info.isVisibleToUser,
                depth = depth,
                bounds = intArrayOf(rect.left, rect.top, rect.right, rect.bottom),
            )
            nodes += node
            refs += info
            if (depth >= MAX_DEPTH) continue
            val childInherit = if (ownSelected) SELECTED_INHERIT_LEVELS else (inherit - 1).coerceAtLeast(0)
            // Rückwärts einfügen, damit die Kinder in Bildschirm-Reihenfolge herauskommen.
            for (i in info.childCount - 1 downTo 0) {
                val child = try { info.getChild(i) } catch (_: Exception) { null } ?: continue
                stack.addLast(Triple(child, depth + 1, childInherit))
            }
        }
        return Snapshot(nodes, refs)
    }
}
