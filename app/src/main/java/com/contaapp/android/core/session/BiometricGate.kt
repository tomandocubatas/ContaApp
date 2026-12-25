package com.contaapp.android.core.session

import android.app.Activity
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal

class BiometricGate(private val activity: Activity) {
    fun authenticate(
        onSuccess: () -> Unit,
        onCancelOrError: (String) -> Unit
    ) {
        runCatching {
            val builder = BiometricPrompt.Builder(activity)
                .setTitle("Desbloquear ContaApp")
                .setSubtitle("Confirma tu identidad para ver tus cuentas")
                .setDescription("Los datos financieros permanecen bloqueados hasta validar tu huella, rostro o PIN.")

            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }
                else -> {
                    builder.setNegativeButton("Cancelar", activity.mainExecutor) { _, _ ->
                        onCancelOrError("Autenticación cancelada")
                    }
                }
            }

            val prompt = builder.build()

            prompt.authenticate(
                CancellationSignal(),
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onCancelOrError(errString?.toString() ?: "No se pudo autenticar")
                    }

                    override fun onAuthenticationFailed() {
                        // El diálogo del sistema sigue abierto para reintentar; no cerramos ni marcamos error fatal.
                    }
                }
            )
        }.onFailure { throwable ->
            onCancelOrError(throwable.message ?: "Biometría no disponible")
        }
    }
}
