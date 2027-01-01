package com.example.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val tagName: String,
    val remoteVersionCode: Int,
    val downloadUrl: String
)

object AppUpdateChecker {
    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/marouanyounass-ctrl/player-games-4-/releases/latest"
    const val APK_DOWNLOAD_URL =
        "https://github.com/marouanyounass-ctrl/player-games-4-/releases/latest/download/PlayerGames4.apk"

    private const val CONNECT_TIMEOUT_MS = 6000
    private const val READ_TIMEOUT_MS = 6000

    /**
     * Checks GitHub's latest release endpoint for a newer tag_name (e.g. "v20")
     * compared to [currentVersionCode] (BuildConfig.VERSION_CODE).
     * Returns null silently on offline, missing release, HTTP error, or parse failure.
     */
    suspend fun checkForUpdate(currentVersionCode: Int): AppUpdateInfo? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(LATEST_RELEASE_API_URL)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PlayerGames4-Android")
            }

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext null
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (body.isBlank()) return@withContext null

            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val remoteCode = parseVersionCode(tagName) ?: return@withContext null

            if (remoteCode > currentVersionCode) {
                AppUpdateInfo(
                    tagName = tagName,
                    remoteVersionCode = remoteCode,
                    downloadUrl = APK_DOWNLOAD_URL
                )
            } else {
                null
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Extracts the integer version code from a GitHub release tag such as "v20", "V20", or "20".
     */
    internal fun parseVersionCode(tagName: String): Int? {
        val cleaned = tagName.trim().trimStart('v', 'V').trim()
        if (cleaned.isEmpty()) return null
        val digits = cleaned.takeWhile { it.isDigit() }
        return digits.toIntOrNull()?.takeIf { it > 0 }
    }

    /**
     * Opens the APK download URL in the user's browser without requiring any install permissions.
     * Silently ignores failures if no browser activity is installed.
     */
    fun openUpdateInBrowser(context: Context, downloadUrl: String = APK_DOWNLOAD_URL) {
        runCatching {
            val uri = Uri.parse(downloadUrl)
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        }
    }
}
