package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.ui.App
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.JogadorSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.PlacarRodadas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EstadoSeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EtapaSeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.TelaSeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.EstadoRodadas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.TelaPlacarRodadas
import org.junit.Assert.assertEquals
import org.junit.Test

/** Lançar pontos sem tirar a mão do teclado. */
class DigitacaoTest : BaseTelas() {
    @Test fun rodadaInteiraPeloTeclado() {
        val estado = Armazem.estado("placar.rodadas") { EstadoRodadas(PlacarRodadas(listOf("Ana", "Bia")), configurando = false) }
        abrir { TelaPlacarRodadas(PaddingValues()) }
        val ana = tela.onNodeWithContentDescription("Pontos de Ana na rodada")
        val bia = tela.onNodeWithContentDescription("Pontos de Bia na rodada")
        ana.performClick(); ana.performTextInput("120"); ana.performImeAction()
        bia.assertIsFocused(); bia.performTextInput("50")
        tela.onNodeWithContentDescription("Trocar o sinal").performClick()
        bia.performTextInput("5") // o cursor continua no fim depois de trocar o sinal
        bia.performImeAction()
        tela.runOnIdle { assertEquals(listOf(listOf(120, -505)), estado.value.placar.rodadas) }
        tela.onNodeWithContentDescription("Pontos de Ana na rodada").assertIsFocused()
        tela.onNodeWithText("Desfazer").performClick()
        tela.runOnIdle { assertEquals(emptyList<List<Int>>(), estado.value.placar.rodadas) }
    }

    @Test fun seteWondersPassaDeCategoriaPeloTeclado() {
        val estado = Armazem.estado("calc.7wonders") {
            EstadoSeteWonders(listOf("Ana", "Bia").map { JogadorSeteWonders(it) }, etapa = EtapaSeteWonders.Tabela)
        }
        abrir { TelaSeteWonders(PaddingValues()) }
        val ana = tela.onNodeWithContentDescription("Fichas militares de Ana")
        ana.performClick(); ana.performTextInput("6")
        tela.onNodeWithContentDescription("Trocar o sinal de Ana").performClick()
        ana.performImeAction()
        val bia = tela.onNodeWithContentDescription("Fichas militares de Bia")
        bia.assertIsFocused(); bia.performTextInput("18"); bia.performImeAction()
        tela.waitForIdle()
        tela.onNodeWithContentDescription("Moedas de Ana").assertIsFocused()
        tela.runOnIdle {
            assertEquals(listOf(-6, 18), estado.value.jogadores.map { it.ficha.militar })
            assertEquals(1, estado.value.pagina)
        }
    }

    @Test fun nomesSeguidosPeloTeclado() {
        val estado = Armazem.estado("placar.rodadas") { EstadoRodadas() }
        abrir { TelaPlacarRodadas(PaddingValues()) }
        listOf("Ana", "Bia").forEach { n ->
            val campo = tela.onNodeWithText("Nome ou dupla (ex.: Ana e Bia)")
            campo.performTextInput(n); campo.performImeAction()
        }
        tela.onNodeWithText("Começar").performClick()
        tela.runOnIdle { assertEquals(listOf("Ana", "Bia"), estado.value.placar.participantes) }
    }

    @Test fun apagarONomeDaCartaParaEscreverOutro() {
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "jogo.detetive") }
        tela.onNodeWithText("Editar nomes").performScrollTo().performClick()
        val campo = tela.onNodeWithText("Armas: Pá").performScrollTo()
        campo.performTextClearance(); campo.performTextInput("Machado")
        tela.onNodeWithText("Pronto").performScrollTo().performClick()
        tela.onNodeWithText("Machado").assertExists()
    }
}
