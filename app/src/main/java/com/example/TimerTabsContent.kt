package com.example

import android.content.Context
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CocBorder
import com.example.ui.theme.CocButtonGreen
import com.example.ui.theme.CocButtonGreenBorder
import com.example.ui.theme.CocButtonGreenDark
import com.example.ui.theme.CocElixir
import com.example.ui.theme.CocElixirLight
import com.example.ui.theme.CocGold
import com.example.ui.theme.CocInputBg
import com.example.ui.theme.CocInputBorder
import com.example.ui.theme.CocTextGrey
import com.example.ui.theme.CocTextWhite
import com.example.ui.theme.CocWoodCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

@Immutable
private data class TimerTabSpec(
    val durationCardTitle: String,
    val offsetHelperText: String,
    val emptyDurationText: String,
    val ratioLabel: String,
    val speedFactor: Long,
    val inputDays: MutableStateFlow<String>,
    val inputHours: MutableStateFlow<String>,
    val inputOffsetMinutes: MutableStateFlow<String>,
    val activeTitle: String,
    val activeTitleColor: Color,
    val progressLabel: String,
    val totalDuration: StateFlow<Long>,
    val remaining: StateFlow<Long>,
    val isRunning: StateFlow<Boolean>,
    val isAlarmActive: StateFlow<Boolean>,
    val buttonColor: Color,
    val buttonDarkColor: Color,
    val buttonLightHighlight: Color,
    val buttonShadowColor: Color,
    val tagPrefix: String,
    val onStart: (Context, Long) -> Unit,
    val onStop: (Context) -> Unit,
    val onStopAlarm: (Context) -> Unit,
    val animationContent: @Composable (Boolean) -> Unit
)

private val LaboratorySpec = TimerTabSpec(
    durationCardTitle = "LABORATORY DURATION",
    offsetHelperText = "The alarm will go off this many minutes before research completion so you can prepare your next upgrade.",
    emptyDurationText = "PLEASE ENTER RESEARCH DURATION",
    ratioLabel = "1/24x",
    speedFactor = 24L,
    inputDays = TimerStateManager.researchInputDays,
    inputHours = TimerStateManager.researchInputHours,
    inputOffsetMinutes = TimerStateManager.researchInputOffsetMinutes,
    activeTitle = "ACTIVE RESEARCH",
    activeTitleColor = Color(0xFF93C5FD),
    progressLabel = "ACTIVE RESEARCH PROGRESS",
    totalDuration = TimerStateManager.researchTotalDurationSeconds,
    remaining = TimerStateManager.researchRemainingSeconds,
    isRunning = TimerStateManager.researchIsRunning,
    isAlarmActive = TimerStateManager.researchIsAlarmActive,
    buttonColor = CocButtonGreen,
    buttonDarkColor = CocButtonGreenDark,
    buttonLightHighlight = Color.White.copy(alpha = 0.25f),
    buttonShadowColor = CocButtonGreenBorder,
    tagPrefix = "",
    onStart = { ctx, secs -> TimerService.startService(ctx, secs) },
    onStop = { ctx -> TimerService.stopService(ctx) },
    onStopAlarm = { ctx -> TimerService.stopAlarm(ctx) },
    animationContent = { active -> ElixirBubblesAnimation(isRunning = active) }
)

