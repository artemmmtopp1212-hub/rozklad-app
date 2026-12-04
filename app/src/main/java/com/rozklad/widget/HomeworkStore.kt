package com.rozklad.widget

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

data class HomeworkAttachment(
    val type: String, // "youtube", "drive", "link"
    val title: String,
    val url: String,
    val thumbUrl: String
)

data class HomeworkItem(
    val course: String,
    val title: String,
    val description: String,
    val due: String,
    val link: String,
    val grade: String = "",
    val maxPoints: String = "",
    val attachments: List<HomeworkAttachment> = emptyList()
) {
    val uniqueKey: String get() = link.ifBlank { "${course}_$title" }
}

object HomeworkStore {
    private const val PREFS = "homework_prefs"
    private const val KEY_JSON = "cached_json"
    private const val KEY_DONE = "done_keys"
    const val SCRIPT_URL = "https://script.google.com/macros/s/AKfycbxAEkPTVK296fSuVMKee2NSIcYHjQCG4CmYO8E4LkLEMDy7ETtXmtiM1KhWH96rAdc2Ew/exec"

    fun fetchAsync(context: Context, onDone: ((List<HomeworkItem>?) -> Unit)? = null) {
        val mainHandler = Handler(Looper.getMainLooper())
        thread {
            val items = fetchSync(context)
            mainHandler.post {
                onDone?.invoke(items)
            }
        }
    }

    fun fetchSync(context: Context): List<HomeworkItem>? {
        return try {
            var currentUrl = SCRIPT_URL
            var body: String? = null
            for (hop in 0 until 6) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "RozkladApp")
                    connectTimeout = 15000
                    readTimeout = 20000
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: break
                    currentUrl = loc
                    conn.disconnect()
                    continue
                }
                if (code == 200) {
                    body = conn.inputStream.bufferedReader().use { it.readText() }
                }
                conn.disconnect()
                break
            }
            if (body.isNullOrBlank()) return null
            val parsed = parseJson(body)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_JSON, body)
                .apply()
            parsed
        } catch (_: Exception) {
            null
        }
    }

    fun loadCached(context: Context): List<HomeworkItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_JSON, null)
            ?: return emptyList()
        return try {
            parseJson(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseJson(body: String): List<HomeworkItem> {
        val root = JSONObject(body)
        val arr = root.optJSONArray("items") ?: JSONArray()
        val list = mutableListOf<HomeworkItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val desc = o.optString("description")
            val atts = mutableListOf<HomeworkAttachment>()

            val matArr = o.optJSONArray("materials")
            if (matArr != null) {
                for (m in 0 until matArr.length()) {
                    val mo = matArr.getJSONObject(m)
                    atts.add(
                        HomeworkAttachment(
                            type = mo.optString("type", "link"),
                            title = mo.optString("title", "Матеріал"),
                            url = mo.optString("url"),
                            thumbUrl = mo.optString("thumb")
                        )
                    )
                }
            }

            // Also extract YouTube links from description if any
            val ytRegex = Regex("""https?://(?:www\.)?(?:youtube\.com/watch\?v=|youtu\.be/)([A-Za-z0-9_-]{11})""")
            ytRegex.findAll(desc).forEach { match ->
                val vidId = match.groupValues[1]
                val ytUrl = "https://www.youtube.com/watch?v=$vidId"
                if (atts.none { it.url.contains(vidId) }) {
                    atts.add(
                        HomeworkAttachment(
                            type = "youtube",
                            title = "Відео YouTube",
                            url = ytUrl,
                            thumbUrl = "https://img.youtube.com/vi/$vidId/hqdefault.jpg"
                        )
                    )
                }
            }

            list.add(
                HomeworkItem(
                    course = o.optString("course"),
                    title = o.optString("title"),
                    description = desc,
                    due = o.optString("due"),
                    link = o.optString("link"),
                    grade = o.optString("grade"),
                    maxPoints = o.optString("maxPoints"),
                    attachments = atts
                )
            )
        }
        return list
    }

    fun isDone(context: Context, key: String): Boolean {
        val set = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_DONE, emptySet())
        return set?.contains(key) == true
    }

    fun toggleDone(context: Context, key: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_DONE, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (current.contains(key)) current.remove(key) else current.add(key)
        prefs.edit().putStringSet(KEY_DONE, current).apply()
    }
}
