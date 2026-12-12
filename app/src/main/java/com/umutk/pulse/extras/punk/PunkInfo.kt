// Made by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

/** Punk Store inside Pulse: its version, and the names it uses so it does not clash with the rest of Pulse. */
object PunkInfo {
    const val VERSION = "1.01"
    /** Inside Pulse: no self update (Pulse updates itself). */
    const val EMBEDDED = true
    /** The process the store runs in (see the manifest). */
    const val PROCESS = ":punk"
    const val JOB_UPDATES = 74201
    const val NOTE_UPDATES = 74202
    const val NOTE_DOWNLOADS = 74203
}

/** PackageInfo.applicationInfo, never null (Pulse's SDK marks it nullable; an empty one has no flags and is enabled). */
val android.content.pm.PackageInfo.appInfo: android.content.pm.ApplicationInfo
    get() = applicationInfo ?: android.content.pm.ApplicationInfo()

/** The store's own file provider (Pulse's FileProvider entry is another one; two entries of one class cannot share a manifest). */
class PunkFileProvider : androidx.core.content.FileProvider()
