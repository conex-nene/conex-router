package com.conex.router.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SystemActionsSection(
    systemInfo: String,
    onRestartService: (String) -> Unit,
    onRebootRouter: () -> Unit,
    onRefreshInfo: () -> Unit
) {
    var confirmReboot by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Sistema y servicios",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Surface(
            tonalElevation = 2.dp,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = systemInfo.ifBlank { "Pulsa Actualizar para consultar uptime, memoria y red." },
                modifier = Modifier.padding(12.dp),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRefreshInfo, modifier = Modifier.weight(1f)) {
                Text("Actualizar")
            }
            FilledTonalButton(onClick = { onRestartService("dnsmasq") }, modifier = Modifier.weight(1f)) {
                Text("Reiniciar DHCP/DNS")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { onRestartService("firewall") }, modifier = Modifier.weight(1f)) {
                Text("Recargar Firewall")
            }
            Button(
                onClick = { confirmReboot = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("Reiniciar router")
            }
        }
    }

    if (confirmReboot) {
        AlertDialog(
            onDismissRequest = { confirmReboot = false },
            title = { Text("¿Reiniciar el router?") },
            text = { Text("Se enviará el comando reboot al router OpenWrt y se cortará la conexión temporalmente.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReboot = false
                        onRebootRouter()
                    }
                ) {
                    Text("Reiniciar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmReboot = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
