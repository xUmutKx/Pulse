/*
 *
 *  * Copyright (C) 2025 AKS-Labs (original author)
 *  *
 *  * This program is free software: you can redistribute it and/or modify
 *  * it under the terms of the GNU General Public License as published by
 *  * the Free Software Foundation, either version 3 of the License, or
 *  * (at your option) any later version.
 *  *
 *  * This program is distributed in the hope that it will be useful,
 *  * but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  * GNU General Public License for more details.
 *  *
 *  * You should have received a copy of the GNU General Public License
 *  * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package com.umutk.pulse.extras.cts.ui

import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import com.umutk.pulse.extras.cts.CtsTranslate
import android.Manifest
import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.graphics.Rect
import com.umutk.pulse.extras.cts.AssistSessionService
import com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService
import android.util.Base64
import android.view.Display
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.automirrored.filled.FormatTextdirectionRToL
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.umutk.pulse.R
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.webkit.WebSettingsCompat
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.key
import com.umutk.pulse.extras.cts.data.PrivacySearchEngine
import com.umutk.pulse.extras.cts.data.SearchEngine
import com.umutk.pulse.extras.cts.ui.components.searchWithGoogleLens
import com.umutk.pulse.extras.cts.ui.theme.OverlayGradientColors
import com.umutk.pulse.extras.cts.utils.ImageSearchUploader
import com.umutk.pulse.extras.cts.utils.ImageUtils
import com.umutk.pulse.extras.cts.utils.QrResult
import com.umutk.pulse.extras.cts.utils.QrResultWithBounds
import com.umutk.pulse.extras.cts.utils.QrScanner
import com.umutk.pulse.extras.cts.ui.qrResultShortLabel
import com.umutk.pulse.extras.cts.utils.InstantOcrScanner
import com.umutk.pulse.extras.cts.utils.InstantOcrStore
import com.umutk.pulse.extras.cts.utils.CameraCaptureContract
import com.umutk.pulse.extras.cts.utils.PendingCameraCapture
import com.umutk.pulse.extras.cts.utils.UIPreferences
import com.umutk.pulse.extras.cts.ui.components.ImageSourceSheet
import com.umutk.pulse.extras.cts.ocr.DetectedRegions
import com.umutk.pulse.extras.cts.ocr.ImageWordSelection
import com.umutk.pulse.extras.cts.ocr.ScanAnimationOverlay
import com.umutk.pulse.extras.cts.ocr.WordSelectionOverlay
import com.umutk.pulse.extras.cts.ocr.selectableUnderline
import com.umutk.pulse.extras.cts.ocr.selectableHighlight
import android.net.Uri
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import androidx.webkit.WebViewFeature
import androidx.webkit.UserAgentMetadata
import com.umutk.pulse.extras.cts.utils.AiChatUploader
import com.umutk.pulse.extras.cts.utils.EncodedImage
import kotlin.math.max
import kotlin.math.min
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.Star

/** Lets the Circle to Search UI finish closing before the translator overlay draws. */
private const val TRANSLATE_TRIGGER_DELAY_MS = 400L

/** Lets the Circle to Search chrome hide before the translator overlay draws. */
private const val TRANSLATE_HIDE_DELAY_MS = 150L

/**
 * How long a launched camera capture is waited on for bytes.
 *
 * Generous on purpose: cameras that show a close/check preview keep the shot in
 * memory and only write it to our URI when the user taps check, which is easily a
 * minute after launch. Giving up early is what used to drop the photo — and the wait
 * is cheap, because a poll that ends without bytes now leaves the slot intact for
 * the next resume instead of destroying it.
 */
private const val CAPTURE_WAIT_MS = 120_000L

/**
 * Fit (contain) mapping for a bitmap centered in a view — the app-side mirror of the
 * module's internal fitTransform, which the word/scan overlays use. Unit-agnostic: pass
 * view/image sizes in px (crop path) or dp (chip path) consistently for both.
 */
private class FitMapping(val scale: Float, val offsetX: Float, val offsetY: Float) {
    fun unmapX(x: Float) = (x - offsetX) / scale
    fun unmapY(y: Float) = (y - offsetY) / scale
    fun mapX(x: Float) = offsetX + x * scale
    fun mapY(y: Float) = offsetY + y * scale
}

private fun fitMapping(viewW: Float, viewH: Float, imageW: Float, imageH: Float): FitMapping {
    val scale = min(viewW / imageW, viewH / imageH)
    return FitMapping(scale, (viewW - imageW * scale) / 2f, (viewH - imageH * scale) / 2f)
}

/**
 * Maps a screen-space rect into bitmap space for the ContentScale.Fit display, clamping to
 * the bitmap. For screen captures (bitmap size == view size) this is the identity.
 */
private fun fitCrop(
    rect: android.graphics.Rect,
    t: FitMapping,
    imageW: Int,
    imageH: Int,
): android.graphics.Rect =
    android.graphics.Rect(
        t.unmapX(rect.left.toFloat()).toInt().coerceIn(0, imageW),
        t.unmapY(rect.top.toFloat()).toInt().coerceIn(0, imageH),
        t.unmapX(rect.right.toFloat()).toInt().coerceIn(0, imageW),
        t.unmapY(rect.bottom.toFloat()).toInt().coerceIn(0, imageH),
    )

/**
 * Smooths raw pointer samples into a flowing curve (Catmull-Rom → cubic bezier),
 * so the drawn circle reads as a soft neon stroke instead of a jagged polyline.
 * With fewer than 3 points it falls back to straight segments.
 */
private fun buildSmoothPath(points: List<Offset>): Path {
    val path = Path()
    val n = points.size
    if (n == 0) return path
    if (n < 3) {
        path.moveTo(points[0].x, points[0].y)
        for (i in 1 until n) path.lineTo(points[i].x, points[i].y)
        return path
    }
    path.moveTo(points[0].x, points[0].y)
    for (i in 0 until n - 1) {
        val p0 = points[if (i - 1 < 0) 0 else i - 1]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[if (i + 2 >= n) n - 1 else i + 2]
        val c1x = p1.x + (p2.x - p0.x) / 6f
        val c1y = p1.y + (p2.y - p0.y) / 6f
        val c2x = p2.x - (p3.x - p1.x) / 6f
        val c2y = p2.y - (p3.y - p1.y) / 6f
        path.cubicTo(c1x, c1y, c2x, c2y, p2.x, p2.y)
    }
    return path
}

/**
 * Cyclic interpolation over the Google palette for a flowing border gradient:
 * t wraps at 1.0 and the palette starts/ends on blue, so the loop is seamless.
 */
private fun flowingGoogleColor(t: Float): Color {
    val p = OverlayGradientColors
    val x = (((t % 1f) + 1f) % 1f) * (p.size - 1)
    val i = x.toInt().coerceAtMost(p.size - 2)
    val f = x - i
    val a = p[i]
    val b = p[i + 1]
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}

/**
 * Screen-edge border: the classic thin 2dp Google-gradient line over a thin
 * blurred neon glow whose colors FLOW around the border and breathe in
 * brightness. Isolated composable so the per-frame animation only
 * recomputes itself, not the whole overlay screen.
 */
@Composable
private fun AnimatedNeonBorder(
    visible: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.fadeIn(animationSpec = tween(700))
    ) {
        val transition = rememberInfiniteTransition(label = "BorderGlow")
        // Colors travel around the border — one full loop every 7s.
        val flowPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "BorderFlow"
        )
        // White light-chase racing around the edge, one lap every 2.6s.
        val chasePhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "BorderChase"
        )
        // Glow brightness breathes. Read inside graphicsLayer = draw phase
        // only, so the pulse never triggers recomposition by itself.
        val glowAlpha by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = .85f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = androidx.compose.animation.core.EaseInOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "BorderPulse"
        )
        // 33 stops for smooth angular interpolation (17 banded visibly); each
        // stop blends its flowing Google color toward white under the chase, so
        // the light reads on BOTH the crisp line and the blurred glow.
        val borderBrush = Brush.sweepGradient(
            *Array(33) { i ->
                val t = i / 32f
                val base = flowingGoogleColor(t + flowPhase)
                val raw = kotlin.math.abs(t - chasePhase)
                val d = minOf(raw, 1f - raw)
                val c = (1f - d / 0.09f).coerceIn(0f, 1f)
                // a soft white light runs round the edge over the colours
                val smooth = c * c * .6f
                t to (if (smooth <= 0.001f) base else Color(
                    red = base.red + (1f - base.red) * smooth,
                    green = base.green + (1f - base.green) * smooth,
                    blue = base.blue + (1f - base.blue) * smooth,
                    alpha = base.alpha + (1f - base.alpha) * smooth
                ))
            }
        )
        Box(modifier = Modifier.fillMaxSize()) {
            // Blurred thin glow (API 31+): light emitting from the border line
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = glowAlpha
                            renderEffect = android.graphics.RenderEffect
                                .createBlurEffect(20f, 20f, android.graphics.Shader.TileMode.CLAMP)
                                .asComposeRenderEffect()
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                        }
                        .border(width = 5.dp, brush = borderBrush, shape = shape)
                )
            }
            // Same old thin crisp line on top, flowing with the same colors
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(width = 1.5.dp, brush = borderBrush, shape = shape)
            )
        }
    }
}

/**
 * The device's physical screen corner radii in px: upper-left, upper-right,
 * lower-right, lower-left. `Display.getRoundedCorner` (Android 12+) reports the
 * real bezel radius per corner and returns null where the screen is rectangular;
 * older OEM builds usually expose the physical radius as an `android` framework
 * dimen. Every unresolved path yields 0, so the overlay border follows the true
 * screen shape on any device.
 */
