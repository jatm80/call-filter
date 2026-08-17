package com.jatm.callfilter

import android.app.role.RoleManager
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.jatm.callfilter.data.BlockedCallEntity
import com.jatm.callfilter.data.RuleRepository
import com.jatm.callfilter.domain.Rule
import com.jatm.callfilter.domain.RuleType
import com.jatm.callfilter.settings.SettingsRepository
import com.jatm.callfilter.ui.formatBlockedCallTimestamp
import com.jatm.callfilter.ui.historyItemKey
import com.jatm.callfilter.ui.RuleEditorController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch


class MainActivity : ComponentActivity() {
    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    private val ruleRepository: RuleRepository by lazy { (application as CallFilterApplication).ruleRepository }
    private val settingsRepository: SettingsRepository by lazy { (application as CallFilterApplication).settingsRepository }
    private val history: Flow<List<BlockedCallEntity>> by lazy { (application as CallFilterApplication).database.blockedCallDao().observeRecent() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Caller numbers are sensitive; prevent screenshots, screen recording, and recents snapshots.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            AppUi(
                requestRole = ::requestScreeningRole,
                repository = ruleRepository,
                settingsRepository = settingsRepository,
                history = history,
                addRule = { rule -> lifecycleScope.launch { ruleRepository.add(rule) } },
                toggleRule = { rule -> lifecycleScope.launch { ruleRepository.toggleEnabled(rule) } },
                deleteRule = { rule -> lifecycleScope.launch { ruleRepository.delete(rule) } },
                setBlockPrivate = { value -> lifecycleScope.launch { settingsRepository.setBlockPrivateNumbers(value) } },
                setHistoryEnabled = { value -> lifecycleScope.launch { settingsRepository.setHistoryEnabled(value) } },
                clearHistory = { lifecycleScope.launch { (application as CallFilterApplication).database.blockedCallDao().clear() } },
                readDiagnostics = { (application as CallFilterApplication).diagnostics.readText() },
                clearDiagnostics = { (application as CallFilterApplication).diagnostics.clear() },
            )
        }
    }

    private fun requestScreeningRole() {
        val roleManager = getSystemService(Context.ROLE_SERVICE) as RoleManager
        if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
    }
}

