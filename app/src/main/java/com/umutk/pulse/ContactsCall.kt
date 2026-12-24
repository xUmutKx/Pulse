package com.umutk.pulse

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

/** The phone app's own choices. Everything beyond a plain phone is off until it is switched on. */
object CtPhone {
    var swipe by mutableStateOf(false)
    var fullPhoto by mutableStateOf(false)
    var buzz by mutableStateOf(false)
    var tones by mutableStateOf(false)
    var flip by mutableStateOf(false)
    var quietUnknown by mutableStateOf(false)
    var group by mutableStateOf(true)
    var details by mutableStateOf(false)
    var confirm by mutableStateOf(false)
    var speaker by mutableStateOf(false)
    /** Key size of the keypad and of the call buttons: 0 small, 1 normal, 2 large. */
    var size by mutableStateOf(1)
    /** Which page the phone opens on: 3 keypad, 4 recents, 1 favourites. */
    var start by mutableStateOf(3)

    /** Keypad, recents and contacts on a floating bar (the Material looks); off: the five plain tabs. */
    var three by mutableStateOf(true)
    var hideBlocked by mutableStateOf(false)
    var hideOther by mutableStateOf(false)
    /** Numbers behind the held keys 2 to 9. */
    var speed by mutableStateOf<Map<Int, String>>(emptyMap())
    private var words by mutableStateOf("")
    /** The missed call whose card was closed. */
    var seen by mutableStateOf(0L)

    /** The four short answers sent when a call is declined with a message. */
    var replies: List<String>
        get() = words.split('\n').filter { it.isNotBlank() }.ifEmpty { listOf(ctr("I'll call you back.", "Seni sonra ararım."), ctr("I can't talk now.", "Şu an konuşamıyorum."), ctr("I'm on my way.", "Yoldayım."), ctr("Can you text me?", "Mesaj atar mısın?")) }
        set(v) { words = v.joinToString("\n") { it.replace('\n', ' ').trim() } }

    private fun sp(c: Context) = c.getSharedPreferences("contacts_phone", Context.MODE_PRIVATE)
    fun load(c: Context) {
        val p = sp(c)
        swipe = p.getBoolean("swipe", false); fullPhoto = p.getBoolean("fullPhoto", false); buzz = p.getBoolean("buzz", false); tones = p.getBoolean("tones", false)
        flip = p.getBoolean("flip", false); quietUnknown = p.getBoolean("quietUnknown", false); group = p.getBoolean("group", true); details = p.getBoolean("details", false)
        confirm = p.getBoolean("confirm", false); speaker = p.getBoolean("speaker", false); size = p.getInt("size", 1); start = p.getInt("start", 3)
        three = p.getBoolean("three", true); hideBlocked = p.getBoolean("hideBlocked", false); hideOther = p.getBoolean("hideOther", false); words = p.getString("words", "") ?: ""; seen = p.getLong("seen", 0)
        speed = (2..9).mapNotNull { k -> p.getString("speed$k", null)?.takeIf { it.isNotBlank() }?.let { k to it } }.toMap()
    }
    fun save(c: Context) {
        sp(c).edit().putBoolean("swipe", swipe).putBoolean("fullPhoto", fullPhoto).putBoolean("buzz", buzz).putBoolean("tones", tones).putBoolean("flip", flip)
            .putBoolean("quietUnknown", quietUnknown).putBoolean("group", group).putBoolean("details", details).putBoolean("confirm", confirm).putBoolean("speaker", speaker)
            .putInt("size", size).putInt("start", start).putBoolean("three", three).putBoolean("hideBlocked", hideBlocked).putBoolean("hideOther", hideOther).putString("words", words).putLong("seen", seen)
            .also { e -> (2..9).forEach { k -> e.putString("speed$k", speed[k]) } }.apply()
    }

    /** Whether Pulse is the phone app now: only then do calls come to it. */
    fun isDefault(c: Context): Boolean = Build.VERSION.SDK_INT >= 23 && runCatching { (c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager).defaultDialerPackage == c.packageName }.getOrDefault(false)