private fun deviceCornerRadiiPx(context: android.content.Context): FloatArray {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val display = context.display
            ?: (context as? android.app.Activity)?.windowManager?.let {
                @Suppress("DEPRECATION")
                it.defaultDisplay
            }
        if (display != null) {
            fun radiusAt(position: Int): Float =
                display.getRoundedCorner(position)?.radius?.toFloat() ?: 0f
            return floatArrayOf(
                radiusAt(android.view.RoundedCorner.POSITION_TOP_LEFT),
                radiusAt(android.view.RoundedCorner.POSITION_TOP_RIGHT),
                radiusAt(android.view.RoundedCorner.POSITION_BOTTOM_RIGHT),
                radiusAt(android.view.RoundedCorner.POSITION_BOTTOM_LEFT),
            )
        }
    }
    val id = context.resources.getIdentifier("rounded_corner_radius", "dimen", "android")
    val r = if (id != 0) context.resources.getDimension(id) else 0f
    return floatArrayOf(r, r, r, r)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CircleToSearchScreen(
    capturedScreenshot: Bitmap?,
    onClose: () -> Unit,
    searchModeOverride: Boolean? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Border shape follows the physical screen corners (rounded bezel vs.
    // rectangular) so the overlay outline matches the device on any screen ratio.
    val density = LocalDensity.current
    val deviceCornerShape = remember(density, context) {
        val radii = deviceCornerRadiiPx(context)
        with(density) {
            RoundedCornerShape(
                topStart = radii[0].toDp(),
                topEnd = radii[1].toDp(),
                bottomEnd = radii[2].toDp(),
                bottomStart = radii[3].toDp(),
            )
        }
    }

    // Upload flow: the user can swap the canvas for a gallery image and run Circle to
    // Search on it. Keyed on the capture param so a fresh capture supersedes a pick.
    var uploadedImage by remember(capturedScreenshot) { mutableStateOf<Bitmap?>(null) }
    // text in a language other than English and Turkish is shown translated at once (painted over in place); the translated picture is the
    // one read, picked, copied and searched. The pill at the top brings the original back.
    var autoTr by remember(capturedScreenshot, uploadedImage) { mutableStateOf<Bitmap?>(null) }
    var autoTrOff by remember(capturedScreenshot, uploadedImage) { mutableStateOf(false) }
    val screenshot = (if (autoTrOff) null else autoTr) ?: uploadedImage ?: capturedScreenshot
    LaunchedEffect(capturedScreenshot, uploadedImage) {
        val base = uploadedImage ?: capturedScreenshot ?: return@LaunchedEffect
        if (!CtsLocalTr.auto(context)) return@LaunchedEffect
        autoTr = withContext(Dispatchers.IO) { runCatching { CtsLive.autoTranslate(context, base) }.getOrNull() }
    }

    // Pixel size of the canvas layer — the image-fit mapping (crop-to-search, chips) needs it.
    var canvasSizePx by remember { mutableStateOf(IntSize.Zero) }

    // Camera-or-gallery sheet behind the Gallery button.
    var showImageSource by remember { mutableStateOf(false) }

    /** Decodes a picked/captured image into the canvas. Shared by the sheet, the
     *  system picker and the camera so all three behave identically.
     *  [deleteAfter] is the camera's temp file: released once decoded, since the
     *  bitmap is already in memory and the file would otherwise linger in cache. */
    fun loadPickedImage(uri: android.net.Uri, deleteAfter: java.io.File? = null) {
        // a phone photo is opened at about 4 MP: enough for its text, and it opens, reads and searches at once (12 MP stalled and crashed)
        val maxPixels = CTS_PHOTO_PIXELS
        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val picked = ImageUtils.loadImageUri(context, uri, maxPixels)
            deleteAfter?.delete()
            if (picked != null) {
                withContext(Dispatchers.Main) {
                    showImageSource = false
                    uploadedImage = picked
                }
            } else {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.cts_toast_image_load_failed),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            loadPickedImage(uri)
        }
    }

    // The APK declares CAMERA — inherited from the bundled translator module's
    // CameraX live camera — so the row-2 Camera button can only use the module's
    // live camera once that grant exists.
    fun hasCameraPermission(): Boolean =
        androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

    // True once a capture has reached the canvas. A camera can deliver its photo
    // through two channels (the file it wrote, or the result intent); this keeps
    // the first one from being replaced by the second.
    var captureDelivered by remember { mutableStateOf(false) }

    // Guards against two poll loops racing over the same slot (resume fires often:
    // the camera covers this window and hands it back through a stop/start cycle).
    // An AtomicBoolean rather than Compose state: this is bookkeeping, and flipping it
    // must not schedule a recomposition from a background thread.
    val capturePollActive = remember { java.util.concurrent.atomic.AtomicBoolean(false) }

    /**
     * Collects the photo the camera wrote into our FileProvider slot.
     *
     * This overlay is `singleInstance`, so the platform starts the camera in a task
     * of its own and answers the result request immediately with `RESULT_CANCELED`,
     * before any photo exists (see `ActivityStarter.sendNewTaskResultRequestIfNeeded`).
     * The file is therefore the only channel, and it is written *very* late on some
     * cameras: the LineageOS camera keeps the shot in memory and only copies it into
     * our URI when the user taps the check button, which can be a minute after launch
     * and long after this overlay resumed.
     *
     * Two things follow, and both are load-bearing:
     *
     *  - The slot must be re-granted while waiting. The URI grant is what lets the
     *    camera open our FileProvider at all, and it does not survive the overlay
     *    being recreated in the background. Without the re-grant the camera crashes
     *    on confirm with `Permission Denial: writing ...fileprovider...`.
     *  - The slot must NOT be torn down for being empty. 0 bytes is the normal state
     *    until the user confirms; deleting it then is what silently lost the photo
     *    and dropped the user back on the image-source sheet.
     *
     * So: poll while a capture is in flight, re-granting each tick, and only stop when
     * bytes appear (decode them) or the wait expires (leave the slot alone — a later
     * resume picks it up again).
     */
    fun collectPendingCapture() {
        val (uri, file) = PendingCameraCapture.peek(context) ?: return
        if (file == null) return
        // Another poll loop may already be waiting on this same slot.
        if (!capturePollActive.compareAndSet(false, true)) return
        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                // Poll until the file stops growing: a camera that is still saving
                // produces a lengthening file, a settled one is safe to decode. The
                // slot is left untouched throughout, so the camera never loses its
                // target.
                var lastLength = -1L
                var stablePolls = 0
                val deadline = System.currentTimeMillis() + CAPTURE_WAIT_MS
                while (System.currentTimeMillis() < deadline) {
                    // Abandon if the slot was consumed or replaced (a second capture
                    // was started while this one was still waiting) — the newer one
                    // owns the slot.
                    if (PendingCameraCapture.peek(context)?.first?.toString() != uri.toString()) return@launch
                    // Keep the camera's write access alive: it may not save for a
                    // minute, and this overlay was recreated in the meantime.
                    PendingCameraCapture.regrant(context)
                    val length = file.length()
                    if (length > 0L) {
                        if (length == lastLength) {
                            if (++stablePolls >= 2) break
                        } else {
                            stablePolls = 0
                        }
                        lastLength = length
                    }
                    kotlinx.coroutines.delay(200)
                }
                val written = PendingCameraCapture.takeWritten(context)
                if (written == null) {
                    // Not a failure — the camera simply has not written yet. Keep the
                    // slot so the photo is still collected once it lands (this loop
                    // or the next resume will find it).
                    android.util.Log.d(
                        "CircleToSearch",
                        "Camera capture still empty at ${file.absolutePath}; keeping slot",
                    )
                    return@launch
                }
                android.util.Log.d(
                    "CircleToSearch",
                    "Camera capture collected from disk: ${written.second.length()} bytes",
                )
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    // A capture means the picker is done; make sure the sheet can't be
                    // sitting on screen over the new image.
                    showImageSource = false
                    captureDelivered = true
                    loadPickedImage(Uri.fromFile(written.second), deleteAfter = written.second)
                }
            } finally {
                capturePollActive.set(false)
            }
        }
    }

    // Runs on every return to the foreground (the camera covers this window and hands
    // it back through a stop/start cycle) and once when the overlay is first composed
    // — which also covers the activity being recreated while the camera was up.
    //
    // The grant is re-applied FIRST, before anything looks at the file: recreation
    // drops it, and the camera cannot save without it (it crashes on confirm with
    // `Permission Denial: writing ...fileprovider...`). Doing this on resume means the
    // window is reopened before the user can even reach the camera's check button.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        if (PendingCameraCapture.hasPending(context)) {
            PendingCameraCapture.regrant(context)
            collectPendingCapture()
        }
        onPauseOrDispose { }
    }

    // Held outside the launcher so the permission answer can resume the capture the
    // user asked for, in the same tap.
    var captureAfterPermission by remember { mutableStateOf(false) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            captureAfterPermission = true
        } else {
            showImageSource = false
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.cts_picker_camera_permission_denied),
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    // The output URI/file live in PendingCameraCapture, NOT in remember: launching a
    // camera app puts this bitmap-heavy overlay in the background and the activity is
    // routinely recreated while the user frames the shot. A `remember`-ed URI would
    // die with that recreation, so the slot is persisted instead.
    //
    // This launcher can never be the main path here: because the overlay is
    // `singleInstance`, the platform starts the camera in its own task and answers
    // this request with RESULT_CANCELED *immediately*, while the camera is still on
    // screen and has written nothing. Consuming the slot on that answer — which an
    // earlier version did — unlinked the 0-byte temp file a moment before the camera
    // saved into it, so the photo vanished and the user only saw the picker again.
    // A non-OK answer therefore never touches the slot; only [collectPendingCapture]
    // reads it, once there are bytes on disk. What remains here is the RESULT_OK
    // path for cameras that do return a result and for photos returned in the intent.
    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        showImageSource = false
        if (bitmap != null) {
            uploadedImage = bitmap
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.cts_toast_image_load_failed),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    /** Starts the system camera to capture a preview bitmap. */
    fun launchSystemCapture() {
        showImageSource = false
        try {
            com.umutk.pulse.extras.cts.OverlayActivity.goingAway(); cameraPreviewLauncher.launch(null)
        } catch (e: SecurityException) {
            com.umutk.pulse.extras.cts.OverlayActivity.goingAway(); cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        } catch (e: ActivityNotFoundException) {
            showImageSource = false
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.cts_picker_no_camera),
                android.widget.Toast.LENGTH_SHORT,
            ).show()
            com.umutk.pulse.extras.cts.OverlayActivity.goingAway(); pickImageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (e: Exception) {
            showImageSource = false
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.cts_picker_camera_unavailable),
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }

    LaunchedEffect(captureAfterPermission) {
        if (captureAfterPermission) {
            captureAfterPermission = false
            launchSystemCapture()
        }
    }

    
    // Initialize preferences
    val uiPreferences = remember { UIPreferences(context) }
    
    // Reactive search method state — observed via flow so it is always in sync
    // with whatever set it (home screen, settings sheet, or accessibility actions).
    // Reading from the flow avoids the SharedPreferences in-memory cache lag
    // that occurs when a write comes from a different activity instance.
    val isGoogleLensOnly by uiPreferences.observeUseGoogleLensOnly()
        .collectAsState(initial = uiPreferences.isUseGoogleLensOnly())

    // Visual search method: "multi" | "lens" | "ask" | "off" (see UIPreferences).
    val searchMethodPref by uiPreferences.observeSearchMethod()
        .collectAsState(initial = uiPreferences.getSearchMethod())
    val askEveryTime by uiPreferences.observeAskEveryTime()
        .collectAsState(initial = uiPreferences.isAskEveryTime())
    val visualSearchOff by uiPreferences.observeVisualSearchOff()
        .collectAsState(initial = uiPreferences.isVisualSearchOff())


    // New Sheet States

    // Circle to Search's OCR language whitelist (empty = auto-detect all).
    // Read once per overlay open; writes from the sheet land in the pref store
    // and this state, so the next screenshot OCR picks them up immediately.
    // Bumped when the user closes the language picker with a changed selection:
    // the instant OCR must re-run over the current capture with the new
    // whitelist instead of keeping words recognized under the old one.
    var ocrScanGeneration by remember { mutableStateOf(0) }

    // Material You logic for colors
    val isDark = isSystemInDarkTheme()
    val dynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        dynamicColor && isDark -> dynamicDarkColorScheme(context)
        dynamicColor && !isDark -> dynamicLightColorScheme(context)
        else -> MaterialTheme.colorScheme // Fallback standard
    }
    //Colors for dark theme
    val barBgColor = if (isDark) Color(0xFF0D0D0D) else colorScheme.surface
    val bubbleColor = if (isDark) Color(0xFF1F1F1F) else colorScheme.secondaryContainer.copy(alpha = 0.9f)
    val contentColor = if (isDark) Color.White else colorScheme.onSecondaryContainer


    //Haptic feedback
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    //Slide-in animation
    var isUIVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isUIVisible = true // Déclenche l'animation à l'ouverture
    }

    // Search Engines Order Logic
    val preferredOrder = remember(uiPreferences.getSearchEngineOrder()) {
        val allEngines = SearchEngine.values()
        val orderString = uiPreferences.getSearchEngineOrder()
        if (orderString == null) allEngines
        else {
            val preferredNames = orderString.split(",")
            val ordered = mutableListOf<SearchEngine>()
            preferredNames.forEach { name ->
                allEngines.find { it.name == name }?.let { ordered.add(it) }
            }
            allEngines.forEach { if (!ordered.contains(it)) ordered.add(it) }
            ordered
        }
    }
    // Pulse: the main result (Google unless another was picked) is always first: the wide one on top of the "All" view
    var mainEngineName by remember { mutableStateOf(uiPreferences.getMainEngine()) }
    LaunchedEffect(Unit) { ctsGridClassic = uiPreferences.getGridLayout() == "grid" }
    val searchEngines = remember(preferredOrder, mainEngineName) {
        val main = preferredOrder.firstOrNull { it.name == mainEngineName } ?: SearchEngine.Google
        listOf(main) + preferredOrder.filter { it != main }
    }
    
    // Support Settings Sheet
    var showSettingsScreen by remember { mutableStateOf(false) }

    
    // Resizing state
    var isResizing by remember { mutableStateOf(false) }
    var activeHandle by remember { mutableStateOf<String?>(null) } // "tl", "tr", "bl", "br"
    
    // QR Scanner state
    var showQrSheet by remember { mutableStateOf(false) }
    var qrScanBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var detectedQrCodes by remember { mutableStateOf<List<QrResultWithBounds>>(emptyList()) }
    var selectedQrResult by remember { mutableStateOf<QrResultWithBounds?>(null) }
    
    // Phase 44: Smart Entity Extractor
    // SmartScan runs automatically: when the instant OCR for a capture finishes, its
    // words are handed to the entity extractor (see LaunchedEffect below) and chips
    // appear over the capture. isEntityExtractMode itself stays the MANUAL focused
    // mode (bottom-bar button, currently commented out) that hides the other UI and
    // exits on tap — the automatic chips do not need it.
    var isEntityExtractMode by remember { mutableStateOf(false) }
    var detectedEntities by remember { mutableStateOf<List<SmartEntity>>(emptyList()) }
    var isExtractingEntities by remember { mutableStateOf(false) }
    // Bumped whenever the canvas image changes so an in-flight SmartScan can't deliver
    // entities extracted for the previous image.
    var entityScanGeneration by remember { mutableStateOf(0) }
    
    // Search State
    var selectedEngine by remember(searchEngines) { mutableStateOf<SearchEngine>(searchEngines.first()) }
    var searchUrl by remember { mutableStateOf<String?>(null) }
    var pageBackgroundColor by remember { mutableStateOf(Color.Black) }
    var refreshingEngine by remember { mutableStateOf<SearchEngine?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    
    // Desktop Mode - Per Tab
    // We use a set to track which engines are in desktop mode
    val initialDesktopMode = uiPreferences.isDesktopMode() // Global default
    var desktopModeEngines by remember { mutableStateOf<Set<SearchEngine>>(if(initialDesktopMode) searchEngines.toSet() else emptySet()) }
    
    var isDarkMode by remember { mutableStateOf(uiPreferences.isDarkMode()) }
    var showGradientBorder by remember { mutableStateOf(uiPreferences.isShowGradientBorder()) }
    
    // Back gesture handler for QR sheet
    // We use a high-priority check or ensure it's at the very top of the hierarchy
    BackHandler(enabled = showQrSheet) {
        showQrSheet = false
        selectedQrResult = null
    }

    // Track initialized engines for Smart Loading
    val initializedEngines = remember { mutableStateListOf<SearchEngine>() }
    // four results at once: the first four engines side by side, two over two
    // it is the first tab ("All") and opens first; picking an engine's tab shows that one alone
    var gridMode by remember { mutableStateOf(false) }
    var imgSrcOpen by remember { mutableStateOf(false) }
    // the drawn part answered by the AI (with Lens's visual matches under it): the first tab of a picture search, open at first
    var aiImage by remember { mutableStateOf<Bitmap?>(null) }
    var aiTab by remember { mutableStateOf(true) }

    // Multi-search preloading: engines the user turned off don't auto-load —
    // their tab shows a manual-load placeholder instead. Mirrored in state so
    // toggling from the placeholder updates the sheet immediately.
    var preloadEnabled by remember(searchEngines) {
        mutableStateOf(searchEngines.associateWith { uiPreferences.isPreloadEnabled(it) })
    }

    // Search-time snapshot of which engines auto-load this session, so a
    // mid-session preference flip can't leave a pending tab hanging on the
    // loader with nothing ever initializing it.
    var autoLoadEngines by remember { mutableStateOf(emptySet<SearchEngine>()) }

    // Keep the tab strip background equal to the webpage's own background so
    // the sheet never shows a Material color that clashes with the page.
    fun samplePageBackgroundColor(view: WebView?) {
        if (view == null) return
        // AMOLED: the strip stays pure black whatever the page says (grey headers made a grey tab area)
        // Pulse: the sheets are AMOLED black from the first frame, whatever the page
        if (isDarkMode || true) { pageBackgroundColor = Color.Black; return }
        val js = "(function(){var b=getComputedStyle(document.body).backgroundColor;" +
            "if(b==='rgba(0, 0, 0, 0)'||b==='transparent'){b=getComputedStyle(document.documentElement).backgroundColor;}" +
            "return b;})()"
        val parse: (String) -> Unit = { raw ->
            val m = Regex("""rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)""").find(raw.trim('"'))
            if (m != null) {
                val a = m.groupValues[4].toFloatOrNull() ?: 1f
                if (a > 0f) {
                    val r = m.groupValues[1].toInt() / 255f
                    val g = m.groupValues[2].toInt() / 255f
                    val b = m.groupValues[3].toInt() / 255f
                    val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
                    // Accept the page's own color only when it's clearly white or
                    // clearly dark. Mid-tones (the "greyish header" cases) fall
                    // back to a clean white chrome.
                    pageBackgroundColor = if (luminance > 0.88f || luminance < 0.18f) {
                        Color(red = r, green = g, blue = b)
                    } else {
                        Color.White
                    }
                }
            }
        }
        try {
            view.evaluateJavascript(js) { raw -> parse(raw ?: "") }
            view.postDelayed({
                try { view.evaluateJavascript(js) { raw -> parse(raw ?: "") } } catch (_: Exception) {}
            }, 800L)
        } catch (_: Exception) {}
    }
    
    // Save global preference if user toggles it for the MAIN engine (Google) - Optional choice, 
    // or we just keep it per session. Let's keep it simple: no auto-save of per-tab state to verify complex persistence yet.
    // simpler: If user toggles, we just update the state.
    
    // Shared browser-style actions for the search WebViews (visual search + privacy
    // web search): clipboard, external browser, sharing, image download, and the
    // positioned long-press menu itself.
    fun copyText(text: String) {
        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager ?: return
        cm.setPrimaryClip(android.content.ClipData.newPlainText("url", text))
    }

    fun openExternally(url: String) { ctsOpenInBrowser(context, url) }

    fun shareUrl(url: String) {
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, url)
        }
        runCatching {
            com.umutk.pulse.extras.cts.OverlayActivity.goingAway(); context.startActivity(android.content.Intent.createChooser(intent, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun downloadImage(url: String, userAgent: String) {
        val name = url.substringAfterLast('/').substringBefore('?')
            .ifBlank { "image.jpg" }
            .let { if ('.' in it) it else "$it.jpg" }
        val request = android.app.DownloadManager.Request(Uri.parse(url))
            .setTitle(name)
            .setDescription("Circle to Search")
            .setNotificationVisibility(
                android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
            )
            .setDestinationInExternalPublicDir(
                android.os.Environment.DIRECTORY_PICTURES,
                "CircleToSearch/$name",
            )
        android.webkit.CookieManager.getInstance().getCookie(url)?.let { request.addRequestHeader("Cookie", it) }
        request.addRequestHeader("User-Agent", userAgent)
        (context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as? android.app.DownloadManager)
            ?.enqueue(request)
        android.widget.Toast.makeText(
            context,
            context.getString(R.string.cts_web_menu_image_saved),
            android.widget.Toast.LENGTH_SHORT,
        ).show()
    }

    fun showWebViewMenu(
        anchor: android.view.View,
        touchX: Int,
        touchY: Int,
        actions: List<Pair<String, () -> Unit>>,
        onOpenInWebView: (String) -> Unit,
    ) {
        val popup = android.widget.ListPopupWindow(context)
        popup.anchorView = anchor
        popup.horizontalOffset = touchX
        popup.verticalOffset = touchY
        val longest = actions.maxOfOrNull { it.first } ?: ""
        val item = android.view.LayoutInflater.from(context)
            .inflate(android.R.layout.simple_list_item_1, null)
        (item as? android.widget.TextView)?.text = longest
        item.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED),
            android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED),
        )
        val density = context.resources.displayMetrics.density
        // Deliberately wider than the longest label (+50% + 48dp): the popup's own
        // background insets eat into the measured width, and users prefer generous
        // over truncated.
        val width = item.measuredWidth +
            (item.measuredWidth * 0.5f).toInt() +
            (48 * density).toInt()
        popup.setContentWidth(width)
        // Clamp near the right screen edge so the menu never clips off-screen.
        popup.horizontalOffset =
            (touchX + width)
                .coerceAtMost(context.resources.displayMetrics.widthPixels - width - 8)
                .coerceAtLeast(0)
        popup.setAdapter(
            android.widget.ArrayAdapter(
                context,
                android.R.layout.simple_list_item_1,
                actions.map { it.first },
            )
        )
        popup.setOnItemClickListener { _, _, position, _ ->
            popup.dismiss()
            actions[position].second()
        }
        runCatching { popup.show() }
    }

    // Helper to check desktop mode. Brave Leo always wants the desktop UA: the
    // mobile-UA /ask serves a composer-less landing state (device-tested —
    // autopost died at attach-failed on a "blank home page"), while the desktop
    // layout is what the autopost selectors were verified against.
    fun isDesktop(engine: SearchEngine) =
        desktopModeEngines.contains(engine) || engine is SearchEngine.BraveLeo
    
    // Removed auto-save of isDesktopMode for now as it is complex with per-tab
    // We could save "If ALL are desktop" or just the active one? 
    // User requested "depending on opened tab", so per-session state is safer.
    
    LaunchedEffect(isDarkMode) {
        uiPreferences.setDarkMode(isDarkMode)
    }
    
    LaunchedEffect(showGradientBorder) {
        uiPreferences.setShowGradientBorder(showGradientBorder)
    }
    
    // Cache for preloaded URLs to avoid re-uploading/re-generating
    val preloadedUrls = remember { mutableMapOf<SearchEngine, String>() }

    // AI-chat engines (aiChatUrl != null, Phase 1: Duck.ai) don't take a hosted
    // URL — they take the encoded image + prompt directly. Payloads persist per
    // engine until the console reports "sent", because page loads are not
    // one-shot: redirects, reloads and login flows each get a fresh injection
    // attempt. Cleared with the rest of the per-circle state on a new circle.
    val aiAutopostPending =
        remember { mutableMapOf<SearchEngine, Pair<EncodedImage, String>>() }

    // WebView Cache
    val webViews = remember { mutableMapOf<SearchEngine, WebView>() }
    // the engines' pages go with the screen: left alive, each kept its own renderer (and the phone's memory) after the search was closed
    DisposableEffect(Unit) { onDispose { webViews.values.forEach { w -> runCatching { w.stopLoading(); w.loadUrl("about:blank"); w.destroy() } }; webViews.clear() } }

    // Privacy web search ("Web search" in the text-selection bar): a compact engine picker,
    // then an in-app results sheet with one tab per privacy engine — same tabular UI as the
    // visual-search sheet. Tabs are NOT preloaded: a tab's WebView is created and loaded only
    // when the user opens that tab, then kept alive; each reloads only when the query changes
    // (never on navigation inside the results).
    var showWebSearchPicker by remember { mutableStateOf(false) }
    var webSearchQuery by remember { mutableStateOf<String?>(null) }
    var webSearchEngine by remember { mutableStateOf<PrivacySearchEngine?>(null) }
    var webSearchPageBg by remember { mutableStateOf(Color.Black) }
    // the results page was scrolled a little: the other sources show as cards at the bottom
    var webScrolled by remember { mutableStateOf(false) }
    // the other sources' strip can be closed with the cross at its top right corner
    var webOthersOff by remember { mutableStateOf(!uiPreferences.getOthersOn()) }
    // Privacy web-search tab order: user-arranged via Additional settings → "Rearrange
    // web search tabs"; engines missing from the pref keep their default order at the end.
    // Pulse: Google first, then DuckDuckGo, then the rest in the user's order (the merged view sits before them all)
    val webSearchEngines = remember {
        val all = PrivacySearchEngine.values()
        val preferred = uiPreferences.getWebEngineOrder()?.split(",")?.mapNotNull { name ->
            all.find { it.name == name }
        } ?: emptyList()
        val off = uiPreferences.getWebEnginesOff()
        val def = uiPreferences.getWebDefault()
        val ordered = (preferred + all.filter { !preferred.contains(it) }).filter { it.name !in off || it.name == def }
        // the default source (Google unless another is chosen) is always first; the others follow in the order the user arranged
        val first = ordered.find { it.name == def } ?: PrivacySearchEngine.Google
        (listOf(first) + ordered.filter { it != first })
    }
    // the merged tab (every source at once) is the first one; its layout: "stack" Google on top with the others scrolling below, "single" one column, "grid" 2 x 2
    var webMerged by remember { mutableStateOf(true) }
    // the strip of the other sources goes away by itself after the set seconds
    LaunchedEffect(webScrolled, webSearchEngine, webMerged) {
        val secs = uiPreferences.getOthersSeconds()
        if (webScrolled && !webMerged && secs > 0) { kotlinx.coroutines.delay(secs * 1000L); webScrolled = false }
    }
    val ctsUi = remember { context.getSharedPreferences("cts_ui", android.content.Context.MODE_PRIVATE) }
    var webMergedLayout by remember { mutableStateOf((if (!ctsUi.getBoolean("own_default_set", false)) { ctsUi.edit().putString("merged_layout", "own").putBoolean("own_default_set", true).apply(); "own" } else ctsUi.getString("merged_layout", "own") ?: "own")) }
    // the picked words' bounds: the sheet opens just under them so they stay readable; the sheet's top can be dragged
    var webSelBounds by remember { mutableStateOf<android.graphics.Rect?>(null) }
    var webSheetTop by remember { mutableStateOf<Float?>(null) }
    // the picked text's Copy / Select all bar stays up while the results sheet opens; it goes once the sheet itself is touched (a tap or a drag)
    var webTouched by remember { mutableStateOf(false) }
    // the text was copied: the sheet waits low at the bottom until it is pulled up
    var webSheetLow by remember { mutableStateOf(false) }
    // every text search made in CTS is kept in its history (on by default)
    LaunchedEffect(webSearchQuery) { webSearchQuery?.let { CtsHistory.add(context, it) } }
    // a new picture (uploaded or taken) ends the text search of the old one: its sheet and its picked words do not come back
    LaunchedEffect(uploadedImage) {
        if (uploadedImage != null) { webSearchEngine = null; webSearchQuery = null; webSelBounds = null; webSheetTop = null; showWebSearchPicker = false }
    }
    val webSearchInitialized = remember { mutableStateListOf<PrivacySearchEngine>() }
    val webSearchViews = remember { mutableMapOf<PrivacySearchEngine, WebView>() }
    val webSearchLoadedQuery = remember { mutableMapOf<PrivacySearchEngine, String>() }

    // "Ask every time" state: the dock waits for the user's method pick.
    var askConfirmVisible by remember { mutableStateOf(false) }
    var lastRanBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var lastRanMethod by remember { mutableStateOf<String?>(null) }

    // Clears the pull-to-refresh spinner once the refreshed tab finishes loading.
    fun clearRefreshIfDone(view: WebView?) {
        val re = refreshingEngine
        if (view != null && re != null && view === webViews[re]) refreshingEngine = null
    }

    // Marks whether a tab has something to load: a hosted URL, or an AI-chat
    // payload (encoded image + prompt) waiting to be sent.
    fun tabHasContent(engine: SearchEngine): Boolean =
        preloadedUrls.containsKey(engine) ||
            (engine.aiChatUrl != null && aiAutopostPending.containsKey(engine))

    val AI_AUTOPOST_TAG = "ai-autopost"
    val DIRECT_UPLOAD_TAG = "direct-upload"

    // AI-chat tabs rendered with the desktop UA ship no (or a desktop) viewport
    // meta, so the WebView lays the page out at ~980px and zooms out — a tiny UI.
    // Force device-width so the site's own responsive layout applies (verified
    // on-device: innerWidth 980 → 411, composer back at phone size). Host engines
    // are untouched.
    fun maybeFixAiViewport(view: WebView?, url: String?) {
        if (view == null) return
        val engine = webViews.entries.firstOrNull { it.value === view }?.key ?: return
        if (engine.aiChatUrl == null) return
        view.evaluateJavascript(
            """(function() {
                var m = document.querySelector('meta[name=viewport]');
                if (m && (m.content || '').indexOf('device-width') >= 0) return;
                if (!m) {
                    m = document.createElement('meta');
                    m.name = 'viewport';
                    document.head.appendChild(m);
                }
                m.content = 'width=device-width, initial-scale=1';
            })()""",
            null,
        )
    }

    // AI tab injection, called from EVERY WebViewClient that can be attached to a
    // tab (the factory client and both dark-mode swap clients) — each
    // onPageFinished gets an attempt; the script's window.__stAutopost flag keeps
    // it to one run per document, and the payload is consumed only on "sent".
    fun maybeInjectAiAutopost(view: WebView?, url: String?) {
        if (view == null || view.tag != AI_AUTOPOST_TAG) return
        val engine = webViews.entries.firstOrNull { it.value === view }?.key ?: return
        val payload = aiAutopostPending[engine] ?: return
        Log.d("AiChat", "Injecting autopost for ${engine.name}")
        view.evaluateJavascript(
            AiChatUploader.autopostScript(engine, payload.first, payload.second),
            null,
        )
    }
    
    // Update User Agent dynamically when desktop mode changes for a specific engine
    // This is now handled in the AndroidView update block or individual engine effects
    // BUT we need to force reload if the state changes.
    LaunchedEffect(desktopModeEngines) {
        webViews.forEach { (engine, wv) ->
             // isDesktop() includes Brave Leo's always-desktop requirement, so
             // toggling desktop mode can't strip its UA (which would reload it
             // into the composer-less mobile /ask).
             val wantsDesktop = isDesktop(engine)
             val newUserAgent = if (wantsDesktop) {
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            } else {
                "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            }

            if (wv.settings.userAgentString != newUserAgent) {
                wv.settings.userAgentString = newUserAgent
                wv.reload()
                android.util.Log.d("CircleToSearch", "Desktop mode changed for $engine - Reloaded")
            }
        }
    }
    
    // Update WebViews when dark mode changes
    LaunchedEffect(isDarkMode) {
        webViews.forEach { (engine, wv) ->
            try {
                // Update WebViewClient for dark mode. AI-chat tabs (aiChatUrl !=
                // null) never get the invert CSS — they have their own dark theme
                // and inverting turns it light.
                applyCtsDark(wv, engine.aiChatUrl == null)
                wv.reload()
                android.util.Log.d("CircleToSearch", "Dark mode changed to: $isDarkMode - Reloaded WebViews")
            } catch (e: Exception) {
                android.util.Log.e("CircleToSearch", "Error updating dark mode", e)
            }
        }
    }
    
    // Bottom Sheet State
    val scaffoldState = androidx.compose.material3.rememberBottomSheetScaffoldState(
        bottomSheetState = androidx.compose.material3.rememberStandardBottomSheetState(
            initialValue = androidx.compose.material3.SheetValue.Hidden,
            skipHiddenState = false
        )
    )

    // Drawing State
    val currentPathPoints = remember { mutableStateListOf<Offset>() }
    // Pulse: a drag draws a rectangle instead of a free circle (kept between searches)
    val rectDraw = false
    // Glow is motion-bound: it stays lit while the finger moves, then on pause
    // drains away starting from the TAIL (oldest glow) toward the fingertip —
    // each tail segment starts dying first, every newer segment 60ms later, so
    // the glow visibly recedes instead of vanishing all at once.
    var lastPathMoveAt by remember { mutableStateOf(0L) }
    var glowPauseMs by remember { mutableStateOf(0L) }
    LaunchedEffect(currentPathPoints.isNotEmpty()) {
        if (currentPathPoints.isNotEmpty()) {
            glowPauseMs = 0L
            if (!visualSearchOff) CtsYandexMatches.warm()
            while (currentPathPoints.isNotEmpty()) {
                val elapsed = android.os.SystemClock.uptimeMillis() - lastPathMoveAt
                glowPauseMs = if (elapsed <= 150L) 0L else elapsed - 150L
                delay(32L)
            }
        }
    }
    
    // Selection State
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSearching by remember { mutableStateOf(false) }
    var selectionRect by remember { mutableStateOf<Rect?>(null) }
    val selectionAnim = remember { androidx.compose.animation.core.Animatable(0f) }
    // a photo opened from CTS's own home comes in as the screen: it is searched whole too
    val openedFromHome = remember(capturedScreenshot) { CtsAsk.whole }
    LaunchedEffect(capturedScreenshot) {
        if (CtsAsk.whole && capturedScreenshot != null) { CtsAsk.whole = false; kotlinx.coroutines.delay(200); uploadedImage = capturedScreenshot }
    }
    var wordSelected by remember { mutableStateOf(false) }
    // the question typed on the bottom line: kept here so the sheet opening or the layout changing never wipes it, and the whole-picture search waits while it is written
    var typed by remember { mutableStateOf("") }
    // an opened photo is never searched by itself: a part is picked (circle, a word, a drag over text) or it is tapped twice for the whole picture

    // Translator overlay mode: Circle to Search chrome hidden, the frozen screenshot
    // stays visible as the backdrop under the module's scan/result overlays.
    var isTranslatorMode by remember { mutableStateOf(false) }
    // Lens-like translation over the screen (the lines painted over in place); null while it is not open
    var liveTranslate by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    // Instant OCR over the screenshot: scan animation boxes while recognizing, then the
    // recognized source words — tap a word to select and copy (original text, no translation).
    var instantWords by remember { mutableStateOf<ImageWordSelection?>(null) }
    var instantRegions by remember { mutableStateOf<DetectedRegions?>(null) }
    // OCR finished with no words (plan failed / nothing recognized): stop the scan
    // animation instead of breathing over the image forever.
    var instantOcrDone by remember { mutableStateOf(false) }
    // A word selection in the instant-OCR overlay hides the bottom bar; tapping outside the
    // text clears the selection and the bar comes back.
    // Bumped to force the word overlay to drop its selection — text selection and a drawn
    // circle are mutually exclusive, so completing a circle clears any active selection.
    var wordSelectionClearSignal by remember { mutableStateOf(0) }
    // A degenerate stroke (long-press drift, flat line) mapped into image space: handed to
    // the word overlay to select the words under it instead of cropping a useless image.
    var pendingWordSelectRegion by remember { mutableStateOf<android.graphics.Rect?>(null) }
    // a quick tap picks nothing now, so the things a tap used to pick are no longer looked for or marked (that pass cost time on every capture)
    val objectBoxes = emptyList<android.graphics.Rect>()

    // Live "already extracted this capture" marker so the SmartScan pass below runs
    // once per canvas image, not on every recomposition.
    var lastScanGeneration by remember { mutableStateOf(-1) }

    // SmartScan auto-pass: when the instant OCR for the current capture completes, run
    // the entity extraction over the ALREADY-recognized words — no second OCR pass and
    // no extra scan animation; the chips simply appear when the OCR animation finishes.
    // Pure regex over the word text, fast enough to run inline on the main thread.
    LaunchedEffect(instantWords, entityScanGeneration) {
        val sourceWords = instantWords?.sourceWords ?: return@LaunchedEffect
        if (lastScanGeneration == entityScanGeneration) return@LaunchedEffect
        lastScanGeneration = entityScanGeneration
        val entities = mutableListOf<SmartEntity>()

        val urlRegex = CTS_URL_RE
        val emailRegex = android.util.Patterns.EMAIL_ADDRESS.toRegex()
        val phoneRegexLine = Regex("""(\+?[\d\s\-\(\)]{9,20})""")
        val upiRegex = Regex("""[a-zA-Z0-9.\-_]{2,256}@[a-zA-Z]{2,64}""")

        // Group recognized words into lines; phone matches map into
        // the line's union bounds by character ratio, like before.
        sourceWords.groupBy { it.lineIndex }.forEach { (_, lineWords) ->
            val lineText = CtsLinkFix.fix(lineWords.joinToString(" ") { it.text })
            var left = Float.MAX_VALUE
            var top = Float.MAX_VALUE
            var right = -Float.MAX_VALUE
            var bottom = -Float.MAX_VALUE
            lineWords.forEach { w ->
                left = min(left, w.bounds.cx - w.bounds.width / 2f)
                top = min(top, w.bounds.cy - w.bounds.height / 2f)
                right = max(right, w.bounds.cx + w.bounds.width / 2f)
                bottom = max(bottom, w.bounds.cy + w.bounds.height / 2f)
            }
            phoneRegexLine.findAll(lineText).forEach { match ->
                val phoneCandidate = match.value.trim()
                if (ctsLooksPhone(lineText, match.range, phoneCandidate)) {
                    val startIdx = match.range.first
                    val endIdx = match.range.last + 1
                    val ratioStart = startIdx.toFloat() / lineText.length.coerceAtLeast(1)
                    val ratioEnd = endIdx.toFloat() / lineText.length.coerceAtLeast(1)
                    val entityBounds = android.graphics.RectF(
                        left + (ratioStart * (right - left)),
                        top,
                        left + (ratioEnd * (right - left)),
                        bottom
                    )
                    if (CtsOpt.phoneChips) entities.add(SmartEntity.Phone(phoneCandidate, entityBounds, context.getString(R.string.cts_entity_type_phone)))
                }
            }
        }
        sourceWords.forEach { word ->
            val txt = word.text.trim()
            val wordBounds = android.graphics.RectF(
                word.bounds.cx - word.bounds.width / 2f,
                word.bounds.cy - word.bounds.height / 2f,
                word.bounds.cx + word.bounds.width / 2f,
                word.bounds.cy + word.bounds.height / 2f
            )
            if (emailRegex.matches(txt)) entities.add(SmartEntity.Email(txt, wordBounds, context.getString(R.string.cts_entity_type_email)))
            else if (upiRegex.matches(txt)) entities.add(SmartEntity.Upi(txt, wordBounds, context.getString(R.string.cts_entity_type_upi)))
            else if (urlRegex.matches(txt) && !ctsLooksLikeFileName(txt)) entities.add(ctsUrlEntity(txt, wordBounds, context.getString(R.string.cts_entity_type_link), screen = uploadedImage == null))
        }
        detectedEntities = entities
    }

    // Circle-draw gesture handlers, shared by the drag-detector wrapper above the drawing
    // layer (see "Circle-draw gestures" below). Plain drags draw; handle grabs and taps are
    // claimed by the word overlay (child, seen first) so text selection keeps priority.
    fun beginCircleDrag(offset: Offset) {
        val rect = selectionRect
        if (rect != null && selectionAnim.value == 1f) {
            val handleSize = 64f // px for hit testing
            val tl = Offset(rect.left.toFloat(), rect.top.toFloat())
            val tr = Offset(rect.right.toFloat(), rect.top.toFloat())
            val bl = Offset(rect.left.toFloat(), rect.bottom.toFloat())
            val br = Offset(rect.right.toFloat(), rect.bottom.toFloat())

            when {
                (offset - tl).getDistance() < handleSize -> { isResizing = true; activeHandle = "tl" }
                (offset - tr).getDistance() < handleSize -> { isResizing = true; activeHandle = "tr" }
                (offset - bl).getDistance() < handleSize -> { isResizing = true; activeHandle = "bl" }
                (offset - br).getDistance() < handleSize -> { isResizing = true; activeHandle = "br" }
                else -> { isResizing = false; activeHandle = null }
            }

            if (isResizing) return
        }

        // Clear previous state if starting new draw
        currentPathPoints.clear()
        currentPathPoints.add(offset)
        lastPathMoveAt = android.os.SystemClock.uptimeMillis()
        glowPauseMs = 0L
        selectionRect = null
        scope.launch { selectionAnim.snapTo(0f) }
        // Text selection and drawing are exclusive from the first moment of the gesture:
        // drop any active selection as soon as the user starts drawing, not when the
        // circle completes.
        if (wordSelected) wordSelectionClearSignal++
    }

    fun moveCircleDrag(change: PointerInputChange) {
        if (isResizing && activeHandle != null) {
            val rect = selectionRect ?: return
            val pos = change.position
            val newRect = android.graphics.Rect(rect)
            when (activeHandle) {
                "tl" -> { newRect.left = pos.x.toInt(); newRect.top = pos.y.toInt() }
                "tr" -> { newRect.right = pos.x.toInt(); newRect.top = pos.y.toInt() }
                "bl" -> { newRect.left = pos.x.toInt(); newRect.bottom = pos.y.toInt() }
                "br" -> { newRect.right = pos.x.toInt(); newRect.bottom = pos.y.toInt() }
            }
            // Basic validation (min size)
            if (newRect.width() > 20 && newRect.height() > 20) {
                selectionRect = newRect
            }
        } else {
            // Movement keeps the glow lit, even below the decimation threshold.
            lastPathMoveAt = android.os.SystemClock.uptimeMillis()
            // Thin dense pointer samples (~2.5px): Catmull-Rom smoothing in the
            // canvas fills the gaps, so this only cuts jitter without hurting shapes.
            val last = currentPathPoints.lastOrNull()
            if (rectDraw && currentPathPoints.isNotEmpty()) {
                // rectangle mode: the frame from where the finger went down to where it is now
                val s0 = currentPathPoints.first(); val p = change.position
                currentPathPoints.clear()
                currentPathPoints.addAll(listOf(s0, Offset(p.x, s0.y), p, Offset(s0.x, p.y), s0))
            } else if (last == null || (change.position - last).getDistance() > 2.5f) {
                currentPathPoints.add(change.position)
            }
        }
    }

    /** A double tap selects the whole capture and searches it. */
    fun selectWhole() {
        val bmp = screenshot ?: return
        val viewW = if (canvasSizePx.width > 0) canvasSizePx.width else bmp.width
        val viewH = if (canvasSizePx.height > 0) canvasSizePx.height else bmp.height
        val t = fitMapping(viewW.toFloat(), viewH.toFloat(), bmp.width.toFloat(), bmp.height.toFloat())
        selectionRect = Rect(t.mapX(0f).toInt().coerceAtLeast(0), t.mapY(0f).toInt().coerceAtLeast(0),
            t.mapX(bmp.width.toFloat()).toInt().coerceAtMost(viewW), t.mapY(bmp.height.toFloat()).toInt().coerceAtMost(viewH))
        currentPathPoints.clear()
        if (wordSelected) wordSelectionClearSignal++
        selectedBitmap = bmp
        isSearching = true
        scope.launch { selectionAnim.snapTo(0f); selectionAnim.animateTo(1f, tween(500)) }
    }

    /** One tap on a thing of the capture selects it (its box, a little wider) and searches it. */
    fun selectObjectAt(o: Offset, strict: Boolean = false): Boolean {
        val bmp = screenshot ?: return false
        val viewW = if (canvasSizePx.width > 0) canvasSizePx.width else bmp.width
        val viewH = if (canvasSizePx.height > 0) canvasSizePx.height else bmp.height
        val t = fitMapping(viewW.toFloat(), viewH.toFloat(), bmp.width.toFloat(), bmp.height.toFloat())
        val ix = t.unmapX(o.x); val iy = t.unmapY(o.y)
        // Pulse: a tap off the text picks a picture: the thing under the finger, else a square around it
        val half = (with(density) { 70.dp.toPx() } / t.scale).toInt()
        // a tap on or near text stays the text's (it selects the word, with copy and the other text actions)
        val near = with(density) { 20.dp.toPx() } / t.scale
        if (instantWords?.sourceWords.orEmpty().any { w -> ix >= w.bounds.left - near && ix <= w.bounds.right + near && iy >= w.bounds.top - near && iy <= w.bounds.bottom + near }) return false
        // the rectangle the tap is in (card, picture, button) first, then a thing that stands out, then a square around the finger
        // a single tap ([strict]) picks only a thing the object finder marked (the soft highlight shows them); any drawn box or card
        // under the finger is no longer taken by itself — that is circled, so a tap never grabs an area out of the blue
        val found = if (strict) com.umutk.pulse.extras.cts.utils.ObjectRegions.at(objectBoxes, ix.toInt(), iy.toInt())
            else com.umutk.pulse.extras.cts.utils.ObjectRegions.rectAt(bmp, ix.toInt(), iy.toInt())
                ?: com.umutk.pulse.extras.cts.utils.ObjectRegions.at(objectBoxes, ix.toInt(), iy.toInt())
        // a single tap only picks a thing that is really there (a picture, a card, a box); the square around the finger is for the other callers
        if (found == null && strict) return false
        val box = found
            ?: android.graphics.Rect((ix.toInt() - half).coerceAtLeast(0), (iy.toInt() - half).coerceAtLeast(0),
                (ix.toInt() + half).coerceAtMost(bmp.width), (iy.toInt() + half).coerceAtMost(bmp.height))
        if (box.width() < 4 || box.height() < 4) return false
        val pad = 14
        selectionRect = Rect(
            (t.mapX(box.left.toFloat()) - pad).toInt().coerceAtLeast(0), (t.mapY(box.top.toFloat()) - pad).toInt().coerceAtLeast(0),
            (t.mapX(box.right.toFloat()) + pad).toInt().coerceAtMost(viewW), (t.mapY(box.bottom.toFloat()) + pad).toInt().coerceAtMost(viewH),
        )
        currentPathPoints.clear()
        if (wordSelected) wordSelectionClearSignal++
        selectedBitmap = ImageUtils.cropBitmap(bmp, box)
        // the search starts with the tap; the frame draws itself meanwhile
        isSearching = true
        scope.launch {
            selectionAnim.snapTo(0f)
            selectionAnim.animateTo(1f, tween(600))
        }
        return true
    }

    fun endCircleDrag() {
        val bmp = screenshot
        // View size in px — with no bitmap the old behavior (degenerate rect) is kept.
        val viewW = bmp?.let { if (canvasSizePx.width > 0) canvasSizePx.width else it.width } ?: 0
        val viewH = bmp?.let { if (canvasSizePx.height > 0) canvasSizePx.height else it.height } ?: 0
        if (isResizing) {
            isResizing = false
            activeHandle = null
            // Update cropped bitmap after resize. selectionRect is screen-space; map it into
            // image space first (the Fit display may letterbox/scale the bitmap).
            if (bmp != null && selectionRect != null) {
                val t = fitMapping(viewW.toFloat(), viewH.toFloat(), bmp.width.toFloat(), bmp.height.toFloat())
                selectedBitmap = ImageUtils.cropBitmap(bmp, fitCrop(selectionRect!!, t, bmp.width, bmp.height))
            }
        } else if (currentPathPoints.isNotEmpty()) {
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = Float.MIN_VALUE
            var maxY = Float.MIN_VALUE
            currentPathPoints.forEach { p ->
                minX = kotlin.math.min(minX, p.x)
                minY = kotlin.math.min(minY, p.y)
                maxX = kotlin.math.max(maxX, p.x)
                maxY = kotlin.math.max(maxY, p.y)
            }

            // Degenerate strokes — a long-press that drifted past slop, or a flat
            // horizontal line — crop into a uselessly thin image. Select the words under
            // the stroke instead of searching. Checked on the RAW bounds (the +border
            // rect below inflates a hairline stroke into something word-sized).
            val rawW = maxX - minX
            val rawH = maxY - minY
            val minDim = with(density) { 16.dp.toPx() }
            // a thin stroke over text selects that text; any other small stroke is grown into a square picture around it
            val degenerate = bmp != null && instantWords != null && (rawH < minDim || rawW < minDim)
            if (!degenerate && (rawW < minDim * 4 || rawH < minDim * 4)) {
                val grow = minDim * 4
                val cx = (minX + maxX) / 2f; val cy = (minY + maxY) / 2f
                val hw = kotlin.math.max(rawW, grow) / 2f; val hh = kotlin.math.max(rawH, grow) / 2f
                minX = cx - hw; maxX = cx + hw; minY = cy - hh; maxY = cy + hh
            }
            if (degenerate && bmp != null) {
                currentPathPoints.clear() // Hide the drawn stroke
                val t = fitMapping(viewW.toFloat(), viewH.toFloat(), bmp.width.toFloat(), bmp.height.toFloat())
                val pad = with(density) { 8.dp.toPx() }
                pendingWordSelectRegion = android.graphics.Rect(
                    t.unmapX(minX - pad).toInt().coerceIn(0, bmp.width),
                    t.unmapY(minY - pad).toInt().coerceIn(0, bmp.height),
                    t.unmapX(maxX + pad).toInt().coerceIn(0, bmp.width),
                    t.unmapY(maxY + pad).toInt().coerceIn(0, bmp.height),
                )
            } else {
                val border = 20
                val rect = android.graphics.Rect(
                    (minX - border).toInt().coerceAtLeast(0),
                    (minY - border).toInt().coerceAtLeast(0),
                    (maxX + border).toInt().coerceAtMost(viewW),
                    (maxY + border).toInt().coerceAtMost(viewH)
                )

                // Pulse: an area with text in it is a text search (its words are picked and searched, the copy menu stays), not a picture search
                // the words whose middle is inside what was drawn (the circle itself, not only its box)
                val drawn = currentPathPoints.toList()
                fun insideDrawn(x: Float, y: Float): Boolean {
                    if (drawn.size < 3) return true
                    var inside = false; var j = drawn.size - 1
                    for (i in drawn.indices) {
                        val a = drawn[i]; val b = drawn[j]
                        if ((a.y > y) != (b.y > y) && x < (b.x - a.x) * (y - a.y) / ((b.y - a.y).takeIf { it != 0f } ?: 1e-3f) + a.x) inside = !inside
                        j = i
                    }
                    return inside
                }
                var textShare = 0f
                val wordsIn = if (bmp != null && rect.width() > 10 && rect.height() > 10) instantWords?.let { iw ->
                    val t = fitMapping(viewW.toFloat(), viewH.toFloat(), bmp.width.toFloat(), bmp.height.toFloat())
                    val l = t.unmapX(rect.left.toFloat()); val r = t.unmapX(rect.right.toFloat())
                    val tp = t.unmapY(rect.top.toFloat()); val bt = t.unmapY(rect.bottom.toFloat())
                    val inW = iw.sourceWords.filter { w -> w.bounds.cx in l..r && w.bounds.cy in tp..bt && insideDrawn(t.mapX(w.bounds.cx), t.mapY(w.bounds.cy)) }
                    // how much of the drawn area is text: a picture with a caption stays a picture search
                    val area = ((r - l) * (bt - tp)).coerceAtLeast(1f)
                    textShare = inW.sumOf { w -> ((w.bounds.right - w.bounds.left) * (w.bounds.bottom - w.bounds.top)).toDouble() }.toFloat() / area
                    inW
                }.orEmpty() else emptyList()
                // text only when the drawing is mostly over text; any picture (or a frame drawn in rectangle mode over a picture) is searched as a picture
                if (wordsIn.sumOf { it.text.count { ch -> ch.isLetterOrDigit() } } >= 2 && textShare >= (if (rectDraw) .45f else .3f)) {
                    currentPathPoints.clear()
                    pendingWordSelectRegion = android.graphics.Rect(
                        wordsIn.minOf { it.bounds.left }.toInt(), wordsIn.minOf { it.bounds.top }.toInt(),
                        wordsIn.maxOf { it.bounds.right }.toInt(), wordsIn.maxOf { it.bounds.bottom }.toInt(),
                    )
                } else if (rect.width() > 10 && rect.height() > 10) {
                    selectionRect = rect
                    currentPathPoints.clear() // Hide the drawn circle
                    if (bmp != null) {
                        val t = fitMapping(viewW.toFloat(), viewH.toFloat(), bmp.width.toFloat(), bmp.height.toFloat())
                        selectedBitmap = ImageUtils.cropBitmap(bmp, fitCrop(rect, t, bmp.width, bmp.height))
                    }
                    scope.launch {
                        selectionAnim.animateTo(1f, tween(600))
                        isSearching = true
                    }
                }
            }
        }
    }

    // Lifecycle reset: When screenshot changes, reset selection and modes
    LaunchedEffect(screenshot) {
        if (screenshot != null) {
            selectionRect = null
            selectedBitmap = null
            isSearching = false
            currentPathPoints.clear()
            pendingWordSelectRegion = null
            selectionAnim.snapTo(0f)
            // The canvas image changed: drop entities extracted for the previous image and
            // invalidate any extraction still in flight.
            detectedEntities = emptyList()
            isExtractingEntities = false
            entityScanGeneration = entityScanGeneration + 1
            if (isTranslatorMode) isTranslatorMode = false
        }
    }
    
    
    // searchEngines moved to top
    // val searchEngines = SearchEngine.values()

    // Gradient Animation
    val alphaAnim by animateFloatAsState(
        targetValue = if (screenshot != null) 1f else 0f,
        animationSpec = tween(1000), label = "alpha"
    )

    // Auto-scan entire screenshot for QR codes when it arrives
    LaunchedEffect(screenshot) {
        android.util.Log.d("CircleToSearch", "Auto-scan Effect: screenshot=${screenshot != null}")
        if (screenshot != null) {
            // an opened photo: its words are read first, the code search waits for them (both at once made the photo slow to answer)
            if (openedFromHome || uploadedImage != null) kotlinx.coroutines.withTimeoutOrNull(5000) {
                delay(60)
                androidx.compose.runtime.snapshotFlow { instantOcrDone }.first { it }
            }
            val found = withContext(Dispatchers.Default) {
                android.util.Log.d("CircleToSearch", "Auto-scan starting...")
                // a whole screen of text gives false 1D barcodes ("00854283" from lines of text): there only 2D codes and long product codes count;
                // a part picked by hand is read for every kind
                val photo = openedFromHome || uploadedImage != null
                val res = QrScanner.scanBitmapAll(screenshot!!).filter { r ->
                    (photo && r.format in setOf(com.google.zxing.BarcodeFormat.CODE_128) && r.rawText.length >= 8) || r.format == null || r.format in setOf(com.google.zxing.BarcodeFormat.QR_CODE, com.google.zxing.BarcodeFormat.DATA_MATRIX,
                        com.google.zxing.BarcodeFormat.AZTEC, com.google.zxing.BarcodeFormat.PDF_417) ||
                        (r.format in setOf(com.google.zxing.BarcodeFormat.EAN_13, com.google.zxing.BarcodeFormat.UPC_A) && r.rawText.length >= 12)
                }
                android.util.Log.d("CircleToSearch", "Auto-scan finished: found ${res.size} codes")
                res
            }
            detectedQrCodes = found
            // the code found shows only as the chip at the top (tapped, it opens); no window comes up by itself over the results
        } else {
            detectedQrCodes = emptyList()
        }
    }

    // Pulse: the part that was picked is read for a code too, enlarged when small (a code too small on the whole screen is found here)
    LaunchedEffect(selectedBitmap) {
        val crop = selectedBitmap ?: return@LaunchedEffect
        val found = withContext(Dispatchers.Default) {
            runCatching {
                val k = if (crop.width < 900) (900f / crop.width).coerceAtMost(4f) else 1f
                val src = if (k > 1f) android.graphics.Bitmap.createScaledBitmap(crop, (crop.width * k).toInt(), (crop.height * k).toInt(), true) else crop
                QrScanner.scanBitmapAll(src).map { it.copy(bounds = null) }
            }.getOrDefault(emptyList())
        }
        val known = detectedQrCodes.map { it.rawText }.toSet()
        val fresh = found.filter { it.rawText !in known }
        if (fresh.isNotEmpty()) detectedQrCodes = detectedQrCodes + fresh
    }

    // Instant OCR: recognize the screenshot's words as soon as it arrives (module
    // pipeline, no translation) — shown as tappable words over the frozen capture.
    // Keyed on [ocrScanGeneration] too: picking different OCR languages re-runs the
    // recognition over the same capture with the new whitelist.
    LaunchedEffect(screenshot, ocrScanGeneration) {
        instantWords = null
        instantRegions = null
        instantOcrDone = false
        wordSelected = false
        val bmp = screenshot ?: return@LaunchedEffect
        // A pre-scan that started BEFORE the last language change ran under the
        // previous whitelist; InstantOcrStore already filters those out in stateFor(),
        // so a null here means "scan inline with the current languages".
        val preScan = InstantOcrStore.stateFor(bmp)
        if (preScan == null) {
            // No capture-time scan runs for this image (gallery pick, assistant
            // capture): scan here, exactly as before.
            val output = InstantOcrScanner.scan(context, bmp) { instantRegions = it }
            // the picture stays as it was opened: it is never turned by a guess from its text (that turned photos and their words the wrong way)
            instantWords = output?.words
            instantOcrDone = true
        } else {
            // Adopt the capture-time scan: it is already running (started when
            // the screenshot landed, overlapping the overlay launch) — regions
            // stream in for the scan animation, words land at completion. Never
            // start a second scan over the same image.
            while (true) {
                if (instantRegions == null) {
                    preScan.regions?.let { instantRegions = it }
                }
                val words = preScan.words
                if (words != null) {
                    instantWords = words
                    instantOcrDone = true
                    break
                }
                if (preScan.done) {
                    // the capture-time scan ended without words (it failed or was cut off by the trigger): the words are read here
                    // once more, so the selectable text is always there over the capture
                    if (instantWords == null) instantWords = InstantOcrScanner.scan(context, bmp) { instantRegions = it }?.words
                    instantOcrDone = true
                    break
                }
                delay(32)
            }
        }
    }

    // the lines of other alphabets (Cyrillic, Arabic, Japanese ...) come in a moment after the first words, never under a selection
    LaunchedEffect(screenshot, instantOcrDone) {
        val bmp = screenshot ?: return@LaunchedEffect
        if (!instantOcrDone) return@LaunchedEffect
        val more = InstantOcrScanner.more(context, bmp) ?: return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { wordSelected }.first { !it }
        instantWords = more.words; instantRegions = more.regions
    }

    // The word overlay unmounts in these modes (dropping its selection) - drop ours too so
    // the bottom bar doesn't stay hidden after leaving them.
    LaunchedEffect(isEntityExtractMode, isTranslatorMode) {
        if (isEntityExtractMode || isTranslatorMode) wordSelected = false
    }

    // Same page-background sampling as the visual search sheet, but scoped to the
    // web-search sheet's tab strip so the two sheets never fight over the tint.
    fun sampleWebSearchPageBg(view: WebView?) {
        if (view == null) return
        if (isDarkMode || true) { webSearchPageBg = Color.Black; return }
        val js = "(function(){var b=getComputedStyle(document.body).backgroundColor;" +
            "if(b==='rgba(0, 0, 0, 0)'||b==='transparent'){b=getComputedStyle(document.documentElement).backgroundColor;}" +
            "return b;})()"
        val parse: (String) -> Unit = { raw ->
            val m = Regex("""rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)""").find(raw.trim('"'))
            if (m != null) {
                val a = m.groupValues[4].toFloatOrNull() ?: 1f
                if (a > 0f) {
                    val r = m.groupValues[1].toInt() / 255f
                    val g = m.groupValues[2].toInt() / 255f
                    val b = m.groupValues[3].toInt() / 255f
                    val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
                    webSearchPageBg = if (luminance > 0.88f || luminance < 0.18f) {
                        Color(red = r, green = g, blue = b)
                    } else {
                        Color.White
                    }
                }
            }
        }
        try {
            view.evaluateJavascript(js) { raw -> parse(raw ?: "") }
            view.postDelayed({
                try { view.evaluateJavascript(js) { raw -> parse(raw ?: "") } } catch (_: Exception) {}
            }, 800L)
        } catch (_: Exception) {}
    }

            // Runs the visual search with the resolved method ("lens" or "multi").
            suspend fun runVisualSearchNow(method: String) {
                val bmp = selectedBitmap ?: return
                isLoading = true

                if (method == "lens") {
                    // Save to cache and launch Lens
                    val path = ImageUtils.saveBitmap(context, bmp)
                    val uri = android.net.Uri.fromFile(java.io.File(path))

                    val result = searchWithGoogleLens(uri, context)
                    when (result) {
                        com.umutk.pulse.extras.cts.ui.components.LensLaunchResult.LAUNCHED_DIRECTLY -> {
                            // Lens launched directly — safe to dismiss the overlay.
                            // Lens is launching on top: stop close from reordering
                            // the previous app back over it.
                            CircleToSearchAccessibilityService.instance?.suppressNextReturnToApp()
                            onClose()
                            return
                        }
                        com.umutk.pulse.extras.cts.ui.components.LensLaunchResult.LAUNCHED_VIA_CHOOSER -> {
                            // Chooser shown — overlay must stay open, user picks the app
                            isLoading = false
                            return
                        }
                        com.umutk.pulse.extras.cts.ui.components.LensLaunchResult.FAILED -> {
                            // Fallback to multi-search
                            android.util.Log.e("CircleToSearch", "Google Lens launch failed, falling back to multi-search")
                        }
                    }
                }

                // Multi-Search Mode: reveal at the half (peek) height, not
                // fully expanded — the user can swipe up for more.
                scope.launch { scaffoldState.bottomSheetState.partialExpand() }

                // Every engine is direct-delivery now: the encoded image goes into
                // the payload map and each tab gets a direct-upload marker that the
                // factory replaces with a generated same-origin upload page (image
                // search engines) or the engine's real chat page + autopost (AI
                // engines). No image host is involved anywhere. The prompt is read
                // once per circle: an edit applies from the next circle onward.
                aiImage = bmp; aiTab = true
                // a picture search replaces a text search left open
                webSearchEngine = null; webSearchQuery = null; webSelBounds = null; webSheetTop = null
                val encodedImage = withContext(Dispatchers.IO) { ImageSearchUploader.encode(bmp) }
                searchEngines.forEach { engine ->
                    if (!aiAutopostPending.containsKey(engine)) {
                        aiAutopostPending[engine] = encodedImage to uiPreferences.getAiPrompt(engine)
                    }
                }

                // Generate tab targets for every engine (lightweight ops).
                searchEngines.forEach { engine ->
                    if (!preloadedUrls.containsKey(engine)) {
                        preloadedUrls[engine] = "direct-upload:${engine.name}"
                    }
                }

                // Tab targets are direct-upload markers now — searchUrl stays null
                // (the per-tab menus use the WebView's live URL instead).

                // SMART LOADING SEQUENCE
                // Snapshot which engines auto-load this session — engines with
                // preloading off stay on the manual placeholder until the user
                // loads them, even if the preference flips mid-session.
                autoLoadEngines = searchEngines.filter { preloadEnabled[it] ?: true }.toSet()

                // First, ensure selected engine is initialized
                if (!aiTab && selectedEngine in autoLoadEngines && !initializedEngines.contains(selectedEngine)) {
                    initializedEngines.add(selectedEngine)
                }
                // "All": the four engines of the first tab load at once
                if (gridMode) searchEngines.take(4).forEach { e -> if (!initializedEngines.contains(e)) initializedEngines.add(e) }

                isLoading = false

                // the other engines are not loaded behind the first page any more (each was a full image-search page drawing unseen,
                // which made the results stutter): a tab loads when it is opened
            }

            // Skip when this capture+method already ran (each bitmap+method pair
            // executes exactly once — re-entry comes from the ask-mode confirm).
            fun shouldRunVisualSearch(method: String): Boolean {
                if (lastRanBitmap === selectedBitmap && lastRanMethod == method) return false
                lastRanBitmap = selectedBitmap
                lastRanMethod = method
                return true
            }

    // Privacy web-search WebView: lean settings, and third-party cookies refused so ad
    // networks riding on result pages can't track across engines.
    fun createPrivacyWebView(ctx: android.content.Context): WebView {
        return WebView(ctx).apply {
            // always black from the first frame: the page is asked for its own dark theme, and stays hidden until it has painted (no white flash)
            setBackgroundColor(android.graphics.Color.BLACK); ctsDarkStart(this); applyCtsDark(this, true, reload = false)
            alpha = 0f
            postDelayed({ animate().alpha(1f).setDuration(120).start() }, 2500)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
                userAgentString =
                    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            }
            isVerticalScrollBarEnabled = false
            /** Opens inside this results WebView — the default for menu opens. */
            fun openInWebView(url: String) {
                loadUrl(url)
            }
            // Browser-style long-press menu on links and images, positioned at the pressed
            // point. The focused node (anchor URL, link text, image source) resolves
            // asynchronously via requestFocusNodeHref. Plain text falls through so the page's
            // own text selection keeps working. Shared helpers live at screen scope.
            var touchX = 0f
            var touchY = 0f
            setOnTouchListener { v, event ->
                touchX = event.x
                touchY = event.y
                // every new finger keeps the page: the Compose host must not hold the previous gesture's lock,
                // otherwise the second scroll only worked after a tap
                when (event.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN -> { v.parent?.requestDisallowInterceptTouchEvent(true); if (!v.hasFocus()) v.requestFocus() }
                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }

            setOnLongClickListener {
                val hit = hitTestResult
                if (hit.type == android.webkit.WebView.HitTestResult.UNKNOWN_TYPE ||
                    hit.type == android.webkit.WebView.HitTestResult.EDIT_TEXT_TYPE
                ) {
                    return@setOnLongClickListener false
                }
                val msg = android.os.Message()
                msg.target = android.os.Handler(android.os.Looper.getMainLooper()) { m ->
                    val b = m.data
                    val linkUrl = b?.getString("url")
                    val imageUrl = b?.getString("src") ?: hit.extra
                    val linkText = b?.getString("title")
                    val actions = mutableListOf<Pair<String, () -> Unit>>()
                    if (!imageUrl.isNullOrBlank() && imageUrl != linkUrl) {
                        val img = imageUrl
                        actions += ctx.getString(R.string.cts_web_menu_open_image) to { openInWebView(img) }
                        actions += ctx.getString(R.string.cts_web_menu_copy_image) to { copyText(img) }
                        actions += ctx.getString(R.string.cts_web_menu_save_image) to { downloadImage(img, settings.userAgentString) }
                    }
                    if (!linkUrl.isNullOrBlank()) {
                        val lnk = linkUrl
                        actions += ctx.getString(R.string.cts_web_menu_open_link) to { openInWebView(lnk) }
                        actions += ctx.getString(R.string.cts_web_menu_copy_link) to { copyText(lnk) }
                        if (!linkText.isNullOrBlank()) {
                            actions += ctx.getString(R.string.cts_web_menu_copy_link_text) to { copyText(linkText) }
                        }
                        actions += ctx.getString(R.string.cts_web_menu_share) to { shareUrl(lnk) }
                        actions += ctx.getString(R.string.cts_web_menu_open_browser) to { openExternally(lnk) }
                    }
                    if (actions.isNotEmpty()) {
                        showWebViewMenu(this, touchX.toInt(), touchY.toInt(), actions) { url -> openInWebView(url) }
                    }
                    true
                }
                requestFocusNodeHref(msg)
                true
            }

            // The tab strip tints itself to the loaded page's background.
            webViewClient = object : android.webkit.WebViewClient() {
                // its first lines are up: shown now, not when the last advert has loaded
                override fun onPageCommitVisible(view: WebView?, url: String?) {
                    super.onPageCommitVisible(view, url)
                    view?.postDelayed({ view.animate().alpha(1f).setDuration(120).start() }, 120)
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    sampleWebSearchPageBg(view)
                    view?.evaluateJavascript(CTS_ANNOY_JS, null)
                    view?.evaluateJavascript(CTS_AMOLED_JS, null)
                    view?.postDelayed({ view.animate().alpha(1f).setDuration(120).start() }, 150)
                }
            }
            com.umutk.pulse.extras.cts.CtsCookies.attach(this)
        }
    }

    // Helper to create and configure WebView
    fun createWebView(ctx: android.content.Context, engine: SearchEngine): WebView {
        return WebView(ctx).apply {
            if (isDarkMode) { setBackgroundColor(android.graphics.Color.BLACK); ctsDarkStart(this) }
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            
            // Caching & Performance - must be set on WebView directly
            setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
            
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                allowFileAccessFromFileURLs = true
                allowUniversalAccessFromFileURLs = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                
                // Performance & UI
                setRenderPriority(WebSettings.RenderPriority.HIGH)
                
                // Caching for Speed
                cacheMode = WebSettings.LOAD_DEFAULT // Was LOAD_CACHE_ELSE_NETWORK - caused refresh issues
                // the tabs behind the open one draw while hidden, so switching shows a ready page
                offscreenPreRaster = true
                
                // Zoom support
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                
                useWideViewPort = true
                loadWithOverviewMode = true
                
                userAgentString = if (isDesktop(engine)) {
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                } else {
                    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                }

                // AI tabs run their autopost while alpha-0 background preloads are
                // not visible — the default renderer policy throttles offscreen
                // renderers, which froze the automation until the tab was opened.
                // Keep the renderer at important priority so the script completes
                // during the preload itself.
                // every tab loads at full speed in the background (they were throttled while hidden and only finished once opened)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setRendererPriorityPolicy(
                        WebView.RENDERER_PRIORITY_IMPORTANT,
                        false,
                    )
                }

                // Dark Mode - Use CSS injection for universal compatibility
                // Algorithmic darkening alone doesn't work on many websites
                android.util.Log.d("CircleToSearch", "Dark mode enabled: $isDarkMode")
            }

            // UI Tweaks
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false

            // Enable Third-Party Cookies
            com.umutk.pulse.extras.cts.CtsCookies.attach(this)

            // Browser-style long-press menu on links and images, mirroring the privacy
            // webviews. Plain text falls through for the page's own selection handling.
            var menuTouchX = 0f
            var menuTouchY = 0f
            setOnTouchListener { _, event ->
                menuTouchX = event.x
                menuTouchY = event.y
                false
            }

            setOnLongClickListener {
                val hit = hitTestResult
                if (hit.type == android.webkit.WebView.HitTestResult.UNKNOWN_TYPE ||
                    hit.type == android.webkit.WebView.HitTestResult.EDIT_TEXT_TYPE
                ) {
                    return@setOnLongClickListener false
                }
                val msg = android.os.Message()
                msg.target = android.os.Handler(android.os.Looper.getMainLooper()) { m ->
                    val b = m.data
                    val linkUrl = b?.getString("url")
                    val imageUrl = b?.getString("src") ?: hit.extra
                    val linkText = b?.getString("title")
                    val actions = mutableListOf<Pair<String, () -> Unit>>()
                    if (!imageUrl.isNullOrBlank() && imageUrl != linkUrl) {
                        val img = imageUrl
                        actions += ctx.getString(R.string.cts_web_menu_open_image) to { loadUrl(img) }
                        actions += ctx.getString(R.string.cts_web_menu_copy_image) to { copyText(img) }
                        actions += ctx.getString(R.string.cts_web_menu_save_image) to { downloadImage(img, settings.userAgentString) }
                    }
                    if (!linkUrl.isNullOrBlank()) {
                        val lnk = linkUrl
                        actions += ctx.getString(R.string.cts_web_menu_open_link) to { loadUrl(lnk) }
                        actions += ctx.getString(R.string.cts_web_menu_copy_link) to { copyText(lnk) }
                        if (!linkText.isNullOrBlank()) {
                            actions += ctx.getString(R.string.cts_web_menu_copy_link_text) to { copyText(linkText) }
                        }
                        actions += ctx.getString(R.string.cts_web_menu_share) to { shareUrl(lnk) }
                        actions += ctx.getString(R.string.cts_web_menu_open_browser) to { openExternally(lnk) }
                    }
                    if (actions.isNotEmpty()) {
                        showWebViewMenu(this, menuTouchX.toInt(), menuTouchY.toInt(), actions) { url -> loadUrl(url) }
                    }
                    true
                }
                requestFocusNodeHref(msg)
                true
            }

            // Instrument fetch/XHR so the Lens results RPC (and its status) is
            // visible even when it fails silently. Injected at page start AND
            // finish (start can race the document commit); per-document guard.
            fun installNetDiag(view: WebView) {
                val netJs = """
                    (function() {
                        if (window.__netDiag) return 'already';
                        window.__netDiag = 1;
                        try {
                            var of = window.fetch;
                            window.fetch = function(u, init) {
                                var m = (init && init.method) || 'GET';
                                var url = (typeof u === 'string') ? u : ((u && u.url) || '');
                                console.warn('NET fetch ' + m + ' ' + url.slice(0, 200));
                                return of.apply(this, arguments).then(function(r) {
                                    console.warn('NET fetchdone ' + r.status + ' ' + m + ' ' + url.slice(0, 200));
                                    if (/Validate|qfmetadata|sgasync|httpservice|batchexecute|folsrch|bgasy|\/search\?/.test(url)) {
                                        try {
                                            console.warn('NETBODY_CLONE ' + url.split('?')[0].slice(-70));
                                            r.clone().text().then(function(t) {
                                                var i = t.search(/not associated with your account|No image at the URL|Image not found|Something went wrong/);
                                                if (i >= 0) {
                                                    console.warn('NETBODY_HIT @' + i + '/' + t.length + ' >> ' + t.slice(Math.max(0, i - 150), i + 250));
                                                } else {
                                                    console.warn('NETBODY ' + url.split('?')[0].slice(-70) + ' len=' + t.length + ' head=' + t.slice(0, 200));
                                                }
                                            }).catch(function(e) { console.warn('NETBODY_ERR ' + e); });
                                        } catch (e) { console.warn('NETBODY_ERR ' + e); }
                                    }
                                    return r;
                                }, function(e) {
                                    console.warn('NET fetcherr ' + m + ' ' + url.slice(0, 200) + ' ' + e);
                                    throw e;
                                });
                            };
                            var ox = XMLHttpRequest.prototype.open;
                            var os = XMLHttpRequest.prototype.send;
                            XMLHttpRequest.prototype.open = function(m, u) { this.__dm = m; this.__du = u; return ox.apply(this, arguments); };
                            XMLHttpRequest.prototype.send = function() {
                                var s = this, m = this.__dm, u = this.__du;
                                console.warn('NET xhr ' + m + ' ' + String(u).slice(0, 200));
                                s.addEventListener('loadend', function() {
                                    console.warn('NET xhrdone ' + s.status + ' ' + m + ' ' + String(u).slice(0, 200));
                                    try {
                                        if (/Validate|qfmetadata|sgasync|httpservice|batchexecute|folsrch|bgasy/.test(String(u)) && s.responseText) {
                                            console.warn('NETBODY_XHR ' + String(u).split('?')[0].slice(-70) + ' >> ' + String(s.responseText).slice(0, 400));
                                        }
                                    } catch (e) {}
                                });
                                return os.apply(this, arguments);
                            };
                            return 'installed';
                        } catch (e) { return 'NETDIAG_ERR ' + e; }
                    })()
                """.trimIndent()
                view.evaluateJavascript(netJs) { r ->
                    if (r != null && r != "\"already\"") {
                        android.util.Log.d("LensDiag", "NETDIAG $r")
                    }
                }
            }
            
            applyCtsDark(this, engine.aiChatUrl == null, reload = false)
            webViewClient = object : WebViewClient() {

                // Pulse Browser's ad and tracker list: the result pages load lighter and faster
                override fun shouldInterceptRequest(view: WebView?, request: android.webkit.WebResourceRequest?): android.webkit.WebResourceResponse? {
                    if (com.umutk.pulse.extras.browser.adHost(request?.url?.host)) return android.webkit.WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0)))
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (engine.aiChatUrl == null) view?.evaluateJavascript(CTS_AMOLED_JS, null) else view?.evaluateJavascript(CTS_AI_JS, null)
                    view?.evaluateJavascript(CTS_ANNOY_JS, null)
                }
                
                override fun onReceivedHttpError(
                    view: WebView?,
                    request: android.webkit.WebResourceRequest?,
                    response: android.webkit.WebResourceResponse?
                ) {
                    val host = request?.url?.host ?: ""
                    if (response != null && response.statusCode in 400..599 &&
                        host.contains("google")
                    ) {
                        android.util.Log.e("LensDiag", "HTTP ${response.statusCode} ${response.reasonPhrase} ${request?.url}")
                    }
                }
                
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    samplePageBackgroundColor(view)
                    clearRefreshIfDone(view)
                    // Direct-upload engines: once the results page has replaced the
                    // generated upload page (history grew past it), clear history
                    // and the tag so Back can't re-post the image (guide §4.3).
                    if (view != null && view.tag == DIRECT_UPLOAD_TAG &&
                        view.copyBackForwardList().size > 1
                    ) {
                        view.tag = null
                        view.clearHistory()
                    }
                    maybeFixAiViewport(view, url)
                    maybeInjectAiAutopost(view, url)
                    // Inject dark mode CSS if enabled. AI-chat tabs are skipped:
                    // they theme themselves and the invert hack turns them light.
                    if (engine.aiChatUrl == null) view?.evaluateJavascript(CTS_AMOLED_JS, null) else view?.evaluateJavascript(CTS_AI_JS, null)
                    view?.evaluateJavascript(CTS_ANNOY_JS, null)
                    // an answered banner / check is kept on disk at once
                    com.umutk.pulse.extras.cts.CtsCookies.flush()
                }
            }
            webChromeClient = object : android.webkit.WebChromeClient() {
                // an AI tab that opens its own file picker gets the circled picture at once (no picker): the upload works however the site asks for the file
                override fun onShowFileChooser(wv: WebView?, cb: android.webkit.ValueCallback<Array<android.net.Uri>>?, params: FileChooserParams?): Boolean {
                    val img = aiAutopostPending[engine]?.first ?: return super.onShowFileChooser(wv, cb, params)
                    val ctx = wv?.context ?: return super.onShowFileChooser(wv, cb, params)
                    return runCatching {
                        val f = java.io.File(ctx.cacheDir, "cts_ai_upload.jpg")
                        f.writeBytes(android.util.Base64.decode(img.base64, android.util.Base64.DEFAULT))
                        cb?.onReceiveValue(arrayOf(android.net.Uri.fromFile(f)))
                        Log.d("AiChat", "file chooser answered for ${engine.name}")
                        true
                    }.getOrElse { super.onShowFileChooser(wv, cb, params) }
                }
                override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage?): Boolean {
                    val msg = consoleMessage?.message() ?: return super.onConsoleMessage(consoleMessage)
                    // AI-chat autopost feedback: every AIPOST line is forwarded to
                    // logcat (tag AiChat); "sent" consumes the pending payload so a
                    // later refresh/navigation can never re-send the chat.
                    if (msg.contains("AIPOST[")) {
                        Log.d("AiChat", msg)
                        // Engine names may contain non-word chars ("Duck.ai") —
                        // capture everything up to the closing bracket.
                        Regex("""AIPOST\[([^\]]+)\] sent""").find(msg)?.let { match ->
                            aiAutopostPending.keys
                                .firstOrNull { it.name == match.groupValues[1] }
                                ?.let { aiAutopostPending.remove(it) }
                        }
                    }
                    // Direct-upload pages report their failures through the same
                    // channel (DIRECT[<Engine>] <step>) so logcat tells the story.
                    if (msg.contains("DIRECT[")) {
                        Log.d("DirectUpload", msg)
                    }
                    val isNet = msg.contains("NET ") || msg.contains("NETBODY")
                    val isGoogleSrc = consoleMessage.sourceId()?.contains("google") == true
                    when {
                        consoleMessage.messageLevel() == android.webkit.ConsoleMessage.MessageLevel.ERROR ->
                            android.util.Log.e("LensDiag", "JS $msg @${consoleMessage.sourceId()}:${consoleMessage.lineNumber()}")
                        consoleMessage.messageLevel() == android.webkit.ConsoleMessage.MessageLevel.WARNING && (isNet || isGoogleSrc) ->
                            android.util.Log.w("LensDiag", "JSW $msg")
                    }
                    return super.onConsoleMessage(consoleMessage)
                }
            }
            isNestedScrollingEnabled = true
            setOnTouchListener { v, event ->
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        v.parent.requestDisallowInterceptTouchEvent(true)
                    }
                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                        v.parent.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
    }

    // Back Handler Logic
    BackHandler(enabled = true) {
        if (isTranslatorMode) {
            isTranslatorMode = false
            return@BackHandler
        }
        // picked text (its results sheet already closed by the first back): the second back leaves Circle to Search
        if (wordSelected && selectedBitmap == null) { onClose(); return@BackHandler }
        val currentWebView = webViews[selectedEngine]
        if (currentWebView != null && currentWebView.canGoBack()) {
            currentWebView.goBack()
        } else if (scaffoldState.bottomSheetState.currentValue == androidx.compose.material3.SheetValue.Expanded) {
             scope.launch { scaffoldState.bottomSheetState.partialExpand() }
        } else if (scaffoldState.bottomSheetState.currentValue == androidx.compose.material3.SheetValue.PartiallyExpanded) {
             scope.launch { scaffoldState.bottomSheetState.hide() }
        } else {
            onClose()
        }
    }

    // landscape (a game): the results take the right third at full height (a side pull bar widens them), the rest of the screen stays as it is
    val ctsLand = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(Unit) { CtsOpt.load(context) }
    // landscape: the floating keyboard while typing here (a setting, off by default)
    androidx.compose.runtime.DisposableEffect(ctsLand, CtsOpt.landFloatKb) {
        val on = ctsLand && CtsOpt.landFloatKb
        if (on) com.umutk.pulse.extras.keyboard.KeyboardPrefs.floatSession = true
        onDispose { if (on) com.umutk.pulse.extras.keyboard.KeyboardPrefs.floatSession = false }
    }
    val sheetBody: @Composable () -> Unit = {
                // Bottom Sheet Content (Results)
                // Background tracks the loaded page's own background color so the
                // tab strip matches the webpage instead of Material surface colors.
                Column(
                    modifier = Modifier
                        .then(if (ctsLand) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(800.dp))
                        .background(pageBackgroundColor, if (ctsLand) RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                ) {
                // Drag pill — visual affordance for the half-expanded sheet
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 12.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .background(
                            color = if (
                                (0.2126f * pageBackgroundColor.red +
                                0.7152f * pageBackgroundColor.green +
                                0.0722f * pageBackgroundColor.blue) > 0.5f
                            ) Color.Black.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(2.dp)
                        )
                )
                Spacer(modifier = Modifier.height(8.dp))
                // the top row: the AI (the sparkle) at the left end, the view at the right end; a second tap on the sparkle opens the sources and views folded under it
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val aiOn = aiTab
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black, RoundedCornerShape(16.dp))
                            .border(1.5.dp, if (aiOn || imgSrcOpen) Color.White.copy(alpha = .85f) else Color.White.copy(alpha = .12f), RoundedCornerShape(16.dp))
                            .clickable {
                                if (aiImage == null) (selectedBitmap ?: screenshot)?.let { aiImage = it }
                                if (aiImage != null && (!aiOn || gridMode)) { aiTab = true; gridMode = false; imgSrcOpen = false }
                                else imgSrcOpen = !imgSrcOpen
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CtsSparkle(Modifier.size(26.dp), lit = aiOn && aiImage != null)
                            Spacer(Modifier.width(4.dp))
                            CIc(if (imgSrcOpen) "up" else "down", Color.White.copy(alpha = .7f), 16.dp)
                        }
                    }
                    // the source in use, small, beside it (when it is not the AI)
                    if (!aiTab && !gridMode) Image(
                        painter = painterResource(selectedEngine.iconRes),
                        contentDescription = selectedEngine.getDisplayName(context),
                        modifier = Modifier.padding(start = 10.dp).size(22.dp).clip(RoundedCornerShape(6.dp)),
                    )
                    Spacer(Modifier.weight(1f))
                    // the view: one source's page, or all of them side by side
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black, RoundedCornerShape(16.dp))
                            .border(1.5.dp, if (gridMode) Color.White.copy(alpha = .85f) else Color.White.copy(alpha = .12f), RoundedCornerShape(16.dp))
                            .clickable {
                                if (gridMode) { gridMode = false; if (aiImage != null) aiTab = true }
                                else { aiTab = false; gridMode = true; searchEngines.take(4).forEach { e -> if (!initializedEngines.contains(e)) initializedEngines.add(e) } }
                                imgSrcOpen = false
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) { CIc(if (gridMode) "single" else "grid", Color.White, 22.dp) }
                }
                // folded under the sparkle: the AI, every source and the side-by-side view
                androidx.compose.animation.AnimatedVisibility(imgSrcOpen) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        @Composable
                        fun chip(on: Boolean, click: () -> Unit, content: @Composable () -> Unit) = Box(
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (on) Color.White.copy(alpha = .14f) else Color.Black)
                                .border(1.dp, if (on) Color.White.copy(alpha = .85f) else Color.White.copy(alpha = .14f), RoundedCornerShape(14.dp))
                                .clickable { click() }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) { content() }
                        if (aiImage != null || selectedBitmap != null || screenshot != null) chip(aiTab && aiImage != null, { if (aiImage == null) (selectedBitmap ?: screenshot)?.let { aiImage = it }; aiTab = true; gridMode = false; imgSrcOpen = false }) { CtsSparkle(Modifier.size(22.dp), lit = aiTab) }
                        searchEngines.forEach { engine ->
                            val on = !aiTab && !gridMode && selectedEngine == engine
                            val dim = if (preloadEnabled[engine] == false) 0.55f else 1f
                            chip(on, {
                                aiTab = false; gridMode = false; selectedEngine = engine; imgSrcOpen = false
                                // the chip and the sheet answer first; the new source's web page (a WebView, built on the main thread) comes two frames later,
                                // so the switch no longer freezes the touch
                                if (!initializedEngines.contains(engine)) scope.launch {
                                    androidx.compose.runtime.withFrameNanos { }; androidx.compose.runtime.withFrameNanos { }
                                    if (!initializedEngines.contains(engine)) initializedEngines.add(engine)
                                }
                            }) {
                                Image(
                                    painter = painterResource(engine.iconRes),
                                    contentDescription = engine.getDisplayName(context),
                                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).graphicsLayer { alpha = dim },
                                )
                            }
                        }
                        chip(gridMode, { aiTab = false; gridMode = true; imgSrcOpen = false; searchEngines.take(4).forEach { e -> if (!initializedEngines.contains(e)) initializedEngines.add(e) } }) { CIc("grid", Color.White, 22.dp) }
                    }
                }
                Spacer(Modifier.height(8.dp))

                // Reset everything when bitmap changes (new area selected)
                LaunchedEffect(selectedBitmap) {
                    refreshingEngine = null
                    searchUrl = null
                    preloadedUrls.clear()
                    aiAutopostPending.clear()
                    initializedEngines.clear() // Reset smart loading
                    autoLoadEngines = emptySet()
                    // Never carry the previous page's sampled tint into a new
                    // search — start clean (white) until this page is sampled.
                    pageBackgroundColor = Color.Black
                    // Do NOT destroy webviews here to keep them cached if possible? 
                    // PROBABLY safer to destroy to avoid stale state from previous searches.
                    webViews.values.forEach { 
                        it.stopLoading()
                        it.clearHistory()
                        it.clearCache(true)
                        it.loadUrl("about:blank")
                        it.destroy() 
                    }
                    webViews.clear()
                }

                LaunchedEffect(selectedBitmap) {
                    if (selectedBitmap == null) return@LaunchedEffect
                    // Privacy: "Off" — the crop stays on-device; nothing uploads and
                    // nothing ever leaves the device.
                    if (visualSearchOff) {
                        isLoading = false
                        isSearching = false
                        return@LaunchedEffect
                    }
                    // an opened/uploaded picture always goes to Pulse's own AI page first (never straight to Google); Lens is a button there
                    val fromUpload = uploadedImage != null && selectedBitmap === uploadedImage
                    val overrideMethod = if (fromUpload) "multi" else searchModeOverride?.let { if (it) "lens" else "multi" }
                    val method = overrideMethod ?: searchMethodPref
                    val alreadyRan = lastRanBitmap === selectedBitmap && lastRanMethod == method
                    if (askEveryTime && overrideMethod == null) {
                        // "Ask every time": confirm before uploading — until the user
                        // confirms, nothing leaves the device.
                        if (!alreadyRan) {
                            askConfirmVisible = true
                            isLoading = false
                        }
                        return@LaunchedEffect
                    }
                    if (!alreadyRan) {
                        lastRanBitmap = selectedBitmap
                        lastRanMethod = method
                        runVisualSearchNow(method)
                    }
                }

                // Tab targets are direct-upload markers — searchUrl is only ever a
                // real page URL once a tab has navigated, so per-tab menus read the
                // WebView's live URL first.

                // Re-arm the autopost when an AI tab is opened: a background-tab run
                // can still fail silently (throttled hydration), so selecting the
                // tab re-attempts the still-pending payload in the foreground. The
                // script's stage flag makes this duplicate-safe.
                LaunchedEffect(selectedEngine) {
                    if (selectedEngine.aiChatUrl != null) {
                        webViews[selectedEngine]?.let { wv ->
                            maybeInjectAiAutopost(wv, wv.url)
                        }
                    }
                }

                // Memory Optimization: REMOVED Aggressive Cleanup
                // User Requirement: "dont refresh tabs when user switch tabs keep them in background"
                // We keep them alive.
                /* 
                LaunchedEffect(selectedEngine) {
                     // ... (Cleanup logic removed)
                }
                */

                PullToRefreshBox(
                    isRefreshing = refreshingEngine != null,
                    onRefresh = {
                        val wv = webViews[selectedEngine]
                        if (wv != null) {
                            refreshingEngine = selectedEngine
                            wv.reload()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Show loading only if the SELECTED engine isn't ready or just starting.
                    // Engines with preloading off show the manual-load placeholder instead.
                    val selectedInitialized = initializedEngines.contains(selectedEngine)
                    val selectedPendingAuto = selectedEngine in autoLoadEngines
                    val selectedPreloadOn = preloadEnabled[selectedEngine] ?: true
                    if (isLoading || ((selectedInitialized || selectedPendingAuto) && tabHasContent(selectedEngine) && !webViews.containsKey(selectedEngine))) {
                         // We delay showing the loader slightly to avoid flicker if WebView attaches instantly
                        var showLoader by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(100)
                            showLoader = true
                        }

                        if (showLoader || isLoading) {
                             Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                ContainedLoadingIndicatorSample()
                             }
                        }
                    } else if (!selectedInitialized && !selectedPendingAuto && tabHasContent(selectedEngine)) {
                        // Preloading off for this engine: nothing loads until the user acts.
                        // The sheet column is 800dp tall but peek height shows only its
                        // upper half — a centered placeholder falls below the fold. Lift
                        // it into view while not expanded; it eases back to center as
                        // the sheet expands.
                        val sheetExpanded = scaffoldState.bottomSheetState.targetValue == SheetValue.Expanded
                        val placeholderLift by animateFloatAsState(if (sheetExpanded) 0f else 1f, label = "preloadPlaceholderLift")
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                // Other engines' background WebViews stack above this Box
                                // (alpha 0 but still hit-testable) and swallow every tap —
                                // draw above them and shield empty areas from touches.
                                .zIndex(2f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {}
                                .padding(32.dp)
                                .graphicsLayer { translationY = -placeholderLift * 220.dp.toPx() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(
                                    painter = painterResource(id = selectedEngine.iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.cts_preload_off_title, selectedEngine.getDisplayName(context)),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(
                                        if (selectedPreloadOn) R.string.cts_preload_on_note else R.string.cts_preload_off_note
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    FilledTonalButton(onClick = {
                                        if (!initializedEngines.contains(selectedEngine)) {
                                            initializedEngines.add(selectedEngine)
                                        }
                                    }) {
                                        Text(stringResource(R.string.cts_preload_load_now))
                                    }
                                    if (!selectedPreloadOn) {
                                        OutlinedButton(onClick = {
                                            uiPreferences.setPreloadEnabled(selectedEngine, true)
                                            preloadEnabled = preloadEnabled + (selectedEngine to true)
                                            // Turning it on also loads the tab now — the
                                            // placeholder's job is done either way.
                                            if (!initializedEngines.contains(selectedEngine)) {
                                                initializedEngines.add(selectedEngine)
                                            }
                                        }) {
                                            Text(stringResource(R.string.cts_preload_turn_on))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Dynamic Settings Update (User Agent etc) - Now handled at top level
                    // Cleanup on Dispose
                    DisposableEffect(Unit) {
                        onDispose {
                            webViews.values.forEach { 
                                it.stopLoading()
                                it.clearHistory()
                                it.clearCache(true)
                                it.loadUrl("about:blank")
                                it.destroy() 
                            }
                            webViews.clear()
                        }
                    }

                    // "All": each result is a mini website card of the same size (its engine's name on top; the title opens it alone)
                    if (gridMode) {
                        val gridEngines = searchEngines.take(4)
                        gridEngines.forEachIndexed { gi, engine ->
                            val cardBg = if (isDarkMode) Color(0xFF0E0E0E) else Color(0xFFF2F2F2)
                            val cardInk = if (isDarkMode) Color.White else Color.Black
                            Box(
                                Modifier.fillMaxSize().ctsCard(gi, gridEngines.size, body = false).zIndex(0.5f)
                                    .clip(RoundedCornerShape(12.dp)).background(cardBg)
                                    .border(1.dp, cardInk.copy(alpha = .14f), RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().height(26.dp).clickable { gridMode = false; selectedEngine = engine }.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Image(painterResource(engine.iconRes), null, Modifier.size(14.dp))
                                    Text(engine.getDisplayName(context), color = cardInk, fontSize = 12.sp, maxLines = 1,
                                        modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }

                    // Render WebViews
                    searchEngines.forEach { engine ->
                         // Logic: Render if it's in the initialized set (Smart Loading)
                         // This ensures we don't load everything at once, but once loaded, we keep it.
                         // AI-chat engines (aiChatUrl != null) render from their pending
                         // payload instead of a hosted URL. An existing AI tab must keep
                         // rendering even after the payload is consumed on "sent" —
                         // otherwise the chat would vanish mid-conversation.
                         if (initializedEngines.contains(engine) &&
                             (tabHasContent(engine) || webViews.containsKey(engine))
                         ) {
                             val url = preloadedUrls[engine]
                             val gridIndex = if (gridMode) searchEngines.take(4).indexOf(engine) else -1
                             val isSelected = if (gridMode) gridIndex >= 0 else engine == selectedEngine

                             androidx.compose.runtime.key(engine) {
                                AndroidView(
                                    factory = { ctx ->
                                        if (webViews.containsKey(engine)) {
                                            // Should not happen with key(), but safety check
                                            val v = webViews[engine]!!
                                            (v.parent as? ViewGroup)?.removeView(v)
                                            v
                                        } else {
                                            val webView = createWebView(ctx, engine)
                                            // Apply current settings
                                             if (isDesktop(engine)) {
                                                 webView.settings.userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                                             }

                                            webViews[engine] = webView
                                            when {
                                                // AI-chat engines MUST be routed first: every
                                                // engine's tab target is a direct-upload marker
                                                // now, so the marker check alone would send AI
                                                // engines into uploadPage (crashed the app).
                                                engine.aiChatUrl != null -> {
                                                    // Load the real chat page and mark the tab so
                                                    // every onPageFinished injects the autopost
                                                    // script (payload already stored this circle).
                                                    webView.tag = AI_AUTOPOST_TAG
                                                    webView.loadUrl(engine.aiChatUrl!!)
                                                }
                                                url != null -> {
                                                    // Image-search engine: same-origin direct upload
                                                    // page (guide §4) — POSTs the image the engine's
                                                    // own way from the engine's origin, then navigates
                                                    // to the results. Tagged so onPageFinished clears
                                                    // history once the results replace the page.
                                                    val image = aiAutopostPending[engine]?.first
                                                    if (image != null) {
                                                        webView.tag = DIRECT_UPLOAD_TAG
                                                        val (base, html) =
                                                            ImageSearchUploader.uploadPage(
                                                                engine,
                                                                image,
                                                                java.util.Locale.getDefault().language,
                                                            )
                                                        webView.loadDataWithBaseURL(
                                                            base,
                                                            html,
                                                            "text/html",
                                                            "utf-8",
                                                            null,
                                                        )
                                                    }
                                                }
                                            }
                                            webView
                                        }
                                    },
                                    update = { webView ->
                                        // a page nobody sees (another source's, or every one while the AI tab covers them) does not draw:
                                        // it keeps loading, but dragging the sheet no longer moves and repaints a stack of hidden pages
                                        val drawn = isSelected && !aiTab
                                        if (engine.aiChatUrl == null) webView.visibility = if (drawn) android.view.View.VISIBLE else android.view.View.INVISIBLE
                                        // AI + direct-upload tabs navigate on their own —
                                        // never re-point them at a stored target URL.
                                        if (url != null && !url.startsWith("direct-upload:") &&
                                            webView.url != url && url != webView.originalUrl
                                        ) {
                                            webView.loadUrl(url)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(if (gridIndex >= 0) Modifier.ctsCard(gridIndex, searchEngines.take(4).size, body = true).clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)) else Modifier)
                                        .zIndex(if (isSelected) 1f else 0f)
                                        .graphicsLayer { 
                                            alpha = if (isSelected) 1f else 0f 
                                        }
                                )
                             }
                        }
                    }

                    // While the sheet is only peeked (55%), the WebView consumes
                    // vertical drags and scrolls the half-expanded page instead of
                    // letting the user expand the sheet. A shield over the web area
                    // expands the sheet on the first touch; once expanded it
                    // disappears and the page is fully interactive. Not shown in the
                    // preload-placeholder state (that state has its own shield).
                    // once the sheet was opened (or the page scrolled) the shield never comes back: a second scroll goes straight to the page, no tap first
                    var sheetOpenedOnce by remember { mutableStateOf(false) }
                    LaunchedEffect(scaffoldState.bottomSheetState.currentValue) { if (scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded) sheetOpenedOnce = true }
                    if (!ctsLand && !sheetOpenedOnce && scaffoldState.bottomSheetState.targetValue != SheetValue.Expanded &&
                        (selectedInitialized || selectedPendingAuto)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(2f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    scope.launch { scaffoldState.bottomSheetState.expand() }
                                }
                                .pointerInput(Unit) {
                                    // the drag's own way: up opens the sheet, down lowers it out of the way (it only opened before, whichever way the finger went)
                                    var sum = 0f; var acted = false
                                    val upAt = 18.dp.toPx(); val downAt = 48.dp.toPx()
                                    detectVerticalDragGestures(onDragStart = { sum = 0f; acted = false }) { change, dy ->
                                        change.consume()
                                        sum += dy
                                        if (!acted && sum < -upAt) { acted = true; scope.launch { scaffoldState.bottomSheetState.expand() } }
                                        else if (!acted && sum > downAt) { acted = true; scope.launch { scaffoldState.bottomSheetState.hide() } }
                                    }
                                },
                        )
                    }
                    // the AI tab covers the engines' pages (they keep loading underneath)
                    if (aiTab) aiImage?.let { b -> Box(Modifier.fillMaxSize().zIndex(5f).background(Color.Black)) { CtsImageAi(b, onOpen = { url ->
                        // a result opens in the browser (the default); in the sheet's own page only when that was chosen
                        val wv = webViews[selectedEngine]
                        if (!CtsOpt.openInSheet || wv == null) ctsOpenInBrowser(context, url) else { wv.loadUrl(url); aiTab = false }
                    }) { c -> createPrivacyWebView(c) } } }
                }
            }
    }
    Surface(
        color = Color.Transparent,
        tonalElevation = 0.dp
    ) {
      Box(Modifier.fillMaxSize()) {
        androidx.compose.material3.BottomSheetScaffold(
            scaffoldState = scaffoldState,
            // landscape: the sheet itself is a hair (its state still opens and closes the side panel drawn below)
            sheetPeekHeight = if (ctsLand) 1.dp else (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * 0.5f), // half and half upright: the picture keeps the top half (at 70% it was squeezed small)
            containerColor = Color.Transparent,
            sheetContainerColor = Color.Transparent,
            sheetContentColor = MaterialTheme.colorScheme.onSurface,
            sheetDragHandle = null,
            sheetSwipeEnabled = !ctsLand,
            sheetContent = { if (ctsLand) Box(Modifier.fillMaxWidth().height(1.dp)) else sheetBody() }
    ) { _ ->
        // Root Box
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent) // Changed from Black to Transparent
        ) {
            // Close button for Copy Mode (Top Left)

            // an opened photo is pushed up into the space above the sheet (it was covered by it); the word layer gets the same box,
            // so its text is picked right where it is shown while the sheet is half open
            val photoAboveSheet = if (uploadedImage != null && !ctsLand) Modifier.layout { m, c ->
                val top = runCatching { scaffoldState.bottomSheetState.requireOffset() }.getOrDefault(c.maxHeight.toFloat())
                // the photo is not made smaller when the sheet rises (that was a big shrink, and the circled part no longer matched the picture,
                // so the selection seemed to vanish): it keeps its size and slides up, first through its black bars, at most a quarter of the screen past them
                val pl = m.measure(c)
                val overlap = (c.maxHeight - top).coerceAtLeast(0f)
                val img = uploadedImage
                val fitH = if (img != null && img.width > 0) minOf(c.maxHeight.toFloat(), c.maxWidth.toFloat() * img.height / img.width) else c.maxHeight.toFloat()
                val bars = (c.maxHeight - fitH) / 2f
                val lift = minOf(overlap, maxOf(bars, c.maxHeight * .25f)).toInt()
                layout(c.maxWidth, c.maxHeight) { pl.place(0, -lift) }
            } else Modifier
            // an opened photo zooms: two fingers pinch and move it (a double tap picks the whole photo); the picture, the circling and the
            // words go together (the same layer), so the text is still picked where it is shown
            var photoZ by remember(uploadedImage) { androidx.compose.runtime.mutableFloatStateOf(1f) }
            var photoOff by remember(uploadedImage) { mutableStateOf(Offset.Zero) }
            val photoZoom = Modifier.graphicsLayer {
                scaleX = photoZ; scaleY = photoZ; translationX = photoOff.x; translationY = photoOff.y
            }
            // a double tap held and dragged up or down scrolls the app behind (the screen closes, scrolls and opens again on the new view);
            // a still photo has nothing behind it, so there it is left to the zoom
            // (only a real double tap: the first a short tap that did not move, the second on the same spot, held a moment before it moves. Two quick strokes,
            // a circle drawn again, set it off before: everything closed and came back)
            var lastTapUp by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
            var lastTapAt by remember { mutableStateOf(Offset.Zero) }
            val scrollBehind = if (uploadedImage == null && !ctsLand) Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    val second = down.uptimeMillis - lastTapUp < 260L && (down.position - lastTapAt).getDistance() < 28.dp.toPx()
                    var dy = 0f; var moving = false; var far = 0f; var early = false; var upAt = down.uptimeMillis
                    do {
                        val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        far = maxOf(far, (ch.position - down.position).getDistance()); upAt = ch.uptimeMillis
                        if (ev.changes.size > 1) early = true
                        // moved before it was held: a stroke, not this
                        if (ch.uptimeMillis - down.uptimeMillis < 180L && far > 10.dp.toPx()) early = true
                        if (second && !early && ev.changes.size == 1) {
                            dy += ch.position.y - ch.previousPosition.y
                            if (!moving && kotlin.math.abs(dy) > 44.dp.toPx() && kotlin.math.abs(dy) > 2f * kotlin.math.abs(ch.position.x - down.position.x)) moving = true
                            if (moving) ev.changes.forEach { it.consume() }
                        }
                    } while (ev.changes.any { it.pressed })
                    lastTapUp = if (moving || far > 10.dp.toPx() || upAt - down.uptimeMillis > 220L) 0L else upAt; lastTapAt = down.position
                    if (moving) {
                        val svc = com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService.instance
                        if (svc != null) { onClose(); svc.scrollBehindAndReopen(dy * 1.6f) }
                    }
                }
            } else Modifier
            val photoPinch = Modifier.pointerInput(uploadedImage) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    do {
                        val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        if (ev.changes.count { it.pressed } >= 2) {
                            val z = ev.calculateZoom(); val pan = ev.calculatePan()
                            val nz = (photoZ * z).coerceIn(1f, 6f)
                            val maxX = size.width * (nz - 1f) / 2f; val maxY = size.height * (nz - 1f) / 2f
                            photoZ = nz
                            photoOff = Offset((photoOff.x + pan.x).coerceIn(-maxX, maxX), (photoOff.y + pan.y).coerceIn(-maxY, maxY))
                            ev.changes.forEach { it.consume() }
                        }
                    } while (ev.changes.any { it.pressed })
                }
            }
            // 1. Screenshot Layer
            if (screenshot != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Letterbox bars behind the Fit image are solid black, not see-through.
                        .background(Color.Black)
                        // an opened photo is pushed up into the space above the sheet (it was covered by it): it can still be circled and its text picked;
                        // read while laying out, so the sheet's drag moves it without recomposing
                        .then(photoAboveSheet)
                        .then(photoPinch)
                        .then(photoZoom)
                        // View size for the image-fit mapping (crop-to-search, chips).
                        .onSizeChanged { canvasSizePx = it }
                ) {
                    Image(
                        bitmap = screenshot.asImageBitmap(),
                        contentDescription = stringResource(R.string.cts_cd_screenshot),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )


                    // Tint Overlay (Punch-out style) — dimmed during normal CTS use,
                    // hidden in translator mode so the frozen backdrop stays undimmed.
                    // The Canvas renders to its OWN offscreen buffer: BlendMode.Clear then
                    // erases only the tint (the hole), while the image underneath — drawn in
                    // the parent, a separate buffer — stays intact and shows through the hole.
                    // (Offscreen on the parent Box would share one buffer: Clear would erase
                    // the image too and the hole would punch through to the black window.)
                    Canvas(modifier = Modifier.fillMaxSize().graphicsLayer {
                        alpha = if (isTranslatorMode) 0f else 1f
                        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    }) {
                        // landscape (a game): nothing laid over the picture unless it is turned on
                        val dimAlpha = if (ctsLand && !CtsOpt.landDim) 0f else 0.08f
                        
                        // 1. Draw global dim
                        drawRect(Color.Black.copy(alpha = dimAlpha))
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = OverlayGradientColors.map { it.copy(alpha = dimAlpha) }
                            )
                        )
                        
                        // 2. Clear selection area if it exists
                        if (selectionRect != null && selectionAnim.value > 0f) {
                            val rect = selectionRect!!
                            val progress = selectionAnim.value
                            val holeRect = androidx.compose.ui.geometry.Rect(
                                rect.left.toFloat(), 
                                rect.top.toFloat(), 
                                rect.right.toFloat(), 
                                rect.bottom.toFloat()
                            )
                            
                            // Punch the hole
                            drawRoundRect(
                                color = Color.Transparent,
                                topLeft = holeRect.topLeft,
                                size = holeRect.size,
                                cornerRadius = CornerRadius(min(48f, min(holeRect.width, holeRect.height) / 2f)),
                                blendMode = androidx.compose.ui.graphics.BlendMode.Clear
                            )
                        }
                    }
                }
            }

            // 2. Gradient Border Layer (Overlaying screenshot, clipped to rounded corners)
            // Sibling drawn AFTER the dim/tint layer, so overlay dimness can never
            // wash the border out — it stays at its own alpha regardless of dimAlpha.
            if (showGradientBorder && !isTranslatorMode) {
                AnimatedNeonBorder(visible = isUIVisible, shape = deviceCornerShape)
            }

            // 3. Drawing Canvas (Interactive Layer)
            if (!isTranslatorMode) {
            Box(Modifier.fillMaxSize().then(photoAboveSheet).then(photoZoom)) {
                // Neon glow layer: real gaussian blur (API 31+) turns strong
                // Google-color strokes into a soft cloud that hugs the line.
                // Composed BELOW the sharp canvas, so the white line drawn later
                // covers the glow's interior — color only shows around the edges.
                if (currentPathPoints.size > 1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Canvas(
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            renderEffect = android.graphics.RenderEffect
                                .createBlurEffect(24f, 24f, android.graphics.Shader.TileMode.CLAMP)
                                .asComposeRenderEffect()
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                        }
                    ) {
                        val glowPath = buildSmoothPath(currentPathPoints)
                        // Per-segment pause scale: k=0 (tail) fades first, each
                        // newer segment 60ms later, fingertip last.
                        val segGlowScale: (Int) -> Float = { k ->
                            (1f - (glowPauseMs - k * 60L) / 450f).coerceIn(0f, 1f)
                        }
                        val glowBrush = Brush.linearGradient(
                            colors = OverlayGradientColors,
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                        val measure = androidx.compose.ui.graphics.PathMeasure().apply {
                            setPath(glowPath, false)
                        }
                        val total = measure.length
                        if (total > 4f) {
                            val segCount = 6
                            val segLen = 44.dp.toPx()
                            val fadeStart = maxOf(0f, total - segLen * segCount)
                            for (k in 0 until segCount) {
                                val segStart = maxOf(fadeStart, total - segLen * (segCount - k))
                                val segEnd = minOf(total, segStart + segLen + 2f)
                                if (segEnd - segStart < 2f) continue
                                val frac = (k + 1) / segCount.toFloat()
                                val seg = androidx.compose.ui.graphics.Path().apply {
                                    measure.getSegment(segStart, segEnd, this, true)
                                }
                                drawPath(path = seg, brush = glowBrush,
                                    style = Stroke(width = 44f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                    alpha = 0.55f * frac * segGlowScale(k))
                                drawPath(path = seg, brush = glowBrush,
                                    style = Stroke(width = 28f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                    alpha = 0.75f * frac * segGlowScale(k))
                            }
                            // Soft fingertip bloom (blurred halo around the line)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0f to OverlayGradientColors[0].copy(alpha = 0.55f),
                                    0.5f to OverlayGradientColors[2].copy(alpha = 0.30f),
                                    1f to Color.Transparent,
                                    center = currentPathPoints.last(),
                                    radius = 40.dp.toPx()
                                ),
                                alpha = segGlowScale(segCount - 1)
                            )
                        }
                    }
                }
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Draw current path (Real-time): solid white trail with the
                    // Google-color gradient glow riding the fingertip, exactly like
                    // the original Circle to Search. This canvas composes AFTER the
                    // screenshot Box (which holds the dim tint), so the dim can only
                    // darken the screenshot underneath — the stroke stays vivid.
                    if (currentPathPoints.size > 1) {
                        val path = buildSmoothPath(currentPathPoints)
                        // Same tail-first stagger as the blur layer
                        val segGlowScale: (Int) -> Float = { k ->
                            (1f - (glowPauseMs - k * 60L) / 450f).coerceIn(0f, 1f)
                        }
                        val strokeCap = StrokeCap.Round
                        val strokeJoin = StrokeJoin.Round
                        val glowBrush = Brush.linearGradient(
                            colors = OverlayGradientColors,
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )

                        // 1) Neon glow (pure Google colors) drawn UNDER the stroke so
                        // the color lives AROUND the line, never inside it. Four
                        // concentric widths (wide→narrow) fake an outward falloff;
                        // alpha ramps toward the fingertip so the glow rides the finger.
                        val measure = androidx.compose.ui.graphics.PathMeasure().apply {
                            setPath(path, false)
                        }
                        val total = measure.length
                        if (total > 4f) {
                            val segCount = 6
                            val segLen = 44.dp.toPx()
                            val fadeStart = maxOf(0f, total - segLen * segCount)
                            for (k in 0 until segCount) {
                                val segStart = maxOf(fadeStart, total - segLen * (segCount - k))
                                val segEnd = minOf(total, segStart + segLen + 2f)
                                if (segEnd - segStart < 2f) continue
                                val frac = (k + 1) / segCount.toFloat()
                                val seg = androidx.compose.ui.graphics.Path().apply {
                                    measure.getSegment(segStart, segEnd, this, true)
                                }
                                drawPath(path = seg, brush = glowBrush,
                                    style = Stroke(width = 64f, cap = strokeCap, join = strokeJoin),
                                    alpha = 0.06f * frac * segGlowScale(k))
                                drawPath(path = seg, brush = glowBrush,
                                    style = Stroke(width = 52f, cap = strokeCap, join = strokeJoin),
                                    alpha = 0.10f * frac * segGlowScale(k))
                                drawPath(path = seg, brush = glowBrush,
                                    style = Stroke(width = 40f, cap = strokeCap, join = strokeJoin),
                                    alpha = 0.17f * frac * segGlowScale(k))
                                drawPath(path = seg, brush = glowBrush,
                                    style = Stroke(width = 30f, cap = strokeCap, join = strokeJoin),
                                    alpha = 0.30f * frac * segGlowScale(k))
                                drawPath(path = seg, brush = glowBrush,
                                    style = Stroke(width = 24f, cap = strokeCap, join = strokeJoin),
                                    alpha = 0.45f * frac * segGlowScale(k))
                            }
                            // Soft Google-blue bloom around the line at the fingertip
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0f to OverlayGradientColors[0].copy(alpha = 0.35f),
                                    1f to Color.Transparent,
                                    center = currentPathPoints.last(),
                                    radius = 30.dp.toPx()
                                ),
                                alpha = segGlowScale(segCount - 1)
                            )
                        }

                        // 2) Solid white line drawn ON TOP: the glow only shows
                        // around its edges and the trail itself stays pure white.
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = 0.16f),
                            style = Stroke(width = 26f, cap = strokeCap, join = strokeJoin)
                        )
                        drawPath(
                            path = path,
                            color = Color.White,
                            style = Stroke(width = 16f, cap = strokeCap, join = strokeJoin)
                        )
                    }

                    // Draw Lens Animation (Rounded Corner Brackets)
                    if (selectionRect != null && selectionAnim.value > 0f) {
                        val rect = selectionRect!!
                        val progress = selectionAnim.value
                        val left = rect.left.toFloat()
                        val top = rect.top.toFloat()
                        val right = rect.right.toFloat()
                        val bottom = rect.bottom.toFloat()
                        
                        val width = right - left
                        val height = bottom - top
                        // Constant corner look for every frame size: fixed radius and fixed
                        // arm length (what a small square frame used to draw), clamped only
                        // so frames smaller than the radius/arm still render correctly.
                        val maxRadius = min(width, height) / 2f
                        val cornerRadius = min(48f, maxRadius)
                        val armLength = max(cornerRadius, min(64f, maxRadius))

                        // Top Left
                        val tlPath = Path().apply {
                            moveTo(left, top + armLength)
                            lineTo(left, top + cornerRadius)
                            arcTo(
                                rect = androidx.compose.ui.geometry.Rect(left, top, left + 2 * cornerRadius, top + 2 * cornerRadius),
                                startAngleDegrees = 180f,
                                sweepAngleDegrees = 90f,
                                forceMoveTo = false
                            )
                            lineTo(left + armLength, top)
                        }
                        // Top Right
                        val trPath = Path().apply {
                            moveTo(right - armLength, top)
                            lineTo(right - cornerRadius, top)
                            arcTo(
                                rect = androidx.compose.ui.geometry.Rect(right - 2 * cornerRadius, top, right, top + 2 * cornerRadius),
                                startAngleDegrees = 270f,
                                sweepAngleDegrees = 90f,
                                forceMoveTo = false
                            )
                            lineTo(right, top + armLength)
                        }
                        // Bottom Right
                        val brPath = Path().apply {
                            moveTo(right, bottom - armLength)
                            lineTo(right, bottom - cornerRadius)
                            arcTo(
                                rect = androidx.compose.ui.geometry.Rect(right - 2 * cornerRadius, bottom - 2 * cornerRadius, right, bottom),
                                startAngleDegrees = 0f,
                                sweepAngleDegrees = 90f,
                                forceMoveTo = false
                            )
                            lineTo(right - armLength, bottom)
                        }
                        // Bottom Left
                        val blPath = Path().apply {
                            moveTo(left + armLength, bottom)
                            lineTo(left + cornerRadius, bottom)
                            arcTo(
                                rect = androidx.compose.ui.geometry.Rect(left, bottom - 2 * cornerRadius, left + 2 * cornerRadius, bottom),
                                startAngleDegrees = 90f,
                                sweepAngleDegrees = 90f,
                                forceMoveTo = false
                            )
                            lineTo(left, bottom - armLength)
                        }

                        val bracketAlpha = progress
                        val bracketStroke = Stroke(width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        
                        // Draw Brackets (Solid White)
                        listOf(tlPath, trPath, brPath, blPath).forEach { p ->
                            drawPath(p, Color.White, style = bracketStroke, alpha = bracketAlpha)
                        }
                        
                        // Optional: Flash effect inside
                         drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(left, top),
                            size = Size(width, height),
                            cornerRadius = CornerRadius(cornerRadius),
                            style = Stroke(width = 4f),
                            alpha = (1f - progress) * 0.5f
                         )
                    }
                }

            }
            }

            // Circle-draw gestures + instant OCR overlays. The drag detector is the PARENT of
            // the word overlay, not a lower sibling: an ancestor is always in the hit path, the
            // child sees events first (taps and handle-drags stay with text selection, since it
            // consumes them), and plain drags fall through to circle drawing — the same
            // container/overlay split the translator module uses for pan vs. word selection.
            if (!isTranslatorMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(photoAboveSheet)
                        .then(scrollBehind)
                        .then(photoPinch)
                        .then(photoZoom)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { beginCircleDrag(it) },
                                onDrag = { change, _ -> moveCircleDrag(change) },
                                onDragEnd = { endCircleDrag() },
                            )
                        }
                        // a quick tap opens nothing (a pick is made by circling, by holding on words, or by the double tap)
                        // a double tap picks the whole picture or screen (zoom stays on two fingers), ready to send
                        // one tap on a picture, card or box picks that thing and searches it (a tap on empty space or text does nothing here)
                        .pointerInput(uploadedImage) { detectTapGestures(
                            onTap = { if (selectionRect == null && !wordSelected && !isSearching) selectObjectAt(it, strict = true) },
                            onDoubleTap = { photoZ = 1f; photoOff = Offset.Zero; selectWhole() }) }
                ) {
                    // the things a tap can pick: the same soft highlight as the recognised text, faded in (a hard underline flashed before it)
                    if (screenshot != null && selectionRect == null && !wordSelected && !isEntityExtractMode && objectBoxes.isNotEmpty()) {
                        val shot = screenshot!!
                        val objIn = remember(objectBoxes) { androidx.compose.animation.core.Animatable(0f) }
                        LaunchedEffect(objectBoxes) { objIn.animateTo(1f, androidx.compose.animation.core.tween(220)) }
                        Canvas(Modifier.fillMaxSize()) {
                            val t = fitMapping(size.width, size.height, shot.width.toFloat(), shot.height.toFloat())
                            val inset = 8.dp.toPx()
                            objectBoxes.forEach { b ->
                                val l = t.mapX(b.left.toFloat()) + inset; val r = t.mapX(b.right.toFloat()) - inset
                                val y = t.mapY(b.bottom.toFloat())
                                selectableHighlight(l, r, y - 2.dp.toPx(), y + 1.dp.toPx(), .8f * objIn.value)
                            }
                        }
                    }
                    if (screenshot != null && !isEntityExtractMode) {
                        val words = instantWords
                        if (words != null) {
                            WordSelectionOverlay(
                                words = words.sourceWords,
                                imageWidth = words.imageWidth,
                                imageHeight = words.imageHeight,
                                modifier = Modifier.fillMaxSize(),
                                onSelectionChanged = { selected ->
                                    wordSelected = selected
                                    // Mutually exclusive with the drawn circle: selecting
                                    // text drops the frame (and its crop) so only one stays.
                                    // (an opened photo keeps its AI page: picking its words does not close it)
                                    if (selected && selectionRect != null && uploadedImage == null) {
                                        selectionRect = null
                                        selectedBitmap = null
                                    }
                                },
                                clearSelectionSignal = wordSelectionClearSignal,
                                // the copy bar shows for every pick, an opened photo's words too (it was held back while the photo's search ran)
                                showMenu = webSearchQuery == null || webSearchEngine == null || !webTouched,
                                // Long-press a word to anchor, drag to extend — the circle
                                // drag must not fire for the same touch once anchored.
                                longPressDrag = true,
                                pendingSelectRegion = pendingWordSelectRegion,
                                onSelectRegionHandled = { pendingWordSelectRegion = null },
                                // In-app privacy web search instead of the system chooser:
                                // the query first, then the compact engine dock. Any open
                                // results sheet closes — the dock sits above the screen.
                                // Pulse: no engine dock in between: the text opens at once in one source (Google for Turkish, DuckDuckGo otherwise,
                                // both with their AI answer on top); the other sources stay as tabs of the same sheet
                                onSelectionBounds = { webSelBounds = it },
                                onCopied = { if (aiImage == null) { webSheetTop = null; webSheetLow = true } },
                                onWebSearch = { query ->
                                    // a picture's AI page is open: the picked text is asked there, in its own line, not in a second search sheet above it
                                    if (aiImage != null) {
                                        CtsAsk.pending = query
                                        aiTab = true
                                        // the sheet stays where it is: picking more words on the photo above it goes on (it went up to the top and covered the photo)
                                    } else {
                                    webScrolled = false
                                    // Pulse's own results page opens first (when it is the chosen layout); otherwise Google at once in its own tab
                                    // Pulse's own page (results of every source, Google's AI on top) opens first when it is the chosen layout (the default)
                                    webMerged = webMergedLayout == "own"
                                    webOthersOff = !uiPreferences.getOthersOn()
                                    webSheetTop = null
                                    webTouched = false
                                    webSheetLow = false
                                    webSearchQuery = query
                                    // the merged tab opens first with its own pages; a single source's tab loads when it is picked
                                    val first = webSearchEngines.firstOrNull() ?: com.umutk.pulse.extras.cts.data.privacyEngineForText(query)
                                    showWebSearchPicker = false
                                    webSearchEngine = first
                                    // its page is made behind the own view, so a result tapped there opens inside the sheet
                                    if (!webSearchInitialized.contains(first)) webSearchInitialized.add(first)
                                    }
                                },
                            )
                        } else if (!instantOcrDone) {
                            instantRegions?.let { regions ->
                                ScanAnimationOverlay(
                                    regions = regions,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }

            // the automatic translation is on: one pill to see the original (and back)
            if (autoTr != null && !isTranslatorMode) Row(
                Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 56.dp).zIndex(3000f)
                    .clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(alpha = .78f)).clickable { autoTrOff = !autoTrOff }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CIc("globe", Color.White, 16.dp)
                Spacer(Modifier.width(6.dp))
                Text(if (autoTrOff) com.umutk.pulse.tr("Show translation", "Çeviriyi göster") else com.umutk.pulse.tr("Translated · Original", "Çevrildi · Orijinal"), color = Color.White, fontSize = 13.sp)
            }

            // 4. Header (Top)
            androidx.compose.animation.AnimatedVisibility(
                visible = isUIVisible && !isEntityExtractMode && !isTranslatorMode,
                enter = androidx.compose.animation.slideInVertically(
                    initialOffsetY = { -it }, // Commence au-dessus de l'écran (-100%)
                    animationSpec = tween(500, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                ),
                modifier = Modifier.align(Alignment.TopCenter).zIndex(2000f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 4.dp, start = 16.dp, end = 16.dp)
                        .align(Alignment.TopCenter),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    IconButton(
                        onClick =
                            {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                onClose()
                            },
                        modifier = Modifier
                            .background(Color.Gray.copy(alpha = 0.5f), CircleShape)
                            .size(40.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cts_cd_close), tint = Color.White)
                    }
                    Spacer(modifier = Modifier.weight(1f))

                    // Pulse: the tools over the capture: rectangle drawing, scrolling the page behind, copying every word, and a picture link to copy
                    if (selectionRect == null && !isSearching) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        @Composable fun tool(key: String, on: Boolean = false, act: () -> Unit) = Box(
                            Modifier.size(36.dp).clip(CircleShape).background(if (on) Color.White.copy(alpha = .28f) else Color.Black.copy(alpha = .35f))
                                .clickable { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); act() },
                            contentAlignment = Alignment.Center,
                        ) { CIc(key, Color.White, 19.dp) }
                        val words = instantWords?.sourceWords.orEmpty()
                        if (words.isNotEmpty()) tool("copyAll") {
                            val text = words.groupBy { it.lineIndex }.toSortedMap().values.joinToString("\n") { line -> line.sortedBy { it.bounds.cx }.joinToString(" ") { it.text } }
                            (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                                .setPrimaryClip(android.content.ClipData.newPlainText("text", text))
                            android.widget.Toast.makeText(context, com.umutk.pulse.tr("Text copied", "Metin kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
                        }
                        var linkBusy by remember { mutableStateOf(false) }
                        screenshot?.let { shot -> tool(if (linkBusy) "redo" else "upload") {
                            if (!linkBusy) { linkBusy = true; scope.launch {
                                val link = withContext(Dispatchers.IO) { com.umutk.pulse.extras.cts.utils.ShotLink.upload(selectedBitmap ?: shot) }
                                linkBusy = false
                                if (link != null) (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                                    .setPrimaryClip(android.content.ClipData.newPlainText("link", link))
                                android.widget.Toast.makeText(context, if (link != null) com.umutk.pulse.tr("Link copied", "Bağlantı kopyalandı") + "\n" + link
                                    else com.umutk.pulse.tr("Upload failed", "Yüklenemedi"), android.widget.Toast.LENGTH_SHORT).show()
                            } }
                        } }
                    }

                    // the page out to the browser is in the ⋮ menu: only the three dots stay up here

                    // Action Button (Menu)
                    Box(
                        modifier = Modifier.size(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // the round plate stays small; the touch area around it is larger
                        Box(Modifier.size(40.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape))
                        var showMenu by remember { mutableStateOf(false) }
                        IconButton(modifier = Modifier.size(64.dp), onClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            showMenu = true
                        }) {
                            // three thin dots, lighter than the filled Material icon
                            val cd = stringResource(R.string.cts_cd_menu)
                            androidx.compose.foundation.Canvas(Modifier.size(20.dp).semantics { contentDescription = cd }) {
                                val r = 1.5.dp.toPx(); val gap = 5.dp.toPx()
                                for (k in -1..1) drawCircle(Color.White, r, androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2 + k * gap))
                            }
                        }

                        androidx.compose.material3.DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                            tonalElevation = 0.dp,
                            // AMOLED: the menu is pure black with a thin edge, over any page
                            containerColor = Color.Black,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2A2A2A))
                        ) {
                            val isDesktop = isDesktop(selectedEngine)
                            // AI-chat tabs manage their own UA (Brave Leo must stay
                            // desktop for the autopost; duck.ai is tuned for mobile),
                            // so the desktop/mobile toggle can't do anything there —
                            // hide it instead of offering a no-op.
                            if (selectedEngine.aiChatUrl == null) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(if (isDesktop) stringResource(R.string.cts_menu_mobile_mode) else stringResource(R.string.cts_menu_desktop_mode)) },
                                    leadingIcon = {
                                        Icon(
                                            if (isDesktop) Icons.Default.Smartphone else Icons.Default.DesktopWindows,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        val newSet = desktopModeEngines.toMutableSet()
                                        if (newSet.contains(selectedEngine)) {
                                            newSet.remove(selectedEngine)
                                        } else {
                                            newSet.add(selectedEngine)
                                        }
                                        desktopModeEngines = newSet
                                        showMenu = false
                                    }
                                )
                            }
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(if (isDarkMode) stringResource(R.string.cts_menu_light_mode) else stringResource(R.string.cts_menu_dark_mode)) },
                                leadingIcon = {
                                    Icon(
                                        if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    isDarkMode = !isDarkMode
                                    showMenu = false
                                }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(if (showGradientBorder) stringResource(R.string.cts_menu_hide_border) else stringResource(R.string.cts_menu_show_border)) },
                                leadingIcon = {
                                    Icon(Icons.Default.BorderOuter, contentDescription = null)
                                },
                                onClick = {
                                    showGradientBorder = !showGradientBorder
                                    showMenu = false
                                }
                            )
                            // OCR language whitelist — mid-list so the bar-adjacent
                            // toggles stay grouped; the dialog itself shows whether
                            // detection is restricted or fully automatic.
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(R.string.cts_menu_refresh)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    webViews[selectedEngine]?.reload()
                                    showMenu = false
                                }
                            )
                            // Copy: a tap copies the page's link; held, it opens the other copies (the searched words, title and link, the link as Markdown)
                            var copyMore by remember { mutableStateOf(false) }
                            fun clipOf(label: String, t: String) { (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText(label, t)) }
                            val liveUrl = webViews[selectedEngine]?.url ?: searchUrl
                            val liveTitle = webViews[selectedEngine]?.title.orEmpty()
                            @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).combinedClickable(
                                onClick = { liveUrl?.let { clipOf("Search URL", it) }; showMenu = false },
                                onLongClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); copyMore = !copyMore },
                            ).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null)
                                Spacer(Modifier.width(12.dp))
                                Text(stringResource(R.string.cts_menu_copy_url), modifier = Modifier.weight(1f))
                                CIc(if (copyMore) "up" else "down", Color.White.copy(alpha = .6f), 16.dp)
                            }
                            if (copyMore) {
                                val extra = listOfNotNull(
                                    webSearchQuery?.let { com.umutk.pulse.tr("Searched words", "Aranan kelimeler") to it },
                                    liveUrl?.let { u -> com.umutk.pulse.tr("Title and link", "Başlık ve bağlantı") to (if (liveTitle.isNotBlank()) "$liveTitle\n$u" else u) },
                                    liveUrl?.let { u -> com.umutk.pulse.tr("Link as Markdown", "Markdown bağlantı") to "[${liveTitle.ifBlank { u }}]($u)" },
                                    liveTitle.takeIf { it.isNotBlank() }?.let { com.umutk.pulse.tr("Page title", "Sayfa başlığı") to it },
                                )
                                extra.forEach { (name, text) ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(name) },
                                        leadingIcon = { Spacer(Modifier.width(24.dp)) },
                                        onClick = { clipOf(name, text); copyMore = false; showMenu = false },
                                    )
                                }
                            }
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(if (gridMode) com.umutk.pulse.tr("One result", "Tek sonuç") else com.umutk.pulse.tr("Four results", "Dört sonuç")) },
                                leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null) },
                                onClick = {
                                    gridMode = !gridMode
                                    // the four engines all load now (preloading off or not)
                                    if (gridMode) searchEngines.take(4).forEach { e -> if (!initializedEngines.contains(e)) initializedEngines.add(e) }
                                    showMenu = false
                                }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(if (ctsGridClassic) com.umutk.pulse.tr("Main result on top", "Ana sonuç üstte") else com.umutk.pulse.tr("Classic 2×2", "Klasik 2×2")) },
                                leadingIcon = { Icon(Icons.Default.ViewQuilt, contentDescription = null) },
                                onClick = {
                                    ctsGridClassic = !ctsGridClassic
                                    uiPreferences.setGridLayout(if (ctsGridClassic) "grid" else "main")
                                    showMenu = false
                                }
                            )
                            // the main result: the engine shown now becomes the first (wide) one
                            if (!gridMode && searchEngines.firstOrNull() != selectedEngine && selectedEngine.aiChatUrl == null) androidx.compose.material3.DropdownMenuItem(
                                text = { Text(com.umutk.pulse.tr("Make main result", "Ana sonuç yap")) },
                                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null) },
                                onClick = {
                                    mainEngineName = selectedEngine.name
                                    uiPreferences.setMainEngine(selectedEngine.name)
                                    showMenu = false
                                }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(R.string.cts_menu_open_in_browser)) },
                                leadingIcon = {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null)
                                },
                                onClick = {
                                    val currentUrl = webViews[selectedEngine]?.url ?: searchUrl
                                    if (currentUrl != null) ctsOpenInBrowser(context, currentUrl)
                                    showMenu = false
                                }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(R.string.cts_menu_settings)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Settings, contentDescription = null)
                                },
                                onClick = {
                                    showSettingsScreen = true
                                    showMenu = false
                                }
                            )
                        }
                    }
                    }

                    // no title over the screen: the tabs below show which engine it is
                }
            }
            // Translate the live screen underneath Circle to Search: close CTS and
            // run the overlay on the frozen capture over the interactive screen
            // (tap-through, no tap-to-copy). Shared by the translate button's
            // long-press and the bottom-bar "Screen" button.
            val translateLiveScreen: () -> Unit = {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                val bmp = screenshot
                if (bmp != null) {
                    selectionRect = null
                    selectedBitmap = null
                    isSearching = false
                    currentPathPoints.clear()
                    scope.launch { selectionAnim.snapTo(0f) }

                    liveTranslate = bmp
                } else {
                    android.widget.Toast.makeText(context, context.getString(R.string.cts_toast_translate_unavailable), android.widget.Toast.LENGTH_SHORT).show()
                }
            }

            // 5. Bottom Bar — Material 3 Expressive two-row card
            // the bar can be pulled up or down so the words under it can be picked: it glides on with the finger's speed and settles at
            // the bottom, the middle or the top; it starts at the bottom each time it opens
            val barPrefs = remember { context.getSharedPreferences("cts_bar", android.content.Context.MODE_PRIVATE) }
            val barScreenH = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx() }
            val barTopGap = with(density) { 56.dp.toPx() }
            var barH by remember { androidx.compose.runtime.mutableIntStateOf(0) }
            val barRange = (barScreenH - barH - barTopGap).coerceAtLeast(0f)
            val barStops = remember(barRange) { listOf(0f, -barRange / 2f, -barRange) }
            val barY = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(barRange) {
                // every opening starts at the bottom (a middle stop kept from before left it in the middle of the screen)
                if (barH > 0 && !barY.isRunning) barY.snapTo(barStops[0])
            }
            val barDrag = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(0, barY.value.toInt()) }
                .onSizeChanged { barH = it.height }
                .pointerInput(barRange) {
                    val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { vt.resetTracking() },
                        onVerticalDrag = { ch, dy ->
                            vt.addPosition(ch.uptimeMillis, ch.position)
                            ch.consume()
                            scope.launch { barY.snapTo((barY.value + dy).coerceIn(-barRange, 0f)) }
                        },
                        onDragEnd = {
                            val v = vt.calculateVelocity().y
                            val aim = barY.value + v * 0.2f
                            val i = barStops.indices.minByOrNull { kotlin.math.abs(barStops[it] - aim) } ?: 0
                            scope.launch {
                                barY.animateTo(barStops[i], androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 260f), initialVelocity = v)
                            }
                        },
                        onDragCancel = {
                            val i = barStops.indices.minByOrNull { kotlin.math.abs(barStops[it] - barY.value) } ?: 0
                            scope.launch { barY.animateTo(barStops[i]) }
                        }
                    )
                }
            androidx.compose.animation.AnimatedVisibility(
                visible = isUIVisible && !isEntityExtractMode && !isTranslatorMode && !wordSelected,
                enter = slideInVertically(
                    initialOffsetY = { it }, // slides up from below
                    animationSpec = tween(300, easing = androidx.compose.animation.core.CubicBezierEasing(0f, 0f, 0.2f, 1f))
                ) + fadeIn(animationSpec = tween(300)),
                exit = slideOutVertically(
                    targetOffsetY = { it }, // slides back down
                    animationSpec = tween(200, easing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 1f, 1f))
                ) + fadeOut(animationSpec = tween(200)),
                // landscape: the bar stands in the right third, at the bottom, like the results; the rest of the screen stays free
                modifier = Modifier.align(if (ctsLand) Alignment.BottomEnd else Alignment.BottomCenter).then(if (ctsLand) Modifier.fillMaxWidth(1f / 3f) else Modifier).zIndex(2000f)
            ) {
                // ── Outer card container ──────────────────────────────────────────
                androidx.compose.material3.Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .then(barDrag)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 16.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 8.dp,
                    tonalElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // ── ROW 1: Search Pill + Instant Actions (Song, Translate) ──
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Main Search Pill
                            androidx.compose.material3.Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                tonalElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // App logo
                                    Image(
                                        painter = painterResource(id = com.umutk.pulse.R.drawable.cts_circletosearch),
                                        contentDescription = stringResource(R.string.cts_cd_logo),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clickable {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                scope.launch { scaffoldState.bottomSheetState.expand() }
                                            }
                                    )

                                    // the line to type a question: sent with the whole picture to its AI page (or searched as text when there is no picture)
                                    val sendTyped = {
                                        val t = typed.trim()
                                        if (t.isNotEmpty()) {
                                            typed = ""
                                            val pic = screenshot
                                            if (pic != null) {
                                                CtsAsk.pending = t
                                                // the whole picture goes to the AI page (as an opened picture does), never to Lens
                                                if (aiImage === pic) aiTab = true
                                                else if (uploadedImage === pic) {
                                                    val w = if (canvasSizePx.width > 0) canvasSizePx.width else pic.width
                                                    val h = if (canvasSizePx.height > 0) canvasSizePx.height else pic.height
                                                    selectionRect = Rect(0, 0, w, h)
                                                    selectedBitmap = pic
                                                    isSearching = true
                                                } else uploadedImage = pic
                                                scope.launch { scaffoldState.bottomSheetState.expand() }
                                            } else {
                                                // no picture: the words are searched, the AI answer on top of the results
                                                webMerged = webMergedLayout == "own"
                                                webOthersOff = !uiPreferences.getOthersOn()
                                                webSheetTop = null; webTouched = false; webScrolled = false
                                                webSearchQuery = t
                                                val first = webSearchEngines.firstOrNull() ?: com.umutk.pulse.extras.cts.data.privacyEngineForText(t)
                                                showWebSearchPicker = false
                                                webSearchEngine = first
                                                if (!webSearchInitialized.contains(first)) webSearchInitialized.add(first)
                                            }
                                        }
                                    }
                                    Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                                        if (typed.isEmpty()) Text(com.umutk.pulse.tr("Ask about this", "Bununla ilgili sor"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp, maxLines = 1)
                                        androidx.compose.foundation.text.BasicTextField(typed, { typed = it }, singleLine = true,
                                            textStyle = androidx.compose.ui.text.TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                                            cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Send),
                                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSend = { sendTyped(); defaultKeyboardAction(androidx.compose.ui.text.input.ImeAction.Done) }),
                                            modifier = Modifier.fillMaxWidth())
                                    }
                                    if (typed.isNotBlank()) IconButton(onClick = { sendTyped() }, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                    } else

                                    // Lens Button
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                            if (screenshot != null) {
                                                // Trigger Lens directly as this is the explicit Lens button
                                                // but do NOT change the global preference.
                                                val path = ImageUtils.saveBitmap(context, screenshot)
                                                val uri = android.net.Uri.fromFile(java.io.File(path))
                                                searchWithGoogleLens(uri, context)
                                                // Lens is launching on top: stop close from
                                                // reordering the previous app back over it.
                                                CircleToSearchAccessibilityService.instance?.suppressNextReturnToApp()
                                                onClose()
                                            }
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(painterResource(id = com.umutk.pulse.R.drawable.cts_circletosearch), contentDescription = stringResource(R.string.cts_cd_lens), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                                    }
                                }
                            }

                            // Circular Button: Translate
                            // Short press: freeze CTS (chrome hides, screenshot stays) and run the module's
                            //   translator overlay on the capture; close/back returns to Circle to Search.
                            // Long press: close CTS and run the same overlay on the real screen (bubble behavior).
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .combinedClickable(
                                        onClick = {
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                            val bmp = screenshot
                                            if (bmp == null) {
                                                android.widget.Toast.makeText(context, context.getString(R.string.cts_toast_translate_unavailable), android.widget.Toast.LENGTH_SHORT).show()
                                                return@combinedClickable
                                            }
                                            selectionRect = null
                                            selectedBitmap = null
                                            isSearching = false
                                            currentPathPoints.clear()
                                            scope.launch { selectionAnim.snapTo(0f) }

                                            liveTranslate = bmp
                                        },
                                        onLongClick = {
                                            translateLiveScreen()
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painterResource(id = com.umutk.pulse.R.drawable.cts_translate_indic_24px),
                                    contentDescription = stringResource(R.string.cts_cd_translate),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // ── ROW 2: Action buttons ───────────────────────────────
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 0.dp), // Maximize space for labels
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            @Composable
                            fun BottomBarButton(
                                label: String, 
                                icon: @Composable () -> Unit, 
                                enabled: Boolean = true,
                                onClick: () -> Unit
                            ) {
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        FilledTonalIconButton(
                                            onClick = { 
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                onClick() 
                                            },
                                            enabled = enabled,
                                            modifier = Modifier.size(48.dp),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                                contentColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                            )
                                        ) { icon() }
                                        
                                        // (sideways the bar is a third of the screen: the icons alone, no names under them)
                                        if (!ctsLand) Spacer(modifier = Modifier.height(4.dp))
                                        
                                        if (!ctsLand) Text(
                                            text = label, 
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp, 
                                                lineHeight = 12.sp,
                                                letterSpacing = (-0.4).sp,
                                                fontWeight = FontWeight.Medium
                                            ), 
                                            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f), 
                                            textAlign = TextAlign.Center, 
                                            maxLines = 1,
                                            overflow = TextOverflow.Visible,
                                            modifier = Modifier.padding(horizontal = 0.dp)
                                        )
                                    }
                                }
                            }

                            // Camera — needs no dialog when access is already there.
                            // Granted → the module's live camera (full live-translate
                            // experience). Not granted → the system camera via
                            // ACTION_IMAGE_CAPTURE, which never prompts, instead of
                            // dropping the user into the module just to hit a
                            // permission dialog they did not ask for.
                            BottomBarButton(stringResource(R.string.cts_label_camera), {
                                Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(22.dp))
                            }) {
                                launchSystemCapture()
                            }

                            // More Apps
