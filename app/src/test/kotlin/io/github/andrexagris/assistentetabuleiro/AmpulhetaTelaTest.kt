package io.github.andrexagris.assistentetabuleiro

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.AreiaAmpulheta
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.CHAVE_AMPULHETA
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoAmpulheta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.ModoAmpulheta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class AmpulhetaTelaTest : BaseTelas() {
    @Test fun acabaMesmoComOutraFerramentaAberta() {
        val e = Armazem.estado(CHAVE_AMPULHETA) { EstadoAmpulheta().copy(fimEm = System.currentTimeMillis() + 300) }
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "util.notas") }
        tela.waitUntil(5_000) { e.value.acabou }
        assertNull(e.value.fimEm)
        assertEquals(0L, e.value.restanteMs)
    }

    @Test fun fimDeCadaModo() {
        val timer = EstadoAmpulheta().iniciar(1_000)
        assertEquals(61_000L, timer.fim)
        assertNull(timer.pausar(5_000).fim)
        val real = EstadoAmpulheta(modo = ModoAmpulheta.DeVerdade, areia = AreiaAmpulheta().iniciar(1_000))
        assertEquals(61_000L, real.fim)
        // Virada aos 20 s: volta a escorrer só o que já tinha caído.
        assertEquals(41_000L, real.copy(areia = real.areia.virar(-1, 21_000)).fim)
        assertTrue(real.terminar().acabou)
        assertNull(real.terminar().fim)
    }

    @Test @Config(qualifiers = "w800dp-h384dp-land-xhdpi") fun deitadaMostraOsBotoes() {
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = CHAVE_AMPULHETA) }
        tela.onNodeWithText("Iniciar").assertIsDisplayed()
        tela.onNodeWithText("1:00").assertIsDisplayed()
        foto("ampulheta-deitada")
    }
}
