package com.beginner.wifitool

import android.Manifest
import android.app.Activity
import android.os.Bundle
import android.os.Build
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.os.Handler
import android.os.Looper

class MainActivity : Activity() {

    private lateinit var wifiManager: WifiManager
    private lateinit var info: TextView
    private lateinit var status: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val updater = object : Runnable {
        override fun run() {
            refreshInfo()
            handler.postDelayed(this, 3000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        wifiManager = applicationContext
            .getSystemService(Context.WIFI_SERVICE) as WifiManager

        createDashboard()
        askPermissions()
        refreshInfo()
    }

    private fun createDashboard() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(24, 35, 24, 20)
        root.setBackgroundColor(Color.rgb(8, 13, 24))

        val scroll = ScrollView(this)
        scroll.addView(root)

        val title = TextView(this)
        title.text = "WIFI TOOL"
        title.textSize = 29f
        title.setTextColor(Color.rgb(54, 224, 189))
        title.gravity = Gravity.CENTER
        title.setPadding(0, 15, 0, 8)
        root.addView(title)

        val creator = TextView(this)
        creator.text = "CREATOR: MD ASHIQUR RAHMAN  •  V1.0"
        creator.textSize = 12f
        creator.setTextColor(Color.LTGRAY)
        creator.gravity = Gravity.CENTER
        root.addView(creator)

        status = makeText("Checking network...")
        status.textSize = 18f
        status.setTextColor(Color.WHITE)
        status.setPadding(0, 35, 0, 20)
        root.addView(status)

        info = makeText("")
        root.addView(info)

        val refresh = Button(this)
        refresh.text = "REFRESH NETWORK"
        refresh.setOnClickListener { refreshInfo() }
        root.addView(refresh)

        val note = makeText(
            "\nLIVE MONITOR\nUpdates every 3 seconds.\n\n" +
            "More diagnostics will be added in future updates."
        )
        root.addView(note)

        setContentView(scroll)
    }

    private fun makeText(value: String): TextView {
        return TextView(this).apply {
            text = value
            textSize = 15f
            setTextColor(Color.rgb(220, 232, 245))
            setPadding(0, 12, 0, 12)
        }
    }

    private fun askPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION
        )

        if (Build.VERSION.SDK_INT >= 33) {
            permissions.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }

        val missing = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), 101)
        }
    }

    private fun refreshInfo() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE)
                as ConnectivityManager

        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)

        val connected = caps != null &&
            (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
             caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
             caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))

        status.text = if (connected)
            "● NETWORK CONNECTED"
        else
            "● NO NETWORK CONNECTION"

        val wifiConnected = caps?.hasTransport(
            NetworkCapabilities.TRANSPORT_WIFI
        ) == true

        if (!wifiConnected) {
            info.text =
                "Wi-Fi: Not connected\n\n" +
                "Internet connection: ${if (connected) "Available" else "Unavailable"}"
            return
        }

        if (checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) {
            info.text = "Location permission required for Wi-Fi details."
            return
        }

        try {
            @Suppress("DEPRECATION")
            val wifi = wifiManager.connectionInfo

            @Suppress("DEPRECATION")
            val dhcp = wifiManager.dhcpInfo

            val ssid = wifi.ssid
            val rssi = wifi.rssi
            val speed = wifi.linkSpeed
            val frequency = wifi.frequency

            val gateway = intToIp(dhcp.gateway)
            val localIp = intToIp(dhcp.ipAddress)
            val dns1 = intToIp(dhcp.dns1)
            val dns2 = intToIp(dhcp.dns2)

            info.text =
                "WIFI DETAILS\n\n" +
                "SSID: $ssid\n\n" +
                "Signal: $rssi dBm\n\n" +
                "Link Speed: $speed Mbps\n\n" +
                "Frequency: $frequency MHz\n\n" +
                "Local IP: $localIp\n\n" +
                "Gateway: $gateway\n\n" +
                "DNS 1: $dns1\n\n" +
                "DNS 2: $dns2\n\n" +
                "Updated: ${java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}"
        } catch (e: Exception) {
            info.text = "Could not read Wi-Fi details: ${e.message}"
        }
    }

    private fun intToIp(value: Int): String {
        return "${value and 255}.${value shr 8 and 255}." +
               "${value shr 16 and 255}.${value shr 24 and 255}"
    }

    override fun onResume() {
        super.onResume()
        handler.post(updater)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(updater)
    }
}
