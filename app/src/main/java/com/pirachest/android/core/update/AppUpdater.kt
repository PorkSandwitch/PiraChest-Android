package com.pirachest.android.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.pirachest.android.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/** A newer release found on GitHub. */
data class UpdateInfo(
    val versionName: String,
    val notes: String,
    val apkUrl: String,
    val apkSize: Long,
    val pageUrl: String
)

sealed interface UpdateCheck {
    data class Available(val info: UpdateInfo) : UpdateCheck
    data object UpToDate : UpdateCheck
}

/**
 * In-app updater backed by GitHub Releases.
 *
 * Publish a release whose tag is the new version (for example `v0.2.0`) and attach the
 * signed release APK. The app compares the tag with its own versionName, downloads the
 * APK and hands it to Android's package installer.
 *
 * Android only installs an update signed with the SAME key as the installed app, so always
 * publish APKs signed with one consistent key.
 */
object AppUpdater {
    // Change these two if the project is published under a different GitHub repository.
    const val GITHUB_OWNER = "PorkSandwitch"
    const val GITHUB_REPO = "PiraChest-Android"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun check(): UpdateCheck = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .build()
        val body = client.newCall(request).execute().use { resp ->
            when {
                resp.code == 404 -> error("No releases published yet")
                !resp.isSuccessful -> error("GitHub returned HTTP ${resp.code}")
                else -> resp.body?.string().orEmpty()
            }
        }
        val json = JSONObject(body)
        val tag = json.optString("tag_name").ifBlank { error("Release has no version tag") }
        if (!isNewer(tag, BuildConfig.VERSION_NAME)) return@withContext UpdateCheck.UpToDate

        val assets = json.optJSONArray("assets")
        val apks = buildList {
            if (assets != null) for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk", ignoreCase = true)) add(a)
            }
        }
        // Prefer the signed release build; never offer a debug or unsigned APK if a better one exists.
        fun String.isBad() = contains("debug", true) || contains("unsigned", true)
        val asset = apks.firstOrNull { it.optString("name").contains("release", true) && !it.optString("name").isBad() }
            ?: apks.firstOrNull { !it.optString("name").isBad() }
            ?: apks.firstOrNull()
            ?: error("Release $tag has no APK attached")
        UpdateCheck.Available(
            UpdateInfo(
                versionName = tag.removePrefix("v").removePrefix("V"),
                notes = json.optString("body").trim(),
                apkUrl = asset.getString("browser_download_url"),
                apkSize = asset.optLong("size"),
                pageUrl = json.optString("html_url")
            )
        )
    }

    /** Downloads the APK into the app cache, reporting 0..1 progress. */
    suspend fun download(context: Context, info: UpdateInfo, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            val target = File(dir, "PiraChest-${info.versionName}.apk")
            val request = Request.Builder().url(info.apkUrl).build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                val body = resp.body ?: error("Empty download")
                val total = body.contentLength().takeIf { it > 0 } ?: info.apkSize
                body.byteStream().use { input ->
                    target.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            coroutineContext.ensureActive()
                            if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            target
        }

    /** True when Android lets this app install APKs (the "install unknown apps" permission). */
    fun canInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** "v0.2.0" > "0.1.0". Non-numeric parts are ignored. */
    internal fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+')
            .split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val r = parts(remote); val l = parts(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }; val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
