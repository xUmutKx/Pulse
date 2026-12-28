package com.umutk.pulse.extras.routine

import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject

/** One trigger, condition or step: what it is and how it is set. */
internal data class Block(val kind: String, val a: Map<String, String> = emptyMap()) {
    fun s(k: String, d: String = "") = a[k]?.takeIf { it.isNotEmpty() } ?: d
    fun i(k: String, d: Int = 0) = a[k]?.trim()?.toDoubleOrNull()?.toInt() ?: d
    fun b(k: String) = a[k] == "1"
    fun json(): JSONObject = JSONObject().put("k", kind).also { o -> for ((k, v) in a) if (v.isNotEmpty()) o.put(k, v) }
    companion object {
        fun of(o: JSONObject): Block { val m = LinkedHashMap<String, String>(); for (k in o.keys()) if (k != "k") m[k] = o.optString(k).take(4000); return Block(o.optString("k"), m) }
    }
}

/** A routine: what starts it, what must hold, and what it does one after the other. */
internal data class Routine(val id: String, val name: String, val icon: String = "bolt", val color: Int = 0, val on: Boolean = true, val any: Boolean = false,
    val starts: List<Block> = emptyList(), val conds: List<Block> = emptyList(), val steps: List<Block> = emptyList(), val from: String = "") {
    fun json(): JSONObject = JSONObject().put("id", id).put("name", name).put("icon", icon).put("color", color).put("on", on).put("any", any).put("from", from)
        .put("starts", arr(starts)).put("conds", arr(conds)).put("steps", arr(steps))
    companion object {
        private fun arr(l: List<Block>) = JSONArray().also { a -> l.forEach { a.put(it.json()) } }
        private fun blocks(o: JSONObject, k: String, ok: (String) -> Boolean): List<Block> { val a = o.optJSONArray(k) ?: return emptyList(); return (0 until minOf(a.length(), 200)).mapNotNull { a.optJSONObject(it) }.map { Block.of(it) }.filter { ok(it.kind) } }
        /** Reads a routine; blocks this version does not know are left out. */
        fun of(o: JSONObject, id: String = o.optString("id")): Routine = Routine(id, o.optString("name").take(80), o.optString("icon", "bolt"), o.optInt("color"), o.optBoolean("on", true), o.optBoolean("any"),
            blocks(o, "starts") { Kinds.start(it) != null }, blocks(o, "conds") { Kinds.cond(it) != null }, blocks(o, "steps") { Kinds.step(it) != null }, o.optString("from"))
        fun newId() = java.util.UUID.randomUUID().toString().take(8)
    }
}

/** How a value is asked for. [type]: text, long, num, time, days, app, choice, bool. */
internal class Field(val key: String, val type: String, val label: String, val def: String = "", val min: Int = 0, val max: Int = 100, val unit: String = "", val options: List<Pair<String, String>> = emptyList(), val optional: Boolean = false)

/** [needs]: the accesses it cannot work without (see RoAccess). */
internal class Kind(val id: String, val group: String, val icon: String, val name: String, val fields: List<Field> = emptyList(), val needs: List<String> = emptyList()) {
    fun fresh() = Block(id, fields.filter { it.def.isNotEmpty() }.associate { it.key to it.def })
}

/** A list with names in it: made again when the language changes. */
internal class InTongue<T>(private val make: () -> T) {
    private var made: Pair<Boolean, T>? = null
    @Synchronized operator fun getValue(o: Any?, p: kotlin.reflect.KProperty<*>): T { val t = tr("e", "t") == "t"; made?.let { if (it.first == t) return it.second }; return make().also { made = t to it } }
}

