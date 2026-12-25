package com.contaapp.android.core.session

import com.contaapp.android.core.network.ApiException
import com.contaapp.android.domain.UserSession
import java.io.IOException

/** La sesion no se puede renovar: hay que volver a iniciar sesion. */
class SessionExpiredException(message: String) : IOException(message)

/**
 * Ejecuta una llamada autenticada y, si el servidor responde 401, renueva la sesion una vez y repite.
 * Si la renovacion o el reintento siguen rechazados, lanza [SessionExpiredException].
 */
class SessionRefresher(
    private val refresh: (refreshToken: String) -> UserSession,
    private val save: (UserSession) -> Unit
) {
    private val refreshLock = Any()

    @Volatile
    private var latestSession: UserSession? = null

    fun clear() {
        synchronized(refreshLock) {
            latestSession = null
        }
    }

    fun <T> run(session: UserSession, call: (accessToken: String) -> T): T {
        val current = latestSession?.takeIf { it.refreshToken.isNotBlank() } ?: session
        try {
            return call(current.accessToken)
        } catch (error: ApiException) {
            if (error.statusCode != UNAUTHORIZED) throw error
        }

        val merged = refreshSynchronized(current)

        return try {
            call(merged.accessToken)
        } catch (error: ApiException) {
            if (error.statusCode == UNAUTHORIZED) {
                invalidateIfCurrent(merged)
                throw SessionExpiredException(error.message)
            }
            throw error
        }
    }

    suspend fun <T> runSuspend(session: UserSession, call: suspend (accessToken: String) -> T): T {
        val current = latestSession?.takeIf { it.refreshToken.isNotBlank() } ?: session
        try {
            return call(current.accessToken)
        } catch (error: ApiException) {
            if (error.statusCode != UNAUTHORIZED) throw error
        }

        val merged = refreshSynchronized(current)

        return try {
            call(merged.accessToken)
        } catch (error: ApiException) {
            if (error.statusCode == UNAUTHORIZED) {
                invalidateIfCurrent(merged)
                throw SessionExpiredException(error.message)
            }
            throw error
        }
    }

    private fun refreshSynchronized(current: UserSession): UserSession = synchronized(refreshLock) {
        val alreadyRefreshed = latestSession
        if (alreadyRefreshed != null && alreadyRefreshed.accessToken != current.accessToken) {
            alreadyRefreshed
        } else {
            val base = alreadyRefreshed ?: current
            val refreshed = try {
                refresh(base.refreshToken)
            } catch (error: ApiException) {
                if (error.statusCode in REJECTED) {
                    latestSession = null
                    throw SessionExpiredException(error.message)
                }
                throw error
            }
            val updated = refreshed.copy(
                name = refreshed.name.ifBlank { base.name },
                email = refreshed.email.ifBlank { base.email }
            )
            latestSession = updated
            save(updated)
            updated
        }
    }

    private fun invalidateIfCurrent(session: UserSession) {
        synchronized(refreshLock) {
            if (latestSession?.accessToken == session.accessToken) latestSession = null
        }
    }

    private companion object {
        const val UNAUTHORIZED = 401
        val REJECTED = setOf(400, 401, 403)
    }
}
