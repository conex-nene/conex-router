package com.conex.router.data.repo

import com.conex.router.model.FirewallRule
import com.conex.router.model.StaticLease
import com.conex.router.ui.screens.dhcp.ActiveLeaseUi
import java.util.concurrent.TimeUnit

object OpenWrtParsers {

    fun parseActiveLeases(rawOutput: String, nowEpochSec: Long = System.currentTimeMillis() / 1000): List<ActiveLeaseUi> {
        return rawOutput.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split(Regex("\\s+"))
                if (parts.size < 4) return@mapNotNull null
                val expiry = parts[0].toLongOrNull() ?: 0L
                val mac = parts[1].uppercase()
                val ip = parts[2]
                val hostname = if (parts[3] == "*") "" else parts[3]
                val diffSec = (expiry - nowEpochSec).coerceAtLeast(0L)
                val hours = TimeUnit.SECONDS.toHours(diffSec)
                val mins = TimeUnit.SECONDS.toMinutes(diffSec) % 60
                val expiresText = if (expiry == 0L) "Estático" else "${hours}h ${mins}m"
                ActiveLeaseUi(
                    mac = mac,
                    ip = ip,
                    hostname = hostname,
                    expiresIn = expiresText
                )
            }
            .toList()
    }

    fun parseStaticLeases(uciDhcpOutput: String): List<StaticLease> {
        val sections = mutableMapOf<String, MutableMap<String, MutableList<String>>>()

        for (rawLine in uciDhcpOutput.lineSequence()) {
            val line = rawLine.trim()
            if (!line.startsWith("dhcp.")) continue
            val rest = line.removePrefix("dhcp.")
            val eqIdx = rest.indexOf('=')
            if (eqIdx == -1) continue
            val keyPath = rest.substring(0, eqIdx)
            val rawVal = unquoteUci(rest.substring(eqIdx + 1))

            val dotIdx = keyPath.indexOf('.')
            if (dotIdx == -1) {
                if (rawVal == "host") {
                    sections.putIfAbsent(keyPath, mutableMapOf())
                }
            } else {
                val secName = keyPath.substring(0, dotIdx)
                val optName = keyPath.substring(dotIdx + 1)
                val map = sections.putIfAbsent(secName, mutableMapOf()) ?: sections[secName]!!
                map.putIfAbsent(optName, mutableListOf())
                map[optName]!!.add(rawVal)
            }
        }

        return sections.mapNotNull { (secId, opts) ->
            if (opts.isEmpty() && !secId.startsWith("cfg")) return@mapNotNull null
            val macs = opts["mac"]?.map { it.uppercase() } ?: emptyList()
            val ip = opts["ip"]?.firstOrNull() ?: ""
            if (macs.isEmpty() && ip.isBlank()) return@mapNotNull null

            StaticLease(
                id = secId,
                name = opts["name"]?.firstOrNull() ?: secId,
                macs = macs,
                ip = ip,
                leaseTime = opts["leasetime"]?.firstOrNull(),
                dnsEnabled = opts["dns"]?.firstOrNull() != "0",
                tag = opts["tag"]?.firstOrNull(),
                duid = opts["duid"]?.firstOrNull(),
                hostId = opts["hostid"]?.firstOrNull()
            )
        }
    }

    fun parseFirewallRules(uciFirewallOutput: String): List<FirewallRule> {
        val ruleSections = linkedSetOf<String>()
        val optsBySec = mutableMapOf<String, MutableMap<String, MutableList<String>>>()

        for (rawLine in uciFirewallOutput.lineSequence()) {
            val line = rawLine.trim()
            if (!line.startsWith("firewall.")) continue
            val rest = line.removePrefix("firewall.")
            val eqIdx = rest.indexOf('=')
            if (eqIdx == -1) continue

            val keyPath = rest.substring(0, eqIdx)
            val rawVal = unquoteUci(rest.substring(eqIdx + 1))
            val dotIdx = keyPath.indexOf('.')

            if (dotIdx == -1) {
                if (rawVal == "rule") {
                    ruleSections.add(keyPath)
                    optsBySec.putIfAbsent(keyPath, mutableMapOf())
                }
            } else {
                val secName = keyPath.substring(0, dotIdx)
                val optName = keyPath.substring(dotIdx + 1)
                val map = optsBySec.putIfAbsent(secName, mutableMapOf()) ?: optsBySec[secName]!!
                map.putIfAbsent(optName, mutableListOf())
                map[optName]!!.add(rawVal)
            }
        }

        return ruleSections.mapNotNull { secId ->
            val opts = optsBySec[secId] ?: return@mapNotNull null
            FirewallRule(
                id = secId,
                name = opts["name"]?.firstOrNull() ?: secId,
                enabled = opts["enabled"]?.firstOrNull() != "0",
                src = opts["src"]?.firstOrNull() ?: "*",
                srcIps = opts["src_ip"] ?: emptyList(),
                srcMacs = opts["src_mac"]?.map { it.uppercase() } ?: emptyList(),
                dest = opts["dest"]?.firstOrNull(),
                destIps = opts["dest_ip"] ?: emptyList(),
                destPort = opts["dest_port"]?.firstOrNull(),
                protocols = opts["proto"]?.flatMap { it.split(Regex("\\s+")) }?.filter { it.isNotBlank() }
                    ?: listOf("all"),
                target = opts["target"]?.firstOrNull() ?: "ACCEPT",
                extra = opts["extra"]?.firstOrNull()
            )
        }
    }

    private fun unquoteUci(value: String): String {
        val v = value.trim()
        return if (v.length >= 2 && v.startsWith("'") && v.endsWith("'")) {
            v.substring(1, v.length - 1).replace("'\"'\"'", "'")
        } else {
            v
        }
    }
}