//                            BottomBarButton("More Apps", { Icon(Icons.Default.Apps, null) }) {
//                                showMoreAppsSheet = true
//                            }

                            // Pin
//                            val isPinEnabled = selectedBitmap != null
//                            BottomBarButton(
//                                label = "Pin",
//                                icon = { Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(22.dp)) },
//                                enabled = isPinEnabled
//                            ) {
//                                selectedBitmap?.let { bmp ->
//                                    CircleToSearchAccessibilityService.pinArea(bmp, selectionRect ?: android.graphics.Rect())
//                                    (context as? android.app.Activity)?.finish()
//                                }
//                            }

                            // Smart Entity Extractor — instant OCR over the screenshot using
                            // the translator module's recognition (no Tesseract, no re-OCR).
                            // COMMENTED OUT: SmartScan now runs automatically (default on) —
                            // extraction now runs automatically when the OCR completes. Restore this
                            // button to bring back manual triggering:
                            /*
                            BottomBarButton(stringResource(R.string.cts_label_smartscan), { Icon(Icons.Default.Search, null, modifier = Modifier.size(22.dp)) }) {
                                isEntityExtractMode = true
                                if (detectedEntities.isEmpty() && !isExtractingEntities) {
                                    isExtractingEntities = true
                                    val cachedWords = instantWords?.sourceWords
                                    val scanGeneration = entityScanGeneration
                                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                        val bmp = screenshot ?: return@launch
                                        val sourceWords = cachedWords ?: InstantOcrScanner.scan(context, bmp) { }?.words?.sourceWords
                                        if (sourceWords == null) {
                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                isExtractingEntities = false
                                            }
                                            return@launch
                                        }
                                        val entities = mutableListOf<SmartEntity>()

                                        val urlRegex = CTS_URL_RE
                                        val emailRegex = android.util.Patterns.EMAIL_ADDRESS.toRegex()
                                        val phoneRegexLine = Regex("""(\+?[\d\s\-\(\)]{9,20})""")
                                        val upiRegex = Regex("""[a-zA-Z0-9.\-_]{2,256}@[a-zA-Z]{2,64}""")

                                        // Group recognized words into lines; phone matches map into
                                        // the line's union bounds by character ratio, like before.
                                        sourceWords.groupBy { it.lineIndex }.forEach { (_, lineWords) ->
                                            val lineText = CtsLinkFix.fix(lineWords.joinToString(" ") { it.text })
                                            var left = Float.MAX_VALUE
                                            var top = Float.MAX_VALUE
                                            var right = -Float.MAX_VALUE
                                            var bottom = -Float.MAX_VALUE
                                            lineWords.forEach { w ->
                                                left = min(left, w.bounds.cx - w.bounds.width / 2f)
                                                top = min(top, w.bounds.cy - w.bounds.height / 2f)
                                                right = max(right, w.bounds.cx + w.bounds.width / 2f)
                                                bottom = max(bottom, w.bounds.cy + w.bounds.height / 2f)
                                            }
                                            phoneRegexLine.findAll(lineText).forEach { match ->
                                                val phoneCandidate = match.value.trim()
                                                if (ctsLooksPhone(lineText, match.range, phoneCandidate)) {
                                                    val startIdx = match.range.first
                                                    val endIdx = match.range.last + 1
                                                    val ratioStart = startIdx.toFloat() / lineText.length.coerceAtLeast(1)
                                                    val ratioEnd = endIdx.toFloat() / lineText.length.coerceAtLeast(1)
                                                    val entityBounds = android.graphics.RectF(
                                                        left + (ratioStart * (right - left)),
                                                        top,
                                                        left + (ratioEnd * (right - left)),
                                                        bottom
                                                    )
                                                    if (CtsOpt.phoneChips) entities.add(SmartEntity.Phone(phoneCandidate, entityBounds, context.getString(R.string.cts_entity_type_phone)))
                                                }
                                            }
                                        }
                                        sourceWords.forEach { word ->
                                            val txt = word.text.trim()
                                            val wordBounds = android.graphics.RectF(
                                                word.bounds.cx - word.bounds.width / 2f,
                                                word.bounds.cy - word.bounds.height / 2f,
                                                word.bounds.cx + word.bounds.width / 2f,
                                                word.bounds.cy + word.bounds.height / 2f
                                            )
                                            if (emailRegex.matches(txt)) entities.add(SmartEntity.Email(txt, wordBounds, context.getString(R.string.cts_entity_type_email)))
                                            else if (upiRegex.matches(txt)) entities.add(SmartEntity.Upi(txt, wordBounds, context.getString(R.string.cts_entity_type_upi)))
                                            else if (urlRegex.matches(txt) && !ctsLooksLikeFileName(txt)) entities.add(ctsUrlEntity(txt, wordBounds, context.getString(R.string.cts_entity_type_link), screen = uploadedImage == null))
                                        }
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                            isExtractingEntities = false
                                            // Discard results if the canvas image changed mid-scan.
                                            if (scanGeneration == entityScanGeneration) {
                                                detectedEntities = entities
                                            }
                                        }
                                    }
                                }
                            }
                            */

                            // Donate
