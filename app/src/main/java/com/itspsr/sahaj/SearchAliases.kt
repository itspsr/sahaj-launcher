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
    fun score(label: String, query: String): Int {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 0
        val l = label.lowercase()
        if (l == q) return 100
        if (l.startsWith(q)) return 90
        if (l.split(" ").any { it.startsWith(q) }) return 80
        if (l.contains(q)) return 70
        // "photo wala" -> strip filler words, then alias lookup
        val cleaned = q.replace(Regex("\\b(wala|wali|app|kholo|open)\\b"), "").trim()
        if (cleaned.isNotEmpty() && cleaned != q) {
            val s = score(label, cleaned)
            if (s > 0) return s - 5
        }
        for ((alias, targets) in aliases) {
            if (cleaned == alias || cleaned.startsWith(alias)) {
                if (targets.any { l.contains(it) }) return 60
            }
        }
        // initials: "gp" -> Google Pay
        val initials = l.split(" ").mapNotNull { it.firstOrNull() }.joinToString("")
        if (initials.startsWith(q.replace(" ", ""))) return 50
        return -1
    }

    fun matches(label: String, query: String): Boolean = score(label, query) >= 0
}
