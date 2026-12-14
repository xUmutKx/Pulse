/*
 * Copyright (C) 2025 AKS-Labs
 */

package com.umutk.pulse.extras.cts.data

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import com.umutk.pulse.R
import org.json.JSONArray
import org.json.JSONObject

data class OverlayConfig(
    val isEnabled: Boolean = true,
    val isEnabledInLandscape: Boolean = false,
    val isVisible: Boolean = false, // Debug visibility (colored)
    val previewVisible: Boolean = false, // true only while the settings dropdown is open
    val activeSegmentIndex: Int = -1, // Currently being edited in settings
    val segments: List<OverlaySegment> = emptyList() // No default overlay — users add their own in Custom overlay
)

data class OverlaySegment(
    val width: Int = 150, // Pixels
    val height: Int = 60, // Pixels
    val xOffset: Int = 0, // Pixels from left
    val yOffset: Int = 0, // Pixels from top
    val gestures: MutableMap<GestureType, ActionType> = mutableMapOf(GestureType.DOUBLE_TAP to ActionType.CTS_AUTO),
    val gestureData: MutableMap<GestureType, String> = mutableMapOf() // Stores extra data like package name for OPEN_APP
)

/**
 * Dedicated config for the bottom-edge long-press triggers (two corner arcs + one
 * bottom-centre semicircle). Stored separately from [OverlayConfig.segments] so that
 * toggling the status-bar overlay ([OverlayConfig.isEnabled]) can never add/remove them.
 */
data class BottomEdgeConfig(
    val leftEnabled: Boolean = true,
    val rightEnabled: Boolean = true,
    val midEnabled: Boolean = false,
    val cornerSizeDp: Int = 72, // arc radius-ish size
    val midSizeDp: Int = 48, // semicircle size (actual overlay)
    val previewVisible: Boolean = false, // true only while settings dropdown open
)

/**
 * Dedicated config for the always-on status-bar double-tap strip configured from
 * the home screen. Fully separate from the user-defined Custom overlay segments:
 * neither its visibility nor its master switch affects OverlayConfig.segments,
 * and vice versa.
 */
data class StatusBarConfig(
    val isEnabled: Boolean = false, // Pulse: off by default (the strip over the status bar kept the quick panel from opening)
    val widthPx: Int = 0,      // 0 = full screen width
    val heightPx: Int = 0,     // 0 = default 24dp
    val yOffsetPx: Int = 0,   // below the 3dp system inset
    val previewVisible: Boolean = false, // true while home dropdown is open
)

enum class GestureType {
    DOUBLE_TAP,
    LONG_PRESS,
    TRIPLE_TAP,
    SWIPE_UP,
    SWIPE_DOWN,
    SWIPE_LEFT,
    SWIPE_RIGHT
}

enum class ActionType {
    NONE,
    SCREENSHOT,
    FLASHLIGHT,
    HOME,
    BACK,
    RECENTS,
    LOCK_SCREEN,
    OPEN_NOTIFICATIONS,
    OPEN_QUICK_SETTINGS,
    CTS_AUTO,
    CTS_LENS,
    CTS_MULTI,
    SPLIT_SCREEN,
    OPEN_APP,
    SCROLL_TOP,
    SCROLL_BOTTOM,
    SCREEN_OFF,
    TOGGLE_AUTO_ROTATE,
    MEDIA_PLAY_PAUSE,
    MEDIA_NEXT,
    MEDIA_PREVIOUS
}

fun ActionType.getFriendlyName(context: Context): String = when (this) {
    ActionType.NONE -> context.getString(R.string.cts_action_none)
    ActionType.SCREENSHOT -> context.getString(R.string.cts_action_screenshot)
    ActionType.FLASHLIGHT -> context.getString(R.string.cts_action_flashlight)
    ActionType.HOME -> context.getString(R.string.cts_action_home)
    ActionType.BACK -> context.getString(R.string.cts_action_back)
    ActionType.RECENTS -> context.getString(R.string.cts_action_recents)
    ActionType.LOCK_SCREEN -> context.getString(R.string.cts_action_lock_screen)
    ActionType.OPEN_NOTIFICATIONS -> context.getString(R.string.cts_action_open_notifications)
    ActionType.OPEN_QUICK_SETTINGS -> context.getString(R.string.cts_action_quick_settings)
    ActionType.CTS_AUTO -> context.getString(R.string.cts_action_cts_auto)
    ActionType.CTS_LENS -> context.getString(R.string.cts_action_cts_lens)
    ActionType.CTS_MULTI -> context.getString(R.string.cts_action_cts_multi)
    ActionType.SPLIT_SCREEN -> context.getString(R.string.cts_action_split_screen)
    ActionType.OPEN_APP -> context.getString(R.string.cts_action_open_app)
    ActionType.SCROLL_TOP -> context.getString(R.string.cts_action_scroll_top)
    ActionType.SCROLL_BOTTOM -> context.getString(R.string.cts_action_scroll_bottom)
    ActionType.SCREEN_OFF -> context.getString(R.string.cts_action_screen_off)
    ActionType.TOGGLE_AUTO_ROTATE -> context.getString(R.string.cts_action_toggle_auto_rotate)
    ActionType.MEDIA_PLAY_PAUSE -> context.getString(R.string.cts_action_media_play_pause)
    ActionType.MEDIA_NEXT -> context.getString(R.string.cts_action_media_next)
    ActionType.MEDIA_PREVIOUS -> context.getString(R.string.cts_action_media_previous)
}

