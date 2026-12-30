package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.Baralho
import io.github.andrexagris.assistentetabuleiro.logica.Monte
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.EstadoCartas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.Sorteada
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.Tiragem
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CartasTest : BaseTelas() {
    private fun sorteio(vararg i: Int) = i.map { Sorteada(it) }

    @Test fun cadaBaralhoTemOSeuHistorico() {
        val e = EstadoCartas().comSorteio(sorteio(3), Monte(52)).comSorteio(sorteio(4), Monte(52)).trocarBaralho(Baralho.Taro)
        assertTrue(e.historicoAtual().isEmpty())
        val taro = e.comSorteio(sorteio(70), Monte(78))
        assertEquals(listOf(sorteio(70)), taro.historicoAtual())
        assertEquals(listOf(sorteio(4), sorteio(3)), taro.trocarBaralho(Baralho.Frances).historicoAtual())
    }

    @Test fun historicoDoFormatoAntigoFicaComOBaralhoAberto() {
        val antigo = Armazem.json.decodeFromString(EstadoCartas.serializer(), """{"baralho":"Taro","historico":[[{"indice":5}],[{"indice":9}]]}""")
        assertEquals(2, antigo.historicoAtual().size)
        val trocado = antigo.trocarBaralho(Baralho.Frances)
        assertTrue(trocado.historicoAtual().isEmpty())
        assertEquals(2, trocado.trocarBaralho(Baralho.Taro).historicoAtual().size)
    }

    @Test fun tiragemDeTresCartas() {
        Armazem.estado("sorteio.cartas") { EstadoCartas(baralho = Baralho.Taro, tiragem = Tiragem.TresCartas) }
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "sorteio.cartas") }
        tela.onNodeWithText("Sortear 3 cartas").performClick()
        listOf("1. Passado", "2. Presente", "3. Futuro").forEach { tela.onNodeWithText(it).assertIsDisplayed() }
        foto("cartas-tres")
        tela.runOnIdle { Armazem.estado("sorteio.cartas") { EstadoCartas() }.let { it.value = it.value.copy(tiragem = Tiragem.CruzCelta, ultima = (0..9).map { k -> Sorteada(k * 7) }) } }
        foto("cartas-celta")
    }
}