private val BuilderSpec = TimerTabSpec(
    durationCardTitle = "BUILDER UPGRADE DURATION",
    offsetHelperText = "The alarm will go off this many minutes before builder completion so you can prepare your next upgrade.",
    emptyDurationText = "PLEASE ENTER BUILDER DURATION",
    ratioLabel = "1/10x",
    speedFactor = 10L,
    inputDays = TimerStateManager.builderInputDays,
    inputHours = TimerStateManager.builderInputHours,
    inputOffsetMinutes = TimerStateManager.builderInputOffsetMinutes,
    activeTitle = "ACTIVE BUILDER TIMER",
    activeTitleColor = CocGold,
    progressLabel = "ACTIVE BUILDER PROGRESS",
    totalDuration = TimerStateManager.builderTotalDurationSeconds,
    remaining = TimerStateManager.builderRemainingSeconds,
    isRunning = TimerStateManager.builderIsRunning,
    isAlarmActive = TimerStateManager.builderIsAlarmActive,
    buttonColor = Color(0xFFE5941A),
    buttonDarkColor = Color(0xFFB56F0E),
    buttonLightHighlight = Color(0xFFFCD34D),
    buttonShadowColor = Color(0xFF78350F),
    tagPrefix = "builder_",
    onStart = { ctx, secs -> BuilderTimerService.startService(ctx, secs) },
    onStop = { ctx -> BuilderTimerService.stopService(ctx) },
    onStopAlarm = { ctx -> BuilderTimerService.stopAlarm(ctx) },
    animationContent = { active -> BuilderHammerAnimation(isRunning = active) }
)

@Composable
fun LaboratoryTabContent(
    context: Context,
    focusManager: androidx.compose.ui.focus.FocusManager,
    scrollState: ScrollState,
    isVisible: State<Boolean>,
    modifier: Modifier = Modifier
) {
    // DO NOT DELETE THIS COMMENT: CLASH RESEARCH TIME MATHEMATICAL FORMULA
    // Laboratory boost speed ratio is 24x. Clamps short demo timers under 10 seconds to exactly 10 seconds.
    BoostTimerTabContent(
        spec = LaboratorySpec,
        context = context,
        focusManager = focusManager,
        scrollState = scrollState,
        isVisible = isVisible,
        modifier = modifier
    )
}

@Composable
fun BuilderTabContent(
    context: Context,
    focusManager: androidx.compose.ui.focus.FocusManager,
    scrollState: ScrollState,
    isVisible: State<Boolean>,
    modifier: Modifier = Modifier
) {
    // DO NOT DELETE THIS COMMENT: CLASH BUILDER TIME MATHEMATICAL FORMULA
    // Builder boost speed ratio is 10x. Clamps short demo timers under 10 seconds to exactly 10 seconds.
    BoostTimerTabContent(
        spec = BuilderSpec,
        context = context,
        focusManager = focusManager,
        scrollState = scrollState,
        isVisible = isVisible,
        modifier = modifier
    )
}

