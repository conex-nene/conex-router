package com.conex.router.data.repo

import com.conex.router.model.BandwidthLimit
import com.conex.router.model.FirewallRule
import com.conex.router.model.StaticLease

data class PortForwardRule(
    val id: String,
    val name: String,
    val src: String = "wan",
    val srcDip: String? = null,
    val srcPort: String,
    val dest: String = "lan",
    val destIp: String,
    val destPort: String,
    val proto: String = "tcp",
    val enabled: Boolean = true
)

data class NatRule(
    val id: String,
    val name: String,
    val src: String = "lan",
    val srcIp: String? = null,
    val destIp: String? = null,
    val snatIp: String? = null,
    val proto: String = "all",
    val target: String = "SNAT",
    val enabled: Boolean = true
)

object OpenWrtCommandBuilder {

    fun buildSaveStaticLease(lease: StaticLease): String {
        val sec = sanitizeId(lease.id)
        val cmds = mutableListOf(
            "uci delete dhcp.$sec 2>/dev/null || true",
            "uci set dhcp.$sec=host",
            "uci set dhcp.$sec.name=${shellQuote(lease.name.trim())}",
            "uci set dhcp.$sec.ip=${shellQuote(lease.ip.trim())}",
            "uci set dhcp.$sec.dns=${if (lease.dnsEnabled) "1" else "0"}"
        )
        lease.macs.map { it.trim().uppercase() }.filter { it.isNotEmpty() }.forEach { mac ->
            cmds += "uci add_list dhcp.$sec.mac=${shellQuote(mac)}"
        }
        if (!lease.leaseTime.isNullOrBlank()) {
            cmds += "uci set dhcp.$sec.leasetime=${shellQuote(lease.leaseTime.trim())}"
        }
        if (!lease.tag.isNullOrBlank()) {
            cmds += "uci set dhcp.$sec.tag=${shellQuote(lease.tag.trim())}"
        }
        if (!lease.duid.isNullOrBlank()) {
            cmds += "uci set dhcp.$sec.duid=${shellQuote(lease.duid.trim())}"
        }
        if (!lease.hostId.isNullOrBlank()) {
            cmds += "uci set dhcp.$sec.hostid=${shellQuote(lease.hostId.trim())}"
        }
        cmds += "uci commit dhcp && /etc/init.d/dnsmasq reload"
        return cmds.joinToString(" && ")
    }

    fun buildDeleteStaticLease(id: String): String {
        val sec = sanitizeId(id)
        return "uci delete dhcp.$sec && uci commit dhcp && /etc/init.d/dnsmasq reload"
    }

    fun buildSaveFirewallRule(rule: FirewallRule): String {
        val sec = sanitizeId(rule.id)
        val cmds = mutableListOf(
            "uci delete firewall.$sec 2>/dev/null || true",
            "uci set firewall.$sec=rule",
            "uci set firewall.$sec.name=${shellQuote(rule.name.trim())}",
            "uci set firewall.$sec.enabled=${if (rule.enabled) "1" else "0"}",
            "uci set firewall.$sec.src=${shellQuote(rule.src.trim())}",
            "uci set firewall.$sec.target=${shellQuote(rule.target.trim())}"
        )
        if (!rule.dest.isNullOrBlank()) {
            cmds += "uci set firewall.$sec.dest=${shellQuote(rule.dest.trim())}"
        }
        if (!rule.destPort.isNullOrBlank()) {
            cmds += "uci set firewall.$sec.dest_port=${shellQuote(rule.destPort.trim())}"
        }
        if (!rule.extra.isNullOrBlank()) {
            cmds += "uci set firewall.$sec.extra=${shellQuote(rule.extra.trim())}"
        }
        rule.srcIps.map { it.trim() }.filter { it.isNotEmpty() }.forEach { ip ->
            cmds += "uci add_list firewall.$sec.src_ip=${shellQuote(ip)}"
        }
        rule.srcMacs.map { it.trim().uppercase() }.filter { it.isNotEmpty() }.forEach { mac ->
            cmds += "uci add_list firewall.$sec.src_mac=${shellQuote(mac)}"
        }
        rule.destIps.map { it.trim() }.filter { it.isNotEmpty() }.forEach { ip ->
            cmds += "uci add_list firewall.$sec.dest_ip=${shellQuote(ip)}"
        }
        rule.protocols.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.forEach { proto ->
            cmds += "uci add_list firewall.$sec.proto=${shellQuote(proto)}"
        }
        cmds += "(fw4 check && uci commit firewall && fw4 reload) || (uci revert firewall && exit 1)"
        return cmds.joinToString(" && ")
    }

    fun buildReorderFirewallRule(sectionId: String, newIndex: Int): String {
        val sec = sanitizeId(sectionId)
        val idx = newIndex.coerceAtLeast(0)
        return "uci reorder firewall.$sec=$idx && (fw4 check && uci commit firewall && fw4 reload) || (uci revert firewall && exit 1)"
    }

