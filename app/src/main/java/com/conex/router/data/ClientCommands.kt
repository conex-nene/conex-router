package com.conex.router.data.ssh

object ClientCommands {

    private fun key(mac: String) = mac.replace(":", "").lowercase()

    private fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"

    private fun cleanName(name: String): String {
        val c = name.replace(Regex("[^A-Za-z0-9_-]"), "-").trim('-')
        return c.ifBlank { "cliente" }
    }

    fun block(mac: String): String {
        val id = "conex_block_" + key(mac)
        return "uci set firewall.$id=rule; " +
            "uci set firewall.$id.name=${q("Conex bloqueo $mac")}; " +
            "uci set firewall.$id.src='lan'; " +
            "uci set firewall.$id.src_mac=${q(mac)}; " +
            "uci set firewall.$id.dest='*'; " +
            "uci set firewall.$id.target='REJECT'; " +
            "uci commit firewall && /etc/init.d/firewall reload"
    }

    fun unblock(mac: String): String {
        val id = "conex_block_" + key(mac)
        return "uci -q delete firewall.$id; " +
            "uci commit firewall && /etc/init.d/firewall reload"
    }

    fun makeStatic(mac: String, ip: String, name: String): String {
        val id = "conex_host_" + key(mac)
        return "uci set dhcp.$id=host; " +
            "uci set dhcp.$id.name=${q(cleanName(name))}; " +
            "uci set dhcp.$id.mac=${q(mac)}; " +
            "uci set dhcp.$id.ip=${q(ip)}; " +
            "uci commit dhcp && /etc/init.d/dnsmasq reload"
    }

    fun removeStatic(section: String): String =
        "uci -q delete dhcp.$section; " +
            "uci commit dhcp && /etc/init.d/dnsmasq reload"

    fun wake(mac: String): String =
        "if command -v etherwake >/dev/null 2>&1; then etherwake -i br-lan ${q(mac)}; " +
            "else echo 'Falta instalar etherwake: opkg update && opkg install etherwake' >&2; exit 1; fi"
}
