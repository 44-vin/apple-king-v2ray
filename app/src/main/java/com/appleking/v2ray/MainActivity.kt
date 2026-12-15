
package com.appleking.v2ray

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.net.Uri

class MainActivity : Activity() {

    private val gold = Color.rgb(230, 183, 76)
    private val background = Color.rgb(10, 13, 23)
    private val panel = Color.rgb(25, 30, 43)

    private lateinit var status: TextView
    private lateinit var configName: TextView

    private val pickConfig = 200
    private val vpnPermission = 100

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
            setPadding(16, 14, 16, 14)
        }
    }

    private fun makeButton(
        label: String,
        onClick: () -> Unit
    ): TextView {
        return makeText(label, 16f, Color.WHITE, true).apply {
            setBackgroundColor(panel)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
            minimumHeight = 64
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 30, 24, 20)
            setBackgroundColor(background)
        }

        val crown = makeText("♛", 58f, gold)
        val title = makeText("APPLE KING", 30f, gold, true)
        val subtitle = makeText(
            "V2RAY PREMIUM CLIENT",
            14f,
            Color.LTGRAY
        )

        status = makeText(
            "READY TO CONFIGURE",
            16f,
            gold,
            true
        )

        configName = makeText(
            "No configuration selected",
            13f,
            Color.LTGRAY
        )

        val importButton = makeButton("IMPORT CONFIGURATION") {
            importConfiguration()
        }

        val connectButton = makeButton("CONNECT / AUTHORIZE VPN") {
            requestVpnPermission()
        }

        val disconnectButton = makeButton("DISCONNECT") {
            status.text = "NO ACTIVE ENGINE SESSION"
            Toast.makeText(
                this,
                "No VPN engine session is running.",
                Toast.LENGTH_SHORT
            ).show()
        }

        val actionsTitle = makeText(
            "QUICK ACTIONS",
            15f,
            gold,
            true
        )

        val actionsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(panel)
            setPadding(4, 8, 4, 8)
        }

        val homeAction = makeText("HOME", 13f, gold, true)
        val configAction = makeText("CONFIG", 13f, Color.WHITE, true)
        val settingsAction = makeText("SETTINGS", 13f, Color.WHITE, true)

        homeAction.setOnClickListener {
            status.text = "APPLE KING V2RAY READY"
        }

        configAction.setOnClickListener {
            importConfiguration()
        }

        settingsAction.setOnClickListener {
            Toast.makeText(
                this,
                "Settings will be added in the next stage.",
                Toast.LENGTH_SHORT
            ).show()
        }

        val actionParams = LinearLayout.LayoutParams(
            0,
            64,
            1f
        )

        actionsBar.addView(homeAction, actionParams)
        actionsBar.addView(configAction, actionParams)
        actionsBar.addView(settingsAction, actionParams)

        root.addView(crown)
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(configName)
        root.addView(importButton, fullWidth())
        root.addView(connectButton, fullWidth())
        root.addView(disconnectButton, fullWidth())
        root.addView(actionsTitle)
        root.addView(
            actionsBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                72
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
    }

    private fun fullWidth(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 8, 0, 8)
        }
    }

    private fun importConfiguration() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }

        startActivityForResult(intent, pickConfig)
    }

    private fun requestVpnPermission() {
        val intent = VpnService.prepare(this)

        if (intent != null) {
            startActivityForResult(intent, vpnPermission)
        } else {
            status.text = "VPN PERMISSION GRANTED"
            Toast.makeText(
                this,
                "VPN permission is already granted.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == vpnPermission) {
            if (resultCode == RESULT_OK) {
                status.text = "VPN PERMISSION GRANTED"
                Toast.makeText(
                    this,
                    "Permission granted. VPN engine integration is next.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                status.text = "VPN PERMISSION DENIED"
            }
        }

        if (requestCode == pickConfig && resultCode == RESULT_OK) {
            val uri: Uri? = data?.data

            if (uri != null) {
                configName.text =
                    uri.lastPathSegment ?: "Configuration selected"
                status.text = "CONFIGURATION SELECTED"
            }
        }
    }
}
