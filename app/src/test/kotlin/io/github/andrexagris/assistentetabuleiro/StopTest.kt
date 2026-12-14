package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.Stop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StopTest {
    @Test
    fun categoriasDoMinijogosSemRepetir() {
        assertEquals(4, Stop.GRUPOS.size)
        assertEquals(90, Stop.CATEGORIAS.size)
        assertEquals(Stop.CATEGORIAS.size, Stop.CATEGORIAS.toSet().size)
        assertEquals("Nome", Stop.CATEGORIAS.first())
    }

    @Test
    fun naoSorteiaExcluidasNemRepete() {
        var saidas = ""
        val r = Random(7)
        repeat(21) {
            val l = Stop.sortearLetra(Stop.EXCLUIDAS_PADRAO, saidas, r)!!
            assertTrue(l !in Stop.EXCLUIDAS_PADRAO)
            assertTrue("$l repetiu", l !in saidas)
            saidas = Stop.registrar(saidas, Stop.EXCLUIDAS_PADRAO, l)
        }
        assertEquals(21, saidas.length)
        // Todas saíram: o próximo sorteio recomeça a rodada.
        val l = Stop.sortearLetra(Stop.EXCLUIDAS_PADRAO, saidas, r)!!
        assertEquals(l.toString(), Stop.registrar(saidas, Stop.EXCLUIDAS_PADRAO, l))
    }

    @Test
    fun todasExcluidasNaoSorteia() {
        assertNull(Stop.sortearLetra(Stop.ALFABETO, "", Random(1)))
        assertEquals('A', Stop.sortearLetra(Stop.ALFABETO.drop(1), "", Random(1)))
    }
}
