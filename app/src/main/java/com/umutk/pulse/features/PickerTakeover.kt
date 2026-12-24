package com.umutk.pulse.features

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Pulse Files in place of the phone's own file picker (DocumentsUI), through root.
 *
 * The phone's picker answers four requests: open a file (OPEN_DOCUMENT), get content (GET_CONTENT), save as (CREATE_DOCUMENT) and pick a
 * folder (OPEN_DOCUMENT_TREE). Pulse's picker answers all four (with addresses of its documents provider, which apps can keep and write),
 * so the picker's own screens are turned off for user 0 and Pulse's alias for the document requests is turned on. The screens are found
 * on the phone itself (their names differ between Android versions and between Google's and the phone maker's copy); only the ones that were
 * on are turned off, and those are written down, so turning it off puts back exactly what was there.
 *
 * Android 14 and newer send a picture or video GET_CONTENT to the photo picker: its GET_CONTENT entry is turned off too, unless it is the
 * same screen that answers the photo picker's own request (PICK_IMAGES), which other apps still use.
 */
object PickerTakeover {
    private val DOCS_PKGS = listOf("com.google.android.documentsui", "com.android.documentsui")
    private val MEDIA_PKGS = listOf("com.google.android.providers.media.module", "com.android.providers.media.module", "com.android.providers.media")
    private val KNOWN = listOf("com.android.documentsui.picker.PickActivity")
    private const val ALIAS = "com.umutk.pulse.FilePickOpenDoc"
    /** The photo picker's request (PICK_IMAGES) on its own alias: the phone's picker hides every app that answers it from its side list. */
    private const val PHOTOS = "com.umutk.pulse.FilePickPhotos"
    private const val KEY = "picker_takeover"
    private const val OFF_LIST = "picker_takeover_off"

    fun on(c: Context): Boolean = com.umutk.pulse.filesPrefs(c).getBoolean(KEY, false)

    /**
     * With root, Pulse's picker takes over by default: the first time root is seen (and the switch was never touched) it is turned on,
     * so every app's "open a file" shows Pulse Files. Without root nothing changes (the phone's picker cannot be replaced then).
     * Runs on its own thread.
     */
    fun autoOnce(c: Context) {
        val app = c.applicationContext
        val prefs = com.umutk.pulse.filesPrefs(app)
        if (busy) return
        busy = true
        Thread {
            runCatching {
                // on by default: turned on once (also for those who had it off before 2.7.5); after that only the switch changes it
                if (!prefs.getBoolean(DEFAULT_DONE, false) && !(prefs.getBoolean(KEY, false) && saved(app).isNotEmpty())) {
                    if (com.umutk.pulse.Shell.root == null) com.umutk.pulse.Shell.detectRoot()
                    if (com.umutk.pulse.Shell.root == true && set(app, true).isEmpty()) prefs.edit().putBoolean(DEFAULT_DONE, true).apply()
                }
                heal(app)
            }
            busy = false
        }.start()
    }

