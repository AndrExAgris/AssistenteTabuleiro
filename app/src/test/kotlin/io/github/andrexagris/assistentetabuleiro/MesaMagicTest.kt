package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.FaixasDiagonais
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.Lugar
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.lugares
import org.junit.Assert.assertEquals
import org.junit.Test

class MesaMagicTest {
    private fun ret(l: Lugar) = listOf(l.esq, l.topo, l.dir, l.base)

    @Test fun mesaVistaPeloJogadorDaEsquerda() {
        // Com 4, o jogador 1 (embaixo à esquerda) olha da borda esquerda: ele mesmo fica perto e à direita,
        // o jogador 2 perto e à esquerda, e os da direita da tela ficam à frente dele.
        val l = lugares(4)
        assertEquals(listOf(.5f, .5f, 1f, 1f), ret(l[0].vistoDe(90)))
        assertEquals(listOf(0f, .5f, .5f, 1f), ret(l[1].vistoDe(90)))
        assertEquals(listOf(0f, 0f, .5f, .5f), ret(l[2].vistoDe(90)))
        assertEquals(listOf(.5f, 0f, 1f, .5f), ret(l[3].vistoDe(90)))
    }

    @Test fun cadaJogadorSeVePertoDeSi() {
        // Visto do próprio lugar, o bloco de cada jogador encosta na borda de baixo.
        for (n in 2..6) lugares(n).forEach { l -> assertEquals(1f, l.vistoDe(l.graus).base, 1e-6f) }
    }

    @Test fun faixasDiagonaisTemAMesmaArea() {
        for (n in 3..5) {
            val divisas = (0..n).map { FaixasDiagonais.divisa(it.toFloat() / n) }
            divisas.zipWithNext().forEach { (a, b) -> assertEquals(1f / n, FaixasDiagonais.area(b) - FaixasDiagonais.area(a), 1e-5f) }
        }
        assertEquals(0f, FaixasDiagonais.divisa(0f), 0f)
        assertEquals(1f, FaixasDiagonais.divisa(1f), 1e-6f)
    }
}
