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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import org.json.JSONObject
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
    Executive("Executive Summary"), Technical("Technical Report"), Roster("Roster"), Audit("Audit Log"), Settings("Settings")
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
                        Text("CIPHERX MASTER / WORKSPACE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("CIPHERX MASTER • Android Security Workspace", fontSize = 10.sp, color = muted)
                    } },
                    navigationIcon = { IconButton(onClick = { drawer = !drawer }) { Icon(Icons.Default.Menu, null) } },
                    actions = { Text("● RENDER CONFIGURED", color = accent, fontSize = 10.sp, modifier = Modifier.padding(end = 14.dp)) },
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
                        Screen.Workspace -> WorkspacePanel()
                        Screen.OPPLAN -> OperationPlanPanel()
                        Screen.Specialists -> SpecialistsPanel()
                        Screen.Terminal -> TerminalPanel()
                        Screen.Findings -> FindingsPanel()
                        Screen.Engagements -> EngagementsPanel()
                        Screen.Executive -> ReportsPanel(false)
                        Screen.Technical -> ReportsPanel(true)
                        Screen.Roster -> {
                            Heading("Agent Roster", "Specialist availability")
                            listOf("Coordinator", "Recon", "Exploitability Reviewer", "Posture Auditor", "Evidence Verifier", "Report Writer").forEach { Agent(it) }
                        }
                        Screen.Audit -> AuditPanel()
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
    var endpoint by remember { mutableStateOf(prefs.getString("api_url", "https://randi-workspace-api.onrender.com") ?: "https://randi-workspace-api.onrender.com") }
    var token by remember { mutableStateOf(CredentialVault.load(context)) }
    var status by remember { mutableStateOf("Backend not tested") }
    Heading("Connection Settings", "Render API endpoint is prefilled; add the private workspace token to enable protected features")
    CardBlock("BACKEND ENDPOINT") {
        OutlinedTextField(
            value = endpoint, onValueChange = { endpoint = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("HTTPS API URL") },
            placeholder = { Text("https://randi-workspace-api.onrender.com") },
            singleLine = true
        )
        OutlinedTextField(
            value = token, onValueChange = { token = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Workspace access token") },
            visualTransformation = PasswordVisualTransformation(),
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


private fun savedEndpoint(context: android.content.Context): String =
    context.getSharedPreferences("randi_workspace_settings", android.content.Context.MODE_PRIVATE)
        .getString("api_url", "https://randi-workspace-api.onrender.com") ?: "https://randi-workspace-api.onrender.com"

@Composable private fun SpecialistsPanel() {
    val context = LocalContext.current
    val endpoint = remember { savedEndpoint(context) }
    val token = remember { CredentialVault.load(context) }
    var output by remember { mutableStateOf("Tap refresh to load the specialist roster from your backend.") }
    Heading("Specialists", "17 configured roles • static roster, not autonomous agents")
    CardBlock("AGENT ROSTER") {
        Button(onClick = {
            ApiClient.get(endpoint, "/v1/agents", token) { output = it }
        }, enabled = endpoint.startsWith("https://") && token.isNotBlank()) { Text("Refresh roster") }
        Text(output, color = muted, fontSize = 11.sp)
    }
}

@Composable private fun EngagementsPanel() {
    val context = LocalContext.current
    val endpoint = remember { savedEndpoint(context) }
    val token = remember { CredentialVault.load(context) }
    var name by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("") }
    var rules by remember { mutableStateOf("Read-only discovery and safe validation only") }
    var expiry by remember { mutableStateOf("") }
    var engagementId by remember { mutableStateOf("") }
    var approvalText by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("No engagement loaded.") }
    Heading("Engagements", "Create and review authorized assessment records")
    CardBlock("NEW ENGAGEMENT") {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Engagement name") }, singleLine = true)
        OutlinedTextField(owner, { owner = it }, Modifier.fillMaxWidth(), label = { Text("System owner") }, singleLine = true)
        OutlinedTextField(scope, { scope = it }, Modifier.fillMaxWidth(), label = { Text("Exact authorized scope") })
        OutlinedTextField(rules, { rules = it }, Modifier.fillMaxWidth(), label = { Text("Rules of engagement") })
        OutlinedTextField(expiry, { expiry = it }, Modifier.fillMaxWidth(), label = { Text("Expiry ISO-8601 (with timezone)") }, placeholder = { Text("2027-01-15T18:00:00+05:30") })
        Button(onClick = {
            val body = JSONObject().put("name", name).put("owner", owner)
                .put("scope", scope).put("rules", rules).put("expires_at", expiry).toString()
            output = "Creating engagement…"
            ApiClient.post(endpoint, "/v1/engagements", token, body) { result ->
                output = result
                try {
                    val jsonText = result.substringAfter("\n", result)
                    engagementId = JSONObject(jsonText).optString("id", engagementId)
                } catch (_: Exception) { }
            }
        }, enabled = endpoint.startsWith("https://") && token.isNotBlank() &&
            name.length >= 2 && owner.length >= 2 && scope.length >= 3 &&
            rules.length >= 5 && expiry.isNotBlank()) { Text("Create engagement (pending approval)") }
    }
    CardBlock("OWNER APPROVAL") {
        OutlinedTextField(engagementId, { engagementId = it }, Modifier.fillMaxWidth(),
            label = { Text("Engagement ID (auto-filled after creation)") })
        OutlinedTextField(approvalText, { approvalText = it }, Modifier.fillMaxWidth(),
            label = { Text("Type: I AM THE SYSTEM OWNER") })
        Button(onClick = {
            val body = JSONObject().put("owner_confirmation", approvalText).toString()
            output = "Submitting owner approval…"
            ApiClient.post(endpoint, "/v1/engagements/$engagementId/approve", token, body) { output = it }
        }, enabled = endpoint.startsWith("https://") && token.isNotBlank() &&
            engagementId.isNotBlank() && approvalText.contains("I AM THE SYSTEM OWNER")) {
            Text("Approve this engagement")
        }
    }
    CardBlock("ENGAGEMENT RECORDS") {
        Button(onClick = { ApiClient.get(endpoint, "/v1/engagements", token) { output = it } },
            enabled = endpoint.startsWith("https://") && token.isNotBlank()) { Text("Refresh records") }
        Text(output, color = muted, fontSize = 11.sp)
    }
}

@Composable private fun FindingsPanel() {
    val context = LocalContext.current
    val endpoint = remember { savedEndpoint(context) }
    val token = remember { CredentialVault.load(context) }
    var output by remember { mutableStateOf("No evidence records loaded.") }
    Heading("Findings", "Evidence-backed security findings")
    CardBlock("FINDINGS") {
        Button(onClick = { ApiClient.get(endpoint, "/v1/findings", token) { output = it } },
            enabled = endpoint.startsWith("https://") && token.isNotBlank()) { Text("Refresh findings") }
        Text(output, color = muted, fontSize = 11.sp)
    }
    CardBlock("EVIDENCE POLICY") {
        Text("Findings can only be recorded against an approved engagement. No sample vulnerabilities are displayed as real results.", color = accent, fontSize = 11.sp)
    }
}


@Composable private fun OperationPlanPanel() {
    val context = LocalContext.current
    val endpoint = remember { savedEndpoint(context) }
    val token = remember { CredentialVault.load(context) }
    var engagementId by remember { mutableStateOf("") }
    var objective by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("1. Confirm approved scope and expiry.\n2. Review exposed assets using safe, read-only methods.\n3. Validate observations without exploitation.\n4. Record evidence and remediation.") }
    var output by remember { mutableStateOf("Plans are saved as drafts. They do not execute commands.") }
    Heading("Operation Plan", "Draft and review the authorized assessment plan")
    CardBlock("PLAN DETAILS") {
        OutlinedTextField(engagementId, { engagementId = it }, Modifier.fillMaxWidth(), label = { Text("Engagement ID") }, singleLine = true)
        OutlinedTextField(objective, { objective = it }, Modifier.fillMaxWidth(), label = { Text("Objective") })
        OutlinedTextField(steps, { steps = it }, Modifier.fillMaxWidth(), label = { Text("Plan steps") }, minLines = 4)
        Button(onClick = {
            val body = JSONObject().put("objective", objective).put("steps", steps).toString()
            output = "Saving draft…"
            ApiClient.post(endpoint, "/v1/engagements/$engagementId/plans", token, body) { output = it }
        }, enabled = endpoint.startsWith("https://") && token.isNotBlank() &&
            engagementId.isNotBlank() && objective.length >= 5 && steps.length >= 10) {
            Text("Save operation plan")
        }
    }
    CardBlock("PLAN STATUS") {
        Button(onClick = {
            ApiClient.get(endpoint, "/v1/engagements/$engagementId/plans", token) { output = it }
        }, enabled = endpoint.startsWith("https://") && token.isNotBlank() && engagementId.isNotBlank()) {
            Text("Refresh saved plans")
        }
        Text(output, color = muted, fontSize = 11.sp)
    }
}

