package com.supernova.launcher.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

// An unreadable file is replaced rather than thrown on every read
// (StoreRecovery).
val Context.supernovaStore by preferencesDataStore(
    name = "supernova_store",
    corruptionHandler = ReplaceFileCorruptionHandler { failure ->
        StoreRecovery.onCorrupt(failure)
        emptyPreferences()
    }
)

/** Pulse: a phone turned sideways has a home layout of its own (seeded from the upright one the first time), so arranging it leaves the upright one as it was. */
object LayoutSide {
    val land = kotlinx.coroutines.flow.MutableStateFlow(false)
}

// Pulse: a tablet's "big mode", as on Samsung's home screen: 4 or 5 columns (0 = off) with icons that grow to fill them, and an icon size of
// its own (percent of what the columns give). Kept in plain shared preferences; the grid reads it through LauncherViewModel.state.
object TabletBig {
    val cols = kotlinx.coroutines.flow.MutableStateFlow(0)
    val size = kotlinx.coroutines.flow.MutableStateFlow(100)
    private const val FILE = "pulse_tablet_big"
    @Volatile private var loaded = false
    fun ensure(c: android.content.Context) { if (!loaded) { loaded = true; load(c) } }
    fun load(c: android.content.Context) {
        val p = c.getSharedPreferences(FILE, 0)
        cols.value = p.getInt("cols", 0); size.value = p.getInt("size", 100)
    }
    fun setCols(c: android.content.Context, v: Int) { cols.value = v; c.getSharedPreferences(FILE, 0).edit().putInt("cols", v).apply() }
    fun setSize(c: android.content.Context, v: Int) { size.value = v; c.getSharedPreferences(FILE, 0).edit().putInt("size", v).apply() }
}

object StoreKeys {
    val modelPortrait: Preferences.Key<String> = stringPreferencesKey("launcher_model")
    val modelLand: Preferences.Key<String> = stringPreferencesKey("launcher_model_land")
    /** The layout being shown and edited now (the sideways one while the phone is turned). */
    val model: Preferences.Key<String> get() = if (LayoutSide.land.value) modelLand else modelPortrait
    /** The text of the layout shown now; sideways with no layout of its own yet, the upright one. */
    fun rawModel(p: Preferences): String? = if (LayoutSide.land.value) p[modelLand] ?: p[modelPortrait] else p[modelPortrait]
    // Set once the first-run grid has been chosen for this screen; see DeviceProfile.
    val deviceProfileApplied: Preferences.Key<Boolean> = booleanPreferencesKey("device_profile_applied")
    val homePromptShown: Preferences.Key<Boolean> = booleanPreferencesKey("home_prompt_shown")

    // When Labs' Clear icon cache last ran. Every open activity's catalog
    // keeps its own cache, so the request travels through the store.
    // A signal, not a setting: not a backup item.
    val iconCacheCleared: Preferences.Key<Long> = longPreferencesKey("icon_cache_cleared")

    // Onboarding gate: set once the wizard finishes or is skipped, or written
    // silently for pre-onboarding installs (grandfathering). Device-local
    // state like homePromptShown, not a LauncherPrefs field: it stays out of
    // writeAll and backups so a restored backup on a fresh device still
    // onboards that device.
    val onboardingDone: Preferences.Key<Boolean> = booleanPreferencesKey("onboarding_done")

    // Set once the fresh-install layout - the dock and first page's apps and
    // the search bar under the dock - has been planted, or its one shot
    // spent on a layout that wasn't empty. Device-local like the onboarding
    // gate, so the starting layout is a property of this install and a
    // restored backup never brings it back. See DefaultLayoutBuilder.
    val defaultLayoutSeeded: Preferences.Key<Boolean> = booleanPreferencesKey("default_layout_seeded")

    // Settings > Folders "Sort apps A-Z", retired (#156): it showed every
    // folder A-Z without changing its order, and kept apps from being
    // dragged into an order of their own. Read only to sort the folders of
    // a store or backup that had it on (FolderSort.allSorted), then dropped.
    val retiredFolderSortAz: Preferences.Key<Boolean> = booleanPreferencesKey("folder_sort_az")
}