//                            BottomBarButton("Donate", { Icon(painterResource(id = com.umutk.pulse.R.drawable.cts_donation), null, modifier = Modifier.size(22.dp)) }) {
//                                showDonateSheet = true
//                            }

                            // QR Scan
                            BottomBarButton(stringResource(R.string.cts_label_scan_qr), { Icon(Icons.Default.QrCode, null) }) {
                                qrScanBitmap = selectedBitmap ?: screenshot
                                showQrSheet = true
                            }

                            // Fullscreen
                            BottomBarButton(stringResource(R.string.cts_label_fullscreen), { Icon(Icons.Default.Fullscreen, null) }) {
                                if (screenshot != null) {
                                    // Full-image selection in screen space (view size, not bitmap size).
                                    val viewW = if (canvasSizePx.width > 0) canvasSizePx.width else screenshot.width
                                    val viewH = if (canvasSizePx.height > 0) canvasSizePx.height else screenshot.height
                                    selectionRect = Rect(0, 0, viewW, viewH)
                                    currentPathPoints.clear()
                                    scope.launch { 
                                        selectionAnim.snapTo(0f)
                                        selectionAnim.animateTo(1f, tween(600))
                                        selectedBitmap = screenshot
                                        isSearching = true 
                                    }
                                }
                            }

                            // Gallery — camera-or-gallery sheet. Neither tile needs a
                            // permission: the camera writes into our FileProvider, and
                            // the gallery tile opens the system photo picker.
                            BottomBarButton(stringResource(R.string.cts_label_gallery), { Icon(painterResource(id = com.umutk.pulse.R.drawable.cts_ic_gallery), null, modifier = Modifier.size(22.dp)) }) {
                                showImageSource = true
                            }

                            // Screen — translate the current live screen (same as long-pressing
                            // Translate). Only with accessibility: assistant permission can't
                            // offer the live screen behavior, so the button is hidden.
                            if (CircleToSearchAccessibilityService.instance != null) {
                                BottomBarButton(stringResource(R.string.cts_label_translate_screen), {
                                    Icon(
                                        painterResource(id = com.umutk.pulse.R.drawable.cts_translate_screen),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }) {
                                    translateLiveScreen()
                                }
                            }
                        }
                    }
                }
            }

            // Phase 44: Smart Entity Extractor Exit Overlay (Full Screen tap capture)
            if (isEntityExtractMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2550f)
                        .pointerInput(Unit) {
                            detectTapGestures {
                                isEntityExtractMode = false
                            }
                        }
                )
            }

            // 4. Selection Actions (Share/Save/Pin) - in-window toolbar styled like the
            // system text-selection toolbar. Drawn inside the scaffold content so the
            // bottom sheet always covers it (lower z than the sheet).
            if (selectionRect != null && selectionAnim.value == 1f && !isTranslatorMode) {
                val rect = selectionRect!!
                val density = androidx.compose.ui.platform.LocalDensity.current
                val leftPx = rect.left.toFloat()
                val topPx = rect.top.toFloat()
                val rightPx = rect.right.toFloat()
                val bottomPx = rect.bottom.toFloat()

                val leftDp = with(density) { leftPx.toDp() }
                val topDp = with(density) { topPx.toDp() }
                val rightDp = with(density) { rightPx.toDp() }
                val bottomDp = with(density) { bottomPx.toDp() }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2000f)
                ) {
                    val screenWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
                    val screenHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
                    val centerX = (leftDp + rightDp) / 2
                    Box(
                        modifier = Modifier
                            .offset(
                                x = (centerX - 160.dp).coerceIn(0.dp, screenWidth - 320.dp),
                                y = if (topPx > 200f) (topDp - 72.dp).coerceAtLeast(16.dp) else (bottomDp + 16.dp).coerceAtMost(screenHeight - 80.dp)
                            )
                            .width(320.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = CircleShape,
                            tonalElevation = 4.dp,
                            shadowElevation = 8.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // SHARE
                                androidx.compose.material3.FilledTonalButton(
                                    onClick = {
                                        if (selectedBitmap != null) {
                                            scope.launch {
                                                try {
                                                    val fileName = "selection_${java.util.UUID.randomUUID()}.png"
                                                    val path = ImageUtils.saveBitmap(context, selectedBitmap!!, fileName)
                                                    val file = java.io.File(path)
                                                    val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".files", file)
                                                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                        type = "image/png"
                                                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                                        clipData = android.content.ClipData.newRawUri("Selection", uri)
                                                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    com.umutk.pulse.extras.cts.OverlayActivity.goingAway(); context.startActivity(android.content.Intent.createChooser(shareIntent, context.getString(R.string.cts_share_chooser_title)).apply {
                                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    })
                                                } catch (e: Exception) {
                                                    android.util.Log.e("CircleToSearch", "Failed to share selection", e)
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.height(48.dp),
                                    shape = CircleShape,
                                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    elevation = null,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.cts_label_share),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                                        )
                                    )
                                }

                                // SAVE
                                androidx.compose.material3.FilledTonalButton(
                                    onClick = {
                                        if (selectedBitmap != null) {
                                            val success = ImageUtils.saveToGallery(context, selectedBitmap!!)
                                            if (success) {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                android.widget.Toast.makeText(context, context.getString(R.string.cts_toast_saved_to_gallery), android.widget.Toast.LENGTH_SHORT).show()
                                            } else {
                                                android.widget.Toast.makeText(context, context.getString(R.string.cts_toast_failed_to_save), android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.height(48.dp),
                                    shape = CircleShape,
                                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    elevation = null,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.cts_save),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                                        )
                                    )
                                }

                                // HD: the same picture, larger, from the web
                                CtsHdButton(selectedBitmap, MaterialTheme.colorScheme.onSurface)

                                // PIN
                                androidx.compose.material3.FilledTonalButton(
                                    onClick = {
                                        if (selectedBitmap != null && selectionRect != null) {
                                            val pinned = CircleToSearchAccessibilityService.pinArea(selectedBitmap!!, selectionRect!!)
                                            if (pinned) {
                                                (context as? android.app.Activity)?.finish()
                                            } else {
                                                android.widget.Toast.makeText(context, context.getString(R.string.cts_toast_accessibility_permission_needed), android.widget.Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.height(48.dp),
                                    shape = CircleShape,
                                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    elevation = null,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.cts_pin),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

        // --- NEW: QR Overlay Chips (High Layer) ---
        if (screenshot != null && !isTranslatorMode) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().zIndex(2500f)) {
                val screenWidth = maxWidth
                val screenHeight = maxHeight
                val bitmapWidth = screenshot.width.toFloat()
                val bitmapHeight = screenshot.height.toFloat()
                // ContentScale.Fit mapping — chips sit over the letterboxed image, in dp.
                val t = fitMapping(screenWidth.value, screenHeight.value, bitmapWidth, bitmapHeight)

                android.util.Log.d("CircleToSearch", "Rendering QR Chips: count=${detectedQrCodes.size}")
                detectedQrCodes.forEach { qr ->
                    qr.bounds?.let { bounds ->
                        val chipX = t.offsetX + bounds.centerX() * t.scale
                        val chipY = t.offsetY + bounds.centerY() * t.scale
                        val isUrl = qr.result is QrResult.Url

                        // Using a Box with pointerInput to consume taps and prevent circling
                        Box(
                            modifier = Modifier
                                .offset(x = chipX.dp - 24.dp, y = chipY.dp - 24.dp)
                                .size(48.dp)
                                .shadow(6.dp, CircleShape)
                                .background(Color.Black, CircleShape)
                                .border(1.5.dp, if(isUrl) Color(0xFF1A73E8) else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
                                .pointerInput(qr) {
                                    detectTapGestures {
                                        selectedQrResult = qr
                                        qrScanBitmap = null 
                                        showQrSheet = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.QrCode, 
                                null, 
                                tint = Color.White, 
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        
                        val label = qrResultShortLabel(qr.result, context)
                        if (label.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .offset(x = chipX.dp + 28.dp, y = chipY.dp - 12.dp)
                                    .pointerInput(qr) {
                                        detectTapGestures {
                                            selectedQrResult = qr
                                            qrScanBitmap = null 
                                            showQrSheet = true
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF0A0A0A),
                                tonalElevation = 4.dp,
                                shadowElevation = 4.dp,
                                border = if(isUrl) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1A73E8).copy(alpha = 0.3f)) else null
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontWeight = if(isUrl) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pulse: every code found on the screen also stands in a row at the top, readable at once (a link opens with one tap, anything else opens its sheet)
        if (screenshot != null && !isTranslatorMode && detectedQrCodes.isNotEmpty()) {
            // each code's chip stands on the code itself (centred over it); a code with no known place sits at the top
            BoxWithConstraints(Modifier.fillMaxSize().zIndex(2600f)) {
                val tq = fitMapping(maxWidth.value, maxHeight.value, screenshot.width.toFloat(), screenshot.height.toFloat())
                detectedQrCodes.forEachIndexed { qi, qr ->
                    val url = (qr.result as? QrResult.Url)?.url
                    val bq = qr.bounds
                    if (bq != null) return@forEachIndexed
                    val qx = if (bq != null) tq.offsetX + bq.centerX() * tq.scale else maxWidth.value / 2f
                    val qy = if (bq != null) tq.offsetY + bq.centerY() * tq.scale else 90f + qi * 44f
                    Row(
                        Modifier.layout { m, c -> val p = m.measure(c.copy(minWidth = 0, minHeight = 0)); layout(c.maxWidth, c.maxHeight) { p.place((qx.dp.roundToPx() - p.width / 2).coerceIn(8, (c.maxWidth - p.width - 8).coerceAtLeast(8)), (qy.dp.roundToPx() - p.height / 2).coerceAtLeast(0)) } }
                            .clip(RoundedCornerShape(18.dp)).background(Color.Black).border(1.dp, Color.White.copy(alpha = .35f), RoundedCornerShape(18.dp))
                            .clickable {
                                if (!com.umutk.pulse.extras.cts.utils.QrScanner.open(context, qr.result)) { selectedQrResult = qr; qrScanBitmap = null; showQrSheet = true }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.QrCode, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(qrResultShortLabel(qr.result, context).ifEmpty { qr.rawText }, color = Color.White, fontSize = 13.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp).widthIn(max = 240.dp))
                    }
                }
            }
        }

        // --- Phase 44: Smart Entity Extractor Overlay Chips ---
        if (detectedEntities.isNotEmpty() && screenshot != null) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().zIndex(2600f)) {
                val screenWidth = maxWidth
                val screenHeight = maxHeight
                val bitmapWidth = screenshot.width.toFloat()
                val bitmapHeight = screenshot.height.toFloat()
                // ContentScale.Fit mapping — chips sit over the letterboxed image, in dp.
                val t = fitMapping(screenWidth.value, screenHeight.value, bitmapWidth, bitmapHeight)

                if (isExtractingEntities) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            androidx.compose.material3.CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(16.dp))
                            Text(stringResource(R.string.cts_label_extracting_entities), color = Color.White)
                        }
                    }
                }

                detectedEntities.forEach { entity ->
                    val chipX = t.offsetX + entity.bounds.centerX() * t.scale
                    val chipY = t.offsetY + entity.bounds.centerY() * t.scale

                    // Main Chip Icon
                    Box(
                        modifier = Modifier
                            .offset(x = chipX.dp - 24.dp, y = chipY.dp - 24.dp)
                            .size(48.dp)
                            .shadow(6.dp, CircleShape)
                            .background(Color.Black, CircleShape)
                            .border(1.5.dp, entity.sourceColor, CircleShape)
                            .clickable {
                                try {
                                    // Auto-copy clicked content to clipboard
                                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    val clip = android.content.ClipData.newPlainText(entity.typeName, entity.text)
                                    clipboard.setPrimaryClip(clip)

                                    val intent = when(entity) {
                                        is SmartEntity.Url -> android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(if (entity.cut) (com.umutk.pulse.extras.cts.CtsScreenLinks.complete(entity.text + "…") ?: ("https://www.google.com/search?q=" + android.net.Uri.encode(entity.text))) else if (!entity.text.startsWith("http")) "http://${entity.text}" else entity.text))
                                        is SmartEntity.Email -> android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:${entity.text}"))
                                        is SmartEntity.Phone -> android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:${entity.text}"))
                                        is SmartEntity.Upi -> android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("upi://pay?pa=${entity.text}"))
                                    }
                                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                    detectedEntities = emptyList()
                                    isEntityExtractMode = false
                                } catch (e: Exception) {}
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(entity.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    
                    // Label Chip
                    Surface(
                        modifier = Modifier
                            .offset(x = chipX.dp + 28.dp, y = chipY.dp - 12.dp)
                            .clickable {
                                try {
                                    val intent = when(entity) {
                                        is SmartEntity.Url -> android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(if (entity.cut) (com.umutk.pulse.extras.cts.CtsScreenLinks.complete(entity.text + "…") ?: ("https://www.google.com/search?q=" + android.net.Uri.encode(entity.text))) else if (!entity.text.startsWith("http")) "http://${entity.text}" else entity.text))
                                        is SmartEntity.Email -> android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:${entity.text}"))
                                        is SmartEntity.Phone -> android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:${entity.text}"))
                                        is SmartEntity.Upi -> android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("upi://pay?pa=${entity.text}"))
                                    }
                                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                    detectedEntities = emptyList()
                                    isEntityExtractMode = false
                                } catch (e: Exception) {}
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0A0A0A),
                        tonalElevation = 4.dp,
                        shadowElevation = 4.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, entity.sourceColor.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = if (entity is SmartEntity.Url && entity.cut) com.umutk.pulse.tr("Cut off: ", "Eksik: ") + entity.text + "…" else entity.text,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Input shield while the translator overlay owns the screen: consumes touches so
        // the hidden chrome underneath can't be tapped (module windows sit above this).
        if (isTranslatorMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(4000f)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
            )
        }

        liveTranslate?.let { b -> CtsLiveTranslate(b) { liveTranslate = null } }

        // no window for a code any more: a link (phone, place) opens at once, anything else (a product number, text) is searched in CTS's own results
        LaunchedEffect(showQrSheet) {
            if (!showQrSheet) return@LaunchedEffect
            val q = selectedQrResult ?: detectedQrCodes.firstOrNull()
            showQrSheet = false; selectedQrResult = null
            if (q == null || com.umutk.pulse.extras.cts.utils.QrScanner.open(context, q.result)) return@LaunchedEffect
            val query = q.rawText.trim().ifEmpty { return@LaunchedEffect }
            webScrolled = false
            webMerged = webMergedLayout == "own"
            webOthersOff = !uiPreferences.getOthersOn()
            webSheetTop = null; webTouched = false; webSelBounds = null
            webSearchQuery = query
            val first = webSearchEngines.firstOrNull() ?: com.umutk.pulse.extras.cts.data.privacyEngineForText(query)
            showWebSearchPicker = false
            webSearchEngine = first
            if (!webSearchInitialized.contains(first)) webSearchInitialized.add(first)
        }
        // QR Code Result Sheet (no longer shown)
        if (showQrSheet && false) {
            // Full-screen invisible overlay to catch "click outside"
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(2500f)
                    .background(Color.Black.copy(alpha = 0.01f)) // Almost invisible but catches taps
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { 
                        showQrSheet = false
                        selectedQrResult = null
                    }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
                    .zIndex(3000f),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Ensure BackHandler is active when sheet is shown
                androidx.activity.compose.BackHandler {
                    showQrSheet = false
                    selectedQrResult = null
                }

                QrCodeResultSheet(
                    context = context,
                    bitmap = qrScanBitmap,
                    onDismiss = { 
                        showQrSheet = false
                        selectedQrResult = null
                    },
                    initialResults = detectedQrCodes,
                    initialPage = if (selectedQrResult != null) detectedQrCodes.indexOf(selectedQrResult!!) else 0
                )
            }
        }

        // Privacy web search: a compact floating dock appears centered on screen when the
        // user taps Web search; picking an engine opens the results sheet. Tabs are lazily
        // created on first open and reloaded only when the query changes.
        if (showWebSearchPicker) {
            // Scrim: tap anywhere outside the dock to dismiss.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(3000f)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .pointerInput(Unit) {
                        detectTapGestures { showWebSearchPicker = false }
                    },
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(3001f)
                    .pointerInput(Unit) { detectTapGestures { showWebSearchPicker = false } },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        // Swallow taps inside the dock so they don't dismiss it.
                        .pointerInput(Unit) { detectTapGestures {} },
                ) {
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(
                            text = "\"${webSearchQuery}\"",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                        ) {
                            items(webSearchEngines.size) { index ->
                                val engine = webSearchEngines[index]
                                // Launcher-style dock entry: the engine's favicon over its name.
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            // Lazy open: the tab's WebView is created on first
                                            // selection, never before.
                                            if (!webSearchInitialized.contains(engine)) {
                                                webSearchInitialized.add(engine)
                                            }
                                            webSearchEngine = engine
                                            showWebSearchPicker = false
                                        }
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                ) {
                                    Image(
                                        painter = painterResource(engine.iconRes),
                                        contentDescription = engine.getDisplayName(context),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = engine.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (webSearchEngine != null && webSearchQuery != null) {
            // In-screen sheet instead of ModalBottomSheet: a modal sheet's drag gesture
            // scrolls the sheet instead of the results WebView. This sheet has no drag of
            // its own — the WebView always owns vertical drags. Close via back, scrim tap.
            // Back mirrors the visual search: webview history first, sheet close only
            // when there is nothing left to go back to.
            BackHandler {
                val currentWebView = webSearchEngine?.let { webSearchViews[it] }
                // the search's own redirects are no steps: back goes through the pages only after the sheet was used (a link opened in it)
                if (webTouched && currentWebView != null && currentWebView.canGoBack()) {
                    currentWebView.goBack()
                } else {
                    webSearchEngine = null
                }
            }
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    // no touch handling of its own: a touch on the screen above the sheet goes straight to the words below it (a new pick
                    // replaces the results; the sheet no longer closes and drops the picked text on that touch)
                    .zIndex(2900f),
            ) {
                val density = androidx.compose.ui.platform.LocalDensity.current
                val fullH = constraints.maxHeight.toFloat()
                val minTop = fullH * .06f
                val maxTop = fullH * .72f
                // just under the picked words, else near the top
                val autoTop = webSelBounds?.let { (it.bottom + with(density) { 14.dp.toPx() }).coerceIn(minTop, maxTop) } ?: (fullH * .08f)
                val sheetTop = (webSheetTop ?: if (webSheetLow) fullH * .8f else autoTop).coerceIn(0f, fullH * .9f)
                // the sheet rises slowly when it opens (about 3.5 times slower than before)
                var sheetOpened by remember { mutableStateOf(false) }
                // one frame drawn closed first, so the rise is always seen; a soft ease-out with no snap at the end
                LaunchedEffect(Unit) { androidx.compose.runtime.withFrameNanos { }; kotlinx.coroutines.delay(40); sheetOpened = true }
                val slide by androidx.compose.animation.core.animateFloatAsState(if (sheetOpened) 0f else 1f, androidx.compose.animation.core.tween(760, easing = androidx.compose.animation.core.CubicBezierEasing(.16f, 1f, .3f, 1f)), label = "sheetRise")
                // a light dim with a clear window around the picked words; the page behind is softened, the words are not
                val hole = webSelBounds
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val dim = Color.Black.copy(alpha = 0.32f * (1f - slide))
                    if (hole == null) drawRect(dim) else {
                        val pad = 6.dp.toPx()
                        val path = androidx.compose.ui.graphics.Path().apply {
                            fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                            addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                            addRoundRect(androidx.compose.ui.geometry.RoundRect(hole.left - pad, hole.top - pad, hole.right + pad, hole.bottom + pad, androidx.compose.ui.geometry.CornerRadius(10.dp.toPx())))
                        }
                        drawPath(path, dim)
                    }
                }
                // The tab strip matches the loaded page's own background, so its text and
                // borders derive from the page's luminance, NOT the app theme.
                val bgIsDark = true
                val tabTextSelected = if (bgIsDark) Color.White else Color(0xFF1B1B1F)
                val tabBorderSelected = if (bgIsDark) Color.White.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.3f)

                Column(
                    modifier = Modifier
                        .offset { androidx.compose.ui.unit.IntOffset(0, (sheetTop + slide * (fullH - sheetTop)).toInt()) }
                        .fillMaxWidth()
                        .height(with(density) { (fullH - sheetTop).toDp() })
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(webSearchPageBg)
                        // the sheet was touched (the Copy bar goes away)
                        .pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); if (e.changes.any { it.pressed }) webTouched = true } } }
                        // Swallow taps on the chrome so they never reach the screen below.
                        .pointerInput(Unit) { detectTapGestures {} },
                ) {
                    // the pill and the tab strip move the sheet: up for more page, down to see more of the screen, far down closes it
                    // a quick flick up opens the sheet over the whole screen with Pulse's own results; a slow drag just moves it
                    var dragStartAt by remember { mutableStateOf(0L) }
                    var dragFrom by remember { mutableStateOf(0f) }
                    // the gesture reads the latest start position: captured once, a later selection moved it and the drag jumped or did not move
                    val autoTopNow by rememberUpdatedState(if (webSheetLow) fullH * .8f else autoTop)
                    val dragMod = Modifier.pointerInput(fullH) {
                        detectVerticalDragGestures(
                            onDragStart = { dragStartAt = System.currentTimeMillis(); dragFrom = webSheetTop ?: autoTopNow },
                            onDragEnd = {
                                val now = webSheetTop ?: autoTopNow
                                val quick = System.currentTimeMillis() - dragStartAt < 320 && dragFrom - now > 40f
                                when {
                                    now > fullH * .82f -> { webSearchEngine = null; webSheetTop = null }
                                    quick || now < fullH * .1f -> { webSheetTop = 0f; webMerged = true; webMergedLayout = "own"; webScrolled = false }
                                }
                            },
                        ) { _, dy: Float -> webSheetTop = ((webSheetTop ?: autoTopNow) + dy).coerceIn(0f, fullH * .9f) }
                    }
                    Column(Modifier.fillMaxWidth().background(Color.Black).then(dragMod)) {
                        // the pill has a wide, unseen grip around it: the whole strip moves the sheet
                        Box(Modifier.fillMaxWidth().height(26.dp), contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .background(
                                        color = if (bgIsDark) Color.White.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(2.dp)
                                    )
                            )
                        }
                        // icon tabs side by side: merged first, then Google, DuckDuckGo, the rest; the merged view's layouts sit folded on the far right
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            @Composable
                            @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                            fun tabBox(selected: Boolean, onClick: () -> Unit, onLong: (() -> Unit)? = null, content: @Composable () -> Unit) {
                                Box(
                                    Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) tabBorderSelected.copy(alpha = .18f) else Color.Transparent)
                                        .border(1.dp, if (selected) tabBorderSelected else Color.Transparent, RoundedCornerShape(14.dp))
                                        .combinedClickable(onClick = onClick, onLongClick = onLong),
                                    contentAlignment = Alignment.Center,
                                ) { content() }
                            }
                            tabBox(webMerged, { webMerged = true; webScrolled = false }) { CtsSparkle(Modifier.size(24.dp), lit = webMerged) }
                            // the sources fold into one button; opened, their logos line up and one is picked
                            var srcOpen by remember { mutableStateOf(false) }
                            tabBox(srcOpen, { srcOpen = !srcOpen }) { CIc(if (srcOpen) "close" else "globe", tabTextSelected, 22.dp) }
                            webSearchEngines.forEach { engine ->
                                if (!srcOpen && (webMerged || webSearchEngine != engine)) return@forEach
                                var tabMenu by remember { mutableStateOf(false) }
                                Box {
                                tabBox(!webMerged && webSearchEngine == engine, {
                                    srcOpen = false
                                    webMerged = false
                                    webSearchEngine = engine
                                    webScrolled = false
                                    if (!webSearchInitialized.contains(engine)) webSearchInitialized.add(engine)
                                }, onLong = { tabMenu = true }) {
                                    androidx.compose.foundation.Image(
                                        androidx.compose.ui.res.painterResource(engine.iconRes), engine.getDisplayName(context),
                                        Modifier.size(24.dp),
                                    )
                                }
                                // hold a source: open its results in the browser, or copy their link
                                androidx.compose.material3.DropdownMenu(
                                    expanded = tabMenu, onDismissRequest = { tabMenu = false },
                                    containerColor = Color.Black, border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2A2A2A)), tonalElevation = 0.dp,
                                ) {
                                    val link = webSearchQuery?.let { engine.searchUrl(it) }
                                    androidx.compose.material3.DropdownMenuItem(
                                        leadingIcon = { CIc("send", Color.White, 18.dp) },
                                        text = { Text(com.umutk.pulse.tr("Open in browser", "Tarayıcıda aç"), color = Color.White) },
                                        onClick = { tabMenu = false; link?.let { u -> runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } } },
                                    )
                                    androidx.compose.material3.DropdownMenuItem(
                                        leadingIcon = { CIc("copy", Color.White, 18.dp) },
                                        text = { Text(com.umutk.pulse.tr("Copy link", "Bağlantıyı kopyala"), color = Color.White) },
                                        onClick = { tabMenu = false; link?.let { u -> (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("link", u)) } },
                                    )
                                }
                                }
                            }
                        }
                        if (webMerged) {
                            // the merged view's layouts, folded to the one in use; tapped, the four open and one is picked
                            var layOpen by remember { mutableStateOf(false) }
                            @Composable
                            fun layIcon(lay: String, on: Boolean) {
                                androidx.compose.foundation.Canvas(Modifier.size(18.dp)) {
                                    val c = tabTextSelected.copy(alpha = if (on) 1f else .6f)
                                    val g = 2.dp.toPx(); val r = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx())
                                    val w = size.width; val h = size.height
                                    fun box(x: Float, y: Float, bw: Float, bh: Float) = drawRoundRect(c, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(bw, bh), r)
                                    when (lay) {
                                        // Pulse's own page: a box on top (the answer), lines under it (the results)
                                        "own" -> { box(0f, 0f, w, h * .4f); box(0f, h * .4f + g, w, h * .14f); box(0f, h * .62f + g, w * .8f, h * .14f); box(0f, h * .84f + g, w * .9f, h * .14f) }
                                        "stack" -> { box(0f, 0f, w, h * .58f); box(0f, h * .58f + g, (w - g) / 2, h * .42f - g); box((w + g) / 2, h * .58f + g, (w - g) / 2, h * .42f - g) }
                                        "single" -> { box(0f, 0f, w, (h - g) / 2); box(0f, (h + g) / 2, w, (h - g) / 2) }
                                        else -> { val s2 = (w - g) / 2; box(0f, 0f, s2, s2); box(s2 + g, 0f, s2, s2); box(0f, s2 + g, s2, s2); box(s2 + g, s2 + g, s2, s2) }
                                    }
                                }
                            }
                            Row(Modifier.animateContentSize(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf("own", "stack", "single", "grid").forEach { lay ->
                                    val on = webMergedLayout == lay
                                    if (!layOpen && !on) return@forEach
                                    Box(
                                        Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, if (on && layOpen) tabBorderSelected else Color.Transparent, RoundedCornerShape(10.dp))
                                            .clickable { if (!layOpen) layOpen = true else { webMergedLayout = lay; ctsUi.edit().putString("merged_layout", lay).apply(); layOpen = false } },
                                        contentAlignment = Alignment.Center,
                                    ) { layIcon(lay, on) }
                                }
                            }
                        }
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    // Results: one (lazily created) WebView per opened tab; reload only when
                    // the query changes — never on navigation inside the results page.
                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        val currentQuery = webSearchQuery
                        webSearchEngines.forEach { engine ->
                            if (webSearchInitialized.contains(engine) && currentQuery != null) {
                                key(engine) {
                                    AndroidView(
                                        factory = { ctx ->
                                            val webView = createPrivacyWebView(ctx)
                                            if (android.os.Build.VERSION.SDK_INT >= 23) webView.setOnScrollChangeListener { _, _, y, _, _ -> if (engine == webSearchEngine) webScrolled = y > 240 }
                                            webSearchViews[engine] = webView
                                            webSearchLoadedQuery[engine] = currentQuery
                                            webView.loadUrl(engine.searchUrl(currentQuery))
                                            webView
                                        },
                                        update = { webView ->
                                            if (webSearchLoadedQuery[engine] != currentQuery) {
                                                webSearchLoadedQuery[engine] = currentQuery
                                                webView.loadUrl(engine.searchUrl(currentQuery))
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .zIndex(if (engine == webSearchEngine) 1f else 0f)
                                            .graphicsLayer {
                                                alpha = if (engine == webSearchEngine) 1f else 0f
                                            },
                                    )
                                }
                            }
                        }
                        // merged: every source at once, in the picked layout
                        if (webMerged && currentQuery != null) {
                            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().zIndex(4f).background(webSearchPageBg)) {
                                val boxW = maxWidth; val boxH = maxHeight
                                @Composable
                                fun mergedPage(engine: PrivacySearchEngine, mod: Modifier) {
                                    Column(mod.clip(RoundedCornerShape(14.dp)).border(1.dp, tabBorderSelected.copy(alpha = .5f), RoundedCornerShape(14.dp))) {
                                        Row(
                                            Modifier.fillMaxWidth().clickable {
                                                if (!webSearchInitialized.contains(engine)) webSearchInitialized.add(engine)
                                                webMerged = false; webSearchEngine = engine; webScrolled = false
                                            }.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(engine.iconRes), null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(engine.getDisplayName(context), color = tabTextSelected, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        }
                                        Box(Modifier.fillMaxWidth().weight(1f)) {
                                            key("merged", engine, currentQuery) {
                                                AndroidView(
                                                    factory = { c -> createPrivacyWebView(c).apply { loadUrl(engine.searchUrl(currentQuery)) } },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                    }
                                }
                                val gap = 8.dp
                                when (webMergedLayout) {
                                    "own" -> CtsOwnResults(currentQuery, { c -> createPrivacyWebView(c) }) { url ->
                                        // a result opens in the browser (the default); in the sheet's own page only when that was chosen
                                        if (!CtsOpt.openInSheet) { ctsOpenInBrowser(context, url); return@CtsOwnResults }
                                        val eng = webSearchEngine ?: webSearchEngines.first()
                                        webSearchEngine = eng
                                        if (!webSearchInitialized.contains(eng)) webSearchInitialized.add(eng)
                                        webMerged = false; webScrolled = false
                                        val wv = webSearchViews[eng]
                                        if (wv != null) wv.loadUrl(url) else ctsOpenInBrowser(context, url)
                                    }
                                    "grid" -> Column(Modifier.fillMaxSize().padding(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
                                        webSearchEngines.take(4).chunked(2).forEach { pair ->
                                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                                                pair.forEach { mergedPage(it, Modifier.weight(1f).fillMaxHeight()) }
                                            }
                                        }
                                    }
                                    "single" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
                                        webSearchEngines.forEach { mergedPage(it, Modifier.fillMaxWidth().height(boxH * .82f)) }
                                    }
                                    else -> Column(Modifier.fillMaxSize().padding(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
                                        mergedPage(webSearchEngines.first(), Modifier.fillMaxWidth().weight(.6f))
                                        Row(Modifier.fillMaxWidth().weight(.4f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(gap)) {
                                            webSearchEngines.drop(1).forEach { mergedPage(it, Modifier.width(boxW * .72f).fillMaxHeight()) }
                                        }
                                    }
                                }
                            }
                        }
                        // the main source fills the sheet; scrolled a little, the other sources come up at the bottom as small live pages
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !webMerged && webScrolled && currentQuery != null && !webOthersOff,
                            enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(),
                            exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut(),
                            modifier = Modifier.align(Alignment.BottomCenter).zIndex(5f),
                        ) {
                            val others = webSearchEngines.filter { it != webSearchEngine }.take(4)
                            Box {
                            Row(
                                Modifier.fillMaxWidth().background(webSearchPageBg.copy(alpha = .96f))
                                    .horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                others.forEach { engine ->
                                    Column(
                                        Modifier.width(150.dp).clip(RoundedCornerShape(14.dp))
                                            .border(1.dp, tabBorderSelected, RoundedCornerShape(14.dp))
                                            .clickable {
                                                if (!webSearchInitialized.contains(engine)) webSearchInitialized.add(engine)
                                                webSearchEngine = engine; webScrolled = false
                                            }
                                    ) {
                                        Text(engine.getDisplayName(context), color = tabTextSelected, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                        Box(Modifier.fillMaxWidth().height(110.dp)) {
                                            key("mini", engine) {
                                                AndroidView(
                                                    factory = { c -> createPrivacyWebView(c).apply { isClickable = false; setOnTouchListener { _, _ -> true }; scaleX = 1f; loadUrl(engine.searchUrl(currentQuery ?: "")) } },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                            // the card takes the tap, not the small page
                                            Box(Modifier.fillMaxSize().clickable {
                                                if (!webSearchInitialized.contains(engine)) webSearchInitialized.add(engine)
                                                webSearchEngine = engine; webScrolled = false
                                            })
                                        }
                                    }
                                }
                            }
                            Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp).clip(CircleShape).background(Color.Black.copy(alpha = .7f)).clickable { webOthersOff = true }, contentAlignment = Alignment.Center) {
                                CIc("close", Color.White, 14.dp)
                            }
                            }
                        }
                    }
                }
            }
        }

        // "Ask every time": a small confirmation dialog with a dimmed background —
        // the crop stays on-device until the user confirms.
        if (askConfirmVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(3000f)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .pointerInput(Unit) { detectTapGestures { askConfirmVisible = false } },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .padding(horizontal = 40.dp)
                        .widthIn(max = 320.dp)
                        // Swallow taps inside the dialog so they don't dismiss it.
                        .pointerInput(Unit) { detectTapGestures {} },
                ) {
                    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
                        Text(
                            text = stringResource(R.string.cts_ask_visual_search_prompt),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { askConfirmVisible = false }) {
                                Text(stringResource(R.string.cts_ask_confirm_no))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(onClick = {
                                askConfirmVisible = false
                                val overrideMethod = searchModeOverride?.let { if (it) "lens" else "multi" }
                                val method = overrideMethod ?: searchMethodPref
                                if (lastRanBitmap !== selectedBitmap || lastRanMethod != method) {
                                    lastRanBitmap = selectedBitmap
                                    lastRanMethod = method
                                    scope.launch { runVisualSearchNow(method) }
                                }
                            }) {
                                Text(
                                    text = stringResource(R.string.cts_ask_confirm_yes),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showImageSource) {
            ImageSourceSheet(
                onDismiss = { showImageSource = false },
                onOpenCamera = { launchSystemCapture() },
                onOpenGallery = {
                    showImageSource = false
                    com.umutk.pulse.extras.cts.OverlayActivity.goingAway(); pickImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            )
        }

        if (showSettingsScreen) {
            SettingsScreen(
                uiPreferences = uiPreferences,
                onDismissRequest = { showSettingsScreen = false }
            )
        }
    }
}
        // landscape: the results on the right third, full height; the rest (the game) stays free. A pull bar on the panel's left edge widens it (up to the whole screen) or narrows it
        val st = scaffoldState.bottomSheetState
        if (ctsLand && (st.currentValue != SheetValue.Hidden || st.targetValue != SheetValue.Hidden)) {
            var frac by remember { mutableStateOf(1f / 3f) }
            val anim by androidx.compose.animation.core.animateFloatAsState(frac, label = "ctsSide")
            val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(1f)
            Row(
                Modifier.align(Alignment.TopEnd).fillMaxHeight().fillMaxWidth(anim).zIndex(2800f).statusBarsPadding()
            ) {
                // the side pull bar
                Box(
                    Modifier.width(18.dp).fillMaxHeight().pointerInput(screenW) {
                        detectHorizontalDragGestures(
                            onDragEnd = { frac = listOf(1f / 3f, .5f, 1f).minBy { kotlin.math.abs(it - frac) } },
                        ) { _, dx -> frac = (frac - dx / this@pointerInput.density / screenW).coerceIn(.25f, 1f) }
                    }.pointerInput(Unit) { detectTapGestures(onDoubleTap = { frac = if (frac < .9f) 1f else 1f / 3f }) },
                    contentAlignment = Alignment.Center
                ) { Box(Modifier.width(4.dp).height(44.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = .55f))) }
                Box(Modifier.weight(1f).fillMaxHeight().pointerInput(Unit) { detectTapGestures {} }) { sheetBody() }
            }
        }
      }
}
}

