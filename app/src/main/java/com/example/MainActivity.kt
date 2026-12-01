package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.theme.CocBorder
import com.example.ui.theme.CocButtonGreenDark
import com.example.ui.theme.CocElixir
import com.example.ui.theme.CocGold
import com.example.ui.theme.CocGoldDark
import com.example.ui.theme.CocInputBg
import com.example.ui.theme.CocParchmentBg
import com.example.ui.theme.CocStoneBg
import com.example.ui.theme.CocTextGrey
import com.example.ui.theme.CocTextWhite
import com.example.ui.theme.CocWoodCard
import com.example.ui.theme.CocWoodCardLight
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize persistent settings auto-saver
        TimerStateManager.initialize(this)

        if (TimerStateManager.counterLockscreenActive.value) {
            val canPostNotifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            if (canPostNotifications) {
                CounterLockscreenService.startService(this)
            }
        }

        setContent {
            MyApplicationTheme {
                val focusManager = LocalFocusManager.current
                var currentScreen by remember { mutableStateOf("main") }

                if (currentScreen == "settings") {
                    BackHandler {
                        currentScreen = "main"
                    }
                }

                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { focusManager.clearFocus() }
                        ),
                    containerColor = CocStoneBg
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        WoodenHeaderBar(
                            currentScreen = currentScreen,
                            onNavigate = { currentScreen = it }
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (currentScreen == "settings") {
                                SettingsScreenContent()
                            } else {
                                ResearchTimerScreenContent()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WoodenHeaderBar(
    currentScreen: String,
    onNavigate: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .border(3.dp, CocBorder, RoundedCornerShape(0.dp))
            .background(Brush.verticalGradient(colors = listOf(CocWoodCardLight, CocWoodCard))),
        contentAlignment = Alignment.Center
    ) {
        if (currentScreen == "settings") {
            HeaderActionButton(
                label = "◀",
                textColor = CocBorder,
                fontSize = 16.sp,
                testTag = "back_button",
                onClick = { onNavigate("main") },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp)
            )
        }

        val titleText = if (currentScreen == "settings") "SETTINGS" else "RESEARCH TIMER"
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = titleText,
                style = TextStyle(
                    color = CocBorder,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.offset(x = 1.5.dp, y = 1.5.dp)
            )
            Text(
                text = titleText,
                style = TextStyle(
                    color = CocParchmentBg,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
            )
        }

        if (currentScreen == "main") {
            HeaderActionButton(
                label = "⚙️",
                textColor = CocBorder,
                fontSize = 20.sp,
                testTag = "settings_button",
                onClick = { onNavigate("settings") },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
            )
        }
    }
}

@Composable
private fun HeaderActionButton(
    label: String,
    textColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .drawBehind {
                val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                drawRoundRect(color = CocBorder, topLeft = Offset(0f, 4f), size = size, cornerRadius = radius)
                drawRoundRect(color = CocGoldDark, topLeft = Offset(0f, 2f), size = size, cornerRadius = radius)
                drawRoundRect(
                    color = CocGold,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height - 2f),
                    cornerRadius = radius
                )
            }
            .border(2.dp, CocBorder, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize
            )
        )
    }
}

