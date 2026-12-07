package com.supernova.launcher.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Supernova's file and picture requests go to Pulse's own picker (PulsePickActivity, in the same package) instead of Android's
 * document or photo picker. The picker is started by class name (this module cannot see the app's classes); without it the system picker answers.
 */
object PulsePicker {
    private const val CLS = "com.umutk.pulse.PulsePickActivity"

    private fun intent(c: Context, mode: String, mimes: Array<String>, name: String = ""): Intent {
        val own = Intent().setClassName(c.packageName, CLS).putExtra("pulse_pick", true).putExtra("mode", mode).putExtra("mimes", mimes).putExtra("name", name)
        if (runCatching { c.packageManager.resolveActivity(own, 0) }.getOrNull() != null) return own
        val types = mimes.filter { it.isNotBlank() }.ifEmpty { listOf("*/*") }
        return if (mode == "save") Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(types.first()).putExtra(Intent.EXTRA_TITLE, name)
        else Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(if (types.size == 1) types.first() else "*/*").putExtra(Intent.EXTRA_MIME_TYPES, types.toTypedArray())
    }

    private fun picked(code: Int, i: Intent?): Uri? = if (code == Activity.RESULT_OK) i?.data else null

    class OpenDocument : ActivityResultContract<Array<String>, Uri?>() {
        override fun createIntent(context: Context, input: Array<String>): Intent = intent(context, "open", input)
        override fun parseResult(resultCode: Int, intent: Intent?): Uri? = picked(resultCode, intent)
    }

    class PickVisualMedia : ActivityResultContract<PickVisualMediaRequest, Uri?>() {
        override fun createIntent(context: Context, input: PickVisualMediaRequest): Intent = intent(context, "open", when (val t = input.mediaType) {
            is ActivityResultContracts.PickVisualMedia.ImageOnly -> arrayOf("image/*")
            is ActivityResultContracts.PickVisualMedia.VideoOnly -> arrayOf("video/*")
            is ActivityResultContracts.PickVisualMedia.SingleMimeType -> arrayOf(t.mimeType)
            else -> arrayOf("image/*", "video/*")
        })
        override fun parseResult(resultCode: Int, intent: Intent?): Uri? = picked(resultCode, intent)
    }

    class CreateDocument(private val mime: String) : ActivityResultContract<String, Uri?>() {
        override fun createIntent(context: Context, input: String): Intent = intent(context, "save", arrayOf(mime), input)
        override fun parseResult(resultCode: Int, intent: Intent?): Uri? = picked(resultCode, intent)
    }
}
