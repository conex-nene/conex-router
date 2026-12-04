package com.conex.router.ui.screens.profiles

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.conex.router.data.prefs.RouterProfile
import com.conex.router.friendlySshMessage
import com.conex.router.isErrorMessage
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterProfilesScreen(
    profiles: List<RouterProfile>,
    activeProfileId: String?,
    statusMessage: String?,
    onSelectProfile: (String) -> Unit,
    onSaveProfile: (RouterProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onTestConnection: (RouterProfile) -> Unit
) {
    var editing by remember { mutableStateOf<RouterProfile?>(null) }
    var showSheet by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = RouterProfile(
                        id = "router_${UUID.randomUUID().toString().take(8)}",
                        label = "",
                        host = "",
                        port = 22,
                        username = "root"
                    )
                    showSheet = true
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo router")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Routers OpenWrt",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            if (!statusMessage.isNullOrBlank()) {
                Surface(
                    tonalElevation = 2.dp,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                                        Text(
                        text = friendlySshMessage(statusMessage),
                        modifier = Modifier.padding(12.dp),
                        color = if (isErrorMessage(statusMessage)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(profiles, key = { it.id }) { profile ->
                    val isActive = profile.id == activeProfileId
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = profile.label.ifBlank { profile.host },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (isActive) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = "Activo",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${profile.username}@${profile.host}:${profile.port}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editing = profile
                                        showSheet = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                                }
                                IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Borrar")
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!isActive) {
                                    Button(onClick = { onSelectProfile(profile.id) }) {
                                        Text("Usar router")
                                    }
                                }
                                OutlinedButton(onClick = { onTestConnection(profile) }) {
                                    Text("Probar SSH")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSheet && editing != null) {
            RouterProfileFormSheet(
                initial = editing!!,
                onDismiss = { showSheet = false },
                onConfirm = { saved ->
                    onSaveProfile(saved)
                    showSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RouterProfileFormSheet(
    initial: RouterProfile,
    onDismiss: () -> Unit,
    onConfirm: (RouterProfile) -> Unit
) {
    var label by remember { mutableStateOf(initial.label) }
    var host by remember { mutableStateOf(initial.host) }
    var portText by remember { mutableStateOf(initial.port.toString()) }
    var username by remember { mutableStateOf(initial.username) }
    var password by remember { mutableStateOf(initial.password ?: "") }
    var privateKey by remember { mutableStateOf(initial.privateKeyPem ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Perfil de router",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Nombre (ej. OpenWrt Principal)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("IP o Hostname") },
                    singleLine = true,
                    modifier = Modifier.weight(2f)
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Puerto") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Usuario SSH (por defecto root)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Contraseña SSH") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = privateKey,
                onValueChange = { privateKey = it },
                label = { Text("Llave privada PEM (opcional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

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
                                label = label.trim(),
                                host = host.trim(),
                                port = portText.toIntOrNull() ?: 22,
                                username = username.trim().ifBlank { "root" },
                                password = password.ifBlank { null },
                                privateKeyPem = privateKey.trim().ifBlank { null }
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    enabled = host.isNotBlank()
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}
