package com.umutk.pulse.watch.tiles

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

// ---- Tiles: the pages a swipe from the watch face shows (Wear OS's widgets) ----------------------------------------------------------------

private fun launch(c: Context, route: String): ModifiersBuilders.Clickable = ModifiersBuilders.Clickable.Builder().setId(route).setOnClick(
    ActionBuilders.LaunchAction.Builder().setAndroidActivity(
        ActionBuilders.AndroidActivity.Builder().setPackageName(c.packageName).setClassName("com.umutk.pulse.watch.MainActivity")
            .addKeyToExtraMapping("route", ActionBuilders.AndroidStringExtra.Builder().setValue(route).build()).build(),
    ).build(),
).build()

private fun text(s: String, size: Float, color: Int, bold: Boolean = false): LayoutElementBuilders.Text = LayoutElementBuilders.Text.Builder().setText(s)
    .setFontStyle(LayoutElementBuilders.FontStyle.Builder().setSize(sp(size)).setColor(argb(color))
        .setWeight(if (bold) LayoutElementBuilders.FONT_WEIGHT_BOLD else LayoutElementBuilders.FONT_WEIGHT_NORMAL).build()).build()

/** A lit round button that opens a page of the app. */
private fun button(c: Context, icon: String, route: String, color: Int, size: Float = 50f): LayoutElementBuilders.LayoutElement = LayoutElementBuilders.Box.Builder()
    .setWidth(dp(size)).setHeight(dp(size))
    .setModifiers(ModifiersBuilders.Modifiers.Builder()
        .setBackground(ModifiersBuilders.Background.Builder().setColor(argb(color)).setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(size / 2)).build()).build())
        .setClickable(launch(c, route)).build())
    .addContent(text(icon, size * .4f, 0xFFFFFFFF.toInt())).build()

private fun row(vararg e: LayoutElementBuilders.LayoutElement): LayoutElementBuilders.Row = LayoutElementBuilders.Row.Builder().also { r ->
    e.forEachIndexed { i, x -> if (i > 0) r.addContent(LayoutElementBuilders.Spacer.Builder().setWidth(dp(8f)).build()); r.addContent(x) }
}.build()

private fun gap(h: Float) = LayoutElementBuilders.Spacer.Builder().setHeight(dp(h)).build()

private fun tile(root: LayoutElementBuilders.LayoutElement, refreshMs: Long = 0L): ListenableFuture<TileBuilders.Tile> = Futures.immediateFuture(
    TileBuilders.Tile.Builder().setResourcesVersion("1").setFreshnessIntervalMillis(refreshMs)
        .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(
            LayoutElementBuilders.Box.Builder().setWidth(expand()).setHeight(expand()).addContent(root).build(),
        )).build(),
)

private fun noResources(): ListenableFuture<ResourceBuilders.Resources> = Futures.immediateFuture(ResourceBuilders.Resources.Builder().setVersion("1").build())

/** Pulse: the media, the games, the remote and the phone in one tile. */
class QuickTile : TileService() {
    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> = tile(
        LayoutElementBuilders.Column.Builder()
            .addContent(text("Pulse", 13f, 0xFF82B1FF.toInt(), bold = true)).addContent(gap(6f))
            .addContent(row(button(this, "🎧", "music", 0xFFFF4081.toInt()), button(this, "▶", "youtube", 0xFFFF1744.toInt()), button(this, "🎮", "games", 0xFF7C4DFF.toInt())))
            .addContent(gap(8f))
            .addContent(row(button(this, "🎛", "remote", 0xFF2979FF.toInt()), button(this, "📅", "calendar", 0xFF00BFA5.toInt()), button(this, "📁", "files", 0xFFFFAB00.toInt())))
            .build(),
    )
    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> = noResources()
}

/** Today: the watch's battery, the steps, the last heart rate and the phone's battery; a tap opens the page of each. */
class InfoTile : TileService() {
    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val p = getSharedPreferences("watch", Context.MODE_PRIVATE)
        val bat = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let { it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / it.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1) } ?: -1
        val day = (System.currentTimeMillis() / 86_400_000L).toInt()
        val steps = if (p.getInt("stepsDay", -1) == day) p.getInt("stepsToday", -1) else -1
        fun cell(icon: String, v: String, label: String, color: Int, route: String) = LayoutElementBuilders.Column.Builder()
            .setModifiers(ModifiersBuilders.Modifiers.Builder().setClickable(launch(this, route)).build())
            .addContent(button(this, icon, route, color, 40f)).addContent(text(v, 14f, 0xFFFFFFFF.toInt(), bold = true)).addContent(text(label, 10f, 0xFFA9B0B8.toInt())).build()
        fun n(x: Int, suffix: String = "") = if (x >= 0) "$x$suffix" else "–"
        return tile(
            LayoutElementBuilders.Column.Builder()
                .addContent(text("Today", 13f, 0xFF64FFDA.toInt(), bold = true)).addContent(gap(6f))
                .addContent(row(cell("⌚", n(bat, "%"), "Watch", 0xFF00C853.toInt(), "battery"), cell("📱", n(p.getInt("phoneBat", -1), "%"), "Phone", 0xFF2979FF.toInt(), "phone")))
                .addContent(gap(6f))
                .addContent(row(cell("👣", n(steps), "Steps", 0xFFFFAB00.toInt(), "steps"), cell("♥", n(p.getInt("lastHeart", -1)), "BPM", 0xFFFF5252.toInt(), "heart")))
                .build(),
            15 * 60_000L,
        )
    }
    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> = noResources()
}

/** Pulse · Phone: the phone's battery (as last seen), and the phone's pages: maps, notifications, controls, now playing. */
class PhoneTile : TileService() {
    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val bat = getSharedPreferences("watch", Context.MODE_PRIVATE).getInt("phoneBat", -1)
        return tile(
            LayoutElementBuilders.Column.Builder()
                .addContent(text("📱 " + (if (bat >= 0) "$bat%" else "–"), 13f, 0xFF82B1FF.toInt(), bold = true)).addContent(gap(6f))
                .addContent(row(button(this, "🗺", "maps", 0xFF26A69A.toInt()), button(this, "🔔", "notifs", 0xFFFF7043.toInt())))
                .addContent(gap(8f))
                .addContent(row(button(this, "🎛", "controls", 0xFF2979FF.toInt()), button(this, "🎵", "nowplaying", 0xFFFF4081.toInt())))
                .build(),
            refreshMs = 15 * 60_000L,
        )
    }
    override fun onTileResourcesRequest(requestParams: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> = noResources()
}
