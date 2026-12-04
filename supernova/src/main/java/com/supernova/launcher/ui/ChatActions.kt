package com.supernova.launcher.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract

/** Pulse: a contact found by search can be written or called in the chat apps on the phone (WhatsApp, Beeper), straight from its row. */
object ChatActions {
    const val WHATSAPP = "com.whatsapp"
    const val WHATSAPP_B = "com.whatsapp.w4b"
    const val BEEPER = "com.beeper.android"
    private const val WA_CALL = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"

    fun installed(c: Context, pkg: String) = runCatching { c.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

    fun whatsapp(c: Context): String? = listOf(WHATSAPP, WHATSAPP_B).firstOrNull { installed(c, it) }

    /** Opens the chat with this number in WhatsApp. */
    fun waMessage(c: Context, pkg: String, number: String) {
        val digits = number.filter { it.isDigit() || it == '+' }.removePrefix("+")
        start(c, Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=$digits")).setPackage(pkg))
    }

    /** The WhatsApp voice call row of this contact (the call starts at once), null when WhatsApp did not sync one. */
    fun waCallRow(c: Context, contactId: Long): Long? = runCatching {
        c.contentResolver.query(ContactsContract.Data.CONTENT_URI, arrayOf(ContactsContract.Data._ID),
            "${ContactsContract.Data.CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?", arrayOf(contactId.toString(), WA_CALL), null)
            ?.use { if (it.moveToFirst()) it.getLong(0) else null }
    }.getOrNull()

    fun waCall(c: Context, pkg: String, dataId: Long) {
        start(c, Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://com.android.contacts/data/$dataId"), WA_CALL).setPackage(pkg))
    }

    /** Beeper takes the number as a text message (its SMS bridge, or the chat of that number). */
    fun beeperMessage(c: Context, number: String) {
        start(c, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number))).setPackage(BEEPER))
    }

    private fun start(c: Context, i: Intent) {
        runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { runCatching { c.packageManager.getLaunchIntentForPackage(i.`package` ?: return)?.let { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }
    }
}
