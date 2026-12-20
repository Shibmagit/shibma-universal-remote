package com.shibma.remote.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val latestTag: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val isNewer: Boolean
)

object UpdateChecker {
    private const val LATEST_API = "https://api.github.com/repos/Shibmagit/shibma-universal-remote/releases/latest"

    suspend fun checkLatest(currentVersionName: String): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Shibma-Universal-Remote/$currentVersionName")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("GitHub API returned HTTP $code")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", currentVersionName)
                val htmlUrl = json.optString(
                    "html_url",
                    "https://github.com/Shibmagit/shibma-universal-remote/releases/latest"
                )
                val assets = json.optJSONArray("assets")
                var apkUrl: String? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url")
                            break
                        }
                    }
                }
                ReleaseInfo(
                    latestTag = tag,
                    releaseUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    isNewer = isVersionNewer(tag, currentVersionName)
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    internal fun isVersionNewer(remoteTag: String, current: String): Boolean {
        val r = parseSemver(remoteTag)
        val c = parseSemver(current)
        for (i in 0 until 3) {
            if (r[i] != c[i]) return r[i] > c[i]
        }
        return false
    }

    private fun parseSemver(raw: String): IntArray {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val parts = cleaned.split(".")
        return IntArray(3) { idx -> parts.getOrNull(idx)?.toIntOrNull() ?: 0 }
    }
}
