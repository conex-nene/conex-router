package com.conex.router.data.ssh

data class RouterStats(
    val uptimeSec: Long,
    val load1: Double,
    val load5: Double,
    val load15: Double,
    val cpuPercent: Int,
    val ramPercent: Int,
    val flashPercent: Int,
    val downBytes: Long,
    val upBytes: Long,
    val downBps: Double,
    val upBps: Double
)

class StatsReader(
    private val client: LiveSshClient,
    private val iface: String = "br-lan"
) {
    private var lastCpuTotal = 0L
    private var lastCpuIdle = 0L
    private var lastRx = -1L
    private var lastTx = -1L
    private var lastTime = 0L

    suspend fun read(): RouterStats? {
        val res = client.execute(COMMAND)
        if (res.out.isBlank()) return null
        val parts = res.out.split("---").map { it.trim() }
        if (parts.size < 6) return null
        val now = System.currentTimeMillis()
        val ws = Regex("\\s+")

        val uptime = parts[0].split(" ")[0].toDoubleOrNull()?.toLong() ?: 0L
        val load = parts[1].split(" ")
        fun l(i: Int) = load.getOrNull(i)?.toDoubleOrNull() ?: 0.0

        val cpu = parts[2].split(ws).drop(1).take(8).mapNotNull { it.toLongOrNull() }
        val total = cpu.sum()
        val idle = cpu.getOrElse(3) { 0L } + cpu.getOrElse(4) { 0L }
        val dTotal = total - lastCpuTotal
        val dIdle = idle - lastCpuIdle
        val cpuPct =
            if (lastCpuTotal > 0 && dTotal > 0) (100 * (dTotal - dIdle) / dTotal).toInt() else 0
        lastCpuTotal = total
        lastCpuIdle = idle

        fun mem(key: String) =
            Regex("$key:\\s+(\\d+)").find(parts[3])?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val memTotal = mem("MemTotal")
        val memFree =
            if (parts[3].contains("MemAvailable")) mem("MemAvailable")
            else mem("MemFree") + mem("Buffers") + mem("Cached")
        val ramPct = if (memTotal > 0) (100 * (memTotal - memFree) / memTotal).toInt() else 0

        val df = parts[4].lines().last().trim().split(ws)
        val flashPct = df.getOrNull(df.size - 2)?.removeSuffix("%")?.toIntOrNull() ?: 0

        val line = parts[5].lines().firstOrNull { it.trim().startsWith("$iface:") }
        val nums = line?.substringAfter(":")?.trim()?.split(ws)?.mapNotNull { it.toLongOrNull() }
        val rx = nums?.getOrNull(0) ?: 0L
        val tx = nums?.getOrNull(8) ?: 0L
        val secs = (now - lastTime) / 1000.0
        val upBps = if (lastRx >= 0 && secs > 0) maxOf(0.0, (rx - lastRx) / secs) else 0.0
        val downBps = if (lastTx >= 0 && secs > 0) maxOf(0.0, (tx - lastTx) / secs) else 0.0
        lastRx = rx
        lastTx = tx
        lastTime = now

        return RouterStats(
            uptime, l(0), l(1), l(2), cpuPct, ramPct, flashPct, tx, rx, downBps, upBps
        )
    }

    private companion object {
        const val COMMAND =
            "cat /proc/uptime; echo ---; cat /proc/loadavg; echo ---; head -n1 /proc/stat; echo ---; " +
            "grep -E '^(MemTotal|MemAvailable|MemFree|Buffers|Cached):' /proc/meminfo; echo ---; " +
            "df /overlay | tail -n1; echo ---; cat /proc/net/dev"
    }
}
