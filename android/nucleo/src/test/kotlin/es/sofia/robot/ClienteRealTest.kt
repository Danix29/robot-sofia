package es.sofia.robot

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** Contra el servidor de verdad de Sofía, con un asistente de mentira (herramientas/cerebro_prueba.py). */
class ClienteRealTest {
    @Test fun `empareja, pregunta y recibe la voz del servidor real`() {
        val python = File("C:/Claude/voice_assistant/.venv/Scripts/python.exe")
        assumeTrue(python.exists(), "no está Sofía en este equipo")
        val guion = File("../../herramientas/cerebro_prueba.py").canonicalPath
        val p = ProcessBuilder(python.path, "-X", "utf8", guion, "--puerto", "8797").redirectError(ProcessBuilder.Redirect.DISCARD).start()
        val alcance = CoroutineScope(Dispatchers.Default)
        try {
            val salida = p.inputStream.bufferedReader()
            val datos = Json.parseToJsonElement(generateSequence { salida.readLine() }.first { it.startsWith("{") }).jsonObject.mapValues { it.value.jsonPrimitive.content }
            runBlocking {
                withTimeout(15_000) {
                    assertEquals(datos["huella"], Cliente.huella(datos.getValue("url")))
                    val id = Cliente.emparejar(datos.getValue("url"), datos.getValue("pin"), "mesa", datos.getValue("huella"))
                    val c = Cliente(id, alcance); c.arrancar()
                    var hz = 0
                    var muestras = 0
                    c.sucesos.onEach { s ->
                        when (s) {
                            is Suceso.Conectado -> {
                                assertContentEquals(File("C:/Claude/voice_assistant/models/wake_sofia.npz").readBytes(), s.modeloNombre)   // el de hoy: Sofía lo reentrena sola
                                c.enviarCaptura(Oro.pcm("frase1"), 0.95f, 25600, true)
                            }
                            is Suceso.Frase -> { hz = s.hz; muestras = s.pcm.size; c.avisar("played", "id" to JsonPrimitive(s.id)) }
                            else -> Unit
                        }
                    }.first { it == Suceso.Sigue }
                    assertEquals(22050 to 22050, hz to muestras)
                    c.parar()
                }
            }
        } finally {
            alcance.cancel(); p.outputStream.close(); if (!p.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) p.destroyForcibly()
        }
    }
}
