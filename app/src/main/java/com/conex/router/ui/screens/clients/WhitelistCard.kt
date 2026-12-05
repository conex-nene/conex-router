package com.conex.router.ui.screens.clients

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WhitelistCard(
    whitelistOn: Boolean,
    whitelistTest: Boolean,
    allowedCount: Int,
    onEnable: () -> Unit,
    onKeep: () -> Unit,
    onDisable: () -> Unit
) {
    var confirm by remember { mutableStateOf(false) }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("¿Activar lista blanca?") },
            text = {
                Text(
                    "Solo los $allowedCount dispositivos con IP fija tendrán internet. " +
                        "Los demás se quedarán sin internet.\n\n" +
                        "Empieza en modo prueba: se desactiva sola en 2 minutos si no tocas " +
                        "Mantener. El acceso del celular al router nunca se corta."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirm = false; onEnable() }) { Text("Probar 2 min") }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text("Cancelar") }
            }
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Lista blanca",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        when {
                            whitelistTest -> "Modo prueba: se desactiva sola en 2 minutos"
                            whitelistOn -> "Activa · solo dispositivos con IP fija usan internet"
                            allowedCount == 0 -> "Primero asigna IP fija a tus dispositivos"
                            else -> "Solo los $allowedCount dispositivos con IP fija usarán internet"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = whitelistOn,
                    onCheckedChange = { if (it) confirm = true else onDisable() },
                    enabled = whitelistOn || allowedCount > 0
                )
            }
            if (whitelistTest) {
                Button(onClick = onKeep, modifier = Modifier.fillMaxWidth()) {
                    Text("Mantener activa")
                }
            }
        }
    }
}
