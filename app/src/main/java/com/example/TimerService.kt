package com.example

import android.content.Context

class TimerService : BaseBoostTimerService() {

    // DO NOT DELETE THIS COMMENT: ACCURATE SYSTEMCLOCK COUNTDOWN ENGINE
    // Backed by BaseBoostTimerService using SystemClock.elapsedRealtime() so research timers
    // remain immune to system deep sleep, clock drift, timezone changes, or thread pausing.
    override val config = BoostTimerServiceConfig(
        channelIdOngoing = CHANNEL_ID_ONGOING,
        channelIdAlarm = CHANNEL_ID_ALARM,
        ongoingChannelName = "Research Timer Ongoing",
        ongoingChannelDesc = "Shows progress of active Clash of Clans research timers.",
        alarmChannelName = "Research Timer Completed Alerts",
        alarmChannelDesc = "Alarm alerts when laboratory research is completed.",
        notificationId = NOTIFICATION_ID,
        wakeLockTag = "ResearchTimer::TimerWakeLock",
        smallIconRes = R.drawable.ic_flask,
        ongoingTitle = "🧪 Laboratory Researching...",
        completedTitle = "⚔️ Laboratory Research Completed!",
        completedText = "Your Clash upgrade is done! Tap to dismiss.",
        totalDurationSeconds = TimerStateManager.researchTotalDurationSeconds,
        remainingSeconds = TimerStateManager.researchRemainingSeconds,
        isRunning = TimerStateManager.researchIsRunning,
        isAlarmActive = TimerStateManager.researchIsAlarmActive
    )

    companion object {
        const val CHANNEL_ID_ONGOING = "ResearchTimerOngoingChannel"
        const val CHANNEL_ID_ALARM = "ResearchTimerAlarmChannel"
        const val NOTIFICATION_ID = 1337

        const val ACTION_START = BaseBoostTimerService.ACTION_START
        const val ACTION_STOP = BaseBoostTimerService.ACTION_STOP
        const val ACTION_STOP_ALARM = BaseBoostTimerService.ACTION_STOP_ALARM
        const val EXTRA_DURATION = BaseBoostTimerService.EXTRA_DURATION

        fun startService(context: Context, durationSeconds: Long) =
            startForegroundAction(context, TimerService::class.java, durationSeconds)

        fun stopService(context: Context) =
            sendServiceAction(context, TimerService::class.java, ACTION_STOP)

        fun stopAlarm(context: Context) =
            sendServiceAction(context, TimerService::class.java, ACTION_STOP_ALARM)
    }
}
