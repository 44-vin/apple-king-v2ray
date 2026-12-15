
package com.appleking.v2ray

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private val gold = Color.rgb(230, 183, 76)
    private val background = Color.rgb(10, 13, 23)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 40, 28, 40)
            setBackgroundColor(background)
        }

        fun text(value: String, size: Float, color: Int) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                gravity = Gravity.CENTER
            }

        val crown = text("♛", 64f, gold)
        val title = text("APPLE KING", 30f, gold).apply {
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitle = text("V2RAY PREMIUM VPN", 14f, Color.LTGRAY)
        val status = text("READY TO CONFIGURE", 17f, gold)
        val connect = text("CONNECT", 21f, Color.WHITE).apply {
            typeface = Typeface.DEFAULT_BOLD
            setPadding(55, 20, 55, 20)
            setBackgroundColor(Color.rgb(135, 95, 24))
        }
        val import = text("IMPORT CONFIGURATION", 15f, Color.WHITE).apply {
            setPadding(20, 30, 20, 20)
        }
        val footer = text(
            "SECURE • PRIVATE • YOUR NETWORK",
            11f,
            Color.GRAY
        )

        root.addView(crown)
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(connect)
        root.addView(import)
        root.addView(footer)

        setContentView(root)
    }
}