internal object Kinds {
    private fun text(k: String, en: String, t: String, d: String = "", opt: Boolean = false) = Field(k, "text", tr(en, t), d, optional = opt)
    private fun long(k: String, en: String, t: String, opt: Boolean = false) = Field(k, "long", tr(en, t), optional = opt)
    private fun num(k: String, en: String, t: String, d: Int, min: Int, max: Int, unit: String = "") = Field(k, "num", tr(en, t), "$d", min, max, unit)
    private fun time(k: String, en: String, t: String, d: String) = Field(k, "time", tr(en, t), d)
    private fun days() = Field("days", "days", tr("Days", "Günler"), "1234567")
    private fun app(opt: Boolean = false) = Field("app", "app", tr("App", "Uygulama"), optional = opt)
    private fun pick(k: String, en: String, t: String, vararg o: Pair<String, String>) = Field(k, "choice", tr(en, t), o[0].first, options = o.toList())
    private fun onOff(third: Boolean = false) = Field("to", "choice", tr("State", "Durum"), "on", options = listOf("on" to tr("On", "Açık"), "off" to tr("Off", "Kapalı")) + if (third) listOf("flip" to tr("Switch over", "Tersine çevir")) else emptyList())
    private val root = listOf("root")

    val starts: List<Kind> by InTongue { val tm = tr("Time", "Zaman"); val pw = tr("Battery", "Pil"); val cn = tr("Connections", "Bağlantılar"); val sc = tr("Screen and phone", "Ekran ve telefon"); val ap = tr("Apps and messages", "Uygulama ve mesaj")
        listOf(
            Kind("time", tm, "clock", tr("At a time", "Belirli saatte"), listOf(time("at", "Time", "Saat", "08:00"), days()), listOf("alarm")),
            Kind("every", tm, "timer", tr("Every so often", "Belirli aralıkla"), listOf(num("min", "Every", "Aralık", 30, 1, 1440, tr("min", "dk")), time("from", "From", "Başlangıç", "00:00"), time("till", "Until", "Bitiş", "23:59"), days()), listOf("alarm")),
            Kind("sun", tm, "sunny", tr("Sunrise or sunset", "Gün doğumu ya da batımı"), listOf(pick("which", "Which", "Hangisi", "set" to tr("Sunset", "Gün batımı"), "rise" to tr("Sunrise", "Gün doğumu")), num("shift", "Shift", "Kaydırma", 0, -180, 180, tr("min", "dk")), days()), listOf("alarm", "place")),
            Kind("boot", tm, "power", tr("Phone starts", "Telefon açılınca")),
            Kind("tap", tm, "touch", tr("By hand or shortcut", "Elle ya da kısayolla")),
            Kind("plug", pw, "plug", tr("Charger", "Şarj aleti"), listOf(pick("to", "State", "Durum", "on" to tr("Plugged in", "Takılınca"), "off" to tr("Unplugged", "Çıkarılınca"))), listOf("watch")),
            Kind("level", pw, "battery", tr("Battery level", "Pil düzeyi"), listOf(pick("dir", "When", "Ne zaman", "below" to tr("Falls to", "İnince"), "above" to tr("Rises to", "Çıkınca")), num("pct", "Level", "Düzey", 20, 1, 100, "%")), listOf("watch")),
            Kind("wifi", cn, "wifi", "Wi-Fi", listOf(pick("to", "State", "Durum", "on" to tr("Connected", "Bağlanınca"), "off" to tr("Disconnected", "Kopunca")), text("ssid", "Network name", "Ağ adı", opt = true)), listOf("watch")),
            Kind("bt", cn, "bluetooth", tr("Bluetooth device", "Bluetooth cihazı"), listOf(pick("to", "State", "Durum", "on" to tr("Connected", "Bağlanınca"), "off" to tr("Disconnected", "Kopunca")), text("name", "Device name", "Cihaz adı", opt = true)), listOf("watch", "bt")),
            Kind("jack", cn, "music", tr("Wired headphones", "Kablolu kulaklık"), listOf(pick("to", "State", "Durum", "on" to tr("Plugged in", "Takılınca"), "off" to tr("Unplugged", "Çıkarılınca"))), listOf("watch")),
            Kind("air", cn, "airplane", tr("Airplane mode", "Uçak modu"), listOf(onOff()), listOf("watch")),
            Kind("screen", sc, "phone", tr("Screen", "Ekran"), listOf(pick("to", "State", "Durum", "on" to tr("Turns on", "Açılınca"), "off" to tr("Turns off", "Kapanınca"), "unlock" to tr("Unlocked", "Kilidi açılınca"))), listOf("watch")),
            Kind("ringer", sc, "volume", tr("Sound mode changes", "Ses modu değişince"), listOf(pick("to", "Mode", "Mod", "silent" to tr("Silent", "Sessiz"), "vibrate" to tr("Vibrate", "Titreşim"), "normal" to tr("Sound", "Sesli"))), listOf("watch")),
            Kind("shake", sc, "vibrate", tr("Shake", "Sallayınca"), listOf(pick("force", "Force", "Şiddet", "mid" to tr("Medium", "Orta"), "low" to tr("Light", "Hafif"), "high" to tr("Hard", "Sert"))), listOf("watch")),
            Kind("face", sc, "rotate", tr("Turned over", "Ters çevrilince"), listOf(pick("to", "Side", "Yön", "down" to tr("Face down", "Yüzüstü"), "up" to tr("Face up", "Sırtüstü"))), listOf("watch")),
            Kind("app", ap, "apps", tr("App opens or closes", "Uygulama açılınca ya da kapanınca"), listOf(app(), pick("to", "State", "Durum", "on" to tr("Opens", "Açılınca"), "off" to tr("Closes", "Kapanınca"))), listOf("watch", "usage")),
            Kind("note", ap, "bell", tr("Notification", "Bildirim"), listOf(app(true), text("has", "Contains", "İçerir", opt = true)), listOf("notes")),
            Kind("call", ap, "phone", tr("Incoming call", "Gelen arama"), listOf(text("who", "Caller", "Arayan", opt = true)), listOf("notes")),
            Kind("sms", ap, "chat", "SMS", listOf(text("from", "From", "Gönderen", opt = true), text("has", "Contains", "İçerir", opt = true)), listOf("watch", "smsin")),
            Kind("pkg", ap, "package", tr("App installed or removed", "Uygulama kurulunca ya da silinince"), listOf(pick("to", "State", "Durum", "on" to tr("Installed", "Kurulunca"), "off" to tr("Removed", "Silinince"))), listOf("watch"))) }

