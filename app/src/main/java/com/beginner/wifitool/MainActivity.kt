package com.beginner.wifitool

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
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
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var wifiManager: WifiManager
    private lateinit var status: TextView
    private lateinit var info: TextView
    private lateinit var permissionNote: TextView

    private val handler = Handler(Looper.getMainLooper())

    private val updater = object : Runnable {
        override fun run() {
            refreshInfo()
            handler.postDelayed(this, 5000)
        }
    }

    private val bg = Color.rgb(10, 13, 28)
    private val card = Color.rgb(22, 28, 49)
    private val pink = Color.rgb(90, 190, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(170, 183, 205)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        wifiManager =
            applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

        createDashboard()
        checkPermission()
        refreshInfo()
    }

    private fun createDashboard() {
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bg)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(30), dp(20), dp(24))
        }

        val heading = TextView(this).apply {
            text = "WIFI TOOL"
            textSize = 30f
            setTextColor(white)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            letterSpacing = 0.08f
        }
        root.addView(heading)

        val subtitle = TextView(this).apply {
            text = "SMART NETWORK DIAGNOSTICS"
            textSize = 11f
            letterSpacing = 0.13f
            setTextColor(pink)
            setPadding(0, dp(5), 0, dp(20))
        }
        root.addView(subtitle)

        status = TextView(this).apply {
            text = "● CHECKING NETWORK..."
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(pink)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = rounded(card, 16)
        }
        root.addView(status, matchWrap())

        val section = TextView(this).apply {
            text = "  NETWORK OVERVIEW"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(0, dp(24), 0, dp(12))
        }
        root.addView(section)

        info = TextView(this).apply {
            text = "Preparing Wi-Fi diagnostics..."
            textSize = 14f
            setTextColor(white)
            setLineSpacing(dp(5).toFloat(), 1f)
            setPadding(dp(18), dp(20), dp(18), dp(20))
            background = rounded(card, 18)
        }
        root.addView(info, matchWrap())

        permissionNote = TextView(this).apply {
            text = "Location permission is used only to display Android-restricted Wi-Fi information."
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(4), dp(16), dp(4), dp(8))
        }
        root.addView(permissionNote)

        val refresh = Button(this).apply {
            text = "↻   REFRESH NETWORK"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(36, 105, 170), 14)
            setOnClickListener { refreshInfo() }
        }
        val buttonParams = matchWrap()
        buttonParams.topMargin = dp(12)
        root.addView(refresh, buttonParams)

        val footer = TextView(this).apply {
            text = "\nWIFI TOOL  •  VERSION 1.1\nCREATOR: MD ASHIQUR RAHMAN"
            textSize = 11f
            gravity = Gravity.CENTER
            letterSpacing = 0.06f
            setTextColor(muted)
            setPadding(0, dp(26), 0, dp(10))
        }
        root.addView(footer)

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun checkPermission() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
            permissionNote.text = "Wi-Fi information permission is active."
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Wi-Fi information permission")
            .setMessage(
                "Android requires Location permission to show certain Wi-Fi details, " +
                "such as the connected network name. This app does not need your " +
                "contacts, SMS, or phone-call permissions."
            )
            .setPositiveButton("Continue") { _, _ ->
                requestPermissions(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                    101
                )
            }
            .setNegativeButton("Not now") { _, _ ->
                permissionNote.text =
                    "Permission not granted. Basic network status will still work."
                refreshInfo()
            }
            .show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == 101) {
            permissionNote.text =
                if (grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    "Wi-Fi information permission is active."
                } else {
                    "Permission not granted. Basic network status will still work."
                }
            refreshInfo()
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

        status.text = if (connected) {
            "● NETWORK CONNECTED"
        } else {
            "● NO NETWORK CONNECTION"
        }

        val wifiConnected = caps?.hasTransport(
            NetworkCapabilities.TRANSPORT_WIFI
        ) == true

        if (!wifiConnected) {
            info.text =
                "WIFI STATUS\n\nNot connected to Wi-Fi.\n\n" +
                "Internet: ${if (connected) "Available" else "Unavailable"}"
            return
        }

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            info.text =
                "Wi-Fi is connected.\n\nGrant Location permission to view Wi-Fi details."
            return
        }

        try {
            @Suppress("DEPRECATION")
            val wifi = wifiManager.connectionInfo

            @Suppress("DEPRECATION")
            val dhcp = wifiManager.dhcpInfo

            val ssid = wifi.ssid?.replace("\"", "") ?: "Unavailable"
            val rssi = wifi.rssi
            val speed = wifi.linkSpeed
            val frequency = wifi.frequency

            info.text =
                "WIFI DETAILS\n\n" +
                "SSID: $ssid\n\n" +
                "Signal: $rssi dBm\n\n" +
                "Link Speed: $speed Mbps\n\n" +
                "Frequency: $frequency MHz\n\n" +
                "Local IP: ${intToIp(dhcp.ipAddress)}\n\n" +
                "Gateway: ${intToIp(dhcp.gateway)}\n\n" +
                "DNS 1: ${intToIp(dhcp.dns1)}\n\n" +
                "DNS 2: ${intToIp(dhcp.dns2)}\n\n" +
                "Updated: ${
                    SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                        .format(Date())
                }"
        } catch (e: Exception) {
            info.text = "Could not read Wi-Fi details.\n${e.message}"
        }
    }

    private fun intToIp(value: Int): String {
        if (value == 0) return "Unavailable"
        return "${value and 255}.${value shr 8 and 255}." +
               "${value shr 16 and 255}.${value shr 24 and 255}"
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun matchWrap() =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(updater)
        handler.post(updater)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(updater)
    }
}
