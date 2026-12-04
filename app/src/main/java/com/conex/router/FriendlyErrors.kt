package com.conex.router

fun isErrorMessage(raw: String): Boolean =
    raw.trimStart().startsWith("Error", ignoreCase = true)

fun friendlySshMessage(raw: String): String {
    if (!isErrorMessage(raw)) return raw
    val text = raw.lowercase()
    return when {
        "authentication" in text || "auth fail" in text ->
            "Usuario o contraseña incorrectos"
        "timeout" in text || "timed out" in text ->
            "El router no responde. Revisa que estés en su WiFi"
        "refused" in text ->
            "El router rechazó la conexión. ¿SSH está activo?"
        "unreachable" in text || "unknownhost" in text || "no route" in text ->
            "No se encuentra el router. Revisa la IP y tu WiFi"
        "host key" in text || "hostkey" in text ->
            "La clave del router cambió"
        else -> {
            val detail = raw.substringAfter(":", raw).trim()
            "No se pudo conectar con el router\n\nDetalle: $detail"
        }
    }
}

fun friendlySshError(e: Throwable): String =
    friendlySshMessage("Error SSH: " + e.javaClass.simpleName + " " + (e.message ?: ""))
