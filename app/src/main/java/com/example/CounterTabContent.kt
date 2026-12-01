package com.example

import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CocButtonGreen
import com.example.ui.theme.CocGold
import com.example.ui.theme.CocInputBg
import com.example.ui.theme.CocInputBorder
import com.example.ui.theme.CocTextGrey
import com.example.ui.theme.CocTextWhite

@Composable
fun CounterTabContent(
    context: Context,
    scrollState: ScrollState,
    isVisible: State<Boolean>,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLockscreenActive by TimerStateManager.counterLockscreenActive.collectAsState()

    Column(
        modifier = modifier
            .keepSpace(isVisible)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ClashCard(
            modifier = Modifier.fillMaxWidth(),
            isWood = false
        ) {
            Text(
                text = stringResource(R.string.counter_title),
                style = TextStyle(
                    color = CocTextGrey,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            )

            CounterDisplayBox(modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClashAdjusterButton(
                    symbol = "-",
                    onClick = { TimerStateManager.counterValue.value -= 1 },
                    modifier = Modifier.size(64.dp),
                    testTag = "counter_decrement"
                )
                ClashAdjusterButton(
                    symbol = "+",
                    onClick = { TimerStateManager.counterValue.value += 1 },
                    modifier = Modifier.size(64.dp),
                    testTag = "counter_increment"
                )
            }
        }

        ClashCard(
            modifier = Modifier.fillMaxWidth(),
            isWood = false
        ) {
            Text(
                text = stringResource(R.string.counter_lockscreen_mode),
                style = TextStyle(
                    color = CocTextGrey,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.counter_lockscreen_switch_title),
                        style = TextStyle(
                            color = CocTextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.counter_lockscreen_switch_desc),
                        style = TextStyle(
                            color = CocTextGrey,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                ClashSwitch(
                    checked = isLockscreenActive,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (hasNotificationPermission) {
                                TimerStateManager.counterLockscreenActive.value = true
                                CounterLockscreenService.startService(context)
                            } else {
                                onRequestNotificationPermission()
                            }
                        } else {
                            TimerStateManager.counterLockscreenActive.value = false
                            CounterLockscreenService.stopService(context)
                        }
                    },
                    testTag = "counter_lockscreen_switch"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isLockscreenActive) CocButtonGreen else CocTextGrey.copy(alpha = 0.4f))
                )
                Text(
                    text = if (isLockscreenActive) {
                        stringResource(R.string.counter_lockscreen_active_badge)
                    } else {
                        stringResource(R.string.counter_lockscreen_inactive_badge)
                    },
                    style = TextStyle(
                        color = if (isLockscreenActive) CocButtonGreen else CocTextGrey,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp
                    )
                )
            }

            if (!hasNotificationPermission) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.counter_permission_needed),
                    style = TextStyle(
                        color = CocGold,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                )
            }
        }
    }
}

@Composable
fun CounterDisplayBox(modifier: Modifier = Modifier) {
    val count by TimerStateManager.counterValue.collectAsState()
    Box(
        modifier = modifier
            .border(2.dp, CocInputBorder, RoundedCornerShape(12.dp))
            .background(CocInputBg, RoundedCornerShape(12.dp))
            .padding(vertical = 20.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            style = TextStyle(
                color = CocGold,
                fontWeight = FontWeight.Black,
                fontSize = 48.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.testTag("counter_value_text")
        )
    }
}
