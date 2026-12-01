package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import com.example.data.remote.SupabaseSyncService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

@Immutable
data class RemoteAppRelease(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val apkSizeBytes: Long = 0L,
    val releaseNotes: String = "",
    val publishedAt: String = ""
)

sealed interface AppUpdateStatus {
    data class Idle(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val availableRelease: RemoteAppRelease? = null
    ) : AppUpdateStatus

    data object Checking : AppUpdateStatus

    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : AppUpdateStatus

    data class UpdateAvailable(
        val release: RemoteAppRelease,
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : AppUpdateStatus

    data class Downloading(
        val release: RemoteAppRelease,
        val progressPercent: Int,
        val downloadedMb: String,
        val totalMb: String
    ) : AppUpdateStatus

    data class ReadyToInstall(
        val release: RemoteAppRelease,
        val apkFilePath: String,
        val needsUnknownSourcePermission: Boolean
    ) : AppUpdateStatus

    data class Error(
        val messageAm: String,
        val messageEn: String
    ) : AppUpdateStatus
}

@Immutable
data class AppUpdateUiState(
    val status: AppUpdateStatus = AppUpdateStatus.Idle(
        currentVersionName = BuildConfig.VERSION_NAME,
        currentVersionCode = BuildConfig.VERSION_CODE
    ),
    val showDialog: Boolean = false,
    val badgeRelease: RemoteAppRelease? = null
)

sealed interface UpdateCheckOutcome {
    data class Available(
        val release: RemoteAppRelease,
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : UpdateCheckOutcome

    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : UpdateCheckOutcome

    data class Failure(
        val messageAm: String,
        val messageEn: String
    ) : UpdateCheckOutcome
}

object AppUpdater {
    private const val TAG = "AppUpdater"
    private const val REPO_SLUG = "melakuashagre0-collab/-"
    private const val UPDATE_JSON_URL =
        "https://github.com/$REPO_SLUG/releases/download/latest-apk/app-update.json"
    private const val RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_SLUG/releases/tags/latest-apk"
    private const val DEFAULT_APK_URL =
        "https://github.com/$REPO_SLUG/releases/download/latest-apk/Wag-Seyum-School.apk"
    private const val MIN_VALID_APK_BYTES = 1_000_000L

    private val metadataClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val downloadClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    fun getCurrentVersionInfo(context: Context): Pair<Int, String> {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = PackageInfoCompat.getLongVersionCode(pInfo).toInt()
            val name = pInfo.versionName ?: BuildConfig.VERSION_NAME
            code to name
        } catch (_: Exception) {
            BuildConfig.VERSION_CODE to BuildConfig.VERSION_NAME
        }
    }

    fun isNewerVersion(remoteVersionCode: Int, currentVersionCode: Int): Boolean {
        return remoteVersionCode > currentVersionCode
    }

