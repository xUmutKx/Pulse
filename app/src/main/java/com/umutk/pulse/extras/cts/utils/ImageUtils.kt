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

package com.umutk.pulse.extras.cts.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import java.io.File
import java.io.FileOutputStream

object ImageUtils {
    /**
     * The accessibility screenshot comes back in the first landscape's way even when the phone is turned the other way (and upright when
     * held upside down): that capture is turned half a circle, so it reads the right way up.
     */
    fun uprightShot(context: Context, b: Bitmap): Bitmap {
        // Manual override (CTS settings > Capture): a half-turn is invisible to any pixel test, so some
        // phones hand the screenshot back the wrong way up and only the user can say so. 0 = Auto below.
        if (manualTurnSet(context)) return manualTurn(context, b) ?: b
        val rot = runCatching {
            (context.getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager).getDisplay(android.view.Display.DEFAULT_DISPLAY).rotation
        }.getOrDefault(0)
        if (rot != android.view.Surface.ROTATION_270 && rot != android.view.Surface.ROTATION_180) return b
        return runCatching { Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { postRotate(180f) }, true) }.getOrDefault(b)
    }

    private fun manualTurnSet(context: Context): Boolean =
        runCatching { com.umutk.pulse.extras.cts.data.OverlayConfigurationManager(context).captureRotation }.getOrDefault(0) != 0

    /**
     * The turn picked by hand in CTS settings (Capture turn); Auto (0) leaves the shot as it came.
     * Used for the system assistant's screenshot too, which skips [uprightShot]'s guess.
     */
    fun manualTurn(context: Context, b: Bitmap?): Bitmap? {
        if (b == null || b.isRecycled) return b
        val manual = runCatching { com.umutk.pulse.extras.cts.data.OverlayConfigurationManager(context).captureRotation }.getOrDefault(0)
        val deg = when (manual) { 2 -> 90f; 3 -> 180f; 4 -> 270f; else -> 0f }
        if (deg == 0f) return b
        return runCatching { Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { postRotate(deg) }, true) }.getOrDefault(b)
    }

    private const val SCREENSHOT_FILENAME = "screenshot.png"

    fun saveBitmap(context: Context, bitmap: Bitmap, fileName: String = SCREENSHOT_FILENAME): String {
        val file = File(File(context.cacheDir, "cts").apply { mkdirs() }, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file.absolutePath
    }

    fun loadBitmap(path: String): Bitmap? {
        return BitmapFactory.decodeFile(path)
    }

    fun cropBitmap(source: Bitmap, rect: Rect): Bitmap {
        // Ensure rect is within bounds
        val left = rect.left.coerceIn(0, source.width)
        val top = rect.top.coerceIn(0, source.height)
        val width = rect.width().coerceAtMost(source.width - left)
        val height = rect.height().coerceAtMost(source.height - top)
        
        return if (width > 0 && height > 0) {
            Bitmap.createBitmap(source, left, top, width, height)
        } else {
            source // Fallback or handle error
        }
    }

    fun resizeBitmap(source: Bitmap, maxLength: Int): Bitmap {
        try {
            if (source.width <= maxLength && source.height <= maxLength) return source
            val aspectRatio = source.width.toDouble() / source.height.toDouble()
            val targetWidth = if (aspectRatio >= 1) maxLength else (maxLength * aspectRatio).toInt()
            val targetHeight = if (aspectRatio < 1) maxLength else (maxLength / aspectRatio).toInt()
            return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
        } catch (e: Exception) {
            return source
        }
    }

    fun saveToGallery(context: Context, bitmap: Bitmap): Boolean {
        try {
            val filename = "CircleSelection_${System.currentTimeMillis()}.png"
            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png")
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/CircleToSearch")
                    put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val contentResolver = context.contentResolver
            val imageUri = contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            
            if (imageUri == null) return false

            contentResolver.openOutputStream(imageUri).use { out ->
                if (out != null) {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                contentResolver.update(imageUri, contentValues, null, null)
            }
            
            return true
        } catch (e: Exception) {
            android.util.Log.e("ImageUtils", "Failed to save to gallery", e)
            return false
        }
    }

    /**
     * Decodes [uri] for use as the Circle to Search canvas: downsampled only when it would
     * exceed [maxPixels] (huge camera photos must not OOM) and EXIF-rotated. The bitmap
     * keeps its original dimensions and proportions — the display fits it to the screen
     * (ContentScale.Fit) instead of cropping or stretching it.
     */
    /**
     * The photo a camera handed back inside its result intent.
     *
     * `ACTION_IMAGE_CAPTURE` asks the camera to write to `EXTRA_OUTPUT`, but some OEM
     * cameras ignore that and deliver the photo themselves instead: the image as a
     * `data` URI, or a small thumbnail as a `"data"` Bitmap extra. Neither is reachable
     * from the output file, so without this a just-taken photo would be thrown away as
     * "nothing was written".
     *
     * Returns null when the intent carries neither, so the caller can keep treating
     * the capture as empty.
     */
    fun extractPhotoUri(context: Context, intent: android.content.Intent): android.net.Uri? {
        // A data URI is the good case: it is the real, full-size photo.
        intent.data?.let { return it }
        // Fall back to the thumbnail some cameras return. It is small, but it is the
        // only image there is, and Circle to Search still works on it.
        @Suppress("DEPRECATION")
        val thumbnail = intent.getParcelableExtra<Bitmap>("data") ?: return null
        return try {
            val file = File(File(context.cacheDir, "cts").apply { mkdirs() }, "camera_thumb_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { thumbnail.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            android.net.Uri.fromFile(file)
        } catch (e: Exception) {
            android.util.Log.e("ImageUtils", "Failed to persist camera thumbnail", e)
            null
        }
    }

    /** Android 9+: the system decoder, which turns a picture the right way up by itself (HEIC/HEIF's own rotation and a JPEG's Exif alike); null when it cannot read it. */
    private fun decodeUpright(context: Context, uri: android.net.Uri, maxPixels: Int): Bitmap? {
        if (android.os.Build.VERSION.SDK_INT < 28) return null
        return try {
            android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(context.contentResolver, uri)) { dec, info, _ ->
                dec.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                var sample = 1
                while ((info.size.width.toLong() / sample) * (info.size.height.toLong() / sample) > maxPixels) sample *= 2
                if (sample > 1) dec.setTargetSampleSize(sample)
            }
        } catch (e: Throwable) { android.util.Log.w("ImageUtils", "ImageDecoder failed, using the old decoder", e); null }
    }

    fun loadImageUri(context: Context, uri: android.net.Uri, maxPixels: Int): Bitmap? =
        decodeUpright(context, uri, maxPixels) ?: loadImageUriLegacy(context, uri, maxPixels)

    private fun loadImageUriLegacy(context: Context, uri: android.net.Uri, maxPixels: Int): Bitmap? =
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                null
            } else {
                var sampleSize = 1
                while (
                    (bounds.outWidth.toLong() / sampleSize) * (bounds.outHeight.toLong() / sampleSize)
                        > maxPixels
                ) sampleSize *= 2
                val decoded = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(
                        it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    )
                }
                decoded?.let { applyExifOrientation(context, uri, it) }
            }
        } catch (e: Exception) {
            android.util.Log.e("ImageUtils", "Failed to load image uri", e)
            null
        }

    private fun applyExifOrientation(context: Context, uri: android.net.Uri, bitmap: Bitmap): Bitmap {
        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use {
                android.media.ExifInterface(it).getAttributeInt(
                    android.media.ExifInterface.TAG_ORIENTATION,
                    android.media.ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: android.media.ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            android.media.ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = android.graphics.Matrix()
        when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
