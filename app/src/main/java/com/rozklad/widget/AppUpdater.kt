package com.rozklad.widget

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object AppUpdater {
    private const val REPO = "artemmmtopp1212-hub/rozklad-app"
    private const val API_URL = "https://api.github.com/repos/$REPO/releases/latest"

    fun checkForUpdates(context: Context, silentIfLatest: Boolean = true) {
        val mainHandler = Handler(Looper.getMainLooper())
        thread {
            try {
                val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "RozkladApp")
                    connectTimeout = 7000
                    readTimeout = 7000
                }
                if (conn.responseCode != 200) return@thread

                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                val remoteVer = tag.removePrefix("v")
                val localVer = BuildConfig.VERSION_NAME

                if (remoteVer.isNotEmpty() && isNewer(remoteVer, localVer)) {
                    val assets = json.optJSONArray("assets")
                    var apkUrl: String? = null
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.getJSONObject(i)
                            if (asset.optString("name").endsWith(".apk")) {
                                apkUrl = asset.optString("browser_download_url")
                                break
                            }
                        }
                    }
                    if (apkUrl != null) {
                        val finalUrl = apkUrl
                        mainHandler.post {
                            CustomDialog.showMessage(
                                context = context,
                                title = "✦ Доступне оновлення ($tag)",
                                message = "Вийшла нова версія додатку. Завантажити та встановити зараз?",
                                positiveText = "Оновити",
                                negativeText = "Пізніше"
                            ) {
                                downloadAndInstall(context, finalUrl)
                            }
                        }
                    }
                } else if (!silentIfLatest) {
                    mainHandler.post {
                        CustomDialog.showMessage(
                            context = context,
                            title = "✓ Оновлень немає",
                            message = "У вас встановлена остання версія ($localVer).",
                            positiveText = "Добре"
                        ) {}
                    }
                }
            } catch (_: Exception) {
                if (!silentIfLatest) {
                    mainHandler.post {
                        CustomDialog.showMessage(
                            context = context,
                            title = "✕ Помилка мережі",
                            message = "Не вдалося перевірити оновлення. Перевірте інтернет.",
                            positiveText = "Добре"
                        ) {}
                    }
                }
            }
        }
    }

    private fun downloadAndInstall(context: Context, apkUrl: String) {
        val mainHandler = Handler(Looper.getMainLooper())
        thread {
            try {
                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15000
                    readTimeout = 30000
                }
                val outFile = File(context.cacheDir, "rozklad-update.apk")
                conn.inputStream.use { input ->
                    outFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                mainHandler.post {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        outFile
                    )
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            } catch (_: Exception) {
                mainHandler.post {
                    CustomDialog.showMessage(
                        context = context,
                        title = "✕ Помилка завантаження",
                        message = "Не вдалося завантажити файл оновлення.",
                        positiveText = "Добре"
                    ) {}
                }
            }
        }
    }

    private fun isNewer(remote: String, local: String): Boolean {
        val r = remote.split(".").mapNotNull { it.toIntOrNull() }
        val l = local.split(".").mapNotNull { it.toIntOrNull() }
        val max = maxOf(r.size, l.size)
        for (i in 0 until max) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }
}
