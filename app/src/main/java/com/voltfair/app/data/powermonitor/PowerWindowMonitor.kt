package com.voltfair.app.data.powermonitor

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.app.NotificationCompat
import com.voltfair.app.R
import com.voltfair.app.data.local.dao.PowerSessionDao
import com.voltfair.app.data.local.entity.PowerSessionEntity
import com.voltfair.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Monitors AC/USB grid power connection state when the user opts in ("تتبع ساعات وصل الكهرباء تلقائياً").
 * Logs ON/OFF timestamps in Room and calculates rolling 7-day active supply hours T.
 */
class PowerWindowMonitor(
    private val context: Context,
    private val powerSessionDao: PowerSessionDao,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var isReceiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> handlePowerConnected()
                Intent.ACTION_POWER_DISCONNECTED -> handlePowerDisconnected()
            }
        }
    }

    fun startObservingPreference() {
        createNotificationChannel()
        scope.launch {
            preferencesRepository.preferencesFlow
                .map { it.autoTrackPowerWindow }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) {
                        registerReceiverIfNeeded()
                        syncInitialPluggedState()
                    } else {
                        unregisterReceiverIfNeeded()
                    }
                }
        }
    }

    fun observeRolling7DayHours(): Flow<Double> {
        val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
        val since = System.currentTimeMillis() - sevenDaysMs
        return powerSessionDao.observeSessionsSince(since).map { sessions ->
            val now = System.currentTimeMillis()
            val windowStart = now - sevenDaysMs
            val totalMillis = sessions.sumOf { session ->
                val start = maxOf(session.startMillis, windowStart)
                val end = session.endMillis ?: now
                (end - start).coerceAtLeast(0L)
            }
            totalMillis / 3_600_000.0
        }
    }

    fun observeRecentSessions(): Flow<List<PowerSessionEntity>> {
        val since = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        return powerSessionDao.observeSessionsSince(since)
    }

    private fun registerReceiverIfNeeded() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        context.registerReceiver(receiver, filter)
        isReceiverRegistered = true
    }

    private fun unregisterReceiverIfNeeded() {
        if (!isReceiverRegistered) return
        runCatching { context.unregisterReceiver(receiver) }
        isReceiverRegistered = false
    }

    private suspend fun syncInitialPluggedState() {
        val statusIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = statusIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val isPlugged = plugged != 0
        val active = powerSessionDao.getActiveSession()
        val now = System.currentTimeMillis()
        if (isPlugged && active == null) {
            powerSessionDao.insert(PowerSessionEntity(startMillis = now, endMillis = null))
        } else if (!isPlugged && active != null) {
            powerSessionDao.closeSession(active.id, now)
        }
    }

    private fun handlePowerConnected() {
        scope.launch {
            val now = System.currentTimeMillis()
            val active = powerSessionDao.getActiveSession()
            if (active == null) {
                powerSessionDao.insert(PowerSessionEntity(startMillis = now, endMillis = null))
            }
            val prefs = preferencesRepository.getPreferencesOnce()
            if (prefs.powerAlertNotifications) {
                postPowerNotification(
                    isConnected = true,
                    isArabic = prefs.languageCode == "ar"
                )
            }
        }
    }

    private fun handlePowerDisconnected() {
        scope.launch {
            val now = System.currentTimeMillis()
            val active = powerSessionDao.getActiveSession()
            if (active != null) {
                powerSessionDao.closeSession(active.id, now)
            }
            val prefs = preferencesRepository.getPreferencesOnce()
            if (prefs.powerAlertNotifications) {
                postPowerNotification(
                    isConnected = false,
                    isArabic = prefs.languageCode == "ar"
                )
            }
        }
    }

    private fun createNotificationChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Power Window Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)
    }

    private fun postPowerNotification(isConnected: Boolean, isArabic: Boolean) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val title = when {
            isConnected && isArabic -> "⚡ وصلت الكهرباء"
            !isConnected && isArabic -> "🔌 انقطعت الكهرباء"
            isConnected -> "⚡ Grid Power Restored"
            else -> "🔌 Grid Power Disconnected"
        }
        val body = when {
            isConnected && isArabic -> "تم تسجيل بداية جلسة وصل جديدة في ميزان الكهرباء."
            !isConnected && isArabic -> "تم حفظ مدة وصل الكهرباء في سجل الساعات الأسبوعي."
            isConnected -> "Started logging a new power-on session in VoltFair."
            else -> "Saved power-on duration to your 7-day rolling window."
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()

        runCatching { manager.notify(if (isConnected) 2001 else 2002, notif) }
    }

    companion object {
        private const val CHANNEL_ID = "voltfair_power_window"
    }
}
