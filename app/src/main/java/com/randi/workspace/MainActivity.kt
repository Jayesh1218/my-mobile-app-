package com.randi.workspace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val bg = Color(0xFF090D14)
private val panel = Color(0xFF111824)
private val panel2 = Color(0xFF172231)
private val muted = Color(0xFF8EA0B7)
private val accent = Color(0xFF55D6BE)
private val ink = Color(0xFFEAF0F7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RandiWorkspace() }
    }
}

private enum class Screen(val title: String) {
    Workspace("Workspace"), OPPLAN("OPPLAN"), Specialists("Specialists"),
    Terminal("Terminal"), Findings("Findings"), Engagements("Engagements"),
    Executive("Executive Summary"), Technical("Technical Report"), Roster("Roster"), Settings("Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RandiWorkspace() {
    var screen by remember { mutableStateOf(Screen.Workspace) }
    var drawer by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = bg, surface = panel, onSurface = ink)) {
        Scaffold(
            containerColor = bg,
            topBar = {
                TopAppBar(
                    title = { Column {
                        Text("DECEPTICON / WORKSPACE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("रंडी • Android security workspace", fontSize = 10.sp, color = muted)
                    } },
                    navigationIcon = { IconButton(onClick = { drawer = !drawer }) { Icon(Icons.Default.Menu, null) } },
                    actions = { Text("● READY", color = accent, fontSize = 10.sp, modifier = Modifier.padding(end = 14.dp)) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = bg)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = panel) {
                    listOf(Screen.Workspace, Screen.OPPLAN, Screen.Specialists, Screen.Findings, Screen.Terminal).forEach { item ->
                        NavigationBarItem(
                            selected = screen == item, onClick = { screen = item },
                            icon = { Icon(when (item) {
                                Screen.Workspace -> Icons.Default.Dashboard
                                Screen.OPPLAN -> Icons.Default.AccountTree
                                Screen.Specialists -> Icons.Default.Groups
                                Screen.Findings -> Icons.Default.FactCheck
                                else -> Icons.Default.Terminal
                            }, null) },
                            label = { Text(item.title, fontSize = 9.sp) }
                        )
                    }
                }
            }
        ) { insets ->
            Row(Modifier.fillMaxSize().padding(insets)) {
                if (drawer) {
                    Column(Modifier.width(184.dp).fillMaxHeight().background(panel).verticalScroll(rememberScrollState()).padding(8.dp)) {
                        Screen.values().forEach { item ->
                            Text(item.title, color = if (screen == item) accent else ink, modifier = Modifier.fillMaxWidth()
                                .clickable { screen = item; drawer = false }.padding(12.dp), fontSize = 12.sp)
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp)) {
                    when (screen) {
                        Screen.Workspace -> {
                            Heading("Workspace", "Engagement overview • live activity")
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Metric("ENGAGEMENTS", "00", Modifier.weight(1f)); Metric("FINDINGS", "00", Modifier.weight(1f)); Metric("AGENTS", "16", Modifier.weight(1f))
                            }
                            CardBlock("ACTIVE OPERATION") {
                                Text("No active engagement", color = ink, fontWeight = FontWeight.SemiBold)
                                Text("Create an authorized engagement before running any assessment.", color = muted, fontSize = 12.sp)
                                Text("STATUS  •  READY", color = accent, fontSize = 11.sp)
                            }
                            CardBlock("OPPLAN / SPECIALISTS") {
                                Text("Scope → Inventory → Recon → Validation → Findings → Report", color = ink, fontSize = 12.sp)
                                Text("Execution is disabled until a backend and approved scope are configured.", color = muted, fontSize = 11.sp)
                            }
                            CardBlock("CHAT") {
                                Text("Workspace assistant connection is not configured yet.", color = muted, fontSize = 11.sp)
                                OutlinedTextField(value = message, onValueChange = { message = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Message…") })
                                Button(onClick = { message = "" }, enabled = message.isNotBlank()) { Text("Clear draft") }
                            }
                        }
                        Screen.OPPLAN -> {
                            Heading("Operation Plan", "Approval-gated workflow")
                            listOf("Scope & authorization", "Asset inventory", "Reconnaissance", "Safe validation", "Evidence review", "Report generation").forEachIndexed { i, label ->
                                CardBlock("STEP 0${i + 1}") { Text(label, color = ink); Text("Not started", color = muted, fontSize = 11.sp) }
                            }
                        }
                        Screen.Specialists -> {
                            Heading("Specialists", "Agent roster • standby")
                            listOf("Coordinator", "Recon", "Asset Mapper", "Web Auditor", "Configuration Reviewer", "Evidence Verifier", "Risk Analyst", "Report Writer").forEach { Agent(it) }
                        }
                        Screen.Terminal -> {
                            Heading("Terminal", "Audited command console")
                            CardBlock("SESSION OUTPUT") {
                                Text("randi@android:~$ status", color = accent, fontSize = 12.sp)
                                Text("Workspace initialized.", color = ink, fontSize = 12.sp)
                                Text("No commands executed. A secured execution service is not connected.", color = muted, fontSize = 11.sp)
                            }
                        }
                        Screen.Findings -> {
                            Heading("Findings", "Verified evidence only")
                            CardBlock("NO VERIFIED FINDINGS") {
                                Text("Findings appear after authorized validation and evidence review.", color = muted, fontSize = 12.sp)
                                Text("No sample vulnerability data is being presented as real.", color = accent, fontSize = 11.sp)
                            }
                        }
                        Screen.Engagements -> {
                            Heading("Engagements", "Authorized assessment records")
                            CardBlock("NO ACTIVE ENGAGEMENT") {
                                Text("An engagement must define owner approval, target scope, permitted methods and expiry.", color = muted, fontSize = 12.sp)
                            }
                        }
                        Screen.Executive -> Report("Executive Summary", "High-level assessment, risk posture, verified findings and priorities.")
                        Screen.Technical -> Report("Technical Report", "Evidence, affected assets, validation notes and remediation guidance.")
                        Screen.Roster -> {
                            Heading("Agent Roster", "Specialist availability")
                            listOf("Coordinator", "Recon", "Exploitability Reviewer", "Posture Auditor", "Evidence Verifier", "Report Writer").forEach { Agent(it) }
                        }
                        Screen.Settings -> SettingsPanel()
                    }
                }
            }
        }
    }
}

@Composable private fun Heading(title: String, sub: String) {
    Column(Modifier.padding(bottom = 12.dp)) {
        Text(title, color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(sub, color = muted, fontSize = 11.sp)
    }
}
@Composable private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(panel2, RoundedCornerShape(9.dp)).padding(10.dp)) {
        Text(value, color = ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text(label, color = muted, fontSize = 9.sp)
    }
}
@Composable private fun CardBlock(title: String, body: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).background(panel, RoundedCornerShape(12.dp)).padding(13.dp)) {
        Text(title, color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp)); body()
    }
}
@Composable private fun Agent(name: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 7.dp).background(panel, RoundedCornerShape(9.dp)).padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.SmartToy, null, tint = accent)
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = ink, fontSize = 12.sp)
            Text("Standby • approval required", color = muted, fontSize = 10.sp)
        }
        Text("IDLE", color = muted, fontSize = 9.sp)
    }
}
@Composable private fun Report(title: String, description: String) {
    Heading(title, "Evidence-linked report builder")
    CardBlock("REPORT STATUS") {
        Text("NOT GENERATED", color = accent, fontWeight = FontWeight.Bold)
        Text(description, color = muted, fontSize = 12.sp)
    }
}