    fun buildSavePortForward(pf: PortForwardRule): String {
        val sec = sanitizeId(pf.id)
        val cmds = mutableListOf(
            "uci delete firewall.$sec 2>/dev/null || true",
            "uci set firewall.$sec=redirect",
            "uci set firewall.$sec.name=${shellQuote(pf.name.trim())}",
            "uci set firewall.$sec.enabled=${if (pf.enabled) "1" else "0"}",
            "uci set firewall.$sec.src=${shellQuote(pf.src.trim())}",
            "uci set firewall.$sec.src_dport=${shellQuote(pf.srcPort.trim())}",
            "uci set firewall.$sec.dest=${shellQuote(pf.dest.trim())}",
            "uci set firewall.$sec.dest_ip=${shellQuote(pf.destIp.trim())}",
            "uci set firewall.$sec.dest_port=${shellQuote(pf.destPort.trim())}",
            "uci set firewall.$sec.proto=${shellQuote(pf.proto.trim().lowercase())}"
        )
        if (!pf.srcDip.isNullOrBlank()) {
            cmds += "uci set firewall.$sec.src_dip=${shellQuote(pf.srcDip.trim())}"
        }
        cmds += "(fw4 check && uci commit firewall && fw4 reload) || (uci revert firewall && exit 1)"
        return cmds.joinToString(" && ")
    }

    fun buildSaveNatRule(nat: NatRule): String {
        val sec = sanitizeId(nat.id)
        val cmds = mutableListOf(
            "uci delete firewall.$sec 2>/dev/null || true",
            "uci set firewall.$sec=nat",
            "uci set firewall.$sec.name=${shellQuote(nat.name.trim())}",
            "uci set firewall.$sec.enabled=${if (nat.enabled) "1" else "0"}",
            "uci set firewall.$sec.src=${shellQuote(nat.src.trim())}",
            "uci set firewall.$sec.proto=${shellQuote(nat.proto.trim().lowercase())}",
            "uci set firewall.$sec.target=${shellQuote(nat.target.trim().uppercase())}"
        )
        if (!nat.srcIp.isNullOrBlank()) {
            cmds += "uci set firewall.$sec.src_ip=${shellQuote(nat.srcIp.trim())}"
        }
        if (!nat.destIp.isNullOrBlank()) {
            cmds += "uci set firewall.$sec.dest_ip=${shellQuote(nat.destIp.trim())}"
        }
        if (!nat.snatIp.isNullOrBlank() && nat.target.equals("SNAT", ignoreCase = true)) {
            cmds += "uci set firewall.$sec.snat_ip=${shellQuote(nat.snatIp.trim())}"
        }
        cmds += "(fw4 check && uci commit firewall && fw4 reload) || (uci revert firewall && exit 1)"
        return cmds.joinToString(" && ")
    }

    fun buildApplyAllBandwidthLimits(limits: List<BandwidthLimit>, persistOnBoot: Boolean = true): String {
        val activeLimits = limits.filter { it.enabled && it.targetIp.isNotBlank() }

        val nftCmds = mutableListOf(
            "nft delete table inet conex_bw 2>/dev/null || true",
            "nft add table inet conex_bw",
            "nft 'add chain inet conex_bw download { type filter hook postrouting priority filter; policy accept; }'",
            "nft 'add chain inet conex_bw upload { type filter hook forward priority filter; policy accept; }'"
        )

        activeLimits.forEach { limit ->
            val downKBps = (limit.downloadKbps / 8).coerceAtLeast(1)
            val upKBps = (limit.uploadKbps / 8).coerceAtLeast(1)
            val ip = limit.targetIp.trim()
            nftCmds += "nft add rule inet conex_bw download ip daddr ${shellQuote(ip)} limit rate over $downKBps kbytes/second drop"
            nftCmds += "nft add rule inet conex_bw upload ip saddr ${shellQuote(ip)} limit rate over $upKBps kbytes/second drop"
        }

        val scriptBody = nftCmds.joinToString("\n")
        if (!persistOnBoot) {
            return nftCmds.joinToString(" && ")
        }

        return """
            cat <<'EOF' > /etc/conex_bw.sh
            #!/bin/sh
            $scriptBody
            EOF
            chmod +x /etc/conex_bw.sh
            grep -q '/etc/conex_bw.sh' /etc/rc.local 2>/dev/null || sed -i '/^exit 0/i /etc/conex_bw.sh' /etc/rc.local
            /etc/conex_bw.sh
        """.trimIndent()
    }

    fun buildRestartService(serviceName: String): String {
        val svc = serviceName.replace(Regex("[^a-zA-Z0-9_-]"), "")
        return "/etc/init.d/$svc restart"
    }

    fun buildRebootRouter(): String = "reboot"

    private fun sanitizeId(raw: String): String {
        val clean = raw.lowercase().replace(Regex("[^a-z0-9_]"), "_")
        return if (clean.isBlank() || clean.first().isDigit()) "item_$clean" else clean
    }

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\"'\"'") + "'"
}
