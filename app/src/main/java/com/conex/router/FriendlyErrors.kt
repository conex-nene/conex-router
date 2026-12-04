package com.conex.router

fun friendlySshError(e: Throwable): String {
    val text = (e.javaClass.simpleName + " " + (e.message ?: "")).lowercase()
    return when {
        "authentication" in text || "auth" in text ->
            "Usuario o contraseña incorrectos"
        "timeout" in text || "timed out" in text ->
            "El router no responde. Revisa que estés en su WiFi"
        "refused" in text ->
            "El router rechazó la conexión. ¿SSH está activo?"
        "unreachable" in text || "unknownhost" in text || "no route" in text ->
            "No se encuentra el router. Revisa la IP y tu WiFi"
        "host key" in text || "hostkey" in text ->
            "La clave del router cambió"
        else -> "No se pudo conectar con el router"
    }
}
