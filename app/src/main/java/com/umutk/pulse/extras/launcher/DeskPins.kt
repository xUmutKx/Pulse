package com.umutk.pulse.extras.launcher

import android.content.Context

/**
 * What stands on the desktop, in one place for every look: each menu that pins, unpins or asks "is it there" goes through here.
 * A Windows desktop keeps its own shortcuts in `desktopOn`, a Linux one its programs in "desk.add" / "icon.hide"; apps, files and web addresses are `links` on all of them.
 */
internal object DeskPins {
    private fun set(key: String) = LauncherPrefs.lxStr(key, "").split(',').filter { it.isNotBlank() }.toSet()

    private fun ownOfWindows(pkg: String) = pkg.startsWith("pulse:") && desktopItems().any { it.pkg == pkg }
    private fun ownOfLinux(look: String, pkg: String) = pkg in LINUX_BASE || LinuxApps.entries(look).any { it.pkg == pkg }

    private fun linkOf(pkg: String) = if (pkg.startsWith("file:") || pkg.startsWith("url:")) pkg else "app:$pkg"

    fun has(pkg: String, look: String = LauncherPrefs.look): Boolean {
        val linked = linkOf(pkg) in LauncherPrefs.links
        return when (look) {
            in WINDOWS_LOOKS -> linked || (pkg in LauncherPrefs.desktopOn && ownOfWindows(pkg))
            in LINUX_LOOKS -> pkg !in set("icon.hide.$look") && (linked || pkg in LINUX_BASE || pkg in set("desk.add.$look") ||
                (look != "linuxmint" && LinuxApps.entries(look, deskOnly = true).any { it.pkg == pkg }))
            else -> linked
        }
    }

    fun put(ctx: Context, pkg: String, on: Boolean, look: String = LauncherPrefs.look) {
        val link = linkOf(pkg)
        LauncherPrefs.homeHidden = LauncherPrefs.homeHidden - pkg
        if (!on) {
            LauncherPrefs.links = LauncherPrefs.links - link - pkg
            if (look in WINDOWS_LOOKS) LauncherPrefs.desktopOn = LauncherPrefs.desktopOn - pkg
            if (look in LINUX_LOOKS) {
                save("desk.add.$look", set("desk.add.$look") - pkg)
                if (ownOfLinux(look, pkg)) save("icon.hide.$look", set("icon.hide.$look") + pkg)
            }
        } else {
            if (look in LINUX_LOOKS) save("icon.hide.$look", set("icon.hide.$look") - pkg)
            when {
                look in WINDOWS_LOOKS && ownOfWindows(pkg) -> LauncherPrefs.desktopOn = LauncherPrefs.desktopOn + pkg
                look in LINUX_LOOKS && ownOfLinux(look, pkg) -> save("desk.add.$look", set("desk.add.$look") + pkg)
                else -> LauncherPrefs.links = (LauncherPrefs.links + link).distinct()
            }
        }
        LauncherPrefs.save(ctx)
    }

    private fun save(key: String, v: Set<String>) { LauncherPrefs.lx = LauncherPrefs.lx + (key to v.joinToString(",")) }

    /** The app is gone from the phone: nothing of it stays on the desktop, in the dock, in a folder or among the drawn icons. */
    fun forget(ctx: Context, pkg: String) {
        LauncherPrefs.links = LauncherPrefs.links - "app:$pkg"
        LauncherPrefs.dock = LauncherPrefs.dock - pkg
        LauncherPrefs.homeHidden = LauncherPrefs.homeHidden - pkg
        LauncherPrefs.names = LauncherPrefs.names - pkg
        LauncherPrefs.lx = LauncherPrefs.lx.filterKeys { !(it.startsWith("icon.pos.") && it.endsWith(".$pkg")) && it != "icon.name.$pkg" }
        LauncherPrefs.folders = LauncherPrefs.folders.mapValues { (_, value) ->
            value.substringBefore('|') + "|" + value.substringAfter('|', "").split(',').filter { it.isNotBlank() && it != pkg }.joinToString(",")
        }.filterValues { it.substringAfter('|', "").isNotEmpty() }
        AppIcons.clear(ctx, pkg)
        LauncherPrefs.save(ctx)
    }
}

/** The icons every Linux desktop starts with: they can be taken off and brought back like the others. */
internal val LINUX_BASE = setOf("pulse:files", "pulse:recycle", "mint:computer", "mint:home", "mint:trash")