@Composable
private fun BoostTimerTabContent(
    spec: TimerTabSpec,
    context: Context,
    focusManager: androidx.compose.ui.focus.FocusManager,
    scrollState: ScrollState,
    isVisible: State<Boolean>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .keepSpace(isVisible)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val inputDaysStr by spec.inputDays.collectAsState()
        val inputHoursStr by spec.inputHours.collectAsState()
        val inputOffsetMinutesStr by spec.inputOffsetMinutes.collectAsState()

        val daysVal = inputDaysStr.toLongOrNull() ?: 0L
        val hoursVal = inputHoursStr.toLongOrNull() ?: 0L
        val totalInputSeconds = (daysVal * 24L * 3600L) + (hoursVal * 3600L)
        val boostedSeconds = totalInputSeconds / spec.speedFactor
        val offsetMinVal = inputOffsetMinutesStr.toLongOrNull() ?: 0L
        val quickTimerDurationSeconds = boostedSeconds - (offsetMinVal * 60L)
        val finalTimerDuration = if (quickTimerDurationSeconds <= 0L) 10L else quickTimerDurationSeconds

        ActiveTimerSection(spec = spec, context = context, isVisible = isVisible)

        ClashCard(modifier = Modifier.fillMaxWidth(), isWood = false) {
            Text(
                text = spec.durationCardTitle,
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DurationUnitColumn(
                    value = inputDaysStr,
                    label = "DAYS",
                    maxVal = 99L,
                    onValueChange = { spec.inputDays.value = it },
                    fieldTag = "${spec.tagPrefix}input_days",
                    subTag = "${spec.tagPrefix}sub_day",
                    addTag = "${spec.tagPrefix}add_day",
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = ":",
                    style = TextStyle(
                        color = CocTextWhite,
                        fontWeight = FontWeight.Black,
                        fontSize = 28.sp
                    ),
                    modifier = Modifier.padding(bottom = 44.dp)
                )

                DurationUnitColumn(
                    value = inputHoursStr,
                    label = "HOURS",
                    maxVal = 23L,
                    onValueChange = { spec.inputHours.value = it },
                    fieldTag = "${spec.tagPrefix}input_hours",
                    subTag = "${spec.tagPrefix}sub_hour",
                    addTag = "${spec.tagPrefix}add_hour",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        ClashCard(modifier = Modifier.fillMaxWidth(), isWood = false) {
            Text(
                text = "ALARM OFFSET MINUTES",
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
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClashAdjusterButton(
                    symbol = "-",
                    onClick = {
                        val current = inputOffsetMinutesStr.toLongOrNull() ?: 0L
                        spec.inputOffsetMinutes.value = maxOf(0L, current - 1L).toString()
                    },
                    testTag = "${spec.tagPrefix}sub_offset"
                )

                Spacer(modifier = Modifier.width(16.dp))

                Box(modifier = Modifier.width(120.dp)) {
                    ClashTextField(
                        value = inputOffsetMinutesStr,
                        onValueChange = { spec.inputOffsetMinutes.value = it },
                        label = "MINUTES",
                        testTag = "${spec.tagPrefix}input_offset"
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                ClashAdjusterButton(
                    symbol = "+",
                    onClick = {
                        val current = inputOffsetMinutesStr.toLongOrNull() ?: 0L
                        spec.inputOffsetMinutes.value = minOf(1440L, current + 1L).toString()
                    },
                    testTag = "${spec.tagPrefix}add_offset"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = spec.offsetHelperText,
                style = TextStyle(
                    color = CocTextGrey,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        MagicScrollCard(
            efficiencyGainFormatted = formatCalculatedTime(boostedSeconds),
            ratioLabel = spec.ratioLabel
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val hasValidDuration = totalInputSeconds > 0L
            val buttonSubtext = if (hasValidDuration) {
                "NEW TIME - ${inputOffsetMinutesStr}M (${formatCalculatedTime(quickTimerDurationSeconds)})"
            } else {
                spec.emptyDurationText
            }

            ClashButton(
                text = "QUICK SET TIMER",
                subText = buttonSubtext,
                onClick = {
                    focusManager.clearFocus()
                    spec.onStart(context, finalTimerDuration)
                },
                enabled = hasValidDuration,
                modifier = Modifier.fillMaxWidth(),
                testTag = "${spec.tagPrefix}start_timer_action",
                color = spec.buttonColor,
                darkColor = spec.buttonDarkColor,
                lightHighlight = spec.buttonLightHighlight,
                shadowColor = spec.buttonShadowColor
            )

            if (quickTimerDurationSeconds <= 0L && hasValidDuration) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, CocInputBorder, RoundedCornerShape(8.dp))
                        .background(CocInputBg, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "ℹ️ Boosted duration is short. The timer has been clamped to 10 seconds for convenient demonstration.",
                        style = TextStyle(
                            color = CocTextGrey,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationUnitColumn(
    value: String,
    label: String,
    maxVal: Long,
    onValueChange: (String) -> Unit,
    fieldTag: String,
    subTag: String,
    addTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ClashTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            testTag = fieldTag
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ClashAdjusterButton(
                symbol = "-",
                onClick = {
                    val current = value.toLongOrNull() ?: 0L
                    onValueChange(maxOf(0L, current - 1L).toString())
                },
                testTag = subTag
            )
            ClashAdjusterButton(
                symbol = "+",
                onClick = {
                    val current = value.toLongOrNull() ?: 0L
                    onValueChange(minOf(maxVal, current + 1L).toString())
                },
                testTag = addTag
            )
        }
    }
}

@Composable
private fun ActiveTimerSection(
    spec: TimerTabSpec,
    context: Context,
    isVisible: State<Boolean>
) {
    val totalDurationSeconds by spec.totalDuration.collectAsState()
    val isRunning by spec.isRunning.collectAsState()
    val isAlarmActive by spec.isAlarmActive.collectAsState()

    // DO NOT DELETE THIS COMMENT: INSTANT TAB SWITCH
    // AnimatedVisibility with default spring animations causes ~1s delay on tab switch.
    // Use simple if condition for instant, responsive UI.
    if (isRunning || isAlarmActive) {
        ActiveTimerPanel(
            spec = spec,
            isRunning = isRunning && isVisible.value,
            isAlarmActive = isAlarmActive,
            totalDurationSeconds = totalDurationSeconds,
            onCancelClick = { spec.onStop(context) },
            onDismissAlarmClick = { spec.onStopAlarm(context) }
        )
    }
}

@Composable
private fun ActiveTimerPanel(
    spec: TimerTabSpec,
    isRunning: Boolean,
    isAlarmActive: Boolean,
    totalDurationSeconds: Long,
    onCancelClick: () -> Unit,
    onDismissAlarmClick: () -> Unit
) {
    val dismissTag = if (spec.tagPrefix.isEmpty()) "dismiss_alarm_overlay" else "dismiss_${spec.tagPrefix}alarm_overlay"
    val cancelTag = if (spec.tagPrefix.isEmpty()) "cancel_timer_overlay" else "cancel_${spec.tagPrefix}timer_overlay"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.25f),
                    topLeft = Offset(0f, 6f),
                    size = size,
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
            }
            .border(2.dp, CocInputBorder, RoundedCornerShape(12.dp))
            .background(CocInputBg, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulsingIndicator(isAlarmActive = isAlarmActive)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isAlarmActive) "ALARM ACTIVE" else spec.activeTitle,
                        style = TextStyle(
                            color = if (isAlarmActive) Color.Red else spec.activeTitleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RemainingTimeText(remaining = spec.remaining, modifier = Modifier.fillMaxWidth())

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                ) {
                    if (isAlarmActive) {
                        ClashButton(
                            text = "DISMISS",
                            onClick = onDismissAlarmClick,
                            color = Color(0xFFE5941A),
                            darkColor = Color(0xFFB56F0E),
                            lightHighlight = Color(0xFFFCD34D),
                            shadowColor = Color(0xFF78350F),
                            modifier = Modifier.weight(1f).height(44.dp),
                            testTag = dismissTag
                        )
                    }

                    ClashButton(
                        text = "STOP",
                        onClick = onCancelClick,
                        color = Color(0xFFB91C1C),
                        darkColor = Color(0xFF7F1D1D),
                        lightHighlight = Color(0xFFEF4444),
                        shadowColor = Color(0xFF450A0A),
                        modifier = Modifier.weight(1f).height(44.dp),
                        testTag = cancelTag
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                contentAlignment = Alignment.Center
            ) {
                spec.animationContent(isRunning && !isAlarmActive)
            }

            Spacer(modifier = Modifier.height(8.dp))

            ClashProgress(
                remaining = spec.remaining,
                totalDurationSeconds = totalDurationSeconds,
                label = spec.progressLabel
            )
        }
    }
}

@Composable
fun BuilderHammerAnimation(isRunning: Boolean) {
    var hammerRotation by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isRunning) {
        if (!isRunning) {
            hammerRotation = 0f
            return@LaunchedEffect
        }
        var goingDown = true
        while (true) {
            hammerRotation = if (goingDown) -35f else 0f
            goingDown = !goingDown
            delay(400)
        }
    }

    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .background(CocWoodCard)
            .border(3.dp, CocBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.graphicsLayer(
                rotationZ = hammerRotation,
                transformOrigin = TransformOrigin(0.3f, 0.7f)
            ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "🔨", fontSize = 36.sp)
        }
    }
}

@Composable
fun PulsingIndicator(isAlarmActive: Boolean, modifier: Modifier = Modifier) {
    var pulseAlpha by remember { mutableFloatStateOf(0.3f) }

    LaunchedEffect(isAlarmActive) {
        if (!isAlarmActive) {
            pulseAlpha = 1.0f
            return@LaunchedEffect
        }
        var rising = true
        while (true) {
            pulseAlpha = if (rising) 1.0f else 0.3f
            rising = !rising
            delay(800)
        }
    }

    Box(
        modifier = modifier
            .size(10.dp)
            .drawBehind {
                drawCircle(
                    color = (if (isAlarmActive) Color.Red else Color(0xFF60A5FA)).copy(
                        alpha = pulseAlpha
                    )
                )
            }
    )
}

@Composable
fun ElixirBubblesAnimation(isRunning: Boolean) {
    val circlePath = remember { Path() }
    val wavePath = remember { Path() }
    var waveShift by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        while (true) {
            waveShift = ((waveShift + 0.08f) % (2 * Math.PI)).toFloat()
            delay(40)
        }
    }

    Canvas(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .background(CocWoodCard)
            .border(3.dp, CocBorder, CircleShape)
    ) {
        circlePath.reset()
        circlePath.addOval(Rect(Offset.Zero, size))

        clipPath(circlePath) {
            val fluidHeight = size.height * 0.7f
            wavePath.reset()
            wavePath.moveTo(0f, size.height)
            wavePath.lineTo(0f, size.height - fluidHeight)

            val steps = 12
            for (i in 0..steps) {
                val x = (i.toFloat() / steps) * size.width
                val angle = (i.toFloat() / steps) * 2 * Math.PI.toFloat() + waveShift
                val y = size.height - fluidHeight + (kotlin.math.sin(angle.toDouble()).toFloat() * 5f)
                wavePath.lineTo(x, y)
            }
            wavePath.lineTo(size.width, size.height)
            wavePath.close()

            drawPath(wavePath, color = CocElixir)

            if (isRunning) {
                val wave = waveShift
                val scale1 = 0.5f + ((((1.5f + wave) % 1f)) * 0.7f)
                drawCircle(
                    color = CocElixirLight,
                    radius = 8f * scale1,
                    center = Offset(
                        size.width * 0.3f,
                        size.height - 20f + ((((3f + wave * 2f) % 1f)) * -80f)
                    )
                )
                drawCircle(
                    color = CocTextWhite,
                    radius = 12f * (scale1 * 0.8f),
                    center = Offset(
                        size.width * 0.6f,
                        size.height - 40f + ((((1f + wave * 2.5f) % 1f)) * -90f)
                    )
                )
            }
        }
    }
}

// DO NOT DELETE THIS COMMENT: SCOPED COUNTDOWN TEXT
// Collects the countdown flow inside this tiny composable, so each per-second
// tick recomposes only this Text instead of the whole active timer panel.
@Composable
private fun RemainingTimeText(remaining: StateFlow<Long>, modifier: Modifier = Modifier) {
    val seconds by remaining.collectAsState()
    Text(
        text = formatSeconds(seconds),
        style = TextStyle(
            color = CocTextWhite,
            fontWeight = FontWeight.Black,
            fontSize = 36.sp,
            letterSpacing = (-0.5).sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        ),
        modifier = modifier
    )
}

private fun formatSeconds(seconds: Long): String {
    val d = seconds / 86400
    val h = (seconds % 86400) / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (d > 0) {
        "${d}d ${h}h ${m}m ${s}s"
    } else if (h > 0) {
        "${h}h ${m}m ${s}s"
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}

private fun formatCalculatedTime(seconds: Long): String {
    if (seconds <= 0L) return "0s"
    val d = seconds / 86400L
    val h = (seconds % 86400L) / 3600L
    val m = (seconds % 3600L) / 60L
    val s = seconds % 60L

    val list = mutableListOf<String>()
    if (d > 0) list.add("${d}d")
    if (h > 0) list.add("${h}h")
    if (m > 0) list.add("${m}m")
    if (s > 0 || list.isEmpty()) list.add("${s}s")

    return list.joinToString(" ")
}