    /** The system's own question "make this the phone app?"; null where the phone has none. */
    fun askIntent(c: Context): Intent? = when {
        Build.VERSION.SDK_INT >= 29 -> runCatching {
            val rm = c.getSystemService(android.app.role.RoleManager::class.java)
            if (rm.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER)) rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_DIALER) else null
        }.getOrNull()
        Build.VERSION.SDK_INT >= 23 -> Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, c.packageName)
        else -> null
    }

    /** Codes typed on the keypad (*#06# and the like) that the phone answers itself. */
    fun code(c: Context, n: String): Boolean {
        if (!isDefault(c)) return false
        if (n.startsWith("*#*#") && n.endsWith("#*#*") && n.length > 8 && Build.VERSION.SDK_INT >= 26)
            return runCatching { (c.getSystemService(Context.TELEPHONY_SERVICE) as android.telephony.TelephonyManager).sendDialerSpecialCode(n.substring(4, n.length - 4)) }.isSuccess
        return n.endsWith("#") && runCatching { (c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager).handleMmi(n) }.getOrDefault(false)
    }

    /** Blocks a number for the whole phone; only the phone app may. */
    fun block(c: Context, number: String): Boolean = Build.VERSION.SDK_INT >= 24 && runCatching {
        c.contentResolver.insert(android.provider.BlockedNumberContract.BlockedNumbers.CONTENT_URI, android.content.ContentValues().apply {
            put(android.provider.BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number)
        }) != null
    }.getOrDefault(false)
}

/** Who is at the other end. */
internal class CtWho(val name: String, val number: String, val photo: String?, val lookup: String, val known: Boolean)

/** The calls of this moment, for the call screen. */
@RequiresApi(23)
internal object CtCalls {
    /** Raised on every change; the screen reads it and with it the calls. */
    var rev by mutableIntStateOf(0)
    var audio by mutableStateOf<CallAudioState?>(null)
    var service: CtCallService? = null
    val all = ArrayList<Call>()
    /** The call that has just ended, for the page that stays a moment after it. */
    var ended by mutableStateOf<CtWho?>(null)
    val out = HashSet<Call>()
    private val who = HashMap<Call, CtWho>()

    fun top(): List<Call> = all.filter { it.parent == null }
    fun ringing(): Call? = top().firstOrNull { it.state == Call.STATE_RINGING }
    fun main(): Call? = ringing() ?: top().firstOrNull { it.state != Call.STATE_HOLDING && it.state != Call.STATE_DISCONNECTED } ?: top().firstOrNull()
    fun number(c: Call): String = c.details?.handle?.schemeSpecificPart.orEmpty().let { Uri.decode(it) }
    fun group(c: Call) = c.details?.hasProperty(Call.Details.PROPERTY_CONFERENCE) == true
    fun who(c: Call): CtWho = who[c] ?: number(c).let { n -> CtWho(c.details?.callerDisplayName?.takeIf { it.isNotBlank() } ?: n.ifBlank { ctr("Private number", "Gizli numara") }, n, null, "", false) }
    fun named(c: Call, w: CtWho) { who[c] = w; rev++ }
    fun gone(c: Call) {
        if (all.size == 1 && (c in out || (c.details?.connectTimeMillis ?: 0L) > 0L) && !group(c)) ended = who(c)
        out.remove(c); all.remove(c); who.remove(c); rev++
    }
    fun state(c: Call): String = when (c.state) {
        Call.STATE_RINGING -> ctr("Incoming call", "Gelen arama")
        Call.STATE_HOLDING -> ctr("On hold", "Beklemede")
        Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> ctr("Call ended", "Arama bitti")
        Call.STATE_SELECT_PHONE_ACCOUNT -> "SIM"
        Call.STATE_ACTIVE -> ""
        else -> ctr("Calling", "Aranıyor")
    }
    fun answer(c: Call) { runCatching { c.answer(VideoProfile.STATE_AUDIO_ONLY) } }
    fun end(c: Call) { runCatching { if (c.state == Call.STATE_RINGING) c.reject(false, null) else c.disconnect() } }

