package com.contaapp.android.core.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Cookie
import okhttp3.Headers
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.UnknownServiceException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class ApiException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

internal fun friendlyNetworkMessage(error: IOException): String = when (error) {
    is ApiException -> error.message
    is UnknownHostException -> "No se encuentra el servidor. Revisa la URL o tu conexión."
    is SocketTimeoutException -> "El servidor tardó demasiado en responder."
    is ConnectException -> "No se pudo conectar con el servidor."
    is SSLException -> "Error de certificado HTTPS al conectar con el servidor."
    is UnknownServiceException -> "Conexión HTTP sin cifrar no permitida en esta versión; usa HTTPS."
    else -> error.message?.takeIf { it.isNotBlank() } ?: "Error de conexión con el servidor."
}

class ApiClient(
    private val baseUrlProvider: () -> String
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun get(path: String, token: String? = null): JSONObject {
        val request = baseRequest(path, token).get().build()
        return execute(request)
    }

    fun getArray(path: String, token: String? = null): JSONArray {
        val request = baseRequest(path, token).get().build()
        return executeArray(request)
    }

    fun post(path: String, body: JSONObject, token: String? = null): JSONObject {
        val request = baseRequest(path, token)
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        return execute(request)
    }

    fun postSession(path: String, body: JSONObject): JSONObject {
        val request = baseRequest(path, null).post(body.toString().toRequestBody(jsonMediaType)).build()
        var refreshToken: String? = null
        val raw = executeRaw(request) { headers ->
            refreshToken = Cookie.parseAll(request.url, headers).lastOrNull {
                it.name in setOf("__Secure-contmovapp_refresh", "contmovapp_refresh") &&
                    it.matches(request.url) && it.expiresAt > System.currentTimeMillis()
            }?.value
        }
        val response = if (raw.isBlank()) JSONObject() else JSONObject(raw)
        // El cliente nativo conserva el token en SessionStore (Keystore), no en una cookie global.
        refreshToken?.let { response.put("refreshToken", it) }
        return response
    }

    private fun baseRequest(path: String, token: String?): Request.Builder {
        val cleanBase = baseUrlProvider().trimEnd('/')
        val cleanPath = path.trimStart('/')
        val builder = Request.Builder()
            .url("$cleanBase/$cleanPath")
            .addHeader("Accept", "application/json")

        if (token != null) {
            builder.addHeader("Authorization", "Bearer $token")
        }

        return builder
    }

    private fun execute(request: Request): JSONObject {
        val raw = executeRaw(request)
        return if (raw.isBlank()) JSONObject() else JSONObject(raw)
    }

    private fun executeArray(request: Request): JSONArray {
        val raw = executeRaw(request)
        return if (raw.isBlank()) JSONArray() else JSONArray(raw)
    }

    private fun executeRaw(request: Request, onHeaders: (Headers) -> Unit = {}): String {
        val response = try {
            client.newCall(request).execute()
        } catch (error: IOException) {
            if (error is ApiException) throw error
            throw IOException(friendlyNetworkMessage(error), error)
        }
        response.use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                val parsed = runCatching { JSONObject(raw) }.getOrNull()
                val message = parsed?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: parsed?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "HTTP ${res.code}"
                throw ApiException(res.code, message)
            }
            onHeaders(res.headers)
            return raw
        }
    }
}
