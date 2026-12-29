package com.itspsr.sahaj

/**
 * Hinglish-friendly app search. "photo wala" should find Gallery/Photos,
 * "message wala" should find Messages/WhatsApp, and so on.
 * Pure logic, unit-tested.
 */
object SearchAliases {

    // alias phrase -> label keywords it should match
    private val aliases: Map<String, List<String>> = mapOf(
        "photo" to listOf("gallery", "photos", "camera"),
        "tasveer" to listOf("gallery", "photos"),
        "message" to listOf("messages", "whatsapp", "telegram", "messenger"),
        "chat" to listOf("whatsapp", "telegram", "messenger", "messages"),
        "call" to listOf("phone", "dialer", "contacts"),
        "phone wala" to listOf("phone", "dialer"),
        "gaana" to listOf("music", "spotify", "youtube music", "jiosaavn", "wynk"),
        "gana" to listOf("music", "spotify", "jiosaavn"),
        "video" to listOf("youtube", "mx player", "vlc", "gallery"),
        "paisa" to listOf("paytm", "phonepe", "google pay", "gpay", "bhim", "bank"),
        "payment" to listOf("paytm", "phonepe", "google pay", "gpay", "bhim"),
        "bank" to listOf("bank", "sbi", "hdfc", "icici", "axis", "pnb"),
        "train" to listOf("irctc", "train", "rail"),
        "khana" to listOf("zomato", "swiggy"),
        "shopping" to listOf("amazon", "flipkart", "meesho", "myntra"),
        "samaan" to listOf("amazon", "flipkart", "meesho"),
        "padhai" to listOf("notes", "drive", "classroom", "kindle"),
        "note" to listOf("notes", "keep", "notion"),
        "ghadi" to listOf("clock", "alarm"),
        "alarm" to listOf("clock", "alarm"),
        "mausam" to listOf("weather"),
        "rasta" to listOf("maps", "navigation"),
        "map" to listOf("maps"),
        "setting" to listOf("settings"),
        "camera wala" to listOf("camera"),
        "file" to listOf("files", "file manager", "drive"),
        "browser" to listOf("chrome", "velvet", "browser", "firefox"),
        "net" to listOf("chrome", "velvet", "browser"),
        "email" to listOf("gmail", "mail", "outlook"),
        "mail" to listOf("gmail", "mail", "outlook")
    )

    /**
     * Score an app label against a query. Higher is better, -1 = no match.
     * Exact/prefix matches beat substring, which beats alias matches.
     */
    private val filler = Regex("\\b(wala|wali|app|kholo|open)\\b")
    private val spaces = Regex("\\s+")
    private val separators = Regex("[ ._–-]+")
    private const val KEYS = "22233344455566677778889999"

    fun score(label: String, query: String): Int = matcher(query)(label)

    /** Compile query-dependent work once per keystroke. */
    fun matcher(query: String): (String) -> Int {
        val q = query.trim().lowercase().replace(spaces, " ")
        val cleaned = q.replace(filler, "").trim().replace(spaces, " ")
        val digits = q.length >= 2 && q.all { it in '2'..'9' }
        val compact = q.replace(separators, "")
        return { label ->
            val l = label.lowercase()
            val direct = rank(l, q, compact)
            when {
                direct >= 0 -> direct
                cleaned.isNotEmpty() && cleaned != q ->
                    (rank(l, cleaned, cleaned.replace(separators, "")) - 5).coerceAtLeast(-1)
                digits && l.filter { it in 'a'..'z' }.map { KEYS[it - 'a'] }
                    .joinToString("").startsWith(q) -> 45
                else -> -1
            }
        }
    }

    private fun rank(l: String, q: String, compact: String): Int {
        if (q.isEmpty()) return 0
        if (l == q) return 100
        if (l.startsWith(q)) return 90
        val words = l.split(separators)
        if (words.any { it.startsWith(q) }) return 80
        if (l.contains(q)) return 70
        if (compact.isEmpty()) return -1
        if (words.joinToString("").startsWith(compact)) return 65
        if (aliases[q]?.any { l.contains(it) } == true) return 60
        val initials = words.mapNotNull { it.firstOrNull() }.joinToString("")
        if (initials.startsWith(compact)) return 50
        return -1
    }

    fun matches(label: String, query: String): Boolean = score(label, query) >= 0
}
