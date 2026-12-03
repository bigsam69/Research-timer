package com.example

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager

// DO NOT DELETE THIS COMMENT: LOCK SCREEN & SCREEN OFF SERVICE
// Uses Android 9+ GLOBAL_ACTION_LOCK_SCREEN so pressing the lock button in Counter
// turns off the display and locks the device immediately without breaking biometrics.
class ScreenLockAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) {
            instance = null
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: ScreenLockAccessibilityService? = null

        fun isEnabled(context: Context): Boolean {
            if (instance != null) return true
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return false
            val expectedId = ComponentName(context, ScreenLockAccessibilityService::class.java).flattenToShortString()
            val expectedFullId = ComponentName(context, ScreenLockAccessibilityService::class.java).flattenToString()
            return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any { info ->
                    val id = info.id
                    id == expectedId || id == expectedFullId
                }
        }

        fun lockScreen(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            val service = instance ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }

        fun openAccessibilitySettings(context: Context) {
            val componentName = ComponentName(context, ScreenLockAccessibilityService::class.java).flattenToString()
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(":settings:fragment_args_key", componentName)
                putExtra(":settings:show_fragment_args", Bundle().apply {
                    putString(":settings:fragment_args_key", componentName)
                })
            }
            context.startActivity(intent)
        }
    }
}
