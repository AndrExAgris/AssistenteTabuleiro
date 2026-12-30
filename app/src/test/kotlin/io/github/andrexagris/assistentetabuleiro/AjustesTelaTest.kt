package io.github.andrexagris.assistentetabuleiro

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.PlacarRodadas
import io.github.andrexagris.assistentetabuleiro.logica.PlacarTruco
import io.github.andrexagris.assistentetabuleiro.logica.Turnos
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.AjustesAviso
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.CHAVE_AVISO
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoTurnos
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.ContadorLivre
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.EstadoContadores
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.EstadoRodadas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.robolectric.annotation.Config

/** Ajustes e voltas atrás que não são de uma ferramenta só. */
class AjustesTelaTest : BaseTelas() {
    private fun app(id: String?) = abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id) }

    @Test fun somDoFimDoTempoDesliga() {
        app(null)
        tela.onNodeWithContentDescription("Configurações").performClick()
        tela.onNode(isToggleable() and hasText("Tocar um som")).performScrollTo().performClick()
        tela.runOnIdle { assertFalse(Armazem.estado(CHAVE_AVISO) { AjustesAviso() }.value.som) }
        foto("config-aviso")
    }

    @Test @Config(qualifiers = "w800dp-h384dp-land-xhdpi") fun inicioDeitado() {
        app(null)
        tela.onNodeWithText("Dados").assertIsDisplayed()
        foto("inicio-deitado")
    }

    @Test fun zerarContadoresTemVolta() {
        val e = Armazem.estado("placar.contadores") { EstadoContadores(listOf(ContadorLivre(1, "Ouro", valor = 7)), 2) }
        app("placar.contadores")
        tela.onNodeWithText("Zerar tudo").performClick()
        tela.onNodeWithText("Zerar").performClick()
        tela.runOnIdle { assertEquals(0, e.value.contadores[0].valor) }
        tela.onNodeWithText("Desfazer").performClick()
        tela.runOnIdle { assertEquals(7, e.value.contadores[0].valor) }
    }

    @Test fun modoMesaComecaOutraPartida() {
        val e = Armazem.estado("placar.rodadas") { EstadoRodadas(PlacarRodadas(listOf("Ana", "Bia"), meta = 100).lancar(listOf(120, 30)), configurando = false) }
        app("placar.rodadas")
        tela.onNodeWithContentDescription("Modo mesa").performClick()
        tela.onNodeWithText("Nova partida").performClick()
        tela.runOnIdle { assertEquals(0, e.value.placar.rodadas.size) }
        tela.onNodeWithContentDescription("Desfazer").performClick()
        tela.runOnIdle { assertEquals(1, e.value.placar.rodadas.size) }
    }

    @Test fun desfazerAVezDevolveOTempo() {
        val e = EstadoTurnos(Turnos(n = 3), vezDesde = 1_000)
        val passou = e.comVez(e.turnos.proximo(), 9_000)
        assertEquals(1_000L, passou.desfazer().vezDesde)
        assertEquals(e.turnos.vez, passou.desfazer().turnos.vez)
    }

    @Test fun nomesVirados() {
        jogadores("Ana", "Bernardo", "Caio", "Davi", "Eva")
        Armazem.estado("mesa.turnos") { EstadoTurnos(Turnos(n = 5), ids = (1L..5L).toList(), nomesVirados = true) }
        app("mesa.turnos")
        foto("turnos-virados")
    }

    /** Deitado, os cinco lances e o Desfazer aparecem sem rolar, também na mão de ferro (com o aviso em cima). */
    @Test @Config(qualifiers = "w800dp-h384dp-land-xhdpi") fun trucoDeitado() {
        val p = Armazem.estado("placar.truco") { PlacarTruco().marcar(0, 11).marcar(1, 11) }
        app("placar.truco")
        for (v in listOf("Mais 1 para Eles", "Mais 12 para Eles (doze)")) tela.onNodeWithContentDescription(v).assertIsDisplayed()
        foto("truco-deitado")
        tela.onNodeWithContentDescription("Desfazer").performClick()
        tela.runOnIdle { assertEquals(listOf(11, 0), p.value.pontos) }
    }
}