/** The loading mark while results come: a spinner inside a round container (the expressive loading indicator of newer Material). */
@androidx.compose.runtime.Composable
fun ContainedLoadingIndicatorSample() {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.CircularProgressIndicator(Modifier.size(28.dp), color = MaterialTheme.colorScheme.onSecondaryContainer, strokeWidth = 3.dp)
    }
}


/** WebView draws the page's own dark theme (Google, Bing, DuckDuckGo have one); without it the older invert trick stays. */
internal fun ctsRealDark(): Boolean = androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.ALGORITHMIC_DARKENING)

internal fun applyCtsDark(wv: WebView, dark: Boolean, reload: Boolean = true) {
    if (ctsRealDark()) runCatching { androidx.webkit.WebSettingsCompat.setAlgorithmicDarkeningAllowed(wv.settings, dark) }
    if (!reload) return
}

/** AMOLED: the page's dark greys (Google's #202124 / #1f1f1f surfaces) become pure black, again as the page adds results. */
/** Black from the first paint (no white flash while a page loads): a black style at document start, then the AMOLED script decides. */
internal const val CTS_DARK_START_JS = "(function(){try{if(document.getElementById('__pulse_pre'))return;var s=document.createElement('style');s.id='__pulse_pre';s.textContent='html,body{background:#000!important;color-scheme:dark}';(document.head||document.documentElement).appendChild(s);}catch(e){}})();"

