package com.example

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class CounterLockscreenService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var isForegroundStarted = false
    private var lastRenderedCount: Int? = null

    companion object {
        const val CHANNEL_ID_COUNTER = "CounterLockscreenChannel"
        const val NOTIFICATION_ID = 1339

        const val ACTION_START = "com.example.COUNTER_START"
        const val ACTION_STOP = "com.example.COUNTER_STOP"
        const val ACTION_INCREMENT = "com.example.COUNTER_INCREMENT"
        const val ACTION_DECREMENT = "com.example.COUNTER_DECREMENT"

        fun startService(context: Context) {
            val intent = Intent(context, CounterLockscreenService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, CounterLockscreenService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        TimerStateManager.initialize(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        TimerStateManager.initialize(this)
        when (intent?.action) {
            ACTION_STOP -> {
                TimerStateManager.counterLockscreenActive.value = false
                observerJob?.cancel()
                observerJob = null
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_INCREMENT -> {
                TimerStateManager.counterLockscreenActive.value = true
                TimerStateManager.counterValue.value += 1
                ensureForegroundAndObserve()
            }
            ACTION_DECREMENT -> {
                TimerStateManager.counterLockscreenActive.value = true
                TimerStateManager.counterValue.value -= 1
                ensureForegroundAndObserve()
            }
            ACTION_START -> {
                TimerStateManager.counterLockscreenActive.value = true
                ensureForegroundAndObserve()
            }
            null -> {
                if (TimerStateManager.counterLockscreenActive.value) {
                    ensureForegroundAndObserve()
                } else {
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        }
        return START_STICKY
    }

    private fun ensureForegroundAndObserve() {
        val currentCount = TimerStateManager.counterValue.value
        if (!isForegroundStarted) {
            isForegroundStarted = true
            lastRenderedCount = currentCount
            startForeground(NOTIFICATION_ID, buildNotification(currentCount))
        } else {
            updateNotification(currentCount)
        }

        if (observerJob == null) {
            observerJob = serviceScope.launch {
                TimerStateManager.counterValue.drop(1).collect { updated ->
                    updateNotification(updated)
                }
            }
        }
    }

    private fun stopForegroundCompat() {
        isForegroundStarted = false
        lastRenderedCount = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // IMPORTANCE_DEFAULT (with sound/vibration disabled) keeps the notification visible on the lock screen,
            // whereas IMPORTANCE_LOW is suppressed from the lock screen on modern Android versions.
            val channel = NotificationChannel(
                CHANNEL_ID_COUNTER,
                getString(R.string.counter_notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.counter_notif_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    // DO NOT DELETE THIS COMMENT: INSTANT LOCKSCREEN OVERLAY
    // Launches LockScreenCounterActivity in its isolated showWhenLocked task without transition
    // animation and opts into background activity starts on API 34+ so SystemUI displays the
    // counter immediately without flashing the keyguard PIN keypad first.
    private fun openCounterPendingIntent(): PendingIntent {
        val lockActivityIntent = Intent(this, LockScreenCounterActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_ANIMATION
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            val startMode = ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            val options = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(startMode)
                .toBundle()
            PendingIntent.getActivity(this, 0, lockActivityIntent, flags, options)
        } else {
            PendingIntent.getActivity(this, 0, lockActivityIntent, flags)
        }
    }

    private fun buildNotification(count: Int): Notification {
        val contentPendingIntent = openCounterPendingIntent()
        val compactView = createCounterRemoteViews(
            R.layout.notification_counter_compact,
            count,
            contentPendingIntent
        )
        val expandedView = createCounterRemoteViews(
            R.layout.notification_counter_expanded,
            count,
            contentPendingIntent
        )

        val deactivateAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_close_clear_cancel,
            getString(R.string.counter_action_deactivate),
            serviceActionPendingIntent(ACTION_STOP, 3)
        )
            .setAuthenticationRequired(false)
            .build()

        return NotificationCompat.Builder(this, CHANNEL_ID_COUNTER)
            .setSmallIcon(R.drawable.ic_counter)
            .setContentTitle(getString(R.string.counter_lockscreen_title))
            .setContentText(getString(R.string.counter_lockscreen_value, count))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactView)
            .setCustomBigContentView(expandedView)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(deactivateAction)
            .build()
    }

    private fun createCounterRemoteViews(
        layoutResId: Int,
        count: Int,
        openPendingIntent: PendingIntent
    ): RemoteViews {
        return RemoteViews(packageName, layoutResId).apply {
            setTextViewText(R.id.counter_notif_value, count.toString())
            setOnClickPendingIntent(R.id.counter_notif_info, openPendingIntent)
            setOnClickPendingIntent(
                R.id.counter_notif_btn_minus,
                serviceActionPendingIntent(ACTION_DECREMENT, 1)
            )
            setOnClickPendingIntent(
                R.id.counter_notif_btn_plus,
                serviceActionPendingIntent(ACTION_INCREMENT, 2)
            )
        }
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, CounterLockscreenService::class.java).apply {
            this.action = action
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, requestCode, intent, flags)
        } else {
            PendingIntent.getService(this, requestCode, intent, flags)
        }
    }

    private fun updateNotification(count: Int) {
        if (lastRenderedCount == count) return
        lastRenderedCount = count
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(count))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        observerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
