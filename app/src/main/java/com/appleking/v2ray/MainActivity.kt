
package com.appleking.v2ray

import android.app.Activity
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

class MainActivity : Activity() {

    private val goldColor = Color.rgb(230, 183, 76)
    private val screenColor = Color.rgb(10, 13, 23)
    private val panelColor = Color.rgb(25, 30, 43)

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
            setBackgroundColor(panelColor)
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
            setBackgroundColor(screenColor)
        }

        root.addView(makeText("♛", 58f, goldColor))
        root.addView(makeText("APPLE KING", 30f, goldColor, true))
        root.addView(
            makeText("V2RAY PREMIUM CLIENT", 14f, Color.LTGRAY)
        )

        status = makeText(
            "READY TO CONFIGURE",
            16f,
            goldColor,
            true
        )

        configName = makeText(
            "No configuration selected",
            13f,
            Color.LTGRAY
        )

        root.addView(status)
        root.addView(configName)

        root.addView(makeButton("IMPORT CONFIGURATION") {
            importConfiguration()
        }, fullWidth())

        root.addView(makeButton("CONNECT / AUTHORIZE VPN") {
            requestVpnPermission()
        }, fullWidth())

        root.addView(makeButton("DISCONNECT") {
            status.text = "NO ACTIVE ENGINE SESSION"
            Toast.makeText(
                this,
                "No active VPN engine session.",
                Toast.LENGTH_SHORT
            ).show()
        }, fullWidth())

        root.addView(
            makeText("QUICK ACTIONS", 15f, goldColor, true)
        )

        val actionsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(panelColor)
            setPadding(4, 8, 4, 8)
        }

        val actions = listOf("HOME", "CONFIG", "SETTINGS")

        actions.forEach { action ->
            val item = makeText(
                action,
                13f,
                if (action == "HOME") goldColor else Color.WHITE,
                true
            )

            item.layoutParams = LinearLayout.LayoutParams(
                0,
                64,
                1f
            )

            item.setOnClickListener {
                when (action) {
                    "HOME" -> status.text = "APPLE KING V2RAY READY"
                    "CONFIG" -> importConfiguration()
                    "SETTINGS" -> Toast.makeText(
                        this,
                        "Settings coming soon.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            actionsBar.addView(item)
        }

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
                configName.text =
                    uri.lastPathSegment ?: "Configuration selected"
                status.text = "CONFIGURATION SELECTED"
            }
        }
    }
}
