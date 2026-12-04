package com.conex.router.ui.screens.dhcp

import androidx.compose.animation.AnimatedVisibility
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
import com.conex.router.model.StaticLease
import java.util.UUID

data class ActiveLeaseUi(
    val mac: String,
    val ip: String,
    val hostname: String,
    val expiresIn: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaticLeasesScreen(
    leases: List<StaticLease>,
    activeClients: List<ActiveLeaseUi>,
    onSaveLease: (StaticLease) -> Unit,
    onDeleteLease: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingLease by remember { mutableStateOf<StaticLease?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingLease = StaticLease(
                        id = "host_${UUID.randomUUID().toString().take(8)}",
                        name = "",
                        macs = listOf(""),
                        ip = "",
                        dnsEnabled = true
                    )
                    showForm = true
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nueva IP estática")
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
                    text = { Text("Reservas (${leases.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Leases activos (${activeClients.size})") }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(leases, key = { it.id }) { lease ->
                        StaticLeaseCard(
                            lease = lease,
                            onEdit = {
                                editingLease = lease
                                showForm = true
                            },
                            onDelete = { onDeleteLease(lease.id) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(activeClients, key = { it.mac }) { client ->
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
                                        text = client.hostname.ifBlank { "Sin hostname" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${client.ip} · ${client.mac.uppercase()}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "Expira en: ${client.expiresIn}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        editingLease = StaticLease(
                                            id = "host_${client.mac.takeLast(5).replace(":", "")}",
                                            name = client.hostname,
                                            macs = listOf(client.mac.uppercase()),
                                            ip = client.ip,
                                            dnsEnabled = true
                                        )
                                        showForm = true
                                    }
                                ) {
                                    Text("Fijar IP")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showForm && editingLease != null) {
            StaticLeaseFormSheet(
                initial = editingLease!!,
                onDismiss = { showForm = false },
                onConfirm = { saved ->
                    onSaveLease(saved)
                    showForm = false
                }
            )
        }
    }
}

@Composable
private fun StaticLeaseCard(
    lease: StaticLease,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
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
                    text = lease.name.ifBlank { lease.id },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "IP: ${lease.ip}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "MAC: ${lease.macs.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
                if (!lease.tag.isNullOrBlank() || !lease.leaseTime.isNullOrBlank()) {
                    Text(
                        text = listOfNotNull(
                            lease.tag?.let { "Tag: $it" },
                            lease.leaseTime?.let { "Lease: $it" }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Editar")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaticLeaseFormSheet(
    initial: StaticLease,
    onDismiss: () -> Unit,
    onConfirm: (StaticLease) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var macInput by remember { mutableStateOf(initial.macs.joinToString(", ")) }
    var ipInput by remember { mutableStateOf(initial.ip) }
    var leaseTime by remember { mutableStateOf(initial.leaseTime ?: "") }
    var tag by remember { mutableStateOf(initial.tag ?: "") }
    var dnsEnabled by remember { mutableStateOf(initial.dnsEnabled) }
    var showAdvanced by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Configurar IP estática",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre / Hostname") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = macInput,
                onValueChange = { macInput = it },
                label = { Text("Dirección MAC (una o varias separadas por coma)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = ipInput,
                onValueChange = { ipInput = it },
                label = { Text("IP fija (ej. 192.168.1.50 o ignore)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = ipInput.trim().equals("ignore", ignoreCase = true),
                    onClick = { ipInput = "ignore" },
                    label = { Text("Marcar ignore") }
                )
                FilterChip(
                    selected = showAdvanced,
                    onClick = { showAdvanced = !showAdvanced },
                    label = { Text("Opciones avanzadas") }
                )
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = leaseTime,
                        onValueChange = { leaseTime = it },
                        label = { Text("Lease time (ej. 12h, 24h, infinite)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { tag = it },
                        label = { Text("Tag DHCP personalizado") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Registrar en DNS local")
                        Switch(checked = dnsEnabled, onCheckedChange = { dnsEnabled = it })
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        val macs = macInput.split(",")
                            .map { it.trim().uppercase() }
                            .filter { it.isNotEmpty() }
                        onConfirm(
                            initial.copy(
                                name = name.trim(),
                                macs = macs,
                                ip = ipInput.trim(),
                                leaseTime = leaseTime.trim().ifBlank { null },
                                tag = tag.trim().ifBlank { null },
                                dnsEnabled = dnsEnabled
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    enabled = macInput.isNotBlank() && ipInput.isNotBlank()
                ) {
                    Text("Guardar y aplicar")
                }
            }
        }
    }
}