    /** The SIM cards (or accounts) this call may go out with. */
    @Suppress("DEPRECATION")
    fun accounts(ctx: Context, c: Call): List<Pair<PhoneAccountHandle, String>> {
        val tm = ctx.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        val given = c.details?.intentExtras?.getParcelableArrayList<PhoneAccountHandle>(Call.AVAILABLE_PHONE_ACCOUNTS)
            ?: c.details?.extras?.getParcelableArrayList<PhoneAccountHandle>(Call.AVAILABLE_PHONE_ACCOUNTS)
        val l: List<PhoneAccountHandle> = given ?: runCatching { tm.callCapablePhoneAccounts }.getOrNull().orEmpty()
        return l.mapIndexed { i, h -> h to (runCatching { tm.getPhoneAccount(h)?.label?.toString() }.getOrNull()?.takeIf { it.isNotBlank() } ?: "SIM ${i + 1}") }
    }

    /** The contact of a number, by the phone's own lookup. */
    fun find(ctx: Context, number: String): CtWho? = if (number.isBlank()) null else runCatching {
        val p = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
        ctx.contentResolver.query(Uri.withAppendedPath(p, Uri.encode(number)), arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME, ContactsContract.PhoneLookup.PHOTO_URI, ContactsContract.PhoneLookup.LOOKUP_KEY), null, null, null)?.use { c ->
            if (c.moveToFirst()) CtWho(c.getString(0) ?: number, number, c.getString(1), c.getString(2) ?: "", true) else null
        }
    }.getOrNull()
}