@Composable private fun ReportsPanel(technical: Boolean) {
    val context = LocalContext.current
    val endpoint = remember { savedEndpoint(context) }
    val token = remember { CredentialVault.load(context) }
    var output by remember { mutableStateOf("Connect the backend and refresh to load recorded evidence.") }
    Heading(if (technical) "Technical Report" else "Executive Summary", "Generated from recorded evidence only")
    CardBlock("REPORT DATA") {
        Button(onClick = {
            ApiClient.get(endpoint, "/v1/reports/summary", token) { output = it }
        }, enabled = endpoint.startsWith("https://") && token.isNotBlank()) { Text("Refresh report data") }
        Text(output, color = muted, fontSize = 11.sp)
    }
    CardBlock("REPORT CONTENT") {
        Text(if (technical) "Technical detail: evidence, affected assets, severity, validation record and remediation." else "Executive overview: assessment scope, verified risk totals and priorities.", color = ink, fontSize = 12.sp)
        Text("PDF export and formatted report generation are not implemented yet.", color = accent, fontSize = 11.sp)
    }
}

@Composable private fun AuditPanel() {
    val context = LocalContext.current
    val endpoint = remember { savedEndpoint(context) }
    val token = remember { CredentialVault.load(context) }
    var output by remember { mutableStateOf("No audit events loaded.") }
    Heading("Audit Log", "Operator and system event history")
    CardBlock("RECENT EVENTS") {
        Button(onClick = { ApiClient.get(endpoint, "/v1/audit", token) { output = it } },
            enabled = endpoint.startsWith("https://") && token.isNotBlank()) { Text("Refresh audit log") }
        Text(output, color = muted, fontSize = 11.sp)
    }
}


