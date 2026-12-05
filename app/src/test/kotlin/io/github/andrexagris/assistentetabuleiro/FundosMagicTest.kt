package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.AparenciaMagic
import io.github.andrexagris.assistentetabuleiro.logica.JogadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.PinturaFundo
import io.github.andrexagris.assistentetabuleiro.logica.PinturaFundo.Estilo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FundosMagicTest {
    private val verde = 0x00733E
    private val azul = 0x0E68AB
    private val vermelho = 0xD3202A
    private val apoioVerde = 0xC4D3CA
    private val apoioAzul = 0xB3CEEA
    private val apoioVermelho = 0xEB9F82

    @Test fun contrasteEscolheBrancoNoEscuroEPretoNoClaro() {
        assertTrue(PinturaFundo.textoBranco(PinturaFundo.luminancia(0x150B00)))
        assertTrue(PinturaFundo.textoBranco(PinturaFundo.luminancia(azul)))
        assertFalse(PinturaFundo.textoBranco(PinturaFundo.luminancia(0xF9FAF4)))
        assertFalse(PinturaFundo.textoBranco(PinturaFundo.luminancia(apoioVerde)))
        // O ponto de virada da razão de contraste da WCAG fica perto de 0,18.
        assertTrue(PinturaFundo.textoBranco(0.17f))
        assertFalse(PinturaFundo.textoBranco(0.19f))
    }

    @Test fun lisoDeUmaCorEhClaroEDeVariasSegueAsCores() {
        assertFalse(PinturaFundo.textoBranco(PinturaFundo.luminanciaLiso(listOf(verde), listOf(apoioVerde))))
        assertTrue(PinturaFundo.textoBranco(PinturaFundo.luminanciaLiso(listOf(azul, 0x150B00), listOf(apoioAzul, 0xA69F9D))))
    }

    @Test fun rampaDistribuiAsCoresPorIgual() {
        val cores = List(3) { floatArrayOf(0f, 0f, 0f) }
        assertEquals(0 to 0f, PinturaFundo.rampa(0.1f, cores, 0.3f))
        // No centro da faixa do meio, só a cor do meio.
        val (k, w) = PinturaFundo.rampa(0.5f, cores, 0.3f)
        assertEquals(1f, k + w, 1e-6f)
        assertEquals(1 to 1f, PinturaFundo.rampa(0.95f, cores, 0.3f))
    }

    @Test fun vitralUsaTodasAsCoresEOChumboEscuro() {
        val n = 300
        // Células com valores (k + 0,5) / 30, como o gerador: cada cor fica com o mesmo número de células.
        val campo = IntArray(n) { (((it / 10) + 0.5f) / 30f * 255).toInt() }
        val tom = IntArray(n) { 128 }
        val vidro = IntArray(n) { if (it % 10 == 0) 0 else 255 }
        val r = PinturaFundo.pintar(Estilo.Vitral, listOf(campo, tom, vidro), listOf(verde, azul, vermelho), listOf(apoioVerde, apoioAzul, apoioVermelho))
        val vidros = r.pixels.filterIndexed { i, _ -> i % 10 != 0 }.map { it and 0xFFFFFF }.toSet()
        assertEquals(setOf(verde, azul, vermelho), vidros)
        r.pixels.filterIndexed { i, _ -> i % 10 == 0 }.forEach { assertTrue(PinturaFundo.luminancia(it) < 0.02f) }
    }

    @Test fun marmoreDeUmaCorVariaALuz() {
        val campo = IntArray(256) { it }
        val luz = IntArray(256) { 255 - it }
        val r = PinturaFundo.pintar(Estilo.Marmore, listOf(campo, luz), listOf(verde), listOf(apoioVerde))
        assertTrue(r.pixels.toSet().size > 50)
        assertTrue(r.luminancia in 0f..1f)
    }

    @Test fun todoEstiloTemMapa() {
        val pasta = File("src/main/assets/fundos")
        for (e in Estilo.entries) for (n in 1..5) {
            assertTrue("Falta ${PinturaFundo.arquivo(e, n, 0)}", File(pasta, PinturaFundo.arquivo(e, n, 0) + ".webp").isFile)
        }
    }

    @Test fun simbolosDeManaExistem() {
        for (l in "wubrgc") assertTrue(File("src/main/res/drawable/mana_$l.xml").isFile)
    }

    @Test fun aparenciasAntigasContinuamLendo() {
        fun ler(a: String) = Armazem.json.decodeFromString(JogadorMagic.serializer(), """{"nome":"A","vida":40,"aparencia":"$a"}""").aparencia
        assertEquals(AparenciaMagic.Liso, ler("Chapada"))
        assertEquals(AparenciaMagic.Fluida, ler("Neon"))
        assertEquals(AparenciaMagic.Fluida, ler("Texturizada"))
        assertEquals(AparenciaMagic.Vitral, ler("Vitral"))
    }
}
