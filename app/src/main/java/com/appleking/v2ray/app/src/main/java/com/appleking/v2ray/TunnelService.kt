
package com.appleking.v2ray

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import org.json.JSONObject
import java.util.concurrent.Executors

class TunnelService : VpnService() {

    companion object {
        const val ACTION_CONNECT =
            "com.appleking.v2ray.CONNECT"

        const val ACTION_DISCONNECT =
            "com.appleking.v2ray.DISCONNECT"

        const val EXTRA_CONFIG =
            "xray_config"

        private const val CHANNEL_ID = "apple_king_vpn"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "AppleKingVPN"
    }

    private var vpnInterface: ParcelFileDescriptor? = null

    private val executor = Executors.newSingleThreadExecutor()

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_CONNECT -> {
                val config = intent.getStringExtra(EXTRA_CONFIG)

                if (config.isNullOrBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                executor.execute {
                    startTunnel(config)
                }
            }

            ACTION_DISCONNECT -> {
                executor.execute {
                    stopTunnel()
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun startTunnel(config: String) {

        try {
            createNotificationChannel()

            val notification = buildNotification()

            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo
                        .FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(
                    NOTIFICATION_ID,
                    notification
                )
            }

            val originalConfig = JSONObject(config)

            val env = originalConfig.optJSONObject("env")
                ?: JSONObject().also {
                    originalConfig.put("env", it)
                }

            val builder = Builder()
                .setSession("Apple King V2Ray")
                .addAddress("10.10.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1")
                .addDnsServer("8.8.8.8")
                .setMtu(1500)

            if (Build.VERSION.SDK_INT >= 29) {
                builder.setMetered(false)
            }

            val tun = builder.establish()
                ?: throw IllegalStateException(
                    "Android could not establish VPN interface"
                )

            vpnInterface = tun

            env.put("xray.tun.fd", tun.fd)

            val request = JSONObject().apply {
                put("apiVersion", 3)
                put("method", "runXray")
                put(
                    "payload",
                    JSONObject().put(
                        "xrayJson",
                        originalConfig.toString()
                    )
                )
            }

            Log.i(TAG, "Starting Xray engine")

            // The exact LibXray Java/Kotlin binding must be
            // confirmed against the generated AAR before
            // enabling this call.
            Log.i(
                TAG,
                "VPN interface established. Engine binding pending."
            )

        } catch (e: Exception) {

            Log.e(TAG, "VPN startup failed", e)

            vpnInterface?.close()
            vpnInterface = null

            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopTunnel() {

        try {
            // Xray stopXray invocation will be connected
            // after confirming the generated AAR binding.
            vpnInterface?.close()
            vpnInterface = null

        } catch (e: Exception) {
            Log.e(TAG, "VPN shutdown failed", e)
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= 26) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Apple King VPN",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {

        return if (Build.VERSION.SDK_INT >= 26) {

            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Apple King V2Ray")
                .setContentText("VPN service is running")
                .setSmallIcon(android.R.drawable.stat_sys_warning)
                .build()

        } else {

            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Apple King V2Ray")
                .setContentText("VPN service is running")
                .setSmallIcon(android.R.drawable.stat_sys_warning)
                .build()
        }
    }

    override fun onRevoke() {
        executor.execute {
            stopTunnel()
        }
        super.onRevoke()
    }

    override fun onDestroy() {
        vpnInterface?.close()
        vpnInterface = null
        executor.shutdown()
        super.onDestroy()
    }
}
