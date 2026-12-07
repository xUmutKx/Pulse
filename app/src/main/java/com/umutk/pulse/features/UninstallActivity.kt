package com.umutk.pulse.features

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.umutk.pulse.Cfg
import com.umutk.pulse.LookHost
import com.umutk.pulse.Opt

/** An app asked Android to remove a package and Pulse answered: the Uninstaller window floats over that app. */
class UninstallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent.data?.schemeSpecificPart
        if (pkg.isNullOrBlank() || pkg == packageName) { if (pkg == packageName) systemUninstall(this, pkg); finish(); return }
        Cfg.load(this); Opt.load(this); InstallShow.load(this)
        setContent { LookHost(transparent = true) { Box(Modifier.fillMaxSize()) { UninstallWindow(pkg) { finish() } } } }
    }
}
