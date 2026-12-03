package com.example.maya

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object MemoryStore {
    private const val CHAT_FILE = "maya_memory.json"
    private const val FACTS_FILE = "maya_facts.txt"
    private const val MAX_MESSAGES = 60

    fun load(c: Context): MutableList<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        try {
            val f = c.getFileStreamPath(CHAT_FILE)
            if (!f.exists()) return list
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(o.getString("role") to o.getString("text"))
            }
        } catch (e: Exception) {
            // ख़राब फ़ाइल हो तो खाली इतिहास से शुरू करो
        }
        return list
    }

    fun save(c: Context, msgs: List<Pair<String, String>>) {
        try {
            val arr = JSONArray()
            msgs.takeLast(MAX_MESSAGES).forEach {
                arr.put(JSONObject().put("role", it.first).put("text", it.second))
            }
            c.openFileOutput(CHAT_FILE, Context.MODE_PRIVATE).use {
                it.write(arr.toString().toByteArray())
            }
        } catch (e: Exception) {
            // सेव न हो पाए तो ऐप चलता रहे
        }
    }

    fun clear(c: Context) {
        c.deleteFile(CHAT_FILE)
    }

    fun loadFacts(c: Context): List<String> {
        return try {
            val f = c.getFileStreamPath(FACTS_FILE)
            if (f.exists()) f.readLines().filter { it.isNotBlank() } else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addFact(c: Context, fact: String) {
        try {
            c.openFileOutput(FACTS_FILE, Context.MODE_APPEND).use {
                it.write((fact.trim() + "\n").toByteArray())
            }
        } catch (e: Exception) {
            // सेव न हो पाए तो ऐप चलता रहे
        }
    }

    fun clearFacts(c: Context) {
        c.deleteFile(FACTS_FILE)
    }
}
