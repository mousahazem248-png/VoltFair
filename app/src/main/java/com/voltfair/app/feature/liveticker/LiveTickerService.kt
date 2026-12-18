package com.voltfair.app.feature.liveticker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.voltfair.app.R
import com.voltfair.app.ui.components.Formatters

class LiveTickerService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val watts = intent?.getDoubleExtra(EXTRA_WATTS, 0.0) ?: 0.0
        val cost = intent?.getDoubleExtra(EXTRA_COST, 0.0) ?: 0.0
        val wh = intent?.getDoubleExtra(EXTRA_WH, 0.0) ?: 0.0
        val currency = intent?.getStringExtra(EXTRA_CURRENCY) ?: "شيكل"

        createChannel()
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⏱️ VoltFair — ${Formatters.fmt(cost, 2)} $currency")
            .setContentText("${Formatters.fmt(watts, 0)} W • ${Formatters.fmt(wh, 1)} Wh")
            .setOngoing(true)
            .setSilent(true)
            .build()

        startForeground(NOTIF_ID, notif)
        return START_STICKY
    }

    private fun createChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Live Cost Ticker",
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "voltfair_live_ticker"
        private const val NOTIF_ID = 3001
        const val ACTION_START_OR_UPDATE = "com.voltfair.action.TICKER_UPDATE"
        const val ACTION_STOP = "com.voltfair.action.TICKER_STOP"
        const val EXTRA_WATTS = "extra_watts"
        const val EXTRA_COST = "extra_cost"
        const val EXTRA_WH = "extra_wh"
        const val EXTRA_CURRENCY = "extra_currency"

        fun updateNotification(context: Context, watts: Double, wh: Double, cost: Double, currency: String) {
            val intent = Intent(context, LiveTickerService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_WATTS, watts)
                putExtra(EXTRA_WH, wh)
                putExtra(EXTRA_COST, cost)
                putExtra(EXTRA_CURRENCY, currency)
            }
            runCatching { context.startForegroundService(intent) }
        }

        fun stopNotification(context: Context) {
            val intent = Intent(context, LiveTickerService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
