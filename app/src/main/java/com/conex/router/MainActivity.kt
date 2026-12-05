package com.conex.router

import com.conex.router.data.ssh.WhitelistCommands
import androidx.compose.material.icons.filled.Devices
import com.conex.router.data.ssh.ClientCommands
import com.conex.router.data.ssh.ClientInfo
import com.conex.router.data.ssh.ClientsReader
import com.conex.router.ui.screens.clients.ClientsScreen
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import com.conex.router.ui.screens.dashboard.DashboardScreen
import com.conex.router.data.ssh.LiveSshClient
import com.conex.router.data.ssh.RouterStats
import com.conex.router.data.ssh.StatsReader
import kotlinx.coroutines.delay
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.security.Security
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.DeviceHub
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.conex.router.data.prefs.RouterProfile
import com.conex.router.data.prefs.RouterProfileStore
import com.conex.router.data.repo.OpenWrtCommandBuilder
import com.conex.router.data.repo.OpenWrtParsers
import com.conex.router.data.ssh.SshRouterClient
import com.conex.router.model.BandwidthLimit
import com.conex.router.model.FirewallRule
import com.conex.router.model.StaticLease
import com.conex.router.ui.screens.bandwidth.BandwidthLimitsScreen
import com.conex.router.ui.screens.dhcp.ActiveLeaseUi
import com.conex.router.ui.screens.dhcp.StaticLeasesScreen
import com.conex.router.ui.screens.firewall.FirewallScreen
import com.conex.router.ui.screens.profiles.RouterProfilesScreen
import kotlinx.coroutines.launch

private enum class AppDestination(
    val label: String,
    val icon: ImageVector
) {
    DHCP("IPs / DHCP", Icons.Default.DeviceHub),
    FIREWALL("Firewall", Icons.Default.Security),
    BANDWIDTH("Ancho banda", Icons.Default.Speed),
    ROUTERS("Routers", Icons.Default.Router)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        Security.removeProvider("BC")
        Security.insertProviderAt(BouncyCastleProvider(), 1)
        super.onCreate(savedInstanceState)
        val store = RouterProfileStore(applicationContext)

        setContent {
            ConexTheme {
                ConexRouterApp(store = store)
            }
        }
    }
}

