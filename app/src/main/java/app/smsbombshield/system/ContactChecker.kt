package app.smsbombshield.system

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

object ContactChecker {
    /** False when READ_CONTACTS is missing, so unknown numbers are treated as non-contacts. */
    fun isContact(context: Context, number: String): Boolean {
        if (number.isBlank() || number.any { it.isLetter() }) return false
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number),
            )
            context.contentResolver.query(
                uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null,
            )?.use { it.moveToFirst() } ?: false
        } catch (_: SecurityException) {
            false
        }
    }
}
