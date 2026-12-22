package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.*
import kotlinx.coroutines.launch

sealed class JarvisTab(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Chat : JarvisTab("chat", "Jarvis Core", Icons.Default.SmartToy)
    object AR : JarvisTab("ar", "AR Vision", Icons.Default.CameraAlt)
    object HUD : JarvisTab("hud", "HUD", Icons.Default.Dashboard)
    object Hologram : JarvisTab("hologram", "Blueprints", Icons.Default.AutoAwesome)
    object Vault : JarvisTab("vault", "Protocols", Icons.Default.Security)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisApp(viewModel: JarvisViewModel = viewModel()) {
    var currentTab by remember { mutableStateOf<JarvisTab>(JarvisTab.Chat) }
    val messages by viewModel.messages.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val systemStatus by viewModel.systemStatus.collectAsState()
    val hologramResult by viewModel.hologramResult.collectAsState()

    val tabs = listOf(JarvisTab.Chat, JarvisTab.AR, JarvisTab.HUD, JarvisTab.Hologram, JarvisTab.Vault)

    JarvisTheme {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = JarvisSurface,
                    tonalElevation = 8.dp
                ) {
                    tabs.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    tint = if (selected) JarvisPrimary else JarvisOnSurfaceVariant
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    color = if (selected) JarvisPrimary else JarvisOnSurfaceVariant,
                                    fontSize = 10.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = JarvisPrimaryContainer
                            )
                        )
                    }
                }
            },
            containerColor = JarvisBackground
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(JarvisBackground, JarvisSurface.copy(alpha = 0.4f))
                        )
                    )
            ) {
                when (currentTab) {
                    JarvisTab.Chat -> JarvisChatScreen(viewModel, messages, uiState)
                    JarvisTab.AR -> JarvisArScreen(viewModel)
                    JarvisTab.HUD -> JarvisHudScreen(systemStatus)
                    JarvisTab.Hologram -> JarvisHologramScreen(viewModel, hologramResult, uiState)
                    JarvisTab.Vault -> JarvisVaultScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisChatScreen(
    viewModel: JarvisViewModel,
    messages: List<ChatMessage>,
    uiState: JarvisUiState
) {
    var inputMessage by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(JarvisAccent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "J.A.R.V.I.S. ONLINE",
                    style = MaterialTheme.typography.titleLarge,
                    color = JarvisPrimary
                )
            }
            Surface(
                color = JarvisSurfaceVariant,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, JarvisPrimary.copy(alpha = 0.3f))
            ) {
                Text(
                    text = "MK-VII AI",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quick action chips
        val quickPrompts = listOf(
            "Give me a ball",
            "Spawn energy shield",
            "Run full system diagnostics",
            "Mark VII combat strategy",
            "Explain arc reactor physics"
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(quickPrompts) { prompt ->
                Surface(
                    modifier = Modifier.clickable { viewModel.sendMessage(prompt) },
                    color = JarvisSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, JarvisPrimary.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = prompt,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisOnBackground
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { msg ->
                val isUser = msg.sender == MessageSender.USER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (isUser) JarvisPrimaryContainer else JarvisSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isUser) JarvisPrimary.copy(alpha = 0.6f) else JarvisSecondary.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.widthIn(max = 300.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (isUser) "COMMANDER" else "JARVIS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) JarvisPrimary else JarvisSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = JarvisOnBackground
                            )
                        }
                    }
                }
            }

            if (uiState is JarvisUiState.Loading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Surface(
                            color = JarvisSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, JarvisPrimary.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = JarvisPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Jarvis is processing transmission...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Input bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputMessage,
                onValueChange = { inputMessage = it },
                placeholder = { Text("Enter command or query for Jarvis...", color = JarvisOnSurfaceVariant) },
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, JarvisPrimary.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = JarvisPrimary,
                    unfocusedBorderColor = JarvisPrimary.copy(alpha = 0.3f),
                    focusedContainerColor = JarvisSurface,
                    unfocusedContainerColor = JarvisSurface,
                    focusedTextColor = JarvisOnBackground,
                    unfocusedTextColor = JarvisOnBackground
                ),
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (inputMessage.isNotBlank()) {
                        viewModel.sendMessage(inputMessage)
                        inputMessage = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(JarvisPrimary)
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send Command",
                    tint = JarvisBackground
                )
            }
        }
    }
}