/** Telecom binds this while Pulse is the phone app and there is a call. */
@RequiresApi(23)
class CtCallService : InCallService() {
    private val io = Executors.newSingleThreadExecutor()
    private val ui = android.os.Handler(android.os.Looper.getMainLooper())
    private val nm by lazy { getSystemService(NOTIFICATION_SERVICE) as NotificationManager }
    private val changes = object : Call.Callback() {
        override fun onStateChanged(c: Call, state: Int) { if (state == Call.STATE_ACTIVE) active(); changed() }
        override fun onDetailsChanged(c: Call, details: Call.Details) = changed()
        override fun onConferenceableCallsChanged(c: Call, l: MutableList<Call>) = changed()
        override fun onParentChanged(c: Call, parent: Call?) = changed()
        override fun onChildrenChanged(c: Call, children: MutableList<Call>) = changed()
    }
    private val buttons = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { when (i.action) { END -> CtCalls.main()?.let { CtCalls.end(it) }; MUTE -> setMuted(callAudioState?.isMuted != true) } }
    }

    override fun onCreate() {
        super.onCreate()
        CtPrefs.load(this); CtPhone.load(this)
        CtCalls.service = this
        ContextCompat.registerReceiver(this, buttons, IntentFilter().apply { addAction(END); addAction(MUTE) }, ContextCompat.RECEIVER_NOT_EXPORTED)
        if (Build.VERSION.SDK_INT >= 26) {
            // the system rings: the channel itself is silent
            nm.createNotificationChannel(NotificationChannel(IN, ctr("Incoming calls", "Gelen aramalar"), NotificationManager.IMPORTANCE_HIGH).apply { setSound(null, null); enableVibration(false); lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC })
            nm.createNotificationChannel(NotificationChannel(ON, ctr("Ongoing call", "Süren arama"), NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null) })
        }
    }

    override fun onCallAdded(call: Call) {
        CtCalls.all.add(call); CtCalls.rev++
        call.registerCallback(changes)
        val incoming = call.state == Call.STATE_RINGING
        CtCalls.ended = null
        if (!incoming) { CtCalls.out.add(call); open() }
        changed()
        val n = CtCalls.number(call)
        io.execute {
            val w = CtCalls.find(this, n)
            ui.post {
                if (call !in CtCalls.all) return@post
                if (w != null) CtCalls.named(call, w)
                else if (incoming && CtPhone.quietUnknown) quiet()
                changed()
            }
        }
    }

    override fun onCallRemoved(call: Call) { call.unregisterCallback(changes); CtCalls.gone(call); changed() }
    @Deprecated("Deprecated in Java") override fun onCallAudioStateChanged(s: CallAudioState) { CtCalls.audio = s; changed() }
    override fun onBringToForeground(showDialpad: Boolean) = open()
    override fun onDestroy() {
        runCatching { unregisterReceiver(buttons) }
        nm.cancel(ID); io.shutdown()
        if (CtCalls.service === this) { CtCalls.service = null; CtCalls.all.clear(); CtCalls.out.clear(); CtCalls.audio = null; CtCalls.rev++ }
        super.onDestroy()
    }

    fun quiet() { runCatching { (getSystemService(TELECOM_SERVICE) as TelecomManager).silenceRinger() } }
    fun mute(on: Boolean) = setMuted(on)
    @Suppress("DEPRECATION") fun route(r: Int) = setAudioRoute(r)

    private fun open() { runCatching { startActivity(Intent(this, CtCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)) } }

    private fun active() {
        if (CtPhone.buzz) runCatching {
            @Suppress("DEPRECATION") (getSystemService(VIBRATOR_SERVICE) as android.os.Vibrator).let { v ->
                if (Build.VERSION.SDK_INT >= 26) v.vibrate(android.os.VibrationEffect.createOneShot(60, android.os.VibrationEffect.DEFAULT_AMPLITUDE)) else v.vibrate(60)
            }
        }
        // the speaker from the start, unless a headset is there
        val s = callAudioState
        if (CtPhone.speaker && s != null && s.route == CallAudioState.ROUTE_EARPIECE) route(CallAudioState.ROUTE_SPEAKER)
    }

    private fun changed() {
        CtCalls.rev++
        val c = CtCalls.main()
        if (c == null || c.state == Call.STATE_DISCONNECTED) { nm.cancel(ID); return }
        val w = CtCalls.who(c); val ring = c.state == Call.STATE_RINGING
        val flag = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        fun screen(code: Int, answer: Boolean) = PendingIntent.getActivity(this, code, Intent(this, CtCallActivity::class.java).setAction(if (answer) ANSWER else Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flag)
        fun button(code: Int, act: String) = PendingIntent.getBroadcast(this, code, Intent(act).setPackage(packageName), flag)
        val b = NotificationCompat.Builder(this, if (ring) IN else ON).setSmallIcon(R.drawable.ic_call_small).setContentTitle(w.name)
            .setContentText(CtCalls.state(c).ifBlank { ctr("Ongoing call", "Süren arama") }).setContentIntent(screen(1, false)).setOngoing(true).setOnlyAlertOnce(!ring)
            .setCategory(NotificationCompat.CATEGORY_CALL).setPriority(if (ring) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_LOW).setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        val since = c.details?.connectTimeMillis ?: 0L
        if (c.state == Call.STATE_ACTIVE && since > 0) b.setWhen(since).setUsesChronometer(true).setShowWhen(true)
        if (ring) {
            b.setFullScreenIntent(screen(1, false), true)
            b.addAction(0, ctr("Decline", "Reddet"), button(3, END)); b.addAction(0, ctr("Answer", "Yanıtla"), screen(2, true))
        } else {
            b.addAction(0, ctr("Hang up", "Kapat"), button(3, END))
            b.addAction(0, if (callAudioState?.isMuted == true) ctr("Unmute", "Sesi aç") else ctr("Mute", "Sessiz"), button(4, MUTE))
        }
        runCatching { nm.notify(ID, b.build()) }
    }

    companion object {
        const val ANSWER = "com.umutk.pulse.call.ANSWER"
        private const val END = "com.umutk.pulse.call.END"; private const val MUTE = "com.umutk.pulse.call.MUTE"
        private const val IN = "call_in"; private const val ON = "call_on"; private const val ID = 7421
    }
}
