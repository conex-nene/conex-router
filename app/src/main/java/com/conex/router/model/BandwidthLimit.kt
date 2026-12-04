package com.conex.router.model

data class BandwidthLimit(
    val id: String,
    val name: String,
    val targetIp: String,
    val downloadKbps: Int,
    val uploadKbps: Int,
    val enabled: Boolean = true
)
