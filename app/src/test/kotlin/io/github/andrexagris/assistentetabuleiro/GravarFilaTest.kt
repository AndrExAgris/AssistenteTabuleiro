package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.dados.gravarFila
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class GravarFilaTest {
    @Test fun falhaAoGravarTentaDeNovoComOUltimoValor() = runBlocking {
        val fila = Channel<Pair<String, Int>>(Channel.UNLIMITED)
        val disco = mutableMapOf<String, Int>()
        var tentativas = 0
        fila.send("vida" to 40); fila.send("placar" to 1); fila.send("vida" to 39)
        gravarFila(fila, { it.first }, espera = 1) { lista ->
            tentativas++
            if (tentativas == 1) { fila.send("vida" to 38); fila.close(); throw IOException("cheio") }
            disco.putAll(lista)
        }
        assertEquals(2, tentativas)
        assertEquals(mapOf("vida" to 38, "placar" to 1), disco)
    }
}
