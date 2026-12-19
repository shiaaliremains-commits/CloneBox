package com.example.clonebox

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ClonedInstance(
    val id: String = UUID.randomUUID().toString(),
    val packageName: String,
    var appName: String,
    var instanceLabel: String = "نسخة 01",
    var isLocked: Boolean = false,
    var createdAt: Long = System.currentTimeMillis(),
    var lastOpenedAt: Long = 0L,
    var isIdlePaused: Boolean = false
)

object CloneBoxStorage {
    private const val PREFS = "CloneBoxPrefs"

    fun loadInstances(ctx: Context): MutableList<ClonedInstance> {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = p.getString("instances_json", "[]") ?: "[]"
        val list = mutableListOf<ClonedInstance>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ClonedInstance(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        packageName = o.optString("packageName"),
                        appName = o.optString("appName"),
                        instanceLabel = o.optString("instanceLabel", "نسخة 01"),
                        isLocked = o.optBoolean("isLocked", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        lastOpenedAt = o.optLong("lastOpenedAt", 0L),
                        isIdlePaused = o.optBoolean("isIdlePaused", false)
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    fun saveInstances(ctx: Context, list: List<ClonedInstance>) {
        val arr = JSONArray()
        for (item in list) {
            val o = JSONObject().apply {
                put("id", item.id)
                put("packageName", item.packageName)
                put("appName", item.appName)
                put("instanceLabel", item.instanceLabel)
                put("isLocked", item.isLocked)
                put("createdAt", item.createdAt)
                put("lastOpenedAt", item.lastOpenedAt)
                put("isIdlePaused", item.isIdlePaused)
            }
            arr.put(o)
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("instances_json", arr.toString()).apply()
    }
}
