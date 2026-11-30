package com.umutk.pulse

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle

/** Serializes Office Recent updates in Pulse's main process while the Office viewer runs in :office. */
class OfficeRecentProvider : ContentProvider() {
    override fun onCreate() = true
    override fun getType(uri: Uri): String? = null
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val c = context ?: error("Office Recent provider has no context")
        val data = extras ?: error("Office Recent update has no data")
        val uri = data.getString("uri") ?: error("Office Recent update is missing its URI")
        when (method) {
            "add" -> OfficePrefs.addRecentLocal(
                c,
                uri,
                data.getString("name") ?: error("Office Recent update is missing its name"),
                data.getString("kind") ?: error("Office Recent update is missing its kind"),
            )
            "forget" -> OfficePrefs.forgetLocal(c, uri)
            else -> error("Unknown Office Recent operation: $method")
        }
        return Bundle.EMPTY
    }
}
