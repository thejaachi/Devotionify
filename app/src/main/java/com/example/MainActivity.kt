package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.example.data.JournalEntry
import com.example.ui.DevotionUiState
import com.example.ui.DevotionViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.CleanBg
import com.example.ui.theme.CleanTextMain
import com.example.ui.theme.CleanTextMuted
import com.example.ui.theme.CleanAccent
import com.example.ui.theme.CleanContainerBg
import com.example.ui.theme.CleanContainerText
import com.example.ui.theme.CleanBorder
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.CleanNavBg

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MorningDevotionApp()
            }
        }
    }
}

@Composable
fun MorningDevotionApp() {
    val viewModel: DevotionViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Gentle Clean Minimalism Morning Dawn background gradient
    val dawnSkyGradient = Brush.verticalGradient(
        colors = listOf(
            CleanBg,               // Very soft warm peach background page
            Color(0xFFFFF1ED),     // Warming soft sunrise transition
            CleanBg
        )
    )

    // Current tab state (0 = Sanctuary, 1 = Journal, 2 = Alarm)
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            // Styled exactly as requested: clean navigation container border border-[#F4DDDB]
            NavigationBar(
                containerColor = CleanNavBg.copy(alpha = 0.95f),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CleanNavBg)
                    .border(BorderStroke(1.dp, CleanBorder), RoundedCornerShape(24.dp))
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Sanctuary Tab") },
                    label = { Text("Sanctuary", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CleanAccent,
                        selectedTextColor = CleanAccent,
                        indicatorColor = CleanContainerBg, // active pill is #FFDAD4
                        unselectedIconColor = CleanTextMuted,
                        unselectedTextColor = CleanTextMuted
                    ),
                    modifier = Modifier.testTag("nav_sanctuary")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.List, contentDescription = "Journal Tab") },
                    label = { Text("Journal", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CleanAccent,
                        selectedTextColor = CleanAccent,
                        indicatorColor = CleanContainerBg,
                        unselectedIconColor = CleanTextMuted,
                        unselectedTextColor = CleanTextMuted
                    ),
                    modifier = Modifier.testTag("nav_journal")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Notifications, contentDescription = "Alarm Tab") },
                    label = { Text("Worship Alarm", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CleanAccent,
                        selectedTextColor = CleanAccent,
                        indicatorColor = CleanContainerBg,
                        unselectedIconColor = CleanTextMuted,
                        unselectedTextColor = CleanTextMuted
                    ),
                    modifier = Modifier.testTag("nav_alarm")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(dawnSkyGradient)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                // Calm morning header
                MorningHeader(
                    uiState = uiState,
                    onNameChanged = { viewModel.setUserName(it) },
                    isEditing = uiState.isCustomNameEditing,
                    onToggleEdit = { viewModel.toggleCustomNameEditing(it) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Toggle workspaces
                Crossfade(targetState = selectedTab, label = "TabCrossfade") { tabIndex ->
                    when (tabIndex) {
                        0 -> SanctuaryScreen(viewModel = viewModel, uiState = uiState)
                        1 -> JournalScreen(viewModel = viewModel, uiState = uiState)
                        2 -> AlarmScreen(viewModel = viewModel, uiState = uiState)
                    }
                }
            }

            // Beautiful full-screen ringing alarm trigger overlay so it's impossible to ignore and is fully interactive
            if (uiState.isAlarmRinging) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CleanBg.copy(alpha = 0.98f))
                        .clickable(enabled = false) {} // block clickthrough
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "RESTFUL AWAKENING",
                            color = CleanAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Pulsing sun ring representing morning light
                        val infiniteTransition = rememberInfiniteTransition(label = "AlarmPulse")
                        val pulseScale by infiniteTransition.animateFloat(
                            initialValue = 0.85f,
                            targetValue = 1.15f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1500, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "Pulse"
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(240.dp)
                                .scale(pulseScale)
                                .background(CleanContainerBg, CircleShape)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Alarm Ringing",
                                    tint = CleanAccent,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = String.format("%02d:%02d %s", uiState.alarmHour, uiState.alarmMinute, uiState.alarmPeriod),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black,
                                    color = CleanContainerText
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        Text(
                            text = "Waking up to slow worship chords",
                            color = CleanTextMain,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Current Theme: ${uiState.alarmSoundTheme}",
                            color = CleanTextMuted,
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic
                        )

                        Spacer(modifier = Modifier.height(48.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Snooze Button
                            Button(
                                onClick = { viewModel.snoozeAlarm() },
                                colors = ButtonDefaults.buttonColors(containerColor = CleanWhite),
                                border = BorderStroke(1.2.dp, CleanBorder),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("alarm_snooze_button")
                            ) {
                                Text(
                                    text = "Snooze (${uiState.snoozeDurationMinutes}m)",
                                    color = CleanAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Rise and Sanctuary Tab Button
                            Button(
                                onClick = {
                                    viewModel.dismissAlarm()
                                    selectedTab = 0 // Navigate directly back to sanctuary
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CleanAccent),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(56.dp)
                                    .testTag("alarm_dismiss_button")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Rise", tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Rise & Sanctuary", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Quick Floating Error Toast dismiss notification
            uiState.errorMessage?.let { errorMsg ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFBA1A1A)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .testTag("error_toast")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = "Error", tint = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = errorMsg,
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.dismissError() }) {
                                Icon(Icons.Default.Clear, contentDescription = "Dismiss", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MorningHeader(
    uiState: DevotionUiState,
    onNameChanged: (String) -> Unit,
    isEditing: Boolean,
    onToggleEdit: (Boolean) -> Unit
) {
    var tempName by remember(uiState.userName) { mutableStateOf(uiState.userName) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "REVELATION OF DAWN",
                    color = CleanTextMuted,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                )

                if (isEditing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        OutlinedTextField(
                            value = tempName,
                            onValueChange = { tempName = it },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CleanTextMain,
                                unfocusedTextColor = CleanTextMain,
                                focusedBorderColor = CleanAccent,
                                unfocusedBorderColor = CleanBorder,
                                focusedContainerColor = CleanWhite
                            ),
                            textStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CleanTextMain),
                            singleLine = true,
                            modifier = Modifier
                                .width(180.dp)
                                .height(56.dp)
                                .testTag("name_edit_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (tempName.isNotBlank()) {
                                    onNameChanged(tempName)
                                }
                                onToggleEdit(false)
                            },
                            modifier = Modifier
                                .background(CleanAccent, CircleShape)
                                .size(36.dp)
                                .testTag("name_save_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Save Name", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { onToggleEdit(true) }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "Blessed Morning, ${uiState.userName}",
                            color = CleanTextMain,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Name",
                            tint = CleanAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Beautiful state-based digital label matching color accent
            Card(
                colors = CardDefaults.cardColors(containerColor = CleanContainerBg),
                shape = CircleShape,
                border = BorderStroke(1.dp, CleanBorder),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    text = "AURA: CALM",
                    color = CleanAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun SanctuaryScreen(viewModel: DevotionViewModel, uiState: DevotionUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 96.dp) // extra padding to avoid overlapping the bottom nav
    ) {
        // Theme selector title
        item {
            Text(
                text = "Align Morning Focus",
                color = CleanTextMain,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Horizontal Selection Chips styled beautifully
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val themes = listOf(
                    "Peace" to Color(0xFF38BDF8),
                    "Gratitude" to Color(0xFFF1C40F),
                    "Strength" to Color(0xFFE74C3C),
                    "Wisdom" to Color(0xFF9B59B6)
                )

                themes.forEach { (themeName, colorAccent) ->
                    val isSelected = uiState.currentTheme == themeName

                    Card(
                        onClick = { viewModel.selectTheme(themeName) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) CleanContainerBg else CleanWhite
                        ),
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (isSelected) CleanAccent else CleanBorder
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_chip_$themeName")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = when (themeName) {
                                    "Peace" -> Icons.Default.Favorite
                                    "Gratitude" -> Icons.Default.Star
                                    "Strength" -> Icons.Default.Check
                                    else -> Icons.Default.Info
                                },
                                contentDescription = themeName,
                                tint = if (isSelected) CleanAccent else CleanTextMuted,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = themeName,
                                color = if (isSelected) CleanAccent else CleanTextMuted,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Main Devotion Sanctuary card - Styled exactly like the featured section in HTML schema!
        item {
            val infiniteTransition = rememberInfiniteTransition(label = "InfiniteSparkle")
            val spinAngle by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(4000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "Spin"
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = CleanContainerBg), // Warm featured #FFDAD4
                shape = RoundedCornerShape(32.dp),                                   // Gorgeous rounded-[32px]
                border = BorderStroke(1.dp, CleanBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("devotion_card")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header inside card
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(CleanAccent, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.title.uppercase(),
                            color = CleanAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.5.sp,
                            modifier = Modifier.weight(1f)
                        )

                        // Dynamic rotation of refresh icon during AI loading
                        IconButton(
                            onClick = { viewModel.generateDevotionContent() },
                            enabled = !uiState.isGenerating,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("refresh_devotion_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Devotion",
                                tint = CleanAccent,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(if (uiState.isGenerating) spinAngle else 0f)
                            )
                        }
                    }

                    if (uiState.isGenerating) {
                        // Soothing loading state
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        ) {
                            CircularProgressIndicator(
                                color = CleanAccent,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Seeking divine inspiration...",
                                color = CleanContainerText.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    } else {
                        // SCRIPTURE
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "HOLY SCRIPTURE",
                                color = CleanAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = uiState.scripture,
                                color = CleanContainerText, // Dark deep mahogany text #400B02
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 24.sp,
                                fontStyle = FontStyle.Italic
                            )
                        }

                        Divider(color = CleanAccent.copy(alpha = 0.15f))

                        // REFLECTION
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "GUIDED REFLECTION",
                                color = CleanAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = uiState.reflection,
                                color = CleanContainerText.copy(alpha = 0.9f),
                                fontSize = 14.sp,
                                lineHeight = 22.sp
                            )
                        }

                        Divider(color = CleanAccent.copy(alpha = 0.15f))

                        // PRAYER FOCUS
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "MORNING PRAYER",
                                color = CleanAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = uiState.prayer,
                                color = CleanContainerText.copy(alpha = 0.9f),
                                fontSize = 14.sp,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Sound sanctuary Audio control panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CleanWhite), // Clean minimalist white cards
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, CleanBorder), // Nice light #F4DDDB border
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audio_panel")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "SOUND SANCTUARY",
                        color = CleanTextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )

                    // Track details row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Slow Worship Chord Pads",
                                color = CleanTextMain,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Real-time Synthesized ${uiState.currentTheme} Chords",
                                color = CleanTextMuted,
                                fontSize = 12.sp
                            )
                        }

                        // Pulsing button play state
                        val pulseScale by animateFloatAsState(
                            targetValue = if (uiState.isSynthPlaying) 1.08f else 1.0f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "PulseBtn"
                        )

                        Button(
                            onClick = { viewModel.toggleSynthPlayback() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiState.isSynthPlaying) CleanAccent else CleanContainerBg
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(if (uiState.isSynthPlaying) pulseScale else 1f)
                                .testTag("toggle_synth_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (uiState.isSynthPlaying) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .background(CleanWhite, RoundedCornerShape(2.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play Chords",
                                        tint = CleanAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Synth pad volume slider
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Ambient Depth",
                                color = CleanTextMuted,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${(uiState.synthVolume * 100).toInt()}%",
                                color = CleanTextMain,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = uiState.synthVolume,
                            onValueChange = { viewModel.setSynthVolume(it) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                activeTrackColor = CleanAccent,
                                inactiveTrackColor = CleanBorder,
                                thumbColor = CleanAccent
                            ),
                            modifier = Modifier.testTag("volume_slider")
                        )
                    }

                    // Guided Audio Scripture Row
                    Divider(color = CleanBorder, modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CleanBg)
                            .clickable { viewModel.toggleTtsPlayback() }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.toggleTtsPlayback() },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = if (uiState.isTtsPlaying) CleanAccent else CleanContainerBg
                            ),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("toggle_tts_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (uiState.isTtsPlaying) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .background(CleanWhite, RoundedCornerShape(2.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Listen Guided Scripture",
                                        tint = CleanAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "Guided Voice Audio Scripture",
                                color = CleanTextMain,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.isTtsPlaying) "Calm speech active..." else "Hear reflection spoken in a peaceful pace",
                                color = CleanTextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JournalScreen(viewModel: DevotionViewModel, uiState: DevotionUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // Option to create a reflection
        item {
            if (uiState.isShowingJournalEditor) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CleanWhite),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, CleanBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_editor_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "COMPOSE MORNING REFLECTION",
                                color = CleanAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.toggleJournalEditor(false) },
                                modifier = Modifier.testTag("close_journal_editor")
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Cancel", tint = CleanTextMuted)
                            }
                        }

                        // Text input field
                        OutlinedTextField(
                            value = uiState.journalInputText,
                            onValueChange = { viewModel.updateJournalInput(it) },
                            placeholder = { Text("Write down your prayers, thoughts, or what you are grateful for this morning...", color = CleanTextMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = CleanTextMain,
                                unfocusedTextColor = CleanTextMain,
                                focusedBorderColor = CleanAccent,
                                unfocusedBorderColor = CleanBorder,
                                focusedContainerColor = CleanWhite,
                                unfocusedContainerColor = CleanWhite
                            ),
                            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .testTag("journal_text_input")
                        )

                        // Action Buttons
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { viewModel.saveJournalEntry() },
                                colors = ButtonDefaults.buttonColors(containerColor = CleanAccent),
                                shape = RoundedCornerShape(12.dp),
                                enabled = uiState.journalInputText.isNotBlank(),
                                modifier = Modifier.testTag("save_journal_button")
                            ) {
                                Text("Save Reflection", color = CleanWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = { viewModel.toggleJournalEditor(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = CleanWhite),
                    border = BorderStroke(1.dp, CleanBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("add_journal_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Reflection", tint = CleanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Record Morning Reflex & Prayer",
                            color = CleanAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Previous Reflections",
                color = CleanTextMain,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // List elements of saved state
        if (uiState.journalEntries.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "No Entries",
                        tint = CleanBorder,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Reflections are blank",
                        color = CleanTextMain,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Save your first prayer or thoughts above to populate your devotion history.",
                        color = CleanTextMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .padding(top = 4.dp)
                    )
                }
            }
        } else {
            items(uiState.journalEntries, key = { it.id }) { entry ->
                JournalEntryCard(entry = entry, onDelete = { viewModel.deleteJournalEntry(entry) })
            }
        }
    }
}

@Composable
fun JournalEntryCard(entry: JournalEntry, onDelete: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CleanWhite),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CleanBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("journal_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Category Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when (entry.category) {
                                "Peace" -> Color(0xFF38BDF8).copy(alpha = 0.12f)
                                "Gratitude" -> Color(0xFFFEF3C7)
                                "Strength" -> Color(0xFFFCE7F3)
                                else -> Color(0xFFF3E8FF)
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = entry.category.uppercase(),
                        color = when (entry.category) {
                            "Peace" -> Color(0xFF0369A1)
                            "Gratitude" -> Color(0xFFB45309)
                            "Strength" -> Color(0xFFBE185D)
                            else -> Color(0xFF6B21A8)
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Date Time
                Text(
                    text = formatDevotionTime(entry.timestamp),
                    color = CleanTextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )

                // Delete Button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("delete_journal_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Reflection",
                        tint = CleanTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = entry.text,
                color = CleanTextMain,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

fun formatDevotionTime(timestamp: Long): String {
    val sdf = java.text.SimpleDateFormat("MMM dd, yyyy - HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(timestamp))
}

@Composable
fun AlarmScreen(viewModel: DevotionViewModel, uiState: DevotionUiState) {
    // Keep track of internal clock for ticking view
    var currentTimeString by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            val cal = java.util.Calendar.getInstance()
            val format = java.text.SimpleDateFormat("hh:mm:ss a", java.util.Locale.US)
            currentTimeString = format.format(cal.time)
            delay(1000)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // Clock Card Display
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CleanContainerBg),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.2.dp, CleanBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_clock_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "LOCAL TIME",
                        color = CleanAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = currentTimeString.ifEmpty { "12:00:00 PM" },
                        color = CleanContainerText,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Adjustable Alarm Dials & Switch Setup
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CleanWhite),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, CleanBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worship_alarm_config_card")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                               text = "Worship Wake Up",
                               color = CleanTextMain,
                               fontSize = 16.sp,
                               fontWeight = FontWeight.Bold
                            )
                            Text(
                               text = if (uiState.isAlarmEnabled) "Scheduled to wake up gently" else "Alarm is disabled",
                               color = CleanTextMuted,
                               fontSize = 11.sp
                            )
                        }
                        
                        // Active Alarm Toggle Button Switch
                        Button(
                            onClick = { viewModel.toggleAlarmEnabled(!uiState.isAlarmEnabled) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiState.isAlarmEnabled) CleanAccent else CleanContainerBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("alarm_active_toggle")
                        ) {
                            Text(
                                text = if (uiState.isAlarmEnabled) "Armed" else "Off",
                                color = if (uiState.isAlarmEnabled) Color.White else CleanTextMain,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Minimalist custom increments for Hour, Minute, PM/AM
                    Row(
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CleanBg, RoundedCornerShape(16.dp))
                            .padding(vertical = 12.dp)
                    ) {
                        // Hour Adjuster
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("HOUR", color = CleanTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        var newH = uiState.alarmHour - 1
                                        if (newH < 1) newH = 12
                                        viewModel.setAlarmTime(newH, uiState.alarmMinute, uiState.alarmPeriod)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Text("-", fontSize = 18.sp, color = CleanAccent)
                                }
                                
                                Text(
                                    text = String.format("%02d", uiState.alarmHour),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CleanTextMain,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )

                                Button(
                                    onClick = {
                                        var newH = uiState.alarmHour + 1
                                        if (newH > 12) newH = 1
                                        viewModel.setAlarmTime(newH, uiState.alarmMinute, uiState.alarmPeriod)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Text("+", fontSize = 18.sp, color = CleanAccent)
                                }
                            }
                        }

                        // Colon
                        Text(":", fontSize = 24.sp, color = CleanBorder, fontWeight = FontWeight.Medium)

                        // Minute Adjuster
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("MINUTE", color = CleanTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        var newM = uiState.alarmMinute - 5
                                        if (newM < 0) newM = 55
                                        viewModel.setAlarmTime(uiState.alarmHour, newM, uiState.alarmPeriod)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Text("-", fontSize = 18.sp, color = CleanAccent)
                                }
                                
                                Text(
                                    text = String.format("%02d", uiState.alarmMinute),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CleanTextMain,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )

                                Button(
                                    onClick = {
                                        var newM = uiState.alarmMinute + 5
                                        if (newM >= 60) newM = 0
                                        viewModel.setAlarmTime(uiState.alarmHour, newM, uiState.alarmPeriod)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Text("+", fontSize = 18.sp, color = CleanAccent)
                                }
                            }
                        }

                        // AM/PM Switcher
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("PERIOD", color = CleanTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CleanBorder)
                            ) {
                                Text(
                                    text = "AM",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.alarmPeriod == "AM") Color.White else CleanTextMuted,
                                    modifier = Modifier
                                        .background(if (uiState.alarmPeriod == "AM") CleanAccent else Color.Transparent)
                                        .clickable { viewModel.setAlarmTime(uiState.alarmHour, uiState.alarmMinute, "AM") }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                                Text(
                                    text = "PM",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.alarmPeriod == "PM") Color.White else CleanTextMuted,
                                    modifier = Modifier
                                        .background(if (uiState.alarmPeriod == "PM") CleanAccent else Color.Transparent)
                                        .clickable { viewModel.setAlarmTime(uiState.alarmHour, uiState.alarmMinute, "PM") }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Worship Song Atmosphere Selector
        item {
            Text(
                text = "Awakening worship soundtrack",
                color = CleanTextMain,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Selection Items for Worship Chords
        val tracks = listOf("Peace", "Gratitude", "Strength", "Wisdom")
        items(tracks) { theme ->
            val isSelected = uiState.alarmSoundTheme == theme
            
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) CleanContainerBg else CleanWhite
                ),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (isSelected) CleanAccent else CleanBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setAlarmSoundTheme(theme) }
                    .testTag("alarm_song_$theme")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    if (isSelected) CleanAccent.copy(alpha = 0.15f) else CleanBg,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.Check else Icons.Default.PlayArrow,
                                contentDescription = theme,
                                tint = if (isSelected) CleanAccent else CleanTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        Column {
                            Text(
                                text = when (theme) {
                                    "Peace" -> "Generous Peaceful Wind"
                                    "Gratitude" -> "Morning Dew Gratitude"
                                    "Strength" -> "Mighty Rock & Strength"
                                    else -> "Light in Wisdom Pathway"
                                },
                                color = CleanTextMain,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ambient pad chord melody sequence",
                                color = CleanTextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Selection Bubble
                    RadioButton(
                        selected = isSelected,
                        onClick = { viewModel.setAlarmSoundTheme(theme) },
                        colors = RadioButtonDefaults.colors(selectedColor = CleanAccent)
                    )
                }
            }
        }

        // Snooze duration config
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CleanWhite),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CleanBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Snooze Period",
                        color = CleanTextMain,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Toggle time buffer to extend rest",
                        color = CleanTextMuted,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val intervals = listOf(5, 10, 15, 20)
                        intervals.forEach { duration ->
                            val isDurationSelected = uiState.snoozeDurationMinutes == duration
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isDurationSelected) CleanAccent else CleanBg)
                                    .clickable { viewModel.setSnoozeDuration(duration) }
                                    .border(BorderStroke(1.dp, if (isDurationSelected) CleanAccent else CleanBorder), RoundedCornerShape(12.dp))
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = "$duration min",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDurationSelected) Color.White else CleanTextMain
                                )
                            }
                        }
                    }
                }
            }
        }

        // Test Awakening Ring Action Card
        item {
            Button(
                onClick = { viewModel.triggerAlarmRinging() },
                colors = ButtonDefaults.buttonColors(containerColor = CleanAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("test_trigger_alarm_button")
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Star, contentDescription = "Test", tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Trigger Mock Awakening Test", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}
