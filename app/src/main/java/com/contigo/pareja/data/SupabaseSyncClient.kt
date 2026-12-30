package com.contigo.pareja.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class CloudSyncResult<out T> {
    data class Success<T>(val data: T) : CloudSyncResult<T>()
    data class Error(val reason: String) : CloudSyncResult<Nothing>()
}

class SupabaseSyncClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .writeTimeout(18, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun isConfigured(url: String, anonKey: String): Boolean =
        url.trim().startsWith("https://") && anonKey.trim().length > 20

    suspend fun testConnection(url: String, anonKey: String): CloudSyncResult<String> =
        withContext(Dispatchers.IO) {
            val cleanUrl = url.trim().trimEnd('/')
            val cleanKey = anonKey.trim()
            if (!isConfigured(cleanUrl, cleanKey)) {
                return@withContext CloudSyncResult.Error("Ingresa una URL válida de Supabase (https://...) y tu Anon Key.")
            }

            val request = Request.Builder()
                .url("$cleanUrl/rest/v1/contigo_items?select=id&limit=1")
                .addHeader("apikey", cleanKey)
                .addHeader("Authorization", "Bearer $cleanKey")
                .get()
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    when {
                        response.isSuccessful -> CloudSyncResult.Success("Conexión exitosa con Supabase")
                        response.code == 401 || response.code == 403 ->
                            CloudSyncResult.Error("Clave Anon Key inválida o sin permiso RLS (HTTP ${response.code}).")
                        response.code == 404 ->
                            CloudSyncResult.Error("Falta crear la tabla 'contigo_items' en Supabase (ejecuta supabase/schema.sql).")
                        else ->
                            CloudSyncResult.Error("Error de servidor Supabase (HTTP ${response.code}).")
                    }
                }
            }.getOrElse { ex ->
                CloudSyncResult.Error("No se pudo conectar: ${ex.localizedMessage ?: "revisa tu internet"}")
            }
        }

    suspend fun pushRows(
        url: String,
        anonKey: String,
        rows: List<SupabaseSyncRow>
    ): CloudSyncResult<Int> = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) return@withContext CloudSyncResult.Success(0)
        val cleanUrl = url.trim().trimEnd('/')
        val cleanKey = anonKey.trim()
        val body = SyncMergeEngine.encodeRowsJson(rows).toRequestBody(jsonMediaType)

        val request = Request.Builder()
            .url("$cleanUrl/rest/v1/contigo_items?on_conflict=couple_code,id")
            .addHeader("apikey", cleanKey)
            .addHeader("Authorization", "Bearer $cleanKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(body)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    CloudSyncResult.Success(rows.size)
                } else {
                    val err = response.body?.string().orEmpty().take(120)
                    CloudSyncResult.Error("No se pudo subir cambios (HTTP ${response.code}): $err")
                }
            }
        }.getOrElse { ex ->
            CloudSyncResult.Error("Error de red al subir: ${ex.localizedMessage ?: "sin conexión"}")
        }
    }

    suspend fun pullRows(
        url: String,
        anonKey: String,
        coupleCode: String,
        sinceUpdatedAt: Long
    ): CloudSyncResult<List<SupabaseSyncRow>> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanKey = anonKey.trim()
        val encodedCode = URLEncoder.encode(coupleCode.trim().uppercase(), "UTF-8")

        val endpoint = "$cleanUrl/rest/v1/contigo_items" +
            "?couple_code=eq.$encodedCode" +
            "&updated_at=gt.$sinceUpdatedAt" +
            "&order=updated_at.asc"

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("apikey", cleanKey)
            .addHeader("Authorization", "Bearer $cleanKey")
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    val parsed = if (raw.isBlank()) emptyList() else SyncMergeEngine.decodeRowsJson(raw)
                    CloudSyncResult.Success(parsed)
                } else {
                    CloudSyncResult.Error("No se pudieron descargar cambios (HTTP ${response.code}).")
                }
            }
        }.getOrElse { ex ->
            CloudSyncResult.Error("Error de red al sincronizar: ${ex.localizedMessage ?: "sin conexión"}")
        }
    }
}
