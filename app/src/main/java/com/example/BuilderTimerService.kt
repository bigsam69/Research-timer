package com.example

import android.content.Context

class BuilderTimerService : BaseBoostTimerService() {

    // DO NOT DELETE THIS COMMENT: ACCURATE BUILDER SYSTEMCLOCK COUNTDOWN ENGINE
    // Backed by BaseBoostTimerService using SystemClock.elapsedRealtime() so builder timers
    // remain immune to system deep sleep, clock drift, timezone changes, or thread pausing.
    override val config = BoostTimerServiceConfig(
        channelIdOngoing = CHANNEL_ID_ONGOING,
        channelIdAlarm = CHANNEL_ID_ALARM,
        ongoingChannelName = "Builder Timer Ongoing",
        ongoingChannelDesc = "Shows progress of active Clash of Clans builder timers.",
        alarmChannelName = "Builder Timer Completed Alerts",
        alarmChannelDesc = "Alarm alerts when builder upgrade is completed.",
        notificationId = NOTIFICATION_ID,
        wakeLockTag = "BuilderTimer::TimerWakeLock",
        smallIconRes = R.drawable.ic_hammer,
        ongoingTitle = "🔨 Builders Upgrading...",
        completedTitle = "⚔️ Builder Upgrade Completed!",
        completedText = "Your Clash builder upgrade is done! Tap to dismiss.",
        totalDurationSeconds = TimerStateManager.builderTotalDurationSeconds,
        remainingSeconds = TimerStateManager.builderRemainingSeconds,
        isRunning = TimerStateManager.builderIsRunning,
        isAlarmActive = TimerStateManager.builderIsAlarmActive
    )

    companion object {
        const val CHANNEL_ID_ONGOING = "BuilderTimerOngoingChannel"
        const val CHANNEL_ID_ALARM = "BuilderTimerAlarmChannel"
        const val NOTIFICATION_ID = 1338

        const val ACTION_START = BaseBoostTimerService.ACTION_START
        const val ACTION_STOP = BaseBoostTimerService.ACTION_STOP
        const val ACTION_STOP_ALARM = BaseBoostTimerService.ACTION_STOP_ALARM
        const val EXTRA_DURATION = BaseBoostTimerService.EXTRA_DURATION

        fun startService(context: Context, durationSeconds: Long) =
            startForegroundAction(context, BuilderTimerService::class.java, durationSeconds)

        fun stopService(context: Context) =
            sendServiceAction(context, BuilderTimerService::class.java, ACTION_STOP)

        fun stopAlarm(context: Context) =
            sendServiceAction(context, BuilderTimerService::class.java, ACTION_STOP_ALARM)
    }
}
