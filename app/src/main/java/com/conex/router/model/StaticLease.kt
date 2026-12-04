package com.conex.router.model

data class StaticLease(
    val id: String,
    val name: String,
    val macs: List<String>,
    val ip: String,
    val leaseTime: String? = null,
    val dnsEnabled: Boolean = true,
    val tag: String? = null,
    val duid: String? = null,
    val hostId: String? = null
)
