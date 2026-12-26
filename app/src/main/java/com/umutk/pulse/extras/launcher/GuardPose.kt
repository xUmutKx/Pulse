package com.umutk.pulse.extras.launcher

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** How a guard stands, walks, sits and speaks: one body part after the other with its turn and place. Nothing here knows of Android. */
internal object GuardPose {
    class Part(val mesh: String, val m: FloatArray, val o: FloatArray)
    /** [step] how far in the stride, [go] how much it walks (0..1), [sit] seated (0..1), [wave] the right arm up, [cross] the hands held before the body, [talk] how far the jaw is down; [nodYaw], [nodPitch] the head's. */
    fun parts(who: Int, yaw: Float, step: Float, go: Float, sit: Float, wave: Float, cross: Float, talk: Float, nodYaw: Float, nodPitch: Float, t: Float): List<Part> {
        val sway = sin(step) * .06f * go; val m = SkyBody.turn(yaw, -.05f, sway); val y = -abs(sin(step)) * 2f * go + sit * 17f + sin(t * 1.7f + who) * .5f; val flat = SkyBody.turn(yaw, -.05f, 0f); val big = if (who == 0) 1f else 1.07f
        fun off(v: FloatArray, by: FloatArray = m, lift: Float = y) = SkyBody.move(by, v).also { it[1] += lift }
        val neck = floatArrayOf(0f, -16f, 0f); val head = SkyBody.times(m, SkyBody.turn(nodYaw, nodPitch, -sway * .5f)); val hang = SkyBody.move(head, floatArrayOf(0f, 16f, 0f)); val at = off(neck); val ho = floatArrayOf(at[0] + hang[0], at[1] + hang[1], at[2] + hang[2])
        // the jaw turns about its hinge below the ears
        val jaw = SkyBody.times(head, SkyBody.turn(0f, -talk * .30f, 0f)); val hinge = floatArrayOf(0f, -22f, 2f); val a = SkyBody.move(head, hinge); val b = SkyBody.move(jaw, hinge); val jo = floatArrayOf(ho[0] + a[0] - b[0], ho[1] + a[1] - b[1], ho[2] + a[2] - b[2])
        fun arm(side: Int): Part { val swing = sin(step + if (side > 0) PI.toFloat() else 0f) * .62f * go; val w = if (side > 0) wave else 0f; val rest = 1f - w
            val pitch = (swing + cross * .78f * (1f - go) + sit * .55f) * rest + w * .35f; val roll = -side * (.20f - cross * .80f * (1f - go)) * rest - side * w * (2.55f + .22f * sin(t * 9f))
            return Part("guard${who}3", SkyBody.times(m, SkyBody.turn(0f, pitch, roll)), off(floatArrayOf(side * 23f * big, -4f, 0f))) }
        fun leg(side: Int): Part { val s = sin(step + if (side > 0) 0f else PI.toFloat()); return Part("guard${who}4", SkyBody.times(flat, SkyBody.turn(side * .10f, s * .50f * go + sit * 1.45f, 0f)), off(floatArrayOf(side * 10.5f, 36f, 0f), flat, y + maxOf(0f, sin(step + (if (side > 0) 0f else PI.toFloat()) + 1.2f)) * -2.5f * go)) }
        return listOf(Part("guard${who}4", leg(1).m, leg(1).o), leg(-1), Part("guard${who}0", m, off(floatArrayOf(0f, 0f, 0f))), Part("guard${who}1", head, ho), Part("guard${who}5", head, ho), Part("guard${who}2", jaw, jo), arm(1), arm(-1))
    }
}
