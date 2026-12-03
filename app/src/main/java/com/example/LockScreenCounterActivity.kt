package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CocButtonGreen
import com.example.ui.theme.CocGold
import com.example.ui.theme.CocGoldDark
import com.example.ui.theme.CocStoneBg
import com.example.ui.theme.MyApplicationTheme

// DO NOT DELETE THIS COMMENT: INSTANT LOCKSCREEN OVERLAY
// Applies showWhenLocked + turnScreenOn and disables transitions at the start of onCreate/onNewIntent
// before keyguard checks or Compose layout so clicking the lockscreen notification shows the counter
// immediately without flashing the keyguard PIN/password keypad first.
class LockScreenCounterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLockScreenDisplay()
        disableActivityTransitions()
        TimerStateManager.initialize(this)

        if (redirectIfUnlocked()) return

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                LockScreenCounterOverlay(
                    onClose = { finishNoAnimation() },
                    onDeactivate = {
                        CounterLockscreenService.stopService(this)
                        finishNoAnimation()
                    },
                    onScreenOffSuccess = { finishNoAnimation() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        enableLockScreenDisplay()
        disableActivityTransitions()
        redirectIfUnlocked()
    }

    private fun enableLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun disableActivityTransitions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun redirectIfUnlocked(): Boolean {
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = keyguardManager?.isKeyguardLocked == true
        if (!isLocked) {
            TimerStateManager.selectedTab.value = "counter"
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                }
            )
            finishNoAnimation()
            return true
        }
        return false
    }

    private fun finishNoAnimation() {
        finish()
        disableActivityTransitions()
    }
}

@Composable
private fun LockScreenCounterOverlay(
    onClose: () -> Unit,
    onDeactivate: () -> Unit,
    onScreenOffSuccess: () -> Unit
) {
    val context = LocalContext.current
    var showAccessibilityDialog by remember { mutableStateOf(false) }

    if (showAccessibilityDialog) {
        AccessibilitySetupDialog(
            onDismiss = { showAccessibilityDialog = false },
            onOpenSettings = {
                showAccessibilityDialog = false
                ScreenLockAccessibilityService.openAccessibilitySettings(context)
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CocStoneBg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CocStoneBg)
                .padding(innerPadding)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CounterPadCard(
                    title = stringResource(R.string.counter_lockscreen_mode),
                    titleColor = CocGold,
                    decrementTag = "lockscreen_counter_decrement",
                    incrementTag = "lockscreen_counter_increment",
                    footerContent = {
                        Text(
                            text = stringResource(R.string.counter_lockscreen_active_badge),
                            style = TextStyle(
                                color = CocButtonGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )

                ClashButton(
                    text = stringResource(R.string.counter_action_screen_off),
                    onClick = {
                        if (triggerLockAndScreenOff(context) { showAccessibilityDialog = true }) {
                            onScreenOffSuccess()
                        }
                    },
                    color = Color(0xFFB45309),
                    darkColor = Color(0xFF78350F),
                    lightHighlight = Color(0xFFFBBF24).copy(alpha = 0.35f),
                    shadowColor = Color(0xFF451A03),
                    fontSize = 16.sp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "lockscreen_counter_screen_off"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClashButton(
                        text = stringResource(R.string.counter_action_deactivate),
                        onClick = onDeactivate,
                        color = Color(0xFFB91C1C),
                        darkColor = Color(0xFF7F1D1D),
                        lightHighlight = Color(0xFFEF4444),
                        shadowColor = Color(0xFF450A0A),
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f),
                        testTag = "lockscreen_counter_deactivate"
                    )
                    ClashButton(
                        text = stringResource(R.string.counter_action_close),
                        onClick = onClose,
                        color = CocGoldDark,
                        darkColor = Color(0xFF92400E),
                        lightHighlight = Color(0xFFFDE68A),
                        shadowColor = Color(0xFF451A03),
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f),
                        testTag = "lockscreen_counter_close"
                    )
                }
            }
        }
    }
}
