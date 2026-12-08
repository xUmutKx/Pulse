package com.umutk.pulse.features.watch

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.SmsManager
import org.json.JSONArray
import org.json.JSONObject

/** Messages for Pulse Watch: the phone's SMS conversations, one conversation, and sending an answer (with Pulse's SMS permissions on the phone). */
object WatchSms {
    private fun can(c: Context, p: String) = c.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    private val names = HashMap<String, String>()

    private fun name(c: Context, address: String): String = names.getOrPut(address) {
        if (!can(c, Manifest.permission.READ_CONTACTS)) return address
        runCatching {
            c.contentResolver.query(Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address)), arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull() ?: address
    }

    /** The newest conversations: who, the last line, when, unread. */
    fun threads(c: Context): JSONObject {
        if (!can(c, Manifest.permission.READ_SMS)) return JSONObject().put("err", "Pulse has no SMS permission on the phone")
        val seen = LinkedHashMap<Long, JSONObject>()
        runCatching {
            c.contentResolver.query(Telephony.Sms.CONTENT_URI, arrayOf(Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.READ, Telephony.Sms.TYPE),
                null, null, Telephony.Sms.DATE + " DESC LIMIT 400")?.use { q ->
                while (q.moveToNext() && seen.size < 30) {
                    val t = q.getLong(0)
                    val o = seen[t]
                    if (o == null) {
                        val a = q.getString(1).orEmpty()
                        seen[t] = JSONObject().put("t", t).put("a", a).put("n", name(c, a)).put("b", q.getString(2).orEmpty().take(120)).put("d", q.getLong(3))
                            .put("u", if (q.getInt(4) == 0 && q.getInt(5) == Telephony.Sms.MESSAGE_TYPE_INBOX) 1 else 0).put("me", q.getInt(5) != Telephony.Sms.MESSAGE_TYPE_INBOX)
                    } else if (q.getInt(4) == 0 && q.getInt(5) == Telephony.Sms.MESSAGE_TYPE_INBOX) o.put("u", o.optInt("u") + 1)
                }
            }
        }
        return JSONObject().put("items", JSONArray(seen.values.toList()))
    }

    /** One conversation, the last 40 messages, oldest first. */
    fun thread(c: Context, id: Long): JSONObject {
        if (!can(c, Manifest.permission.READ_SMS)) return JSONObject().put("err", "no permission")
        val arr = ArrayList<JSONObject>()
        runCatching {
            c.contentResolver.query(Telephony.Sms.CONTENT_URI, arrayOf(Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE), Telephony.Sms.THREAD_ID + "=?", arrayOf(id.toString()), Telephony.Sms.DATE + " DESC LIMIT 40")
                ?.use { q -> while (q.moveToNext()) arr.add(JSONObject().put("b", q.getString(0).orEmpty()).put("d", q.getLong(1)).put("me", q.getInt(2) != Telephony.Sms.MESSAGE_TYPE_INBOX)) }
        }
        return JSONObject().put("items", JSONArray(arr.reversed()))
    }

    fun send(c: Context, to: String, body: String): JSONObject {
        if (to.isBlank() || body.isBlank()) return JSONObject().put("err", "empty")
        if (!can(c, Manifest.permission.SEND_SMS)) return JSONObject().put("err", "Pulse has no SMS permission on the phone")
        return runCatching {
            @Suppress("DEPRECATION") val sm = if (android.os.Build.VERSION.SDK_INT >= 31) c.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
            sm.sendMultipartTextMessage(to, null, sm.divideMessage(body), null, null)
            // kept in the phone's Sent box like a message typed there
            runCatching { c.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, android.content.ContentValues().apply { put(Telephony.Sms.ADDRESS, to); put(Telephony.Sms.BODY, body); put(Telephony.Sms.DATE, System.currentTimeMillis()) }) }
            JSONObject().put("ok", true)
        }.getOrElse { JSONObject().put("err", it.message ?: "failed") }
    }
}
