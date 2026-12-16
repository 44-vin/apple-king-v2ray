
package com.appleking.v2ray

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import org.json.JSONObject

class TunnelService : VpnService() {

    companion object {
        const val ACTION_START = "com.appleking.v2ray.START"
        const val ACTION_STOP = "com.appleking.v2ray.STOP"
        const val EXTRA_PROFILE = "profile_text"

        private const val CHANNEL_ID = "appleking_vpn"
        private const val NOTIFICATION_ID = 4101
        private const val TAG = "AppleKingVPN"
    }

    private var vpnInterface: ParcelFileDescriptor? = null
    private var running = false

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_START -> {
                val profile = intent.getStringExtra(EXTRA_PROFILE)

                if (profile.isNullOrBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForegroundNotification()

                Thread {
                    try {
                        startTunnel(profile)
                    } catch (e: Exception) {
                        Log.e(TAG, "VPN startup failed", e)
                        stopTunnel()
                    }
                }.start()
            }

            ACTION_STOP -> {
                stopTunnel()
            }
        }

        return START_NOT_STICKY
    }

    private fun startForegroundNotification() {

        val manager =
            getSystemService(NotificationManager::class.java)

        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Apple King VPN",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 23)
                    PendingIntent.FLAG_IMMUTABLE
                else 0
        )

        val notification =
            if (Build.VERSION.SDK_INT >= 26) {
                Notification.Builder(this, CHANNEL_ID)
                    .setContentTitle("Apple King V2Ray")
                    .setContentText("Preparing VPN connection")
                    .setSmallIcon(android.R.drawable.stat_sys_warning)
                    .setContentIntent(pendingIntent)
                    .setOngoing(true)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
                    .setContentTitle("Apple King V2Ray")
                    .setContentText("Preparing VPN connection")
                    .setSmallIcon(android.R.drawable.stat_sys_warning)
                    .setContentIntent(pendingIntent)
                    .setOngoing(true)
                    .build()
            }

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo
                    .FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @Synchronized
    private fun startTunnel(profile: String) {

        if (running) {
            stopTunnel()
        }

        val tun = Builder()
            .setSession("Apple King V2Ray")
            .setMtu(1500)
            .addAddress("10.23.0.2", 30)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("1.1.1.1")
            .addDnsServer("8.8.8.8")
            .establish()
            ?: throw Exception("Could not establish Android VPN")

        vpnInterface = tun

        try {

            XrayBridge.registerProtection(this)

            val config = XrayBridge.buildConfig(
                profile,
                tun.fd
            )

            XrayBridge.invoke(
                "runXray",
                JSONObject().put("xrayJson", config)
            )

            running = true

            Log.i(TAG, "Xray engine started")

        } catch (e: Exception) {

            tun.close()
            vpnInterface = null

            XrayBridge.resetDNS()

            throw e
        }
    }

    @Synchronized
    private fun stopTunnel() {

        try {
            XrayBridge.invoke("stopXray")
        } catch (e: Exception) {
            Log.w(TAG, "Xray stop", e)
        }

        XrayBridge.resetDNS()

        running = false

        try {
            vpnInterface?.close()
        } catch (e: Exception) {
            Log.w(TAG, "VPN interface close", e)
        }

        vpnInterface = null

        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }

        stopSelf()
    }

    override fun onRevoke() {
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopTunnel()
        super.onDestroy()
    }
}
