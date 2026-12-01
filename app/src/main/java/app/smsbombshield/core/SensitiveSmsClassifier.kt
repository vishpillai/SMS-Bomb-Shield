package app.smsbombshield.core

object SensitiveSmsClassifier {
    private val pattern = Regex(
        "debited|credited|withdraw|a/c|acct|account|\\bupi\\b|netbanking|net banking|\\bbank\\b|" +
            "\\bmpin\\b|\\bcvv\\b|\\bkyc\\b|sim swap|password|login|log in|sign in|transaction|payment",
        RegexOption.IGNORE_CASE,
    )

    /** Bank, UPI or account-login wording. During a flood this may signal a real takeover attempt. */
    fun isSensitive(body: String): Boolean = pattern.containsMatchIn(body)
}

object AllowList {
    fun matches(sender: String, entries: Collection<String>): Boolean =
        entries.any { it.isNotBlank() && sender.contains(it.trim(), ignoreCase = true) }
}
