package com.conex.router.data.ssh

import com.conex.router.model.CommandResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.transport.verification.PromiscuousVerifier
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class RouterSshConfig(
    val host: String,
    val port: Int = 22,
    val username: String = "root",
    val password: String? = null,
    val privateKeyPem: String? = null,
    val acceptUnknownHostKey: Boolean = true,
    val connectTimeoutMs: Int = 6000,
    val commandTimeoutSec: Long = 10
)

class SshRouterClient(private val config: RouterSshConfig) {

    suspend fun execute(command: String): CommandResult = withContext(Dispatchers.IO) {
        val ssh = SSHClient()
        try {
            if (config.acceptUnknownHostKey) {
                ssh.addHostKeyVerifier(PromiscuousVerifier())
            } else {
                ssh.loadKnownHosts()
            }
            ssh.connectTimeout = config.connectTimeoutMs
            ssh.connect(config.host, config.port)

            when {
                !config.privateKeyPem.isNullOrBlank() -> {
                    val keyProvider = ssh.loadKeys(config.privateKeyPem, null, null)
                    ssh.authPublickey(config.username, keyProvider)
                }
                !config.password.isNullOrBlank() -> {
                    ssh.authPassword(config.username, config.password)
                }
                else -> {
                    return@withContext CommandResult(-1, "", "Falta contraseña o llave SSH")
                }
            }

            ssh.startSession().use { session ->
                val cmd = session.exec(command)
                val stdout = BufferedReader(InputStreamReader(cmd.inputStream)).readText()
                val stderr = BufferedReader(InputStreamReader(cmd.errorStream)).readText()
                cmd.join(config.commandTimeoutSec, TimeUnit.SECONDS)
                val code = cmd.exitStatus ?: -1
                CommandResult(code, stdout.trim(), stderr.trim())
            }
        } catch (e: Exception) {
            CommandResult(-1, "", e.message ?: "Error de conexión SSH")
        } finally {
            try {
                if (ssh.isConnected) ssh.disconnect()
            } catch (_: Exception) {
            }
        }
    }
}
