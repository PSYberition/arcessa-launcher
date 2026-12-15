package com.psyberition.arcessa.ui

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.psyberition.arcessa.data.HiddenAppsLock

/** Whether the device has a secure screen lock (PIN, pattern, password or a biometric tied to one). */
fun isDeviceSecure(context: Context): Boolean =
    context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

/**
 * Shows Android's screen-lock prompt for hidden apps. On Android 11 (API 30) and newer this is
 * androidx BiometricPrompt with BIOMETRIC_WEAK | DEVICE_CREDENTIAL, so fingerprint, face, PIN,
 * pattern or password all work. On Android 8.0 to 10 (API 26 to 29) it is the keyguard's own
 * confirm-credential screen through [legacyCredentialIntent], which offers the same choices and
 * needs no AppCompat theme.
 *
 * [onResult] gets true only on success. Cancelling, failing or having no prompt available gives false.
 */
class HiddenAppsAuthenticator(
    private val activity: FragmentActivity,
    private val launchLegacy: (Intent) -> Unit,
) {
    private var pending: ((Boolean) -> Unit)? = null

    val usesLegacyPrompt: Boolean = !HiddenAppsLock.usesCombinedAuthenticators(Build.VERSION.SDK_INT)

    fun authenticate(title: String, subtitle: String, onResult: (Boolean) -> Unit) {
        // One prompt at a time; a second request while one is open is dropped.
        if (pending != null) return
        pending = onResult
        if (usesLegacyPrompt) {
            val intent = legacyCredentialIntent(title, subtitle)
            if (intent == null) finish(false) else launchLegacy(intent)
            return
        }
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = finish(true)

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = finish(false)
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
            .build()
        runCatching { prompt.authenticate(info) }.onFailure { finish(false) }
    }

    /** Called with the result of the legacy confirm-credential screen. */
    fun onLegacyResult(success: Boolean) = finish(success)

    @Suppress("DEPRECATION")
    private fun legacyCredentialIntent(title: String, subtitle: String): Intent? =
        activity.getSystemService(KeyguardManager::class.java)
            ?.createConfirmDeviceCredentialIntent(title, subtitle)

    private fun finish(success: Boolean) {
        val callback = pending ?: return
        pending = null
        callback(success)
    }
}
