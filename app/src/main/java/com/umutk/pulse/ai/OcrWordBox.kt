package com.umutk.pulse.ai

import android.graphics.RectF

/** One word read from a picture: its text, its box in picture pixels, the number of its line (top to bottom) and the reader's confidence (0..1, -1 unknown). */
data class OcrWordBox(val text: String, val box: RectF, val line: Int, val conf: Float = -1f)
