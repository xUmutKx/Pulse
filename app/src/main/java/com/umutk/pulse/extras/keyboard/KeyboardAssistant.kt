package com.umutk.pulse.extras.keyboard

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

/** Installed assistant targets available to the space-bar shortcut. */
object KeyboardAssistant {
    const val PULSE = "pulse"
    const val SYSTEM = "system"
    const val NONE = "none"
    const val GOOGLE = "com.google.android.googlequicksearchbox"
    const val CIRCLE_TO_SEARCH = "com.akslabs.circletosearch"

    data class Choice(val id: String, val label: String, val icon: android.graphics.drawable.Drawable?)

    fun choices(context: Context): List<Choice> {
        val pm = context.packageManager
        val pulse = Choice(PULSE, "Pulse Circle to Search", null)
        val system = Choice(SYSTEM, "System Circle to Search", null)
        val apps = listOf(GOOGLE, CIRCLE_TO_SEARCH).mapNotNull { packageName ->
            val info = try {
                pm.getApplicationInfo(packageName, 0)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            } ?: return@mapNotNull null
            Choice(packageName, pm.getApplicationLabel(info).toString(), pm.getApplicationIcon(info))
        }
        return listOf(pulse, system) + apps
    }

    fun shortLabel(context: Context, id: String): String = when (id) {
        PULSE, SYSTEM -> "Circle"
        NONE -> ""
        else -> choices(context).firstOrNull { it.id == id }?.label?.take(12).orEmpty()
    }

    fun launch(context: Context, id: String, keyboardUp: () -> Boolean): Boolean {
        if (id == NONE) return false
        // Pulse's own (extras/cts); when its screenshot service and the assistant are both off, the phone's own one
        if (id == PULSE) return com.umutk.pulse.extras.cts.CtsSystem.open(context) || CtsGuard.openNow(context, keyboardUp)
        if (id == SYSTEM) return CtsGuard.openNow(context, keyboardUp)
        val packageName = id.takeIf { it == GOOGLE || it == CIRCLE_TO_SEARCH } ?: return false
        val intents = buildList {
            if (packageName == GOOGLE) {
                add(Intent(Intent.ACTION_VIEW, Uri.parse("googleapp://lens")).setPackage(packageName))
            }
            add(Intent(Intent.ACTION_ASSIST).addCategory("android.intent.category.ASSIST").setPackage(packageName))
        }
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null) {
                return try {
                    context.startActivity(intent)
                    true
                } catch (_: android.content.ActivityNotFoundException) {
                    continue
                }
            }
        }
        return false
    }
}