    /** The system's own on and off settings, by table and name. */
    val SWITCHES: List<Pair<String, String>> by InTongue { listOf(
        "system:haptic_feedback_enabled" to tr("Touch vibration", "Dokunma titreşimi"), "system:sound_effects_enabled" to tr("Touch sounds", "Dokunma sesi"), "system:dtmf_tone" to tr("Dial pad tones", "Tuş takımı sesi"), "system:lockscreen_sounds_enabled" to tr("Lock sound", "Kilit sesi"),
        "system:vibrate_when_ringing" to tr("Vibrate while ringing", "Çalarken titret"), "system:accelerometer_rotation" to tr("Auto-rotate", "Otomatik döndürme"), "system:show_touches" to tr("Show touches", "Dokunmaları göster"), "system:pointer_location" to tr("Pointer location", "İşaretçi konumu"),
        "secure:doze_enabled" to tr("Wake for notifications", "Bildirimde ekranı aç"), "secure:doze_always_on" to tr("Always-on display", "Her zaman açık ekran"), "secure:night_display_activated" to tr("Night light", "Gece ışığı"), "secure:accessibility_display_inversion_enabled" to tr("Inverted colours", "Ters renkler"),
        "secure:accessibility_display_daltonizer_enabled" to tr("Colour correction", "Renk düzeltme"), "secure:lock_screen_show_notifications" to tr("Notifications on the lock screen", "Kilit ekranında bildirim"), "secure:lock_screen_allow_private_notifications" to tr("Private notifications on the lock screen", "Kilit ekranında özel içerik"),
        "secure:show_ime_with_hard_keyboard" to tr("On-screen keyboard with a real one", "Fiziksel klavyeyle ekran klavyesi"),
        "global:heads_up_notifications_enabled" to tr("Pop-up notifications", "Açılır bildirimler"), "global:auto_time" to tr("Automatic time", "Otomatik saat"), "global:auto_time_zone" to tr("Automatic time zone", "Otomatik saat dilimi"), "global:wifi_scan_always_enabled" to tr("Wi-Fi scanning", "Wi-Fi taraması"),
        "global:ble_scan_always_enabled" to tr("Bluetooth scanning", "Bluetooth taraması"), "global:mobile_data_always_on" to tr("Mobile data always active", "Mobil veri hep etkin"), "global:always_finish_activities" to tr("Don't keep activities", "Etkinlikleri tutma"),
        "global:adb_enabled" to tr("USB debugging", "USB hata ayıklama"), "global:development_settings_enabled" to tr("Developer options", "Geliştirici seçenekleri")) }