internal fun ctsDarkStart(w: WebView) {
    runCatching {
        if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT))
            androidx.webkit.WebViewCompat.addDocumentStartJavaScript(w, CTS_DARK_START_JS + CTS_AMOLED_JS, setOf("*"))
    }
}

internal const val CTS_AMOLED_JS = """(function(){try{
var d=document;if(window.__pulseAmo){window.__pulseAmo();return;}
function rgb(e){if(!e)return null;var c=getComputedStyle(e).backgroundColor;var m=c&&c.match(/rgba?\((\d+), (\d+), (\d+)(?:, ([\d.]+))?\)/);if(!m||(m[4]!==undefined&&parseFloat(m[4])<0.1))return null;return [+m[1],+m[2],+m[3]];}
function pageC(){return rgb(d.body)||rgb(d.documentElement)||rgb(d.querySelector('#main,main,[role=main],#rcnt,c-wiz'));}
function light(){var c=pageC();return !c||c[0]+c[1]+c[2]>480;}
var INV='html{filter:invert(1) hue-rotate(180deg)!important;background:#fff!important}img,video,picture,canvas,iframe,svg image,[style*="background-image"]{filter:invert(1) hue-rotate(180deg)!important}';
var BLK='html,body{background:#000!important}';
var st=null,inv=false;
function style(css){if(!st){st=d.createElement('style');st.id='__pulse_amoled';}if(st.textContent!=css)st.textContent=css;if(!st.parentNode)(d.head||d.documentElement).appendChild(st);}
function blacken(){var all=d.querySelectorAll('body *');for(var i=0;i<all.length&&i<8000;i++){var e=all[i];var c=rgb(e);if(!c)continue;var r=c[0],g=c[1],b=c[2];if(r<64&&g<64&&b<64&&Math.max(r,g,b)-Math.min(r,g,b)<18&&(r+g+b)>0)e.style.setProperty('background-color','#000','important');}}
function fix(){if(!d.body)return;
var pre=d.getElementById('__pulse_pre');if(pre&&d.readyState=='loading')return;if(pre)pre.parentNode.removeChild(pre);
if(st&&st.parentNode)st.parentNode.removeChild(st);
var l=light();
if(l&&d.readyState=='loading'&&!inv)return;
if(l){inv=true;style(INV);}else{inv=false;style(BLK);blacken();}}
window.__pulseAmo=fix;
if(d.body)fix();d.addEventListener('DOMContentLoaded',fix);addEventListener('load',fix);var t=0;new MutationObserver(function(){if(t)return;t=setTimeout(function(){t=0;fix();},350);}).observe(d.documentElement,{childList:true,subtree:true});
}catch(e){}})()"""

