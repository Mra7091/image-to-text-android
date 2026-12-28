package com.mra7091.imagetotext

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class NoteItem(val id: Long, val text: String, val createdAt: Long)

object HistoryStore {
    private const val PREF_FILE = "i2t_notes"
    private const val KEY_NOTES = "notes_json"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)

    fun loadAll(context: Context): List<NoteItem> {
        val raw = prefs(context).getString(KEY_NOTES, "[]") ?: "[]"
        val out = mutableListOf<NoteItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val text = obj.optString("text", "")
                if (text.isNotBlank()) {
                    out.add(
                        NoteItem(
                            id = obj.optLong("id", System.currentTimeMillis() + i),
                            text = text,
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
        return out.sortedByDescending { it.createdAt }
    }

    fun add(context: Context, text: String, limit: Int) {
        if (limit <= 0 || text.isBlank()) return
        val existing = loadAll(context).toMutableList()
        val now = System.currentTimeMillis()
        existing.add(0, NoteItem(id = now, text = text, createdAt = now))
        val trimmed = if (existing.size > limit) existing.take(limit) else existing
        saveList(context, trimmed)
    }

    fun delete(context: Context, id: Long) {
        val remaining = loadAll(context).filterNot { it.id == id }
        saveList(context, remaining)
    }

    fun trim(context: Context, limit: Int) {
        if (limit <= 0) {
            clear(context)
            return
        }
        val list = loadAll(context)
        if (list.size > limit) {
            saveList(context, list.take(limit))
        }
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_NOTES).apply()
    }

    private fun saveList(context: Context, items: List<NoteItem>) {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("text", item.text)
                    .put("createdAt", item.createdAt)
            )
        }
        prefs(context).edit().putString(KEY_NOTES, arr.toString()).apply()
    }
}
