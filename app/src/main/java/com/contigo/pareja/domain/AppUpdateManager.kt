package com.contigo.pareja.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

@Serializable
data class AppUpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String = "",
    val publishedAt: String = ""
)

@Serializable
internal data class GitHubReleaseAsset(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val url: String = ""
)

@Serializable
internal data class GitHubReleaseResponse(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    val assets: List<GitHubReleaseAsset> = emptyList()
)

sealed class AppUpdateCheckResult {
    data object UpToDate : AppUpdateCheckResult()
    data class UpdateAvailable(val manifest: AppUpdateManifest) : AppUpdateCheckResult()
    data class Error(val message: String) : AppUpdateCheckResult()
}

sealed class ApkDownloadResult {
    data class Downloaded(val file: File) : ApkDownloadResult()
    data class Error(val message: String) : ApkDownloadResult()
}

class AppUpdateManager(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        fun isNewerVersion(currentVersionCode: Int, manifest: AppUpdateManifest): Boolean =
            manifest.versionCode > currentVersionCode && manifest.apkUrl.trim().startsWith("https://")

        fun parseVersionCodeFromTag(tag: String): Int? {
            val clean = tag.trim().removePrefix("v").removePrefix("V")
            val parts = clean.split('.').mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
            return when {
                parts.size >= 3 -> 100 + parts[2]
                parts.size == 1 -> parts[0]
                else -> null
            }
        }

        fun normalizeRepoSlug(raw: String): String {
            val cleaned = raw.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removeSuffix(".git")
                .trim('/')
            return cleaned
        }

        fun canRequestPackageInstalls(context: Context): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.packageManager.canRequestPackageInstalls()
            } else {
                true
            }

        fun openInstallPermissionSettings(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }

        fun launchApkInstaller(context: Context, apkFile: File): Boolean {
            if (!apkFile.exists() || apkFile.length() < 1024L) return false
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            return true
        }
    }

    fun parseManifestJson(rawJson: String): AppUpdateManifest? =
        runCatching { json.decodeFromString<AppUpdateManifest>(rawJson.trim()) }.getOrNull()

    fun parseGitHubReleaseJson(rawJson: String): AppUpdateManifest? {
        val release = runCatching { json.decodeFromString<GitHubReleaseResponse>(rawJson.trim()) }
            .getOrNull() ?: return null
        val apkAsset = release.assets.firstOrNull {
            it.name.endsWith(".apk", ignoreCase = true)
        } ?: return null
        val code = parseVersionCodeFromTag(release.tagName) ?: return null
        val downloadUrl = apkAsset.browserDownloadUrl.ifBlank { apkAsset.url }
        if (downloadUrl.isBlank()) return null
        return AppUpdateManifest(
            versionCode = code,
            versionName = release.tagName.removePrefix("v").ifBlank { "1.0.$code" },
            apkUrl = downloadUrl,
            releaseNotes = release.body.trim()
        )
    }

    suspend fun checkForUpdate(
        currentVersionCode: Int,
        manifestUrl: String,
        githubRepo: String,
        githubToken: String
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanManifestUrl = manifestUrl.trim()
        val cleanRepo = normalizeRepoSlug(githubRepo)
        val cleanToken = githubToken.trim()

        if (cleanManifestUrl.isBlank() && !cleanRepo.contains("/")) {
            return@withContext AppUpdateCheckResult.Error(
                "No hay fuente de actualizaciones configurada (repositorio o URL de version.json)."
            )
        }

        // 1. Custom version.json URL (Supabase Storage, GitHub Pages, CDN, etc.)
        if (cleanManifestUrl.startsWith("https://")) {
            val req = Request.Builder().url(cleanManifestUrl).get().build()
            val manifestResult = fetchManifest(req, currentVersionCode)
            if (manifestResult is AppUpdateCheckResult.UpdateAvailable || manifestResult is AppUpdateCheckResult.UpToDate) {
                return@withContext manifestResult
            }
            if (cleanRepo.isBlank()) return@withContext manifestResult
        }

        // 2. Public GitHub Releases direct download (no API rate limit)
        if (cleanToken.isBlank()) {
            val directManifestUrl = "https://github.com/$cleanRepo/releases/latest/download/version.json"
            val directReq = Request.Builder().url(directManifestUrl).get().build()
            val directRes = fetchManifest(directReq, currentVersionCode)
            if (directRes !is AppUpdateCheckResult.Error) {
                return@withContext directRes
            }
        }

        // 3. GitHub Releases API (supports both public & private repos with token)
        val apiReqBuilder = Request.Builder()
            .url("https://api.github.com/repos/$cleanRepo/releases/latest")
            .addHeader("Accept", "application/vnd.github+json")
        if (cleanToken.isNotBlank()) {
            apiReqBuilder.addHeader("Authorization", "Bearer $cleanToken")
        }

        return@withContext runCatching {
            client.newCall(apiReqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use when (resp.code) {
                        404 -> AppUpdateCheckResult.Error("Aún no hay versiones publicadas en Releases (o el repo es privado sin token).")
                        401, 403 -> AppUpdateCheckResult.Error("Sin permiso para consultar GitHub Releases (revisa token o límite).")
                        else -> AppUpdateCheckResult.Error("Error al buscar actualizaciones (HTTP ${resp.code}).")
                    }
                }
                val body = resp.body?.string().orEmpty()
                // Try version.json asset first if attached, else parse release asset directly
                val releaseObj = runCatching { json.decodeFromString<GitHubReleaseResponse>(body) }.getOrNull()
                val versionJsonAsset = releaseObj?.assets?.firstOrNull {
                    it.name.equals("version.json", ignoreCase = true)
                }
                val manifest = if (versionJsonAsset != null) {
                    val assetUrl = if (cleanToken.isNotBlank() && versionJsonAsset.url.isNotBlank()) {
                        versionJsonAsset.url
                    } else {
                        versionJsonAsset.browserDownloadUrl
                    }
                    fetchManifestFromAsset(assetUrl, cleanToken) ?: parseGitHubReleaseJson(body)
                } else {
                    parseGitHubReleaseJson(body)
                }

                if (manifest == null) {
                    AppUpdateCheckResult.Error("No se encontró un APK válido en el último Release.")
                } else if (isNewerVersion(currentVersionCode, manifest)) {
                    // If private repo with token, attach API asset URL when available
                    val finalUrl = if (cleanToken.isNotBlank() && releaseObj != null) {
                        val apkAsset = releaseObj.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                        if (apkAsset != null && apkAsset.url.isNotBlank()) apkAsset.url else manifest.apkUrl
                    } else {
                        manifest.apkUrl
                    }
                    AppUpdateCheckResult.UpdateAvailable(manifest.copy(apkUrl = finalUrl))
                } else {
                    AppUpdateCheckResult.UpToDate
                }
            }
        }.getOrElse { ex ->
            AppUpdateCheckResult.Error("Sin conexión para buscar actualizaciones: ${ex.localizedMessage ?: "error de red"}")
        }
    }

    private fun fetchManifestFromAsset(url: String, token: String): AppUpdateManifest? {
        if (url.isBlank()) return null
        val builder = Request.Builder().url(url).get()
        if (token.isNotBlank()) {
            builder.addHeader("Authorization", "Bearer $token")
            if (url.contains("api.github.com")) {
                builder.addHeader("Accept", "application/octet-stream")
            }
        }
        return runCatching {
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) null else parseManifestJson(resp.body?.string().orEmpty())
            }
        }.getOrNull()
    }

    private fun fetchManifest(
        request: Request,
        currentVersionCode: Int
    ): AppUpdateCheckResult {
        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use AppUpdateCheckResult.Error("No disponible (HTTP ${resp.code})")
                }
                val manifest = parseManifestJson(resp.body?.string().orEmpty())
                    ?: return@use AppUpdateCheckResult.Error("Formato inválido en version.json")
                if (isNewerVersion(currentVersionCode, manifest)) {
                    AppUpdateCheckResult.UpdateAvailable(manifest)
                } else {
                    AppUpdateCheckResult.UpToDate
                }
            }
        }.getOrElse { ex ->
            AppUpdateCheckResult.Error(ex.localizedMessage ?: "Error de red")
        }
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        githubToken: String,
        onProgress: (Int) -> Unit
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        val cleanUrl = apkUrl.trim()
        if (!cleanUrl.startsWith("https://")) {
            return@withContext ApkDownloadResult.Error("URL de descarga inválida.")
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val tempFile = File(updatesDir, "contigo-update.tmp")
        val targetFile = File(updatesDir, "contigo-update.apk")
        tempFile.delete()

        val reqBuilder = Request.Builder().url(cleanUrl).get()
        if (githubToken.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer ${githubToken.trim()}")
            if (cleanUrl.contains("api.github.com")) {
                reqBuilder.addHeader("Accept", "application/octet-stream")
            }
        }

        return@withContext runCatching {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use ApkDownloadResult.Error("No se pudo descargar el APK (HTTP ${resp.code}).")
                }
                val body = resp.body ?: return@use ApkDownloadResult.Error("Archivo vacío.")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L

                body.byteStream().use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0L) {
                                val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                onProgress(pct)
                            }
                        }
                    }
                }

                // Verify APK is a valid ZIP archive ('PK\x03\x04') and non-trivial
                val header = ByteArray(4)
                val headerCount = tempFile.inputStream().use { it.read(header) }
                val isZip = headerCount == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()

                if (!isZip || tempFile.length() < 500_000L) {
                    tempFile.delete()
                    return@use ApkDownloadResult.Error("El archivo descargado no es un APK válido.")
                }

                targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                onProgress(100)
                ApkDownloadResult.Downloaded(targetFile)
            }
        }.getOrElse { ex ->
            tempFile.delete()
            ApkDownloadResult.Error("Error al descargar actualización: ${ex.localizedMessage ?: "sin conexión"}")
        }
    }
}
