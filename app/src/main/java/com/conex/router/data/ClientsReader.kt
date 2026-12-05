package com.conex.router.data.ssh

data class ClientInfo(
    val mac: String,
    val ip: String,
    val name: String,
    val online: Boolean,
    val wifi: Boolean,
    val signalDbm: Int?,
    val rxMbps: Double?,
    val txMbps: Double?,
    val isStatic: Boolean,
    val staticSection: String?,
    val blocked: Boolean
)

private class HostEntry {
    var isHost = false
    var name = ""
    var mac = ""
    var ip = ""
}

private class AssocEntry(val signal: Int) {
    var rx: Double? = null
    var tx: Double? = null
}

class ClientsReader(private val client: LiveSshClient) {

    var whitelistOn = false
    var whitelistTest = false
    suspend fun read(): List<ClientInfo>? {
        val res = client.execute(COMMAND)
        if (res.out.isBlank()) return null
        val parts = res.out.split("@@@").map { it.trim() }
        if (parts.size < 5) return null
        val ws = Regex("\\s+")

        val leases = HashMap<String, Pair<String, String>>()
        parts[0].lines().forEach { line ->
            val f = line.trim().split(ws)
            if (f.size >= 4) leases[f[1].uppercase()] = Pair(f[2], f[3])
        }

        val arp = HashMap<String, String>()
        parts[1].lines().drop(1).forEach { line ->
            val f = line.trim().split(ws)
            if (f.size >= 4 && f[2] == "0x2" && f[3] != "00:00:00:00:00:00") {
                arp[f[3].uppercase()] = f[0]
            }
        }

        val assoc = HashMap<String, AssocEntry>()
        var current: AssocEntry? = null
        parts[2].lines().forEach { raw ->
            val line = raw.trim()
            val m = MAC_LINE.find(line)
            if (m != null) {
                val e = AssocEntry(m.groupValues[2].toIntOrNull() ?: 0)
                assoc[m.groupValues[1].uppercase()] = e
                current = e
            } else {
                val r = RATE_LINE.find(line)
                val e = current
                if (r != null && e != null) {
                    val v = r.groupValues[2].toDoubleOrNull()
                    if (r.groupValues[1] == "RX") e.rx = v else e.tx = v
                }
            }
        }

        val hosts = LinkedHashMap<String, HostEntry>()
        parts[3].lines().forEach { line ->
            val m = UCI_LINE.find(line.trim()) ?: return@forEach
            val section = m.groupValues[1]
            val option = m.groupValues[2]
            val value = m.groupValues[3]
            val h = hosts.getOrPut(section) { HostEntry() }
            when (option) {
                "" -> if (value == "host") h.isHost = true
                "name" -> h.name = value
                "mac" -> h.mac = value.replace("'", "").trim().split(" ")[0].uppercase()
                "ip" -> h.ip = value
            }
        }

        val staticByMac = HashMap<String, Pair<String, HostEntry>>()
        hosts.forEach { (section, h) ->
            if (h.isHost && h.mac.isNotBlank()) staticByMac[h.mac] = Pair(section, h)
        }

        val blocked = HashSet<String>()
        whitelistOn = parts[4].contains("conex_wl_deny")
        whitelistTest = parts[4].contains("conex_wl_test_active")
        BLOCK_ID.findAll(parts[4]).forEach { blocked.add(it.groupValues[1]) }

        val allMacs = LinkedHashSet<String>()
        allMacs.addAll(leases.keys)
        allMacs.addAll(staticByMac.keys)
        allMacs.addAll(assoc.keys)
        allMacs.addAll(arp.keys)

        return allMacs.map { mac ->
            val lease = leases[mac]
            val st = staticByMac[mac]
            val a = assoc[mac]
            val leaseName = lease?.second?.takeIf { it != "*" && it.isNotBlank() }
            val staticName = st?.second?.name?.takeIf { it.isNotBlank() }
            ClientInfo(
                mac = mac,
                ip = lease?.first ?: st?.second?.ip?.takeIf { it.isNotBlank() } ?: arp[mac] ?: "—",
                name = staticName ?: leaseName ?: "(sin nombre)",
                online = a != null || arp.containsKey(mac),
                wifi = a != null,
                signalDbm = a?.signal,
                rxMbps = a?.rx,
                txMbps = a?.tx,
                isStatic = st != null,
                staticSection = st?.first,
                blocked = blocked.contains(mac.replace(":", "").lowercase())
            )
        }.sortedWith(compareByDescending<ClientInfo> { it.online }.thenBy { ipKey(it.ip) })
    }

    private fun ipKey(ip: String): Long =
        ip.split(".").fold(0L) { acc, p -> acc * 256 + (p.toLongOrNull() ?: 0L) }

    private companion object {
        val MAC_LINE = Regex("^([0-9A-Fa-f]{2}(?::[0-9A-Fa-f]{2}){5})\\s+(-?\\d+)\\s*dBm")
        val RATE_LINE = Regex("(RX|TX):\\s*([\\d.]+)\\s*MBit/s")
        val UCI_LINE = Regex("""^dhcp\.([^.=]+)(?:\.(\w+))?='?(.*?)'?$""")
        val BLOCK_ID = Regex("conex_block_([0-9a-f]{12})")

        const val COMMAND =
            "cat /tmp/dhcp.leases 2>/dev/null; echo @@@; " +
            "cat /proc/net/arp; echo @@@; " +
            "for i in \$(iwinfo 2>/dev/null | awk '/ESSID/ {print \$1}'); do iwinfo \$i assoclist 2>/dev/null; done; echo @@@; " +
            "uci -q show dhcp | grep -E '=host\$|\\.(name|mac|ip)='; echo @@@; " +
            "uci -q show firewall | grep -E 'conex_block_|conex_wl_deny'; " +
            "[ -f /tmp/conex_wl_test ] && echo conex_wl_test_active; true"
    }
}
