package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.DadoRolado
import io.github.andrexagris.assistentetabuleiro.logica.Descarte
import io.github.andrexagris.assistentetabuleiro.logica.ExpressaoDados
import io.github.andrexagris.assistentetabuleiro.logica.TermoDados
import io.github.andrexagris.assistentetabuleiro.logica.TipoWod
import io.github.andrexagris.assistentetabuleiro.logica.WoD
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DadosTest {
    @Test fun lerExpressoes() {
        assertEquals(listOf(TermoDados(3, 6), TermoDados(2, 4)), ExpressaoDados.ler("3d6+2d4"))
        assertEquals(listOf(TermoDados(1, 20), TermoDados(5, 0)), ExpressaoDados.ler("d20 + 5"))
        assertEquals(listOf(TermoDados(2, 10), TermoDados(1, 4, -1)), ExpressaoDados.ler("2D10−1d4"))
        assertEquals(listOf(TermoDados(1, 100)), ExpressaoDados.ler("d%"))
        assertThrows(ExpressaoDados.ErroExpressao::class.java) { ExpressaoDados.ler("") }
        assertThrows(ExpressaoDados.ErroExpressao::class.java) { ExpressaoDados.ler("3d") }
        assertThrows(ExpressaoDados.ErroExpressao::class.java) { ExpressaoDados.ler("3d6+") }
        assertThrows(ExpressaoDados.ErroExpressao::class.java) { ExpressaoDados.ler("101d6") }
        assertThrows(ExpressaoDados.ErroExpressao::class.java) { ExpressaoDados.ler("2d1") }
    }

    @Test fun tocarNoDadoAcrescenta() {
        var e = ""
        repeat(3) { e = ExpressaoDados.adicionar(e, 6) }
        assertEquals("3d6", e)
        e = ExpressaoDados.adicionar(e, 4)
        assertEquals("3d6+d4", e)
        assertEquals("3d6+2d4+2", ExpressaoDados.adicionar("3d6+d4+2", 4))
    }

    @Test fun rolarSomaDentroDoIntervalo() {
        repeat(200) { s ->
            val r = ExpressaoDados.rolar("3d6+2d4+2", aleatorio = Random(s))
            assertEquals(5, r.dados.size)
            assertTrue(r.total in 7..28)
        }
        val neg = ExpressaoDados.rolar("1d4-1d4", aleatorio = Random(3))
        assertEquals(neg.dados[0].valor - neg.dados[1].valor, neg.total)
    }

    @Test fun descartarMenorEMaior() {
        val d = listOf(4, 1, 6, 3).map { DadoRolado(6, it) }
        val menor = ExpressaoDados.descartar(d, Descarte.Menor, 1)
        assertEquals(listOf(false, true, false, false), menor.map { it.descartado })
        val maior = ExpressaoDados.descartar(d, Descarte.Maior, 2)
        assertEquals(listOf(true, false, true, false), maior.map { it.descartado })
        // Nunca descarta todos.
        assertEquals(1, ExpressaoDados.descartar(d, Descarte.Menor, 10).count { !it.descartado })
        // 4d6 tirando o menor: soma dos 3 maiores.
        val r = ExpressaoDados.rolar("4d6", Descarte.Menor, 1, Random(11))
        assertEquals(r.dados.map { it.valor }.sortedDescending().take(3).sum(), r.total)
    }

    @Test fun wodContaSucessosEUns() {
        val r = WoD.avaliar(listOf(8, 9, 10, 1, 5), 8)
        assertEquals(3, r.sucessos); assertEquals(1, r.uns); assertEquals(2, r.liquido)
        assertEquals(TipoWod.Sucesso, r.tipo)
        assertEquals(TipoWod.Falha, WoD.avaliar(listOf(8, 1, 3), 8).tipo)
        assertEquals(TipoWod.FalhaCritica, WoD.avaliar(listOf(1, 3, 7), 8).tipo)
        assertEquals(TipoWod.Falha, WoD.avaliar(listOf(2, 3, 7), 8).tipo)
        assertEquals(TipoWod.SucessoCritico, WoD.avaliar(listOf(8, 8, 9, 9, 10, 2), 8).tipo)
        // Alvo configurável: com 6, o 6 e o 7 também contam.
        assertEquals(4, WoD.avaliar(listOf(6, 7, 8, 10, 5), 6).sucessos)
    }

    @Test fun wodSemOUmTirarSucesso() {
        // Dano e absorção: o 1 não cancela sucesso e não há falha crítica.
        val r = WoD.avaliar(listOf(8, 9, 1, 1, 5), 8, umTiraSucesso = false)
        assertEquals(2, r.liquido)
        assertEquals(TipoWod.Falha, WoD.avaliar(listOf(1, 3, 7), 8, umTiraSucesso = false).tipo)
        assertEquals(2, WoD.rolar(0, 8, Random(1), umTiraSucesso = false).let { WoD.avaliar(listOf(10, 8, 1), 8, umTiraSucesso = it.umTiraSucesso).liquido })
    }

    @Test fun wodRolaOs10DeNovo() {
        repeat(300) { s ->
            val r = WoD.rolar(10, 8, Random(s))
            // Cada 10 (dos dados originais ou dos extras) gera exatamente um dado extra.
            assertEquals(r.dados.count { it == 10 }, r.extras)
            assertEquals(10 + r.extras, r.dados.size)
        }
    }

    @Test fun wodSemCriticoNaoRolaDeNovo() {
        repeat(300) { s ->
            val r = WoD.rolar(10, 8, Random(s), dezRolaDeNovo = false)
            assertEquals(0, r.extras)
            assertEquals(10, r.dados.size)
        }
    }
}
