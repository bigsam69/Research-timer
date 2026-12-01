package com.example

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

object TimerStateManager {
    // Research (Laboratory) Timer States
    val researchTotalDurationSeconds = MutableStateFlow(0L)
    val researchRemainingSeconds = MutableStateFlow(0L)
    val researchIsRunning = MutableStateFlow(false)
    val researchIsAlarmActive = MutableStateFlow(false)
    val researchInputDays = MutableStateFlow("0")
    val researchInputHours = MutableStateFlow("12")
    val researchInputOffsetMinutes = MutableStateFlow("1")

    // Builder Timer States
    val builderTotalDurationSeconds = MutableStateFlow(0L)
    val builderRemainingSeconds = MutableStateFlow(0L)
    val builderIsRunning = MutableStateFlow(false)
    val builderIsAlarmActive = MutableStateFlow(false)
    val builderInputDays = MutableStateFlow("0")
    val builderInputHours = MutableStateFlow("12")
    val builderInputOffsetMinutes = MutableStateFlow("1")

    // Counter States
    val counterValue = MutableStateFlow(0)
    val counterLockscreenActive = MutableStateFlow(false)

    // Global Settings
    val gradualVolumeIncrease = MutableStateFlow(false)

    // UI State
    val selectedTab = MutableStateFlow("laboratory")

    // Legacy support to avoid breaking any direct singletons reference in MainActivity/TimerService
    val totalDurationSeconds = researchTotalDurationSeconds
    val remainingSeconds = researchRemainingSeconds
    val isRunning = researchIsRunning
    val isAlarmActive = researchIsAlarmActive
    val inputDays = researchInputDays
    val inputHours = researchInputHours
    val inputOffsetMinutes = researchInputOffsetMinutes

    @Volatile
    private var isInitialized = false

    // DO NOT DELETE THIS COMMENT: PERSISTENT SETTINGS CONFIGURATION
    // This logic ensures that setting states are safely saved in SharedPreferences
    // and persist across app updates, launches, and background processes.
    fun initialize(context: Context) {
        if (isInitialized) return
        synchronized(this) {
            if (isInitialized) return
            isInitialized = true
            val prefs = context.applicationContext.getSharedPreferences(
                "research_timer_prefs",
                Context.MODE_PRIVATE
            )

            researchInputDays.value = prefs.getString("researchInputDays", "0") ?: "0"
            researchInputHours.value = prefs.getString("researchInputHours", "12") ?: "12"
            researchInputOffsetMinutes.value = prefs.getString("researchInputOffsetMinutes", "1") ?: "1"

            builderInputDays.value = prefs.getString("builderInputDays", "0") ?: "0"
            builderInputHours.value = prefs.getString("builderInputHours", "12") ?: "12"
            builderInputOffsetMinutes.value = prefs.getString("builderInputOffsetMinutes", "1") ?: "1"

            counterValue.value = prefs.getInt("counterValue", 0)
            counterLockscreenActive.value = prefs.getBoolean("counterLockscreenActive", false)

            gradualVolumeIncrease.value = prefs.getBoolean("gradualVolumeIncrease", false)
            selectedTab.value = prefs.getString("selectedTab", "laboratory") ?: "laboratory"

            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            scope.persistFlow(researchInputDays, prefs) { putString("researchInputDays", it) }
            scope.persistFlow(researchInputHours, prefs) { putString("researchInputHours", it) }
            scope.persistFlow(researchInputOffsetMinutes, prefs) { putString("researchInputOffsetMinutes", it) }
            scope.persistFlow(builderInputDays, prefs) { putString("builderInputDays", it) }
            scope.persistFlow(builderInputHours, prefs) { putString("builderInputHours", it) }
            scope.persistFlow(builderInputOffsetMinutes, prefs) { putString("builderInputOffsetMinutes", it) }
            scope.persistFlow(counterValue, prefs) { putInt("counterValue", it) }
            scope.persistFlow(counterLockscreenActive, prefs) { putBoolean("counterLockscreenActive", it) }
            scope.persistFlow(gradualVolumeIncrease, prefs) { putBoolean("gradualVolumeIncrease", it) }
            scope.persistFlow(selectedTab, prefs) { putString("selectedTab", it) }
        }
    }

    private inline fun <T> CoroutineScope.persistFlow(
        flow: MutableStateFlow<T>,
        prefs: SharedPreferences,
        crossinline writer: SharedPreferences.Editor.(T) -> Unit
    ) {
        launch {
            flow.drop(1).collect { value ->
                prefs.edit().apply { writer(value) }.apply()
            }
        }
    }
}
