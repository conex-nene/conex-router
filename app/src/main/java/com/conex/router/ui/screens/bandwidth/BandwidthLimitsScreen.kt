package com.conex.router.ui.screens.bandwidth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.conex.router.model.BandwidthLimit
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BandwidthLimitsScreen(
    limits: List<BandwidthLimit>,
    onSaveLimit: (BandwidthLimit) -> Unit,
    onToggleLimit: (BandwidthLimit, Boolean) -> Unit,
    onDeleteLimit: (String) -> Unit
) {
    var editing by remember { mutableStateOf<BandwidthLimit?>(null) }
    var showSheet by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = BandwidthLimit(
                        id = "bw_${UUID.randomUUID().toString().take(8)}",
                        name = "",
                        targetIp = "",
                        downloadKbps = 1200,
                        uploadKbps = 600,
                        enabled = true
                    )
                    showSheet = true
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo límite")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Límites de ancho de banda",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(limits, key = { it.id }) { item ->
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
                                    text = item.name.ifBlank { item.targetIp },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "IP: ${item.targetIp}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Bajada: ${item.downloadKbps} Kbps · Subida: ${item.uploadKbps} Kbps",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            IconButton(
                                onClick = {
                                    editing = item
                                    showSheet = true
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar")
                            }
                            IconButton(onClick = { onDeleteLimit(item.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Borrar")
                            }
                            Switch(
                                checked = item.enabled,
                                onCheckedChange = { checked -> onToggleLimit(item, checked) }
                            )
                        }
                    }
                }
            }
        }

        if (showSheet && editing != null) {
            BandwidthLimitFormSheet(
                initial = editing!!,
                onDismiss = { showSheet = false },
                onConfirm = { saved ->
                    onSaveLimit(saved)
                    showSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BandwidthLimitFormSheet(
    initial: BandwidthLimit,
    onDismiss: () -> Unit,
    onConfirm: (BandwidthLimit) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var targetIp by remember { mutableStateOf(initial.targetIp) }
    var downText by remember { mutableStateOf(initial.downloadKbps.toString()) }
    var upText by remember { mutableStateOf(initial.uploadKbps.toString()) }
    var enabled by remember { mutableStateOf(initial.enabled) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Límite por IP",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Etiqueta (ej. TV Sala)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = targetIp,
                onValueChange = { targetIp = it },
                label = { Text("IP o subred (ej. 192.168.1.50)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = downText,
                    onValueChange = { downText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Bajada (Kbps)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = upText,
                    onValueChange = { upText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Subida (Kbps)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = downText == "1200",
                    onClick = { downText = "1200" },
                    label = { Text("1.2 Mbps") }
                )
                FilterChip(
                    selected = downText == "2000",
                    onClick = { downText = "2000" },
                    label = { Text("2 Mbps") }
                )
                FilterChip(
                    selected = downText == "5000",
                    onClick = { downText = "5000" },
                    label = { Text("5 Mbps") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Límite activo")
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
                                targetIp = targetIp.trim(),
                                downloadKbps = downText.toIntOrNull() ?: 1200,
                                uploadKbps = upText.toIntOrNull() ?: 600,
                                enabled = enabled
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    enabled = targetIp.isNotBlank()
                ) {
                    Text("Aplicar límite")
                }
            }
        }
    }
}