    val conds: List<Kind> by InTongue { val g = tr("Conditions", "Koşullar")
        listOf(
            Kind("time", g, "clock", tr("Time of day", "Günün saati"), listOf(time("from", "From", "Başlangıç", "09:00"), time("till", "Until", "Bitiş", "17:00"))),
            Kind("days", g, "calendar", tr("Day of the week", "Haftanın günü"), listOf(days())),
            Kind("level", g, "battery", tr("Battery level", "Pil düzeyi"), listOf(pick("dir", "Level is", "Düzey", "below" to tr("Below", "Altında"), "above" to tr("Above", "Üstünde")), num("pct", "Level", "Düzey", 20, 1, 100, "%"))),
            Kind("plug", g, "plug", tr("Charging", "Şarj oluyor")),
            Kind("wifi", g, "wifi", tr("On Wi-Fi", "Wi-Fi'ye bağlı"), listOf(text("ssid", "Network name", "Ağ adı", opt = true))),
            Kind("net", g, "globe", tr("Online", "İnternet var")),
            Kind("bt", g, "bluetooth", tr("Bluetooth on", "Bluetooth açık")),
            Kind("jack", g, "music", tr("Headphones in use", "Kulaklık takılı")),
            Kind("screen", g, "phone", tr("Screen on", "Ekran açık")),
            Kind("locked", g, "lock", tr("Phone locked", "Telefon kilitli")),
            Kind("ringer", g, "volume", tr("Sound mode", "Ses modu"), listOf(pick("to", "Mode", "Mod", "silent" to tr("Silent", "Sessiz"), "vibrate" to tr("Vibrate", "Titreşim"), "normal" to tr("Sound", "Sesli")))),
            Kind("host", g, "home", tr("Another device on the network", "Ağda bir cihaz var"), listOf(text("host", "Address", "Adres"), num("port", "Port", "Kapı", 80, 1, 65535))),
            Kind("setting", g, "settings", tr("System setting on", "Sistem ayarı açık"), listOf(Field("key", "choice", tr("Setting", "Ayar"), SWITCHES[0].first, options = SWITCHES))),
            Kind("music", g, "play", tr("Music playing", "Müzik çalıyor")),
            Kind("dark", g, "eye", tr("Dark mode on", "Koyu mod açık")),
            Kind("app", g, "apps", tr("App in front", "Önde uygulama"), listOf(app()), listOf("usage")),
            Kind("var", g, "code", tr("Variable", "Değişken"), listOf(text("name", "Name", "Ad", "x"), pick("op", "Compare", "Karşılaştır", "=" to "=", "!=" to "≠", ">" to ">", "<" to "<", "has" to tr("Contains", "İçerir")), text("val", "Value", "Değer", opt = true)))) }

