package app.smsbombshield.core

object SensitiveSmsClassifier {
    private val bankNames = Regex(
        "\\b(hdfc|icici|sbi|state bank|axis ?bank|axisbk|kotak|pnb|punjab national|bank of baroda|" +
            "canara|idfc|yes ?bank|indusind|federal ?bank|union bank|indian bank|rbl|bandhan|" +
            "paytm ?payments|phonepe|gpay|google pay|bhim)",
        RegexOption.IGNORE_CASE,
    )
    private val strongTerms = Regex(
        "net ?banking|\\bmpin\\b|\\bcvv\\b|sim swap|upi pin|collect request|card ending",
        RegexOption.IGNORE_CASE,
    )
    private val moneyMoved = Regex("\\b(debited|credited|withdrawn|transferred)\\b", RegexOption.IGNORE_CASE)
    private val accountRef = Regex(
        "\\ba/?c\\b|\\bacct\\b|account (no|number|ending)|\\bxx\\d{3,4}|\\*{2,}\\d{3,4}|\\bupi\\b",
        RegexOption.IGNORE_CASE,
    )

    /**
     * True only for banking-style messages: a known bank/payment name, a banking-only term, or money
     * moving on an account. Plain OTPs, logins and promos from other services are not flagged.
     */
    fun isSensitive(sender: String, body: String): Boolean =
        bankNames.containsMatchIn(sender) ||
            bankNames.containsMatchIn(body) ||
            strongTerms.containsMatchIn(body) ||
            (moneyMoved.containsMatchIn(body) && accountRef.containsMatchIn(body))
}

object AllowList {
    fun matches(sender: String, entries: Collection<String>): Boolean =
        entries.any { it.isNotBlank() && sender.contains(it.trim(), ignoreCase = true) }
}
