package com.hyperisland.redminote13proplus.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.hyperisland.redminote13proplus.MainActivity
import com.hyperisland.redminote13proplus.R

/**
 * Servicio en primer plano **opcional** que mantiene vivo el proceso de HyperIsland.
 *
 * Decisión 6.1 del propietario: se acepta una notificación permanente a cambio de más persistencia,
 * con dos condiciones de diseño:
 *
 * 1. **Parada explícita**: acción "Detener" en la propia notificación y un interruptor en la app.
 * 2. **Coste cero**: aquí no se hace trabajo. Sin `wakelock`, sin timers, sin sensores. Todo el
 *    trabajo real sigue en el `AccessibilityService` y en el oyente de notificaciones.
 *
 * Límite honesto: un FGS **no impide** que HyperOS mate el proceso ni sustituye al servicio de
 * accesibilidad; reduce la probabilidad de que el sistema lo reclame y da control al usuario.
 * Arrancarlo desde la Activity evita depender de exenciones de inicio en segundo plano.
 */
class IslandForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "hyperisland_persistent"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.hyperisland.action.START_FOREGROUND"
        const val ACTION_STOP = "com.hyperisland.action.STOP_FOREGROUND"

        @Volatile
        var isRunning: Boolean = false
            private set

        /** Arranca el servicio (llamar desde primer plano, p. ej. la Activity). */
        fun start(context: Context) {
            val intent = Intent(context, IslandForegroundService::class.java)
                .setAction(ACTION_START)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, IslandForegroundService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            isRunning = false
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        ensureChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        isRunning = true
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopService = PendingIntent.getService(
            this,
            2,
            Intent(this, IslandForegroundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.persistent_service_text))
            .setContentIntent(openApp)
            .addAction(0, getString(R.string.persistent_service_stop), stopService)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun ensureChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.persistent_service_channel),
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = getString(R.string.persistent_service_channel_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }
}
