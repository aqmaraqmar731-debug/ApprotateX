package com.example.approtatex

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Process
import android.provider.Settings

object CloneHelper {

    enum class Mode { ACCESSIBILITY, FULLSCREEN_NOTIF }

    fun isInClone(ctx: Context): Boolean {
        // 1. Process name (Parallel Space, DualApp, dll ubah process)
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                val proc = Application.getProcessName()
                if (proc != null && proc != ctx.packageName &&
                    !proc.startsWith(ctx.packageName + ":")) return true
            } catch (_: Exception) {}
        }

        // 2. User profile (Samsung Dual Messenger, MIUI, dll)
        try {
            val uid = Process.myUid()
            val userId = Process.getUidForUser(uid)
            if (userId != 0) return true
        } catch (_: Exception) {}

        // 3. Known dual space host packages
        val hosts = listOf(
            "com.lbe.parallel.application",
            "com.excelliance.dualaid",
            "com.parallel.space.lite",
            "com.dualspace.app",
            "io.va.exposed",
            "com.vmos.pro",
            "com.vphone.launcher",
            "com.multi.parallel.space"
        )
        for (h in hosts) {
            try {
                ctx.packageManager.getPackageInfo(h, 0)
                return true
            } catch (_: Exception) {}
        }
        return false
    }

    fun isAccessibilityEnabled(ctx: Context): Boolean {
        val enabled = Settings.Secure.getString(
            ctx.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val me = ctx.packageName + "/" + AutoAccessibilityService::class.java.name
        return enabled.contains(me) || enabled.contains("${ctx.packageName}/.")
    }

    fun detectMode(ctx: Context): Mode {
        return if (!isInClone(ctx) && isAccessibilityEnabled(ctx))
            Mode.ACCESSIBILITY
        else
            Mode.FULLSCREEN_NOTIF
    }

    /**
     * Cari package name asli target di dalam clone.
     * Beberapa VM ubah package name jadi prefix/host.
     */
    fun findRealPackage(ctx: Context, hint: String): String? {
        try {
            ctx.packageManager.getPackageInfo(hint, 0)
            return hint
        } catch (_: Exception) {}

        val suffix = hint.substringAfterLast('.')
        return ctx.packageManager.getInstalledPackages(0)
            .firstOrNull { it.packageName.endsWith(".$suffix") || it.packageName.contains(hint) }
            ?.packageName
    }
}