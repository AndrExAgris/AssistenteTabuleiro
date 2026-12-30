package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.ui.kit.comMascara
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.ModoRoleta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.EstadoRoleta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.EstadoGenerico
import io.github.andrexagris.assistentetabuleiro.logica.Monte
import io.github.andrexagris.assistentetabuleiro.logica.SorteioNumeros
import io.github.andrexagris.assistentetabuleiro.logica.dividirEmTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SorteioTest {
    @Test fun semRepeticaoTiraOsJaSorteados() {
        // De 1 a 4 sem repetir: se saiu 3, o próximo só pode dar 1, 2 ou 4.
        val s = SorteioNumeros(1, 4, semRepeticao = true, sorteados = listOf(3))
        repeat(200) { semente ->
            val (r, _) = s.sortear(1, Random(semente))
            assertTrue(r.single() in setOf(1, 2, 4))
        }
    }

    @Test fun semRepeticaoEsvaziaOMonteSemRepetir() {
        repeat(30) { semente ->
            var s = SorteioNumeros(1, 10, semRepeticao = true)
            val saidos = mutableListOf<Int>()
            val rnd = Random(semente)
            repeat(10) { val (r, novo) = s.sortear(1, rnd); saidos += r; s = novo }
            assertEquals((1..10).toList(), saidos.sorted())
            assertTrue(s.esgotado)
            assertEquals(emptyList<Int>(), s.sortear(1, rnd).first)
            assertEquals(10, s.reiniciar().restantes)
        }
    }

    @Test fun variosDeUmaVezSemRepeticao() {
        val (r, s) = SorteioNumeros(1, 6, semRepeticao = true).sortear(6, Random(7))
        assertEquals((1..6).toList(), r.sorted())
        assertEquals(0L, s.restantes)
        // Pedir mais do que sobrou devolve só o que tinha.
        val (r2, _) = SorteioNumeros(1, 6, semRepeticao = true, sorteados = listOf(1, 2, 3, 4)).sortear(5, Random(1))
        assertEquals(setOf(5, 6), r2.toSet())
    }

    @Test fun intervaloEnormeSemRepeticao() {
        val (r, _) = SorteioNumeros(1, 1_000_000_000, semRepeticao = true).sortear(1000, Random(3))
        assertEquals(1000, r.toSet().size)
        assertTrue(r.all { it in 1..1_000_000_000 })
    }

    @Test fun negativosEIntervaloDeUm() {
        val (r, _) = SorteioNumeros(-5, -5).sortear(3, Random(1))
        assertEquals(listOf(-5, -5, -5), r)
        val (r2, _) = SorteioNumeros(-3, 3, semRepeticao = true).sortear(7, Random(2))
        assertEquals((-3..3).toList(), r2.sorted())
    }

    @Test fun comRepeticaoCobreOIntervaloTodo() {
        val (r, s) = SorteioNumeros(1, 4).sortear(2000, Random(5))
        assertEquals(setOf(1, 2, 3, 4), r.toSet())
        assertEquals(4L, s.restantes)
    }

    @Test fun intervaloInvertidoNaoSorteia() {
        assertEquals(emptyList<Int>(), SorteioNumeros(5, 1).sortear(1, Random(1)).first)
    }

    @Test fun monteSemRepeticao() {
        var m = Monte(52, semRepeticao = true)
        val saidas = mutableListOf<Int>()
        val rnd = Random(9)
        while (!m.esgotado) { val (r, novo) = m.tirar(5, rnd); saidas += r; m = novo }
        assertEquals((0 until 52).toList(), saidas.sorted())
        assertEquals(52, m.reembaralhar().restantes)
    }

    @Test fun timesEquilibrados() {
        val t = dividirEmTimes((1..7).toList(), 3, Random(1))
        assertEquals(listOf(3, 2, 2), t.map { it.size })
        assertEquals((1..7).toList(), t.flatten().sorted())
    }

    @Test fun apagarUmaListaNaoMexeNasOutras() {
        val e = EstadoGenerico(lista = 1, montesLista = mapOf(0 to Monte(3, true, listOf(1)), 1 to Monte(4), 2 to Monte(5, true, listOf(2, 4)))).semLista(1)
        assertEquals(0, e.lista)
        assertEquals(mapOf(0 to Monte(3, true, listOf(1)), 1 to Monte(5, true, listOf(2, 4))), e.montesLista)
        assertEquals(1, EstadoRoleta(modo = ModoRoleta.Lista, lista = 2, resultado = "x").semLista(1).lista)
        assertEquals("x", EstadoRoleta(modo = ModoRoleta.Lista, lista = 2, resultado = "x").semLista(1).resultado)
        assertEquals(null, EstadoRoleta(modo = ModoRoleta.Lista, lista = 1, resultado = "x").semLista(1).resultado)
    }

    @Test fun mascaraDeData() {
        assertEquals("30/12/2026", comMascara("30122026", "##/##/####"))
        assertEquals("30", comMascara("30", "##/##/####"))
        assertEquals("30/1", comMascara("301", "##/##/####"))
        assertEquals("", comMascara("", "##:##"))
    }
}