@Composable
private fun ConexRouterApp(store: RouterProfileStore) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentDest by remember { mutableStateOf(AppDestination.DHCP) }
    var profiles by remember { mutableStateOf(store.getProfiles()) }
    var activeId by remember { mutableStateOf(store.getActiveProfileId()) }

    var staticLeases by remember { mutableStateOf<List<StaticLease>>(emptyList()) }
    var activeClients by remember { mutableStateOf<List<ActiveLeaseUi>>(emptyList()) }
    var firewallRules by remember { mutableStateOf<List<FirewallRule>>(emptyList()) }
    var bandwidthLimits by remember { mutableStateOf<List<BandwidthLimit>>(emptyList()) }
    var rawFirewallOutput by remember { mutableStateOf("") }
    var profileStatus by remember { mutableStateOf<String?>(null) }
    var stats by remember { mutableStateOf<RouterStats?>(null) }
    var statsError by remember { mutableStateOf<String?>(null) }
    var downHistory by remember { mutableStateOf<List<Float>>(emptyList()) }
    var upHistory by remember { mutableStateOf<List<Float>>(emptyList()) }

    var showClients by remember { mutableStateOf(false) }
    var clients by remember { mutableStateOf<List<ClientInfo>?>(null) }
    var clientsError by remember { mutableStateOf<String?>(null) }
    var clientsTick by remember { mutableStateOf(0) }
    var whitelistOn by remember { mutableStateOf(false) }
    var whitelistTest by remember { mutableStateOf(false) }
    val activeProfile: RouterProfile? = remember(profiles, activeId) {
        profiles.firstOrNull { it.id == activeId } ?: profiles.firstOrNull()
    }

    fun reloadRouterData(profile: RouterProfile?) {
        if (profile == null) return
        scope.launch {
            val client = SshRouterClient(profile.toSshConfig())
            val dhcpRes = client.execute("uci show dhcp")
            val leasesRes = client.execute("cat /tmp/dhcp.leases 2>/dev/null || true")
            val fwRes = client.execute("uci show firewall")

            if (dhcpRes.isSuccess) {
                staticLeases = OpenWrtParsers.parseStaticLeases(dhcpRes.stdout)
            } else {
                snackbarHostState.showSnackbar("Error DHCP: ${dhcpRes.stderr.ifBlank { "sin respuesta" }}")
            }
            if (leasesRes.isSuccess) {
                activeClients = OpenWrtParsers.parseActiveLeases(leasesRes.stdout)
            }
            if (fwRes.isSuccess) {
                firewallRules = OpenWrtParsers.parseFirewallRules(fwRes.stdout)
            }
        }
    }

    fun runRouterCommand(cmd: String, successMsg: String, onSuccessReload: Boolean = true) {
        val profile = activeProfile
        if (profile == null) {
            currentDest = AppDestination.ROUTERS
            return
        }
        scope.launch {
            val client = SshRouterClient(profile.toSshConfig())
            val res = client.execute(cmd)
            if (res.isSuccess) {
                snackbarHostState.showSnackbar(successMsg)
                if (onSuccessReload) reloadRouterData(profile)
            } else {
                val err = res.stderr.ifBlank { res.stdout.ifBlank { "Error al ejecutar comando" } }
                snackbarHostState.showSnackbar("Fallo: $err")
            }
        }
    }

    fun syncBandwidthLimits(updatedList: List<BandwidthLimit>, msg: String) {
        bandwidthLimits = updatedList
        runRouterCommand(
            cmd = OpenWrtCommandBuilder.buildApplyAllBandwidthLimits(updatedList, persistOnBoot = true),
            successMsg = msg,
            onSuccessReload = false
        )
    }

    LaunchedEffect(activeProfile?.id) {
        if (activeProfile != null) {
            reloadRouterData(activeProfile)
        } else {
            currentDest = AppDestination.ROUTERS
        }
    }
        var showPanel by remember { mutableStateOf(store.getActiveProfileId() != null) }
        val onDashboard = showPanel
    LaunchedEffect(activeProfile?.id, onDashboard) {
        if (!onDashboard || activeProfile == null) return@LaunchedEffect
        val live = LiveSshClient(activeProfile.toSshConfig())
        val reader = StatsReader(live)
        stats = null
        statsError = null
        downHistory = emptyList()
        upHistory = emptyList()
        try {
            while (true) {
                val s = reader.read()
                if (s == null) {
                    statsError = "No se pudo leer el router"
                } else {
                    statsError = null
                    stats = s
                    downHistory = (downHistory + s.downBps.toFloat()).takeLast(60)
                    upHistory = (upHistory + s.upBps.toFloat()).takeLast(60)
                }
                delay(3000)
            }
        } finally {
            live.close()
        }
    }

        LaunchedEffect(activeProfile?.id, showClients, clientsTick) {
        if (!showClients || activeProfile == null) return@LaunchedEffect
        val live = LiveSshClient(activeProfile.toSshConfig())
        val reader = ClientsReader(live)
        try {
            while (true) {
                val list = reader.read()
                if (list == null) {
                    clientsError = "No se pudo leer los clientes"
                } else {
                    clientsError = null
                    clients = list
                    whitelistOn = reader.whitelistOn
                    whitelistTest = reader.whitelistTest
                }
                delay(5000)
            }
        } finally {
            live.close()
        }
    }

    fun clientAction(cmd: String, msg: String) {
        runRouterCommand(cmd = cmd, successMsg = msg, onSuccessReload = false)
        scope.launch {
            delay(2500)
            clientsTick++
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar { NavigationBarItem(
                selected = showPanel,
                onClick = { showPanel = true; showClients = false },
                icon = { Icon(Icons.Filled.Dashboard, contentDescription = "Panel") },
                label = { Text("Panel") },
                alwaysShowLabel = false
            )
            NavigationBarItem(
                selected = showClients,
                onClick = { showClients = true; showPanel = false },
                icon = { Icon(Icons.Filled.Devices, contentDescription = "Clientes") },
                label = { Text("Clientes") },
                alwaysShowLabel = false
            )
                AppDestination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = !showPanel && !showClients && currentDest == dest,
                        onClick = { showPanel = false; showClients = false; currentDest = dest },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                        alwaysShowLabel = false
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
  if (showPanel) {
    DashboardScreen(
        routerName = activeProfile?.let { it.label.ifBlank { it.host } } ?: "Sin router",
        stats = stats,
        downHistory = downHistory,
        upHistory = upHistory,
        error = statsError,
        onReboot = {
            runRouterCommand(
                cmd = "(sleep 1; reboot) >/dev/null 2>&1 &",
                successMsg = "Reiniciando router…",
                onSuccessReload = false
            )
        }
    )
} else when (currentDest) {
    AppDestination.DHCP -> StaticLeasesScreen(
                    leases = staticLeases,
                    activeClients = activeClients,
                    onSaveLease = { lease ->
                        runRouterCommand(
                            cmd = OpenWrtCommandBuilder.buildSaveStaticLease(lease),
                            successMsg = "IP estática guardada y dnsmasq recargado"
                        )
                    },
                    onDeleteLease = { id ->
                        runRouterCommand(
                            cmd = OpenWrtCommandBuilder.buildDeleteStaticLease(id),
                            successMsg = "Reserva eliminada"
                        )
                    }
                )

                AppDestination.FIREWALL -> FirewallScreen(
                    rules = firewallRules,
                    rawOutput = rawFirewallOutput,
                    onSaveRule = { rule ->
                        runRouterCommand(
                            cmd = OpenWrtCommandBuilder.buildSaveFirewallRule(rule),
                            successMsg = "Regla de firewall aplicada"
                        )
                    },
                    onToggleRule = { rule, enabled ->
                        runRouterCommand(
                            cmd = OpenWrtCommandBuilder.buildSaveFirewallRule(rule.copy(enabled = enabled)),
                            successMsg = if (enabled) "Regla activada" else "Regla pausada"
                        )
                    },
                    onRunCheck = {
                        val profile = activeProfile ?: return@FirewallScreen
                        scope.launch {
                            val res = SshRouterClient(profile.toSshConfig()).execute("fw4 check 2>&1")
                            rawFirewallOutput = res.stdout.ifBlank { res.stderr }.ifBlank { "fw4 check OK (sin salida)" }
                        }
                    },
                    onInspectNft = {
                        val profile = activeProfile ?: return@FirewallScreen
                        scope.launch {
                            val res = SshRouterClient(profile.toSshConfig()).execute("nft list table inet fw4 2>&1")
                            rawFirewallOutput = res.stdout.ifBlank { res.stderr }
                        }
                    }
                )

                AppDestination.BANDWIDTH -> BandwidthLimitsScreen(
                    limits = bandwidthLimits,
                    onSaveLimit = { saved ->
                        val next = bandwidthLimits.toMutableList().apply {
                            val idx = indexOfFirst { it.id == saved.id }
                            if (idx >= 0) this[idx] = saved else add(saved)
                        }
                        syncBandwidthLimits(next, "Límite aplicado y guardado al inicio")
                    },
                    onToggleLimit = { item, enabled ->
                        val next = bandwidthLimits.map {
                            if (it.id == item.id) it.copy(enabled = enabled) else it
                        }
                        syncBandwidthLimits(
                            next,
                            if (enabled) "Límite activado" else "Límite pausado"
                        )
                    },
                    onDeleteLimit = { id ->
                        val next = bandwidthLimits.filterNot { it.id == id }
                        syncBandwidthLimits(next, "Límite eliminado")
                    }
                )

                AppDestination.ROUTERS -> RouterProfilesScreen(
                    profiles = profiles,
                    activeProfileId = activeProfile?.id,
                    statusMessage = profileStatus,
                    onSelectProfile = { id ->
                        store.setActiveProfileId(id)
                        activeId = id
                        profileStatus = "Perfil activo actualizado"
                    },
                    onSaveProfile = { saved ->
                        store.upsertProfile(saved, makeActive = true)
                        profiles = store.getProfiles()
                        activeId = store.getActiveProfileId()
                        profileStatus = "Guardado: ${saved.label.ifBlank { saved.host }}"
                    },
                    onDeleteProfile = { id ->
                        store.deleteProfile(id)
                        profiles = store.getProfiles()
                        activeId = store.getActiveProfileId()
                    },
                    onTestConnection = { profile ->
                        scope.launch {
                            profileStatus = "Conectando a ${profile.host}:${profile.port}..."
                            val res = SshRouterClient(profile.toSshConfig())
                                .execute("uname -a && uci get system.@system[0].hostname 2>/dev/null || true")
                            profileStatus = if (res.isSuccess) {
                                "Conexión OK:\n${res.stdout}"
                            } else {
                                "Error SSH:\n${res.stderr.ifBlank { "No se pudo conectar" }}"
                            }
                        }
                    }
                )
            }
        }
    }
}
