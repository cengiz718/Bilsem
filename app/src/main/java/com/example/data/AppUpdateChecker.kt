package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data object NoSourceConfigured : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(
        val latestVersion: String,
        val downloadUrl: String,
        val releaseNotes: String
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {

    suspend fun checkForUpdate(rawSource: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val source = rawSource.trim()
        if (source.isEmpty()) {
            return@withContext UpdateCheckResult.NoSourceConfigured
        }

        val apiUrl = resolveEndpointUrl(source)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json, application/json")
                setRequestProperty("User-Agent", "BilsemZeka-Android/${BuildConfig.VERSION_NAME}")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("Sunucu yanıtı: HTTP $code")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            if (json.has("tag_name")) {
                // GitHub Releases JSON
                val tag = json.optString("tag_name", "").trim()
                val htmlUrl = json.optString("html_url", "")
                val notes = json.optString("body", "").take(220)
                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            break
                        }
                    }
                }
                val finalUrl = apkUrl.ifBlank { htmlUrl }
                if (isNewerVersion(tag, BuildConfig.VERSION_NAME)) {
                    UpdateCheckResult.UpdateAvailable(
                        latestVersion = tag,
                        downloadUrl = finalUrl,
                        releaseNotes = notes
                    )
                } else {
                    UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)
                }
            } else {
                // Custom JSON manifest: { versionCode, versionName, downloadUrl, notes }
                val remoteCode = json.optInt("versionCode", 0)
                val remoteName = json.optString("versionName", "")
                val dlUrl = json.optString("downloadUrl", source)
                val notes = json.optString("notes", "").take(220)
                val newer = remoteCode > BuildConfig.VERSION_CODE ||
                    (remoteName.isNotBlank() && isNewerVersion(remoteName, BuildConfig.VERSION_NAME))
                if (newer) {
                    UpdateCheckResult.UpdateAvailable(
                        latestVersion = remoteName.ifBlank { "v$remoteCode" },
                        downloadUrl = dlUrl,
                        releaseNotes = notes
                    )
                } else {
                    UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)
                }
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error("Güncelleme kontrol edilemedi: ${e.localizedMessage ?: "Bağlantı hatası"}")
        } finally {
            conn?.disconnect()
        }
    }

    internal fun resolveEndpointUrl(source: String): String {
        if (source.startsWith("http://") || source.startsWith("https://")) {
            val ghRegex = Regex("""https?://github\.com/([^/]+)/([^/]+?)(?:\.git|/releases.*)?$""")
            val match = ghRegex.find(source)
            return if (match != null) {
                val (owner, repo) = match.destructured
                "https://api.github.com/repos/$owner/$repo/releases/latest"
            } else {
                source
            }
        }
        // Treat "owner/repo" shorthand as GitHub repository
        val cleaned = source.trim('/')
        return "https://api.github.com/repos/$cleaned/releases/latest"
    }

    internal fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val rParts = remoteTag.trimStart('v', 'V').split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val cParts = currentVersion.trimStart('v', 'V').split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        if (rParts.isEmpty() || cParts.isEmpty()) return false
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
