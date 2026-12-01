package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.AreiaAmpulheta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmpulhetaTest {
    @Test fun escorreEAcaba() {
        val a = AreiaAmpulheta(60_000).iniciar(0)
        assertEquals(45_000, a.restante(15_000))
        assertTrue(a.acabou(60_000))
        assertTrue(a.acabou(90_000))
    }

    @Test fun virarNoMeioInverteOSentido() {
        // Depois de 20 s, 40 s de areia em cima e 20 s embaixo. Virando, os 20 s de baixo passam a ser os de cima.
        val virada = AreiaAmpulheta(60_000).iniciar(0).virar(-1, 20_000)
        assertEquals(20_000, virada.restante(20_000))
        assertEquals(10_000, virada.restante(30_000))
        assertTrue(virada.acabou(40_000))
        // Virando de volta depois de acabar: a areia toda está no topo da tela, que voltou a ficar em cima.
        val deVolta = virada.virar(1, 50_000)
        assertEquals(60_000, deVolta.restante(50_000))
        assertEquals(50_000, deVolta.restante(60_000))
    }

    @Test fun virarParadaOuParaOMesmoLadoNaoMuda() {
        val a = AreiaAmpulheta(60_000).iniciar(0)
        assertEquals(a, a.virar(1, 10_000))
        assertEquals(a, a.virar(0, 10_000))
        val p = a.pausar(10_000)
        assertFalse(p.escorrendo)
        assertEquals(50_000, p.restante(99_000))
        assertEquals(10_000, p.virar(-1, 99_000).restante(99_000))
    }

    @Test fun comecarDeCabecaParaBaixo() {
        val a = AreiaAmpulheta(30_000).iniciar(0, sentidoAtual = -1)
        assertEquals(30_000, a.restante(0))
        assertEquals(10_000, a.restante(20_000))
    }
}
