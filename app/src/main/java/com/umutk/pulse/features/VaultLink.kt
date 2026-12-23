package com.umutk.pulse.features

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build

/** Which web sites and apps belong together, so a login kept for one is offered in the other and the two are one entry of the vault. */
internal object VaultLink {
    private val SECOND = setOf("com", "co", "org", "net", "gov", "edu", "gen", "bel", "k12", "av", "ac", "or", "ne", "web", "info")
    // names under which anybody can publish apps or pages: the name says nothing about the owner
    private val SHARED = setOf("github.com", "github.io", "gitlab.com", "gitlab.io", "blogspot.com", "wordpress.com", "web.app", "firebaseapp.com", "netlify.app", "vercel.app", "sourceforge.net", "android.com", "example.com")
    private val STORES = setOf("com.android.vending", "com.sec.android.app.samsungapps", "com.huawei.appmarket", "com.xiaomi.mipicks", "com.amazon.venezia", "com.heytap.market")

    /** "accounts.site.com.tr" is "site.com.tr": the part of a host that somebody owns. Null for an address with no name (an IP, "localhost"). */
    fun site(host: String): String? {
        val p = host.lowercase().trim('.').split('.')
        if (p.size < 2 || p.any { it.isEmpty() } || p.last().all { it.isDigit() } || ':' in host) return null
        return if (p.size >= 3 && p.last().length == 2 && p[p.size - 2] in SECOND) p.takeLast(3).joinToString(".") else p.takeLast(2).joinToString(".")
    }

    /** "com.site.android" is named after "site.com". */
    fun named(pkg: String, site: String): Boolean {
        if (site in SHARED) return false
        val r = site.split('.').reversed().joinToString(".")
        return pkg.equals(r, true) || pkg.startsWith("$r.", true)
    }

    private val seen = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()
    /** The sites that name this app as theirs, as the phone itself checked them (Android 12+). */
    private fun verified(c: Context, pkg: String): Set<String> = seen.getOrPut(pkg) {
        if (Build.VERSION.SDK_INT < 31) emptySet() else runCatching {
            c.getSystemService(android.content.pm.verify.domain.DomainVerificationManager::class.java)?.getDomainVerificationUserState(pkg)?.hostToStateMap.orEmpty()
                .filter { it.value == android.content.pm.verify.domain.DomainVerificationUserState.DOMAIN_STATE_VERIFIED }.keys.mapNotNull { site(it.removePrefix("*.").removePrefix("www.")) }.filter { it !in SHARED }.toSet()
        }.getOrDefault(emptySet())
    }

    /** An app from a store or of the phone: a copy from elsewhere can carry any name, so its name is not believed. */
    private fun fromStore(c: Context, pkg: String): Boolean = runCatching {
        val pm = c.packageManager
        if (pm.getApplicationInfo(pkg, 0).flags and ApplicationInfo.FLAG_SYSTEM != 0) return true
        @Suppress("DEPRECATION")
        val by = if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(pkg).installingPackageName else pm.getInstallerPackageName(pkg)
        by in STORES
    }.getOrDefault(false)

    /** A login of [host] may be offered in the app [pkg]. */
    fun siteInApp(c: Context, host: String, pkg: String): Boolean { val s = site(host) ?: return false; return s in verified(c, pkg) || (named(pkg, s) && fromStore(c, pkg)) }
    /** A login of the app [pkg] may be offered on [host]. */
    fun appOnSite(c: Context, pkg: String, host: String): Boolean { val s = site(host) ?: return false; return named(pkg, s) || s in verified(c, pkg) }

    // ---- one entry for the same login ----

    private class Of(val sites: Set<String>, val apps: Set<String>, val name: String)
    private fun of(v: VItem) = Of(v.uris.mapNotNull { VaultStore.hostOf(it)?.let(::site) }.toSet(), v.uris.mapNotNull { VaultStore.packageOf(it) }.toSet(), v.name.trim().lowercase())
    private fun same(c: Context, a: Of, b: Of) = a.sites.any { it in b.sites } || a.apps.any { it in b.apps } || (a.name.isNotEmpty() && a.name == b.name) ||
        a.sites.any { s -> b.apps.any { named(it, s) || s in verified(c, it) } } || b.sites.any { s -> a.apps.any { named(it, s) || s in verified(c, it) } }

    /**
     * Logins with the same user name and the same password that are for the same site, or for a site and its app, become one entry with all of their addresses.
     * Nothing is lost: notes, folders, 2FA keys and own fields go along; two entries with different 2FA keys stay apart. Null when there is nothing to join.
     */
    fun tidy(c: Context, all: List<VItem>): List<VItem>? {
        val gone = HashSet<String>(); val made = HashMap<String, VItem>()
        all.filter { it.type == 1 && it.pass.isNotEmpty() }.groupBy { it.user.trim().lowercase() + "\n" + it.pass }.values.filter { it.size > 1 }.forEach { g ->
            val groups = ArrayList<Pair<MutableList<VItem>, MutableList<Of>>>()
            for (v in g) {
                val o = of(v)
                val fit = groups.filter { (vs, os) -> os.any { same(c, it, o) } && (vs + v).mapNotNull { it.totp.takeIf(String::isNotBlank) }.distinct().size < 2 }
                val into = fit.firstOrNull()
                if (into == null) groups.add(mutableListOf(v) to mutableListOf(o))
                else { into.first.add(v); into.second.add(o) }
            }
            groups.filter { it.first.size > 1 }.forEach { (vs, _) ->
                // the entry of the site gives its name; one named only by an address or a package is the last choice
                val first = vs.sortedWith(compareBy({ it.name.isBlank() || it.uris.any { u -> VaultStore.packageOf(u) == it.name } }, { '.' in it.name }, { x -> x.uris.none { u -> VaultStore.hostOf(u) != null } }, { -it.updated })).first()
                val m = VItem.fromJson(first.toJson())
                m.uris = (first.uris + vs.flatMap { it.uris }).distinctBy { u -> VaultStore.packageOf(u) ?: VaultStore.hostOf(u) ?: u }
                m.fav = vs.any { it.fav }; m.totp = vs.firstOrNull { it.totp.isNotBlank() }?.totp.orEmpty(); m.folder = first.folder.ifBlank { vs.firstOrNull { it.folder.isNotBlank() }?.folder.orEmpty() }
                m.notes = (listOf(first.notes) + vs.map { it.notes }).filter { it.isNotBlank() }.distinct().joinToString("\n"); m.updated = vs.maxOf { it.updated }
                vs.forEach { v -> v.fields.forEach { (k, x) -> if (x.isNotEmpty() && x !in m.fields.filterKeys { it.substringBefore(" (") == k }.values) { var n = k; var i = 2; while (n in m.fields) n = "$k (${i++})"; m.fields[n] = x } } }
                made[m.id] = m; vs.forEach { if (it.id != m.id) gone.add(it.id) }
            }
        }
        if (gone.isEmpty()) return null
        return all.filter { it.id !in gone }.map { made[it.id] ?: it }
    }
}
