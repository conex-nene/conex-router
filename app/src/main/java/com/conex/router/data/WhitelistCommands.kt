package com.conex.router.data.ssh

object WhitelistCommands {

    private const val REMOVE =
        "uci -q delete firewall.conex_wl_gw; " +
            "uci -q delete firewall.conex_wl_allow; " +
            "uci -q delete firewall.conex_wl_deny; "

    private const val RELOAD = "uci commit firewall && /etc/init.d/firewall reload"

    fun enableWithTest(macs: List<String>, testSeconds: Int = 120): String {
        if (macs.isEmpty()) return "echo 'No hay dispositivos con IP fija' >&2; exit 1"
        val adds = macs.joinToString("; ") {
            "uci add_list firewall.conex_wl_allow.src_mac='${it.lowercase()}'"
        }
        return REMOVE +
            "GW=\$(ip route | awk '/^default/ {print \$3; exit}'); " +
            "if [ -n \"\$GW\" ]; then " +
            "uci set firewall.conex_wl_gw=rule; " +
            "uci set firewall.conex_wl_gw.name='Conex lista blanca gateway'; " +
            "uci set firewall.conex_wl_gw.src='lan'; " +
            "uci set firewall.conex_wl_gw.src_ip=\"\$GW\"; " +
            "uci set firewall.conex_wl_gw.dest='*'; " +
            "uci set firewall.conex_wl_gw.target='ACCEPT'; fi; " +
            "uci set firewall.conex_wl_allow=rule; " +
            "uci set firewall.conex_wl_allow.name='Conex lista blanca permitidos'; " +
            "uci set firewall.conex_wl_allow.src='lan'; " +
            "uci set firewall.conex_wl_allow.dest='*'; " +
            "uci set firewall.conex_wl_allow.target='ACCEPT'; " +
            adds + "; " +
            "uci set firewall.conex_wl_deny=rule; " +
            "uci set firewall.conex_wl_deny.name='Conex lista blanca bloquear resto'; " +
            "uci set firewall.conex_wl_deny.src='lan'; " +
            "uci set firewall.conex_wl_deny.dest='*'; " +
            "uci set firewall.conex_wl_deny.target='REJECT'; " +
            RELOAD + "; " +
            "touch /tmp/conex_wl_test; " +
            "( sleep $testSeconds; if [ -f /tmp/conex_wl_test ]; then " +
            "rm -f /tmp/conex_wl_test; " + REMOVE + RELOAD + "; fi ) >/dev/null 2>&1 &"
    }

    fun keep(): String = "rm -f /tmp/conex_wl_test"

    fun disable(): String = "rm -f /tmp/conex_wl_test; " + REMOVE + RELOAD
}
