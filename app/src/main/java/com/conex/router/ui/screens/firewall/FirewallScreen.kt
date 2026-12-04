package com.conex.router.ui.screens.firewall

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.conex.router.model.FirewallRule
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirewallScreen(
    rules: List<FirewallRule>,
    rawOutput: String,
    onSaveRule: (FirewallRule) -> Unit,
    onToggleRule: (FirewallRule, Boolean) -> Unit,
    onRunCheck: () -> Unit,
    onInspectNft: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingRule by remember { mutableStateOf<FirewallRule?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        editingRule = FirewallRule(
                            id = "rule_${UUID.randomUUID().toString().take(8)}",
                            name = "",
                            enabled = true,
                            src = "lan",
                            dest = "wan",
                            protocols = listOf("tcp", "udp"),
                            target = "DROP"
                        )
                        showForm = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Nueva regla")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Reglas (${rules.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Raw / fw4") }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(rules, key = { it.id }) { rule ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.name.ifBlank { rule.id },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${rule.src} -> ${rule.dest ?: "ROUTER"} · ${rule.target}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val detalle = listOfNotNull(
                                        rule.srcIps.takeIf { it.isNotEmpty() }?.let { "IP orig: ${it.joinToString()}" },
                                        rule.destIps.takeIf { it.isNotEmpty() }?.let { "IP dest: ${it.joinToString()}" },
                                        rule.destPort?.takeIf { it.isNotBlank() }?.let { "Puertos: $it" },
                                        rule.protocols.takeIf { it.isNotEmpty() }?.let { "Proto: ${it.joinToString()}" }
                                    ).joinToString(" · ")
                                    if (detalle.isNotBlank()) {
                                        Text(
                                            text = detalle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingRule = rule
                                        showForm = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar regla")
                                }
                                Switch(
                                    checked = rule.enabled,
                                    onCheckedChange = { checked -> onToggleRule(rule, checked) }
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onRunCheck, modifier = Modifier.weight(1f)) {
                            Text("Validar (fw4 check)")
                        }
                        FilledTonalButton(onClick = onInspectNft, modifier = Modifier.weight(1f)) {
                            Text("Ver nft fw4")
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        tonalElevation = 2.dp,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            text = rawOutput.ifBlank { "Ejecuta una comprobación para ver la salida de fw4 o nftables." },
                            modifier = Modifier.padding(12.dp),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        if (showForm && editingRule != null) {
            FirewallRuleFormSheet(
                initial = editingRule!!,
                onDismiss = { showForm = false },
                onConfirm = { saved ->
                    onSaveRule(saved)
                    showForm = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirewallRuleFormSheet(
    initial: FirewallRule,
    onDismiss: () -> Unit,
    onConfirm: (FirewallRule) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var src by remember { mutableStateOf(initial.src) }
    var srcIps by remember { mutableStateOf(initial.srcIps.joinToString(", ")) }
    var dest by remember { mutableStateOf(initial.dest ?: "") }
    var destIps by remember { mutableStateOf(initial.destIps.joinToString(", ")) }
    var destPort by remember { mutableStateOf(initial.destPort ?: "") }
    var protoText by remember { mutableStateOf(initial.protocols.joinToString(", ")) }
    var target by remember { mutableStateOf(initial.target) }
    var extra by remember { mutableStateOf(initial.extra ?: "") }
    var enabled by remember { mutableStateOf(initial.enabled) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Regla de firewall",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre de la regla") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = src,
                    onValueChange = { src = it },
                    label = { Text("Zona origen (ej. lan)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dest,
                    onValueChange = { dest = it },
                    label = { Text("Zona destino (ej. wan)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = srcIps,
                onValueChange = { srcIps = it },
                label = { Text("IP/CIDR origen (separadas por coma)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = destIps,
                onValueChange = { destIps = it },
                label = { Text("IP/CIDR destino (separadas por coma)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = destPort,
                    onValueChange = { destPort = it },
                    label = { Text("Puerto(s) destino") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = protoText,
                    onValueChange = { protoText = it },
                    label = { Text("Proto (tcp, udp, icmp, all)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ACCEPT", "DROP", "REJECT").forEach { action ->
                    FilterChip(
                        selected = target.equals(action, ignoreCase = true),
                        onClick = { target = action },
                        label = { Text(action) }
                    )
                }
            }

            OutlinedTextField(
                value = extra,
                onValueChange = { extra = it },
                label = { Text("Parámetros extra nftables (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Regla activa")
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        onConfirm(
                            initial.copy(
                                name = name.trim(),
                                enabled = enabled,
                                src = src.trim().ifBlank { "lan" },
                                srcIps = srcIps.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                dest = dest.trim().ifBlank { null },
                                destIps = destIps.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                destPort = destPort.trim().ifBlank { null },
                                protocols = protoText.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() },
                                target = target,
                                extra = extra.trim().ifBlank { null }
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Aplicar regla")
                }
            }
        }
    }
}
