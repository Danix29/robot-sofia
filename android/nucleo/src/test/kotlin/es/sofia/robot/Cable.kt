package es.sofia.robot

import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/** Un cable de red hasta otro puerto. Con [mudo] se traga todo sin cerrar nada, como un portátil que se duerme. */
class Cable(destino: Int) : AutoCloseable {
    private val escucha = ServerSocket(0)
    private val abiertos = mutableListOf<Socket>()
    val puerto = escucha.localPort
    @Volatile var mudo = false

    init {
        thread(isDaemon = true) {
            while (!escucha.isClosed) {
                val a = runCatching { escucha.accept() }.getOrNull() ?: break
                val b = Socket("127.0.0.1", destino)
                synchronized(abiertos) { abiertos += a; abiertos += b }
                thread(isDaemon = true) { pasar(a.getInputStream(), b.getOutputStream()) }
                thread(isDaemon = true) { pasar(b.getInputStream(), a.getOutputStream()) }
            }
        }
    }

    private fun pasar(de: InputStream, a: OutputStream) = runCatching {
        val b = ByteArray(65536)
        while (true) {
            val n = de.read(b)
            if (n < 0) break
            if (!mudo) { a.write(b, 0, n); a.flush() }
        }
    }

    override fun close() {
        escucha.close()
        synchronized(abiertos) { abiertos.forEach { s -> try { s.close() } catch (_: java.io.IOException) { } } }
    }
}
