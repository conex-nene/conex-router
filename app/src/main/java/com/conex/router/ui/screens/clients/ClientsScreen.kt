package com.conex.router.ui.screens.clients

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.conex.router.data.ssh.ClientInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientsScreen(
    clients: List<ClientInfo>?,
    error: String?,
    onBlock: (ClientInfo) -> Unit,
    onUnblock: (ClientInfo) -> Unit,
    onMakeStatic: (ClientInfo) -> Unit,
    onRemoveStatic: (ClientInfo) -> Unit,
    onWake: (ClientInfo) -> Unit,
    whitelistOn: Boolean,
    whitelistTest: Boolean,
    allowedCount: Int,
    onEnableWhitelist: () -> Unit,
    onKeepWhitelist: () -> Unit,
    onDisableWhitelist: () -> Unit
) {
    var filter by remember { mutableStateOf("Todos") }
    var expanded by remember { mutableStateOf<String?>(null) }
    val all = clients ?: emptyList()
    val counts = listOf(
        "Todos" to all.size,
        "WiFi" to all.count { it.online && it.wifi },
        "Cable" to all.count { it.online && !it.wifi },
        "Offline" to all.count { !it.online },
        "Bloqueados" to all.count { it.blocked }
    )
    val shown = all.filter {
        when (filter) {
            "WiFi" -> it.online && it.wifi
            "Cable" -> it.online && !it.wifi
            "Offline" -> !it.online
            "Bloqueados" -> it.blocked
            else -> true
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Clientes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("${all.size}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            counts.forEach { (name, count) ->
                FilterChip(
                    selected = filter == name,
                    onClick = { filter = name },
                    label = { Text("$name $count") }
                )
            }
        }
            WhitelistCard(
            whitelistOn, whitelistTest, allowedCount,
            onEnableWhitelist, onKeepWhitelist, onDisableWhitelist
        )
        if (clients == null && error == null) {
            Text("Leyendo clientes…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(shown, key = { it.mac }) { c ->
                ClientCard(
                    c = c,
                    expanded = expanded == c.mac,
                    onToggle = { expanded = if (expanded == c.mac) null else c.mac },
                    onBlock = { onBlock(c) },
                    onUnblock = { onUnblock(c) },
                    onMakeStatic = { onMakeStatic(c) },
                    onRemoveStatic = { onRemoveStatic(c) },
                    onWake = { onWake(c) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientCard(
    c: ClientInfo,
    expanded: Boolean,
    onToggle: () -> Unit,
    onBlock: () -> Unit,
    onUnblock: () -> Unit,
    onMakeStatic: () -> Unit,
    onRemoveStatic: () -> Unit,
    onWake: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth().clickable { onToggle() }) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (c.online && c.wifi) SignalBars(c.signalDbm) else StatusDot(c.online)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        c.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (c.online) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${c.ip} · ${c.mac.lowercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Tag(
                        if (!c.online) "OFFLINE" else if (c.wifi) "WIFI" else "CABLE",
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (c.isStatic) Tag("ESTÁTICA", MaterialTheme.colorScheme.primary)
                    if (c.blocked) Tag("BLOQUEADO", MaterialTheme.colorScheme.error)
                }
            }
            if (c.online && c.wifi) {
                Text(
                    "↓ ${rate(c.txMbps)}  ↑ ${rate(c.rxMbps)} Mb/s  ·  ${c.signalDbm ?: "—"} dBm",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (c.blocked) {
                        OutlinedButton(onClick = onUnblock) { Text("Desbloquear") }
                    } else {
                        OutlinedButton(
                            onClick = onBlock,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) { Text("Bloquear") }
                    }
                    if (c.isStatic) {
                        OutlinedButton(onClick = onRemoveStatic) { Text("Quitar IP fija") }
                    } else {
                        OutlinedButton(onClick = onMakeStatic, enabled = c.ip != "—") { Text("IP fija") }
                    }
                    OutlinedButton(onClick = onWake, enabled = !c.online) { Text("Despertar (WoL)") }
                }
            }
        }
    }
}

@Composable
private fun SignalBars(dbm: Int?) {
    val level = when {
        dbm == null -> 0
        dbm >= -60 -> 4
        dbm >= -70 -> 3
        dbm >= -80 -> 2
        else -> 1
    }
    val on = when {
        level >= 3 -> MaterialTheme.colorScheme.primary
        level == 2 -> Color(0xFFF5A623)
        else -> MaterialTheme.colorScheme.error
    }
    val off = MaterialTheme.colorScheme.outline
    Row(
        modifier = Modifier.width(24.dp).height(22.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for (i in 1..4) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((4 + i * 4).dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (i <= level) on else off)
            )
        }
    }
}

@Composable
private fun StatusDot(online: Boolean) {
    Box(modifier = Modifier.width(24.dp).height(22.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(
                    if (online) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline
                )
        )
    }
}

@Composable
private fun Tag(text: String, color: Color) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold
    )
}

private fun rate(v: Double?): String = v?.let { "%.0f".format(it) } ?: "—"
