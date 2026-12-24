package io.github.andrexagris.assistentetabuleiro

import org.junit.Assert.assertTrue
import androidx.compose.ui.test.swipeUp
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.ui.kit.toqueSegurar
import org.junit.Assert.assertEquals
import org.junit.Test

/** O toque do contador de vida: nenhum toque rápido se perde e segurar continua somando 10. */
class ToqueTest : BaseTelas() {
    private var toques = 0
    private var segurados = 0

    private fun botao(circulo: Boolean = false) = abrir {
        Box(Modifier.size(100.dp).toqueSegurar("botão", { toques++ }, { segurados++ }, circulo))
    }

    @Test fun doisDedosAlternadosContamDois() {
        botao()
        // O segundo dedo desce antes de o primeiro subir, como em quem bate com os dois polegares.
        tela.onNodeWithContentDescription("botão").performTouchInput {
            down(0, center); down(1, center + Offset(20f, 0f)); up(0); up(1)
        }
        tela.runOnIdle { assertEquals(2, toques); assertEquals(0, segurados) }
    }

    @Test fun rolarOSegundoDedoVariasVezes() {
        botao()
        tela.onNodeWithContentDescription("botão").performTouchInput {
            down(0, center)
            repeat(5) { down(1, center); advanceEventTime(30); up(1); advanceEventTime(30) }
            up(0)
        }
        tela.runOnIdle { assertEquals(6, toques) }
    }

    @Test fun segurarNaoContaComoToque() {
        botao()
        tela.onNodeWithContentDescription("botão").performTouchInput { down(center); advanceEventTime(1200); up() }
        tela.runOnIdle { assertEquals(0, toques); assertEquals(2, segurados) }
    }

    @Test fun sairDoBotaoCancela() {
        botao()
        tela.onNodeWithContentDescription("botão").performTouchInput { down(center); moveTo(Offset(-80f, -80f)); up() }
        tela.runOnIdle { assertEquals(0, toques) }
    }

    @Test fun cantoDoCirculoNaoConta() {
        botao(circulo = true)
        tela.onNodeWithContentDescription("botão").performTouchInput { down(Offset(4f, 4f)); up() }
        tela.runOnIdle { assertEquals(0, toques) }
    }

    /** Arrastar começando em cima do botão rola a lista, e não conta como toque nem como segurar. */
    @Test fun rolarAPartirDoBotaoNaoConta() {
        var n = 0
        lateinit var rolagem: androidx.compose.foundation.ScrollState
        abrir {
            rolagem = androidx.compose.foundation.rememberScrollState()
            androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().verticalScroll(rolagem)) {
                repeat(30) { k -> Box(Modifier.size(80.dp).toqueSegurar("b$k", { n++ }, { n += 10 })) }
            }
        }
        tela.onNodeWithContentDescription("b6").performTouchInput { swipeUp(startY = centerY, endY = centerY - 500f, durationMillis = 300) }
        tela.runOnIdle { assertEquals(0, n); assertTrue(rolagem.value > 100) }
        tela.mainClock.advanceTimeBy(3_000)
        tela.runOnIdle { assertEquals(0, n) }
    }
}