    fun formatSizeMb(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun parseUpdateJson(rawJson: String): RemoteAppRelease? {
        return try {
            val obj = JSONObject(rawJson.trim())
            val versionCode = obj.optInt("versionCode", 0)
            if (versionCode <= 0) return null
            val versionName = obj.optString("versionName", "1.0.$versionCode").ifBlank { "1.0.$versionCode" }
            val apkUrl = obj.optString("apkUrl", DEFAULT_APK_URL).ifBlank { DEFAULT_APK_URL }
            val apkSizeBytes = obj.optLong("apkSizeBytes", 0L).coerceAtLeast(0L)
            val releaseNotes = obj.optString("releaseNotes", "").trim()
            val publishedAt = obj.optString("publishedAt", "").trim()
            RemoteAppRelease(
                versionCode = versionCode,
                versionName = versionName,
                apkUrl = apkUrl,
                apkSizeBytes = apkSizeBytes,
                releaseNotes = releaseNotes,
                publishedAt = publishedAt
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed parsing app-update.json: ${e.message}")
            null
        }
    }

    fun parseGitHubReleaseApiJson(rawJson: String): RemoteAppRelease? {
        return try {
            val obj = JSONObject(rawJson.trim())
            val body = obj.optString("body", "")
            val assets = obj.optJSONArray("assets")

            var apkUrl = DEFAULT_APK_URL
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", apkUrl).ifBlank { apkUrl }
                        apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                        break
                    }
                }
            }

            val codeMatch = Regex("VERSION_CODE=(\\d+)").find(body)
            val nameMatch = Regex("VERSION_NAME=([^;\\s\\-]+)").find(body)
            val versionCode = codeMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return null
            val versionName = nameMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
                .ifBlank { "1.0.$versionCode" }

            RemoteAppRelease(
                versionCode = versionCode,
                versionName = versionName,
                apkUrl = apkUrl,
                apkSizeBytes = apkSize,
                releaseNotes = "Wag Seyum School v$versionName",
                publishedAt = obj.optString("published_at", "")
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed parsing GitHub Release API JSON: ${e.message}")
            null
        }
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val (currentCode, currentName) = getCurrentVersionInfo(context)

        if (!SupabaseSyncService.isNetworkAvailable(context)) {
            return@withContext UpdateCheckOutcome.Failure(
                messageAm = "ኢንተርኔት የለም። እባክዎ ዳታ ወይም Wi‑Fi ያብሩና እንደገና ይሞክሩ።",
                messageEn = "No internet connection. Please turn on mobile data or Wi-Fi and retry."
            )
        }

        try {
            // 1. Primary: direct release asset app-update.json (not affected by GitHub REST API 60/hr IP rate limit)
            var release = fetchText(UPDATE_JSON_URL)?.let { parseUpdateJson(it) }

            // 2. Fallback: GitHub Release API metadata
            if (release == null) {
                release = fetchText(
                    RELEASE_API_URL,
                    acceptHeader = "application/vnd.github+json"
                )?.let { parseGitHubReleaseApiJson(it) }
            }

            if (release == null) {
                return@withContext UpdateCheckOutcome.UpToDate(
                    currentVersionName = currentName,
                    currentVersionCode = currentCode
                )
            }

            if (isNewerVersion(release.versionCode, currentCode)) {
                UpdateCheckOutcome.Available(
                    release = release,
                    currentVersionName = currentName,
                    currentVersionCode = currentCode
                )
            } else {
                UpdateCheckOutcome.UpToDate(
                    currentVersionName = currentName,
                    currentVersionCode = currentCode
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Update check failed: ${e.message}", e)
            UpdateCheckOutcome.Failure(
                messageAm = "አፕዴት መፈተሽ አልተቻለም። እባክዎ ቆይተው እንደገና ይሞክሩ።",
                messageEn = "Unable to check for updates right now. Please try again shortly."
            )
        }
    }

    private fun fetchText(url: String, acceptHeader: String? = null): String? {
        return try {
            val cacheBuster = if (url.contains("?")) "&t=${System.currentTimeMillis()}" else "?t=${System.currentTimeMillis()}"
            val reqBuilder = Request.Builder()
                .url(url + cacheBuster)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("User-Agent", "WagSeyumSchool-Android/${BuildConfig.VERSION_NAME}")
            if (!acceptHeader.isNullOrBlank()) {
                reqBuilder.header("Accept", acceptHeader)
            }
            metadataClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "fetchText($url) error: ${e.message}")
            null
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: RemoteAppRelease,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            // Clear stale APKs/temp files before starting
            updatesDir.listFiles()?.forEach { file ->
                runCatching { file.delete() }
            }

            val tempFile = File(updatesDir, "Wag-Seyum-School.apk.tmp")
            val finalFile = File(updatesDir, "Wag-Seyum-School.apk")

            val req = Request.Builder()
                .url(release.apkUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("User-Agent", "WagSeyumSchool-Android/${BuildConfig.VERSION_NAME}")
                .build()

            downloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("HTTP ${resp.code}")
                    )
                }
                val body = resp.body ?: return@withContext Result.failure(
                    IllegalStateException("Empty response body")
                )

                val totalBytes = body.contentLength().takeIf { it > 0L }
                    ?: release.apkSizeBytes.takeIf { it > 0L }
                    ?: 25_000_000L

                var downloadedBytes = 0L
                var lastReportedPercent = 0
                var lastEmitTimeMs = 0L

                onProgress(1, 0L, totalBytes)
                lastReportedPercent = 1

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            val computedPercent = ((downloadedBytes * 100L) / totalBytes.coerceAtLeast(1L))
                                .toInt()
                                .coerceIn(1, 99)
                            val now = System.currentTimeMillis()
                            if (computedPercent > lastReportedPercent && (now - lastEmitTimeMs >= 60L || computedPercent == 99)) {
                                lastReportedPercent = computedPercent
                                lastEmitTimeMs = now
                                onProgress(computedPercent, downloadedBytes, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (!isValidApkFile(tempFile)) {
                    tempFile.delete()
                    return@withContext Result.failure(
                        IllegalStateException("Downloaded APK file is incomplete or invalid")
                    )
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                onProgress(100, finalFile.length(), finalFile.length())
                Result.success(finalFile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "APK download failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < MIN_VALID_APK_BYTES) return false
        return try {
            FileInputStream(file).use { fis ->
                val header = ByteArray(2)
                fis.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                context.packageManager.canRequestPackageInstalls()
            } catch (_: Exception) {
                false
            }
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return
            } catch (_: Exception) {}
        }
        try {
            val fallback = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        } catch (_: Exception) {}
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return try {
            if (!apkFile.exists()) return false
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
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch APK installer: ${e.message}", e)
            false
        }
    }
}
