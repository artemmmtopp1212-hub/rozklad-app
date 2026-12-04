package com.rozklad.widget

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

data class HomeworkItem(
    val course: String,
    val title: String,
    val description: String,
    val due: String,
    val link: String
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
            val conn = (URL(SCRIPT_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "RozkladApp")
                connectTimeout = 15000
                readTimeout = 20000
            }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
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
            list.add(
                HomeworkItem(
                    course = o.optString("course"),
                    title = o.optString("title"),
                    description = o.optString("description"),
                    due = o.optString("due"),
                    link = o.optString("link")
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