fun GestureType.getFriendlyName(context: Context): String = when (this) {
    GestureType.DOUBLE_TAP -> context.getString(R.string.cts_gesture_double_tap)
    GestureType.LONG_PRESS -> context.getString(R.string.cts_gesture_long_press)
    GestureType.TRIPLE_TAP -> context.getString(R.string.cts_gesture_triple_tap)
    GestureType.SWIPE_UP -> context.getString(R.string.cts_gesture_swipe_up)
    GestureType.SWIPE_DOWN -> context.getString(R.string.cts_gesture_swipe_down)
    GestureType.SWIPE_LEFT -> context.getString(R.string.cts_gesture_swipe_left)
    GestureType.SWIPE_RIGHT -> context.getString(R.string.cts_gesture_swipe_right)
}

/**
 * True when the device uses full-screen gesture navigation.
 * `Settings.Secure.NAVIGATION_MODE` (raw key "navigation_mode", hidden from the SDK):
 * 0 = 3-button, 1 = 2-button, 2 = gesture. Pre-Q devices have no gesture navigation,
 * and the key is simply absent there → defaults to button nav.
 */
fun isGestureNavigation(context: Context): Boolean = try {
    Settings.Secure.getInt(context.contentResolver, "navigation_mode", 0) == 2
} catch (_: Exception) {
    false
}

/**
 * Fresh (never-saved) bottom-edge config. On devices with a button navigation bar
 * the bottom edge of the screen belongs to the system nav bar, so the long-press
 * triggers there default to OFF to avoid fighting it (gesture nav keeps the
 * original left/right defaults).
 */
fun defaultBottomEdgeConfig(context: Context): BottomEdgeConfig =
    if (isGestureNavigation(context)) {
        BottomEdgeConfig()
    } else {
        BottomEdgeConfig(leftEnabled = false, rightEnabled = false, midEnabled = false)
    }

