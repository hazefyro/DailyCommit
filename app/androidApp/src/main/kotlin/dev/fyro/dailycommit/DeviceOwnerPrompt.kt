package dev.fyro.dailycommit

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.annotation.RequiresApi
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import dev.fyro.dailycommit.lock.AppLock
import dev.fyro.dailycommit.lock.appLockPrompt
import kotlinx.coroutines.launch

internal val Context.keyguard: KeyguardManager
    get() = getSystemService(KeyguardManager::class.java)

/**
 * Lets the system ask for a fingerprint, a face, or the PIN, pattern or password of the device.
 *
 * Asks on its own when the user comes to a locked [activity]. Create it in `onCreate`.
 */
internal class DeviceOwnerPrompt(
    private val activity: ComponentActivity,
    private val appLock: AppLock,
) : DefaultLifecycleObserver {
    private var shownPrompt: CancellationSignal? = null

    /** The system refuses to ask for an app that is not in front yet, and `onResume` can be too early for that. */
    private var asksOnFocus = false

    /** The question of Android 10 and older, which is an activity of its own. */
    private val credentialScreen =
        activity.registerForActivityResult(StartActivityForResult()) { result ->
            // Coming back without an answer must not open the same question again.
            asksOnFocus = false
            if (result.resultCode == Activity.RESULT_OK) appLock.confirm() else appLock.cancel()
        }

    init {
        activity.lifecycle.addObserver(this)
        activity.window.decorView.viewTreeObserver.addOnWindowFocusChangeListener { hasFocus ->
            if (hasFocus && asksOnFocus) {
                asksOnFocus = false
                if (appLock.isLocked) ask()
            }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        // Whether the app is locked may not be decided yet.
        asksOnFocus = true
    }

    override fun onStop(owner: LifecycleOwner) {
        val prompt = shownPrompt ?: return
        shownPrompt = null
        prompt.cancel()
        appLock.cancel()
    }

    fun ask() {
        when {
            // Removed since the app was locked, which needs the old one.
            !appLock.hasScreenLock() -> appLock.confirm()

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> showPrompt()

            else -> openCredentialScreen()
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun showPrompt() {
        if (shownPrompt != null) return
        val cancellation = CancellationSignal()
        shownPrompt = cancellation
        activity.lifecycleScope.launch {
            val prompt =
                BiometricPrompt
                    .Builder(activity)
                    .setTitle(appLockPrompt())
                    .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                    .build()
            if (!cancellation.isCanceled) {
                prompt.authenticate(cancellation, activity.mainExecutor, answerTo(cancellation))
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun answerTo(cancellation: CancellationSignal) =
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) =
                finish { appLock.confirm() }

            override fun onAuthenticationError(
                errorCode: Int,
                message: CharSequence?,
            ) = finish { appLock.cancel() }

            /** An answer can arrive after the user left, when it no longer counts. */
            private fun finish(action: () -> Unit) {
                if (shownPrompt !== cancellation) return
                shownPrompt = null
                action()
            }
        }

    @Suppress("DEPRECATION")
    private fun openCredentialScreen() {
        activity.lifecycleScope.launch {
            activity.keyguard.createConfirmDeviceCredentialIntent(appLockPrompt(), null)?.let(credentialScreen::launch)
        }
    }
}

/** Keeps the picture in the list of recent apps from showing what the lock hides. */
internal fun Activity.hideInRecentApps(isHidden: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        setRecentsScreenshotEnabled(!isHidden)
    } else {
        // Blocks screenshots too. Older versions of Android have nothing else.
        window
            .setFlags(
                if (isHidden) WindowManager.LayoutParams.FLAG_SECURE else 0,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
    }
}
