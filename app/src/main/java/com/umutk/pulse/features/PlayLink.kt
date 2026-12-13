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

    /** Opens [data] in the Play Store app by name (so no link handler, Pulse included, can take it); without the Play Store, the web page in a browser. */
    fun toPlay(c: android.content.Context, data: Uri, pkg: String) {
        val toStore = Intent(Intent.ACTION_VIEW, data).setPackage(PLAY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val ok = runCatching { c.startActivity(toStore) }.isSuccess
        if (!ok && pkg.isNotEmpty()) {
            // a browser picked by name too, so the web link does not come back here either
            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val browser = c.packageManager.resolveActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            if (browser != null && browser != "android" && browser != c.packageName) web.setPackage(browser)
            runCatching { c.startActivity(web) }
        }
    }
}
