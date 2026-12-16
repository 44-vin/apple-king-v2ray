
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
Toast.makeText(
            this,
            "Apple King startup error: $errorMessage",
            Toast.LENGTH_LONG
        ).show()
    }
}