@Composable private fun WorkspacePanel() {
    val context = LocalContext.current
    val endpoint = remember { savedEndpoint(context) }
    val token = remember { CredentialVault.load(context) }
    var message by remember { mutableStateOf("") }
    var metrics by remember { mutableStateOf("Connect backend and refresh to load live workspace metrics.") }
    var reply by remember { mutableStateOf("Master AI is available after the backend and provider key are configured.") }
    Heading("Workspace", "Engagement overview • live activity")
    CardBlock("LIVE WORKSPACE") {
        Button(onClick = { ApiClient.get(endpoint, "/v1/workspace", token) { metrics = it } },
            enabled = endpoint.startsWith("https://") && token.isNotBlank()) { Text("Refresh workspace") }
        Text(metrics, color = muted, fontSize = 11.sp)
    }
    CardBlock("MASTER AI ASSISTANT") {
        OutlinedTextField(
            value = message, onValueChange = { message = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Ask the security assistant") },
            placeholder = { Text("Explain a finding or help plan an authorized review…") },
            minLines = 3
        )
        Button(onClick = {
            reply = "Sending to Master AI…"
            val body = JSONObject().put("message", message).toString()
            ApiClient.post(endpoint, "/v1/chat", token, body) { reply = it }
        }, enabled = endpoint.startsWith("https://") && token.isNotBlank() && message.isNotBlank()) {
            Text("Send")
        }
        Text(reply, color = muted, fontSize = 11.sp)
    }
    CardBlock("OPERATION STATUS") {
        Text("Planning and records are connected through the backend. Remote terminal execution and Decepticon runtime orchestration remain disabled until the isolated engine is deployed and integrated.", color = accent, fontSize = 11.sp)
    }
}


@Composable private fun TerminalPanel() {
    val context = LocalContext.current
    val endpoint = remember { savedEndpoint(context) }
    val token = remember { CredentialVault.load(context) }
    var status by remember { mutableStateOf("No engine status loaded.") }
    Heading("Terminal", "Isolated Decepticon runtime connection")
    CardBlock("ENGINE STATUS") {
        Button(onClick = {
            ApiClient.get(endpoint, "/v1/engine/status", token) { status = it }
        }, enabled = endpoint.startsWith("https://") && token.isNotBlank()) {
            Text("Check engine connection")
        }
        Text(status, color = muted, fontSize = 11.sp)
    }
    CardBlock("SECURE EXECUTION") {
        Text("Remote command execution remains disabled until a Docker-isolated Decepticon runtime is deployed, authenticated and verified. No command is sent from this screen.", color = accent, fontSize = 11.sp)
    }
}
