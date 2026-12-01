package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.Categoria
import io.github.andrexagris.assistentetabuleiro.logica.FichaSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.JogadorSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.Lado
import io.github.andrexagris.assistentetabuleiro.logica.Maravilha
import io.github.andrexagris.assistentetabuleiro.logica.SeteWonders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SeteWondersTest {
    @Test fun cienciaSemCuringas() {
        assertEquals(0, SeteWonders.pontosCiencia(0, 0, 0))
        assertEquals(1, SeteWonders.pontosCiencia(1, 0, 0))
        assertEquals(10, SeteWonders.pontosCiencia(1, 1, 1)) // 1 + 1 + 1 + 7
        assertEquals(21, SeteWonders.pontosCiencia(3, 2, 1)) // exemplo do planejamento
        assertEquals(26, SeteWonders.pontosCiencia(2, 2, 2)) // 4 + 4 + 4 + 14
        assertEquals(16, SeteWonders.pontosCiencia(4, 0, 0))
    }

    @Test fun explicacaoDaCiencia() {
        assertEquals("3² + 2² + 1² + 7 × 1 = 21", SeteWonders.ciencia(3, 2, 1, 0).explicacao())
    }

    @Test fun curingaCompletaOTrio() {
        // 1, 1, 0 + 1 curinga: completar o trio (1,1,1 = 10) rende mais que 2,1,0 (5).
        val c = SeteWonders.ciencia(1, 1, 0, 1)
        assertEquals(10, c.pontos)
        assertEquals(Triple(1, 1, 1), Triple(c.t, c.c, c.e))
    }

    @Test fun curingaVaiParaOMaiorQuandoRendeMais() {
        // 4, 0, 0 + 1 curinga: 5² = 25 é melhor que 4² + 1 = 17.
        val c = SeteWonders.ciencia(4, 0, 0, 1)
        assertEquals(25, c.pontos)
        assertEquals(5, c.t)
    }

    @Test fun doisCuringasTestaTodasAsCombinacoes() {
        // 3, 3, 1 + 2: (3,3,3) = 27 + 21 = 48; (5,3,1) = 25 + 9 + 1 + 7 = 42; (4,4,1) = 16 + 16 + 1 + 7 = 40.
        assertEquals(48, SeteWonders.ciencia(3, 3, 1, 2).pontos)
        // 0, 0, 0 + 2: (2,0,0) = 4 é o melhor (1,1,0 = 2).
        assertEquals(4, SeteWonders.ciencia(0, 0, 0, 2).pontos)
        // Força bruta conferindo todas as distribuições de até 3 curingas.
        for (t in 0..4) for (c in 0..4) for (e in 0..4) for (k in 0..3) {
            var melhor = 0
            for (a in 0..k) for (b in 0..(k - a)) melhor = maxOf(melhor, SeteWonders.pontosCiencia(t + a, c + b, e + k - a - b))
            assertEquals("t=$t c=$c e=$e k=$k", melhor, SeteWonders.ciencia(t, c, e, k).pontos)
        }
    }

    @Test fun moedasArredondamParaBaixo() {
        assertEquals(0, SeteWonders.pontosMoedas(2))
        assertEquals(1, SeteWonders.pontosMoedas(3))
        assertEquals(2, SeteWonders.pontosMoedas(8))
        assertEquals(3, SeteWonders.pontosMoedas(9))
        assertEquals(0, SeteWonders.pontosMoedas(0))
    }

    @Test fun totalSomaTodasAsColunas() {
        val f = FichaSeteWonders(militar = -2, moedas = 10, maravilha = 10, civis = 15, comercio = 4, guildas = 6, tabuas = 3, compassos = 2, engrenagens = 1)
        val p = SeteWonders.pontuar(f)
        assertEquals(-2, p[Categoria.Militar])
        assertEquals(3, p[Categoria.Moedas])
        assertEquals(21, p[Categoria.Ciencia])
        assertEquals(-2 + 3 + 10 + 15 + 4 + 6 + 21, p.total)
    }

    @Test fun empateNoTotalVenceQuemTemMaisMoedas() {
        val a = FichaSeteWonders(civis = 20, moedas = 3)   // 21
        val b = FichaSeteWonders(civis = 19, moedas = 6)   // 21, mais moedas
        val c = FichaSeteWonders(civis = 10)               // 10
        val r = SeteWonders.ranking(listOf(a, b, c))
        assertEquals(listOf(1, 0, 2), r.map { it.indice })
        assertEquals(listOf(1, 2, 3), r.map { it.posicao })
        assertEquals(listOf(true, false, false), r.map { it.vencedor })
    }

    @Test fun empateNoTotalENasMoedasDivideAVitoria() {
        val a = FichaSeteWonders(civis = 20, moedas = 5)
        val b = FichaSeteWonders(guildas = 20, moedas = 5)
        val c = FichaSeteWonders(civis = 30, moedas = 0)
        val r = SeteWonders.ranking(listOf(a, b, c))
        assertEquals(2, r[0].indice)
        assertEquals(listOf(1, 2, 2), r.map { it.posicao })
        val dividida = SeteWonders.ranking(listOf(a, b))
        assertTrue(dividida.all { it.vencedor && it.posicao == 1 })
    }

    @Test fun vencedoresPorCategoria() {
        val a = FichaSeteWonders(militar = 5, civis = 10)
        val b = FichaSeteWonders(militar = 5, civis = 3, tabuas = 1)
        val v = SeteWonders.vencedoresPorCategoria(listOf(a, b))
        assertEquals(setOf(0, 1), v[Categoria.Militar])
        assertEquals(setOf(0), v[Categoria.Civis])
        assertEquals(setOf(1), v[Categoria.Ciencia])
        assertEquals(emptySet<Int>(), v[Categoria.Guildas]) // ninguém pontuou
    }

    @Test fun sorteioDeMaravilhasNaoRepete() {
        repeat(50) { semente ->
            val jogadores = List(7) { JogadorSeteWonders("J$it") }.toMutableList()
            jogadores[2] = jogadores[2].copy(maravilha = Maravilha.Rodes, lado = Lado.B)
            val r = SeteWonders.sortearMaravilhas(jogadores, null, Random(semente))
            assertEquals(7, r.mapNotNull { it.maravilha }.toSet().size)
            assertEquals(Maravilha.Rodes, r[2].maravilha)
            assertEquals(Lado.B, r[2].lado)
            assertTrue(r.all { it.lado != null })
        }
    }

    @Test fun sorteioComLadoFixo() {
        val r = SeteWonders.sortearMaravilhas(List(3) { JogadorSeteWonders("J$it") }, Lado.A, Random(1))
        assertTrue(r.all { it.lado == Lado.A })
        assertFalse(r.any { it.maravilha == null })
    }
}
