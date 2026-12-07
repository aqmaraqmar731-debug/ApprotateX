package com.example.approtatex

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object Prefs {
    private const val NAME = "approtatex_prefs"
    private const val KEY_SELECTED = "selected_apps"
    private const val KEY_INTERVAL = "interval_sec"
    private const val KEY_RUNNING = "is_running"
    private const val KEY_STATUS = "last_status"

    private val gson = Gson()

    fun saveSelected(ctx: Context, apps: List<AppInfo>) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SELECTED, gson.toJson(apps)).apply()
    }

    fun loadSelected(ctx: Context): List<AppInfo> {
        val json = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString(KEY_SELECTED, null) ?: return emptyList()
        val type = object : TypeToken<List<AppInfo>>() {}.type
        return try { gson.fromJson(json, type) } catch (_: Exception) { emptyList() }
    }

    fun saveInterval(ctx: Context, seconds: Long) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_INTERVAL, seconds).apply()
    }

    fun loadInterval(ctx: Context): Long =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getLong(KEY_INTERVAL, 30L)

    fun setRunning(ctx: Context, running: Boolean) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_RUNNING, running).apply()
    }

    fun isRunning(ctx: Context): Boolean =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean(KEY_RUNNING, false)

    fun saveStatus(ctx: Context, status: String) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_STATUS, status).apply()
    }

    fun loadStatus(ctx: Context): String =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getString(KEY_STATUS, "") ?: ""
}