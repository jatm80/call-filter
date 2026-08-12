package com.jatm.callfilter

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.jatm.callfilter.data.RuleRepository
import com.jatm.callfilter.domain.Rule
import com.jatm.callfilter.domain.RuleType
import com.jatm.callfilter.ui.RuleEditorController
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    private val ruleRepository: RuleRepository by lazy { (application as CallFilterApplication).ruleRepository }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppUi(
                requestRole = ::requestScreeningRole,
                repository = ruleRepository,
                addRule = { rule -> lifecycleScope.launch { ruleRepository.add(rule) } },
                toggleRule = { rule -> lifecycleScope.launch { ruleRepository.toggleEnabled(rule) } },
                deleteRule = { rule -> lifecycleScope.launch { ruleRepository.delete(rule) } },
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
    addRule: (Rule) -> Unit = {},
    toggleRule: (Rule) -> Unit = {},
    deleteRule: (Rule) -> Unit = {},
) {
    val rules by repository?.observeRules()?.collectAsStateWithLifecycle(emptyList()) ?: remember { mutableStateOf(emptyList()) }
    var input by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(RuleType.PREFIX) }
    var error by remember { mutableStateOf<String?>(null) }
    var warning by remember { mutableStateOf<String?>(null) }
    var pendingBroadRule by remember { mutableStateOf<Rule?>(null) }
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

    MaterialTheme { Surface(Modifier.fillMaxSize()) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Call Filter", style = MaterialTheme.typography.headlineMedium)
        Text("Local-only Australian exact number and prefix call blocking.")
        Button(onClick = requestRole) { Text("Enable call filtering") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = type == RuleType.EXACT, onClick = { type = RuleType.EXACT }, label = { Text("Exact") })
            FilterChip(selected = type == RuleType.PREFIX, onClick = { type = RuleType.PREFIX }, label = { Text("Prefix / range") })
        }
        OutlinedTextField(value = input, onValueChange = { input = it; error = null; warning = null; pendingBroadRule = null }, label = { Text("Number or prefix, e.g. 02 8*") }, modifier = Modifier.fillMaxWidth(), isError = error != null)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        warning?.let { Text(it, color = MaterialTheme.colorScheme.tertiary) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { validateAndAdd() }, enabled = input.isNotBlank()) { Text("Add rule") }
            pendingBroadRule?.let { rule -> OutlinedButton(onClick = { addRule(rule); input = ""; warning = null; pendingBroadRule = null }) { Text("Add anyway") } }
        }
        RuleList(rules = rules, onToggle = toggleRule, onDelete = deleteRule)
        Text("Everything stays on this phone. No Internet permission is requested.", style = MaterialTheme.typography.bodySmall)
    } } }
}

@Composable
private fun RuleList(rules: List<Rule>, onToggle: (Rule) -> Unit, onDelete: (Rule) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(rules, key = { it.id }) { rule ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${rule.type}: ${rule.value}", modifier = Modifier.weight(1f))
                Text(if (rule.enabled) "Enabled" else "Disabled")
                TextButton(onClick = { onToggle(rule) }) { Text(if (rule.enabled) "Disable" else "Enable") }
                TextButton(onClick = { onDelete(rule) }) { Text("Delete") }
            }
        }
    }
}
