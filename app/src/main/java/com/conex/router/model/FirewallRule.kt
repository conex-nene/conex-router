package com.conex.router.model

data class FirewallRule(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val src: String = "lan",
    val srcIps: List<String> = emptyList(),
    val srcMacs: List<String> = emptyList(),
    val dest: String? = "wan",
    val destIps: List<String> = emptyList(),
    val destPort: String? = null,
    val protocols: List<String> = listOf("tcp", "udp"),
    val target: String = "DROP",
    val extra: String? = null
)
