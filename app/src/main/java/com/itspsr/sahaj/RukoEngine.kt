package com.itspsr.sahaj

/**
 * Ruko Shield (Pro) — local scam checker core, ported in spirit from
 * RukoCheck India. 100% on-device heuristics: no network, no AI claims.
 * It can warn, it can never guarantee safety. Pure logic, unit-tested.
 */
object RukoEngine {

    enum class Verdict { GREEN, YELLOW, RED }

    data class Result(
        val verdict: Verdict,
        val score: Int, // 0..100 risk
        val reasons: List<String>
    )

    private data class Rule(val points: Int, val reason: String, val test: (String) -> Boolean)

    private val shorteners = listOf(
        "bit.ly", "tinyurl", "t.co/", "goo.gl", "rb.gy", "cutt.ly",
        "shorturl", "is.gd", "ow.ly", "rebrand.ly", "s.id/"
    )
    private val riskyTlds = listOf(
        ".xyz", ".top", ".click", ".loan", ".win", ".buzz", ".rest", ".cfd", ".sbs"
    )
    private val brandWords = listOf(
        "sbi", "hdfc", "icici", "paytm", "phonepe", "gpay", "googlepay",
        "amazon", "flipkart", "irctc", "aadhaar", "pan", "kyc", "bank"
    )

    private val rules: List<Rule> = listOf(
        Rule(35, "It asks for an OTP / PIN / CVV — banks never ask for these") {
            Regex("\\b(otp|pin|cvv|password)\\b").containsMatchIn(it) &&
                Regex("(share|bata|batao|send|bhejo|enter|dalo|give)").containsMatchIn(it)
        },
        Rule(25, "It threatens that your account will be blocked") {
            Regex("(account|khata|sim|card).{0,30}(band|block|suspend|deactivat|freeze)").containsMatchIn(it) ||
                Regex("(band|block).{0,20}(ho jayega|hoga)").containsMatchIn(it)
        },
        Rule(25, "It dangles a lottery / prize in front of you") {
            Regex("(lottery|prize|inaam|jeet|winner|won|crore|lakh).{0,40}(claim|milega|mila|won|jeeta)").containsMatchIn(it) ||
                it.contains("lottery") || it.contains("kbc")
        },
        Rule(20, "It pressures you to act immediately") {
            Regex("(urgent|turant|abhi|immediately|last chance|aaj hi|within \\d+ (hour|minute|ghante))").containsMatchIn(it)
        },
        Rule(20, "A link is sent in the name of a KYC update") {
            it.contains("kyc") && (it.contains("http") || it.contains("link") || it.contains("update karo"))
        },
        Rule(30, "It asks you to install an APK file — the most dangerous sign") {
            it.contains(".apk") || Regex("(apk|app).{0,20}(install|download) karo").containsMatchIn(it)
        },
        Rule(25, "It asks you to send money or approve a collect request") {
            Regex("(collect request|approve karo|pin dalo|payment karo|paise bhejo|send money|transfer karo)").containsMatchIn(it)
        },
        Rule(20, "It asks for details in the name of a refund / cashback") {
            Regex("(refund|cashback).{0,40}(link|click|details|account|upi)").containsMatchIn(it)
        },
        Rule(15, "Shortened link — the real website is hidden") { t ->
            shorteners.any { t.contains(it) }
        },
        Rule(15, "The link uses an IP address, not a website name") {
            Regex("https?://\\d{1,3}(\\.\\d{1,3}){3}").containsMatchIn(it)
        },
        Rule(15, "Suspicious website ending (jaise .xyz, .top, .click)") { t ->
            riskyTlds.any { t.contains(it) }
        },
        Rule(20, "It uses a bank/brand name but the link is not the real website") { t ->
            val hasBrand = brandWords.any { t.contains(it) }
            val hasLink = t.contains("http") || Regex("[a-z0-9-]+\\.(com|in|net|org|xyz|top|click)").containsMatchIn(t)
            val official = listOf(
                "sbi.co.in", "hdfcbank.com", "icicibank.com", "paytm.com",
                "phonepe.com", "amazon.in", "flipkart.com", "irctc.co.in", "uidai.gov.in"
            ).any { t.contains(it) }
            hasBrand && hasLink && !official
        },
        Rule(15, "Looks like a work-from-home earning trap") {
            Regex("(ghar baithe|part.?time job|daily \\d+|roz ke|earn money|kamai).{0,40}(whatsapp|telegram|join|apply)").containsMatchIn(it)
        },
        Rule(15, "Promises guaranteed investment returns") {
            Regex("(guaranteed|double|2x|100%).{0,30}(return|munafa|profit|paisa)").containsMatchIn(it)
        }
    )

    fun check(input: String): Result {
        val t = input.lowercase().trim()
        if (t.isEmpty()) {
            return Result(Verdict.GREEN, 0, listOf("Nothing to check yet — paste a message or link."))
        }
        var score = 0
        val reasons = mutableListOf<String>()
        for (rule in rules) {
            if (rule.test(t)) {
                score += rule.points
                reasons.add(rule.reason)
            }
        }
        score = score.coerceAtMost(100)
        val verdict = when {
            score >= 40 -> Verdict.RED
            score >= 15 -> Verdict.YELLOW
            else -> Verdict.GREEN
        }
        if (reasons.isEmpty()) {
            reasons.add("No known scam pattern found — still, never share your OTP/PIN with anyone.")
        }
        return Result(verdict, score, reasons)
    }
}