@Composable private fun SettingsPanel() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("randi_workspace_settings", android.content.Context.MODE_PRIVATE) }
    var endpoint by remember { mutableStateOf(prefs.getString("api_url", "") ?: "") }
    var token by remember { mutableStateOf(CredentialVault.load(context)) }
    var status by remember { mutableStateOf("Backend not tested") }
    Heading("Connection Settings", "Connect this Android app to the online Randi API")
    CardBlock("BACKEND ENDPOINT") {
        OutlinedTextField(
            value = endpoint, onValueChange = { endpoint = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("HTTPS API URL") },
            placeholder = { Text("https://your-service.onrender.com") },
            singleLine = true
        )
        OutlinedTextField(
            value = token, onValueChange = { token = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Workspace access token") },
            singleLine = true
        )
        Button(
            onClick = {
                prefs.edit().putString("api_url", endpoint.trim().trimEnd('/')).apply()
                CredentialVault.save(context, token)
                status = "Checking backend…"
                ApiClient.get(endpoint, "/v1/workspace", token) { result -> status = result }
            },
            enabled = endpoint.startsWith("https://") && token.isNotBlank()
        ) { Text("Save securely & test connection") }
        Text(status, color = if (status.startsWith("HTTP 200")) accent else muted, fontSize = 11.sp)
    }
    CardBlock("SECURITY") {
        Text("The access token is encrypted with Android Keystore. Use HTTPS only. Provider API keys belong in backend secret storage, never in the APK.", color = muted, fontSize = 12.sp)
    }
}
