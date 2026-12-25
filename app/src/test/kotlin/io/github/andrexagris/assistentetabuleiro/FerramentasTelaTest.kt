package io.github.andrexagris.assistentetabuleiro

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.Baralho
import io.github.andrexagris.assistentetabuleiro.logica.Catan
import io.github.andrexagris.assistentetabuleiro.logica.ExpressaoDados
import io.github.andrexagris.assistentetabuleiro.logica.TipoVotacao
import io.github.andrexagris.assistentetabuleiro.logica.Turnos
import io.github.andrexagris.assistentetabuleiro.logica.VersaoCatan
import io.github.andrexagris.assistentetabuleiro.logica.Votacao
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EstadoCatan
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.TelaCatan
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoTurnos
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoVotacao
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoXadrez
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaDedo
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaVotacao
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaXadrez
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.formatarRelogio
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.EstadoCartas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.Sorteada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** As ferramentas da mesa usadas de verdade, com o dedo. */
class FerramentasTelaTest : BaseTelas() {
    @Test fun relogioPedeConfirmacaoParaReiniciar() {
        val e = Armazem.estado("mesa.xadrez") { EstadoXadrez(restante = listOf(100_000, 90_000), vez = 0, pausado = true, jogadas = listOf(4, 4)) }
        abrir { TelaXadrez() }
        tela.onNodeWithContentDescription("Reiniciar").performClick()
        tela.onNodeWithText("Cancelar").performClick()
        tela.runOnIdle { assertEquals(100_000L, e.value.restante[0]) }
        tela.onNodeWithContentDescription("Reiniciar").performClick()
        tela.onNodeWithText("Reiniciar").performClick()
        tela.runOnIdle { assertNull(e.value.vez); assertEquals(listOf(300_000L, 300_000L), e.value.restante) }
    }

    @Test fun decimosSoNoFim() {
        assertEquals("0:20", formatarRelogio(20_000)); assertEquals("9,4", formatarRelogio(9_450)); assertEquals("0:00", formatarRelogio(0))
    }

    @Test fun escolhidoContinuaNaTelaDepoisDeTirarOsDedos() {
        tela.mainClock.autoAdvance = false
        abrir { TelaDedo() }
        tela.mainClock.advanceTimeBy(200)
        tela.onRoot().performTouchInput { down(0, Offset(200f, 500f)); down(1, Offset(500f, 900f)) }
        tela.waitForIdle() // com o relógio parado, o toque só chega à tela depois disto
        repeat(4) { tela.mainClock.advanceTimeBy(1_000); tela.waitForIdle() }
        tela.onNodeWithText("Escolhido!", substring = true).assertIsDisplayed()
        tela.onRoot().performTouchInput { up(0); up(1) }
        tela.mainClock.advanceTimeBy(500)
        tela.onNodeWithText("Escolhido!", substring = true).assertIsDisplayed()
        foto("dedo-escolhido")
        tela.onRoot().performTouchInput { down(2, Offset(300f, 300f)) }
        tela.waitForIdle()
        tela.mainClock.advanceTimeBy(200)
        tela.waitForIdle()
        tela.onNodeWithText("Esperando mais dedos").assertIsDisplayed()
    }

    @Test fun votoConfirmaPassaERevela() {
        val e = Armazem.estado("mesa.votacao") { EstadoVotacao(Votacao(listOf("Ana", "Bia"), TipoVotacao.SimNao).iniciar()) }
        abrir { TelaVotacao(PaddingValues()) }
        tela.onNodeWithText("Sou Ana: votar").performClick(); tela.onNodeWithText("Sim").performClick()
        tela.onNodeWithText("Voto registrado").assertIsDisplayed()
        tela.onNodeWithText("Continuar").performClick()
        tela.onNodeWithText("Sou Bia: votar").performClick(); tela.onNodeWithText("Não").performClick()
        tela.onNodeWithText("Todos votaram").assertIsDisplayed()
        tela.onNodeWithText("Revelar o resultado").performClick()
        tela.onNodeWithText("Resultado").assertIsDisplayed()
        tela.runOnIdle { assertEquals(listOf<Int?>(0, 1), e.value.votacao.votos) }
    }

    @Test fun recomecarTurnosDaParaDesfazer() {
        val t = Turnos(n = 3).proximo().proximo().alternarPulo(0)
        val r = t.recomecar(2)
        assertEquals(2, r.vez); assertEquals(1, r.rodada); assertTrue(r.pulados.isEmpty())
        assertEquals(t, r.desfazer())
        assertEquals(2, r.proximo().proximo().proximo().rodada)
    }

