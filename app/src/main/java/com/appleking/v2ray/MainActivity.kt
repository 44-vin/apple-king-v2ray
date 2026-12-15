
package com.appleking.v2ray

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {

    private val gold = Color.rgb(230, 183, 76)
    private val dark = Color.rgb(10, 13, 23)
    private val panel = Color.rgb(25, 30, 43)

    private val prefs by lazy {
        getSharedPreferences("apple_king_configs", MODE_PRIVATE)
    }

    private val configs = mutableListOf<JSONObject>()
    private var selectedIndex = -1

    private lateinit var status: TextView
    private lateinit var configName: TextView

    private val pickConfig = 200
    private val vpnPermission = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadConfigs()
        buildHome()
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(12, 14, 12, 14)
        }
    }

    private fun makeButton(
        value: String,
        action: () -> Unit
    ): TextView {
        return makeText(value, 15f, Color.WHITE, true).apply {
            setBackgroundColor(panel)
            isClickable = true
            isFocusable = true
            minimumHeight = 62
            setOnClickListener { action() }
        }
    }

    private fun fullWidth(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 7, 0, 7)
        }
    }

    private fun buildHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22, 25, 22, 20)
            setBackgroundColor(dark)
        }

        root.addView(makeText("♛", 54f, gold))
        root.addView(makeText("APPLE KING", 29f, gold, true))
        root.addView(
            makeText("V2RAY PREMIUM CLIENT", 13f, Color.LTGRAY)
        )

        status = makeText(
            "CONFIGURATION MANAGER READY",
            14f,
            gold,
            true
        )

        configName = makeText(
            "No configuration selected",
            13f,
            Color.LTGRAY
        )

        root.addView(status)
        root.addView(configName)

        root.addView(makeButton("＋  IMPORT CONFIGURATION") {
            importConfiguration()
        }, fullWidth())

        root.addView(makeButton("▤  MY CONFIGURATIONS") {
            showConfigurations()
        }, fullWidth())

        root.addView(makeButton("✕  DELETE SELECTED CONFIG") {
            deleteSelected()
        }, fullWidth())

        root.addView(makeButton("CONNECT / VPN PERMISSION") {
            requestVpnPermission()
        }, fullWidth())

        root.addView(makeButton("DISCONNECT") {
            status.text = "NO ACTIVE ENGINE SESSION"
            Toast.makeText(
                this,
                "The VPN engine has not yet been integrated.",
                Toast.LENGTH_SHORT
            ).show()
        }, fullWidth())

        root.addView(
            makeText("QUICK ACTIONS", 14f, gold, true)
        )

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(panel)
        }

        val home = makeText("HOME", 13f, gold, true)
        val config = makeText("CONFIG", 13f, Color.WHITE, true)
        val settings = makeText("SETTINGS", 13f, Color.WHITE, true)

        listOf(home, config, settings).forEach {
            bar.addView(
                it,
                LinearLayout.LayoutParams(0, 68, 1f)
            )
        }

        home.setOnClickListener { buildHome() }
        config.setOnClickListener { showConfigurations() }
        settings.setOnClickListener { showSettings() }

        root.addView(
            bar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                68
            )
        )

        root.addView(
            makeText(
                "SECURE • PRIVATE • AUTHORIZED CONNECTIONS",
                10f,
                Color.GRAY
            )
        )

        setContentView(root)
        updateSelectedDisplay()
    }

    private fun importConfiguration() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }

        startActivityForResult(intent, pickConfig)
    }

    private fun loadConfigs() {
        configs.clear()

        try {
            val saved = JSONArray(
                prefs.getString("saved_configs", "[]")
            )

            for (i in 0 until saved.length()) {
                configs.add(saved.getJSONObject(i))
            }

            selectedIndex = prefs.getInt("selected_index", -1)

            if (selectedIndex !in configs.indices) {
                selectedIndex = -1
            }
        } catch (_: Exception) {
            configs.clear()
            selectedIndex = -1
        }
    }

    private fun saveConfigs() {
        val array = JSONArray()

        configs.forEach { array.put(it) }

        prefs.edit()
            .putString("saved_configs", array.toString())
            .putInt("selected_index", selectedIndex)
            .apply()
    }

    private fun showConfigurations() {
        if (configs.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("My Configurations")
                .setMessage("No configurations saved yet. Import a configuration file first.")
                .setPositiveButton("IMPORT") { _, _ ->
                    importConfiguration()
                }
                .setNegativeButton("CLOSE", null)
                .show()
            return
        }

        val labels = configs.mapIndexed { index, item ->
            val name = item.optString("name", "Configuration ${index + 1}")
            if (index == selectedIndex) "✓ $name" else name
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("MY CONFIGURATIONS")
            .setItems(labels) { _, which ->
                selectedIndex = which
                saveConfigs()
                updateSelectedDisplay()
                Toast.makeText(
                    this,
                    "Configuration selected.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setPositiveButton("CLOSE", null)
            .show()
    }

    private fun deleteSelected() {
        if (selectedIndex !in configs.indices) {
            Toast.makeText(
                this,
                "Select a configuration first.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Delete configuration?")
            .setMessage(
                "Remove ${configs[selectedIndex].optString("name")} from saved configurations?"
            )
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("DELETE") { _, _ ->
                configs.removeAt(selectedIndex)
                selectedIndex = -1
                saveConfigs()
                updateSelectedDisplay()
                Toast.makeText(
                    this,
                    "Configuration deleted.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .show()
    }

    private fun updateSelectedDisplay() {
        if (!::configName.isInitialized) return

        configName.text =
            if (selectedIndex in configs.indices) {
                "Selected: ${configs[selectedIndex].optString("name")}"
            } else {
                "No configuration selected"
            }
    }

    private fun showSettings() {
        AlertDialog.Builder(this)
            .setTitle("APPLE KING SETTINGS")
            .setMessage(
                "App: Apple King V2Ray\n" +
                "Version: 1.0\n" +
                "Theme: Black and Gold\n" +
                "Saved configurations: ${configs.size}\n\n" +
                "Connection engine: Not yet integrated."
            )
            .setPositiveButton("OK", null)
            .show()
    }

    private fun requestVpnPermission() {
        val intent = VpnService.prepare(this)

        if (intent != null) {
            startActivityForResult(intent, vpnPermission)
        } else {
            status.text = "VPN PERMISSION GRANTED"
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == vpnPermission) {
            status.text = if (resultCode == RESULT_OK) {
                "VPN PERMISSION GRANTED"
            } else {
                "VPN PERMISSION DENIED"
            }
        }

        if (requestCode == pickConfig && resultCode == RESULT_OK) {
            val uri: Uri? = data?.data

            if (uri != null) {
                readConfiguration(uri)
            }
        }
    }

    private fun readConfiguration(uri: Uri) {
        try {
            val content = contentResolver.openInputStream(uri)
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: throw Exception("Cannot read selected file")

            if (content.isBlank()) {
                throw Exception("Configuration file is empty")
            }

            val fileName = uri.lastPathSegment
                ?.substringAfterLast('/')
                ?.takeIf { it.isNotBlank() }
                ?: "Configuration ${configs.size + 1}"

            val item = JSONObject().apply {
                put("name", fileName)
                put("content", content)
                put("imported_at", System.currentTimeMillis())
            }

            configs.add(item)
            selectedIndex = configs.lastIndex

            saveConfigs()
            updateSelectedDisplay()

            status.text = "CONFIGURATION SAVED"

            Toast.makeText(
                this,
                "Configuration imported and saved.",
                Toast.LENGTH_LONG
            ).show()

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Import failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
