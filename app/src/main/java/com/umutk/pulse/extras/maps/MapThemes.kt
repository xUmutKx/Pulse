package com.umutk.pulse.extras.maps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.HillshadeLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.RasterDemSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.android.style.sources.VectorSource

/**
 * The two drawn looks that sit on top of OpenFreeMap's styles:
 * - "amoled": the ground pure black, the water a shade off black, the roads dim grey and the names white, for an OLED screen;
 * - "story": a storybook map, cream paper, soft greens and blues, hills shaded from the free elevation tiles, and flowers,
 *   ladybirds, bees and butterflies in the parks and meadows.
 */
object MapThemes {
    fun apply(style: Style, id: String) {
        when (id) {
            "amoled" -> amoled(style)
            "story" -> story(style)
        }
    }

    private fun amoled(style: Style) {
        style.layers.forEach { l ->
            val n = l.id.lowercase()
            runCatching {
                when (l) {
                    is BackgroundLayer -> l.setProperties(PropertyFactory.backgroundColor("#000000"))
                    is FillLayer -> l.setProperties(PropertyFactory.fillColor(when {
                        n.contains("water") -> "#030B16"
                        n.contains("building") -> "#0C0C0E"
                        else -> "#000000"
                    }), PropertyFactory.fillOutlineColor("#000000"))
                    is LineLayer -> l.setProperties(PropertyFactory.lineColor(when {
                        n.contains("water") || n.contains("river") || n.contains("stream") -> "#0A2238"
                        n.contains("motorway") || n.contains("trunk") || n.contains("primary") -> "#3A3A40"
                        n.contains("boundary") || n.contains("admin") -> "#2A2A30"
                        n.contains("rail") -> "#26262A"
                        else -> "#1C1C20"
                    }))
                    is SymbolLayer -> l.setProperties(PropertyFactory.textColor("#E6E6E6"), PropertyFactory.textHaloColor("#000000"), PropertyFactory.textHaloWidth(1.4f))
                    else -> {}
                }
            }
        }
    }

    private fun story(style: Style) {
        style.layers.forEach { l ->
            val n = l.id.lowercase()
            runCatching {
                when (l) {
                    is BackgroundLayer -> l.setProperties(PropertyFactory.backgroundColor("#F6EEDB"))
                    is FillLayer -> when {
                        n.contains("water") -> l.setProperties(PropertyFactory.fillColor("#A8D8EA"), PropertyFactory.fillOutlineColor("#6FA9C4"))
                        n.contains("wood") || n.contains("forest") -> l.setProperties(PropertyFactory.fillColor("#A9D18E"))
                        n.contains("park") || n.contains("grass") || n.contains("meadow") || n.contains("garden") || n.contains("cemetery") ->
                            l.setProperties(PropertyFactory.fillColor("#C9E6A8"))
                        n.contains("sand") || n.contains("beach") -> l.setProperties(PropertyFactory.fillColor("#F7DFA6"))
                        n.contains("building") -> l.setProperties(PropertyFactory.fillColor("#F2C9A0"), PropertyFactory.fillOutlineColor("#C98F63"))
                        n.contains("residential") || n.contains("landuse") -> l.setProperties(PropertyFactory.fillColor("#F1E3C6"))
                        else -> {}
                    }
                    is LineLayer -> when {
                        n.contains("casing") -> l.setProperties(PropertyFactory.lineColor("#B98A5E"))
                        n.contains("water") || n.contains("river") || n.contains("stream") -> l.setProperties(PropertyFactory.lineColor("#7FBCD8"))
                        n.contains("motorway") || n.contains("trunk") -> l.setProperties(PropertyFactory.lineColor("#F6B26B"))
                        n.contains("primary") || n.contains("secondary") -> l.setProperties(PropertyFactory.lineColor("#FFE29A"))
                        n.contains("road") || n.contains("street") || n.contains("minor") || n.contains("service") || n.contains("tertiary") ->
                            l.setProperties(PropertyFactory.lineColor("#FFFDF6"))
                        else -> {}
                    }
                    is SymbolLayer -> l.setProperties(PropertyFactory.textColor("#5B4632"), PropertyFactory.textHaloColor("#FFF8E8"), PropertyFactory.textHaloWidth(1.6f))
                    else -> {}
                }
            }
        }
        val firstLabel = style.layers.firstOrNull { it is SymbolLayer }?.id
        hills(style, firstLabel)
        critters(style, firstLabel)
    }

    /** Hills: shaded from the free Terrarium elevation tiles (Mapzen's open data on AWS, no key), warm light from the north-west. */
    private fun hills(style: Style, below: String?) {
        if (style.getSource(DEM) != null) return
        val ts = TileSet("2.2.0", "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png").apply { maxZoom = 15f }
        // the tiles are Terrarium-encoded; without that setting the heights would be read wrong, so no hills then
        val ok = runCatching { ts.javaClass.getMethod("setEncoding", String::class.java).invoke(ts, "terrarium") }.isSuccess
        if (!ok) return
        runCatching {
            style.addSource(RasterDemSource(DEM, ts, 256))
            val layer = HillshadeLayer("pulse-story-hills", DEM).withProperties(
                PropertyFactory.hillshadeExaggeration(0.55f),
                PropertyFactory.hillshadeShadowColor(arrayOf("#8A6E4B")),
                PropertyFactory.hillshadeHighlightColor(arrayOf("#FFF6DC")),
                PropertyFactory.hillshadeAccentColor("#B79A6A"),
            )
            val water = style.layers.firstOrNull { it.id.lowercase().contains("water") }?.id
            when {
                water != null -> style.addLayerBelow(layer, water)
                below != null -> style.addLayerBelow(layer, below)
                else -> style.addLayer(layer)
            }
        }
    }

