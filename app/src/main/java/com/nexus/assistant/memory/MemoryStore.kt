package com.nexus.assistant.memory

import android.content.Context
import org.json.JSONArray

class MemoryStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("nexus_memory", Context.MODE_PRIVATE)

    fun all(): List<String> {
        val raw = prefs.getString("items", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(text: String) {
        val list = all().toMutableList()
        list.add(text)
        save(list.takeLast(100))
    }

    fun update(index: Int, text: String) {
        val list = all().toMutableList()
        if (index in list.indices) {
            list[index] = text
            save(list)
        }
    }

    fun remove(index: Int) {
        val list = all().toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            save(list)
        }
    }

    fun clear() {
        prefs.edit().remove("items").apply()
    }

    private fun save(list: List<String>) {
        val arr = JSONArray()
        for (item in list) arr.put(item)
        prefs.edit().putString("items", arr.toString()).apply()
    }
}
