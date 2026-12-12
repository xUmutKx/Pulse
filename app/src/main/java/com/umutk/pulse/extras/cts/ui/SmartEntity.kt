package com.umutk.pulse.extras.cts.ui

import android.graphics.RectF
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** A link, mail address, phone number or UPI id found in the picture's text, with where it sits (picture pixels). */
sealed class SmartEntity(val text: String, val bounds: RectF, val typeName: String, val icon: ImageVector, val sourceColor: Color) {
    /** [cut]: the app showed the address cut ("…") and the screen gave no whole one, so it is searched, not opened. */
    class Url(text: String, bounds: RectF, typeName: String, val cut: Boolean = false) : SmartEntity(text, bounds, typeName, Icons.Default.Link, Color(0xFF1A73E8))
    class Email(text: String, bounds: RectF, typeName: String) : SmartEntity(text, bounds, typeName, Icons.Default.Email, Color(0xFFD93025))
    class Phone(text: String, bounds: RectF, typeName: String) : SmartEntity(text, bounds, typeName, Icons.Default.Phone, Color(0xFF188038))
    class Upi(text: String, bounds: RectF, typeName: String) : SmartEntity(text, bounds, typeName, Icons.Default.Payments, Color(0xFF7B1FA2))
}