    @Test fun modificadorDosDados() {
        assertEquals("2d6+1", ExpressaoDados.somarFixo("2d6", 1)); assertEquals("2d6+4", ExpressaoDados.somarFixo("2d6+3", 1))
        assertEquals("2d6", ExpressaoDados.somarFixo("2d6+1", -1)); assertEquals("2d6-1", ExpressaoDados.somarFixo("2d6", -1))
        assertEquals("1", ExpressaoDados.somarFixo("", 1))
        assertEquals("2d6+", ExpressaoDados.somarFixo("2d6+", 1)); assertEquals("2dx", ExpressaoDados.somarFixo("2dx", 1))
    }

    @Test fun catanGuardaOTabuleiroAnterior() {
        val a = Catan.gerar(VersaoCatan.Base, true); val b = Catan.gerar(VersaoCatan.CincoSeis, false)
        val e = Armazem.estado("jogo.catan") { EstadoCatan(VersaoCatan.CincoSeis, false, b, a) }
        abrir { TelaCatan(PaddingValues()) }
        foto("catan")
        tela.onNodeWithText("Anterior").performClick()
        tela.runOnIdle { assertEquals(a.hexagonos, e.value.tabuleiro?.hexagonos); assertEquals(b.hexagonos, e.value.anterior?.hexagonos); assertEquals(VersaoCatan.Base, e.value.versao) }
    }

    @Test fun taroMostraONomeDeCadaCartaEAmplia() {
        Armazem.estado("sorteio.cartas") { EstadoCartas(baralho = Baralho.Taro, quantas = 3, ultima = listOf(Sorteada(0), Sorteada(13, true), Sorteada(40))) }
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "sorteio.cartas") }
        foto("taro")
        tela.onNodeWithText(Baralho.Taro.cartas[0].nome).performClick()
        foto("taro-ampliada")
    }

    @Test fun turnosComSeis() {
        jogadores("Ana", "Bernardo", "Caio", "Davi", "Eva", "Fábio")
        Armazem.estado("mesa.turnos") { EstadoTurnos(Turnos(n = 6).proximo(), ids = (1L..6L).toList(), comAmpulheta = true, vezDesde = System.currentTimeMillis()) }
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "mesa.turnos") }
        tela.mainClock.autoAdvance = false
        tela.mainClock.advanceTimeBy(1_000)
        val pasta = System.getProperty("fotos").orEmpty()
        if (pasta.isNotEmpty()) fotoSemEsperar("turnos-6")
    }

    @Test fun relogioTrocaNoEncostarEPausaAoSair() {
        val e = Armazem.estado("mesa.xadrez") { EstadoXadrez() }
        val aberto = androidx.compose.runtime.mutableStateOf(true)
        tela.mainClock.autoAdvance = false
        abrir { if (aberto.value) TelaXadrez() }
        tela.mainClock.advanceTimeBy(200)
        tela.onRoot().performTouchInput { down(Offset(width / 2f, height * 0.85f)) } // sem soltar
        tela.runOnIdle { assertEquals(1, e.value.vez) }
        tela.onRoot().performTouchInput { up() }
        aberto.value = false
        tela.mainClock.advanceTimeBy(100)
        tela.runOnIdle { assertTrue(e.value.pausado) }
    }

    @Test fun contaCompridaNaoEmpurraAsTeclas() {
        Armazem.estado("util.calculadora") { io.github.andrexagris.assistentetabuleiro.ui.ferramentas.utilitarios.EstadoCalculadora(expressao = "123456789+".repeat(14) + "1") }
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "util.calculadora") }
        foto("calculadora-comprida")
        tela.onNodeWithContentDescription("Igual").assertIsDisplayed()
    }

    @Test fun numeroEnormeNaExpressaoAvisaEmVezDeFechar() {
        Armazem.estado("dados.comuns") { io.github.andrexagris.assistentetabuleiro.ui.ferramentas.dados.EstadoDados(expressao = "d99999999999") }
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "dados.comuns") }
        tela.onNodeWithText("Rolar d99999999999").performClick()
        tela.onNodeWithText("Um dado precisa ter de 2 a 1000 faces.").assertExists()
        assertEquals("100d6", ExpressaoDados.adicionar("100d6", 6))
        assertEquals("100d6+d8", ExpressaoDados.adicionar("100d6", 8))
    }
}
