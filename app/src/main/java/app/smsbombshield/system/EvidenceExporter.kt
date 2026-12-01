package app.smsbombshield.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import app.smsbombshield.data.AppDatabase
import app.smsbombshield.data.BombEvent
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object EvidenceExporter {
    private val fmt get() = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    fun toCsv(events: List<BombEvent>): String {
        val f = fmt
        val sb = StringBuilder("time,type,sender,suppressed,sensitive\n")
        events.forEach {
            sb.append(f.format(Date(it.timestamp))).append(',')
                .append(it.type).append(',')
                .append(csv(it.sender)).append(',')
                .append(it.suppressed).append(',')
                .append(it.sensitive).append('\n')
        }
        return sb.toString()
    }

    fun summary(events: List<BombEvent>): String {
        if (events.isEmpty()) return "No events recorded."
        val f = fmt
        val sms = events.count { it.type.name == "SMS" }
        val senders = events.map { it.sender }.distinct().size
        return "Harassment log: ${events.size} events ($sms SMS, ${events.size - sms} calls) " +
            "from $senders distinct senders between ${f.format(Date(events.first().timestamp))} " +
            "and ${f.format(Date(events.last().timestamp))}."
    }

    suspend fun shareIntent(context: Context): Intent {
        val events = AppDatabase.get(context).events().all()
        val dir = File(context.cacheDir, "evidence").apply { mkdirs() }
        val file = File(dir, "bomb-evidence.csv").apply { writeText(toCsv(events)) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, summary(events))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** Neutralises spreadsheet formulas, but leaves ordinary phone numbers like +91... untouched. */
    private fun csv(value: String): String {
        val first = value.firstOrNull()
        val risky = first != null &&
            (first in "=@\t\r" || (first in "+-" && value.getOrNull(1)?.isDigit() != true))
        val safe = if (risky) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
