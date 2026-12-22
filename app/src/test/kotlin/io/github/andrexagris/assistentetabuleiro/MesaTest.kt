package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.FiltroDeitado
import io.github.andrexagris.assistentetabuleiro.logica.TipoVotacao
import io.github.andrexagris.assistentetabuleiro.logica.Turnos
import io.github.andrexagris.assistentetabuleiro.logica.Votacao
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoXadrez
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MesaTest {
    // ---------------------------------------------------------------- Ampulheta deitada

    @Test fun deitadoViraSoDepoisDeFicarParado() {
        val f = FiltroDeitado(firmeMs = 600)
        assertNull(f.ler(9.8f, 9.8f, 0))
        assertNull(f.ler(9.8f, 9.8f, 500))
        assertEquals(1, f.ler(9.8f, 9.8f, 700))
        assertNull(f.ler(9.8f, 9.8f, 900)) // já estava para cima: não repete
        // Virou com a tela para baixo: só conta depois de 600 ms parado.
        assertNull(f.ler(-9.8f, 9.8f, 1000))
        assertNull(f.ler(-9.8f, 9.8f, 1500))
        assertEquals(-1, f.ler(-9.8f, 9.8f, 1600))
    }

    @Test fun deitadoIgnoraBalancoEPegarNaMao() {
        val f = FiltroDeitado(firmeMs = 600)
        f.ler(9.8f, 9.8f, 0); f.ler(9.8f, 9.8f, 700)
        // Um tranco (aceleração muito acima de 1 g) e uma leitura invertida rápida: não vira.
        assertNull(f.ler(-9f, 20f, 800))
        assertNull(f.ler(-9.8f, 9.8f, 850))
        assertNull(f.ler(9.8f, 9.8f, 1000))
        assertNull(f.ler(-9.8f, 9.8f, 1100))
        assertNull(f.ler(-9.8f, 9.8f, 1500)) // só 400 ms
        // Em pé na mão (gravidade fora do eixo da tela): não decide nada.
        assertNull(f.ler(1f, 9.8f, 3000))
        assertEquals(1, f.sentido)
    }

    // ---------------------------------------------------------------- Turno e rodada

    @Test fun turnosPassamERodadaSobe() {
        var t = Turnos(n = 3)
        t = t.proximo(); t = t.proximo()
        assertEquals(2, t.vez); assertEquals(1, t.rodada)
        t = t.proximo()
        assertEquals(0, t.vez); assertEquals(2, t.rodada)
        assertEquals(2, t.desfazer().vez)
    }

    @Test fun quemSaiDaListaNaoMudaAVezDosOutros() {
        // Vez do jogador 2 (de 4); o jogador 1 sai da lista: a vez continua com o 2.
        val t = Turnos(n = 4).proximo().proximo()
        assertEquals(2, t.vez)
        val sem = t.semLugares(setOf(1))
        assertEquals(2, sem.vez)
        assertEquals(3, sem.proximo().vez)
        assertEquals(0, sem.proximo().proximo().vez)
        // Desfazer não traz de volta quem saiu.
        assertTrue(1 in sem.proximo().desfazer().pulados)
        // Quem saiu era o da vez: passa para o seguinte.
        assertEquals(3, t.semLugares(setOf(2)).vez)
        // Não deixa ninguém sobrar.
        assertEquals(t, t.semLugares(setOf(0, 1, 2, 3)))
    }

    // ---------------------------------------------------------------- Votação

    @Test fun votacaoContaEDesempata() {
        var v = Votacao(listOf("Ana", "Bia", "Caio", "Davi"), TipoVotacao.Pessoa).iniciar()
        assertEquals(listOf(1, 2, 3), v.opcoesPara(0)) // sem votar em si
        assertEquals(v, v.votar(0, 0))
        v = v.votar(0, 1).votar(1, 0).votar(2, 1).votar(3, 0)
        assertTrue(v.terminou)
        assertEquals(listOf(0, 1), v.empatados().sorted())
        val d = v.desempatar()
        assertFalse(d.terminou)
        assertEquals(listOf(1), d.opcoesPara(0))
    }

    @Test fun votacaoSimNao() {
        val v = Votacao(listOf("Ana", "Bia", "Caio"), TipoVotacao.SimNao).iniciar().votar(0, 0).votar(1, 0).votar(2, 1)
        assertEquals(0 to 2, v.contagem().first())
        assertEquals(listOf(0), v.empatados())
    }

    // ---------------------------------------------------------------- Relógio de xadrez

    @Test fun xadrezPassaAVezComAcrescimo() {
        var e = EstadoXadrez(inicialMs = 60_000, acrescimoMs = 2_000, restante = listOf(60_000, 60_000))
        e = e.tocar(0, 0) // o primeiro toque liga o relógio do outro
        assertEquals(1, e.vez)
        e = e.tocar(1, 10_000)
        assertEquals(52_000, e.restante[1])
        assertEquals(0, e.vez)
        assertEquals(e, e.tocar(1, 11_000)) // não é a vez do 1
        assertEquals(30_000, e.tempo(0, 40_000))
        assertEquals(0, e.esgotou(80_000))
        assertEquals(e.esgotou(80_000), e.tocar(0, 80_000).esgotou(80_000))
    }

    @Test fun xadrezPausaEReiniciaMantendoOsNomes() {
        val e = EstadoXadrez(inicialMs = 60_000, restante = listOf(60_000, 60_000), jogadores = listOf(7L, null)).tocar(0, 0)
        val p = e.pausar(20_000)
        assertEquals(40_000, p.tempo(1, 99_000))
        assertEquals(40_000, p.retomar(99_000).tempo(1, 99_000))
        val r = p.reiniciar()
        assertNull(r.vez)
        assertEquals(listOf(60_000L, 60_000L), r.restante)
        assertEquals(listOf(7L, null), r.jogadores)
    }
}
