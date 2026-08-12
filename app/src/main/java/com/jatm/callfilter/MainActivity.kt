package com.jatm.callfilter

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jatm.callfilter.domain.RuleType

class MainActivity : ComponentActivity() {
    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { AppUi(::requestScreeningRole) } }
    private fun requestScreeningRole() {
        val roleManager = getSystemService(Context.ROLE_SERVICE) as RoleManager
        if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
    }
}

@Composable fun AppUi(requestRole: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(RuleType.PREFIX) }
    MaterialTheme { Surface(Modifier.fillMaxSize()) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Call Filter", style = MaterialTheme.typography.headlineMedium)
        Text("Local-only Australian exact number and prefix call blocking.")
        Button(onClick = requestRole) { Text("Enable call filtering") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = type == RuleType.EXACT, onClick = { type = RuleType.EXACT }, label = { Text("Exact") })
            FilterChip(selected = type == RuleType.PREFIX, onClick = { type = RuleType.PREFIX }, label = { Text("Prefix / range") })
        }
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Number or prefix, e.g. 02 8*") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { /* Persistence UI comes in next slice. */ }, enabled = input.isNotBlank()) { Text("Add rule") }
        Text("Everything stays on this phone. No Internet permission is requested.", style = MaterialTheme.typography.bodySmall)
    } } }
}
