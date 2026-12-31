package com.example.tvlauncher

import android.app.Activity
import android.os.Bundle
import android.widget.ListView
import android.widget.TextView

class AppsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_apps)
        val slot = intent.getIntExtra("slot", -1)
        if (slot >= 0) {
            findViewById<TextView>(R.id.title).text = "Выберите приложение для плитки"
        }
    }

    override fun onResume() {
        super.onResume()
        val slot = intent.getIntExtra("slot", -1)
        // Список грузится в фоне, чтобы экран открывался сразу
        Thread {
            var apps = Apps.all(applicationContext)
            if (slot >= 0) apps = listOf(AppInfo("", "↺ По умолчанию", null)) + apps
            runOnUiThread { show(apps, slot) }
        }.start()
    }

    private fun show(apps: List<AppInfo>, slot: Int) {
        val list = findViewById<ListView>(R.id.list)
        val position = list.selectedItemPosition
        list.adapter = AppsAdapter(apps)
        list.setOnItemClickListener { _, _, index, _ ->
            val pkg = apps[index].pkg
            if (slot < 0) {
                Apps.start(this, Apps.launchIntent(this, pkg))
            } else {
                val editor = getSharedPreferences("tiles", MODE_PRIVATE).edit()
                if (pkg.isEmpty()) editor.remove("slot$slot") else editor.putString("slot$slot", pkg)
                editor.apply()
                finish()
            }
        }
        list.requestFocus()
        if (position >= 0) list.setSelection(position)
    }
}
