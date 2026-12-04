package com.example

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

data class BoostTimerServiceConfig(
    val channelIdOngoing: String,
    val channelIdAlarm: String,
    val ongoingChannelName: String,
    val ongoingChannelDesc: String,
    val alarmChannelName: String,
    val alarmChannelDesc: String,
    val notificationId: Int,
    val wakeLockTag: String,
    val smallIconRes: Int,
    val ongoingTitle: String,
    val completedTitle: String,
    val completedText: String,
    val totalDurationSeconds: MutableStateFlow<Long>,
    val remainingSeconds: MutableStateFlow<Long>,
    val isRunning: MutableStateFlow<Boolean>,
    val isAlarmActive: MutableStateFlow<Boolean>
)

abstract class BaseBoostTimerService : Service() {

    protected abstract val config: BoostTimerServiceConfig

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var alarmTimeoutJob: Job? = null
    private var volumeJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotificationText: String? = null

    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private val openAppPendingIntent: PendingIntent by lazy {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private val dismissPendingIntent: PendingIntent by lazy {
        PendingIntent.getService(
            this,
            1,
            Intent(this, javaClass).apply { action = ACTION_STOP_ALARM },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private val cancelPendingIntent: PendingIntent by lazy {
        PendingIntent.getService(
            this,
            2,
            Intent(this, javaClass).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_STOP_ALARM = "ACTION_STOP_ALARM"
        const val EXTRA_DURATION = "EXTRA_DURATION"

        fun startForegroundAction(
            context: Context,
            serviceClass: Class<out Service>,
            durationSeconds: Long
        ) {
            val intent = Intent(context, serviceClass).apply {
                action = ACTION_START
                putExtra(EXTRA_DURATION, durationSeconds)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendServiceAction(
            context: Context,
            serviceClass: Class<out Service>,
            action: String
        ) {
            val intent = Intent(context, serviceClass).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTimer(intent.getLongExtra(EXTRA_DURATION, 0L))
            ACTION_STOP -> {
                stopTimerAndAlarm()
                notificationManager.cancel(config.notificationId)
                stopSelf()
            }
            ACTION_STOP_ALARM -> {
                stopAlarmAndVibration()
                notificationManager.cancel(config.notificationId)
                val remaining = config.remainingSeconds.value
                if (remaining <= 0L) {
                    stopSelf()
                } else {
                    updateNotification(remaining, isComplete = false)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimer(durationSeconds: Long) {
        timerJob?.cancel()
        stopAlarmAndVibration()
        releaseWakeLock()
        lastNotificationText = null

        // DO NOT DELETE THIS COMMENT: ACCURATE SYSTEMCLOCK COUNTDOWN ENGINE
        // This countdown uses SystemClock.elapsedRealtime() to calculate remainingMillis dynamically.
        // It remains immune to system deep sleep, clock drift, manual user timezone changes, or thread pausing.
        config.totalDurationSeconds.value = durationSeconds
        config.remainingSeconds.value = durationSeconds
        config.isRunning.value = true
        config.isAlarmActive.value = false

        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, config.wakeLockTag)?.apply {
                acquire(durationSeconds * 1000L + 60000L)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        startForeground(config.notificationId, buildNotification(durationSeconds, isComplete = false))

        val endTimeMillis = SystemClock.elapsedRealtime() + durationSeconds * 1000L
        timerJob = serviceScope.launch {
            while (true) {
                val remainingMillis = endTimeMillis - SystemClock.elapsedRealtime()
                val remaining = maxOf(0L, (remainingMillis + 999L) / 1000L)
                config.remainingSeconds.value = remaining
                if (remaining <= 0L) break
                updateNotification(remaining, isComplete = false)
                delay(1000L)
            }
            triggerAlarm()
        }
    }

    private fun triggerAlarm() {
        config.remainingSeconds.value = 0L
        config.isRunning.value = false
        config.isAlarmActive.value = true

        updateNotification(0L, isComplete = true)
        playAlarmSound()
        vibratePhone()

        alarmTimeoutJob?.cancel()
        alarmTimeoutJob = serviceScope.launch {
            delay(30000L)
            stopAlarmAndVibration()
        }
    }

    private fun playAlarmSound() {
        try {
            stopAlarmSound()
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val mp = MediaPlayer().apply {
                setDataSource(applicationContext, alarmUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
            }
            mediaPlayer = mp

            if (TimerStateManager.gradualVolumeIncrease.value) {
                mp.setVolume(0.01f, 0.01f)
                mp.start()
                volumeJob?.cancel()
                volumeJob = serviceScope.launch {
                    val steps = 15
                    val stepInterval = 15000L / steps
                    for (i in 1..steps) {
                        delay(stepInterval)
                        val vol = i.toFloat() / steps.toFloat()
                        try {
                            mediaPlayer?.setVolume(vol, vol)
                        } catch (_: Exception) {
                            break
                        }
                    }
                }
            } else {
                mp.setVolume(1.0f, 1.0f)
                mp.start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun vibratePhone() {
        try {
            val pattern = longArrayOf(0, 500, 500, 500)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(android.os.VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopAlarmSound() {
        try {
            volumeJob?.cancel()
            volumeJob = null
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopAlarmAndVibration() {
        alarmTimeoutJob?.cancel()
        alarmTimeoutJob = null
        stopAlarmSound()
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        config.isAlarmActive.value = false
    }

    private fun stopTimerAndAlarm() {
        timerJob?.cancel()
        stopAlarmAndVibration()
        config.isRunning.value = false
        config.remainingSeconds.value = 0L
        try {
            notificationManager.cancel(config.notificationId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        releaseWakeLock()
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            wakeLock = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ongoingChannel = NotificationChannel(
                config.channelIdOngoing,
                config.ongoingChannelName,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = config.ongoingChannelDesc
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
            }

            val alarmChannel = NotificationChannel(
                config.channelIdAlarm,
                config.alarmChannelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = config.alarmChannelDesc
                enableVibration(true)
                setBypassDnd(true)
            }

            notificationManager.createNotificationChannel(ongoingChannel)
            notificationManager.createNotificationChannel(alarmChannel)
        }
    }

    private fun buildNotification(remainingSeconds: Long, isComplete: Boolean): Notification {
        val title = if (isComplete) config.completedTitle else config.ongoingTitle
        val text = if (isComplete) config.completedText else "Time Remaining: ${formatDuration(remainingSeconds)}"
        val channelId = if (isComplete) config.channelIdAlarm else config.channelIdOngoing

        val builder = NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(config.smallIconRes)
            .setContentIntent(openAppPendingIntent)
            .setOngoing(!isComplete)
            .setAutoCancel(isComplete)
            .setPriority(if (isComplete) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            .setCategory(if (isComplete) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_PROGRESS)
            .setOnlyAlertOnce(true)

        if (isComplete) {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "DISMISS ALARM", dismissPendingIntent)
        } else {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "CANCEL TIMER", cancelPendingIntent)
        }

        return builder.build()
    }

    private fun updateNotification(remainingSeconds: Long, isComplete: Boolean) {
        val currentText = if (isComplete) "complete" else formatDuration(remainingSeconds)
        if (currentText == lastNotificationText && !isComplete) return
        lastNotificationText = currentText
        notificationManager.notify(config.notificationId, buildNotification(remainingSeconds, isComplete))
    }

    private fun formatDuration(seconds: Long): String {
        val d = seconds / 86400
        val h = (seconds % 86400) / 3600
        val m = (seconds % 3600) / 60
        val displayMin = if (seconds > 0 && d == 0L && h == 0L && m == 0L) 1L else m

        return when {
            d > 0 -> "${d}d ${h}h ${displayMin}m"
            h > 0 -> "${h}h ${displayMin}m"
            else -> "${displayMin}m"
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopTimerAndAlarm()
        serviceScope.cancel()
        super.onDestroy()
    }
}
