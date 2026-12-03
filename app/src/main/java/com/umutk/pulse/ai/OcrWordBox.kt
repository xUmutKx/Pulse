package com.umutk.pulse.ai

import android.graphics.RectF

/** One word read from a picture: its text, its box in picture pixels and the number of its line (top to bottom). */
data class OcrWordBox(val text: String, val box: RectF, val line: Int)
