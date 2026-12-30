package com.example.core.update

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

data class AppUpdateInfo(
    val latestTag: String,
    val latestVersion: String,
    val title: String,
    val changelog: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val hasDirectApk: Boolean
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String, val latestVersion: String?) : UpdateCheckResult()
    data object NoReleasePublished : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdateChecker {
    const val REPO_OWNER = "zmrlvzrust"
    const val REPO_NAME = "RielzGamingMode"
    const val LATEST_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"

    suspend fun checkLatest(currentVersion: String = BuildConfig.VERSION_NAME): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(LATEST_API_URL)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "ArielGamingMode/$currentVersion")
                }

                val code = conn.responseCode
                when (code) {
                    HttpURLConnection.HTTP_NOT_FOUND -> return@withContext UpdateCheckResult.NoReleasePublished
                    HttpURLConnection.HTTP_FORBIDDEN -> return@withContext UpdateCheckResult.Error(
                        "Batas akses GitHub tercapai, coba lagi nanti"
                    )
                    in 200..299 -> {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        parseReleaseJson(body, currentVersion)
                    }
                    else -> UpdateCheckResult.Error("Server GitHub mengembalikan HTTP $code")
                }
            } catch (_: UnknownHostException) {
                UpdateCheckResult.Error("Tidak ada koneksi internet")
            } catch (_: SocketTimeoutException) {
                UpdateCheckResult.Error("Koneksi ke GitHub timeout")
            } catch (e: IOException) {
                UpdateCheckResult.Error(e.message?.take(60) ?: "Gagal terhubung ke GitHub")
            } catch (e: Exception) {
                UpdateCheckResult.Error(e.message?.take(60) ?: "Format data update tidak valid")
            } finally {
                conn?.disconnect()
            }
        }

    private fun parseReleaseJson(rawJson: String, currentVersion: String): UpdateCheckResult {
        val json = JSONObject(rawJson)
        val rawTag = json.optString("tag_name", "").trim()
        if (rawTag.isEmpty()) {
            return UpdateCheckResult.NoReleasePublished
        }

        val remoteVersion = normalizeVersion(rawTag)
        val cleanCurrent = normalizeVersion(currentVersion)
        val releasePage = json.optString("html_url", "")
            .takeIf { it.startsWith("https://") }
            ?: RELEASES_PAGE_URL

        if (!isNewerVersion(remoteVersion, cleanCurrent)) {
            return UpdateCheckResult.UpToDate(
                currentVersion = cleanCurrent.ifBlank { currentVersion },
                latestVersion = remoteVersion.ifBlank { rawTag }
            )
        }

        val title = json.optString("name", "").trim().ifEmpty { "Versi $remoteVersion" }
        val changelog = json.optString("body", "").trim()

        var apkUrl: String? = null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                val url = asset.optString("browser_download_url", "")
                if (assetName.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                    apkUrl = url
                    break
                }
            }
        }

        val finalDownloadUrl = apkUrl ?: releasePage
        return UpdateCheckResult.UpdateAvailable(
            AppUpdateInfo(
                latestTag = rawTag,
                latestVersion = remoteVersion,
                title = title,
                changelog = changelog,
                downloadUrl = finalDownloadUrl,
                releasePageUrl = releasePage,
                hasDirectApk = apkUrl != null
            )
        )
    }

    internal fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = remote.split('.').mapNotNull { it.trim().toIntOrNull() }
        val currentParts = current.split('.').mapNotNull { it.trim().toIntOrNull() }
        if (remoteParts.isEmpty() || currentParts.isEmpty()) {
            return remote != current && remote.isNotBlank()
        }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