    private val plain: List<Kind> by InTongue { val sh = tr("Show and say", "Göster ve söyle"); val so = tr("Sound", "Ses"); val sc = tr("Screen", "Ekran"); val cn = tr("Connections", "Bağlantılar"); val ap = tr("Apps and media", "Uygulama ve medya"); val dt = tr("Data", "Veri"); val al = tr("Alarms", "Alarmlar"); val ai = tr("Pulse AI", "Pulse AI"); val rt = "Root"; val sv = tr("Server and network", "Sunucu ve ağ"); val fl = tr("Flow", "Akış")
        listOf(
            Kind("notify", sh, "bell", tr("Notification", "Bildirim"), listOf(text("title", "Title", "Başlık"), long("text", "Text", "Metin", true)), listOf("post")),
            Kind("toast", sh, "chat", tr("Short message", "Kısa mesaj"), listOf(text("text", "Text", "Metin"))),
            Kind("say", sh, "mic", tr("Speak", "Sesli söyle"), listOf(long("text", "Text", "Metin"))),
            Kind("buzz", sh, "vibrate", tr("Vibrate", "Titret"), listOf(num("ms", "Length", "Süre", 400, 50, 5000, "ms"), num("n", "Times", "Kez", 1, 1, 10))),
            Kind("sound", sh, "music", tr("Play a sound", "Ses çal"), listOf(pick("which", "Sound", "Ses", "note" to tr("Notification", "Bildirim"), "alarm" to tr("Alarm", "Alarm"), "ring" to tr("Ringtone", "Zil")), num("sec", "Length", "Süre", 5, 1, 120, tr("s", "sn")))),
            Kind("volume", so, "volume", tr("Volume", "Ses düzeyi"), listOf(pick("which", "Volume of", "Neyin sesi", "music" to tr("Media", "Medya"), "ring" to tr("Ring", "Zil"), "note" to tr("Notification", "Bildirim"), "alarm" to "Alarm", "call" to tr("Call", "Arama")), num("pct", "Level", "Düzey", 50, 0, 100, "%")), listOf("dnd")),
            Kind("ringer", so, "bell", tr("Sound mode", "Ses modu"), listOf(pick("to", "Mode", "Mod", "silent" to tr("Silent", "Sessiz"), "vibrate" to tr("Vibrate", "Titreşim"), "normal" to tr("Sound", "Sesli"))), listOf("dnd")),
            Kind("dnd", so, "sleep", tr("Do not disturb", "Rahatsız etme"), listOf(pick("to", "State", "Durum", "priority" to tr("Priority only", "Yalnız öncelikli"), "none" to tr("Total silence", "Tam sessiz"), "off" to tr("Off", "Kapalı"))), listOf("dnd")),
            Kind("bright", sc, "light", tr("Brightness", "Parlaklık"), listOf(pick("mode", "Mode", "Kip", "set" to tr("Fixed", "Sabit"), "auto" to tr("Automatic", "Otomatik")), num("pct", "Level", "Düzey", 50, 1, 100, "%")), listOf("write")),
            Kind("turn", sc, "rotate", tr("Auto-rotate", "Otomatik döndürme"), listOf(onOff(true)), listOf("write")),
            Kind("sleep", sc, "timer", tr("Screen timeout", "Ekran kapanma süresi"), listOf(num("sec", "After", "Süre", 60, 15, 3600, tr("s", "sn"))), listOf("write")),
            Kind("dark", sc, "eye", tr("Dark mode", "Koyu mod"), listOf(onOff()), root),
            Kind("off", sc, "power", tr("Screen off", "Ekranı kapat"), needs = root),
            Kind("shot", sc, "screenshot", tr("Screenshot", "Ekran görüntüsü"), needs = root),
            Kind("torch", sc, "flash", tr("Torch", "Fener"), listOf(onOff(true))),
            Kind("wifi", cn, "wifi", "Wi-Fi", listOf(onOff()), root), Kind("bt", cn, "bluetooth", "Bluetooth", listOf(onOff()), root),
            Kind("data", cn, "globe", tr("Mobile data", "Mobil veri"), listOf(onOff()), root), Kind("air", cn, "airplane", tr("Airplane mode", "Uçak modu"), listOf(onOff()), root),
            Kind("saver", cn, "battery", tr("Battery saver", "Pil tasarrufu"), listOf(onOff()), root), Kind("gps", cn, "location", tr("Location", "Konum"), listOf(onOff()), root),
            Kind("open", ap, "open", tr("Open an app", "Uygulama aç"), listOf(app()), listOf("over")),
            Kind("close", ap, "forceStop", tr("Close an app", "Uygulama kapat"), listOf(app()), root),
            Kind("web", ap, "globe", tr("Open a page", "Sayfa aç"), listOf(text("url", "Address", "Adres", "https://")), listOf("over")),
            Kind("home", ap, "home", tr("Go to the home screen", "Ana ekrana dön"), needs = listOf("over")),
            Kind("media", ap, "play", tr("Music control", "Müzik denetimi"), listOf(pick("to", "Button", "Düğme", "play" to tr("Play", "Çal"), "pause" to tr("Pause", "Duraklat"), "next" to tr("Next", "Sonraki"), "prev" to tr("Previous", "Önceki")))),
            Kind("sms", ap, "chat", tr("Send an SMS", "SMS gönder"), listOf(text("to", "Number", "Numara"), long("text", "Text", "Metin")), listOf("smsout")),
            Kind("dial", ap, "phone", tr("Call a number", "Numara ara"), listOf(text("to", "Number", "Numara")), listOf("callout", "over")),
            Kind("set", dt, "code", tr("Set a variable", "Değişken ata"), listOf(text("name", "Name", "Ad", "x"), text("val", "Value", "Değer", opt = true))),
            Kind("add", dt, "add", tr("Add to a variable", "Değişkene ekle"), listOf(text("name", "Name", "Ad", "x"), text("val", "Number", "Sayı", "1"))),
            Kind("clip", dt, "clipboard", tr("Copy text", "Metni kopyala"), listOf(long("text", "Text", "Metin"))),
            Kind("write", dt, "notes", tr("Add a line to a file", "Dosyaya satır ekle"), listOf(text("file", "File", "Dosya", "log.txt"), long("text", "Text", "Metin"))),
            Kind("http", dt, "cloudup", tr("Web request", "Web isteği"), listOf(pick("how", "Method", "Yöntem", "GET" to "GET", "POST" to "POST"), text("url", "Address", "Adres", "https://"), long("body", "Body", "Gövde", true), text("name", "Answer into", "Yanıt değişkeni", opt = true))),
            Kind("shell", dt, "run", tr("Shell command", "Kabuk komutu"), listOf(long("cmd", "Command", "Komut"), Field("su", "bool", tr("As root", "Root olarak")), text("name", "Output into", "Çıktı değişkeni", opt = true))),
            Kind("alarm", al, "clock", tr("Set an alarm", "Alarm kur"), listOf(time("at", "Time", "Saat", "07:00"), Field("days", "days", tr("Days", "Günler"), "1234567"), text("text", "Name", "Ad", opt = true)), listOf("over")),
            Kind("alarms", al, "timer", tr("Alarms over a time range", "Aralıklı alarmlar"), listOf(time("from", "From", "Başlangıç", "07:00"), time("till", "Until", "Bitiş", "07:30"), num("min", "Every", "Aralık", 10, 1, 240, tr("min", "dk")), Field("days", "days", tr("Days", "Günler"), "1234567"), text("text", "Name", "Ad", opt = true)), listOf("over")),
            Kind("timer", al, "stopwatch", tr("Start a timer", "Sayaç başlat"), listOf(num("min", "Length", "Süre", 10, 1, 1440, tr("min", "dk")), text("text", "Name", "Ad", opt = true)), listOf("over")),
            Kind("ai", ai, "wand", tr("Ask Pulse AI", "Pulse AI'ye sor"), listOf(long("text", "Prompt", "İstek"), text("name", "Answer into", "Yanıt değişkeni", "answer"), Field("to", "choice", tr("Then", "Sonra"), "note", options = listOf("note" to tr("Notification", "Bildirim"), "say" to tr("Speak", "Sesli söyle"), "clip" to tr("Copy", "Kopyala"), "none" to tr("Only keep it", "Yalnız sakla"))))),
            Kind("setting", rt, "settings", tr("System setting", "Sistem ayarı"), listOf(Field("key", "choice", tr("Setting", "Ayar"), SWITCHES[0].first, options = SWITCHES), onOff(true)), root),
            Kind("settingown", rt, "code", tr("Any setting by its name", "Adıyla herhangi bir ayar"), listOf(pick("table", "Table", "Tablo", "system" to "system", "secure" to "secure", "global" to "global"), text("key", "Name", "Ad"), text("val", "Value", "Değer", "true")), root),
            Kind("freeze", rt, "sleep", tr("Freeze an app", "Uygulamayı dondur"), listOf(app(), pick("to", "State", "Durum", "on" to tr("Freeze", "Dondur"), "off" to tr("Thaw", "Çöz"))), root),
            Kind("service", rt, "redo", tr("Restart a service", "Hizmeti yeniden başlat"), listOf(pick("which", "Service", "Hizmet", "ui" to tr("Status bar", "Durum çubuğu"), "home" to tr("Launcher", "Ana ekran"), "wifi" to "Wi-Fi", "bt" to "Bluetooth")), root),
            Kind("reboot", rt, "power", tr("Restart the phone", "Telefonu yeniden başlat"), needs = root),
            Kind("wol", sv, "power", tr("Wake a computer", "Bilgisayarı uyandır"), listOf(text("mac", "MAC address", "MAC adresi"))),
            Kind("ping", sv, "globe", tr("Is a server up?", "Sunucu açık mı?"), listOf(text("host", "Address", "Adres"), num("port", "Port", "Kapı", 443, 1, 65535), text("name", "Answer into", "Yanıt değişkeni", "server"))),
            Kind("wait", fl, "stopwatch", tr("Wait", "Bekle"), listOf(num("sec", "For", "Süre", 5, 1, 3600, tr("s", "sn")))),
            Kind("repeat", fl, "redo", tr("Repeat", "Tekrarla"), listOf(num("n", "Times", "Kez", 3, 1, 1000))),
            Kind("else", fl, "swapCalls", tr("Otherwise", "Değilse")), Kind("end", fl, "stop", tr("End of block", "Blok sonu")),
            Kind("run", fl, "bolt", tr("Run a routine", "Rutin çalıştır"), listOf(text("name", "Routine", "Rutin"))),
            Kind("enable", fl, "power", tr("Turn a routine on or off", "Rutini aç ya da kapat"), listOf(text("name", "Routine", "Rutin"), onOff())),
            Kind("stop", fl, "prohibited", tr("Stop here", "Burada dur"))) }

