package com.meowtify.mobile.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.meowtify.mobile.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val version: String,
    val tagName: String,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
    val changelog: String
)

object AppUpdater {
    private const val RELEASES_API = "https://api.github.com/repos/rawencat/Meowtify/releases/latest"

    fun currentVersion(): String = BuildConfig.VERSION_NAME

    private fun parseSemver(raw: String): Triple<Int, Int, Int> {
        val core = raw.trim().trimStart('v', 'V').substringBefore('-').substringBefore('+')
        val parts = core.split('.').map { it.toIntOrNull() ?: 0 }
        return Triple(
            parts.getOrElse(0) { 0 },
            parts.getOrElse(1) { 0 },
            parts.getOrElse(2) { 0 }
        )
    }

    fun isNewer(latestTag: String, current: String = BuildConfig.VERSION_NAME): Boolean {
        val (a1, a2, a3) = parseSemver(latestTag)
        val (b1, b2, b3) = parseSemver(current)
        if (a1 != b1) return a1 > b1
        if (a2 != b2) return a2 > b2
        return a3 > b3
    }

    suspend fun checkForUpdate(): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 12000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Meowtify-Android/${BuildConfig.VERSION_NAME}")
                setRequestProperty("Cache-Control", "no-cache")
            }
            val code = conn.responseCode
            if (code == 404) return@runCatching null
            if (code !in 200..299) error("GitHub API returned HTTP $code")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val tag = json.optString("tag_name")
            if (tag.isBlank() || !isNewer(tag)) return@runCatching null

            val assets = json.optJSONArray("assets") ?: return@runCatching null
            var chosen: JSONObject? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name")
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                if (chosen == null || name.contains("Meowtify", ignoreCase = true)) {
                    chosen = a
                    if (name.contains("Meowtify", ignoreCase = true)) break
                }
            }
            val asset = chosen ?: return@runCatching null
            val url = asset.optString("browser_download_url")
            if (url.isBlank()) return@runCatching null

            AppReleaseInfo(
                version = tag.trim().trimStart('v', 'V'),
                tagName = tag,
                apkName = asset.optString("name"),
                apkUrl = url,
                apkSize = asset.optLong("size", 0L),
                changelog = json.optString("body").trim().take(800)
            )
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (Long, Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(dir, "meowtify-update.apk")
            val tmpFile = File(dir, "meowtify-update.apk.part")
            if (tmpFile.exists()) tmpFile.delete()

            val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 10000
                readTimeout = 30000
                setRequestProperty("User-Agent", "Meowtify-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code !in 200..299) error("Download failed (HTTP $code)")
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.apkSize

            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buf = ByteArray(32 * 1024)
                    var downloaded = 0L
                    var lastReport = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        downloaded += n
                        if (downloaded - lastReport >= 64 * 1024 || downloaded == total) {
                            lastReport = downloaded
                            onProgress(downloaded, total)
                        }
                    }
                    onProgress(downloaded, total)
                }
            }
            conn.disconnect()

            if (outFile.exists()) outFile.delete()
            if (!tmpFile.renameTo(outFile)) error("Failed to finalize update file")
            outFile
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun launchInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
