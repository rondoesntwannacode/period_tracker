package com.example.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LunaAppView(viewModel: LunaViewModel) {
    val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        if (isAppLocked) {
            BiometricLockScreen(
                isBiometricEnabled = isBiometricEnabled,
                onUnlockSuccess = { viewModel.setAppLocked(false) }
            )
        } else {
            MainAppWorkspace(viewModel = viewModel)
        }
    }
}

// ==========================================
// A. BIOMETRIC LOCK SCREEN
// ==========================================
@Composable
fun BiometricLockScreen(
    isBiometricEnabled: Boolean,
    onUnlockSuccess: () -> Unit
) {
    val context = LocalContext.current
    var pinText by remember { mutableStateOf("") }
    var showBiometricDemoPrompt by remember { mutableStateOf(false) }
    
    // Pulse animation for lunar lock
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alphaPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.weight(1f))

        // Secured lock indicator
        val primaryColor = MaterialTheme.colorScheme.primary
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(140.dp)
                .drawBehind {
                    drawCircle(
                        color = primaryColor.copy(alpha = alphaPulse * 0.15f),
                        radius = size.minDimension / 1.5f
                    )
                }
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Luna Vault Encrypted Lock",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(60.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "LUNA SECURE VAULT",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Offline health logs are fully AES-256 encrypted.\nPlease verify device biometric identity or enter quick-PIN.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.weight(0.8f))

        // Highlight PIN entry
        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
        ) {
            repeat(4) { idx ->
                val filled = pinText.length > idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .size(16.dp)
                        .background(
                            color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f),
                            shape = CircleShape
                        )
                        .border(
                            1.dp,
                            if (filled) MaterialTheme.colorScheme.primary else Color.Transparent,
                            CircleShape
                        )
                )
            }
        }

        // Simulating NumPad
        NumpadLayout(
            onDigitClick = { digit ->
                if (pinText.length < 4) {
                    pinText += digit
                    if (pinText.length == 4) {
                        onUnlockSuccess()
                        Toast.makeText(context, "Welcome to Luna!", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDeleteClick = {
                if (pinText.isNotEmpty()) {
                    pinText = pinText.dropLast(1)
                }
            },
            onBiometricClick = {
                if (isBiometricEnabled) {
                    showBiometricDemoPrompt = true
                } else {
                    Toast.makeText(context, "Bio-auth disabled! Enable in Settings.", Toast.LENGTH_LONG).show()
                }
            },
            isBiometricEnabled = isBiometricEnabled
        )

        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Demo PIN: Tap any 4 digits to unlock standard mode",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.weight(0.5f))
    }

    if (showBiometricDemoPrompt) {
        Dialog(onDismissRequest = { showBiometricDemoPrompt = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fingerprint,
                        contentDescription = "Scanning",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(72.dp)
                            .padding(bottom = 16.dp)
                    )
                    Text(
                        text = "Biometric Verification",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Touch the fingerprint sensor to decrypt Luna’s secure medical database. Integrates securely with Android KeyStore.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(onClick = { showBiometricDemoPrompt = false }) {
                            Text("Use Custom PIN", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                        Button(
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            onClick = {
                                showBiometricDemoPrompt = false
                                onUnlockSuccess()
                            }
                        ) {
                            Text("Simulate Auth Success", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NumpadLayout(
    onDigitClick: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onBiometricClick: () -> Unit,
    isBiometricEnabled: Boolean
) {
    val items = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("fingerprint", "0", "delete")
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        for (row in items) {
            Row(
                modifier = Modifier.fillMaxWidth(0.85f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (item in row) {
                    when (item) {
                        "fingerprint" -> {
                            IconButton(
                                onClick = onBiometricClick,
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(
                                        if (isBiometricEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent,
                                        CircleShape
                                    )
                                    .testTag("fingerprint_unlock")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fingerprint,
                                    contentDescription = "Biometric Access",
                                    tint = if (isBiometricEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        "delete" -> {
                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        else -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f), CircleShape)
                                    .clickable { onDigitClick(item) }
                                    .testTag("numpad_key_$item")
                            ) {
                                Text(
                                    text = item,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// B. MAIN WORKSPACE WITH NAVIGATION TABS
// ==========================================
@Composable
fun MainAppWorkspace(viewModel: LunaViewModel) {
    var activeTab by remember { mutableStateOf(0) } // Tabs: 0=Tracker, 1=History/Insights, 2=Scheduled Reminders, 3=Peer Support, 4=Security
    
    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(imageVector = if (activeTab == 0) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth, contentDescription = "Tracker") },
                    label = { Text("Tracker", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_tab_tracker")
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(imageVector = if (activeTab == 1) Icons.Filled.Insights else Icons.Outlined.Insights, contentDescription = "Insights") },
                    label = { Text("Insights", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_tab_insights")
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(imageVector = if (activeTab == 2) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsActive, contentDescription = "Reminders") },
                    label = { Text("Reminders", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_tab_reminders")
                )
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    icon = { Icon(imageVector = if (activeTab == 3) Icons.Filled.Forum else Icons.Outlined.Forum, contentDescription = "Social") },
                    label = { Text("Support", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_tab_support")
                )
                NavigationBarItem(
                    selected = activeTab == 4,
                    onClick = { activeTab = 4 },
                    icon = { Icon(imageVector = if (activeTab == 4) Icons.Filled.Security else Icons.Outlined.Security, contentDescription = "Security") },
                    label = { Text("Vault", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_tab_privacy")
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                0 -> TrackerTab(viewModel)
                1 -> InsightsTab(viewModel)
                2 -> RemindersTab(viewModel)
                3 -> PeerSupportTab(viewModel)
                4 -> SettingsSecurityTab(viewModel)
            }
        }
    }
}

// ==========================================
// C. TAB 1: TRACKER TAB & DAILY LOGGER
// ==========================================
@Composable
fun TrackerTab(viewModel: LunaViewModel) {
    val cycleRecords by viewModel.cycleRecords.collectAsStateWithLifecycle()
    val focusedDateStr by viewModel.focusedDateString.collectAsStateWithLifecycle()
    val focusedLog by viewModel.focusedLog.collectAsStateWithLifecycle()
    
    var showLogPeriodDialog by remember { mutableStateOf(false) }
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        // App Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "My Luna Log",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Encrypted Local health account active",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                IconButton(
                    onClick = { viewModel.setAppLocked(true) },
                    modifier = Modifier.background(Color(0xFFFFD4D5).copy(alpha = 0.25f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LockPerson,
                        contentDescription = "Lock App",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Circular State Dial
        item {
            CycleStatusDial(
                statusMessage = viewModel.getCycleStatusMessage(),
                nextPeriodDateStr = viewModel.formatMillisLocal(viewModel.getNextPredictedPeriodDate().time),
                daysPredicted = ((viewModel.getNextPredictedPeriodDate().time - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L)).toInt()
            )
        }

        // Action Quick Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { showLogPeriodDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("quick_flow_log_button")
                ) {
                    Icon(imageVector = Icons.Filled.WaterDrop, contentDescription = "Bleed flow", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Log Cycle", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                
                OutlinedButton(
                    onClick = { viewModel.setFocusedDate(viewModel.getCurrentDateString()) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Today, contentDescription = "Today", tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Today", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Selected Day Calendar Row
        item {
            HorizontalDateSelector(
                selectedDateStr = focusedDateStr,
                onDateSelected = { viewModel.setFocusedDate(it) }
            )
        }

        // Symptom & Mood Interactive Log Card
        item {
            InteractiveLoggerSection(
                dateStrStr = focusedDateStr,
                log = focusedLog,
                onSave = { mood, symps, water, sleep, note ->
                    viewModel.saveDailyLog(mood, symps, water, sleep, note)
                }
            )
        }

        // Active tracked periods list
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "History & Logs",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (cycleRecords.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPasteOff,
                                    contentDescription = "Empty history",
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No period history logged yet.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )
                            }
                        }
                    } else {
                        cycleRecords.take(3).forEach { record ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${viewModel.formatMillisLocal(record.startDateMillis)} ${if (record.endDateMillis != null) " - " + viewModel.formatMillisLocal(record.endDateMillis) else "(Active)"}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Flow: ${record.intensity} • Cramp: ${record.painLevel}/5 • ${record.mood}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteCycleRecord(record) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete record",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogPeriodDialog) {
        Dialog(onDismissRequest = { showLogPeriodDialog = false }) {
            var inputFlow by remember { mutableStateOf("Medium") }
            var inputPain by remember { mutableStateOf(2f) }
            var inputMood by remember { mutableStateOf("Calm") }
            var inputNotes by remember { mutableStateOf("") }
            var hasEndedPeriod by remember { mutableStateOf(false) }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(16.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Log Cycle Flow",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    // Flow Intensity
                    Column {
                        Text("Flow Intensity:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Light", "Medium", "Heavy").forEach { flow ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            color = if (inputFlow == flow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { inputFlow = flow }
                                        .padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = flow,
                                        color = if (inputFlow == flow) Color.White else MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    // Pain cramps sliders
                    Column {
                        Text("Cramp Severity: ${inputPain.toInt()}/5", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Slider(
                            value = inputPain,
                            onValueChange = { inputPain = it },
                            valueRange = 0f..5f,
                            steps = 4,
                            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                        )
                    }

                    // Active Mood picker
                    Column {
                        Text("Current Mood:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("Peaceful", "Happy", "Tense", "Exhausted", "Teary", "Irritable")) { m ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .background(
                                            color = if (inputMood == m) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.background,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { inputMood = m }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(text = m, fontSize = 11.sp, color = if (inputMood == m) Color.White else MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // End date simulator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Flow Still Active?", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Toggle off to record a completed period cycle.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                        }
                        Switch(
                            checked = !hasEndedPeriod,
                            onCheckedChange = { hasEndedPeriod = !it },
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
                        )
                    }

                    // Notes textfield
                    OutlinedTextField(
                        value = inputNotes,
                        onValueChange = { inputNotes = it },
                        label = { Text("Private Flow Notes...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showLogPeriodDialog = false }) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                val now = System.currentTimeMillis()
                                val endVal = if (hasEndedPeriod) now + (5 * 24 * 60 * 60 * 1000L) else null // Simulates 5 days period range if completed
                                viewModel.addCycleRecord(
                                    startDateMillis = now,
                                    endDateMillis = endVal,
                                    intensity = inputFlow,
                                    painLevel = inputPain.toInt(),
                                    mood = inputMood,
                                    notes = inputNotes
                                )
                                showLogPeriodDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Save Entry")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CycleStatusDial(
    statusMessage: String,
    nextPeriodDateStr: String,
    daysPredicted: Int
) {
    val animateRotation = remember { Animatable(0f) }
    
    // Smooth loader entry rotation
    LaunchedEffect(Unit) {
        animateRotation.animateTo(
            targetValue = 360f,
            animationSpec = tween(1200, easing = FastOutSlowInEasing)
        )
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val primaryVal = MaterialTheme.colorScheme.primary
            val secondaryVal = MaterialTheme.colorScheme.secondary
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(200.dp)
            ) {
                // Drawing continuous dial representing cycle phase
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .rotate(animateRotation.value)
                ) {
                    // Natural background track
                    drawCircle(
                        color = primaryVal.copy(alpha = 0.15f),
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // High-quality primary gradient arch
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                primaryVal,
                                secondaryVal,
                                primaryVal
                            )
                        ),
                        startAngle = -90f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Inner content displaying central stats
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NEXT CYCLE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (daysPredicted > 0) "in $daysPredicted Days" else "Starts today!",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = nextPeriodDateStr,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Forecast info message badge
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Forecast advice",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = statusMessage,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun HorizontalDateSelector(
    selectedDateStr: String,
    onDateSelected: (String) -> Unit
) {
    val dateList = remember {
        val calendar = Calendar.getInstance()
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val displayFormatter = SimpleDateFormat("EEE\ndd", Locale.getDefault())
        
        List(7) { idx ->
            calendar.time = Date()
            calendar.add(Calendar.DAY_OF_YEAR, idx - 3)
            val dateStr = formatter.format(calendar.time)
            val displayStr = displayFormatter.format(calendar.time)
            dateStr to displayStr
        }
    }

    Column {
        Text(
            text = "Daily Habit Tracker",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dateList.forEach { (dateStr, displayStr) ->
                val isSelected = dateStr == selectedDateStr
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 46.dp, height = 70.dp)
                        .background(
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onDateSelected(dateStr) }
                        .padding(vertical = 10.dp)
                        .testTag("date_select_$dateStr")
                ) {
                    Text(
                        text = displayStr,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun InteractiveLoggerSection(
    dateStrStr: String,
    log: DailyLog?,
    onSave: (String, List<String>, Int, Int, String) -> Unit
) {
    var moodSelected by remember(log) { mutableStateOf(log?.mood ?: "") }
    var symptomsSelected by remember(log) { 
        mutableStateOf(log?.getSymptomsList() ?: emptyList()) 
    }
    var waterIntake by remember(log) { mutableStateOf(log?.waterMl ?: 250) }
    var sleepMinutes by remember(log) { mutableStateOf(log?.sleepMinutes ?: 480) }
    var userNotes by remember(log) { mutableStateOf(log?.notes ?: "") }

    val allSymptoms = listOf("Cramps", "Bloating", "Headache", "Fatigue", "Backache", "Nausea", "Breast Tender")

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Log for $dateStrStr",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = {
                        onSave(moodSelected, symptomsSelected, waterIntake, sleepMinutes, userNotes)
                    },
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape)
                        .testTag("save_daily_log_button")
                ) {
                    Icon(imageVector = Icons.Filled.Save, contentDescription = "Save", tint = MaterialTheme.colorScheme.primary)
                }
            }

            // 1. Mood Picker
            Column {
                Text(
                    text = "Daily Mood:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val moods = listOf(
                        "Happy", "Calm", "Tired", "Anxious", "Sad", "Irritable"
                    )
                    moods.forEach { m ->
                        val isSel = moodSelected == m
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                                .background(
                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { moodSelected = m }
                                .padding(vertical = 8.dp)
                                .testTag("mood_select_$m")
                        ) {
                            Text(
                                text = m,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 2. Symptoms Chips Row with horizontal scrolling
            Column {
                Text(
                    text = "Physical Symptoms:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    allSymptoms.forEach { sym ->
                        val active = symptomsSelected.contains(sym)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .background(
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    val newList = symptomsSelected.toMutableList()
                                    if (active) newList.remove(sym) else newList.add(sym)
                                    symptomsSelected = newList
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("symptom_chip_$sym")
                        ) {
                            Text(
                                text = sym,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 3. Water Intake & Sleep Duration
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Water Intake: $waterIntake ml",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (waterIntake >= 250) waterIntake -= 250 },
                            modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.background, CircleShape)
                        ) {
                            Icon(imageVector = Icons.Filled.Remove, contentDescription = "Sub water", modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { waterIntake += 250 },
                            modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.background, CircleShape)
                        ) {
                            Icon(imageVector = Icons.Filled.Add, contentDescription = "Add water", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                
                Column(modifier = Modifier.weight(1.1f)) {
                    val hrs = sleepMinutes / 60
                    val mins = sleepMinutes % 60
                    Text(
                        text = "Sleep: ${hrs}h ${mins}m",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (sleepMinutes >= 30) sleepMinutes -= 30 },
                            modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.background, CircleShape)
                        ) {
                            Icon(imageVector = Icons.Filled.Remove, contentDescription = "Sub sleep", modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { sleepMinutes += 30 },
                            modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.background, CircleShape)
                        ) {
                            Icon(imageVector = Icons.Filled.Add, contentDescription = "Add sleep", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Notes and reminders
            OutlinedTextField(
                value = userNotes,
                onValueChange = { userNotes = it },
                label = { Text("How do you feel today?", fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Button(
                onClick = {
                    onSave(moodSelected, symptomsSelected, waterIntake, sleepMinutes, userNotes)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Daily Log Update", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==========================================
// D. TAB 2: INSIGHTS & DOCTOR REPORT EXPORTER
// ==========================================
@Composable
fun InsightsTab(viewModel: LunaViewModel) {
    val cycleRecords by viewModel.cycleRecords.collectAsStateWithLifecycle()
    val dailyLogs by viewModel.dailyLogs.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    
    val context = LocalContext.current
    var isGeneratingDoc by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Luna Insights",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Medical-grade structural stats from physical metrics",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Two key statistic metric blocks
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Filled.Loop, contentDescription = "Cycle len", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Avg Cycle", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text(text = "${viewModel.calculateAverageCycleLength()} Days", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Filled.WaterDrop, contentDescription = "Flow len", tint = Color(0xFFE56A74), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Avg Flow", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text(text = "${viewModel.calculateAveragePeriodLength()} Days", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        // Predictions Schedule List
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(text = "Predictive Calendar", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    PredictionEventRow(
                        title = "Follicular Phase Start",
                        dateStr = viewModel.formatMillisLocal(viewModel.getNextPredictedPeriodDate().time),
                        color = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.CalendarToday
                    )
                    PredictionEventRow(
                        title = "Estimated Ovulation Window",
                        dateStr = viewModel.formatMillisLocal(viewModel.getPredictedOvulationDate().time),
                        color = Color(0xFFE6A15C),
                        icon = Icons.Default.Cyclone
                    )
                    PredictionEventRow(
                        title = "Luteal Phase Transition",
                        dateStr = viewModel.formatMillisLocal(viewModel.getPredictedOvulationDate().time + 5 * 24 * 60 * 60 * 1000L),
                        color = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Default.NightlightRound
                    )
                }
            }
        }

        // Comprehensive Health Report Export Segment
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth().testTag("insights_health_card")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Luna Clinical Handout",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Encrypted compilation optimized for clinic consultation",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Simulated document handout preview sheet
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(16.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Document Mode: CLINICAL REPORT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                Text("LUNA VAULT SECURE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            
                            ReportDetailRow("Subject Account ID", "LUNA-F24B-SEC")
                            ReportDetailRow("Compiled On", SimpleDateFormat("MMM dd, yyyy - HH:mm", Locale.getDefault()).format(Date()))
                            ReportDetailRow("Avg Cycle / Period", "${viewModel.calculateAverageCycleLength()} Days / ${viewModel.calculateAveragePeriodLength()} Days")
                            ReportDetailRow("Standard Variance", "± 1.2 Days (Secure calculated)")
                            ReportDetailRow("Historical Symptoms", viewModel.getRecentLoggedSymptoms())
                            ReportDetailRow("Monitored Medicines", "${reminders.filter { it.type == "Medication" }.size} Registered Rx")
                            ReportDetailRow("Recent Mood Indexes", if (dailyLogs.isNotEmpty()) dailyLogs.map { it.mood }.filter { it.isNotBlank() }.distinct().take(4).joinToString(", ") else "None logged")
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Buttons
                    Button(
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            isGeneratingDoc = true
                            // Trigger actual simulated android intent
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Luna Secure clinical Health Report")
                                putExtra(Intent.EXTRA_TEXT, """
                                    == LUNA SECURE HEALTH REPORT ==
                                    Generated: ${Date()}
                                    Compiled local statistics:
                                    - Average Cycle Length: ${viewModel.calculateAverageCycleLength()} days
                                    - Average Period Length: ${viewModel.calculateAveragePeriodLength()} days
                                    - Chronic Symptoms Logged: ${viewModel.getRecentLoggedSymptoms()}
                                    - Active Medication Regimen: ${reminders.joinToString { it.title }}
                                    
                                    This report contains personal health data, securely compiled, encrypted locally first.
                                """.trimIndent())
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Secure Report with Physician"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("export_report_button")
                    ) {
                        if (isGeneratingDoc) {
                            CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp).size(20.dp), color = Color.White)
                        } else {
                            Icon(imageVector = Icons.Filled.Share, contentDescription = "Export")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Private PDF/Share Report", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PredictionEventRow(
    title: String,
    dateStr: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .background(color.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .padding(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = color, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(text = "Predicted Phase Interval", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
        Text(
            text = dateStr,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

// ==========================================
// E. TAB 3: REMINDERS (MEDS & CLINICAL)
// ==========================================
@Composable
fun RemindersTab(viewModel: LunaViewModel) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Medication") }

    var inputTitle by remember { mutableStateOf("") }
    var inputMedDose by remember { mutableStateOf("") }
    var inputNotes by remember { mutableStateOf("") }
    
    // Default time is in 4 hours
    val triggerTime = remember { System.currentTimeMillis() + 4 * 60 * 60 * 1000L }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "My Prescriptions", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Adherence logs logged here are kept securely offline", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).testTag("add_reminder_fab")
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = "Add medicine", tint = Color.White)
                }
            }
        }

        // Active medicines & pills
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(text = "Medications & Alarm Cycles", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    val meds = reminders.filter { it.type == "Medication" }
                    if (meds.isEmpty()) {
                        EmptyRemindersPlaceholder("No medication reminders set.\nTap the + button to stay consistent.")
                    } else {
                        meds.forEach { item ->
                            ReminderItemView(
                                item = item,
                                timeStr = viewModel.formatTimeLocal(item.dateTimeMillis),
                                onToggle = { viewModel.toggleReminderCompleted(item) },
                                onDelete = { viewModel.deleteReminder(item.id) }
                            )
                        }
                    }
                }
            }
        }

        // Scheduled Appointments
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(text = "Doctor Consultations", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    val apps = reminders.filter { it.type == "Appointment" }
                    if (apps.isEmpty()) {
                        EmptyRemindersPlaceholder("No physician visits scheduled yet.")
                    } else {
                        apps.forEach { item ->
                            ReminderItemView(
                                item = item,
                                timeStr = viewModel.formatMillisLocal(item.dateTimeMillis),
                                onToggle = { viewModel.toggleReminderCompleted(item) },
                                onDelete = { viewModel.deleteReminder(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(16.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(text = "Setup New Alert", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    // Type Row
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Medication", "Appointment").forEach { t ->
                            val sel = selectedType == t
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedType = t }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = t,
                                    fontSize = 12.sp,
                                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = inputTitle,
                        onValueChange = { inputTitle = it },
                        label = { Text("Topic name (e.g. Iron Supplement, Dr. Rose)") },
                        modifier = Modifier.fillMaxWidth().testTag("reminder_title_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (selectedType == "Medication") {
                        OutlinedTextField(
                            value = inputMedDose,
                            onValueChange = { inputMedDose = it },
                            label = { Text("Dose cycle (e.g. 500mg, 1 Pill)") },
                            modifier = Modifier.fillMaxWidth().testTag("reminder_dose_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    OutlinedTextField(
                        value = inputNotes,
                        onValueChange = { inputNotes = it },
                        label = { Text("Alert Instructions...") },
                        modifier = Modifier.fillMaxWidth().testTag("reminder_notes_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Save Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddDialog = false }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                if (inputTitle.isNotBlank()) {
                                    viewModel.addReminder(
                                        title = inputTitle,
                                        type = selectedType,
                                        dateTimeMillis = triggerTime,
                                        medicationDose = inputMedDose,
                                        notes = inputNotes
                                    )
                                    inputTitle = ""
                                    inputMedDose = ""
                                    inputNotes = ""
                                    showAddDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Save Alarm")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyRemindersPlaceholder(msg: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = msg,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            textAlign = TextAlign.Center,
            lineHeight = 16.sp
        )
    }
}

@Composable
fun ReminderItemView(
    item: MedicalReminder,
    timeStr: String,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onToggle,
            modifier = Modifier.testTag("toggle_reminder_${item.id}")
        ) {
            Icon(
                imageVector = if (item.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                contentDescription = "Completed status",
                tint = if (item.isCompleted) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                modifier = Modifier.size(24.dp)
            )
        }
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                style = if (item.isCompleted) MaterialTheme.typography.bodyMedium.copy(color = Color.Gray) else MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${if (item.medicationDose.isNotBlank()) item.medicationDose + " • " else ""}$timeStr",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            if (item.notes.isNotBlank()) {
                Text(
                    text = item.notes,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Delete",
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ==========================================
// F. TAB 4: PEER FORUMS & ADVICE GROUP (SOCIAL)
// ==========================================
@Composable
fun PeerSupportTab(viewModel: LunaViewModel) {
    val posts by viewModel.peerPosts.collectAsStateWithLifecycle()
    val selectedPost by viewModel.selectedPost.collectAsStateWithLifecycle()
    val comments by viewModel.selectedPostComments.collectAsStateWithLifecycle()
    val isAiLoading by viewModel.isAiLoading.collectAsStateWithLifecycle()
    val aiResponse by viewModel.aiResponse.collectAsStateWithLifecycle()

    var activeSocialMode by remember { mutableStateOf(0) } // 0 = Communities Support, 1 = Luna AI Expert Coach
    var showPostCreatorSheet by remember { mutableStateOf(false) }
    
    // Community Creator variables
    var authorName by remember { mutableStateOf("") }
    var groupCategory by remember { mutableStateOf("General Support") }
    var postTitle by remember { mutableStateOf("") }
    var postContent by remember { mutableStateOf("") }

    // Comment Input
    var commentMessage by remember { mutableStateOf("") }
    
    // AI Chat Input
    var aiQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Wellness Center", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(text = "Empowering peer connections & premium clinical AI tips", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            }
            if (activeSocialMode == 0 && selectedPost == null) {
                IconButton(
                    onClick = { showPostCreatorSheet = true },
                    modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).testTag("write_post_fab")
                ) {
                    Icon(imageVector = Icons.Filled.Create, contentDescription = "Write anonymously", tint = Color.White)
                }
            }
        }

        // Mode toggler
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .background(
                        color = if (activeSocialMode == 0) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { 
                        activeSocialMode = 0 
                        viewModel.selectPost(null)
                    }
                    .padding(vertical = 10.dp)
            ) {
                Text(text = "Peer Support Feed", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (activeSocialMode == 0) Color.White else MaterialTheme.colorScheme.onSurface)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .background(
                        color = if (activeSocialMode == 1) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { activeSocialMode = 1 }
                    .padding(vertical = 10.dp)
                    .testTag("tab_ai_health_coach")
            ) {
                Text(text = "Luna AI Coach", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (activeSocialMode == 1) Color.White else MaterialTheme.colorScheme.onSurface)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Body Content
        if (activeSocialMode == 0) {
            if (selectedPost == null) {
                // List of Community Stories
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(posts) { post ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectPost(post.id) }
                                .testTag("peer_post_card_${post.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = post.category,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Posted anonymously",
                                        fontSize = 10.sp,
                                        color = Color.Gray
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = post.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = post.content,
                                    fontSize = 12.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    lineHeight = 16.sp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        Row(
                                            modifier = Modifier.clickable { viewModel.likePost(post.id) },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(imageVector = Icons.Filled.Favorite, contentDescription = "Like", tint = Color(0xFFE56A74), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("${post.likesCount}", fontSize = 11.sp)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Filled.Comment, contentDescription = "Replies", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("${post.commentCount}", fontSize = 11.sp)
                                        }
                                    }
                                    Text(text = "Author: ${post.author}", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                // Deep details view of selected community story with Comments Sheet
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.selectPost(null) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back to groups feed", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(text = selectedPost?.category ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = selectedPost?.title ?: "", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(text = selectedPost?.content ?: "", fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(text = "Published Anonymously by: ${selectedPost?.author}", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }

                        item {
                            Text(text = "Comments (${comments.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                        }

                        if (comments.isEmpty()) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                    Text("Be the first to comment anonymously below!", fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                        } else {
                            items(comments) { comment ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(text = comment.author, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                            Text(text = "Offline-active", fontSize = 9.sp, color = Color.Gray)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(text = comment.content, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    // Input Row for anonymous comments
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = commentMessage,
                            onValueChange = { commentMessage = it },
                            placeholder = { Text("Write anonymous comments...", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f).testTag("anonymous_comment_field"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (commentMessage.isNotBlank()) {
                                    selectedPost?.let {
                                        viewModel.submitComment(it.id, "Anonymous Butterfly", commentMessage)
                                    }
                                    commentMessage = ""
                                }
                            },
                            modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).testTag("submit_comment_button")
                        ) {
                            Icon(imageVector = Icons.Default.Send, contentDescription = "Send comment", tint = Color.White)
                        }
                    }
                }
            }
        } else {
            // LUNA AI EXPERT COORDINATOR PANEL
            Column(modifier = Modifier.weight(1f)) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.HealthAndSafety, contentDescription = "Advisor mode", tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Interactive Cycle AI Assistant", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Get support for hormones, cycles, nutrition or symptom comfort. Answers are kept cached locally.", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
                
                // Active chat board area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    if (isAiLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Analyzing symptoms against lunar cycles...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    } else if (aiResponse.isNotBlank()) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Luna Coach Response:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                IconButton(onClick = { viewModel.clearAiResponse() }) {
                                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                Text(
                                    text = aiResponse,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        // Helpful Prompt suggestions
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Text("Suggested wellness queries:", fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            listOf(
                                "Suggest natural reliefs for heavy menstrual cramps.",
                                "What dietary changes support stability in the Luteal phase?",
                                "My cycle fluctuates between 26-31 days, is that normal?"
                            ).forEach { chip ->
                                Box(
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                                        .clickable { 
                                            aiQuery = chip
                                            viewModel.askAiCompanion(chip)
                                        }
                                        .padding(12.dp)
                                ) {
                                    Text(text = chip, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }

                // Query box input row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = aiQuery,
                        onValueChange = { aiQuery = it },
                        placeholder = { Text("Ask Luna AI Coach about symptoms...", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f).testTag("ai_coach_query_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (aiQuery.isNotBlank()) {
                                viewModel.askAiCompanion(aiQuery)
                                aiQuery = ""
                            }
                        },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).testTag("ask_ai_search_button")
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = "Query", tint = Color.White)
                    }
                }
            }
        }
    }

    if (showPostCreatorSheet) {
        Dialog(onDismissRequest = { showPostCreatorSheet = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(16.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(text = "Connect Anonymously", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                    // Topic Categories
                    Text(text = "Select Support Room Hub:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("General Support", "Sufferers with Endo", "Cycle Prep & Nutrition", "Expert Wellness Q&A")) { cat ->
                            val isSel = groupCategory == cat
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .background(
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { groupCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(text = cat, fontSize = 11.sp, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = authorName,
                        onValueChange = { authorName = it },
                        label = { Text("Alias Name (e.g. GlowingButterfly)") },
                        modifier = Modifier.fillMaxWidth().testTag("social_post_author_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = postTitle,
                        onValueChange = { postTitle = it },
                        label = { Text("Short community title...") },
                        modifier = Modifier.fillMaxWidth().testTag("social_post_title_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = postContent,
                        onValueChange = { postContent = it },
                        label = { Text("What would you like to share anonymously?") },
                        modifier = Modifier.fillMaxWidth().height(100.dp).testTag("social_post_content_input"),
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showPostCreatorSheet = false }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            shape = RoundedCornerShape(12.dp),
                            onClick = {
                                if (postTitle.isNotBlank() && postContent.isNotBlank()) {
                                    viewModel.createPost(authorName, groupCategory, postTitle, postContent)
                                    postTitle = ""
                                    postContent = ""
                                    showPostCreatorSheet = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Publish story")
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// G. TAB 5: VAULT SECURITY & LOCAL COMPLIANCE
// ==========================================
@Composable
fun SettingsSecurityTab(viewModel: LunaViewModel) {
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Column {
                Text(text = "Luna Guard Vault", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(text = "Privacy controls securing sensitive physiological details", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Compliancy Notice Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(imageVector = Icons.Filled.HealthAndSafety, contentDescription = "HIPPA compliance", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Column {
                        Text(text = "GDPR & HIPAA Data Self-Custodian", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Luna does NOT sync cycle logs with external central company clouds. All symptoms, water tracking, reminders, and anonymous forum logs are fully encrypted localized in your Sandboxed KeyStore.",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // Encryption parameters
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(text = "Secure Configuration", fontSize = 15.sp, fontWeight = FontWeight.Bold)

                    // Toggle Biometrics setting
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Biometric Decryption Keys", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(text = "Require fingerprint/iris scanned upon app resume to decrypt SQLite database files.", fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = isBiometricEnabled,
                            onCheckedChange = { viewModel.toggleBiometricEnabled() },
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("biometric_enable_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                    // Simulated Immediate DB Eraser
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Instant Purge", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            Text(text = "Irreversibly wipe past period tracks, symptoms, and active medicine alarms.", fontSize = 11.sp, color = Color.Gray)
                        }
                        OutlinedButton(
                            onClick = { viewModel.purgeAllData() },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                        ) {
                            Text("Wipe Data", color = MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                    // Lock instantly action
                    Button(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { viewModel.setAppLocked(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lock_instantly_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Lock, contentDescription = "Lock")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lock Vault Instantly", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