/**
 * AI-chat tabs (Duck.ai, Brave Leo …): their own dark greys go AMOLED black (never inverted, they theme themselves), and once the picture was sent
 * the reply box folds away so the answer fills the card; a small pen brings it back.
 */
internal const val CTS_AI_JS = """(function(){try{
var d=document;if(window.__pulseAi)return;window.__pulseAi=1;var sent=0;
var ol=console.log;console.log=function(){try{var m=Array.prototype.join.call(arguments,' ');if(m.indexOf('AIPOST[')>=0&&m.indexOf('] sent')>0)sent=Date.now();}catch(e){}return ol.apply(console,arguments);};
function rgb(e){var c=getComputedStyle(e).backgroundColor;var m=c&&c.match(/rgba?\((\d+), (\d+), (\d+)(?:, ([\d.]+))?\)/);if(!m||(m[4]!==undefined&&parseFloat(m[4])<0.1))return null;return [+m[1],+m[2],+m[3]];}
function dark(){var c=(d.body&&rgb(d.body))||rgb(d.documentElement);return c&&c[0]+c[1]+c[2]<200;}
function black(){if(!d.body||!dark())return;d.documentElement.style.setProperty('background','#000','important');d.body.style.setProperty('background','#000','important');
var all=d.querySelectorAll('body *');for(var i=0;i<all.length&&i<6000;i++){var e=all[i];if(e.querySelector&&(e.tagName=='TEXTAREA'||e.isContentEditable))continue;var c=rgb(e);if(!c)continue;var r=c[0],g=c[1],b=c[2];if(r<70&&g<70&&b<70&&Math.max(r,g,b)-Math.min(r,g,b)<20&&(r+g+b)>0)e.style.setProperty('background-color','#000','important');}}
var box=null,pen=null;
function composer(){var t=d.querySelector('textarea,[contenteditable=true],[role=textbox]');if(!t)return null;var b=t,vh=innerHeight;for(var k=0;k<8&&b.parentElement&&b.parentElement!=d.body;k++){var p=b.parentElement;if(p.getBoundingClientRect().height>vh*0.45)break;b=p;if(p.tagName=='FORM')break;}return b;}
function fold(){if(!sent||Date.now()-sent<2500||box)return;var t=d.querySelector('textarea,[contenteditable=true],[role=textbox]');if(t&&d.activeElement==t)return;box=composer();if(!box)return;box.style.setProperty('display','none','important');
pen=d.createElement('div');pen.textContent='\u270E';pen.style.cssText='position:fixed;right:10px;bottom:10px;width:34px;height:34px;border-radius:17px;background:#222;color:#fff;font:18px sans-serif;display:flex;align-items:center;justify-content:center;z-index:2147483647;opacity:.85';
pen.onclick=function(){box.style.removeProperty('display');pen.remove();var t=d.querySelector('textarea,[contenteditable=true],[role=textbox]');if(t)t.focus();};d.body.appendChild(pen);}
function tick(){black();fold();}
if(d.body)tick();d.addEventListener('DOMContentLoaded',tick);var t=0;new MutationObserver(function(){if(t)return;t=setTimeout(function(){t=0;tick();},400);}).observe(d.documentElement,{childList:true,subtree:true});setInterval(fold,1000);
}catch(e){}})()"""

