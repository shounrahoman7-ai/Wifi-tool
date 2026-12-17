package com.beginner.wifitool

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val bg = Color.rgb(7, 13, 27)
    private val panel = Color.rgb(16, 27, 47)
    private val cyan = Color.rgb(42, 220, 235)
    private val white = Color.WHITE
    private val muted = Color.rgb(151, 170, 195)

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var wifiManager: WifiManager
    private lateinit var connectivity: ConnectivityManager

    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    private var currentPage = "Home"
    private var pingText = "Not tested"
    private var testing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        connectivity = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        buildLayout()
        showHome()
        refreshWifi()

        handler.postDelayed(object : Runnable {
            override fun run() {
                refreshWifi()
                handler.postDelayed(this, 5000)
            }
        }, 5000)

        if (android.os.Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101
            )
        }
    }

    private fun buildLayout() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 16)
        }

        val brand = TextView(this).apply {
            text = "WIFI TOOL"
            textSize = 25f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.12f
        }

        val subtitle = TextView(this).apply {
            text = "SMART NETWORK DIAGNOSTICS"
            textSize = 10f
            setTextColor(cyan)
            letterSpacing = 0.16f
            setPadding(0, 5, 0, 0)
        }

        header.addView(brand)
        header.addView(subtitle)
        root.addView(header)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 8, 18, 12)
        }

        val scroll = ScrollView(this)
        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        )

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(8, 10, 8, 12)
            background = rounded(panel, 22)
        }

        listOf("Home", "Diagnose", "History").forEach { page ->
            val button = TextView(this).apply {
                text = when (page) {
                    "Home" -> "⌂\nHOME"
                    "Diagnose" -> "⌁\nDIAGNOSE"
                    else -> "◷\nHISTORY"
                }
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(if (page == currentPage) cyan else muted)
                setPadding(10, 5, 10, 5)
                setOnClickListener { openPage(page) }
            }
            nav.addView(button, LinearLayout.LayoutParams(0, 55, 1f))
        }

        val navWrap = LinearLayout(this).apply {
            setPadding(16, 8, 16, 12)
            setBackgroundColor(bg)
            addView(nav, LinearLayout.LayoutParams(-1, -2))
        }

        root.addView(navWrap)
        setContentView(root)
    }

    private fun openPage(page: String) {
        currentPage = page
        when (page) {
            "Home" -> showHome()
            "Diagnose" -> showDiagnose()
            "History" -> showHistory()
        }
    }

    private fun clearContent() {
        content.removeAllViews()
    }

    private fun title(text: String) {
        val view = TextView(this).apply {
            this.text = text
            textSize = 21f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 12, 0, 14)
        }
        content.addView(view)
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
            background = rounded(panel, 20)
            elevation = 3f
        }
    }

    private fun text(
        value: String,
        size: Float = 14f,
        color: Int = white,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun addGap(height: Int = 12) {
        content.addView(View(this), LinearLayout.LayoutParams(1, height))
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            setStroke(1, Color.rgb(35, 64, 88))
        }
    }

    private fun isConnected(): Boolean {
        val network = connectivity.activeNetwork ?: return false
        val caps = connectivity.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun showHome() {
        clearContent()
        title("Network Overview")

        val signalCard = card()
        signalCard.gravity = Gravity.CENTER
        signalCard.addView(
            text("WI-FI SIGNAL", 12f, muted, true)
        )

        val signal = TextView(this).apply {
            text = "◉"
            textSize = 76f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            setPadding(0, 12, 0, 5)
        }
        signalCard.addView(signal)

        val state = TextView(this).apply {
            text = if (isConnected()) "CONNECTED" else "NOT CONNECTED"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(if (isConnected()) cyan else Color.RED)
            typeface = Typeface.DEFAULT_BOLD
        }
        signalCard.addView(state)

        val details = TextView(this).apply {
            text = "Signal strength updates automatically"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(0, 7, 0, 3)
        }
        signalCard.addView(details)

        content.addView(signalCard)
        addGap()

        val info = card()
        info.addView(text("CONNECTION DETAILS", 13f, cyan, true))
        info.addView(text("Network: ${getSsid()}", 14f).apply {
            setPadding(0, 13, 0, 8)
        })
        info.addView(text("Signal: ${getRssi()} dBm", 14f, muted))
        info.addView(text("Link speed: ${getSpeed()} Mbps", 14f, muted).apply {
            setPadding(0, 8, 0, 0)
        })
        info.addView(text("Frequency: ${getFrequency()} MHz", 14f, muted).apply {
            setPadding(0, 8, 0, 0)
        })
        content.addView(info)

        addGap()
        val ip = card()
        ip.addView(text("DEVICE NETWORK", 13f, cyan, true))
        ip.addView(text("Local IP: ${getIp()}", 14f, muted).apply {
            setPadding(0, 12, 0, 8)
        })
        ip.addView(text("Gateway: ${getGateway()}", 14f, muted))
        content.addView(ip)

        addGap()
        val refresh = actionButton("↻   REFRESH NETWORK")
        refresh.setOnClickListener {
            refreshWifi()
            showHome()
        }
        content.addView(refresh)

        addGap(18)
        content.addView(
            text("Created by MD ASHIQUR RAHMAN", 11f, muted).apply {
                gravity = Gravity.CENTER
            }
        )
        content.addView(
            text("WIFI TOOL  •  VERSION 2.0", 10f, cyan).apply {
                gravity = Gravity.CENTER
                setPadding(0, 5, 0, 5)
            }
        )
    }

    private fun showDiagnose() {
        clearContent()
        title("Network Diagnostics")

        val status = card()
        status.addView(text("INTERNET CONNECTION", 13f, cyan, true))
        status.addView(
            text(
                if (isInternetAvailable()) "Network is available"
                else "Internet not verified",
                17f, white, true
            ).apply { setPadding(0, 12, 0, 8) }
        )
        status.addView(text("Wi-Fi: ${if (isConnected()) "Connected" else "Disconnected"}", 13f, muted))
        content.addView(status)

        addGap()
        val ping = card()
        ping.addView(text("CONNECTION TEST", 13f, cyan, true))
        ping.addView(
            text("Test connection to Cloudflare (1.1.1.1)", 13f, muted)
                .apply { setPadding(0, 10, 0, 10) }
        )

        val result = text("Result: $pingText", 16f, white, true)
        ping.addView(result)

        addGap(12)
        val test = actionButton(if (testing) "TESTING..." else "START CONNECTION TEST")
        test.setOnClickListener {
            if (!testing) {
                testing = true
                result.text = "Checking connection..."
                test.text = "TESTING..."
                executor.execute {
                    val start = System.currentTimeMillis()
                    val success = try {
                        Socket().use {
                            it.connect(InetSocketAddress("1.1.1.1", 443), 4000)
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                    val elapsed = System.currentTimeMillis() - start
                    handler.post {
                        testing = false
                        pingText = if (success) "$elapsed ms (TCP)" else "Connection failed"
                        result.text = "Result: $pingText"
                        test.text = "TEST AGAIN"
                    }
                }
            }
        }
        ping.addView(test)
        content.addView(ping)

        addGap()
        content.addView(
            text(
                "Note: This is a TCP connection test, not an ICMP ping. Results depend on your network.",
                11f, muted
            )
        )
    }

    private fun showHistory() {
        clearContent()
        title("Activity History")

        val history = getSharedPreferences("wifi_history", MODE_PRIVATE)
        val entries = history.getString("entries", "") ?: ""

        val box = card()
        box.addView(text("RECENT NETWORK CHECKS", 13f, cyan, true))
        box.addView(
            text(
                if (entries.isBlank()) "No history yet.\nRun a connection test to see results here."
                else entries,
                14f, muted
            ).apply { setPadding(0, 14, 0, 0) }
        )
        content.addView(box)

        addGap()
        val save = actionButton("SAVE CURRENT STATUS")
        save.setOnClickListener {
            val time = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                .format(Date())
            val entry = "$time  •  ${if (isConnected()) "Wi-Fi connected" else "No Wi-Fi"}"
            val updated = (entry + "\n" + entries).lines().take(12).joinToString("\n")
            history.edit().putString("entries", updated).apply()
            showHistory()
        }
        content.addView(save)
    }

    private fun actionButton(label: String): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(bg)
            setPadding(16, 16, 16, 16)
            background = rounded(cyan, 16)
        }
    }

    private fun getSsid(): String {
        return try {
            val value = wifiManager.connectionInfo.ssid
            if (value.isNullOrBlank() || value == "<unknown ssid>") "Unavailable"
            else value.replace("\"", "")
        } catch (_: Exception) {
            "Unavailable"
        }
    }

    private fun getRssi(): Int {
        return try { wifiManager.connectionInfo.rssi } catch (_: Exception) { -100 }
    }

    private fun getSpeed(): Int {
        return try { wifiManager.connectionInfo.linkSpeed } catch (_: Exception) { 0 }
    }

    private fun getFrequency(): Int {
        return try { wifiManager.connectionInfo.frequency } catch (_: Exception) { 0 }
    }

    private fun getIp(): String {
        return try {
            val ip = wifiManager.connectionInfo.ipAddress
            if (ip == 0) "Unavailable"
            else "${ip and 255}.${ip shr 8 and 255}.${ip shr 16 and 255}.${ip shr 24 and 255}"
        } catch (_: Exception) { "Unavailable" }
    }

    private fun getGateway(): String {
        return try {
            val dhcp = wifiManager.dhcpInfo
            val ip = dhcp.gateway
            if (ip == 0) "Unavailable"
            else "${ip and 255}.${ip shr 8 and 255}.${ip shr 16 and 255}.${ip shr 24 and 255}"
        } catch (_: Exception) { "Unavailable" }
    }

    private fun isInternetAvailable(): Boolean {
        val network = connectivity.activeNetwork ?: return false
        val caps = connectivity.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun refreshWifi() {
        if (currentPage == "Home") showHome()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        super.onDestroy()
    }
}