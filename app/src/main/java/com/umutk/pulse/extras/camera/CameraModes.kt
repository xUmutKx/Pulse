package com.umutk.pulse.extras.camera

import android.graphics.ColorMatrix
import com.umutk.pulse.tr

/**
 * The camera's modes. [video]: records a video; [more]: sits in the More popup, not on the strip; [icon]: its Pulse icon.
 */
enum class CamMode(val en: String, val trName: String, val video: Boolean, val more: Boolean, val icon: String) {
    PHOTO("Photo", "Fotoğraf", false, false, "camera"),
    VIDEO("Video", "Video", true, false, "video"),
    PRO("Pro", "Pro", false, false, "tune"),
    NIGHT("Night", "Gece", false, true, "sleep"),
    PORTRAIT("Portrait", "Portre", false, true, "person"),
    HDRX("HDR", "HDR", false, true, "light"),
    UNLIMITED("Unlimited", "Sınırsız", false, true, "layers"),
    RAW("Expert RAW", "Expert RAW", false, true, "document"),
    PROVIDEO("Pro video", "Pro video", true, true, "tune"),
    FOOD("Food", "Yemek", false, true, "meal"),
    PANORAMA("Panorama", "Panorama", false, true, "panorama"),
    SLOWMO("Slow motion", "Ağır çekim", true, true, "snail"),
    SUPERSLOW("Super slow-mo", "Süper ağır çekim", true, true, "snail"),
    HYPERLAPSE("Hyperlapse", "Hyperlapse", true, true, "hyperlapse"),
    ASTRO("Astro", "Astro", false, true, "star"),
    STARTRAILS("Star trails", "Yıldız izi", false, true, "history"),
    TRAILS("Light trails", "Işık izi", false, true, "bolt"),
    DOUBLE("Dual exposure", "Çift pozlama", false, true, "copy"),
    SINGLETAKE("Single take", "Tek çekim", true, true, "record"),
    DIRECTOR("Director's view", "Yönetmen görünümü", true, true, "video");

    val label get() = tr(en, trName)

    companion object {
        /** The strip: only Pro, Photo and Video, then More (Samsung's order). */
        val strip = listOf(PRO, PHOTO, VIDEO)
        /** The More popup, in Samsung's order. */
        val moreModes = listOf(NIGHT, PORTRAIT, PANORAMA, FOOD, RAW, PROVIDEO, HDRX, UNLIMITED, SLOWMO, SUPERSLOW, HYPERLAPSE,
            ASTRO, STARTRAILS, TRAILS, DOUBLE, SINGLETAKE, DIRECTOR)
    }
}

/** Colour filters: shown live on the preview and baked into the saved picture. */
class CamFilter(val en: String, val trName: String, val m: ColorMatrix?) { val label get() = tr(en, trName) }

object CamFilters {
    private fun sat(s: Float) = ColorMatrix().apply { setSaturation(s) }
    private fun scale(r: Float, g: Float, b: Float, add: Float = 0f) = ColorMatrix(floatArrayOf(r, 0f, 0f, 0f, add, 0f, g, 0f, 0f, add, 0f, 0f, b, 0f, add, 0f, 0f, 0f, 1f, 0f))
    private fun then(a: ColorMatrix, b: ColorMatrix) = ColorMatrix(a).apply { postConcat(b) }
    private fun contrast(c: Float) = ColorMatrix(floatArrayOf(c, 0f, 0f, 0f, 128 * (1 - c), 0f, c, 0f, 0f, 128 * (1 - c), 0f, 0f, c, 0f, 128 * (1 - c), 0f, 0f, 0f, 1f, 0f))

    val all = listOf(
        CamFilter("Original", "Orijinal", null),
        CamFilter("Vivid", "Canlı", then(sat(1.45f), contrast(1.08f))),
        CamFilter("Warm", "Sıcak", scale(1.08f, 1.0f, 0.86f)),
        CamFilter("Cool", "Soğuk", scale(0.9f, 1.0f, 1.12f)),
        CamFilter("Mono", "Siyah beyaz", sat(0f)),
        CamFilter("Noir", "Noir", then(sat(0f), contrast(1.35f))),
        CamFilter("Sepia", "Sepya", ColorMatrix(floatArrayOf(.393f, .769f, .189f, 0f, 0f, .349f, .686f, .168f, 0f, 0f, .272f, .534f, .131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))),
        CamFilter("Fade", "Soluk", then(sat(.75f), scale(.88f, .88f, .9f, 24f))),
        CamFilter("Cinema", "Sinema", then(scale(1.06f, .98f, .9f), contrast(1.15f))),
        CamFilter("Teal & orange", "Turkuaz turuncu", ColorMatrix(floatArrayOf(1.15f, 0f, -.1f, 0f, 0f, 0f, 1.02f, 0f, 0f, 0f, -.08f, .05f, 1.15f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))),
    )

    /** Food mode: warmer and richer, like Samsung's Food. */
    val food = then(then(sat(1.3f), scale(1.06f, 1.0f, .92f)), contrast(1.05f))
}
