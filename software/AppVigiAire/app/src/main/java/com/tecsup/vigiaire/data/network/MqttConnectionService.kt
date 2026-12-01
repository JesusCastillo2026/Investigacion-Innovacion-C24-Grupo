package com.tecsup.vigiaire.data.network

import android.app.Notification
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
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.tecsup.vigiaire.MainActivity

/** Keeps the MQTT subscriber alive while the user switches away from VigiAire. */
class MqttConnectionService : Service() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            } else {
                0
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            MqttVigiAireClient.disconnect()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        MqttVigiAireClient.connect()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        MqttVigiAireClient.disconnect()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Conexión con VigiAire",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Recepción continua de lecturas MQTT del circuito" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopService = PendingIntent.getService(
            this,
            1,
            Intent(this, MqttConnectionService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle("VigiAire conectado")
            .setContentText("Recibiendo lecturas del circuito en segundo plano")
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setContentIntent(openApp)
            .addAction(0, "Desconectar", stopService)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "vigiaire_mqtt_connection"
        private const val NOTIFICATION_ID = 7101
        private const val ACTION_STOP = "com.tecsup.vigiaire.action.STOP_MQTT"

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, MqttConnectionService::class.java)
            )
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, MqttConnectionService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
