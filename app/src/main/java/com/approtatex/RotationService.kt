package com.example.approtatex

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class RotationService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var apps: List<AppInfo> = emptyList()
    private var intervalMs = 30_000L
    private var idx = 0
    private var mode = CloneHelper.Mode.FULLSCREEN_NOTIF

    private val tick = object : Runnable {
        override fun run() {
            if (apps.isNotEmpty()) {
                val app = apps[idx % apps.size]
                idx++
                trigger(app)
            }
            handler.postDelayed(this, intervalMs)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannels()
        mode = CloneHelper.detectMode(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                apps = Prefs.loadSelected(this)
                intervalMs = Prefs.loadInterval(this) * 1000L
                mode = CloneHelper.detectMode(this)
                startForeground(FG_NOTIF_ID, buildForegroundNotif())
                handler.removeCallbacks(tick)
                idx = 0
                handler.post(tick)
                Prefs.setRunning(this, true)
                Prefs.saveStatus(this, "Running · ${mode.name} · ${apps.size} apps")
            }
            ACTION_STOP -> {
                handler.removeCallbacks(tick)
                Prefs.setRunning(this, false)
                Prefs.saveStatus(this, "Stopped")
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun trigger(app: AppInfo) {
        val realPkg = CloneHelper.findRealPackage(this, app.packageName) ?: app.packageName
        when (mode) {
            CloneHelper.Mode.ACCESSIBILITY -> openViaAccessibility(realPkg, app.label)
            CloneHelper.Mode.FULLSCREEN_NOTIF -> sendFullScreenNotif(realPkg, app.label)
        }
        Prefs.saveStatus(this, "Last: ${app.label}")
    }

    private fun openViaAccessibility(pkg: String, label: String) {
        val i = packageManager.getLaunchIntentForPackage(pkg) ?: return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(i)
        } catch (_: Exception) {
            sendFullScreenNotif(pkg, label) // fallback
        }
    }

    private fun sendFullScreenNotif(pkg: String, label: String) {
        val launch = packageManager.getLaunchIntentForPackage(pkg) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val pi = PendingIntent.getActivity(
            this, pkg.hashCode(), launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, CHANNEL_TRIGGER)
            .setSmallIcon(android.R.drawable.ic_menu_rotate)
            .setContentTitle("Saatnya: $label")
            .setContentText("Tap untuk membuka")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setTimeoutAfter(20_000L)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(pkg.hashCode(), notif)
        } catch (_: SecurityException) {}
    }

    private fun buildForegroundNotif(): Notification {
        val stopPi = PendingIntent.getService(
            this, 1,
            Intent(this, RotationService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_FG)
            .setSmallIcon(android.R.drawable.ic_menu_rotate)
            .setContentTitle("AppRotateX aktif")
            .setContentText("Mode: ${mode.name}")
            .setOngoing(true)
            .addAction(0, "Stop", stopPi)
            .build()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_FG, "Service", NotificationManager.IMPORTANCE_LOW)
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_TRIGGER, "App Trigger", NotificationManager.IMPORTANCE_HIGH).apply {
                    setShowBadge(true)
                }
            )
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        Prefs.setRunning(this, false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.approtatex.START"
        const val ACTION_STOP = "com.example.approtatex.STOP"
        const val CHANNEL_FG = "rotate_fg"
        const val CHANNEL_TRIGGER = "rotate_trigger"
        const val FG_NOTIF_ID = 1001

        fun start(ctx: Context) {
            val i = Intent(ctx, RotationService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i)
            else ctx.startService(i)
        }

        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, RotationService::class.java).setAction(ACTION_STOP))
        }
    }
}