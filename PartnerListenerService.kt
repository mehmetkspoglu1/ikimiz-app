package com.ikimiz.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

class PartnerListenerService : Service() {

    private val running = AtomicBoolean(false)
    private var workerThread: Thread? = null

    companion object {
        const val PREFS_NAME = "ikimiz_prefs"
        const val CHANNEL_BG = "ikimiz_bg_service"
        const val CHANNEL_PARTNER = "ikimiz_partner_channel"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannels()

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val bgNotif = NotificationCompat.Builder(this, CHANNEL_BG)
            .setSmallIcon(R.drawable.ic_launcher_heart)
            .setContentTitle("İkimiz")
            .setContentText("Sevgilinle canlı bildirim bağlantısı aktif")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1001, bgNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1001, bgNotif)
        }

        if (running.compareAndSet(false, true)) {
            workerThread = Thread { pollLoop() }.apply { start() }
        }

        return START_STICKY
    }

    private fun pollLoop() {
        while (running.get()) {
            try {
                val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val baseUrl = (prefs.getString("firebaseUrl", "") ?: "").trim().trimEnd('/')
                val rawRoom = (prefs.getString("roomCode", "") ?: "").trim()
                val room = rawRoom.replace(Regex("[^a-zA-Z0-9_-]"), "")
                val myRole = prefs.getString("myRole", "partner1") ?: "partner1"
                val lastSeenId = prefs.getString("lastSeenEventId", "") ?: ""

                if (baseUrl.isNotEmpty() && room.isNotEmpty()) {
                    val url = URL("$baseUrl/rooms/$room/lastEvent.json")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                        requestMethod = "GET"
                    }
                    if (conn.responseCode in 200..299) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                        if (body.isNotEmpty() && body != "null") {
                            val json = JSONObject(body)
                            val evtId = json.optString("id", "")
                            val sender = json.optString("sender", "")
                            val message = json.optString("message", "Sevgilinden yeni bir bildirim var!")

                            if (evtId.isNotEmpty() && evtId != lastSeenId) {
                                prefs.edit().putString("lastSeenEventId", evtId).apply()
                                if (sender.isNotEmpty() && sender != myRole) {
                                    sendPartnerNotification("İkimiz 💓", message)
                                }
                            }
                        }
                    }
                    conn.disconnect()
                }
            } catch (_: Exception) {
            }

            try {
                Thread.sleep(15000)
            } catch (_: InterruptedException) {
                break
            }
        }
    }

    private fun sendPartnerNotification(title: String, body: String) {
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(this, CHANNEL_PARTNER)
            .setSmallIcon(R.drawable.ic_launcher_heart)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        manager.notify((System.currentTimeMillis() % 100000).toInt(), notif)
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val bgChannel = NotificationChannel(
                CHANNEL_BG,
                "Arka Plan Bağlantısı",
                NotificationManager.IMPORTANCE_LOW
            )
            val partnerChannel = NotificationChannel(
                CHANNEL_PARTNER,
                "İkimiz Bildirimleri",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sevgilinden gelen anlık etkileşim bildirimleri"
                enableVibration(true)
            }
            manager.createNotificationChannel(bgChannel)
            manager.createNotificationChannel(partnerChannel)
        }
    }

    override fun onDestroy() {
        running.set(false)
        workerThread?.interrupt()
        super.onDestroy()
    }
}
