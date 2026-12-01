package app.smsbombshield.core

/** Recognises SMS headers (DLT sender IDs) registered by well-known Indian banks. */
object KnownBanks {
    // Distinctive bank names: any header starting with one of these counts.
    private val stems = listOf(
        "HDFC", "ICICI", "SBI", "AXIS", "KOTAK", "CANBK", "CANBNK", "IDFC", "YESB", "INDUS",
        "FEDBK", "FEDBNK", "UNIONB", "IDBI", "BANDH", "AUBANK", "AUSFB", "HSBC", "CITIBK",
        "SCBANK", "AMEXIN", "PAYTMB",
    )

    // Short names are matched exactly so unrelated senders cannot slip in.
    private val exact = setOf(
        "SBMSBI", "PNBSMS", "PNBBNK", "BOBSMS", "BOBCRD", "BOBBNK", "BOIIND", "BOIBNK", "UBINBK",
        "UBIBNK", "IOBCHN", "IOBSMS", "RBLBNK", "RBLCRD", "KVBANK", "KARBNK", "DCBBNK", "SIBSMS",
        "MAHABK", "CBSSBI",
    )

    // Headers look like "VM-HDFCBK" or "VM-HDFCBK-S": operator prefix, core ID, optional category.
    private val header = Regex("^(?:[A-Z]{2}-)?([A-Z0-9]{3,11})(?:-[A-Z])?$")

    fun isBankSender(sender: String): Boolean {
        val core = header.matchEntire(sender.trim().uppercase())?.groupValues?.get(1) ?: return false
        return core in exact || stems.any { core.startsWith(it) }
    }
}
