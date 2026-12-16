
package com.appleking.v2ray

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.VpnService
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    private val gold = Color.rgb(230, 183, 76)
    private val dark = Color.rgb(10, 13, 23)
    private val panel = Color.rgb(25, 30, 43)
    private val muted = Color.LTGRAY

    private val prefs by lazy {
        getSharedPreferences("apple_king_configs", MODE_PRIVATE)
    }

    private val configs = mutableListOf<JSONObject>()
    private val logs = mutableListOf<String>()

    private var selectedIndex = -1
    private lateinit var page: LinearLayout

    companion object {
        const val PICK_CONFIG = 200
        const val VPN_PERMISSION = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            loadConfigs()
            loadLogs()
            showScreen("HOME")
        } catch (e: Exception) {
            showStartupError(e)
        }
    }

    private fun showStartupError(error: Exception) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            setBackgroundColor(dark)
        }

        root.addView(label("APPLE KING V2RAY", 24f, gold, true))
        root.addView(label("STARTUP ERROR", 18f, Color.RED, true))
        root.addView(
            label(
                error.message ?: error.javaClass.simpleName,
                14f,
                Color.WHITE
            )
        )

        root.addView(button("RETRY") { recreate() })
        setContentView(root)
    }

    private fun label(
        value: String,
        size: Float = 14f,
        color: Int = Color.WHITE,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 12)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun button(
        value: String,
        action: () -> Unit
    ): TextView {
        return label(value, 14f, Color.WHITE, true).apply {
            setBackgroundColor(panel)
            isClickable = true
            isFocusable = true
            minHeight = 58
            setOnClickListener {
                try {
                    action()
                } catch (e: Exception) {
                    showError("Action failed", e)
                }
            }
        }
    }

    private fun addButton(value: String, action: () -> Unit) {
        page.addView(
            button(value, action),
            LinearLayout.LayoutParams(-1, -2).apply {
                setMargins(0, 6, 0, 6)
            }
        )
    }

    private fun heading(value: String) {
        page.addView(label(value, 16f, gold, true))
    }

    private fun showScreen(screen: String) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(dark)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        header.addView(label("♛", 38f, gold, true))
        header.addView(label("APPLE KING", 25f, gold, true))
        header.addView(label("V2RAY PREMIUM CLIENT", 12f, muted))
        root.addView(header)

        val scroll = ScrollView(this)

        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 12, 18, 18)
        }

        scroll.addView(page)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        when (screen) {
            "HOME" -> home()
            "SERVERS" -> servers()
            "CONFIG" -> configurations()
            "STATS" -> statistics()
            "LOGS" -> showLogs()
            "SETTINGS" -> settings()
            else -> home()
        }

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(panel)
        }

        listOf("HOME", "SERVERS", "CONFIG", "STATS", "LOGS", "SETTINGS")
            .forEach { tab ->
                val item = label(
                    tab,
                    9f,
                    if (screen == tab) gold else Color.WHITE,
                    true
                )

                item.setOnClickListener { showScreen(tab) }

                navigation.addView(
                    item,
                    LinearLayout.LayoutParams(0, 55, 1f)
                )
            }

        root.addView(navigation)
        setContentView(root)
    }

    private fun home() {
        heading("PREMIUM DASHBOARD")

        val selected = if (selectedIndex in configs.indices) {
            configs[selectedIndex].optString("name")
        } else {
            "No configuration selected"
        }

        page.addView(label(selected, 17f, Color.WHITE, true))
        page.addView(label("VPN STATUS: NOT CONNECTED", 13f, gold, true))

        addButton("＋ IMPORT CONFIGURATION") { showImportOptions() }
        addButton("MY CONFIGURATIONS") { showScreen("CONFIG") }
        addButton("SERVER MANAGEMENT") { showScreen("SERVERS") }
        addButton("CONNECT TO VPN") { requestVpnPermission() }
        addButton("DISCONNECT VPN") { stopVpn() }

        heading("CONNECTION OVERVIEW")

        page.addView(
            label(
                "Saved profiles: ${configs.size}\n" +
                "Selected profile: $selected\n" +
                "Connection: Offline",
                13f,
                muted
            )
        )
    }

    private fun servers() {
        heading("SERVER MANAGEMENT")

        addButton("＋ ADD SERVER") { showImportOptions() }

        if (configs.isEmpty()) {
            page.addView(label("No servers saved yet.", 13f, muted))
        }

        configs.forEachIndexed { index, item ->
            addButton(
                (if (index == selectedIndex) "✓ " else "") +
                item.optString("name") + "\n" +
                item.optString("protocol") + " • " +
                item.optString("server") + ":" +
                item.optString("port")
            ) {
                selectedIndex = index
                saveConfigs()
                addLog("Selected ${item.optString("name")}")
                showScreen("SERVERS")
            }
        }
    }

    private fun configurations() {
        heading("CONFIGURATION MANAGER")

        addButton("IMPORT FROM FILE") { importFile() }
        addButton("PASTE LINK / JSON") { pasteConfig() }

        addButton("SCAN QR CODE") {
            AlertDialog.Builder(this)
                .setTitle("QR scanner")
                .setMessage(
                    "QR scanning is not available yet. " +
                    "Import a file or paste a configuration instead."
                )
                .setPositiveButton("OK", null)
                .show()
        }

        heading("SAVED CONFIGURATIONS")

        if (configs.isEmpty()) {
            page.addView(label("No configurations saved.", 13f, muted))
        }

        configs.forEachIndexed { index, item ->
            addButton(
                (if (index == selectedIndex) "✓ " else "") +
                item.optString("name") + "\n" +
                item.optString("protocol") + "\n" +
                item.optString("server") + ":" +
                item.optString("port")
            ) {
                selectedIndex = index
                saveConfigs()
                showConfigDetails(index)
            }
        }
    }

    private fun statistics() {
        heading("TRAFFIC STATISTICS")

        heading("DOWNLOAD SPEED")
        page.addView(label("-- Mbps", 25f, gold, true))

        heading("UPLOAD SPEED")
        page.addView(label("-- Mbps", 25f, gold, true))

        heading("SESSION DURATION")
        page.addView(label("--", 22f, Color.WHITE))

        heading("DATA TRANSFERRED")
        page.addView(label("--", 22f, Color.WHITE))

        page.addView(
            label(
                "Live statistics require traffic-monitor integration.",
                12f,
                muted
            )
        )
    }

    private fun showLogs() {
        heading("CONNECTION LOGS")

        addButton("CLEAR LOGS") {
            logs.clear()
            saveLogs()
            showScreen("LOGS")
        }

        if (logs.isEmpty()) {
            page.addView(label("No events recorded.", 13f, muted))
        }

        logs.asReversed().forEach {
            page.addView(label(it, 11f, muted))
        }
    }

    private fun settings() {
        heading("APPLE KING SETTINGS")

        page.addView(
            label(
                "Version: 1.1\n" +
                "Theme: Black and Gold\n" +
                "Saved profiles: ${configs.size}",
                13f,
                muted
            )
        )

        val auto = prefs.getBoolean("auto_connect", false)

        addButton("AUTO CONNECT: ${if (auto) "ON" else "OFF"}") {
            prefs.edit()
                .putBoolean("auto_connect", !auto)
                .apply()

            addLog("Auto-connect preference changed.")
            showScreen("SETTINGS")
        }

        addButton("ABOUT APP") {
            AlertDialog.Builder(this)
                .setTitle("Apple King V2Ray")
                .setMessage(
                    "Premium V2Ray configuration manager.\n\n" +
                    "Engine and live statistics must be tested " +
                    "separately before use."
                )
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun showImportOptions() {
        AlertDialog.Builder(this)
            .setTitle("IMPORT CONFIGURATION")
            .setItems(
                arrayOf("Paste link or JSON", "Import file")
            ) { _, choice ->
                if (choice == 0) pasteConfig() else importFile()
            }
            .show()
    }

    private fun pasteConfig() {
        val input = EditText(this).apply {
            hint = "Paste VLESS, VMess, Trojan, SS or JSON"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        AlertDialog.Builder(this)
            .setTitle("Paste configuration")
            .setView(input)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("IMPORT") { _, _ ->
                saveConfiguration(
                    input.text.toString(),
                    "Pasted profile"
                )
            }
            .show()
    }

    private fun importFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }

        startActivityForResult(intent, PICK_CONFIG)
    }

    private fun saveConfiguration(
        raw: String,
        fallback: String
    ) {
        try {
            val parsed = ConfigParser.parse(raw)

            val item = JSONObject().apply {
                put("name", parsed.name.ifBlank { fallback })
                put("protocol", parsed.protocol)
                put("server", parsed.server)
                put("port", parsed.port)
                put("content", parsed.originalConfig)
                put("imported_at", System.currentTimeMillis())
            }

            configs.add(item)
            selectedIndex = configs.lastIndex

            saveConfigs()
            addLog("Imported ${parsed.protocol} profile.")

            Toast.makeText(
                this,
                "Configuration imported.",
                Toast.LENGTH_LONG
            ).show()

            showScreen("CONFIG")

        } catch (e: Exception) {
            showError("Import failed", e)
        }
    }

    private fun showConfigDetails(index: Int) {
        if (index !in configs.indices) return

        val item = configs[index]

        AlertDialog.Builder(this)
            .setTitle(item.optString("name"))
            .setMessage(
                "Protocol: ${item.optString("protocol")}\n" +
                "Server: ${item.optString("server")}\n" +
                "Port: ${item.optString("port")}"
            )
            .setPositiveButton("CLOSE", null)
            .setNeutralButton("DELETE") { _, _ ->
                configs.removeAt(index)

                if (selectedIndex == index) {
                    selectedIndex = -1
                } else if (selectedIndex > index) {
                    selectedIndex--
                }

                saveConfigs()
                addLog("Configuration deleted.")
                showScreen("CONFIG")
            }
            .setNegativeButton("SELECT") { _, _ ->
                selectedIndex = index
                saveConfigs()
                showScreen("HOME")
            }
            .show()
    }

    private fun requestVpnPermission() {
        if (selectedIndex !in configs.indices) {
            Toast.makeText(
                this,
                "Import and select a configuration first.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val permissionIntent = VpnService.prepare(this)

        if (permissionIntent != null) {
            startActivityForResult(
                permissionIntent,
                VPN_PERMISSION
            )
        } else {
            showPermissionNotice()
        }
    }

    private fun showPermissionNotice() {
        if (selectedIndex !in configs.indices) return

        val profile = configs[selectedIndex].optString("content")

        if (profile.isBlank()) {
            Toast.makeText(
                this,
                "Selected profile is empty.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val intent = Intent(this, TunnelService::class.java).apply {
            action = TunnelService.ACTION_START
            putExtra(TunnelService.EXTRA_PROFILE, profile)
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            addLog("VPN startup requested.")

            Toast.makeText(
                this,
                "Starting Apple King VPN...",
                Toast.LENGTH_LONG
            ).show()

        } catch (e: Exception) {
            addLog("VPN startup failed: ${e.message}")
            showError("VPN startup failed", e)
        }
    }

    private fun stopVpn() {
        val intent = Intent(this, TunnelService::class.java).apply {
            action = TunnelService.ACTION_STOP
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            addLog("VPN disconnect requested.")

            Toast.makeText(
                this,
                "Disconnect requested.",
                Toast.LENGTH_SHORT
            ).show()

        } catch (e: Exception) {
            addLog("Disconnect failed: ${e.message}")
            showError("Disconnect failed", e)
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == VPN_PERMISSION) {
            if (resultCode == RESULT_OK) {
                showPermissionNotice()
            } else {
                addLog("VPN permission denied.")

                Toast.makeText(
                    this,
                    "VPN permission denied.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        if (requestCode == PICK_CONFIG && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return

            try {
                val content = contentResolver
                    .openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: throw Exception("Cannot read file")

                saveConfiguration(
                    content,
                    "Imported profile"
                )

            } catch (e: Exception) {
                showError("Import failed", e)
            }
        }
    }

    private fun loadConfigs() {
        try {
            val saved = JSONArray(
                prefs.getString("saved_configs", "[]")
            )

            configs.clear()

            for (i in 0 until saved.length()) {
                configs.add(saved.getJSONObject(i))
            }

            selectedIndex = prefs.getInt("selected_index", -1)

            if (selectedIndex !in configs.indices) {
                selectedIndex = -1
            }

        } catch (e: Exception) {
            configs.clear()
            selectedIndex = -1
            addLog("Saved configurations could not be loaded.")
        }
    }

    private fun saveConfigs() {
        val array = JSONArray()

        configs.forEach {
            array.put(it)
        }

        prefs.edit()
            .putString("saved_configs", array.toString())
            .putInt("selected_index", selectedIndex)
            .apply()
    }

    private fun addLog(message: String) {
        val time = java.text.SimpleDateFormat(
            "HH:mm:ss",
            java.util.Locale.getDefault()
        ).format(java.util.Date())

        logs.add("$time  $message")

        while (logs.size > 100) {
            logs.removeAt(0)
        }

        saveLogs()
    }

    private fun loadLogs() {
        try {
            val saved = JSONArray(
                prefs.getString("event_logs", "[]")
            )

            logs.clear()

            for (i in 0 until saved.length()) {
                logs.add(saved.getString(i))
            }

        } catch (e: Exception) {
            logs.clear()
        }
    }

    private fun saveLogs() {
        val array = JSONArray()

        logs.forEach {
            array.put(it)
        }

        prefs.edit()
            .putString("event_logs", array.toString())
            .apply()
    }

    private fun showError(
        title: String,
        error: Exception
    ) {
        val message = error.message
            ?: error.javaClass.simpleName

        try {
            AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show()
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "$title: $message",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