    /** Every condition also as "if ..." and "wait until ...". */
    val steps: List<Kind> by InTongue { plain + conds.map { Kind("if:" + it.id, tr("If", "Eğer"), "branch", tr("If: ", "Eğer: ") + it.name, it.fields, it.needs) } +
        conds.map { Kind("until:" + it.id, tr("Wait until", "Olana dek bekle"), "timer", tr("Wait until: ", "Bekle: ") + it.name, it.fields + num("limit", "At most", "En çok", 600, 1, 86400, tr("s", "sn")), it.needs) } }
    private val sm by InTongue { starts.associateBy { it.id } }; private val cm by InTongue { conds.associateBy { it.id } }; private val dm by InTongue { steps.associateBy { it.id } }
    fun start(id: String) = sm[id]; fun cond(id: String) = cm[id]; fun step(id: String) = dm[id]

    /** Fields a routine cannot work without that are still empty. */
    fun missing(k: Kind, b: Block): List<Field> = k.fields.filter { f -> !f.optional && f.type in setOf("app", "text", "long") && f.key != "val" && b.s(f.key).trim().let { it.isEmpty() || it == "https://" } }
    fun missing(r: Routine): Boolean = r.steps.isEmpty() || r.starts.any { b -> start(b.kind)?.let { missing(it, b).isNotEmpty() } == true } || r.conds.any { b -> cond(b.kind)?.let { missing(it, b).isNotEmpty() } == true } || r.steps.any { b -> step(b.kind)?.let { missing(it, b).isNotEmpty() } == true }
    /** What a block says about itself in one line. */
    fun line(k: Kind, b: Block, appName: (String) -> String = { it }): String = (if (b.b("not")) tr("Not: ", "Değil: ") else "") + k.fields.mapNotNull { f ->
        val v = b.s(f.key); if (v.isEmpty() || (k.id == "bright" && f.key == "pct" && b.s("mode") == "auto")) null else when (f.type) {
            "choice" -> f.options.firstOrNull { it.first == v }?.second ?: v; "days" -> dayText(v); "app" -> appName(v); "bool" -> if (v == "1") f.label else null
            "num" -> if (f.unit == "%") "$v%" else (if (f.min < 0 && v == "0") null else "$v ${f.unit}".trim()); else -> v.replace('\n', ' ') } }.joinToString(" · ")
    private val dayNames get() = tr("Mon Tue Wed Thu Fri Sat Sun", "Pzt Sal Çar Per Cum Cmt Paz").split(' ')
    fun dayText(v: String) = when (v) { "1234567" -> tr("Every day", "Her gün"); "12345" -> tr("Weekdays", "Hafta içi"); "67" -> tr("Weekend", "Hafta sonu"); else -> v.mapNotNull { c -> dayNames.getOrNull(c - '1') }.joinToString(" ") }
}