class OverlayConfigurationManager(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences = context.getSharedPreferences("overlay_prefs", Context.MODE_PRIVATE)
    private val gson = CtsJson
    
    companion object {
private const val KEY_CONFIG = "overlay_config"
private const val KEY_BOTTOM_EDGE = "bottom_edge_config"
private const val KEY_STATUS_BAR = "status_bar_config"
private const val KEY_BOTTOM_EDGE_MID_MIGRATED = "bottom_edge_mid_migrated_v1"
private const val KEY_STATUS_BAR_DEDICATED_MIGRATED = "status_bar_dedicated_migrated_v1"
    }

    fun getConfig(): OverlayConfig {
        val json = prefs.getString(KEY_CONFIG, null)
        if (json != null) {
            try {
                val config = gson.fromJson(json, OverlayConfig::class.java) ?: return OverlayConfig()
                // Sanitize: Gson might result in null keys in maps if enum values are missing
                val sanitizedSegments = config.segments.map { segment ->
                     val cleanGestures = segment.gestures.filterKeys { it != null }.toMutableMap()
                     segment.copy(gestures = cleanGestures)
                }.toMutableList()
                // One-time migration: the legacy default segment (full-width status-bar
                // strip, double-tap -> CTS) is now provided by a dedicated always-on
                // overlay in the accessibility service. Remove it from saved user
                // segments so the two aren't duplicated.
                if (!prefs.getBoolean(KEY_STATUS_BAR_DEDICATED_MIGRATED, false)) {
                    sanitizedSegments.removeAll { seg ->
                        seg.width == 1080 && seg.height == 60 && seg.xOffset == 0 && seg.yOffset == 0 &&
                            seg.gestures == mapOf(GestureType.DOUBLE_TAP to ActionType.CTS_AUTO)
                    }
                    prefs.edit()
                        .putBoolean(KEY_STATUS_BAR_DEDICATED_MIGRATED, true)
                        .putString(KEY_CONFIG, gson.toJson(config.copy(segments = sanitizedSegments)))
                        .apply()
                }
                val h = appContext.resources.displayMetrics.heightPixels
                return config.copy(segments = sanitizedSegments.filter { it.yOffset >= h * 0.85f })
            } catch (e: Exception) {
                // If deep failure, return default
                return OverlayConfig()
            }
        } else {
            return OverlayConfig()
        }
    }

    fun saveConfig(config: OverlayConfig) {
        val json = gson.toJson(config)
        prefs.edit().putString(KEY_CONFIG, json).apply()
    }
    
    fun resetConfig() {
        prefs.edit().remove(KEY_CONFIG).apply()
    }

    /**
     * Pulse: only the middle of the bottom edge listens (hold it: Pulse's Circle to Search). The corner arcs, the strip over the status bar,
     * the notch and the strips placed elsewhere kept touches from the quick panel and the screen's corners, so none of them is put on the screen.
     */
    /** The bottom edge stays the phone's own (home swipe, hold for the assistant): Pulse's hold-to-open strip in its middle is there only when switched on. */
    fun getBottomEdgeConfig(): BottomEdgeConfig = readBottomEdgeConfig().copy(leftEnabled = false, rightEnabled = false, midEnabled = bottomHold)

    /** Pulse's own hold-to-open strip at the bottom centre. */
    var bottomHold: Boolean
        // on by default now: the phone's own hold does not reach Pulse on every phone (Samsung, tablets with a taskbar); a swipe up on it is still Home / Recents
        get() = prefs.getBoolean("pulse_bottom_hold", true)
        set(v) { prefs.edit().putBoolean("pulse_bottom_hold", v).apply() }

    /** How long the strip is held before Circle to Search opens (default one second). */
    var holdMs: Long
        get() = prefs.getLong("pulse_hold_ms", 1000L).coerceIn(200L, 3000L)
        set(v) { prefs.edit().putLong("pulse_hold_ms", v.coerceIn(200L, 3000L)).apply() }

    /**
     * How the captured screen is turned before it is shown (0 = Auto, the built-in heuristic).
     * A half-turn cannot be told apart from the pixels, so on the odd phone that hands the
     * screenshot back upside down this lets the user set it by hand. 0 Auto, 1 none, 2 = 90°, 3 = 180°, 4 = 270°.
     */
    var captureRotation: Int
        get() = prefs.getInt("pulse_cap_rot", 0).coerceIn(0, 4)
        set(v) { prefs.edit().putInt("pulse_cap_rot", v.coerceIn(0, 4)).apply() }

    private fun readBottomEdgeConfig(): BottomEdgeConfig {
        val json = prefs.getString(KEY_BOTTOM_EDGE, null)
            ?: return defaultBottomEdgeConfig(appContext)
        val cfg = try {
            gson.fromJson(json, BottomEdgeConfig::class.java)
                ?: defaultBottomEdgeConfig(appContext)
        } catch (e: Exception) {
            return defaultBottomEdgeConfig(appContext)
        }
        // One-time migration: the old mid-overlay defaults (96dp, later 64dp) were too
        // large for the actual on-screen semicircle — shrink them to the new 48dp default.
        if (!prefs.getBoolean(KEY_BOTTOM_EDGE_MID_MIGRATED, false) && cfg.midSizeDp >= 64) {
            val migrated = cfg.copy(midSizeDp = 48)
            prefs.edit()
                .putString(KEY_BOTTOM_EDGE, gson.toJson(migrated))
                .putBoolean(KEY_BOTTOM_EDGE_MID_MIGRATED, true)
                .apply()
            return migrated
        }
        return cfg
    }

    fun saveBottomEdgeConfig(config: BottomEdgeConfig) {
        prefs.edit().putString(KEY_BOTTOM_EDGE, gson.toJson(config)).apply()
    }

    fun getStatusBarConfig(): StatusBarConfig {
        val json = prefs.getString(KEY_STATUS_BAR, null)
            ?: return StatusBarConfig()
        return try {
            (gson.fromJson(json, StatusBarConfig::class.java) ?: StatusBarConfig()).copy(isEnabled = false)
        } catch (e: Exception) {
            StatusBarConfig()
        }
    }

    fun saveStatusBarConfig(config: StatusBarConfig) {
        prefs.edit().putString(KEY_STATUS_BAR, gson.toJson(config)).apply()
    }
}


