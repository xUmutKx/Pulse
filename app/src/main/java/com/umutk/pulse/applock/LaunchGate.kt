package com.umutk.pulse.applock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.umutk.pulse.features.AppLock
import com.umutk.pulse.tr

/**
 * App Lock inside Pulse's own launchers (Pulse Home and Supernova): a locked app is asked for before it starts, so not one frame of it shows,
 * and the lock holds even when Android has switched the accessibility service off. The gate runs in the main process, where the service keeps
 * what is unlocked, so the service does not ask a second time.
 */
object AppLockGate {
    /** True when [pkg] is locked and the gate took the launch over; false: the caller starts the app as usual. */
    fun start(c: Context, pkg: String, target: Intent, windowed: Boolean = false): Boolean {
        val locked = runCatching { AppLock.load(c); AppLock.hasSecret && pkg in AppLock.locked }.getOrDefault(false)
        if (!locked) return false
        return runCatching {
            c.startActivity(Intent(c, AppLockGateActivity::class.java)
                .putExtra(AppLockGateActivity.EXTRA_PKG, pkg).putExtra(AppLockGateActivity.EXTRA_TARGET, target)
                .putExtra(AppLockGateActivity.EXTRA_WINDOWED, windowed)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
            true
        }.getOrDefault(false)
    }
}

/** The lock screen of [AppLockGate]: the app's own lock look, fingerprint first; the app starts once it is unlocked. Back goes home. */
class AppLockGateActivity : FragmentActivity() {
    private var pkg = ""
    private var target: Intent? = null
    private var windowed = false
    private var done = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        pkg = intent.getStringExtra(EXTRA_PKG) ?: run { finish(); return }
        @Suppress("DEPRECATION")
        target = intent.getParcelableExtra(EXTRA_TARGET) ?: run { finish(); return }
        windowed = intent.getBooleanExtra(EXTRA_WINDOWED, false)
        AppLock.load(this)
        // unlocked a moment ago (or the grace time is not over): straight in, nothing drawn
        if (!AppLock.needsAsk(pkg, System.currentTimeMillis())) { go(); return }
        window.setWindowAnimations(0)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        val bioOk = AppLock.useBio && runCatching {
            BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
        val tryUnlock = { s: String -> AppLock.checkSecret(s).also { if (it) runOnUiThread { go() } } }
        val bio = if (bioOk) ({ askBio() }) else null
        val cancel = { finish(); @Suppress("DEPRECATION") overridePendingTransition(0, 0) }
        val v = runCatching { lockScreen(this, pkg, tryUnlock, bio, cancel) }.getOrElse { lockScreen(this, pkg, tryUnlock, bio, cancel, look = "material") }
        setContentView(v)
        if (bioOk && state == null) window.decorView.post { askBio() }
    }

    private fun askBio() {
        if (done || isFinishing) return
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(tr("App locked", "Uygulama kilitli"))
            .setSubtitle(AppLock.label(this, pkg))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText(when (AppLock.secretKind) { "pin" -> "PIN"; "pattern" -> tr("Pattern", "Desen"); else -> tr("Password", "Şifre") })
            .build()
        runCatching {
            BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { go() }
            }).authenticate(info)
        }
    }

    private fun go() {
        if (done) return
        done = true
        AppLock.markUnlocked(pkg)
        target?.let { t ->
            t.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (windowed) com.umutk.pulse.extras.launcher.startAppNow(this, t, true)
            else runCatching { startActivity(t) }
        }
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { finish(); @Suppress("DEPRECATION") overridePendingTransition(0, 0) }

    companion object {
        const val EXTRA_PKG = "pkg"
        const val EXTRA_TARGET = "target"
        const val EXTRA_WINDOWED = "windowed"
    }
}
