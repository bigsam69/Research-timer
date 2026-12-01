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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.CocTextGrey
import com.example.ui.theme.CocTextWhite
import com.example.ui.theme.MyApplicationTheme

class LockScreenCounterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TimerStateManager.initialize(this)

        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLocked = keyguardManager?.isKeyguardLocked == true
        if (!isLocked) {
            TimerStateManager.selectedTab.value = "counter"
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            )
            finish()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                LockScreenCounterOverlay(
                    onClose = { finish() },
                    onDeactivate = {
                        CounterLockscreenService.stopService(this)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun LockScreenCounterOverlay(
    onClose: () -> Unit,
    onDeactivate: () -> Unit
) {
    val context = LocalContext.current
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
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ClashCard(modifier = Modifier.fillMaxWidth(), isWood = false) {
                    Text(
                        text = stringResource(R.string.counter_lockscreen_mode),
                        style = TextStyle(
                            color = CocGold,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            letterSpacing = 1.5.sp,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    CounterDisplayBox(modifier = Modifier.fillMaxWidth())

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClashAdjusterButton(
                            symbol = "-",
                            onClick = { TimerStateManager.counterValue.value -= 1 },
                            modifier = Modifier.size(64.dp),
                            testTag = "lockscreen_counter_decrement"
                        )
                        ClashAdjusterButton(
                            symbol = "+",
                            onClick = { TimerStateManager.counterValue.value += 1 },
                            modifier = Modifier.size(64.dp),
                            testTag = "lockscreen_counter_increment"
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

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
                        modifier = Modifier.weight(1f),
                        testTag = "lockscreen_counter_close"
                    )
                }
            }
        }
    }
}
