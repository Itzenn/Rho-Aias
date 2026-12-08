package com.rhoaias.studio.domain.termux

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Servidor local (127.0.0.1) que recibe en vivo la salida de los comandos de Termux.
 * El script de Termux redirige su salida a /dev/tcp/127.0.0.1/<puerto>.
 * Cada conexión es una ejecución; la última línea "__RHO_EXIT__ <código>" indica el final.
 */
class LogServer(
    private val scope: CoroutineScope,
    private val onLine: (String) -> Unit,
    private val onExit: (Int) -> Unit,
    private val onConnect: () -> Unit = {},
) {
    private var server: ServerSocket? = null
    private var job: Job? = null
    private var current: Socket? = null

    val port: Int get() = server?.localPort ?: 0

    fun start() {
        if (server != null) return
        val s = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
        server = s
        job = scope.launch(Dispatchers.IO) {
            while (isActive) {
                val socket = try { s.accept() } catch (_: Exception) { break }
                current = socket
                onConnect()
                try {
                    BufferedReader(InputStreamReader(socket.getInputStream())).use { r ->
                        while (true) {
                            val line = r.readLine() ?: break
                            if (line.startsWith(EXIT_MARK)) {
                                onExit(line.removePrefix(EXIT_MARK).trim().toIntOrNull() ?: -1)
                            } else {
                                onLine(line)
                            }
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    try { socket.close() } catch (_: Exception) {}
                    current = null
                }
            }
        }
    }

    /** Cierra la conexión activa: el script de Termux recibe SIGPIPE y se detiene. */
    fun cancelCurrent() {
        try { current?.close() } catch (_: Exception) {}
    }

    fun stop() {
        cancelCurrent()
        try { server?.close() } catch (_: Exception) {}
        job?.cancel()
        server = null
    }

    companion object { const val EXIT_MARK = "__RHO_EXIT__" }
}
