// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import coil.imageLoader
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import android.app.Application
import android.content.Context
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SortBy(val tr: String, val en: String) { RELEVANCE("Önerilen", "Relevance"), UPDATED("Son güncellenen", "Recently updated"), NEWEST("En yeni", "Newest"), RATING("Puan", "Rating"), NAME("A-Z", "A-Z"), SIZE("Küçük boyut", "Smallest") }

data class Filters(
    val noAds: Boolean = false, val noTracking: Boolean = false, val freeOnly: Boolean = false, val foss: Boolean = false,
    val minRating: Float = 0f, val source: Int = 0, /* 0 hepsi, 1 F-Droid, 2 Play */ val sort: SortBy = SortBy.RELEVANCE,
    /** The sources to show (empty: all): "FDROID", "PLAY", "APTOIDE", "STEAM", "GITHUB" (GitHub, GitLab and Codeberg). */
    val sources: Set<String> = emptySet(),
    /** Hide the apps already on the phone. */
    val hideInstalled: Boolean = false,
    /** Hide the apps on the wishlist. */
    val hideWished: Boolean = false,
    /** Tags (categories) to keep, and tags to leave out: the Steam "Narrow by tag" box. Not saved between launches. */
    val tags: Set<String> = emptySet(), val noTags: Set<String> = emptySet(),
) {
    val active get() = noAds || noTracking || freeOnly || foss || minRating > 0 || source != 0 || sources.isNotEmpty() || hideInstalled || hideWished || tags.isNotEmpty() || noTags.isNotEmpty()
    val count get() = listOf(noAds, noTracking, freeOnly, foss, minRating > 0, source != 0, sources.isNotEmpty(), hideInstalled, hideWished).count { it } + tags.size + noTags.size
}

/** An app's tags for the tag filter: its categories and tags, cleaned. */
fun AppItem.tagSet(): Set<String> = (categories + tags).map { it.trim() }.filter { it.isNotBlank() && it.length < 40 }.toSet()

enum class Design(val steam: Boolean) { STEAM(true), STEAM2013(true), STEAM2006(true), WIN11(true), WIN10(true), WIN7(true), WINXP(true), WIN95(true), HANDSET(true), MATERIAL(false) }

