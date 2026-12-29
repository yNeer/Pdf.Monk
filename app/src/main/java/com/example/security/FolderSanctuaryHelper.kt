package com.example.security

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.SecureRandom

object FolderSanctuaryHelper {

    private val secureRandom = SecureRandom()

    fun createSaltedPinHash(pin: String): String {
        val trimmed = pin.trim()
        require(trimmed.length >= 4) { "PIN must be at least 4 digits." }
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val saltHex = salt.toHex()
        val digestHex = sha256Hex("$saltHex:$trimmed")
        return "$saltHex:$digestHex"
    }

    fun verifyPin(pin: String, storedSaltedHash: String): Boolean {
        val parts = storedSaltedHash.split(":")
        if (parts.size != 2) return false
        val saltHex = parts[0]
        val expectedHex = parts[1]
        if (saltHex.isBlank() || expectedHex.isBlank()) return false
        val actualHex = sha256Hex("$saltHex:${pin.trim()}")
        return MessageDigest.isEqual(actualHex.toByteArray(), expectedHex.toByteArray())
    }

    fun canUseBiometric(context: Context): Boolean {
        val bm = BiometricManager.from(context)
        val strongOrWeak = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        return bm.canAuthenticate(strongOrWeak) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun findFragmentActivity(context: Context): FragmentActivity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is FragmentActivity) return current
            current = current.baseContext
        }
        return current as? FragmentActivity
    }

    fun launchBiometricUnlock(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onUsePinFallback: () -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = findFragmentActivity(context)
        if (activity == null || !canUseBiometric(context)) {
            onUsePinFallback()
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_NO_BIOMETRICS,
                        BiometricPrompt.ERROR_HW_UNAVAILABLE,
                        BiometricPrompt.ERROR_HW_NOT_PRESENT,
                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> onUsePinFallback()
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED -> Unit
                        else -> onError(errString.toString())
                    }
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .setNegativeButtonText("Use Sanctuary PIN")
            .build()

        prompt.authenticate(info)
    }

    /**
     * Checks whether the device has any biometric (fingerprint/face) OR screen lock
     * (PIN / Pattern / Password) enrolled.
     */
    fun canUseDeviceAuth(context: Context): Boolean {
        val bm = BiometricManager.from(context)
        val auths = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
        return bm.canAuthenticate(auths) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Prompts the user for their phone's biometric (fingerprint/face) or device PIN/pattern/password
     * before destructive actions like deleting a PDF or clearing app cache/data.
     * If no screen lock is configured on the device, proceeds via [onSuccess] so the user is not locked out.
     */
    fun requireDeviceAuth(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = findFragmentActivity(context)
        if (activity == null || !canUseDeviceAuth(context)) {
            onSuccess()
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onError(errString.toString())
                    }
                }
            }
        )

        val auths = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }

        val info = runCatching {
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(auths)
                .build()
        }.getOrElse {
            // Fallback on older devices where combining BIOMETRIC_WEAK + DEVICE_CREDENTIAL throws
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDeviceCredentialAllowed(true)
                .build()
        }

        prompt.authenticate(info)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
