package com.umutk.pulse.extras.maps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.umutk.pulse.tr
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer

/**
 * The person's own marker on the map: a purple blob (the default, Pulse's own little creature), an arrow, a dot, a car, a motorbike or a
 * bicycle. Each is drawn seen from above with its front up, so it turns with the way the person moves and lies flat on a tilted 3D map.
 */
object MeMarker {
    val ids = listOf("blob", "arrow", "dot", "car", "moto", "bike", "own")
    fun name(id: String) = when (id) {
        "blob" -> tr("Blob", "Pıtı"); "arrow" -> tr("Arrow", "Ok"); "dot" -> tr("Dot", "Nokta"); "car" -> tr("Car", "Araba")
        "moto" -> tr("Motorbike", "Motor"); "own" -> tr("My model", "Modelim"); else -> tr("Bicycle", "Bisiklet")
    }
    fun get(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE).getString("me_model", "blob")?.takeIf { it in ids } ?: "blob"
    fun set(c: Context, id: String) = c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().putString("me_model", id).apply()

    private val cache = HashMap<String, Bitmap>()
    fun bitmap(id: String, dens: Float): Bitmap = if (id == "own") draw(id, dens) else synchronized(cache) { cache.getOrPut("$id@$dens") { draw(id, dens) } }

    private fun draw(id: String, dens: Float): Bitmap {
        val s = (if (id == "dot") 28 else 46) * dens
        val b = Bitmap.createBitmap(s.toInt(), s.toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun col(v: Long) { p.color = v.toInt(); p.style = Paint.Style.FILL }
        fun stroke(v: Long, w: Float) { p.color = v.toInt(); p.style = Paint.Style.STROKE; p.strokeWidth = w * dens; p.strokeJoin = Paint.Join.ROUND; p.strokeCap = Paint.Cap.ROUND }
        fun rr(l: Float, t: Float, r: Float, bt: Float, rad: Float) = c.drawRoundRect(RectF(l * s, t * s, r * s, bt * s), rad * s, rad * s, p)
        // a soft shadow under every model, so it stands off the map
        col(0x33000000); c.drawOval(RectF(s * .2f, s * .74f, s * .8f, s * .94f), p)
        when (id) {
            "dot" -> {
                col(0xFFFFFFFF); c.drawCircle(s / 2, s / 2, s * .42f, p)
                col(0xFF2F80ED); c.drawCircle(s / 2, s / 2, s * .31f, p)
            }
            "arrow" -> {
                val path = Path().apply { moveTo(s * .5f, s * .1f); lineTo(s * .84f, s * .86f); lineTo(s * .5f, s * .68f); lineTo(s * .16f, s * .86f); close() }
                col(0xFF2F80ED); c.drawPath(path, p); stroke(0xFFFFFFFF, 2.5f); c.drawPath(path, p)
            }
            "car" -> {
                col(0xFFE5484D); rr(.27f, .1f, .73f, .9f, .12f)
                col(0xFF1B2733); rr(.32f, .28f, .68f, .42f, .04f); rr(.33f, .68f, .67f, .78f, .04f)
                col(0xFFB3261E); rr(.33f, .45f, .67f, .65f, .05f)
                col(0xFFFFF4B0); c.drawCircle(s * .34f, s * .14f, s * .035f, p); c.drawCircle(s * .66f, s * .14f, s * .035f, p)
                col(0xFF1B1B1F); rr(.22f, .2f, .27f, .32f, .02f); rr(.73f, .2f, .78f, .32f, .02f); rr(.22f, .66f, .27f, .78f, .02f); rr(.73f, .66f, .78f, .78f, .02f)
            }
            "own" -> {
                // the person's own car model (3D models page) seen from above, its front up; the blob when there is none
                val m = Map3d.of("car").firstOrNull() ?: Map3d.of("person").firstOrNull()
                val (l, w) = if (m != null) Map3d.footprint(m.kind) else (4.5 to 1.9)
                if (m == null) { col(0xFFA05CE8); c.drawCircle(s / 2, s / 2, s * .3f, p) }
                else {
                    val k = (s * if (m.kind == "car") .8f else .5f) / l.toFloat()
                    val hMax = Map3d.shapes(m, l, w, 0.0).maxOf { it.h }.coerceAtLeast(.1)
                    for (sh in Map3d.shapes(m, l, w, 0.0).sortedBy { it.h }) {
                        val path = Path()
                        sh.pts.forEachIndexed { i, q -> val x = s / 2 + (q.second * k).toFloat(); val y = s / 2 - (q.first * k).toFloat(); if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
                        path.close()
                        val lift = (.78 + .3 * sh.h / hMax).toFloat()
                        p.style = Paint.Style.FILL
                        p.color = android.graphics.Color.rgb(((sh.color shr 16 and 255) * lift).toInt().coerceAtMost(255), ((sh.color shr 8 and 255) * lift).toInt().coerceAtMost(255), ((sh.color and 255) * lift).toInt().coerceAtMost(255))
                        c.drawPath(path, p)
                    }
                }
            }
            "moto" -> {
                // tyres front and back, the long body, the handlebar and the rider's helmet
                col(0xFF1B1B1F); rr(.45f, .06f, .55f, .26f, .05f); rr(.45f, .7f, .55f, .92f, .05f)
                col(0xFFF59E0B); rr(.4f, .22f, .6f, .76f, .1f)
                stroke(0xFF1B1B1F, 3f); c.drawLine(s * .24f, s * .27f, s * .76f, s * .27f, p)
                col(0xFF263238); c.drawCircle(s * .5f, s * .5f, s * .15f, p)
                col(0xFF90CAF9); rr(.42f, .39f, .58f, .46f, .03f)
            }
            "bike" -> {
                stroke(0xFF1B1B1F, 3.2f); c.drawLine(s * .5f, s * .08f, s * .5f, s * .3f, p); c.drawLine(s * .5f, s * .7f, s * .5f, s * .92f, p)
                stroke(0xFF22A06B, 3.2f); c.drawLine(s * .5f, s * .28f, s * .5f, s * .72f, p)
                stroke(0xFF1B1B1F, 2.6f); c.drawLine(s * .3f, s * .3f, s * .7f, s * .3f, p)
                col(0xFF22A06B); c.drawCircle(s * .5f, s * .52f, s * .12f, p)
                col(0xFFFFFFFF); c.drawCircle(s * .5f, s * .52f, s * .05f, p)
            }
            else -> {
                // the blob: a soft purple drop, its top a little pointed (that is its front), two eyes and a small smile
                val path = Path().apply {
                    moveTo(s * .5f, s * .12f)
                    cubicTo(s * .64f, s * .14f, s * .74f, s * .3f, s * .8f, s * .46f)
                    cubicTo(s * .9f, s * .7f, s * .8f, s * .86f, s * .62f, s * .84f)
                    cubicTo(s * .56f, s * .9f, s * .44f, s * .9f, s * .38f, s * .84f)
                    cubicTo(s * .2f, s * .86f, s * .1f, s * .7f, s * .2f, s * .46f)
                    cubicTo(s * .26f, s * .3f, s * .36f, s * .14f, s * .5f, s * .12f)
                    close()
                }
                col(0xFFFFFFFF); c.save(); c.scale(1.08f, 1.06f, s / 2, s / 2); c.drawPath(path, p); c.restore()
                col(0xFFA05CE8); c.drawPath(path, p)
                col(0x55FFFFFF); c.drawOval(RectF(s * .3f, s * .26f, s * .46f, s * .4f), p)
                col(0xFF2A1240); c.drawCircle(s * .41f, s * .52f, s * .045f, p); c.drawCircle(s * .59f, s * .52f, s * .045f, p)
                stroke(0xFF2A1240, 2f); c.drawArc(RectF(s * .43f, s * .56f, s * .57f, s * .68f), 20f, 140f, false, p)
            }
        }
        return b
    }

    const val LAYER = "pulse-me-model"
    /** A round marker faces the person on a tilted map as well, so it stays round; those that point somewhere lie on the ground. */
    private fun stand(id: String) = if (id == "dot" || id == "blob") Property.ICON_PITCH_ALIGNMENT_VIEWPORT else Property.ICON_PITCH_ALIGNMENT_MAP
    /** The images of every model, and the layer that shows the chosen one over the "pulse-me" point (its property "b" is the heading). */
    fun install(s: Style, dens: Float, id: String) {
        runCatching {
            ids.forEach { s.addImage("pulse-me-$it", bitmap(it, dens)) }
            s.addLayer(SymbolLayer(LAYER, "pulse-me").withProperties(
                PropertyFactory.iconImage("pulse-me-$id"), PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconRotate(Expression.coalesce(Expression.get("b"), Expression.literal(0f))),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP), PropertyFactory.iconPitchAlignment(stand(id)),
                PropertyFactory.iconSize(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(10, 0.75f), Expression.stop(17, 1.1f), Expression.stop(20, 1.5f)))))
        }
    }
    fun choose(s: Style?, id: String) { runCatching { (s?.getLayer(LAYER) as? SymbolLayer)?.setProperties(PropertyFactory.iconImage("pulse-me-$id"), PropertyFactory.iconPitchAlignment(stand(id))) } }
}
