package com.umutk.pulse.features

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.umutk.pulse.extras.blackout.Privilege

/**
 * A Google Play link (play.google.com/store/apps/details?id=… or market://details?id=…) that the system gave to Pulse: an app that is on the phone opens on its
 * page in Pulse's app manager; any other goes on to the Play Store itself, which is started by name so the link does not come back here.
 */
class PlayLinkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val data = intent?.data
        val pkg = data?.getQueryParameter("id").orEmpty()
        val installed = pkg.isNotEmpty() && runCatching { packageManager.getPackageInfo(pkg, 0) }.isSuccess
        // an app that sends the person to its own Play page (its update prompt, "get this app from Google Play") goes to the Play Store itself:
        // opening it here sent the person back to Pulse every time
        if (installed && !PlayForward.selfLink(this, pkg)) {
            startActivity(Intent(this, com.umutk.pulse.ExtraToolActivity::class.java).putExtra("route", "app:$pkg"))
        } else if (data != null) PlayForward.toPlay(this, data, pkg)
        finish()
    }
}

/** Makes Pulse take the Play Store links through root or Shizuku (the system's "open supported links" choice, which no app can set for itself). */
object PlayLinks {
    private const val HOST = "play.google.com"

    /** True when the commands ran; the result tells nothing about whether the phone accepted them (old Androids have no such command). */
    fun take(pkg: String, on: Boolean): Boolean {
        if (Privilege.mode == Privilege.Mode.None) return false
        val a = if (on) "true" else "false"
        val out = StringBuilder()
        out.append(Privilege.run("pm set-app-links-allowed --user 0 --package $pkg $a").text)
        out.append(Privilege.run("pm set-app-links-user-selection --user 0 --package $pkg $a $HOST").text)
        // the Play Store gives the link up while Pulse holds it, and takes it back after
        out.append(Privilege.run("pm set-app-links-user-selection --user 0 --package com.android.vending ${if (on) "false" else "true"} $HOST").text)
        return !Regex("(?i)exception|error|unknown").containsMatchIn(out.toString())
    }
}

/** Play Store links that must reach the Play Store app and never come back to Pulse or Punk Store. */
object PlayForward {
    const val PLAY = "com.android.vending"

    /** The app that opened the link (the referrer) asks about its own page, or about Pulse: that is an update or "get it from Play" prompt. */
    fun selfLink(a: Activity, pkg: String): Boolean {
        if (pkg.isEmpty()) return false
        val from = runCatching { a.referrer?.host }.getOrNull().orEmpty()
        val caller = runCatching { a.callingPackage }.getOrNull().orEmpty()
        return from == pkg || caller == pkg || pkg == a.packageName || a.intent?.getBooleanExtra("overlay", false) == true || a.intent?.hasExtra("callerId") == true
    }

    /** Is this package installed and enabled right now? (On a de-Googled ROM the Play Store is missing or turned off.) */
    private fun usable(c: android.content.Context, p: String): Boolean = runCatching {
        c.packageManager.getApplicationInfo(p, 0).enabled
    }.getOrDefault(false)

    /** The packages that really open a plain web page (never Pulse, which itself catches Play links and would loop back to this screen). */
    private fun browsers(c: android.content.Context): List<String> {
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE)
        val list = runCatching { c.packageManager.queryIntentActivities(probe, android.content.pm.PackageManager.MATCH_ALL) }.getOrNull().orEmpty()
        return list.map { it.activityInfo.packageName }.filter { it != c.packageName && it != "android" }.distinct()
    }

    private fun launch(c: android.content.Context, i: Intent): Boolean =
        runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)

    /**
     * Opens the app's Play page without ever landing back on the home screen: the Play Store app if it is there, otherwise a real
     * browser by name (so no handler, Pulse included, can take the link), and if the phone has neither, Pulse's own browser.
     */
    fun toPlay(c: android.content.Context, data: Uri, pkg: String) {
        val web = if (pkg.isNotEmpty()) "https://play.google.com/store/apps/details?id=$pkg" else data.toString()
        // 1) the real Play Store, started by name
        if (usable(c, PLAY)) {
            if (launch(c, Intent(Intent.ACTION_VIEW, data).setPackage(PLAY))) return
            if (pkg.isNotEmpty() && launch(c, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).setPackage(PLAY))) return
        }
        // 2) a real browser, chosen by name so the web link does not come back to Pulse
        for (b in browsers(c)) if (launch(c, Intent(Intent.ACTION_VIEW, Uri.parse(web)).setPackage(b).addCategory(Intent.CATEGORY_BROWSABLE))) return
        // 3) no Play Store and no browser: Pulse's own browser, which always shows the page (never a bounce to the launcher)
        if (launch(c, Intent(c, com.umutk.pulse.ExtraToolActivity::class.java).putExtra("route", "browser").putExtra("browser_url", web))) return
        runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(web)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