    /**
     * Keeps Pulse Files in the phone's own picker. While Pulse's photo alias is on, the phone's picker counts Pulse as a photo picker and
     * leaves it out of its side list (no "open in the app" arrow, and the app row vanishes). That alias belongs on only while the phone's picker
     * really is off. An update of the phone can turn its picker back on behind the switch's back: with root the switch is put through again,
     * without root the photo alias goes off, so Pulse Files is listed in the phone's picker once more.
     */
    private fun heal(c: Context) {
        // no other picker answers "save as": Pulse's stays in, root or not, and nothing below may take it out
        if (lonely(c)) { if (!on(c)) return }
        val hp = c.getSharedPreferences("picker_takeover_heal", 0)
        val now = System.currentTimeMillis()
        if (now - hp.getLong("healAt", 0L) < 24 * 3600_000L) return
        hp.edit().putLong("healAt", now).apply()
        val pm = c.packageManager
        val photosOn = runCatching { pm.getComponentEnabledSetting(ComponentName(c, PHOTOS)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED }.getOrDefault(false)
        if (!on(c)) {
            // the switch is off: no alias of the takeover stays on (an older Pulse left the photo request on the document alias)
            if (photosOn || runCatching { pm.getComponentEnabledSetting(ComponentName(c, ALIAS)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED }.getOrDefault(false)) alias(c, false)
            return
        }
        if (targets(c).isEmpty()) { if (!photosOn) alias(c, true); return }
        if (com.umutk.pulse.Shell.root == null) com.umutk.pulse.Shell.detectRoot()
        if (com.umutk.pulse.Shell.root == true && set(c, true).isEmpty()) return
        photo(c, false)
    }

    /** True when nothing but Pulse would answer an app's "save as" (the phone's picker is disabled or gone). */
    @Suppress("DEPRECATION")
    private fun lonely(c: Context): Boolean = runCatching {
        c.packageManager.queryIntentActivities(requests()[2], PackageManager.MATCH_DEFAULT_ONLY).none { it.activityInfo.packageName != c.packageName }
    }.getOrDefault(false)

    /**
     * Without root too: when the phone's picker is off, an app's export or "save as" has nobody to answer and the app crashes, so Pulse's
     * document screens go on. The photo alias stays as it is.
     */
    fun cover(c: Context) {
        val app = c.applicationContext
        if (on(app) || !lonely(app)) return
        runCatching { app.packageManager.setComponentEnabledSetting(ComponentName(app, ALIAS), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP) }
    }

    @Volatile private var busy = false
    private const val DEFAULT_DONE = "picker_takeover_default2"

    /** The switch was used: from now on it alone decides (the default is not put back). */
    fun chosen(c: Context) { com.umutk.pulse.filesPrefs(c).edit().putBoolean(DEFAULT_DONE, true).apply() }

    private fun requests(): List<Intent> = listOf(
        Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),
        Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),
        Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),
        Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),
    )

    @Suppress("DEPRECATION")
    private fun matching(pm: PackageManager, i: Intent, pkg: String): List<ComponentName> {
        val flags = PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_DEFAULT_ONLY
        return runCatching { pm.queryIntentActivities(Intent(i).setPackage(pkg), flags) }.getOrDefault(emptyList())
            .map { ComponentName(it.activityInfo.packageName, it.activityInfo.name) }
    }

    /** True when the screen runs now (its own switch, or the app's default when nobody switched it). */
    @Suppress("DEPRECATION")
    private fun running(pm: PackageManager, cn: ComponentName): Boolean = when (runCatching { pm.getComponentEnabledSetting(cn) }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> runCatching { pm.getActivityInfo(cn, PackageManager.MATCH_DISABLED_COMPONENTS).enabled }.getOrDefault(false)
        else -> false
    }

    /** The phone's picker screens that answer the four requests now (and the photo picker's GET_CONTENT entry). */
    @Suppress("DEPRECATION")
    private fun targets(c: Context): List<ComponentName> {
        val pm = c.packageManager
        val have = { p: String -> runCatching { pm.getPackageInfo(p, PackageManager.MATCH_DISABLED_COMPONENTS) }.isSuccess }
        val out = LinkedHashSet<ComponentName>()
        for (p in DOCS_PKGS.filter(have)) {
            requests().forEach { out += matching(pm, it, p) }
            // a copy whose screens Pulse cannot see by request: the screen every Android version names so
            if (out.none { it.packageName == p }) KNOWN.forEach { out += ComponentName(p, it) }
        }
        // the media provider's package is never touched: turning one of its screens off restarts the media service, the storage mount (FUSE)
        // drops and Android kills every app that has a file open on it, Pulse first. Done at each start, that closed Pulse again and again
        if (TOUCH_MEDIA) for (p in MEDIA_PKGS.filter(have)) {
            val gc = listOf("image/*", "video/*").flatMap { t -> matching(pm, Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType(t), p) }.toSet()
            val own = matching(pm, Intent("android.provider.action.PICK_IMAGES").setType("image/*"), p).toSet() + matching(pm, Intent("android.provider.action.PICK_IMAGES"), p)
            // the photo picker's own screen too: apps that ask for "a picture" (PICK_IMAGES) get Pulse Files with the photos, as GET_CONTENT does
            out += gc + own
        }
        return out.filter { running(pm, it) }
    }

    private fun alias(c: Context, on: Boolean) {
        runCatching {
            c.packageManager.setComponentEnabledSetting(ComponentName(c, ALIAS),
                if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
        photo(c, on)
    }

    private fun photo(c: Context, on: Boolean) = runCatching {
        c.packageManager.setComponentEnabledSetting(ComponentName(c, PHOTOS),
            if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
    }

    private fun saved(c: Context) = com.umutk.pulse.filesPrefs(c).getStringSet(OFF_LIST, emptySet()).orEmpty().mapNotNull { ComponentName.unflattenFromString(it) }
        .filter { TOUCH_MEDIA || it.packageName !in MEDIA_PKGS }
    private const val TOUCH_MEDIA = false

    /** Runs the root commands; returns "" on success or the reason it failed. Call off the main thread. */
    fun set(c: Context, enable: Boolean): String {
        if (com.umutk.pulse.Shell.root != true) return com.umutk.pulse.tr("Needs root", "Root gerekir")
        val pm = c.packageManager
        val prefs = com.umutk.pulse.filesPrefs(c)
        if (enable) {
            // Pulse's alias first: with the phone's screens off, no request is ever left without a picker
            alias(c, true)
            val list = (targets(c) + saved(c)).distinct()
            if (list.isEmpty()) { alias(c, false); return com.umutk.pulse.tr("The phone's picker was not found", "Telefonun seçicisi bulunamadı") }
            val out = com.umutk.pulse.Shell.runRoot(list.joinToString("; ") { "pm disable --user 0 " + it.flattenToString() })
            val off = list.filter { !running(pm, it) }
            prefs.edit().putStringSet(OFF_LIST, off.map { it.flattenToString() }.toSet()).apply()
            if (off.size < list.size) {
                // half done is worse than not done: put back what was turned off
                restore(off)
                prefs.edit().remove(OFF_LIST).apply()
                alias(c, false)
                return out.lines().map { it.trim() }.firstOrNull { it.contains("Exception") || it.contains("rror") }?.ifEmpty { null }
                    ?: com.umutk.pulse.tr("The phone did not let it change", "Telefon değiştirmeye izin vermedi")
            }
            prefs.edit().putBoolean(KEY, true).apply()
            return ""
        }
        // what this switch turned off; from an older Pulse (no list kept): the picker screen it used to turn off
        val back = saved(c).ifEmpty {
            DOCS_PKGS.flatMap { p -> KNOWN.map { ComponentName(p, it) } }.filter { runCatching { pm.getActivityInfo(it, PackageManager.MATCH_DISABLED_COMPONENTS) }.isSuccess }
        }
        restore(back)
        if (back.any { !running(pm, it) }) return com.umutk.pulse.tr("The phone's picker could not be turned back on", "Telefonun seçicisi geri açılamadı")
        alias(c, false)
        prefs.edit().putBoolean(KEY, false).remove(OFF_LIST).apply()
        return ""
    }

    /** Back to how the phone came (its default state), "enable" where that command is missing. */
    private fun restore(list: List<ComponentName>) {
        if (list.isEmpty()) return
        com.umutk.pulse.Shell.runRoot(list.joinToString("; ") { val n = it.flattenToString(); "pm default-state --user 0 $n >/dev/null 2>&1 || pm enable --user 0 $n" })
    }
}