/**
 * Cookie banners and pop-ups go away by themselves, in the spirit of uBlock Origin's "Annoyances" and "Cookie notices" lists: the common consent
 * frameworks (Google's consent page, OneTrust, Didomi, Quantcast, Cookiebot, Usercentrics, TrustArc, Sourcepoint, Osano, Complianz, Iubenda …)
 * are answered with "reject" (else "accept" when no reject exists), the leftover overlays are hidden by CSS, and the page scrolls again.
 */
internal const val CTS_ANNOY_JS = """(function(){try{
var d=document;if(window.__pulseAnnoy)return;window.__pulseAnnoy=1;
(function stuck(){try{var b=d.body;if(!b)return;var t=(b.innerText||'').trim();if(t.length>900)return;
if(!/(refresh this page|refreshing this page|not redirected|click here|to continue|continue to|try again|sayfay. yenile|y.nlendirilmediyseniz|devam etmek|tekrar deneyin)/i.test(t))return;
var ls=d.querySelectorAll('a,button,[role=button],input[type=submit]');for(var i=0;i<ls.length;i++){var x=(ls[i].innerText||ls[i].value||'').trim();
if(/^(continue|click here|here|try again|devam|devam et|buraya t.klay.n|burada|tekrar dene)$/i.test(x)||/click here|buraya t.kla/i.test(x)){ls[i].click();return;}}
var k='__pulseStuck'+location.pathname;var n=+(sessionStorage.getItem(k)||0);if(n<2){sessionStorage.setItem(k,n+1);setTimeout(function(){location.reload();},2500);}}catch(e){}})();
var css='[id*=cookie-banner],[class*=cookie-banner],[id*=cookieBanner],[class*=CookieBanner],[id*=cookie_banner],[id*=cookie-notice],[id*=cookie_notice],[id*=cookie][class*=banner],[id*=cookie][role=dialog],[id*=consent-banner],[class*=consent-banner],[class*=ConsentBanner],.fc-consent-root,.fc-ab-root,#onetrust-consent-sdk,#onetrust-banner-sdk,.onetrust-pc-dark-filter,#didomi-host,.didomi-popup-backdrop,#qc-cmp2-container,.qc-cmp2-container,#CybotCookiebotDialog,#CybotCookiebotDialogBodyUnderlay,#usercentrics-root,#truste-consent-track,.truste_overlay,.truste_box_overlay,[id^=sp_message_container],.sp_veil,#cmpbox,#cmpbox2,.cmpboxBG,.osano-cm-window,.cmplz-cookiebanner,#iubenda-cs-banner,.cc-window,.cc-banner,#cookie-law-info-bar,.cookie-notice,#cookie-notice,#cookieConsent,#cookie-consent,.cookie-consent,.cookie-banner,#cookie-banner,.cookiebanner,#gdpr-banner,.gdpr-banner,.fc-consent-root,.fc-dialog-overlay,#moove_gdpr_cookie_info_bar,.js-consent-banner,[aria-label*="cookie" i][role=dialog],[class*="newsletter-popup"],[class*="NewsletterPopup"],[id*="newsletter-popup"],.modal-backdrop.show[data-cookie],#credential_picker_container,#credential_picker_iframe{display:none!important;visibility:hidden!important}html,body{overflow:auto!important;position:static!important}';
var s=d.createElement('style');s.textContent=css;(d.head||d.documentElement).appendChild(s);
if(/(^|\.)google\./.test(location.hostname)&&location.pathname.indexOf('/search')===0){var g=d.createElement('style');g.textContent='#searchform,#tsf,.sfbg,#sfcnt,form[role=search],header[role=banner],#gb,.gb_T,a#logo,div[jsname=SpzSbd]{display:none!important}#main,#cnt,body{padding-top:0!important;margin-top:0!important}';(d.head||d.documentElement).appendChild(g);}
var rej=/^(reject all|reject|decline|decline all|refuse|refuse all|deny|only necessary|necessary only|use necessary cookies only|continue without accepting|tümünü reddet|reddet|yalnızca gerekli|sadece gerekli|alle ablehnen|ablehnen|tout refuser|refuser|rechazar todo|rechazar|rifiuta tutto|rifiuta)$/i;
var acc=/^(accept all|accept|i agree|agree|got it|ok|allow all|tümünü kabul et|kabul et|kabul ediyorum|anladım|tamam|alle akzeptieren|akzeptieren|tout accepter|accepter|aceptar todo|aceptar|accetta tutto|accetta)$/i;
var ids=['#onetrust-reject-all-handler','.ot-pc-refuse-all-handler','#didomi-notice-disagree-button','.didomi-continue-without-agreeing','#CybotCookiebotDialogBodyButtonDecline','[data-testid=uc-deny-all-button]','.cmpboxbtnno','.osano-cm-denyAll','.cmplz-deny','.iubenda-cs-reject-btn','.fc-cta-do-not-consent','[aria-label="Reject all"]','[aria-label="Tümünü reddet"]'];
function txt(e){return (e.innerText||e.value||e.getAttribute('aria-label')||'').trim().replace(/\s+/g,' ');}
function act(){var n=0;for(var i=0;i<ids.length;i++){var b=d.querySelector(ids[i]);if(b&&b.offsetParent!==null){b.click();n++;}}
if(n)return;var bs=d.querySelectorAll('button,[role=button],a.button,input[type=button],input[type=submit]');var a=null;
for(var j=0;j<bs.length&&j<400;j++){var t=txt(bs[j]);if(!t||t.length>40)continue;var box=bs[j].closest('[class*=cookie],[id*=cookie],[class*=consent],[id*=consent],[class*=gdpr],[id*=gdpr],[role=dialog],[aria-modal=true],form[action*=consent]');if(!box&&location.host.indexOf('consent.')!==0)continue;
if(rej.test(t)){bs[j].click();return;}if(!a&&acc.test(t))a=bs[j];}if(a)a.click();}
act();var k=0,iv=setInterval(function(){act();if(++k>12)clearInterval(iv);},700);var mt=0,mk=0;try{new MutationObserver(function(){if(mt||++mk>40)return;mt=setTimeout(function(){mt=0;act();},400);}).observe(d.documentElement,{childList:true,subtree:true});}catch(e){}
}catch(e){}})()"""

/** Pulse's own Browser (dark, ad blocking) when this build has it, else the phone's browser. */
internal fun ctsOpenInBrowser(context: android.content.Context, url: String) {
    runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** One card of the "All" tab: equal cards (two per row, a last odd one full width), so every engine (Google too) gets one slot of the same size. */
/** The classic 2x2 "All" view instead of the main result on top. */
internal var ctsGridClassic by androidx.compose.runtime.mutableStateOf(false)

private fun ctsCardRect(i: Int, n: Int, W: Int, H: Int, gap: Int): IntArray {
    val count = n.coerceAtLeast(1)
    // Pulse: the first result (Google) fills the whole width on top; the others share one row under it
    if (ctsGridClassic) {
        val rows = (count + 1) / 2
        val row = i / 2; val col = i % 2
        val rowH = H / rows
        val full = count % 2 == 1 && i == count - 1
        val x = if (full) 0 else col * (W / 2)
        val w = if (full) W else if (col == 0) W / 2 else W - W / 2
        return intArrayOf(x + gap, row * rowH + gap, (w - 2 * gap).coerceAtLeast(1), (rowH - 2 * gap).coerceAtLeast(1))
    }
    if (count == 1) return intArrayOf(gap, gap, (W - 2 * gap).coerceAtLeast(1), (H - 2 * gap).coerceAtLeast(1))
    val topH = (H * 0.6f).toInt()
    if (i == 0) return intArrayOf(gap, gap, (W - 2 * gap).coerceAtLeast(1), (topH - 2 * gap).coerceAtLeast(1))
    val rest = count - 1
    val k = i - 1
    val x = W * k / rest
    val w = W * (k + 1) / rest - x
    return intArrayOf(x + gap, topH + gap, (w - 2 * gap).coerceAtLeast(1), (H - topH - 2 * gap).coerceAtLeast(1))
}

/** Places a result as a mini website card: [body] = the page under the card's title strip, else the whole card (its frame and title). */
private fun Modifier.ctsCard(i: Int, n: Int, body: Boolean): Modifier = this.layout { m, c ->
    val W = c.maxWidth; val H = c.maxHeight
    val r = ctsCardRect(i, n, W, H, 5.dp.roundToPx())
    val top = if (body) 26.dp.roundToPx() else 0
    val p = m.measure(androidx.compose.ui.unit.Constraints.fixed(r[2], (r[3] - top).coerceAtLeast(1)))
    layout(W, H) { p.place(r[0], r[1] + top) }
}

/** The "All" tab's logo: a four-pointed star that glows, the light behind it turning through the engines' colours. */
@Composable
internal fun CtsSparkle(modifier: Modifier, lit: Boolean) {
    val t = rememberInfiniteTransition(label = "sparkle")
    val turn by t.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(tween(4000, easing = androidx.compose.animation.core.LinearEasing)), label = "turn")
    val pulse by t.animateFloat(.75f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(1300), androidx.compose.animation.core.RepeatMode.Reverse), label = "pulse")
    Canvas(modifier) {
        val c = center; val r = size.minDimension / 2f
        val glow = if (lit) 1f else .45f
        // the light behind: four colours turning, soft at the edge
        rotate(turn) {
            drawCircle(
                androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Color(0xFF4285F4), Color(0xFFEA4335), Color(0xFFFBBC05), Color(0xFF34A853), Color(0xFF4285F4)), c),
                radius = r * pulse, alpha = .55f * glow,
            )
        }
        drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color.Transparent, Color.Black), c, r), radius = r)
        // the star
        val k = r * .92f * (if (lit) pulse else .9f); val w = k * .28f
        val star = androidx.compose.ui.graphics.Path().apply {
            moveTo(c.x, c.y - k)
            quadraticTo(c.x + w * .35f, c.y - w * .35f, c.x + k, c.y)
            quadraticTo(c.x + w * .35f, c.y + w * .35f, c.x, c.y + k)
            quadraticTo(c.x - w * .35f, c.y + w * .35f, c.x - k, c.y)
            quadraticTo(c.x - w * .35f, c.y - w * .35f, c.x, c.y - k)
            close()
        }
        drawPath(star, androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF8AB4F8), Color.White, Color(0xFFF6AEA9)), androidx.compose.ui.geometry.Offset(c.x - k, c.y - k), androidx.compose.ui.geometry.Offset(c.x + k, c.y + k)))
    }
}

private val CTS_FILE_EXT = setOf(
    "png", "jpg", "jpeg", "gif", "webp", "bmp", "heic", "svg", "zip", "rar", "7z", "tar", "gz", "apk", "apks", "xapk", "pdf", "doc", "docx",
    "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "json", "xml", "mp3", "mp4", "mkv", "avi", "mov", "flac", "wav", "ogg", "m4a", "kt", "java",
    "py", "js", "ts", "html", "css", "exe", "bin", "img", "iso", "log", "srt", "epub", "jar", "so", "dex", "yml", "yaml", "gradle", "kts",
)

/** "Screenshot-player.png", "pulse-full.zip": a file name, not a link (no scheme, no slash, no www, and a file extension at the end). */
internal fun ctsLooksLikeFileName(t: String): Boolean {
    val l = t.lowercase().trim().trimEnd('.', ',', ')')
    if ("://" in l || "/" in l || l.startsWith("www.")) return false
    return l.substringAfterLast('.', "") in CTS_FILE_EXT
}

/**
 * A phone number, not any long number: 10 to 15 digits, with no dot or comma inside a run of digits around it (1.234.567, 3.14159…, 12,500,000,
 * dates and versions are numbers, never phones), and not a bare year or sum of digit groups split by single spaces only when it starts like a phone.
 */
internal fun ctsLooksPhone(line: String, range: IntRange, cand: String): Boolean {
    val digits = cand.count { it.isDigit() }
    if (digits !in 10..15) return false
    fun numberMark(i: Int) = i in line.indices && (line[i] == '.' || line[i] == ',') && ((i - 1 in line.indices && line[i - 1].isDigit()) || (i + 1 in line.indices && line[i + 1].isDigit()))
    if (numberMark(range.first - 1) || numberMark(range.last + 1)) return false
    if (range.first - 1 in line.indices && (line[range.first - 1].isLetterOrDigit())) return false
    if (range.last + 1 in line.indices && line[range.last + 1].isLetterOrDigit()) return false
    return true
}

/** A link in recognised text: with its scheme or "www.", or a host ending in a real top-level domain (ASCII), so "57.Aşağıdaki" or "3.5" is no link. */
/** A link chip: an address the app cut ("…") is read back whole from the screen behind; when it can't be, the chip says it is cut and searches it. */
internal fun ctsUrlEntity(txt: String, bounds: android.graphics.RectF, type: String, screen: Boolean = true): SmartEntity.Url {
    // an opened photo is not the screen behind, so its addresses are never filled in from the screen
    val whole = if (screen) com.umutk.pulse.extras.cts.CtsScreenLinks.complete(txt) else null
    if (whole != null) return SmartEntity.Url(whole, bounds, type)
    if (com.umutk.pulse.extras.cts.CtsScreenLinks.isCut(txt)) return SmartEntity.Url(txt.trim().trimEnd('.', '…'), bounds, type, cut = true)
    return SmartEntity.Url(txt, bounds, type)
}

internal val CTS_URL_RE = Regex("""(?i)\b(?:https?://|www\.)[^\s]+|\b(?=[a-z0-9-]*[a-z])[a-z0-9][a-z0-9-]*(?:\.[a-z0-9-]+)*\.(?:com|net|org|edu|gov|co|io|me|tr|de|uk|app|dev|info|tv|ai)(?:\.(?:tr|uk|de|jp|au|br|in))?(?![a-z0-9-])(?:/[^\s]*)?""")
