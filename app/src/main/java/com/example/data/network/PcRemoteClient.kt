package com.example.data.network

import com.example.data.local.PcHostEntity
import com.example.data.model.MediaAction
import com.example.data.model.MediaState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class StatusFetchResult(
    val ok: Boolean,
    val latencyMs: Int? = null,
    val serverOs: String = "",
    val serverVersion: String = "",
    val mediaState: MediaState? = null,
    val errorMessage: String? = null
)

data class RemoteCommandResult(
    val ok: Boolean,
    val latencyMs: Int? = null,
    val message: String? = null,
    val errorMessage: String? = null,
    val mediaState: MediaState? = null
)

class PcRemoteClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .writeTimeout(2500, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    fun isValidHost(rawHost: String): Boolean {
        val host = rawHost.trim()
        if (host.isEmpty() || host.length > 253) return false
        if (host.contains("://") || host.contains("/") || host.contains(" ")) return false
        val hostRegex = Regex("^[a-zA-Z0-9.-]+$")
        return hostRegex.matches(host)
    }

    fun isValidPort(port: Int): Boolean = port in 1..65535

    private fun buildUrl(pc: PcHostEntity, pathSegment: String): HttpUrl? {
        val cleanHost = pc.host.trim()
        if (!isValidHost(cleanHost) || !isValidPort(pc.port)) return null
        return HttpUrl.Builder()
            .scheme("http")
            .host(cleanHost)
            .port(pc.port)
            .addPathSegment("api")
            .addPathSegment(pathSegment)
            .build()
    }

    private fun Request.Builder.withToken(token: String): Request.Builder {
        val cleanToken = token.replace("\r", "").replace("\n", "").trim()
        if (cleanToken.isNotEmpty()) {
            header("X-Deck-Token", cleanToken)
        }
        return this
    }

    suspend fun fetchStatus(pc: PcHostEntity): StatusFetchResult = withContext(Dispatchers.IO) {
        val url = buildUrl(pc, "status")
            ?: return@withContext StatusFetchResult(
                ok = false,
                errorMessage = "IP o puerto inválido (${pc.host}:${pc.port})"
            )

        val request = Request.Builder()
            .url(url)
            .get()
            .withToken(pc.token)
            .build()

        val startNs = System.nanoTime()
        try {
            client.newCall(request).execute().use { response ->
                val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                if (response.code == 401 || response.code == 403) {
                    return@withContext StatusFetchResult(
                        ok = false,
                        latencyMs = latencyMs,
                        errorMessage = "Token incorrecto o rechazado por el PC"
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext StatusFetchResult(
                        ok = false,
                        latencyMs = latencyMs,
                        errorMessage = "El servidor respondió con código ${response.code}"
                    )
                }

                val rawBody = response.body?.string().orEmpty()
                if (rawBody.isBlank()) {
                    return@withContext StatusFetchResult(ok = true, latencyMs = latencyMs)
                }
                val json = JSONObject(rawBody)
                StatusFetchResult(
                    ok = true,
                    latencyMs = latencyMs,
                    serverOs = json.optString("os", ""),
                    serverVersion = json.optString("version", ""),
                    mediaState = parseMediaJson(json.optJSONObject("media"))
                )
            }
        } catch (e: Exception) {
            StatusFetchResult(ok = false, errorMessage = mapError(e))
        }
    }

    suspend fun sendMediaAction(pc: PcHostEntity, action: MediaAction): RemoteCommandResult {
        val payload = JSONObject().put("action", action.wireName)
        return postCommand(pc, "media", payload)
    }

    suspend fun sendVolume(pc: PcHostEntity, level: Int): RemoteCommandResult {
        val clamped = level.coerceIn(0, 100)
        val payload = JSONObject().put("level", clamped)
        return postCommand(pc, "volume", payload)
    }

    suspend fun sendShortcut(
        pc: PcHostEntity,
        modifiers: List<String>,
        key: String
    ): RemoteCommandResult {
        val cleanKey = key.trim().lowercase()
        if (cleanKey.isEmpty()) {
            return RemoteCommandResult(ok = false, errorMessage = "Atajo sin tecla principal")
        }
        val modsArray = JSONArray()
        modifiers.forEach { mod ->
            if (mod.isNotBlank()) modsArray.put(mod.trim().lowercase())
        }
        val payload = JSONObject()
            .put("modifiers", modsArray)
            .put("key", cleanKey)
        return postCommand(pc, "shortcut", payload)
    }

    private suspend fun postCommand(
        pc: PcHostEntity,
        endpoint: String,
        payload: JSONObject
    ): RemoteCommandResult = withContext(Dispatchers.IO) {
        val url = buildUrl(pc, endpoint)
            ?: return@withContext RemoteCommandResult(
                ok = false,
                errorMessage = "IP o puerto inválido"
            )

        val body = payload.toString().toRequestBody(jsonMediaType)
        val request = Request.Builder()
            .url(url)
            .post(body)
            .withToken(pc.token)
            .build()

        val startNs = System.nanoTime()
        try {
            client.newCall(request).execute().use { response ->
                val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                if (response.code == 401 || response.code == 403) {
                    return@withContext RemoteCommandResult(
                        ok = false,
                        latencyMs = latencyMs,
                        errorMessage = "Token incorrecto"
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext RemoteCommandResult(
                        ok = false,
                        latencyMs = latencyMs,
                        errorMessage = "Error HTTP ${response.code}"
                    )
                }
                val rawBody = response.body?.string().orEmpty()
                val json = if (rawBody.isNotBlank()) runCatching { JSONObject(rawBody) }.getOrNull() else null
                RemoteCommandResult(
                    ok = true,
                    latencyMs = latencyMs,
                    message = json?.optString("message")?.takeIf { it.isNotBlank() },
                    mediaState = parseMediaJson(json?.optJSONObject("media"))
                )
            }
        } catch (e: Exception) {
            RemoteCommandResult(ok = false, errorMessage = mapError(e))
        }
    }

    private fun parseMediaJson(json: JSONObject?): MediaState? {
        if (json == null) return null
        return MediaState(
            isPlaying = json.optBoolean("isPlaying", false),
            title = json.optString("title", ""),
            artist = json.optString("artist", ""),
            volume = json.optInt("volume", 50).coerceIn(0, 100),
            isMuted = json.optBoolean("isMuted", false),
            shuffle = json.optBoolean("shuffle", false),
            repeat = json.optBoolean("repeat", false)
        )
    }

    private fun mapError(error: Exception): String = when (error) {
        is SocketTimeoutException -> "Tiempo de espera agotado. Revisa IP y firewall."
        is ConnectException -> "Conexión rechazada. Asegúrate de ejecutar el servidor en el PC."
        is UnknownHostException -> "No se pudo resolver la dirección del PC."
        is IOException -> "Sin respuesta de la red local."
        else -> error.localizedMessage ?: "Error al conectar con el PC."
    }
}