    /**
     * Hills on any map: the same free Terrarium elevation tiles, shaded softly under the roads and names (grey on dark maps, warm on
     * light ones), so slopes and valleys read at a glance. Satellite photos keep their own light.
     */
    fun relief(style: Style, dark: Boolean) {
        if (style.getSource(RELIEF) != null) return
        val ts = TileSet("2.2.0", "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png").apply { maxZoom = 15f }
        val ok = runCatching { ts.javaClass.getMethod("setEncoding", String::class.java).invoke(ts, "terrarium") }.isSuccess
        if (!ok) return
        runCatching {
            style.addSource(RasterDemSource(RELIEF, ts, 256))
            val layer = HillshadeLayer("pulse-relief", RELIEF).withProperties(
                PropertyFactory.hillshadeExaggeration(if (dark) 0.42f else 0.35f),
                PropertyFactory.hillshadeShadowColor(arrayOf(if (dark) "#000000" else "#6B5B45")),
                PropertyFactory.hillshadeHighlightColor(arrayOf(if (dark) "#3A3D44" else "#FFFFFF")),
                PropertyFactory.hillshadeAccentColor(if (dark) "#15171B" else "#9C8A6E"),
            )
            // over the land and water, under roads, buildings and names
            val below = style.layers.firstOrNull { l -> l.id.lowercase().let { it.contains("road") || it.contains("highway") || it.contains("transport") || it.contains("building") } }?.id
                ?: style.layers.firstOrNull { it is SymbolLayer }?.id
            if (below != null) style.addLayerBelow(layer, below) else style.addLayer(layer)
        }
    }

