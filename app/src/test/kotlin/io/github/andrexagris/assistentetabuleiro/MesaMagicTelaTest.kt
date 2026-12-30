package io.github.andrexagris.assistentetabuleiro

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.CHAVE_MAGIC
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.TelaContadorVida
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** O contador de vida usado com o dedo: tocar, segurar, perder, desfazer. */
class MesaMagicTelaTest : BaseTelas() {
    private fun partida(n: Int = 4) = Armazem.estado(CHAVE_MAGIC) { PartidaMagic.nova(FormatoMagic.Commander, n) }

    @Test fun tocarSegurarEDesfazerPeloMenu() {
        val p = partida()
        abrir { TelaContadorVida() }
        repeat(3) { tela.onNodeWithContentDescription("Tirar vida de Jogador 1").performClick() }
        tela.onNodeWithContentDescription("Dar vida a Jogador 3").performTouchInput { down(center); advanceEventTime(700); up() }
        tela.runOnIdle { assertEquals(listOf(37, 40, 50, 40), p.value.jogadores.map { it.vida }) }
        foto("magic-variacao")
        tela.onNodeWithContentDescription("Opções da partida").performClick()
        tela.onNodeWithText("Jogador 3: vida 40 → 50").assertIsDisplayed()
        foto("magic-menu")
        tela.onNodeWithText("Desfazer").performClick()
        tela.onNodeWithText("Jogador 1: vida 38 → 37").assertIsDisplayed()
        tela.onNodeWithText("Desfazer").performClick()
        tela.runOnIdle { assertEquals(listOf(38, 40, 40, 40), p.value.jogadores.map { it.vida }) }
    }

    @Test fun reiniciarDaParaDesfazer() {
        val p = partida()
        p.value = p.value.mudarVida(0, -12)
        abrir { TelaContadorVida() }
        tela.onNodeWithContentDescription("Opções da partida").performClick()
        tela.onNodeWithText("Reiniciar partida").performClick()
        tela.onNodeWithText("Reiniciar").performClick()
        tela.runOnIdle { assertEquals(40, p.value.jogadores[0].vida) }
        tela.onNodeWithContentDescription("Opções da partida").performClick()
        tela.onNodeWithText("Desfazer").performClick()
        tela.runOnIdle { assertEquals(28, p.value.jogadores[0].vida) }
    }

    @Test fun vidaDeVariosPeloMenu() {
        val p = partida()
        abrir { TelaContadorVida() }
        tela.onNodeWithContentDescription("Opções da partida").performClick()
        tela.onNodeWithText("Mudar a vida de vários").performClick()
        tela.onNodeWithText("Jogador 1: 40").performClick()
        tela.onNodeWithText("Tirar 1").performClick()
        tela.runOnIdle { assertEquals(listOf(40, 39, 39, 39), p.value.jogadores.map { it.vida }) }
        foto("magic-varios")
        tela.onNodeWithContentDescription("Voltar às opções").performClick()
        foto("magic-menu-novo")
        tela.onNodeWithText("Nova partida").performClick()
        foto("magic-nova")
    }

    @Test fun desfazerSobreviveAoFechamentoDoApp() {
        val p = partida()
        val aberta = androidx.compose.runtime.mutableStateOf(true)
        abrir { if (aberta.value) TelaContadorVida() }
        repeat(2) { tela.onNodeWithContentDescription("Tirar vida de Jogador 1").performClick() }
        tela.runOnIdle { aberta.value = false }
        // O app fechado: só o que foi salvo volta.
        val salvo = tela.runOnIdle { Armazem.tudo() }
        armazemVazio()
        Armazem.substituir(salvo)
        tela.runOnIdle { aberta.value = true }
        tela.onNodeWithContentDescription("Opções da partida").performClick()
        tela.onNodeWithText("Jogador 1: vida 39 → 38").assertIsDisplayed()
        tela.onNodeWithText("Desfazer").performClick()
        tela.runOnIdle { assertEquals(39, partida().value.jogadores[0].vida); assertEquals(38, p.value.jogadores[0].vida) }
    }

    @Test fun derrotaPodeSerIgnoradaSemMudarAVida() {
        val p = partida(2)
        p.value = p.value.mudarVida(0, -39)
        abrir { TelaContadorVida() }
        tela.onNodeWithContentDescription("Tirar vida de Jogador 1").performClick()
        foto("magic-derrota")
        tela.onNodeWithText("Segue no jogo").performClick()
        tela.runOnIdle { assertEquals(0, p.value.jogadores[0].vida); assertFalse(p.value.derrotado(0)) }
        assertEquals(0, tela.onAllNodesWithText("Derrotado").fetchSemanticsNodes().size)
    }

    @Test fun popupsAbremEmTodosOsLugares() {
        for (n in 2..6) {
            partida(n).value = PartidaMagic.nova(FormatoMagic.Commander, n).mudarDano(0, 1, 7).alternarPartner(0, 1)
        }
        partida()
        abrir { TelaContadorVida() }
        tela.onNodeWithContentDescription("Dano de comandante em Jogador 1: maior 7").performClick()
        foto("magic-dano")
        tela.onNodeWithText("Voltar ao jogo").performClick()
        tela.onNodeWithContentDescription("Contadores de Jogador 1").performClick()
        foto("magic-marcadores")
        tela.onNodeWithText("Voltar ao jogo").performClick()
        tela.onNodeWithContentDescription("Mana de Jogador 6: vazia").performClick()
        foto("magic-mana")
        tela.onNodeWithText("Voltar ao jogo").performClick()
        tela.onNodeWithText("Jogador 3").performClick()
        foto("magic-perfil")
    }

    @Test fun desfazerADerrotaNaoMexeNosOutros() {
        val p = partida(3)
        p.value = p.value.mudarVida(0, -39)
        abrir { TelaContadorVida() }
        tela.onNodeWithContentDescription("Tirar vida de Jogador 1").performClick()
        repeat(4) { tela.onNodeWithContentDescription("Tirar vida de Jogador 2").performClick() }
        tela.onNodeWithText("Desfazer").performClick()
        tela.runOnIdle { assertEquals(listOf(1, 36, 40), p.value.jogadores.map { it.vida }) }
    }

    @Test fun desfazerSobreviveASairEVoltar() {
        val p = partida(2)
        val aberto = androidx.compose.runtime.mutableStateOf(true)
        abrir { if (aberto.value) TelaContadorVida() }
        tela.onNodeWithContentDescription("Tirar vida de Jogador 1").performClick()
        aberto.value = false; tela.waitForIdle(); aberto.value = true; tela.waitForIdle()
        tela.onNodeWithContentDescription("Opções da partida").performClick()
        tela.onNodeWithText("Desfazer").performClick()
        tela.runOnIdle { assertEquals(40, p.value.jogadores[0].vida) }
    }
}
