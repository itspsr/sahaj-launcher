package com.itspsr.sahaj

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Pure, unit-tested logic for v0.2 smart features. No Android imports here
 * so every rule can be tested on the JVM.
 */
object SmartLogic {

    // ---------- icon placeholder (never-blank guarantee) ----------

    /** First meaningful letter/digit of an app label, upper-cased. */
    fun placeholderInitial(label: String): String {
        val cleaned = label.trim().removePrefix("The ")
        val ch = cleaned.firstOrNull { it.isLetterOrDigit() } ?: return "?"
        return ch.uppercaseChar().toString()
    }

    /**
     * Stable colour index (0..7) for a placeholder avatar, derived from the
     * label so the same app always gets the same colour.
     */
    fun placeholderColorIndex(label: String): Int {
        var h = 0
        for (c in label.lowercase()) h = (h * 31 + c.code) and 0x7fffffff
        return h % PLACEHOLDER_COLORS.size
    }

    /** Muted premium palette (ARGB) for letter avatars. */
    val PLACEHOLDER_COLORS = intArrayOf(
        0xFF3E4A5A.toInt(), 0xFF5A4632.toInt(), 0xFF35544A.toInt(), 0xFF54405C.toInt(),
        0xFF5C3A3A.toInt(), 0xFF3A4E5C.toInt(), 0xFF4E5C3A.toInt(), 0xFF5C5232.toInt()
    )

    // ---------- calculator in search ----------

    /**
     * Evaluate a simple arithmetic expression typed in search, e.g. "250*4",
     * "(1200+300)/5", "15% of 2000" is NOT supported (keep it predictable).
     * Returns null when the text is not a clean expression.
     */
    fun calculate(raw: String): Double? {
        var s = raw.trim().lowercase()
            .replace("×", "*").replace("x", "*").replace("÷", "/")
            .replace(",", "").replace(" ", "")
        if (s.startsWith("=")) s = s.drop(1)
        if (s.length < 3) return null
        if (!s.any { it in "+-*/%" }) return null
        if (!s.all { it.isDigit() || it in "+-*/%.()" }) return null
        return try {
            val parser = Parser(s)
            val v = parser.parseExpr()
            if (!parser.atEnd() || v.isNaN() || v.isInfinite()) null else v
        } catch (_: Exception) {
            null
        }
    }

    fun formatCalc(v: Double): String {
        val rounded = v.roundToLong()
        return if (abs(v - rounded) < 1e-9) {
            "%,d".format(java.util.Locale("en", "IN"), rounded)
        } else {
            val text = "%.4f".format(java.util.Locale.US, v).trimEnd('0').trimEnd('.')
            text
        }
    }

    private class Parser(private val s: String) {
        private var i = 0
        fun atEnd() = i >= s.length
        private fun peek(): Char? = s.getOrNull(i)

        fun parseExpr(): Double {
            var v = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { i++; v += parseTerm() }
                    '-' -> { i++; v -= parseTerm() }
                    else -> return v
                }
            }
        }

        private fun parseTerm(): Double {
            var v = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> { i++; v *= parseFactor() }
                    '/' -> { i++; val d = parseFactor(); if (d == 0.0) throw ArithmeticException(); v /= d }
                    '%' -> { i++; v = v / 100.0 * parseFactor() } // "15%2000" = 15% of 2000
                    else -> return v
                }
            }
        }

        private fun parseFactor(): Double {
            return when (val c = peek() ?: throw IllegalArgumentException()) {
                '(' -> { i++; val v = parseExpr(); if (peek() != ')') throw IllegalArgumentException(); i++; v }
                '-' -> { i++; -parseFactor() }
                '+' -> { i++; parseFactor() }
                else -> {
                    if (!c.isDigit() && c != '.') throw IllegalArgumentException()
                    val start = i
                    while (peek()?.let { it.isDigit() || it == '.' } == true) i++
                    s.substring(start, i).toDouble()
                }
            }
        }
    }

    // ---------- smart favourites (on-device launch counts) ----------

    /** 0=morning(5-11) 1=afternoon(11-17) 2=evening(17-22) 3=night */
    fun timeBucket(hour: Int): Int = when (hour) {
        in 5..10 -> 0
        in 11..16 -> 1
        in 17..21 -> 2
        else -> 3
    }

    /**
     * Rank apps for "For now": launches in the current time bucket
     * count most, total launches break ties. counts: component -> IntArray(4)
     * bucket counts (index 4 may hold total if present).
     */
    fun smartRank(counts: Map<String, IntArray>, bucket: Int, limit: Int = 4): List<String> =
        counts.entries
            .map { (comp, arr) ->
                val inBucket = arr.getOrElse(bucket) { 0 }
                val total = arr.take(4).sum()
                comp to (inBucket * 10 + total)
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }

    // ---------- focus modes ----------

    data class FocusMode(
        val id: String,
        val label: String,
        val labelAlt: String,
        val keywords: List<String>,
        val hourRange: IntRange?
    )

    val FOCUS_MODES = listOf(
        FocusMode("all", "All", "All", emptyList(), null),
        FocusMode("study", "Study", "Study",
            listOf("notes", "drive", "classroom", "kindle", "pdf", "docs", "calculator",
                "dictionary", "chrome", "browser", "velvet", "youtube", "unacademy", "byju"),
            6..11),
        FocusMode("work", "Work", "Work",
            listOf("mail", "gmail", "outlook", "slack", "teams", "zoom", "meet", "docs",
                "sheets", "drive", "calendar", "linkedin", "whatsapp", "phone", "contacts"),
            9..18),
        FocusMode("sleep", "Sleep", "Sleep",
            listOf("clock", "alarm", "music", "spotify", "meditation", "calm", "kindle",
                "books", "notes"),
            22..23),
        FocusMode("family", "Family", "Family",
            listOf("whatsapp", "phone", "camera", "photos", "gallery", "youtube", "messages",
                "contacts", "video"),
            17..21)
    )

    fun focusMode(id: String): FocusMode = FOCUS_MODES.firstOrNull { it.id == id } ?: FOCUS_MODES[0]

    /** Does an app label belong in this focus mode? "all" matches everything. */
    fun inFocus(label: String, modeId: String): Boolean {
        val mode = focusMode(modeId)
        if (mode.id == "all") return true
        val l = label.lowercase()
        return mode.keywords.any { l.contains(it) }
    }

    // ---------- usage breaker (launch-count based, honest) ----------

    /**
     * Gentle reminder when today's launches of a watched app hit the
     * threshold or a multiple of it. Not screen-time — launch count only.
     */
    fun shouldBreak(todayLaunches: Int, threshold: Int): Boolean =
        threshold > 0 && todayLaunches >= threshold && todayLaunches % threshold == 0
}
