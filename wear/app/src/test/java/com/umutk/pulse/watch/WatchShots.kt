package com.umutk.pulse.watch

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.umutk.pulse.watch.apps.Apps
import com.umutk.pulse.watch.apps.GamePreview
import com.umutk.pulse.watch.apps.Prefs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The screenshots of Pulse Watch: every page drawn on a round watch screen (454 px, like a Galaxy Watch) and saved as a PNG in app/build/shots,
 * cut round like the glass. The "Watch screenshots" workflow runs it and keeps the pictures as an artifact, so the watch can be seen without one.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w227dp-h227dp-small-notlong-round-watch-xhdpi-keyshidden-nonav")
class WatchShots(private val name: String) {
    @get:Rule val rule = createComposeRule()

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun pages(): List<Array<Any>> = (listOf("home") + Apps.all.map { it.route } + listOf("game_halo", "game_twist", "game_breaker", "game_marble", "game_pinball") + (0 until FACE_COUNT).map { "face_$it" } + listOf("music_player", "messages_chat", "settings_glow"))
            .map { arrayOf<Any>(it) }
    }

    @Test
    fun shot() {
        Prefs.load(RuntimeEnvironment.getApplication())
        rule.mainClock.autoAdvance = false
        rule.setContent {
            when {
                name == "home" -> HomeScreen(onOpen = {})
                name == "music_player" -> com.umutk.pulse.watch.apps.MusicPlayerPreview()
                name == "messages_chat" -> com.umutk.pulse.watch.apps.MessagesPreview()
                name == "settings_glow" -> { com.umutk.pulse.watch.ui.W.glowOn = true; HomeScreen(onOpen = {}) }
                name.startsWith("game_") -> GamePreview(name.removePrefix("game_"))
                // the faces at 10:09:30 with sample values
                name.startsWith("face_") -> WatchFace(name.removePrefix("face_").toInt(), java.util.Calendar.getInstance().apply { set(2026, 11, 8, 10, 9, 30) }.timeInMillis,
                    FaceInfo(battery = 76, steps = 6420, heart = 72, phoneBattery = 54, nextEvent = "14:00  Design review"))
                else -> Apps.all.first { it.route == name }.screen()
            }
        }
        rule.mainClock.advanceTimeBy(1200L)
        val img = rule.onRoot().captureToImage().asAndroidBitmap()
        // cut round, like the watch's glass
        val out = Bitmap.createBitmap(img.width, img.height, Bitmap.Config.ARGB_8888)
        Canvas(out).drawCircle(img.width / 2f, img.height / 2f, minOf(img.width, img.height) / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(img, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) })
        val dir = File("build/shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