    /** Flowers along the edges of parks and meadows, and a ladybird, bee or butterfly in the middle of each. */
    private fun critters(style: Style, below: String?) {
        val src = style.sources.firstOrNull { it is VectorSource }?.id ?: return
        FLOWERS.forEachIndexed { i, c -> if (style.getImage("pulse-flower$i") == null) style.addImage("pulse-flower$i", flower(c)) }
        if (style.getImage("pulse-bug0") == null) style.addImage("pulse-bug0", ladybird())
        if (style.getImage("pulse-bug1") == null) style.addImage("pulse-bug1", bee())
        if (style.getImage("pulse-bug2") == null) style.addImage("pulse-bug2", butterfly())
        val pick = Expression.mod(Expression.coalesce(Expression.toNumber(Expression.id()), Expression.literal(0)), Expression.literal(3))
        val flowerName = Expression.concat(Expression.literal("pulse-flower"), Expression.toString(pick))
        val bugName = Expression.concat(Expression.literal("pulse-bug"), Expression.toString(pick))
        val green = Expression.any(
            Expression.eq(Expression.get("class"), Expression.literal("grass")),
            Expression.eq(Expression.get("class"), Expression.literal("wood")),
            Expression.eq(Expression.get("class"), Expression.literal("farmland")),
        )
        runCatching {
            for ((layerId, sourceLayer, filter) in listOf<Triple<String, String, Expression?>>(Triple("park", "park", null), Triple("cover", "landcover", green))) {
                val flowers = SymbolLayer("pulse-story-flowers-$layerId", src).withSourceLayer(sourceLayer).withProperties(
                    PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE),
                    PropertyFactory.symbolSpacing(70f),
                    PropertyFactory.iconImage(flowerName),
                    PropertyFactory.iconSize(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(13, 0.45f), Expression.stop(18, 0.9f))),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
                    PropertyFactory.iconAllowOverlap(false),
                    PropertyFactory.iconIgnorePlacement(true),
                ).apply { minZoom = 13f; if (filter != null) setFilter(filter) }
                val bugs = SymbolLayer("pulse-story-bugs-$layerId", src).withSourceLayer(sourceLayer).withProperties(
                    PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_POINT),
                    PropertyFactory.iconImage(bugName),
                    PropertyFactory.iconSize(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(12, 0.5f), Expression.stop(18, 1.0f))),
                    PropertyFactory.iconAllowOverlap(false),
                    PropertyFactory.iconIgnorePlacement(true),
                ).apply { minZoom = 12f; if (filter != null) setFilter(filter) }
                if (below != null) { style.addLayerBelow(flowers, below); style.addLayerBelow(bugs, below) } else { style.addLayer(flowers); style.addLayer(bugs) }
            }
        }
    }

    private const val DEM = "pulse-story-dem"
    private const val RELIEF = "pulse-relief-dem"
    private val FLOWERS = intArrayOf(0xFFF48FB1.toInt(), 0xFFFFD54F.toInt(), 0xFFB39DDB.toInt())
    private const val PX = 48

    private fun canvas(): Pair<Bitmap, Canvas> = Bitmap.createBitmap(PX, PX, Bitmap.Config.ARGB_8888).let { it to Canvas(it) }
    private fun paint(c: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c }
    private fun outline() = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5B4632.toInt(); style = Paint.Style.STROKE; strokeWidth = 1.6f }

    /** Five round petals and a yellow heart, with a short stem. */
    private fun flower(petal: Int): Bitmap {
        val (b, c) = canvas(); val cx = PX / 2f; val cy = PX / 2f - 4f
        c.drawLine(cx, cy, cx, PX - 4f, paint(0xFF6DA34D.toInt()).apply { strokeWidth = 3f })
        c.drawOval(cx, PX - 14f, cx + 10f, PX - 8f, paint(0xFF7DB85A.toInt()))
        for (k in 0 until 5) {
            val a = Math.toRadians(k * 72.0 - 90.0)
            val px = cx + 8f * Math.cos(a).toFloat(); val py = cy + 8f * Math.sin(a).toFloat()
            c.drawCircle(px, py, 6.5f, paint(petal)); c.drawCircle(px, py, 6.5f, outline())
        }
        c.drawCircle(cx, cy, 5f, paint(0xFFFFB300.toInt())); c.drawCircle(cx, cy, 5f, outline())
        return b
    }

    /** A red ladybird with black spots. */
    private fun ladybird(): Bitmap {
        val (b, c) = canvas(); val cx = PX / 2f
        c.drawCircle(cx, 12f, 6f, paint(0xFF2B2B2B.toInt()))
        c.drawOval(cx - 14f, 12f, cx + 14f, 42f, paint(0xFFE53935.toInt())); c.drawOval(cx - 14f, 12f, cx + 14f, 42f, outline())
        c.drawLine(cx, 13f, cx, 42f, outline())
        for ((x, y) in listOf(-7f to 20f, 7f to 20f, -8f to 32f, 8f to 32f, -3f to 38f, 3f to 27f)) c.drawCircle(cx + x, y, 2.8f, paint(0xFF1B1B1B.toInt()))
        return b
    }

    /** A striped bee with two pale wings. */
    private fun bee(): Bitmap {
        val (b, c) = canvas(); val cx = PX / 2f; val cy = PX / 2f + 4f
        c.drawOval(cx - 14f, cy - 20f, cx - 2f, cy - 6f, paint(0xCCE3F2FD.toInt())); c.drawOval(cx - 14f, cy - 20f, cx - 2f, cy - 6f, outline())
        c.drawOval(cx + 2f, cy - 20f, cx + 14f, cy - 6f, paint(0xCCE3F2FD.toInt())); c.drawOval(cx + 2f, cy - 20f, cx + 14f, cy - 6f, outline())
        c.drawOval(cx - 15f, cy - 9f, cx + 15f, cy + 9f, paint(0xFFFFCA28.toInt()))
        for (x in listOf(-6f, 2f, 10f)) c.drawRect(cx + x - 2f, cy - 9f, cx + x + 2f, cy + 9f, paint(0xFF2B2B2B.toInt()))
        c.drawOval(cx - 15f, cy - 9f, cx + 15f, cy + 9f, outline())
        c.drawCircle(cx - 12f, cy - 1f, 1.6f, paint(0xFF1B1B1B.toInt()))
        return b
    }

    /** A butterfly: two pairs of wings with dots, a thin body. */
    private fun butterfly(): Bitmap {
        val (b, c) = canvas(); val cx = PX / 2f; val cy = PX / 2f
        val wing = paint(0xFF4FC3F7.toInt()); val low = paint(0xFFBA68C8.toInt())
        fun w(p: Path, pt: Paint) { c.drawPath(p, pt); c.drawPath(p, outline()) }
        w(Path().apply { moveTo(cx, cy); cubicTo(cx - 22f, cy - 24f, cx - 22f, cy + 2f, cx, cy) }, wing)
        w(Path().apply { moveTo(cx, cy); cubicTo(cx + 22f, cy - 24f, cx + 22f, cy + 2f, cx, cy) }, wing)
        w(Path().apply { moveTo(cx, cy); cubicTo(cx - 16f, cy + 4f, cx - 12f, cy + 20f, cx, cy) }, low)
        w(Path().apply { moveTo(cx, cy); cubicTo(cx + 16f, cy + 4f, cx + 12f, cy + 20f, cx, cy) }, low)
        c.drawCircle(cx - 10f, cy - 9f, 2.4f, paint(0xFFFFFFFF.toInt())); c.drawCircle(cx + 10f, cy - 9f, 2.4f, paint(0xFFFFFFFF.toInt()))
        c.drawRoundRect(cx - 1.8f, cy - 12f, cx + 1.8f, cy + 12f, 2f, 2f, paint(0xFF3E2723.toInt()))
        c.drawLine(cx, cy - 12f, cx - 5f, cy - 18f, outline()); c.drawLine(cx, cy - 12f, cx + 5f, cy - 18f, outline())
        return b
    }
}