class Store(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("punk", Context.MODE_PRIVATE)
    init {
        GitHubRepo.cache = prefs; Mirrors.prefs = prefs; DlLimit.load(app)
        prefs.edit().remove("gh_rushiranpise/helper-for-morphe").apply()
    }

    // Ayarlar
    var design by mutableStateOf(runCatching { Design.valueOf(prefs.getString("design", "STEAM")!!) }.getOrDefault(Design.STEAM))
        private set
    var amoled by mutableStateOf(prefs.getBoolean("amoled", false)); private set
    var dark by mutableStateOf(prefs.getBoolean("dark", true)); private set
    fun changeDesign(d: Design) { design = d; Steam.pal = palFor(d); Steam.material = !d.steam; prefs.edit().putString("design", d.name).apply() }
    fun changeAmoled(v: Boolean) { amoled = v; Steam.amoled = v; prefs.edit().putBoolean("amoled", v).apply() }
    fun changeDark(v: Boolean) { dark = v; prefs.edit().putBoolean("dark", v).apply() }
    fun changeLang(p: LangPref) { I18n.pref = p; prefs.edit().putString("lang", p.name).apply() }

    // Profil + istek listesi (Steam tarzı)
    var userName by mutableStateOf(prefs.getString("userName", "Punk") ?: "Punk"); private set
    var avatar by mutableStateOf(prefs.getInt("avatar", 0)); private set
    var bio by mutableStateOf(prefs.getString("bio", "") ?: ""); private set
    val joined: Long = prefs.getLong("joined", 0L).let { if (it == 0L) System.currentTimeMillis().also { n -> prefs.edit().putLong("joined", n).apply() } else it }
    fun saveProfile(name: String, av: Int, b: String) {
        userName = name.trim().ifEmpty { "Punk" }; avatar = av; bio = b.trim()
        prefs.edit().putString("userName", userName).putInt("avatar", av).putString("bio", bio).apply()
    }
    val wishlist = mutableStateListOf<String>().apply { addAll((prefs.getString("wish", "") ?: "").split(',').filter { it.isNotBlank() }) }
    // Google hesabı (Aurora gibi; girişsiz anonim oturum yavaş olabilir)
    var googleEmail by mutableStateOf(PlayRepo.googleEmail(app)); private set
    fun googleLogin(email: String, token: String) {
        viewModelScope.launch {
            runCatching { PlayRepo.googleLogin(getApplication(), email, token) }
                .onSuccess { googleEmail = PlayRepo.googleEmail(getApplication()); PlayRepo.authNote?.let { error = it; PlayRepo.authNote = null }; playLoading = false; loadPlay() }
                .onFailure { error = it.message }
        }
    }

    fun onForeground() {
        refreshInstalled()
        viewModelScope.launch {
            installedRefreshJob?.join()
            if (FdroidRepo.cacheAgeMs(getApplication()) > 24 * 3600_000L) refresh()
            // the update check runs by itself only when Auto-check is switched on (off by default): otherwise only CHECK NOW does it
            if (autoCheck) checkUpdates()
            // a list older than a day is checked again on opening (it showed "Update" for apps updated days before)
            else if (lastCheck > 0 && System.currentTimeMillis() - lastCheck > 24 * 3600_000L) checkUpdates(force = true)
            val now = System.currentTimeMillis()
            if (now - lastForegroundRefresh < 15 * 60_000L) return@launch
            lastForegroundRefresh = now
            loadMore()
            if (showSteam) loadSteamStore()
            // the SteamDB games list comes in by itself when it is older than six hours (its human check, when it asks one, stays a tap)
            steamDb.let { d -> if (steamDbOn && (d == null || System.currentTimeMillis() - d.at > 6 * 3600_000L)) loadSteamDb() }
        }
    }
    fun googleLogout() { PlayRepo.logout(getApplication()); googleEmail = null; loadPlay() }

    // Kütüphaneye ekle (Steam gibi: kurulu olmasa da listede, "Yükle" düğmesiyle)
    val libAdded = mutableStateListOf<String>().apply { addAll((prefs.getString("lib", "") ?: "").split(',').filter { it.isNotBlank() }) }
    fun inLibrary(a: AppItem) = a.pkg in libAdded || isInstalled(a)
    fun toggleLibrary(a: AppItem) {
        if (a.pkg in libAdded) libAdded.remove(a.pkg) else { libAdded.add(0, a.pkg); remember(a) }
        prefs.edit().putString("lib", libAdded.joinToString(",")).apply()
    }
    private fun remember(a: AppItem) { if (a.source != "FDROID") prefs.edit().putString("wm_" + a.pkg, listOf(a.name, a.icon ?: "", a.summary, a.banner, a.source, a.price, a.discount.toString(), a.web).joinToString("\u0001")).apply() }
    fun resolve(p: String): AppItem? = byPkg(p) ?: prefs.getString("wm_$p", null)?.split('\u0001')?.let { f ->
        AppItem(p, f[0], f.getOrElse(2) { "" }, icon = f.getOrNull(1)?.ifEmpty { null }, banner = f.getOrElse(3) { "" }, source = f.getOrElse(4) { "PLAY" }, price = f.getOrElse(5) { "" }, discount = f.getOrElse(6) { "0" }.toIntOrNull() ?: 0, web = f.getOrElse(7) { "" })
    }
    /** Kütüphane: elle eklenenler + katalogdaki kurulu uygulamalar + katalog dışı kurulu uygulamalar (Cihaz). */
    val libApps: List<AppItem> get() = (libAdded.mapNotNull { resolve(it) } + apps.filter { isInstalled(it) && it.pkg !in libAdded } + localApps + (if (showSteam) steamOwned else emptyList())).distinctBy { it.pkg }

    fun isWished(a: AppItem) = a.pkg in wishlist
    fun isSteamOwned(a: AppItem) = a.source == "STEAM" && ownedGames.any { it.appId.toString() == a.pkg.removePrefix("steam:") }
    fun toggleWish(a: AppItem) {
        if (a.pkg in wishlist) wishlist.remove(a.pkg) else wishlist.add(0, a.pkg)
        prefs.edit().putString("wish", wishlist.joinToString(",")).apply()
        remember(a)
        saveWishWidget()
    }
    /** The wishlist widget's copy of the list (names, prices, pictures). */
    fun saveWishWidget() { val l = wishApps; runCatching { SteamWidgets.saveWish(getApplication(), l) } }
    /** Yüklenmeleri / açılışları say (profil istatistiği) */
    val launches = mutableStateMapOf<String, Int>().apply {
        (prefs.getString("launches", "") ?: "").split(',').filter { it.contains(':') }.forEach { put(it.substringBefore(':'), it.substringAfter(':').toIntOrNull() ?: 0) }
    }
    /** Son açılış zamanı (Steam "son oynanan") */
    val lastPlayed = mutableStateMapOf<String, Long>().apply {
        (prefs.getString("lastPlayed", "") ?: "").split(',').filter { it.contains(':') }.forEach { put(it.substringBefore(':'), it.substringAfter(':').toLongOrNull() ?: 0L) }
    }
    fun noteLaunch(pkg: String) {
        launches[pkg] = (launches[pkg] ?: 0) + 1
        lastPlayed[pkg] = System.currentTimeMillis()
        prefs.edit().putString("lastPlayed", lastPlayed.entries.sortedByDescending { it.value }.take(200).joinToString(",") { "${it.key}:${it.value}" }).apply()
        // the "recent" widget follows (drawn off the UI thread: it reads the package manager)
        getApplication<Application>().let { ctx -> Thread { runCatching { PunkWidgets.refresh(ctx) } }.start() }
        prefs.edit().putString("launches", launches.entries.joinToString(",") { "${it.key}:${it.value}" }).apply()
    }
    val getCount: Int get() = prefs.getInt("gets", 0)
    fun noteGet() { prefs.edit().putInt("gets", getCount + 1).apply() }
    val wishApps: List<AppItem> get() = wishlist.mapNotNull { resolve(it) }
    /** Steam "seviye": kurulu + istek + açılış sayısına göre */
    val xp: Int get() = installed.size * 10 + wishlist.size * 5 + launches.values.sum() * 2 + getCount * 20
    val level: Int get() = (Math.sqrt(xp / 25.0)).toInt() + 1
    fun levelProgress(): Float { val lo = (level - 1) * (level - 1) * 25; val hi = level * level * 25; return ((xp - lo).toFloat() / (hi - lo)).coerceIn(0f, 1f) }

    // Kurulum / indirme ayarları (Aurora Store tarzı)
    var method by mutableStateOf(Cfg.method(app)); private set
    var deleteApk by mutableStateOf(Cfg.deleteApk(app)); private set
    var wifiOnly by mutableStateOf(Cfg.wifiOnly(app)); private set
    var intervalH by mutableStateOf(prefs.getInt("intervalH", 3)); private set
    val ignored = mutableStateListOf<String>().apply { addAll((prefs.getString("ignored", "") ?: "").split(',').filter { it.isNotBlank() }) }
    var dispenser by mutableStateOf(prefs.getString("dispenser", "") ?: ""); private set
    var rootOk by mutableStateOf<Boolean?>(null); private set
    fun changeMethod(m: InstallMethod) { method = m; prefs.edit().putString("method", m.name).apply(); if (m == InstallMethod.ROOT) testRoot() }
    fun changeDeleteApk(v: Boolean) { deleteApk = v; prefs.edit().putBoolean("delApk", v).apply() }
    fun changeWifiOnly(v: Boolean) { wifiOnly = v; prefs.edit().putBoolean("wifiOnly", v).apply() }
    fun changeInterval(h: Int) { intervalH = h; prefs.edit().putInt("intervalH", h).apply(); AutoUpdate.apply(getApplication()) }
    fun changeDispenser(u: String) { dispenser = u.trim(); prefs.edit().putString("dispenser", dispenser).apply(); PlayRepo.customDispenser = dispenser; PlayRepo.reset(getApplication()) }
    fun testRoot() { viewModelScope.launch { rootOk = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Installer.hasRoot().also { if (it) Installer.claimPlayLinks(getApplication<Application>()) } } } }
    fun toggleIgnore(a: AppItem) {
        val keys = setOf(a.pkg, ghReal(a.pkg))
        if (keys.any { it in ignored }) ignored.removeAll(keys) else ignored.addAll(keys)
        prefs.edit().putString("ignored", ignored.joinToString(",")).apply()
    }
    fun clearCache() { getApplication<Application>().cacheDir.resolve("apk").deleteRecursively() }
    fun uninstall(ctx: Context, pkg: String) {
        viewModelScope.launch {
            runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Installer.uninstall(ctx, ghReal(pkg)) } }.onFailure { error = it.message }
            refreshInstalled()
        }
    }

    // Filtreler (kalıcı)
    var filters by mutableStateOf(Filters(
        prefs.getBoolean("f_ads", false), prefs.getBoolean("f_trk", false), prefs.getBoolean("f_free", false), prefs.getBoolean("f_foss", false),
        prefs.getFloat("f_rate", 0f), prefs.getInt("f_src", 0), runCatching { SortBy.valueOf(prefs.getString("f_sort", "RELEVANCE")!!) }.getOrDefault(SortBy.RELEVANCE),
        (prefs.getString("f_srcs", "") ?: "").split(',').filter { it.isNotBlank() }.toSet(), prefs.getBoolean("f_hideinst", false), prefs.getBoolean("f_hidewish", false)))
        private set
    fun applyFilters(f: Filters) {
        filters = f
        prefs.edit().putBoolean("f_ads", f.noAds).putBoolean("f_trk", f.noTracking).putBoolean("f_free", f.freeOnly).putBoolean("f_foss", f.foss)
            .putFloat("f_rate", f.minRating).putInt("f_src", f.source).putString("f_sort", f.sort.name)
            .putString("f_srcs", f.sources.joinToString(",")).putBoolean("f_hideinst", f.hideInstalled).putBoolean("f_hidewish", f.hideWished).apply()
    }
    fun List<AppItem>.filtered(f: Filters = filters): List<AppItem> {
        val l = filter { a ->
            (!f.noAds || !a.ads) && (!f.noTracking || !a.tracking) && (!f.freeOnly || a.price.isBlank()) && (!f.foss || (a.source == "FDROID" && !a.nonFree)) &&
                (f.minRating <= 0 || a.rating >= f.minRating) && (f.source == 0 || (f.source == 1) == (a.source == "FDROID")) &&
                (f.sources.isEmpty() || srcKey(a.source) in f.sources) && (!f.hideInstalled || !isInstalled(a)) &&
                (!f.hideWished || a.pkg !in wishlist) &&
                (if (f.tags.isEmpty() && f.noTags.isEmpty()) true else a.tagSet().let { t -> t.containsAll(f.tags) && t.none { it in f.noTags } })
        }
        return when (f.sort) {
            SortBy.UPDATED -> l.sortedByDescending { it.updated }
            SortBy.NEWEST -> l.sortedByDescending { it.added }
            SortBy.RATING -> l.sortedByDescending { it.rating }
            SortBy.NAME -> l.sortedBy { it.name.lowercase() }
            SortBy.SIZE -> l.sortedBy { if (it.apkSize <= 0) Long.MAX_VALUE else it.apkSize }
            SortBy.RELEVANCE -> l
        }
    }

    fun filt(l: List<AppItem>, f: Filters = filters) = l.filtered(f)

    // Zevk profili (Keşfet): kategori -> puan. Beğeni +3, geçme -1
    private val taste = mutableMapOf<String, Int>().apply { (prefs.getString("taste", "") ?: "").split('|').filter { it.contains('=') }.forEach { put(it.substringBeforeLast('='), it.substringAfterLast('=').toIntOrNull() ?: 0) } }
    val seen = mutableSetOf<String>().apply { addAll((prefs.getString("seen", "") ?: "").split(',').filter { it.isNotBlank() }) }
    var deckVersion by mutableStateOf(0); private set
    var liked by mutableStateOf(prefs.getInt("liked", 0)); private set
    private fun bump(a: AppItem, d: Int) { (a.categories + a.tags).distinct().forEach { taste[it] = (taste[it] ?: 0) + d }; prefs.edit().putString("taste", taste.entries.joinToString("|") { "${it.key}=${it.value}" }).apply() }
    private fun markSeen(a: AppItem) { seen.add(a.pkg); prefs.edit().putString("seen", seen.toList().takeLast(3000).joinToString(",")).apply() }
    /** Keşfet: sağa kaydır = beğen (istek listesi) */
    fun discoverLike(a: AppItem) { markSeen(a); bump(a, 3); if (a.pkg !in pins) togglePin(a); liked++; prefs.edit().putInt("liked", liked).apply(); deckVersion++ }
    fun discoverSkip(a: AppItem) { markSeen(a); bump(a, -1); deckVersion++ }
    fun resetDiscover() { seen.clear(); prefs.edit().remove("seen").apply(); deckVersion++ }
    private val seed = System.nanoTime()
    /** Zevke göre sıralı aday kartlar: filtreli, kurulu olmayan, görülmemiş. */
    fun deck(mode: String = ""): List<AppItem> {
        deckVersion
        val rnd = java.util.Random(seed + seen.size)
        val pool: List<AppItem> = when (mode) {
            "steam" -> steamPool
            "android" -> apps
            "fdroid" -> apps.filter { it.source == "FDROID" }
            "play" -> apps.filter { it.source == "PLAY" }
            "games" -> apps.filter { a -> a.categories.any { it.contains("Game", true) } } + steamPool
            "" -> apps + steamPool
            else -> (apps + steamPool).filter { mode in it.categories }
        }
        return pool.filtered(filters.copy(sort = SortBy.RELEVANCE)).asSequence()
            .filter { it.pkg !in seen && it.pkg !in wishlist && !isInstalled(it) && (it.cover != null || it.icon != null) }
            .map { a -> a to ((a.categories + a.tags).distinct().sumOf { taste[it] ?: 0 } + (if (a.cover != null) 2 else 0) + a.rating.toInt() + rnd.nextInt(6)) }
            .sortedByDescending { it.second }.take(40).map { it.first }.toList()
    }
    val tasteTop: List<String> get() = taste.entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(5).map { it.key }

    // Güncelleme denetimi
    private fun installedSource(pkg: String): String? =
        prefs.getString("installed_source_$pkg", null)
            ?: prefs.getString("wm_$pkg", null)?.split('\u0001')?.getOrNull(4)

    val updateItems: List<AppItem> get() {
        val candidates = (apps + ghMap.values + orphanMap.values.filter { it.source != "APTOIDE" || Mirrors.on("APTOIDE") }).distinctBy { "${it.source}:${it.pkg}" }
            .filter { isInstalled(it) && hasUpdate(it) }
        return candidates.groupBy { ghReal(it.pkg) }.mapNotNull { (pkg, sources) ->
            preferredUpdateSource(sources, installedSource(pkg))
        }
    }
    val updateCount: Int get() = updateItems.size
    var selfUpdate by mutableStateOf<AppItem?>(null); private set
    var checking by mutableStateOf(false); private set
    var lastCheck by mutableStateOf(prefs.getLong("lastCheck", 0L)); private set
    var autoCheck by mutableStateOf(prefs.getBoolean("autoCheck2", false)); private set   // off unless switched on: updates are checked only on a tap
    fun changeAutoCheck(v: Boolean, ask: Boolean = true) { autoCheck = v; prefs.edit().putBoolean("autoCheck2", v).apply(); if (v && ask) NotifPerm.askFromSwitch() }

    /** Katalogları yeniler + Punk Store'un kendi sürümünü denetler + güncelleme varsa bildirim gönderir. */
    fun checkUpdates(force: Boolean = false) {
        if (checking) return
        if (!force && System.currentTimeMillis() - lastCheck < intervalH * 3600_000L) return
        checking = true
        viewModelScope.launch {
            try {
                val ctx = getApplication<Application>()
                if (System.currentTimeMillis() - installedSnapshotAt > 5_000L) refreshInstalled()
                installedRefreshJob?.join()
                if (!loading && FdroidRepo.cacheAgeMs(ctx) > 24 * 3600_000L) refresh()
                if (force) {
                    try {
                        refreshGithubForUpdates()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = e.message ?: t("GitHub sürümleri denetlenemedi", "Could not check GitHub releases")
                        CrashLog.record(ctx, "GitHub release update check", e)
                    }
                }
                runCatching {
                    val known = (fdroid + more).mapTo(HashSet()) { it.pkg }
                    val mine = installedPlayCandidates(ctx, known)
                    mine.chunked(40).forEach { addPlay(PlayRepo.details(ctx, it)) }
                }
                viewModelScope.launch { runCatching { PriceAlarm.check(getApplication()) } }
                runCatching { checkOrphans(ctx, force) }
                runCatching { selfUpdate = Updater.checkSelf(ctx, installed[ctx.packageName] ?: 0L) }
                lastCheck = System.currentTimeMillis(); prefs.edit().putLong("lastCheck", lastCheck).apply()
                val n = updateCount + (if (selfUpdate != null) 1 else 0)
                prefs.edit().putInt("updates_n", n).putString("updates_pkgs", updateItems.map { ghReal(it.pkg) }.filter { !it.contains(':') }.take(5).joinToString(",")).apply(); PunkWidgets.refresh(ctx); saveWishWidget()
                // one notification when there are more updates than last time, and none while the store itself is open (its tab shows them)
                if (n > 0 && autoCheck && n > prefs.getInt("notified", 0) && !AppState.foreground) Updater.notify(ctx, n)
                prefs.edit().putInt("notified", n).apply()
            } finally {
                checking = false
            }
        }
    }

    // ---- Steam Mağaza (genel API) ----
    val steamMap = mutableStateMapOf<String, AppItem>()
    val ghMap = mutableStateMapOf<String, AppItem>()
    private fun githubItemKey(item: AppItem): String {
        val repo = item.extra["repo"] ?: forgeOf(item.web)?.second ?: item.pkg
        return "${item.pkg}|${item.source}|$repo"
    }
    private fun putGithubItem(item: AppItem) {
        val repo = item.extra["repo"] ?: forgeOf(item.web)?.second ?: item.pkg
        ghMap.filterValues { existing ->
            existing.pkg != item.pkg && existing.source == item.source &&
                (existing.extra["repo"] ?: forgeOf(existing.web)?.second ?: existing.pkg) == repo
        }.keys.forEach { ghMap.remove(it) }
        ghMap[githubItemKey(item)] = item
    }
    fun rememberSourceItem(item: AppItem) {
        if (item.source in setOf("GITHUB", "GITLAB", "CODEBERG", "OBTAINIUM")) putGithubItem(item)
    }
    var ghLoading by mutableStateOf(false); private set
    var ghExtra by mutableStateOf((prefs.getString("ghExtra", "") ?: "").split(',').filter { it.isNotBlank() }); private set
    private var ghSrcLoaded = false
    private var ghMineLoading = false
    private var ghSourcesLoading = false
    private fun updateGithubLoading() { ghLoading = ghMineLoading || ghSourcesLoading }
    private val ghSourcesMutex = Mutex()
    private val ghUpdateMutex = Mutex()
    private suspend fun refreshGithubForUpdates() = ghUpdateMutex.withLock {
        ghMineLoading = true
        ghSourcesLoading = true
        updateGithubLoading()
        try {
            val ctx = getApplication<Application>()
            val extra = ghExtra.toList()
            val (sources, mine) = kotlinx.coroutines.coroutineScope {
                val sourceJob = async { GitHubRepo.curatedItems(extra) }
                val mineJob = async { GitHubRepo.mine() }
                sourceJob.await() to mineJob.await()
            }
            sources.forEach(::putGithubItem)
            mine.forEach(::putGithubItem)
            PunkWidgets.save(ctx, mine)
            ghSrcLoaded = true
            ghMineLoaded = true
        } finally {
            ghMineLoading = false
            ghSourcesLoading = false
            updateGithubLoading()
        }
    }
    private suspend fun ensureGithubSourcesLoaded() {
        ghSourcesMutex.withLock {
            if (!ghSrcLoaded) {
                GitHubRepo.curatedItems(ghExtra).forEach(::putGithubItem)
                ghSrcLoaded = true
            }
        }
    }
    private var ghMineLoaded = false
    fun loadGithub() {
        if (ghMineLoading || ghMineLoaded) return
        ghMineLoading = true; updateGithubLoading()
        viewModelScope.launch {
            runCatching { GitHubRepo.mine().forEach(::putGithubItem); ghMineLoaded = true }
            ghMineLoading = false; updateGithubLoading()
        }
    }
    /** Reload button: ask GitHub again for my apps and the sources. */
    fun reloadGithub() {
        if (ghMineLoading) return
        ghMineLoading = true; updateGithubLoading()
        viewModelScope.launch {
            runCatching { GitHubRepo.mine().forEach(::putGithubItem) }
            runCatching { GitHubRepo.curatedItems(ghExtra).forEach(::putGithubItem); ghSrcLoaded = true }
            ghMineLoaded = true; ghMineLoading = false; updateGithubLoading()
        }
    }
    fun loadGithubSources() {
        if (ghSourcesLoading || ghSrcLoaded) return
        ghSourcesLoading = true; updateGithubLoading()
        viewModelScope.launch {
            try {
                ensureGithubSourcesLoaded()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: t("GitHub kaynakları yüklenemedi", "Could not load GitHub sources")
            } finally {
                ghSourcesLoading = false; updateGithubLoading()
            }
        }
    }
    fun addGithub(full: String) {
        ghExtra = (ghExtra + full).distinct(); prefs.edit().putString("ghExtra", ghExtra.joinToString(",")).apply()
        viewModelScope.launch { GitHubRepo.itemAny(full, "Added by you")?.let(::putGithubItem) }
    }
    var tabOrder by mutableStateOf((prefs.getString("tabOrder", "") ?: "").split(',').mapNotNull { n -> Tab.values().firstOrNull { it.name == n } }); private set
    fun orderedTabs(): List<Tab> { val all = Tab.values().filter { it.bottom }; return (tabOrder.filter { it in all } + all.filter { it !in tabOrder }) }
    fun moveTab(t: Tab, d: Int) { val l = orderedTabs().toMutableList(); val i = l.indexOf(t); val j = i + d; if (i < 0 || j !in l.indices) return; l.removeAt(i); l.add(j, t); tabOrder = l; prefs.edit().putString("tabOrder", l.joinToString(",") { it.name }).apply() }
    /** Steam games in the store (lists, search, discover, library): enabled by default. */
    var showSteam by mutableStateOf(prefs.getBoolean("showSteam", true)); private set
    fun changeShowSteam(v: Boolean) { showSteam = v; prefs.edit().putBoolean("showSteam", v).apply(); if (v) loadSteamStore() }
    // ---- SteamDB account calculator (default source for the Steam profile data; can be switched off) ----
    var steamDbOn by mutableStateOf(prefs.getBoolean("steamDbOn", true)); private set
    var steamDbId by mutableStateOf(prefs.getString("steamDbId", null) ?: SteamDbWeb.DEFAULT_ID); private set
    var steamDbCc by mutableStateOf(prefs.getString("steamDbCc", null) ?: SteamDbWeb.DEFAULT_CC); private set
    var steamDb by mutableStateOf<SteamDbWeb.Data?>(prefs.getString("steamDbCache", null)?.let { runCatching { json.decodeFromString(SteamDbWeb.Data.serializer(), it) }.getOrNull() }); private set
    var steamDbBusy by mutableStateOf(false); private set
    var steamDbErr by mutableStateOf<String?>(null); private set
    fun setSteamDb(on: Boolean, id: String = steamDbId, cc: String = steamDbCc) {
        steamDbOn = on; steamDbId = id.trim().ifBlank { SteamDbWeb.DEFAULT_ID }; steamDbCc = cc.trim().lowercase().ifBlank { SteamDbWeb.DEFAULT_CC }
        prefs.edit().putBoolean("steamDbOn", on).putString("steamDbId", steamDbId).putString("steamDbCc", steamDbCc).apply()
    }
    fun loadSteamDb() {
        if (!steamDbOn || steamDbBusy) return
        steamDbBusy = true; steamDbErr = null
        viewModelScope.launch {
            runCatching { SteamDbWeb.load(steamDbId, steamDbCc) }
                .onSuccess { acceptSteamDb(it) }
                .onFailure { steamDbErr = it.message ?: it.javaClass.simpleName }
            steamDbBusy = false
        }
    }
    // names of Steam games, kept on the phone: the SteamDB page often gives a wrong title (a price, "Steam Deck Verified", hours), the store knows the real one
    private val nameCache: MutableMap<Long, String> by lazy {
        (prefs.getString("steamNameCache", "") ?: "").lineSequence().mapNotNull { l ->
            val i = l.indexOf('='); if (i <= 0) null else l.substring(0, i).toLongOrNull()?.let { it to l.substring(i + 1) }
        }.toMap().toMutableMap()
    }
    private fun saveNameCache() { prefs.edit().putString("steamNameCache", nameCache.entries.joinToString("\n") { "${it.key}=${it.value.replace('\n', ' ')}" }).apply() }
    private fun withNames(d: SteamDbWeb.Data) = SteamDbWeb.Data(d.id, d.cc, d.value, d.level, d.played, d.xp,
        d.games.map { SteamDbWeb.DbGame(it.appId, nameCache[it.appId] ?: it.name, it.hours, it.price, it.pct) }, d.at)

    /** Data from SteamDB (from the background read or from the visible human-check page). */
    fun acceptSteamDb(d0: SteamDbWeb.Data) {
        val d = withNames(d0)   // names we already looked up replace the scraped ones right away
        steamDb = d; steamDbErr = null
        prefs.edit().putString("steamDbCache", json.encodeToString(SteamDbWeb.Data.serializer(), d)).apply()
        // the SteamDB list stands in for the library when the Steam profile does not give one
        // SteamDB is the default source of the games list: its games join the library (with any the Steam profile gave)
        if (d.games.isNotEmpty()) saveOwned(mergeGames(d.games.map { SteamLink.Game(it.appId, it.name, (it.hours * 60).toInt()) }, ownedGames))
        fixSteamDbNames(d)
    }
    /** One list per game: the first list's name wins unless it is a placeholder; the larger playtime is kept. */
    private fun mergeGames(a: List<SteamLink.Game>, b: List<SteamLink.Game>): List<SteamLink.Game> {
        val m = LinkedHashMap<Long, SteamLink.Game>()
        (a + b).forEach { g ->
            val o = m[g.appId]
            m[g.appId] = if (o == null) g else SteamLink.Game(g.appId, if (SteamDbWeb.badName(o.name) || o.name == "?") g.name else o.name, maxOf(o.minutes, g.minutes))
        }
        return m.values.sortedByDescending { it.minutes }
    }
    /** Looks up every game's real title in Steam's store (then SteamSpy), a few at a time, remembers them and replaces the scraped ones. */
    private fun fixSteamDbNames(d: SteamDbWeb.Data) {
        // every game, not the first 150: the names are fetched slowly enough for the store's limit, a little more on each pass
        val todo = d.games.filter { it.appId !in nameCache }
        if (todo.isEmpty()) return
        viewModelScope.launch {
            for (ch in todo.chunked(5)) {
                ch.map { g -> async { g.appId to SteamStoreApi.nameAny(g.appId) } }.awaitAll().forEach { (id, n) -> if (!n.isNullOrBlank()) nameCache[id] = n }
                saveNameCache()
                kotlinx.coroutines.delay(350)   // the store allows about 200 requests in five minutes
            }
            val nd = withNames(steamDb ?: d)
            steamDb = nd
            prefs.edit().putString("steamDbCache", json.encodeToString(SteamDbWeb.Data.serializer(), nd)).apply()
            saveOwned(mergeGames(nd.games.map { SteamLink.Game(it.appId, it.name, (it.hours * 60).toInt()) }, ownedGames))
        }
    }
    private val steamPool: List<AppItem> get() = if (showSteam) steamMap.values.toList() else emptyList()
    private var steamListsRaw by mutableStateOf<Map<String, List<AppItem>>>(emptyMap())
    val steamLists: Map<String, List<AppItem>> get() = if (showSteam) steamListsRaw else emptyMap()
    var steamErr by mutableStateOf<String?>(null); private set
    fun loadSteamStore() { if (!showSteam) return; viewModelScope.launch { runCatching { SteamStoreApi.featured() }.onSuccess { m -> m.values.flatten().forEach { steamMap[it.pkg] = it }; steamListsRaw = m; saveExtra(); steamErr = null }.onFailure { steamErr = it.message } } }
    suspend fun searchSteamStore(q: String): List<AppItem> = if (!showSteam) emptyList() else runCatching { SteamStoreApi.search(q).onEach { steamMap.putIfAbsent(it.pkg, it) }.also { saveExtra() } }.getOrDefault(emptyList())
    /** Names for games that came without one (private profile, stripped list): filled from Steam's store API. */
    val steamNames = mutableStateMapOf<Long, String>()
    fun ensureSteamName(id: Long) {
        if (id in steamNames) return
        steamNames[id] = ""
        viewModelScope.launch { runCatching { SteamStoreApi.name(id) }.getOrNull()?.takeIf { it.isNotBlank() }?.let { steamNames[id] = it } }
    }
    /** Our own game page for a Steam app: starts from what the list knows, enrichSteam() adds the store data. Returns the page's key. */
    fun steamPkg(appId: Long, name: String, header: String, price: String = "", minutes: Int = 0): String {
        val pkg = "steam:$appId"
        if (steamMap[pkg] == null) steamMap[pkg] = AppItem(pkg, name.takeIf { it.isNotBlank() && it != "?" } ?: steamNames[appId]?.takeIf { it.isNotBlank() } ?: "App $appId", source = "STEAM", banner = header,
            icon = "https://cdn.cloudflare.steamstatic.com/steam/apps/$appId/capsule_231x87.jpg", web = "https://store.steampowered.com/app/$appId/",
            categories = listOf("Game"), price = price, extra = mapOf("minutes" to "$minutes", "header" to header))
        return pkg
    }
    val reviews = mutableStateMapOf<String, List<UserReview>>()
    fun loadReviews(a: AppItem, force: Boolean = false) { if ((a.pkg in reviews && !force) || a.source == "FDROID") return; reviewErr.remove(a.pkg); reviews.remove(a.pkg); viewModelScope.launch { runCatching { if (a.source == "STEAM") SteamStoreApi.reviews(a) else PlayRepo.reviews(getApplication(), a.pkg) }.onSuccess { reviews[a.pkg] = it }.onFailure { reviewErr[a.pkg] = it.message ?: it.javaClass.simpleName; reviews[a.pkg] = emptyList() } } }
    fun enrichSteam(a: AppItem) { if (a.review.isNotBlank() || a.description.isNotBlank()) return; viewModelScope.launch { runCatching { SteamStoreApi.details(a) }.onSuccess { d ->
        steamMap[a.pkg] = d
        val and = runCatching { PlayRepo.search(getApplication(), a.name).firstOrNull { it.name.equals(a.name, true) } }.getOrNull()
        if (and != null) steamMap[a.pkg] = d.copy(extra = d.extra + ("android" to and.pkg))
    } } }
    val reviewErr = mutableStateMapOf<String, String>()

    // ---- Son bakılanlar, favoriler, koleksiyonlar, geçmiş, seri ----
    private fun strList(key: String) = (prefs.getString(key, "") ?: "").split(',').filter { it.isNotBlank() }
    val recent = mutableStateListOf<String>().apply { addAll(strList("recent")) }
    /** Son 48 saatte görüntülenenleri ana sayfada gizle (yeni uygulama keşfetmek için) */
    val viewTimes = mutableStateMapOf<String, Long>().apply { (prefs.getString("viewTimes", "") ?: "").split(',').filter { it.contains(':') }.forEach { put(it.substringBefore(':'), it.substringAfter(':').toLongOrNull() ?: 0L) } }
    var hideViewed by mutableStateOf(prefs.getBoolean("hideViewed", false)); private set
    fun changeHideViewed(v: Boolean) { hideViewed = v; prefs.edit().putBoolean("hideViewed", v).apply() }
    fun hv(l: List<AppItem>): List<AppItem> { if (!hideViewed) return l; val lim = System.currentTimeMillis() - 48 * 3600_000L; return l.filter { (viewTimes[it.pkg] ?: 0L) < lim && (impr[it.pkg] ?: 0L) < lim } }
    /** Ana sayfada ekranda ~5 sn kalan kart "görüldü" sayılır (liste bir sonraki yenilemede/dönüşte güncellenir, kaymaz) */
    private val impr = mutableMapOf<String, Long>().apply { (prefs.getString("impr", "") ?: "").split(',').filter { it.contains(':') }.forEach { put(it.substringBefore(':'), it.substringAfter(':').toLongOrNull() ?: 0L) } }
    fun noteImpression(p: String) {
        impr[p] = System.currentTimeMillis()
        if (impr.size % 10 == 0) prefs.edit().putString("impr", impr.entries.sortedByDescending { it.value }.take(800).joinToString(",") { "${it.key}:${it.value}" }).apply()
    }
    var longPress by mutableStateOf(prefs.getInt("longPress", LongPressMode.SHEET)); private set
    fun changeLongPress(v: Int) { longPress = v; prefs.edit().putInt("longPress", v).apply() }
    var boldText by mutableStateOf(prefs.getBoolean("boldText", false)); private set
    fun changeBoldText(v: Boolean) { boldText = v; prefs.edit().putBoolean("boldText", v).apply() }
    fun noteView(p: String) {
        viewTimes[p] = System.currentTimeMillis()
        prefs.edit().putString("viewTimes", viewTimes.entries.sortedByDescending { it.value }.take(500).joinToString(",") { "${it.key}:${it.value}" }).apply()
        recent.remove(p); recent.add(0, p); while (recent.size > 40) recent.removeAt(recent.lastIndex); prefs.edit().putString("recent", recent.joinToString(",")).apply() }
    val pins = mutableStateListOf<String>().apply { addAll(strList("pins")) }
    fun togglePin(a: AppItem) { if (a.pkg in pins) pins.remove(a.pkg) else { pins.add(0, a.pkg); remember(a) }; prefs.edit().putString("pins", pins.joinToString(",")).apply() }
    val collections = mutableStateMapOf<String, List<String>>().apply { (prefs.getString("cols", "") ?: "").split('|').filter { it.contains(':') }.forEach { put(it.substringBefore(':'), it.substringAfter(':').split(',').filter { x -> x.isNotBlank() }) } }
    private fun saveCols() { prefs.edit().putString("cols", collections.entries.joinToString("|") { "${it.key}:${it.value.joinToString(",")}" }).apply() }
    fun addCollection(n: String) { val k = n.trim().replace(Regex("[:|,]"), " "); if (k.isNotEmpty() && k !in collections) { collections[k] = emptyList(); saveCols() } }
    fun deleteCollection(n: String) { collections.remove(n); saveCols() }
    fun toggleInCollection(n: String, a: AppItem) { val l = collections[n].orEmpty(); collections[n] = if (a.pkg in l) l - a.pkg else l + a.pkg; remember(a); saveCols() }
    val history = mutableStateListOf<String>().apply { addAll((prefs.getString("hist", "") ?: "").split('|').filter { it.isNotBlank() }) }
    private fun noteHistory(a: AppItem) { history.add(0, "${a.pkg}~${a.name}~${System.currentTimeMillis()}"); while (history.size > 50) history.removeAt(history.lastIndex); prefs.edit().putString("hist", history.joinToString("|")).apply() }
    fun clearHistory() { history.clear(); prefs.edit().remove("hist").apply() }
    var streak by mutableStateOf(0); private set
    val searches = mutableStateListOf<String>().apply { addAll(strList("searches")) }
    /** A moving Steam avatar saved as its still picture by an earlier version is looked for once per start. */
    private var avatarChecked = false
    fun refreshSteamAvatar() {
        if (avatarChecked || steamAvatar == null || steamId.isBlank() || steamAvatar?.endsWith(".gif") == true) return
        avatarChecked = true
        viewModelScope.launch { PointShop.animatedAvatar(steamId)?.let { steamAvatar = it; prefs.edit().putString("steamAvatar", it).apply() } }
    }
    fun noteSearch(q: String) { val k = q.trim().replace(",", " "); if (k.length < 3) return; searches.remove(k); searches.add(0, k); while (searches.size > 50) searches.removeAt(searches.lastIndex); prefs.edit().putString("searches", searches.joinToString(",")).apply() }
    fun clearSearches() { searches.clear(); prefs.edit().remove("searches").apply() }
    fun removeSearch(k: String) { searches.remove(k); prefs.edit().putString("searches", searches.joinToString(",")).apply() }
    var fontScale by mutableStateOf(prefs.getFloat("fscale", 1f)); private set
    fun changeFontScale(v: Float) { fontScale = v; prefs.edit().putFloat("fscale", v).apply() }
    var haptic by mutableStateOf(prefs.getBoolean("haptic", true)); private set
    fun changeHaptic(v: Boolean) { haptic = v; prefs.edit().putBoolean("haptic", v).apply() }
    suspend fun openByPackage(p: String): String? {
        byPkg(p)?.let { return it.pkg }
        runCatching { PlayRepo.detail(getApplication(), p) }.getOrNull()?.let { a -> addPlay(listOf(a)); return a.pkg }
        // not on Play (removed, region locked): Aptoide
        val b = runCatching { AptoideRepo.byPackage(p) }.getOrNull() ?: return null
        aptoideMap = aptoideMap + (b.pkg to b); return b.pkg
    }
    fun exportJson(): String = buildJsonObject {
        put("app", "PunkStore"); put("name", userName); put("wishlist", JsonArray(wishlist.map { JsonPrimitive(it) })); put("library", JsonArray(libAdded.map { JsonPrimitive(it) }))
        put("settings", buildJsonObject { put("design", design.name); put("method", method.name); put("deleteApk", deleteApk); put("wifiOnly", wifiOnly); put("intervalH", intervalH); put("autoCheck", autoCheck); put("fontScale", fontScale); put("haptic", haptic); put("splash", splash); put("lang", I18n.pref.name) })
        put("pins", JsonArray(pins.map { JsonPrimitive(it) })); put("collections", buildJsonObject { collections.forEach { (k, v) -> put(k, JsonArray(v.map { JsonPrimitive(it) })) } })
    }.toString()
    fun importJson(txt: String): Boolean = runCatching {
        val o = Json.parseToJsonElement(txt).jsonObject; check(o["app"]?.jsonPrimitive?.content == "PunkStore")
        fun arr(k: String) = o[k]?.jsonArray.orEmpty().map { it.jsonPrimitive.content }
        arr("wishlist").forEach { if (it !in wishlist) wishlist.add(it) }; prefs.edit().putString("wish", wishlist.joinToString(",")).apply()
        arr("library").forEach { if (it !in libAdded) libAdded.add(it) }; prefs.edit().putString("lib", libAdded.joinToString(",")).apply()
        arr("pins").forEach { if (it !in pins) pins.add(it) }; prefs.edit().putString("pins", pins.joinToString(",")).apply()
        o["settings"]?.jsonObject?.let { st ->
            st["design"]?.jsonPrimitive?.content?.let { v -> runCatching { changeDesign(Design.valueOf(v)) } }
            st["method"]?.jsonPrimitive?.content?.let { v -> runCatching { changeMethod(InstallMethod.valueOf(v)) } }
            st["deleteApk"]?.jsonPrimitive?.booleanOrNull?.let { changeDeleteApk(it) }; st["wifiOnly"]?.jsonPrimitive?.booleanOrNull?.let { changeWifiOnly(it) }
            st["intervalH"]?.jsonPrimitive?.intOrNull?.let { changeInterval(it) }; st["autoCheck"]?.jsonPrimitive?.booleanOrNull?.let { changeAutoCheck(it, ask = false) }
            st["fontScale"]?.jsonPrimitive?.floatOrNull?.let { changeFontScale(it) }; st["haptic"]?.jsonPrimitive?.booleanOrNull?.let { changeHaptic(it) }; st["splash"]?.jsonPrimitive?.booleanOrNull?.let { changeSplash(it) }
            st["lang"]?.jsonPrimitive?.content?.let { v -> runCatching { changeLang(LangPref.valueOf(v)) } }
        }
        o["collections"]?.jsonObject?.forEach { (k, v) -> collections[k] = (collections[k].orEmpty() + v.jsonArray.map { it.jsonPrimitive.content }).distinct() }; saveCols(); true
    }.getOrDefault(false)

    // Steam hesabı (Web API)
    var steamKey by mutableStateOf(prefs.getString("steamKey", "") ?: ""); private set
    var steamWho by mutableStateOf(prefs.getString("steamWho", "").orEmpty().ifBlank { "xUmutKx" }); private set
    var steamId by mutableStateOf(prefs.getString("steamId", "") ?: ""); private set
    fun saveSteam(key: String, who: String, id: String) { steamKey = key; SteamLink.apiKey = key; steamWho = who; steamId = id; prefs.edit().putString("steamKey", key).putString("steamWho", who).putString("steamId", id).apply() }

    /** Optional Steam Web API key: with it every owned game comes from GetOwnedGames even without signing in (profile game details must be public). */
    fun changeSteamKey(k: String) { saveSteam(k.trim(), steamWho, steamId) }
    /** Steam ile giriş (WebView) çerezleri: tam oyun listesi + başarımlar için */
    var steamLoggedIn by mutableStateOf(false); private set
    fun saveSteamCookie(c: String) {
        SteamLink.cookie = c; steamLoggedIn = SteamLink.loggedIn
        prefs.edit().putString("steamCookie", c).apply()
    }
    /** Son yüklenen Steam profili (ekranlar arasında korunur) */
    var steamProfile by mutableStateOf<SteamLink.Profile?>(null)
    var steamLoading by mutableStateOf(false); private set
    var steamAccErr by mutableStateOf<String?>(null)
    fun loadSteamProfile(who: String = steamWho) {
        if (steamLoading) return
        steamLoading = true; steamAccErr = null
        viewModelScope.launch {
            runCatching { SteamLink.load(who.trim(), if (I18n.isTr) "turkish" else "english") }
                .onSuccess { p -> steamProfile = p; saveSteam(steamKey, who.trim(), p.id); steamAvatar = PointShop.animatedAvatar(p.id) ?: p.avatar.ifBlank { null }; prefs.edit().putString("steamAvatar", steamAvatar).apply(); if (p.games.isNotEmpty()) saveOwned(if (p.partial) mergeGames(ownedGames, p.games) else mergeGames(p.games, ownedGames)) }
                .onFailure { steamAccErr = it.message ?: it.javaClass.simpleName }
            steamLoading = false
        }
    }
    /** The Steam account's own picture once signed in: it is the profile picture everywhere (unless one was picked here). */
    var steamAvatar by mutableStateOf(prefs.getString("steamAvatar", null)); private set
    fun steamLogout() { steamAvatar = null; prefs.edit().remove("steamAvatar").apply(); saveSteamCookie(""); android.webkit.CookieManager.getInstance().removeAllCookies(null); steamProfile = null; saveSteam(steamKey, "", ""); saveOwned(emptyList()) }

    /** Sahip olunan Steam oyunları (diskte saklanır) -> kütüphanede "Steam" olarak görünür */
    var ownedGames by mutableStateOf<List<SteamLink.Game>>(emptyList()); private set
    private val ownedFile get() = java.io.File(getApplication<Application>().filesDir, "steam_games.tsv")
    private fun saveOwned(l: List<SteamLink.Game>) {
        ownedGames = l
        runCatching { ownedFile.writeText(l.joinToString("\n") { "${it.appId}\t${it.minutes}\t${it.name.replace('\t', ' ').replace('\n', ' ')}" }) }
        runCatching { PunkWidgets.refresh(getApplication()) }
    }
    private fun loadOwned() = runCatching {
        ownedFile.takeIf { it.exists() }?.readLines()?.mapNotNull { ln -> ln.split('\t', limit = 3).takeIf { it.size == 3 }?.let { SteamLink.Game(it[0].toLong(), it[2], it[1].toIntOrNull() ?: 0) } }.orEmpty()
    }.getOrDefault(emptyList())
    val steamOwned: List<AppItem> by derivedStateOf {
        ownedGames.map { g ->
            steamMap["steam:${g.appId}"]?.copy(extra = (steamMap["steam:${g.appId}"]?.extra.orEmpty()) + ("minutes" to "${g.minutes}"))
                ?: AppItem("steam:${g.appId}", g.name, source = "STEAM", banner = g.capsule, icon = "https://cdn.cloudflare.steamstatic.com/steam/apps/${g.appId}/capsule_231x87.jpg",
                    web = "https://store.steampowered.com/app/${g.appId}/", categories = listOf("Game"), extra = mapOf("minutes" to "${g.minutes}", "header" to g.header))
        }
    }

    // Başarımlar
    val achUnlocked = mutableStateListOf<String>().apply { addAll((prefs.getString("ach", "") ?: "").split(',').filter { it.isNotBlank() }) }
    val achTime = mutableMapOf<String, Long>().apply { (prefs.getString("achT", "") ?: "").split(',').filter { it.contains(':') }.forEach { put(it.substringBefore(':'), it.substringAfter(':').toLongOrNull() ?: 0L) } }
    var achToast by mutableStateOf<Achv?>(null); private set
    fun dismissToast() { achToast = null }
    fun checkAchievements() {
        val new = ACHIEVEMENTS.filter { it.id !in achUnlocked && it.cur(this) >= it.target }
        if (new.isEmpty()) return
        val now = System.currentTimeMillis()
        new.forEach { achUnlocked.add(it.id); achTime[it.id] = now }
        prefs.edit().putString("ach", achUnlocked.joinToString(",")).putString("achT", achTime.entries.joinToString(",") { "${it.key}:${it.value}" }).apply()
        achToast = new.lastOrNull()
    }
    var compactInstalled by mutableStateOf(prefs.getBoolean("compactInst", true)); private set
    fun changeCompactInstalled(v: Boolean) { compactInstalled = v; prefs.edit().putBoolean("compactInst", v).apply() }
    var bgUpdate by mutableStateOf(prefs.getBoolean("bgUpdate", false)); private set
    /** Update disabled apps too (on by default; switched off, they are shown with their update but left alone). */
    var updateDisabled by mutableStateOf(Cfg.updateDisabled(app)); private set
    fun changeUpdateDisabled(v: Boolean) { updateDisabled = v; prefs.edit().putBoolean("updDisabled", v).apply() }
    /** Installed apps that are switched off in Android's settings. */
    val disabledPkgs = androidx.compose.runtime.mutableStateListOf<String>()
    fun isDisabled(a: AppItem) = a.pkg in disabledPkgs || ghReal(a.pkg) in disabledPkgs
    fun changeBgUpdate(v: Boolean) { bgUpdate = v; prefs.edit().putBoolean("bgUpdate", v).apply(); AutoUpdate.apply(getApplication()) }
    var showSystem by mutableStateOf(prefs.getBoolean("showSystem", false)); private set
    fun changeShowSystem(v: Boolean) { showSystem = v; prefs.edit().putBoolean("showSystem", v).apply() }
    var floatDock by mutableStateOf(prefs.getBoolean("floatDock", false)); private set
    fun changeFloatDock(v: Boolean) { floatDock = v; prefs.edit().putBoolean("floatDock", v).apply() }
    var splash by mutableStateOf(prefs.getBoolean("splash", true)); private set
    fun changeSplash(v: Boolean) { splash = v; prefs.edit().putBoolean("splash", v).apply() }

    // Profil özelleştirme
    var cover by mutableStateOf(prefs.getInt("cover", 0)); private set
    var status by mutableStateOf(prefs.getString("status", "") ?: ""); private set
    var photo by mutableStateOf(prefs.getString("photo", null)); private set
    var showcase = mutableStateListOf<String>().apply { addAll((prefs.getString("showcase", "") ?: "").split(',').filter { it.isNotBlank() }) }
    fun saveCustom(cover: Int, status: String, photo: String?, showcase: List<String>) {
        this.cover = cover; this.status = status.take(40); this.photo = photo; this.showcase.clear(); this.showcase.addAll(showcase.take(4))
        prefs.edit().putInt("cover", cover).putString("status", this.status).putString("photo", photo).putString("showcase", this.showcase.joinToString(",")).apply()
    }

    // Veri
    var fdroid by mutableStateOf<List<AppItem>>(emptyList()); private set
    /** Google Play'den gelen (üst listeler, arama sonuçları, kurulu uygulamaların ayrıntıları). */
    private var playMap by mutableStateOf<Map<String, AppItem>>(emptyMap())
    var playTop by mutableStateOf<List<AppItem>>(emptyList()); private set
    var playGames by mutableStateOf<List<AppItem>>(emptyList()); private set
    /** What Google Play shows as new and updated (apps and games), next to the top charts. */
    var playNew by mutableStateOf<List<AppItem>>(emptyList()); private set
    /** The other F-Droid style repositories (IzzyOnDroid, Guardian Project, microG...): their apps next to F-Droid's. */
    var more by mutableStateOf<List<AppItem>>(emptyList()); private set
    var playLoading by mutableStateOf(false); private set
    var playError by mutableStateOf<String?>(null); private set
    /** Tüm uygulamalar: F-Droid + Play (aynı paket varsa F-Droid önde). */
    val apps: List<AppItem> by derivedStateOf {
        // F-Droid first, then the other repositories, then Google Play; a package that is in several shows once
        val seen = HashSet<String>(fdroid.size + more.size + playMap.size)
        fdroid.forEach { seen.add(it.pkg) }
        fdroid + more.filter { seen.add(it.pkg) } + playMap.values.filter { seen.add(it.pkg) }
    }
    var loading by mutableStateOf(false); private set
    var progress by mutableStateOf(0f); private set
    var error by mutableStateOf<String?>(null); private set
    /** The last message that is good news: it is not shown in the colour of an error. */
    var good by mutableStateOf<String?>(null); private set
    fun dismissError() { error = null }

    /** pkg -> indirme ilerlemesi (0..1); -1 = kuruluyor */
    val busy = mutableStateMapOf<String, Float>()
    val installed = mutableStateMapOf<String, Long>()
    private val installedVersionNames = mutableStateMapOf<String, String>()
    /** Read with the installed list (on a background thread), so screens never ask the package manager themselves: while an install runs
     *  the package manager is locked, and a call from the UI thread waits for it (the store froze and Android showed "not responding"). */
    class InstMeta(val system: Boolean, val game: Boolean, val lastUpdate: Long)
    var installedMeta by mutableStateOf<Map<String, InstMeta>>(emptyMap()); private set
    private var installedRefreshPending = false
    val dl = DownloadQueue(this)
    var localApps by mutableStateOf<List<AppItem>>(emptyList()); private set
    private var localJob: kotlinx.coroutines.Job? = null
    private var installedRefreshJob: kotlinx.coroutines.Job? = null
    private var catalogRefreshJob: kotlinx.coroutines.Job? = null
    private var installedSnapshotAt = 0L
    private var lastForegroundRefresh = 0L

    init {
        PlayRepo.customDispenser = dispenser
        // the root method: Google Play links are handed to Punk Store once (again after an update, which may reset the link choice)
        if (method == InstallMethod.ROOT && prefs.getInt("playLinksV", 0) != com.umutk.pulse.BuildConfig.VERSION_CODE) viewModelScope.launch(Dispatchers.IO) { if (Installer.hasRoot()) { Installer.claimPlayLinks(app); prefs.edit().putInt("playLinksV", com.umutk.pulse.BuildConfig.VERSION_CODE).apply() } }
        // a signed-in Google account is brought up in the background at start, so the first Play list does not wait for the sign-in
        viewModelScope.launch(Dispatchers.IO) { if (PlayRepo.googleEmail(app) != null) runCatching { PlayRepo.session(app) } }
        Steam.pal = palFor(design); Steam.material = !design.steam; Steam.amoled = amoled
        I18n.pref = runCatching { LangPref.valueOf(prefs.getString("lang", "EN")!!) }.getOrDefault(LangPref.EN)
        // the big catalogue cache is read off the main thread so the first screen shows at once
        viewModelScope.launch {
            withContext(Dispatchers.IO) { FdroidRepo.cached(app) }?.let { fdroid = it }
            if (fdroid.isEmpty() || FdroidRepo.cacheAgeMs(app) > 24 * 3600_000L) refresh()
        }
        loadExtra()
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { GitHubRepo.saved() }
            saved.forEach(::putGithubItem)
        }
        loadMore()
        refreshInstalled()
        loadPlay()
        loadSteamStore()
        lastForegroundRefresh = System.currentTimeMillis()
        viewModelScope.launch { kotlinx.coroutines.delay(8000); loadAwesome() }   // the awesome lists, once the first screen is up
        dl.restore()
        SteamLink.cookie = prefs.getString("steamCookie", "") ?: ""; steamLoggedIn = SteamLink.loggedIn
        SteamLink.apiKey = steamKey
        ownedGames = loadOwned()
        run { val today = System.currentTimeMillis() / 86400000L; val last = prefs.getLong("lastDay", 0L); var st = prefs.getInt("streak", 0)
            if (today != last) { st = if (today == last + 1) st + 1 else 1; prefs.edit().putLong("lastDay", today).putInt("streak", st).apply() }; streak = st }
    }

    /** The other repositories: the saved copy at once, a fresh download when it is older than a day; one failing repository does not stop the rest. */
    private fun loadMore() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val got = ArrayList<AppItem>()
            for (r in EXTRA_REPOS) {
                val saved = withContext(Dispatchers.IO) { FdroidRepo.cached(ctx, r) }
                val fresh = if (saved == null || FdroidRepo.cacheAgeMs(ctx, r) > 24 * 3600_000L) runCatching { FdroidRepo.refresh(ctx, r) { } }.getOrNull() else null
                // each entry knows its repository, so an app page can list IzzyOnDroid, microG ... as sources of their own
                got += (fresh ?: saved ?: emptyList()).map { it.copy(extra = it.extra + ("repo" to r.name)) }
                more = got.toList()
            }
        }
    }

    private var awesomeStarted = false
    /** The awesome lists (root tools, Shizuku apps, FOSS apps...) join the GitHub entries; read in the background a few seconds after start. */
    fun loadAwesome() {
        if (awesomeStarted) return
        awesomeStarted = true
        viewModelScope.launch {
            val items = runCatching { AwesomeRepo.all(getApplication()) }.getOrDefault(emptyList())
            // curated entries and my own apps (real release info) win over a bare list entry. Thousands of entries: worked out on a
            // background thread with one look-up table and added in one go (one by one on the UI thread it froze the store for 10+ s)
            val have = ghMap.toMap()
            val add = withContext(Dispatchers.Default) {
                val taken = HashSet<String>()
                have.values.forEach { e -> taken += e.source + "|" + (e.extra["repo"] ?: forgeOf(e.web)?.second ?: e.pkg) }
                val out = LinkedHashMap<String, AppItem>()
                items.forEach { item ->
                    val key = githubItemKey(item)
                    val repoKey = item.source + "|" + (item.extra["repo"] ?: forgeOf(item.web)?.second ?: item.pkg)
                    if (key !in have && taken.add(repoKey)) out[key] = item
                }
                out
            }
            ghMap.putAll(add)
        }
    }

    fun refresh() {
        if (catalogRefreshJob?.isActive == true) return
        loading = true; error = null; progress = 0f
        catalogRefreshJob = viewModelScope.launch {
            try {
                fdroid = FdroidRepo.refresh(getApplication()) { progress = it }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: java.io.IOException) {
                // offline or the connection dropped: the saved catalog stays, the next return to the app tries again
                error = t("F-Droid kataloğu yenilenemedi (bağlantı yok/koptu); kayıtlı liste kullanılıyor", "Could not refresh the F-Droid catalog (no or dropped connection); using the saved list")
            } catch (e: Exception) {
                error = e.message ?: t("Bilinmeyen hata", "Unknown error")
                CrashLog.record(getApplication(), "F-Droid catalog refresh", e)
            } finally {
                loading = false
                refreshInstalled()
            }
        }
    }

    /** Açılış animasyonu görselleri: arka planda indirilip önbelleğe alınır; yalnızca gerçekten inenler kaydedilir. */
    val splashUrls: List<String> get() = (prefs.getString("splashUrls", "") ?: "").split("\n").filter { it.startsWith("http") }
    private var splashPrepared = false
    fun prepareSplash() {
        if (splashPrepared || apps.size < 100) return
        splashPrepared = true
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val pool = (apps.mapNotNull { it.cover ?: it.icon } + steamMap.values.mapNotNull { it.banner.ifBlank { null } }).filter { it.startsWith("http") }.distinct().shuffled().take(120)
            val ok = java.util.Collections.synchronizedList(mutableListOf<String>())
            pool.chunked(12).forEach { ch -> ch.map { u -> async(kotlinx.coroutines.Dispatchers.IO) {
                val r = ctx.imageLoader.execute(coil.request.ImageRequest.Builder(ctx).data(u).size(256).build())
                if (r is coil.request.SuccessResult) ok.add(u) } }.forEach { runCatching { it.await() } } }
            if (ok.size >= 40) prefs.edit().putString("splashUrls", ok.joinToString("\n")).apply()
        }
    }

    private fun addPlay(l: List<AppItem>) { playMap = playMap + l.associateBy { it.pkg }; saveExtra() }

    private suspend fun installedPlayCandidates(ctx: Context, excluded: Set<String>): List<String> = withContext(Dispatchers.IO) {
        val pm = ctx.packageManager
        val flags = android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES or
            android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS
        pm.getInstalledApplications(flags).asSequence()
            .filter { app ->
                app.flags and android.content.pm.ApplicationInfo.FLAG_INSTALLED != 0 &&
                    app.packageName != ctx.packageName && app.packageName !in excluded &&
                    (app.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 ||
                        !app.enabled || pm.getLaunchIntentForPackage(app.packageName) != null)
            }
            .map { it.packageName }
            .toList()
    }

    /** Play + Steam'den gelen sonuçlar yenilemede kaybolmasın: diske yaz, açılışta geri yükle. */
    private val extraFile get() = java.io.File(getApplication<Application>().filesDir, "extra-cache.json")
    private var saveJob: kotlinx.coroutines.Job? = null
    private fun saveExtra() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            kotlinx.coroutines.delay(1500)
            runCatching { extraFile.writeText(json.encodeToString(kotlinx.serialization.builtins.ListSerializer(AppItem.serializer()), (playMap.values + steamMap.values).take(8000).map { it.copy(description = it.description.take(600)) })) }
        }
    }
    private fun loadExtra() = runCatching {
        val l = json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(AppItem.serializer()), extraFile.readText())
        l.filter { it.source == "STEAM" }.forEach { steamMap[it.pkg] = it }
        playMap = l.filter { it.source != "STEAM" && it.source != "GITHUB" && it.source != "GITLAB" && it.source != "CODEBERG" }.associateBy { it.pkg }
    }

    /** Google Play üst listeleri + kurulu uygulamaların güncelleme denetimi. */
    fun loadPlay() {
        if (playLoading) return
        playLoading = true; playError = null
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            runCatching {
                val top = PlayRepo.chart(ctx, false); playTop = top; addPlay(top)
                val g = PlayRepo.chart(ctx, true); playGames = g; addPlay(g)
                runCatching { val n = (PlayRepo.fresh(ctx, false) + PlayRepo.fresh(ctx, true)).distinctBy { it.pkg }; if (n.isNotEmpty()) { playNew = n; addPlay(n) } }
                // daha fazla uygulama: diğer listeler (çok satan ücretli, trend, en çok kazanan)
                for (games in listOf(false, true)) for (ch in listOf(com.aurora.gplayapi.helpers.contracts.TopChartsContract.Chart.TOP_GROSSING, com.aurora.gplayapi.helpers.contracts.TopChartsContract.Chart.MOVERS_SHAKERS, com.aurora.gplayapi.helpers.contracts.TopChartsContract.Chart.TOP_SELLING_PAID))
                    runCatching { addPlay(PlayRepo.chart(ctx, games, ch)) }
                val known = (fdroid + more).mapTo(HashSet()) { it.pkg }
                val mine = installedPlayCandidates(ctx, known)
                mine.chunked(40).forEach { addPlay(PlayRepo.details(ctx, it)) }
            }.onFailure { playError = "Google Play: " + (it.message ?: t("Bilinmeyen hata", "Unknown error")) }
            playLoading = false
        }
    }

    /** Google Play'de arama (F-Droid araması yerelde yapılır). */
    suspend fun searchPlay(q: String): List<AppItem> = kotlinx.coroutines.coroutineScope {
        // a Play link or a package name is that app
        val named = Regex("(?:id=)?\\b([a-z][a-z0-9_]*(?:\\.[A-Za-z0-9_]+){2,})").find(q.trim())?.groupValues?.get(1)
        // the app's own search and Play's web search side by side (the phone's country too): each finds apps the other misses
        val lang = java.util.Locale.getDefault().language.ifBlank { "en" }
        val country = java.util.Locale.getDefault().country.ifBlank { "US" }
        val api = async { runCatching { PlayRepo.search(getApplication(), q) }.getOrElse { playError = "Google Play: " + (it.message ?: ""); emptyList() } }
        val web = async { runCatching { PlayRepo.webSearchPkgs(q) }.getOrDefault(emptyList()) }
        val local = async { runCatching { PlayRepo.webSearchPkgs(q, lang, country) }.getOrDefault(emptyList()) }
        val found = api.await()
        val hit = found.any { Rank.score(it, q) >= 400 }
        val pk = (listOfNotNull(named) + local.await() + web.await() + if (hit) emptyList() else Rank.guesses(q)).distinct().filter { p -> found.none { it.pkg == p } }
        val items: List<AppItem> = if (pk.isEmpty()) emptyList() else {
            val got = runCatching { PlayRepo.details(getApplication(), pk) }.getOrDefault(emptyList())
            val order = pk.withIndex().associate { it.value to it.index }
            (if (got.isNotEmpty()) got else pk.take(12).map { g -> async { runCatching { PlayRepo.detail(getApplication(), g) }.getOrNull() } }.mapNotNull { it.await() }).sortedBy { order[it.pkg] ?: 99 }
        }
        (if (hit) found + items else items + found).distinctBy { it.pkg }.also { addPlay(it) }
    }

    fun refreshInstalled() {
        if (installedRefreshJob?.isActive == true) {
            installedRefreshPending = true
            return
        }
        installedRefreshPending = false
        installedRefreshJob = viewModelScope.launch {
            try {
                do {
                    installedRefreshPending = false
                    val now = withContext(Dispatchers.IO) {
                        getApplication<Application>().packageManager.getInstalledPackages(
                            android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES or
                                android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS
                        ).filter {
                            it.appInfo.flags and android.content.pm.ApplicationInfo.FLAG_INSTALLED != 0
                        }
                    }
                    val codes = now.associate { it.packageName to it.longVersionCode }
                    val names = now.associate { it.packageName to it.versionName.orEmpty() }
                    installed.keys.retainAll(codes.keys)
                    installed.putAll(codes)
                    installedVersionNames.keys.retainAll(names.keys)
                    installedVersionNames.putAll(names)
                    installedMeta = now.associate { pi ->
                        val ai = pi.applicationInfo
                        pi.packageName to InstMeta(
                            system = ai != null && (ai.flags and (android.content.pm.ApplicationInfo.FLAG_SYSTEM or android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0 ||
                                listOf("/system", "/product", "/vendor", "/system_ext", "/apex", "/odm").any { ai.sourceDir.orEmpty().startsWith(it) }),
                            game = ai?.category == android.content.pm.ApplicationInfo.CATEGORY_GAME,
                            lastUpdate = pi.lastUpdateTime,
                        )
                    }
                    val off = now.filter { !it.appInfo.enabled }.map { it.packageName }
                    if (off.toSet() != disabledPkgs.toSet()) { disabledPkgs.clear(); disabledPkgs.addAll(off) }
                    installedSnapshotAt = System.currentTimeMillis()
                    loadLocal()
                } while (installedRefreshPending)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: t("Kurulu uygulamalar yenilenemedi", "Could not refresh installed apps")
            }
        }
    }

    /** Katalogda olmayan, kullanıcının kurduğu (sistem dışı, açılabilir) uygulamalar: kütüphanede "Cihaz" kaynağıyla. */
    private fun loadLocal() {
        localJob?.cancel()
        localJob = viewModelScope.launch {
            localApps = withContext(Dispatchers.IO) {
                val pm = getApplication<Application>().packageManager
                runCatching {
                    pm.getInstalledApplications(
                        android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES or
                            android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS
                    ).filter { ai ->
                        ai.flags and android.content.pm.ApplicationInfo.FLAG_INSTALLED != 0 &&
                            ai.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 &&
                            ai.packageName != getApplication<Application>().packageName &&
                            pm.getLaunchIntentForPackage(ai.packageName) != null
                    }
                        .map { ai -> AppItem(ai.packageName, pm.getApplicationLabel(ai).toString(), source = "LOCAL", versionCode = installed[ai.packageName] ?: 0,
                            updated = runCatching { pm.getPackageInfo(ai.packageName, 0).lastUpdateTime }.getOrDefault(0L), apkSize = runCatching { java.io.File(ai.sourceDir).length() }.getOrDefault(0L)) }
                        .sortedBy { it.name.lowercase() }
                }.getOrDefault(emptyList())
            }
        }
    }

    fun ghReal(pkg: String): String = if (isForgePkg(pkg)) prefs.getString("ghreal_$pkg", null) ?: (if (pkg.startsWith("gh:")) GitHubRepo.knownReal(pkg.removePrefix("gh:")) else null) ?: pkg else pkg
    fun setGhReal(pkg: String, real: String) { prefs.edit().putString("ghreal_$pkg", real).apply() }
    fun isInstalled(a: AppItem) = installed.containsKey(a.pkg) || installed.containsKey(ghReal(a.pkg))
    fun hasUpdate(a: AppItem): Boolean {
        if (a.pkg in ignored || ghReal(a.pkg) in ignored) return false
        if (!updateDisabled && isDisabled(a)) return false
        // only the installed list read in the background: never the package manager from here (this runs for every row on screen)
        val current = installed[a.pkg]?.let { it to installedVersionNames[a.pkg].orEmpty() }
        val namedUpdate = current?.let { (code, installedName) ->
            hasCatalogUpdate(code, installedName, a.versionCode, a.versionName)
        } == true
        return namedUpdate || ghUpdate(a) || siteUpdate(a)
    }
    /** An app found on an APK site by its package name (no version code there): newer when its version name is. */
    private fun siteUpdate(a: AppItem): Boolean {
        if (!Mirrors.isMirror(a.source) || a.versionCode > 0 || a.versionName.isBlank() || !installed.containsKey(a.pkg)) return false
        // Aptoide switched off: what it found before is no update any more
        if (a.source == "APTOIDE" && !Mirrors.on("APTOIDE")) return false
        val mine = installedVersionNames[a.pkg].orEmpty()
        // the same version written another way ("1.2.3" and "1.2.3 (456)", "v1.2.3-release") is no update
        val norm = { v: String -> Regex("""\d+(?:\.\d+)*""").find(v.trimStart('v', 'V'))?.value.orEmpty().trimEnd('0', '.') }
        if (mine.isNotBlank() && norm(mine) == norm(a.versionName)) return false
        return runCatching { Updater.isNewer(a.versionName, mine) }.getOrDefault(false)
    }

    /**
     * Installed apps that no list knows (a phone maker's own apps, such as Samsung's without the Galaxy Store, and apps put on by hand):
     * looked up by their package name on Aptoide, APKCombo and APKMirror, so they get updates too. Once every 12 hours (or when asked).
     */
    var orphanMap by mutableStateOf(loadOrphans()); private set
    private fun loadOrphans(): Map<String, AppItem> = runCatching {
        json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(AppItem.serializer()), prefs.getString("orphans", null) ?: return@runCatching emptyMap()).associateBy { it.pkg }
    }.getOrDefault(emptyMap())
    private suspend fun checkOrphans(ctx: Context, force: Boolean) {
        if (!force && System.currentTimeMillis() - prefs.getLong("orphans_at", 0L) < 12 * 3600_000L) return
        val known = HashSet<String>().apply { apps.forEach { add(it.pkg) }; ghMap.values.forEach { add(ghReal(it.pkg)) } }
        val pm = ctx.packageManager
        val list = installedPlayCandidates(ctx, known).filter { it !in ignored }.take(150)
        val gate = kotlinx.coroutines.sync.Semaphore(4)
        val found = kotlinx.coroutines.coroutineScope {
            list.map { p ->
                async(Dispatchers.IO) {
                    gate.acquire()
                    try {
                        kotlinx.coroutines.withTimeoutOrNull(30_000L) {
                            val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString() }.getOrDefault("")
                            runCatching { AptoideRepo.byPackage(p) }.getOrNull()?.takeIf { it.pkg == p && it.apkUrl.isNotBlank() }
                                ?: (if (Mirrors.on("APKCOMBO")) Mirrors.search("APKCOMBO", p).firstOrNull { it.pkg == p } else null)
                                ?: if (label.length > 1 && Mirrors.on("APKMIRROR")) Mirrors.search("APKMIRROR", p).firstOrNull { sameApp(it.name, label) }?.copy(pkg = p) else null
                        }
                    } finally { gate.release() }
                }
            }.awaitAll().filterNotNull()
        }
        orphanMap = found.associateBy { it.pkg }
        prefs.edit().putLong("orphans_at", System.currentTimeMillis())
            .putString("orphans", json.encodeToString(kotlinx.serialization.builtins.ListSerializer(AppItem.serializer()), found.map { it.copy(description = "") })).apply()
    }
    private fun sameApp(site: String, label: String): Boolean {
        val a = site.lowercase().trim(); val b = label.lowercase().trim()
        return a == b || a.startsWith("$b ") || b.startsWith("$a ") || a.removePrefix("samsung ") == b.removePrefix("samsung ")
    }
    /** A GitHub app (mine included: Pulse) that is installed and whose latest release tag is newer than the installed version name. Punk Store itself is handled by selfUpdate. */
    private fun ghUpdate(a: AppItem): Boolean {
        if (a.source != "GITHUB" && a.source != "GITLAB" && a.source != "CODEBERG" && a.source != "OBTAINIUM") return false
        val real = ghReal(a.pkg)
        if (isForgePkg(real) || real == getApplication<Application>().packageName || !installed.containsKey(real)) return false
        return runCatching { Updater.isNewer(a.versionName, installedVersionNames[real].orEmpty()) }.getOrDefault(false)
    }
    fun byPkg(pkg: String) = apps.firstOrNull { it.pkg == pkg } ?: steamMap[pkg] ?: ghMap.values.firstOrNull { it.pkg == pkg } ?: aptoideMap[pkg] ?: foundMap[pkg] ?: orphanMap[pkg]

    /**
     * The pictures of an app page that its own list gave none (or few) of: taken from the same app's Google Play page, else its Aptoide
     * page, so every app and game page has screenshots, a banner and a description.
     */
    val mediaMap = mutableStateMapOf<String, AppItem>()
    private val mediaTried = HashSet<String>()
    fun withMedia(a: AppItem): AppItem {
        val m = mediaMap[a.pkg] ?: return a
        return a.copy(
            screenshots = if (a.screenshots.size >= 3) a.screenshots else (a.screenshots + m.screenshots).distinct().take(15),
            banner = a.banner.ifBlank { m.banner }, description = a.description.ifBlank { m.description }, icon = a.icon ?: m.icon,
            rating = if (a.rating > 0f) a.rating else m.rating, developer = a.developer.ifBlank { m.developer }, installs = a.installs.ifBlank { m.installs },
        )
    }
    suspend fun loadMedia(a: AppItem) {
        if (a.source == "STEAM" || a.screenshots.size >= 3 || !mediaTried.add(a.pkg)) return
        val real = ghReal(a.pkg).takeIf { !it.contains(':') && it.contains('.') } ?: return
        val ctx = getApplication<Application>()
        fun AppItem?.ok() = this?.takeIf { it.screenshots.isNotEmpty() }
        val m = playMap[real].ok()
            ?: runCatching { PlayRepo.detail(ctx, real) }.getOrNull().ok()
            ?: runCatching { AptoideRepo.byPackage(real) }.getOrNull().ok()
            ?: return
        mediaMap[a.pkg] = m
    }

    /** Apps found by a search on the APK sites and on GitHub (not part of any list): kept so their page can open. */
    var foundMap by mutableStateOf<Map<String, AppItem>>(emptyMap()); private set
    private fun keepFound(l: List<AppItem>) { if (l.isNotEmpty()) foundMap = foundMap + l.filter { it.pkg !in foundMap || foundMap[it.pkg]?.source == it.source }.associateBy { it.pkg } }
    suspend fun searchMirrors(q: String): List<AppItem> = runCatching { Mirrors.searchAll(q) }.getOrDefault(emptyList()).also(::keepFound)

    /**
     * GitHub as Obtainium uses it: an address or "owner/repo" typed into the search opens that project as an app (its newest release with an
     * APK, or the project page when it has none); any other search also asks GitHub for Android projects with that name.
     */
    suspend fun searchGithub(q: String): List<AppItem> = withContext(Dispatchers.IO) {
        val k = q.trim()
        val entry = sourceEntry(k)
        val direct = if (entry != null && (k.contains("://") || k.contains('/'))) listOfNotNull(runCatching { GitHubRepo.itemAny(entry, t("Arama", "Search")) }.getOrNull()
            ?: forgeOf(k.let { if (it.contains("://")) it else "https://github.com/$it" })?.let { (f, full) -> AppItem(f.prefix + full, full.substringAfterLast('/'), summary = "${f.label} · $full", source = f.source, web = "https://${f.host}/$full", developer = full.substringBefore('/'), icon = if (f == Forge.GITHUB) "https://github.com/${full.substringBefore('/')}.png?size=128" else null) })
            else emptyList()
        if (direct.isNotEmpty() || k.length < 3) return@withContext direct.also(::keepFound)
        runCatching {
            val u = "https://api.github.com/search/repositories?per_page=12&sort=stars&q=" + java.net.URLEncoder.encode("$k android in:name,description,topics fork:false archived:false", "UTF-8")
            http.newCall(okhttp3.Request.Builder().url(u).header("Accept", "application/vnd.github+json").build()).execute().use { r ->
                if (!r.isSuccessful) return@use emptyList()
                val items = json.parseToJsonElement(r.body!!.string()).jsonObject["items"]?.jsonArray.orEmpty()
                items.map { it.jsonObject }.mapNotNull { o ->
                    val full = o["full_name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    val pkg = "gh:$full"
                    ghMap.values.firstOrNull { it.pkg == pkg } ?: AppItem(pkg, GitHubRepo.displayName(full, o["name"]?.jsonPrimitive?.contentOrNull.orEmpty()),
                        summary = o["description"]?.jsonPrimitive?.contentOrNull.orEmpty(), icon = "https://github.com/${full.substringBefore('/')}.png?size=128",
                        source = "GITHUB", web = "https://github.com/$full", developer = full.substringBefore('/'), tags = listOf("GitHub"),
                        rating = 0f, installs = (o["stargazers_count"]?.jsonPrimitive?.longOrNull ?: 0L).let { if (it > 0) "★ $it" else "" })
                }
            }
        }.getOrDefault(emptyList()).also(::keepFound)
    }

    /** The name a source is shown with: an F-Droid repository by its own name (IzzyOnDroid, microG ...). */
    fun sourceLabel(a: AppItem) = a.extra["repo"]?.takeIf { a.source == "FDROID" } ?: sourceName(a.source)

    /**
     * The versions [a]'s source offers, newest first, each an item of its own: F-Droid and IzzyOnDroid from their package API, GitHub /
     * GitLab / Codeberg releases with an APK, and the APK sites' own lists. Empty when only the current one can be had (Play, Aptoide).
     */
    suspend fun versionsOf(a: AppItem): List<AppItem> = withContext(Dispatchers.IO) {
        runCatching {
            when {
                a.source == "FDROID" -> {
                    val (api, repo) = when (a.extra["repo"]) {
                        null, "F-Droid" -> "https://f-droid.org/api/v1/packages/" to FDROID
                        "IzzyOnDroid" -> "https://apt.izzysoft.de/fdroid/api/v1/packages/" to "https://apt.izzysoft.de/fdroid/repo"
                        else -> return@runCatching emptyList()
                    }
                    val txt = http.newCall(okhttp3.Request.Builder().url(api + a.pkg).build()).execute().use { if (it.isSuccessful) it.body!!.string() else "" }
                    val l = runCatching { json.parseToJsonElement(txt).jsonObject["packages"]?.jsonArray.orEmpty() }.getOrDefault(emptyList())
                    l.mapNotNull { v ->
                        val o = v.jsonObject
                        val code = o["versionCode"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: return@mapNotNull null
                        val name = o["versionName"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        if (code == a.versionCode) a else a.copy(versionName = name, versionCode = code, apkUrl = "$repo/${a.pkg}_$code.apk", apkSha256 = "", apkSize = 0)
                    }
                }
                a.source in setOf("GITHUB", "GITLAB", "CODEBERG", "OBTAINIUM") -> {
                    val (forge, full) = forgeOf(a.web) ?: forgeOfPkg(a.pkg) ?: return@runCatching emptyList()
                    ForgeRepo.load(forge, full)?.releases.orEmpty().mapNotNull { r -> releaseApkAsset(r)?.let { releaseItem(a, r, it) } }
                }
                Mirrors.isMirror(a.source) -> Mirrors.versions(a)
                else -> emptyList()
            }
        }.getOrDefault(emptyList()).take(60)
    }

    /** The group of a source in the filters (GitHub, GitLab and Codeberg are one). */
    fun srcKey(s: String) = if (s == "GITLAB" || s == "CODEBERG") "GITHUB" else if (Mirrors.isMirror(s)) "SITES" else s

    /** Aptoide's apps found by the searches, by package name. */
    var aptoideMap by mutableStateOf<Map<String, AppItem>>(emptyMap()); private set
    suspend fun searchAptoide(q: String): List<AppItem> = runCatching { AptoideRepo.search(q) }.getOrDefault(emptyList()).also { l -> if (l.isNotEmpty()) aptoideMap = aptoideMap + l.associateBy { it.pkg } }

    /** Every known direct-APK result for this package, then exact package lookups on Play and Aptoide. */
    suspend fun sourcesOf(pkg: String, part: (List<AppItem>) -> Unit = {}): List<AppItem> = kotlinx.coroutines.coroutineScope {
        ensureGithubSourcesLoaded()
        val ctx = getApplication<Application>()
        // a GitHub / web entry whose APK was already read knows its real package: the stores are asked for that one
        val real = ghReal(pkg).takeIf { !isForgePkg(it) && !it.startsWith("steam:") }
        val key = real ?: pkg
        val self = byPkg(pkg)
        val known = (fdroid.filter { it.pkg == key } + more.filter { it.pkg == key } + listOfNotNull(playMap[key], aptoideMap[key], foundMap[pkg]) +
            ghMap.values.filter { it.pkg == pkg || it.pkg == key || ghReal(it.pkg) == key })
        val storeable = real != null && !key.startsWith("steam:")
        // each source is handed to [part] (on the caller's thread) as soon as it is found, so the page fills in while the slow ones answer
        fun give(l: List<AppItem>) { if (l.isNotEmpty()) launch { part(l) } }
        give(known)
        val play = if (storeable && known.none { it.source == "PLAY" }) async { runCatching { PlayRepo.detail(ctx, key) }.getOrNull()?.also { give(listOf(it)) } } else null
        val apt = if (storeable && known.none { it.source == "APTOIDE" }) async { runCatching { AptoideRepo.byPackage(key) }.getOrNull()?.also { aptoideMap = aptoideMap + (it.pkg to it); give(listOf(it)) } } else null
        // the APK sites: APKCombo by package name, the others by the app's name
        val name = (self ?: known.firstOrNull())?.name.orEmpty()
        val sites = if (name.isNotBlank() && !pkg.startsWith("steam:")) async { runCatching { Mirrors.findFor(name, real) { l -> keepFound(l); give(l) } }.getOrDefault(emptyList()).also(::keepFound) } else null
        (known + listOfNotNull(play?.await(), apt?.await()) + sites?.await().orEmpty())
            .filter { it.hasDownloadableApk }
            .distinctBy { "${it.source}:${it.extra["repo"].orEmpty()}:${it.apkUrl.ifBlank { it.extra["ref"] ?: it.pkg }}" }
    }
    /** Bilinen her kaynaktan (katalog, kayıtlı, cihaz) */
    /** A list of apps from a QR code or link (punkstore://list): the UI offers to install the missing ones. */
    var linkList by mutableStateOf<List<String>?>(null)
    /** The widget's "Update all" was pressed: every waiting update is queued once the check is done. */
    var updateAllReq by mutableStateOf(false)

    // 1.01: download settings, night updates, sale alarm
    var dlParallel by mutableStateOf(DlLimit.parallel(app)); private set
    var dlLimitKB by mutableStateOf(DlLimit.kbps(app)); private set
    fun changeDlParallel(n: Int) { dlParallel = n; prefs.edit().putInt("dlParallel", n).apply() }
    fun changeDlLimit(kb: Int) { dlLimitKB = kb; prefs.edit().putInt("dlLimitKB", kb).apply(); DlLimit.load(getApplication()) }
    var nightOnly by mutableStateOf(NightUpdate.on(app)); private set
    fun changeNightOnly(v: Boolean) { nightOnly = v; prefs.edit().putBoolean("nightOnly", v).apply(); AutoUpdate.apply(getApplication()) }
    var priceAlarm by mutableStateOf(PriceAlarm.on(app)); private set
    fun changePriceAlarm(v: Boolean) { priceAlarm = v; prefs.edit().putBoolean("priceAlarm", v).apply(); AutoUpdate.apply(getApplication()); if (v) NotifPerm.askFromSwitch() }

    /** The release notes of [a]'s new version: its own, else Google Play's, else Aptoide's. */
    suspend fun whatsNew(a: AppItem): String {
        a.extra["whatsNew"]?.takeIf { it.isNotBlank() }?.let { return it }
        val ctx = getApplication<Application>()
        val real = ghReal(a.pkg)
        if (isForgePkg(a.pkg) || a.source in setOf("GITHUB", "GITLAB", "CODEBERG", "OBTAINIUM")) return a.description.substringAfter("\n\n", "").trim()
        kotlinx.coroutines.withTimeoutOrNull(8_000L) { runCatching { PlayRepo.detail(ctx, real) }.getOrNull() }?.extra?.get("whatsNew")?.takeIf { it.isNotBlank() }?.let { return it }
        return runCatching { AptoideRepo.byPackage(real) }.getOrNull()?.extra?.get("whatsNew").orEmpty()
    }

    /** Installs the apps of an imported list that are not on the phone (found on Play, else Aptoide). */
    fun installList(pkgs: List<String>, ctx: Context) {
        viewModelScope.launch {
            var n = 0
            pkgs.filter { !installed.containsKey(it) }.forEach { p ->
                val k = runCatching { openByPackage(p) }.getOrNull() ?: return@forEach
                anyPkg(k)?.let { getOrUpdate(it, ctx); n++ }
            }
            report(t("$n uygulama kuyruğa alındı", "$n apps queued"))
        }
    }

    /** A package a Google Play link asked to open; the UI opens it and clears it. */
    var linkPkg by mutableStateOf<String?>(null)
    fun anyPkg(pkg: String) = byPkg(pkg) ?: resolve(pkg) ?: localApps.firstOrNull { it.pkg == pkg } ?: steamOwned.firstOrNull { it.pkg == pkg }

    /** İndir + kur: kuyruğa alır (devam ettirme, yeniden deneme, doğrulama Downloads.kt'de). */
    fun getOrUpdate(a: AppItem, ctx: Context) {
        dl[a.pkg]?.let { if (it.active) return; if (it.state == DlState.PAUSED || it.state == DlState.FAILED) { dl.resume(a.pkg); return } }
        if (Cfg.wifiOnly(ctx) && !Cfg.wifiOk(ctx)) { error = t("Yalnızca Wi-Fi'de indirme açık", "Wi-Fi only downloads is on"); return }
        if (method != InstallMethod.ROOT && !Installer.canInstall(ctx)) { Installer.askPermission(ctx); return }
        remember(a)
        dl.enqueue(a)
    }
    /** The APK itself (several as a .apks zip) goes to the Downloads folder; nothing is installed. */
    fun saveApk(a: AppItem, ctx: Context) {
        dl[a.pkg]?.let { if (it.active) return }
        if (Cfg.wifiOnly(ctx) && !Cfg.wifiOk(ctx)) { error = t("Yalnızca Wi-Fi'de indirme açık", "Wi-Fi only downloads is on"); return }
        remember(a)
        dl.enqueue(a, save = true)
    }
    fun report(msg: String) { error = msg }
    fun tell(msg: String) { good = msg; error = msg }
    /** Kurulum bitti: kütüphaneye ekle (Steam gibi), geçmiş, istatistik. */
    fun onInstalled(a: AppItem) {
        noteGet(); noteHistory(a)
        prefs.edit().putString("installed_source_${ghReal(a.pkg)}", a.source).apply()
        if (a.pkg !in libAdded) { libAdded.add(0, a.pkg); prefs.edit().putString("lib", libAdded.joinToString(",")).apply() }
        refreshInstalled()
    }

    // Keşif listeleri
    fun open(ctx: Context, pkg: String) { noteLaunch(pkg); Installer.open(ctx, ghReal(pkg)) }
    /** İstek listesine / kurulu uygulamalara göre kategori önerisi */
    val recommended: List<AppItem> get() {
        val favCats = (wishApps + apps.filter { isInstalled(it) }).flatMap { it.categories }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(3).map { it.key }
        return apps.filter { a -> !isInstalled(a) && a.pkg !in wishlist && a.categories.any { it in favCats } }.sortedByDescending { it.updated }.take(20)
    }
    val newest get() = apps.sortedByDescending { it.added }
    val recentlyUpdated get() = apps.sortedByDescending { it.updated }
    val categories get() = apps.flatMap { it.categories }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
    /**
     * The well-known app a query names ("steam" is the Steam app, not a game on the Steam store): found at once by its package name, from
     * what the store already knows, else Google Play, else Aptoide, so it is shown first even when Play's search is slow or down.
     */
    suspend fun pinned(q: String): AppItem? {
        val pkg = Rank.alias(q) ?: return null
        byPkg(pkg)?.let { return it }
        val ctx = getApplication<Application>()
        return kotlinx.coroutines.withTimeoutOrNull(5_000L) { runCatching { PlayRepo.detail(ctx, pkg) }.getOrNull() }?.also { p -> addPlay(listOf(p)) }
            ?: runCatching { AptoideRepo.byPackage(pkg) }.getOrNull()?.also { a -> aptoideMap = aptoideMap + (a.pkg to a) }
    }
    /** [q] with its misspelt words put right ("stram" -> "steam"), or [q] itself. */
    fun fixQuery(q: String): String = Fuzzy.fix(q, apps.size + localApps.size + steamMap.size) {
        apps.map { it.name } + localApps.map { it.name } + steamMap.values.map { it.name } + ghMap.values.map { it.name }
    }
    fun search(q: String) = q.trim().lowercase().let { s ->
        if (s.isEmpty()) emptyList() else run {
            val known = apps.mapTo(HashSet()) { it.pkg }
            apps + ghMap.values.filter { it.pkg !in known }.distinctBy { it.pkg } + localApps.filter { it.pkg !in known }
        }.filter { it.name.lowercase().contains(s) || it.pkg.contains(s) || it.summary.lowercase().contains(s) }
            .distinctBy { it.pkg }
            .sortedByDescending { it.name.lowercase().startsWith(s) }
    }
}