/** The settings' JSON (org.json, part of Android: Pulse ships no Gson for this). Same field names as the original app's Gson form. */
internal object CtsJson {
    fun toJson(c: OverlayConfig): String = JSONObject()
        .put("isEnabled", c.isEnabled).put("isEnabledInLandscape", c.isEnabledInLandscape).put("isVisible", c.isVisible)
        .put("previewVisible", c.previewVisible).put("activeSegmentIndex", c.activeSegmentIndex)
        .put("segments", JSONArray().apply { c.segments.forEach { put(seg(it)) } }).toString()

    fun toJson(c: BottomEdgeConfig): String = JSONObject()
        .put("leftEnabled", c.leftEnabled).put("rightEnabled", c.rightEnabled).put("midEnabled", c.midEnabled)
        .put("cornerSizeDp", c.cornerSizeDp).put("midSizeDp", c.midSizeDp).put("previewVisible", c.previewVisible).toString()

    fun toJson(c: StatusBarConfig): String = JSONObject()
        .put("isEnabled", c.isEnabled).put("widthPx", c.widthPx).put("heightPx", c.heightPx).put("yOffsetPx", c.yOffsetPx)
        .put("previewVisible", c.previewVisible).toString()

    private fun seg(g: OverlaySegment) = JSONObject().put("width", g.width).put("height", g.height).put("xOffset", g.xOffset).put("yOffset", g.yOffset)
        .put("gestures", JSONObject().apply { g.gestures.forEach { (k, v) -> put(k.name, v.name) } })
        .put("gestureData", JSONObject().apply { g.gestureData.forEach { (k, v) -> put(k.name, v) } })

    private fun gesture(n: String) = runCatching { GestureType.valueOf(n) }.getOrNull()
    private fun action(n: String) = runCatching { ActionType.valueOf(n) }.getOrNull()

    @Suppress("UNCHECKED_CAST")
    fun <T> fromJson(json: String, cls: Class<T>): T? = runCatching {
        val o = JSONObject(json)
        when (cls) {
            OverlayConfig::class.java -> {
                val d = OverlayConfig()
                val arr = o.optJSONArray("segments") ?: JSONArray()
                val segs = (0 until arr.length()).map { i ->
                    val so = arr.getJSONObject(i); val sd = OverlaySegment()
                    val gs = mutableMapOf<GestureType, ActionType>()
                    so.optJSONObject("gestures")?.let { go -> go.keys().forEach { k -> val g = gesture(k); val a = action(go.optString(k)); if (g != null && a != null) gs[g] = a } }
                    val gd = mutableMapOf<GestureType, String>()
                    so.optJSONObject("gestureData")?.let { go -> go.keys().forEach { k -> gesture(k)?.let { g -> gd[g] = go.optString(k) } } }
                    OverlaySegment(so.optInt("width", sd.width), so.optInt("height", sd.height), so.optInt("xOffset", sd.xOffset), so.optInt("yOffset", sd.yOffset), gs, gd)
                }
                OverlayConfig(o.optBoolean("isEnabled", d.isEnabled), o.optBoolean("isEnabledInLandscape", d.isEnabledInLandscape), o.optBoolean("isVisible", d.isVisible),
                    o.optBoolean("previewVisible", d.previewVisible), o.optInt("activeSegmentIndex", d.activeSegmentIndex), segs)
            }
            BottomEdgeConfig::class.java -> { val d = BottomEdgeConfig()
                BottomEdgeConfig(o.optBoolean("leftEnabled", d.leftEnabled), o.optBoolean("rightEnabled", d.rightEnabled), o.optBoolean("midEnabled", d.midEnabled),
                    o.optInt("cornerSizeDp", d.cornerSizeDp), o.optInt("midSizeDp", d.midSizeDp), o.optBoolean("previewVisible", d.previewVisible)) }
            StatusBarConfig::class.java -> { val d = StatusBarConfig()
                StatusBarConfig(o.optBoolean("isEnabled", d.isEnabled), o.optInt("widthPx", d.widthPx), o.optInt("heightPx", d.heightPx), o.optInt("yOffsetPx", d.yOffsetPx), o.optBoolean("previewVisible", d.previewVisible)) }
            else -> null
        } as T?
    }.getOrNull()
}
