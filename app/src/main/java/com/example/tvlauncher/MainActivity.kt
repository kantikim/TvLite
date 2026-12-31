package com.example.tvlauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView

class MainActivity : Activity() {

    private class Slot(val title: String, val defaults: List<String>)

    private val slots = listOf(
        Slot("YouTube", listOf("org.smarttube.stable", "org.smarttube.beta",
            "com.teamsmart.videomanager.tv", "com.liskovsoft.smarttubetv.beta",
            "com.google.android.youtube.tv")),
        Slot("VPN", listOf("org.amnezia.vpn", "com.wireguard.android",
            "de.blinkt.openvpn", "net.openvpn.openvpn", "com.v2ray.ang")),
        Slot("Магазин", listOf("com.android.vending", "ru.vk.store")),
        Slot("Плеер", listOf("org.videolan.vlc", "net.gtvbox.videoplayer",
            "com.mxtech.videoplayer.ad")),
        Slot("Настройки", emptyList()),
        Slot("Добавить", emptyList())
    )
    private val settingsSlot = 4

    private val tiles = mutableListOf<View>()
    private val handler = Handler(Looper.getMainLooper())
    private val refreshStatus = Runnable { updateStatus() }
    private val cm by lazy { getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = scheduleStatus()
        override fun onLost(network: Network) = scheduleStatus()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) =
            scheduleStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val row = findViewById<ViewGroup>(R.id.tiles)
        slots.indices.forEach { i ->
            val tile = layoutInflater.inflate(R.layout.item_tile, row, false)
            tile.setOnClickListener { openSlot(i) }
            tile.setOnLongClickListener { pick(i); true }
            row.addView(tile)
            tiles.add(tile)
        }
        findViewById<View>(R.id.allApps).setOnClickListener {
            startActivity(Intent(this, AppsActivity::class.java))
        }
        findViewById<View>(R.id.homeSettings).setOnClickListener {
            Apps.start(this, Intent(Settings.ACTION_HOME_SETTINGS))
        }
        tiles[0].requestFocus()
    }

    override fun onStart() {
        super.onStart()
        // Без removeCapability система не сообщает о VPN-сетях
        val request = NetworkRequest.Builder()
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        cm.registerNetworkCallback(request, networkCallback)
        updateStatus()
    }

    override fun onStop() {
        cm.unregisterNetworkCallback(networkCallback)
        handler.removeCallbacks(refreshStatus)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        slots.indices.forEach { bind(it) }
    }

    // На главном экране «Назад» ничего не делает
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {}

    private fun packageFor(i: Int): String? {
        val saved = getSharedPreferences("tiles", MODE_PRIVATE).getString("slot$i", null)
        if (saved != null && Apps.launchIntent(this, saved) != null) return saved
        return slots[i].defaults.firstOrNull { Apps.launchIntent(this, it) != null }
    }

    private fun bind(i: Int) {
        val icon = tiles[i].findViewById<ImageView>(R.id.icon)
        val label = tiles[i].findViewById<TextView>(R.id.label)
        val pkg = packageFor(i)
        if (pkg != null) {
            val info = packageManager.getApplicationInfo(pkg, 0)
            icon.setImageDrawable(packageManager.getApplicationIcon(info))
            label.text = packageManager.getApplicationLabel(info)
        } else {
            icon.setImageResource(
                if (i == settingsSlot) android.R.drawable.ic_menu_preferences
                else android.R.drawable.ic_menu_add
            )
            label.text = slots[i].title
        }
    }

    private fun openSlot(i: Int) {
        val pkg = packageFor(i)
        when {
            pkg != null -> Apps.start(this, Apps.launchIntent(this, pkg))
            i == settingsSlot -> Apps.start(this, Intent(Settings.ACTION_SETTINGS))
            else -> pick(i)
        }
    }

    private fun pick(i: Int) {
        startActivity(Intent(this, AppsActivity::class.java).putExtra("slot", i))
    }

    private fun scheduleStatus() {
        handler.removeCallbacks(refreshStatus)
        handler.postDelayed(refreshStatus, 300)
    }

    private fun updateStatus() {
        val all = cm.allNetworks.mapNotNull { cm.getNetworkCapabilities(it) }
        val vpn = all.any { it.hasTransport(NetworkCapabilities.TRANSPORT_VPN) }
        val physical = all.filter {
            !it.hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
                it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        findViewById<TextView>(R.id.network).text = when {
            physical.any { it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) } -> "⇄ Ethernet"
            physical.any { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) } -> "≋ Wi-Fi"
            else -> "✕ Нет сети"
        }
        findViewById<TextView>(R.id.vpn).apply {
            text = if (vpn) "● VPN включён" else "○ VPN выключен"
            setTextColor(if (vpn) Color.GREEN else Color.GRAY)
        }
    }
}