@Composable
fun JarvisHudScreen(status: SystemStatus) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "SYSTEM TELEMETRY HUD",
            style = MaterialTheme.typography.titleLarge,
            color = JarvisPrimary
        )

        // Arc reactor card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = JarvisSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, JarvisPrimary)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(JarvisPrimaryContainer)
                        .border(3.dp, JarvisPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = "Arc Reactor",
                            tint = JarvisPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = status.arcReactorOutput,
                            style = MaterialTheme.typography.titleMedium,
                            color = JarvisPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "ARC REACTOR CORE STABLE",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Metrics Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MetricCard(
                title = "CPU LOAD",
                value = status.cpuLoad,
                icon = Icons.Default.Memory,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "CORE TEMP",
                value = status.coreTemp,
                icon = Icons.Default.Thermostat,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MetricCard(
                title = "DEFENSE GRID",
                value = status.defenseGrid,
                icon = Icons.Default.Shield,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "NETWORK PING",
                value = status.networkPing,
                icon = Icons.Default.NetworkCheck,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun MetricCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = JarvisSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, JarvisPrimary.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisOnSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = JarvisPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = JarvisPrimary
            )
        }
    }
}

@Composable
fun JarvisHologramScreen(
    viewModel: JarvisViewModel,
    hologramResult: String?,
    uiState: JarvisUiState
) {
    var prompt by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "HOLOGRAM BLUEPRINT STUDIO",
            style = MaterialTheme.typography.titleLarge,
            color = JarvisPrimary
        )

        Text(
            text = "Engineered via Gemini Nano Banana 2.1 AI generation model for advanced armor schematics and tactical visualizations.",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisOnSurfaceVariant
        )

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            placeholder = { Text("e.g. Mark L Nanotech Armor Schematic", color = JarvisOnSurfaceVariant) },
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, JarvisPrimary.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = JarvisPrimary,
                unfocusedBorderColor = JarvisPrimary.copy(alpha = 0.3f),
                focusedContainerColor = JarvisSurface,
                unfocusedContainerColor = JarvisSurface,
                focusedTextColor = JarvisOnBackground,
                unfocusedTextColor = JarvisOnBackground
            )
        )

        Button(
            onClick = {
                if (prompt.isNotBlank()) {
                    viewModel.generateHologramBlueprint(prompt)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = JarvisPrimary)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Generate",
                tint = JarvisBackground
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "COMPILE HOLOGRAM BLUEPRINT",
                color = JarvisBackground,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState is JarvisUiState.Loading) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = JarvisPrimary)
            }
        }

        if (!hologramResult.isNullOrEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                color = JarvisSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, JarvisPrimary)
            ) {
                LazyColumn(modifier = Modifier.padding(16.dp)) {
                    item {
                        Text(
                            text = "HOLOGRAPHIC BLUEPRINT ANALYSIS",
                            style = MaterialTheme.typography.titleMedium,
                            color = JarvisAccent
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = hologramResult,
                            style = MaterialTheme.typography.bodyLarge,
                            color = JarvisOnBackground
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JarvisVaultScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "SECURITY PROTOCOLS & VAULT",
            style = MaterialTheme.typography.titleLarge,
            color = JarvisPrimary
        )

        val protocols = listOf(
            ProtocolItem("Protocol 1", "Clean Slate Protocol - Wipe active remote suites.", "ARMED"),
            ProtocolItem("Protocol 2", "House Party Protocol - Deploy all available armor suits.", "STANDBY"),
            ProtocolItem("Protocol 3", "Veritas Protocol - Absolute truth interrogation mode.", "READY"),
            ProtocolItem("Protocol 4", "SecOps Zero-Trust - Encrypted biometric firewall.", "SECURE")
        )

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(protocols) { p ->
                Surface(
                    color = JarvisSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, JarvisPrimary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = JarvisPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = p.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisOnSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (p.status == "ARMED") JarvisError.copy(alpha = 0.2f) else JarvisAccent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (p.status == "ARMED") JarvisError else JarvisAccent)
                        ) {
                            Text(
                                text = p.status,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (p.status == "ARMED") JarvisError else JarvisAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

data class ProtocolItem(val title: String, val description: String, val status: String)