@Composable
fun AppUi(
    requestRole: () -> Unit,
    repository: RuleRepository? = null,
    settingsRepository: SettingsRepository? = null,
    history: Flow<List<BlockedCallEntity>> = emptyFlow(),
    addRule: (Rule) -> Unit = {},
    toggleRule: (Rule) -> Unit = {},
    deleteRule: (Rule) -> Unit = {},
    setBlockPrivate: (Boolean) -> Unit = {},
    setHistoryEnabled: (Boolean) -> Unit = {},
    clearHistory: () -> Unit = {},
    readDiagnostics: () -> String = { "Diagnostics are unavailable in preview." },
    clearDiagnostics: () -> Unit = {},
) {
    val rules by repository?.observeRules()?.collectAsStateWithLifecycle(emptyList()) ?: remember { mutableStateOf(emptyList()) }
    val blockPrivate by settingsRepository?.blockPrivateNumbers?.collectAsStateWithLifecycle(false) ?: remember { mutableStateOf(false) }
    val historyEnabled by settingsRepository?.historyEnabled?.collectAsStateWithLifecycle(true) ?: remember { mutableStateOf(true) }
    val blockedCalls by history.collectAsStateWithLifecycle(emptyList())
    var input by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(RuleType.PREFIX) }
    var error by remember { mutableStateOf<String?>(null) }
    var warning by remember { mutableStateOf<String?>(null) }
    var pendingBroadRule by remember { mutableStateOf<Rule?>(null) }
    var diagnosticsVisible by remember { mutableStateOf(false) }
    var diagnosticsText by remember { mutableStateOf("") }
    val controller = remember { RuleEditorController() }

    fun validateAndAdd(addAnyway: Boolean = false) {
        val state = controller.validateForAdd(type, input, rules, addAnyway)
        error = state.error
        warning = state.warning
        pendingBroadRule = if (state.warning != null && state.pendingRule == null) {
            controller.validateForAdd(type, input, rules, addAnyway = true).pendingRule
        } else {
            null
        }
        state.pendingRule?.let { rule ->
            addRule(rule)
            input = ""
            warning = null
            pendingBroadRule = null
        }
    }

    MaterialTheme { Surface(Modifier.fillMaxSize()) { LazyColumn(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Call Filter", style = MaterialTheme.typography.headlineMedium)
            Text("Local-only Australian exact number and prefix call blocking.")
            Button(onClick = requestRole) { Text("Enable call filtering") }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = type == RuleType.EXACT, onClick = { type = RuleType.EXACT }, label = { Text("Exact") })
                FilterChip(selected = type == RuleType.PREFIX, onClick = { type = RuleType.PREFIX }, label = { Text("Prefix / range") })
            }
        }
        item {
            OutlinedTextField(value = input, onValueChange = { input = it; error = null; warning = null; pendingBroadRule = null }, label = { Text("Number or prefix, e.g. 02 8*") }, modifier = Modifier.fillMaxWidth(), isError = error != null)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            warning?.let { Text(it, color = MaterialTheme.colorScheme.tertiary) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { validateAndAdd() }, enabled = input.isNotBlank()) { Text("Add rule") }
                pendingBroadRule?.let { rule -> OutlinedButton(onClick = { addRule(rule); input = ""; warning = null; pendingBroadRule = null }) { Text("Add anyway") } }
            }
        }
        item { SettingsSection(blockPrivate, historyEnabled, setBlockPrivate, setHistoryEnabled, clearHistory) }
        item { Text("Rules", style = MaterialTheme.typography.titleMedium) }
        itemsIndexed(rules, key = { index, rule -> if (rule.id > 0) "rule-${rule.id}" else "rule-fallback-$index-${rule.value}" }) { _, rule -> RuleRow(rule, toggleRule, deleteRule) }
        item { Text("Blocked history", style = MaterialTheme.typography.titleMedium) }
        if (blockedCalls.isEmpty()) {
            item { Text(if (historyEnabled) "No blocked calls recorded yet." else "History recording is off.") }
        } else {
            itemsIndexed(blockedCalls, key = { index, call -> historyItemKey(call, index) }) { _, call -> HistoryRow(call) }
        }
        item { DiagnosticsSection(diagnosticsVisible, diagnosticsText, onToggle = {
            val newVisible = !diagnosticsVisible
            diagnosticsVisible = newVisible
            if (newVisible) diagnosticsText = readDiagnostics()
        }, onRefresh = { diagnosticsText = readDiagnostics() }, onClear = { clearDiagnostics(); diagnosticsText = readDiagnostics() }) }
        item { Text("Everything stays on this phone. No Internet permission is requested.", style = MaterialTheme.typography.bodySmall) }
    } } }
}

@Composable
private fun DiagnosticsSection(
    visible: Boolean,
    text: String,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Diagnostics", style = MaterialTheme.typography.titleMedium)
        Text("Local app diagnostics only; nothing is uploaded.", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onToggle) { Text(if (visible) "Hide logs" else "View logs") }
            if (visible) {
                OutlinedButton(onClick = onRefresh) { Text("Refresh") }
                OutlinedButton(onClick = onClear) { Text("Clear") }
            }
        }
        if (visible) Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SettingsSection(
    blockPrivate: Boolean,
    historyEnabled: Boolean,
    setBlockPrivate: (Boolean) -> Unit,
    setHistoryEnabled: (Boolean) -> Unit,
    clearHistory: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Settings", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Block private/unknown numbers", modifier = Modifier.weight(1f))
            Switch(checked = blockPrivate, onCheckedChange = setBlockPrivate)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Record blocked-call history", modifier = Modifier.weight(1f))
            Switch(checked = historyEnabled, onCheckedChange = setHistoryEnabled)
        }
        TextButton(onClick = clearHistory) { Text("Clear blocked-call history") }
    }
}

@Composable
private fun RuleRow(rule: Rule, onToggle: (Rule) -> Unit, onDelete: (Rule) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${rule.type}: ${rule.value}", modifier = Modifier.weight(1f))
        Text(if (rule.enabled) "Enabled" else "Disabled")
        TextButton(onClick = { onToggle(rule) }) { Text(if (rule.enabled) "Disable" else "Enable") }
        TextButton(onClick = { onDelete(rule) }) { Text("Delete") }
    }
}

@Composable
private fun HistoryRow(call: BlockedCallEntity) {
    Column {
        Text(call.phoneNumber)
        Text(formatBlockedCallTimestamp(call.timestamp), style = MaterialTheme.typography.bodySmall)
    }
}
