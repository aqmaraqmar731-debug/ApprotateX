package com.example.approtatex

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: AppAdapter
    private lateinit var statusText: TextView
    private lateinit var intervalInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        intervalInput = findViewById(R.id.intervalInput)
        intervalInput.setText(Prefs.loadInterval(this).toString())

        val recycler = findViewById<RecyclerView>(R.id.recycler)
        adapter = AppAdapter(loadApps(), Prefs.loadSelected(this).map { it.packageName }.toSet())
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        findViewById<Button>(R.id.startBtn).setOnClickListener { startRotation() }
        findViewById<Button>(R.id.stopBtn).setOnClickListener {
            RotationService.stop(this)
            Handler(Looper.getMainLooper()).postDelayed({ refreshStatus() }, 300)
        }
        findViewById<Button>(R.id.accessibilityBtn).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        requestNotificationPermission()
    }

    private fun loadApps(): List<AppInfo> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val infos = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return infos.map { AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.packageName != packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun startRotation() {
        val selected = adapter.getSelected()
        if (selected.isEmpty()) {
            Toast.makeText(this, "Pilih minimal 1 aplikasi", Toast.LENGTH_SHORT).show()
            return
        }
        val interval = intervalInput.text.toString().toLongOrNull() ?: 30L
        if (interval < 5) {
            Toast.makeText(this, "Interval minimal 5 detik", Toast.LENGTH_SHORT).show()
            return
        }
        Prefs.saveSelected(this, selected)
        Prefs.saveInterval(this, interval)
        RotationService.start(this)
        Handler(Looper.getMainLooper()).postDelayed({ refreshStatus() }, 800)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val inClone = CloneHelper.isInClone(this)
        val a11y = CloneHelper.isAccessibilityEnabled(this)
        val mode = CloneHelper.detectMode(this)
        val running = Prefs.isRunning(this)
        statusText.text = buildString {
            append("Status: ${if (running) "RUNNING" else "STOPPED"}\n")
            append("Environment: ${if (inClone) "DUAL SPACE / CLONE" else "Normal"}\n")
            append("Accessibility: ${if (a11y) "AKTIF" else "TIDAK"}\n")
            append("Mode: ${mode.name}")
        }
    }
}