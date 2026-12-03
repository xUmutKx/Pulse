package com.umutk.pulse.extras.cts

import android.content.Context

/** Pulse's Circle to Search screenshot service is switched on in the phone's accessibility settings. */
fun isAccessibilityServiceEnabled(context: Context): Boolean = CtsSystem.isA11yOn(context)

/** Pulse is the phone's assistant (the hold of the home bar opens Circle to Search). */
fun isDefaultAssistant(context: Context): Boolean = CtsSystem.isAssistant(context)
