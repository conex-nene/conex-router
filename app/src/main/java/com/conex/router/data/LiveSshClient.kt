package com.conex.router.data.ssh

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.transport.verification.PromiscuousVerifier
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class SshOutput(val code: Int, val out: String, val err: String)

class LiveSshClient(private val config: RouterSshConfig) {

    private var ssh: SSHClient? = null
    private val lock = Mutex()

    private fun connectNew(): SSHClient {
        val client = SSHClient()
        try {
            if (config.acceptUnknownHostKey) {
                client.addHostKeyVerifier(PromiscuousVerifier())
            } else {
                client.loadKnownHosts()
            }
            client.connectTimeout = config.connectTimeoutMs
            client.connect(config.host, config.port)
            when {
                !config.privateKeyPem.isNullOrBlank() -> {
                    val keys = client.loadKeys(config.privateKeyPem, null, null)
                    client.authPublickey(config.username, keys)
                }
                !config.password.isNullOrBlank() ->
                    client.authPassword(config.username, config.password)
                else -> error("Falta contraseña o llave")
            }
            return client
        } catch (e: Exception) {
            try { client.disconnect() } catch (_: Exception) {}
            throw e
        }
    }

    private fun runOnce(command: String): SshOutput {
        val client = ssh?.takeIf { it.isConnected && it.isAuthenticated }
            ?: connectNew().also { ssh = it }
        return client.startSession().use { session ->
            val cmd = session.exec(command)
            val out = BufferedReader(InputStreamReader(cmd.inputStream)).readText()
            val err = BufferedReader(InputStreamReader(cmd.errorStream)).readText()
            cmd.join(config.commandTimeoutSec, TimeUnit.SECONDS)
            SshOutput(cmd.exitStatus ?: -1, out.trim(), err.trim())
        }
    }

    suspend fun execute(command: String): SshOutput = lock.withLock {
        withContext(Dispatchers.IO) {
            try {
                runOnce(command)
            } catch (e: Exception) {
                close()
                try {
                    runOnce(command)
                } catch (e2: Exception) {
                    close()
                    SshOutput(-1, "", e2.message ?: "Error de conexión SSH")
                }
            }
        }
    }

            fun close() {
        val c = ssh
        ssh = null
        if (c != null) {
            Thread {
                try { c.disconnect() } catch (_: Exception) {}
            }.start()
        }
    }
}