@Composable
fun ResearchTimerScreenContent() {
    val context = LocalContext.current

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    var pendingEnableCounter by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted && pendingEnableCounter) {
            pendingEnableCounter = false
            TimerStateManager.counterLockscreenActive.value = true
            CounterLockscreenService.startService(context)
        } else {
            pendingEnableCounter = false
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val focusManager = LocalFocusManager.current

    // DO NOT DELETE THIS COMMENT: LAST SELECTED TAB PERSISTENCE
    // Backed by SharedPreferences via TimerStateManager so the app reopens on
    // the tab the user left it on, across process death and restarts.
    // DO NOT DELETE THIS COMMENT: INSTANT TAB SWITCH
    // Tab visibility is driven by snapshot State objects read in the layout
    // phase only (see keepSpace). Switching tabs therefore invalidates layout
    // only: neither tab tree recomposes, nothing is disposed, no scroll resets.
    val selectedTabState = TimerStateManager.selectedTab.collectAsState()
    val laboratoryActive = remember { derivedStateOf { selectedTabState.value == "laboratory" } }
    val builderActive = remember { derivedStateOf { selectedTabState.value == "builder" } }
    val counterActive = remember { derivedStateOf { selectedTabState.value == "counter" } }

    // DO NOT DELETE THIS COMMENT: FAST COLD START
    // Only the persisted active tab is composed during the first frame. The
    // other tabs are composed right after the first frame is drawn, so startup
    // stays light while later tab switches remain instant.
    val initialTab = remember { TimerStateManager.selectedTab.value }
    val inactiveTabReady by produceState(false) {
        withFrameNanos { }
        value = true
    }

    val laboratoryScrollState = rememberScrollState()
    val builderScrollState = rememberScrollState()
    val counterScrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { focusManager.clearFocus() }
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ClashPermissionBanner(
                onRequest = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        TabSelector(selectedTabState = selectedTabState)

        // DO NOT DELETE THIS COMMENT: INSTANT TAB SWITCH
        // Stacked content: the active tab is placed on top, inactive tabs are
        // laid out but not placed, so they never draw and never capture touches.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (initialTab == "laboratory" || inactiveTabReady) {
                LaboratoryTabContent(
                    context = context,
                    focusManager = focusManager,
                    scrollState = laboratoryScrollState,
                    isVisible = laboratoryActive,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (initialTab == "builder" || inactiveTabReady) {
                BuilderTabContent(
                    context = context,
                    focusManager = focusManager,
                    scrollState = builderScrollState,
                    isVisible = builderActive,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (initialTab == "counter" || inactiveTabReady) {
                CounterTabContent(
                    context = context,
                    scrollState = counterScrollState,
                    isVisible = counterActive,
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pendingEnableCounter = true
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun TabSelector(selectedTabState: State<String>) {
    val activeTab by selectedTabState

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .border(2.5.dp, CocBorder, RoundedCornerShape(12.dp))
            .background(CocInputBg, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TabPill(
            icon = "🧪",
            label = stringResource(R.string.tab_laboratory),
            selected = activeTab == "laboratory",
            activeColor = CocElixir,
            testTag = "tab_laboratory",
            onClick = { TimerStateManager.selectedTab.value = "laboratory" },
            modifier = Modifier.weight(1f)
        )
        TabPill(
            icon = "🔨",
            label = stringResource(R.string.tab_builder),
            selected = activeTab == "builder",
            activeColor = CocGoldDark,
            testTag = "tab_builder",
            onClick = { TimerStateManager.selectedTab.value = "builder" },
            modifier = Modifier.weight(1f)
        )
        TabPill(
            icon = "🔢",
            label = stringResource(R.string.tab_counter),
            selected = activeTab == "counter",
            activeColor = CocButtonGreenDark,
            testTag = "tab_counter",
            onClick = { TimerStateManager.selectedTab.value = "counter" },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TabPill(
    icon: String,
    label: String,
    selected: Boolean,
    activeColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .testTag(testTag)
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) activeColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(icon, fontSize = 14.sp)
            Text(
                text = label,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    color = if (selected) CocTextWhite else CocTextGrey,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.3.sp
                )
            )
        }
    }
}

// DO NOT DELETE THIS COMMENT: INSTANT TAB SWITCH
// Measures content but skips its placement, drawing and input when hidden, while
// still reserving layout space (similar to View.INVISIBLE). The visibility State
// is read in the layout phase, so changing tabs re-lays out this node without
// recomposing the tab content. Available on every Compose version, unlike
// Modifier.visible() which requires foundation 1.11+.
internal fun Modifier.keepSpace(visible: State<Boolean>): Modifier = this.then(
    Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            if (visible.value) {
                placeable.place(0, 0)
            }
        }
    }
)

@Composable
fun ClashPermissionBanner(onRequest: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(2.5.dp, CocBorder, RoundedCornerShape(8.dp))
            .background(CocWoodCard, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "🔔 Enable Notifications to receive timer alerts and display the Counter on your lock screen!",
                style = TextStyle(
                    color = CocTextWhite,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onRequest,
                colors = ButtonDefaults.buttonColors(containerColor = CocElixir),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(
                    text = "GRANT PERMISSION",
                    style = TextStyle(color = CocTextWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                )
            }
        }
    }
}

@Composable
fun SettingsScreenContent() {
    val gradualVolume by TimerStateManager.gradualVolumeIncrease.collectAsState()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ClashCard(
            modifier = Modifier.fillMaxWidth(),
            isWood = false
        ) {
            Text(
                text = "ALARM OPTION",
                style = TextStyle(
                    color = CocTextGrey,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GRADUALLY INCREASE VOLUME",
                        style = TextStyle(
                            color = CocTextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "When active, the alarm volume will start low and smoothly rise to full volume over 15 seconds.",
                        style = TextStyle(
                            color = CocTextGrey,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                ClashSwitch(
                    checked = gradualVolume,
                    onCheckedChange = { TimerStateManager.gradualVolumeIncrease.value = it },
                    testTag = "gradual_volume_switch"
                )
            }
        }
    }
}
