package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.PlacarRodadas
import io.github.andrexagris.assistentetabuleiro.logica.Turnos
import io.github.andrexagris.assistentetabuleiro.logica.TipoVotacao
import io.github.andrexagris.assistentetabuleiro.logica.Votacao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlacaresTest {
    @Test fun placarPorRodadasComMeta() {
        var p = PlacarRodadas(listOf("A", "B", "C"), meta = 100)
        p = p.lancar(listOf(50, 30, 10)).lancar(listOf(40, 80, 5))
        assertEquals(listOf(90, 110, 15), p.totais())
        assertEquals(setOf(1), p.vencedores())
        assertNull(p.desfazer().vencedores())
        assertEquals(listOf(50, 30, 10), p.desfazer().totais())
    }

    @Test fun venceQuemTemMenos() {
        val p = PlacarRodadas(listOf("A", "B"), meta = 50, venceMaior = false).lancar(listOf(20, 55))
        assertEquals(setOf(0), p.vencedores())
    }

    @Test fun editarRodada() {
        val p = PlacarRodadas(listOf("A", "B")).lancar(listOf(1, 2)).lancar(listOf(3, 4)).editar(0, listOf(10, 20))
        assertEquals(listOf(13, 24), p.totais())
        assertEquals(listOf(1, 2), p.desfazer().rodadas[0])
    }

    @Test fun modoVidasEliminaQuemZera() {
        var p = PlacarRodadas(listOf("A", "B", "C"), vidas = 3)
        p = p.lancar(listOf(1, 3, 0))
        assertEquals(listOf(2, 0, 3), p.vidasRestantes())
        assertEquals(setOf(1), p.eliminados())
        assertNull(p.vencedores())
        p = p.lancar(listOf(2, 0, 1))
        assertEquals(setOf(2), p.vencedores())
    }

    @Test fun turnosSobemARodadaAoVoltarAoPrimeiro() {
        var t = Turnos(n = 3)
        t = t.proximo().proximo()
        assertEquals(2, t.vez); assertEquals(1, t.rodada)
        t = t.proximo()
        assertEquals(0, t.vez); assertEquals(2, t.rodada)
        assertEquals(2, t.desfazer().vez)
    }

    @Test fun pularEInverter() {
        var t = Turnos(n = 4).alternarPulo(1)
        t = t.proximo()
        assertEquals(2, t.vez)
        t = t.inverter().proximo()
        assertEquals(0, t.vez) // pula o 1 também no sentido contrário
        t = t.proximo().proximo()
        assertEquals(2, t.vez)
        assertEquals(2, t.rodada) // voltou a quem abriu a rodada depois de inverter
    }

    @Test fun votacaoContaEDesempata() {
        var v = Votacao(listOf("Ana", "Bia", "Caio", "Davi"), TipoVotacao.Pessoa).iniciar()
        assertEquals(listOf(1, 2, 3), v.opcoesPara(0)) // não vota em si
        v = v.votar(0, 1).votar(1, 0).votar(2, 1).votar(3, 0)
        assertEquals(true, v.terminou)
        assertEquals(listOf(0, 1), v.empatados().sorted())
        val d = v.desempatar()
        assertEquals(listOf(1), d.opcoesPara(0))
        assertEquals(0, d.vezDe)
    }

    @Test fun trocarParticipantesMantemOsPontosDeQuemFica() {
        val p = PlacarRodadas(participantes = listOf("Ana", "Bia", "Caio")).lancar(listOf(10, 20, 30)).lancar(listOf(1, 2, 3))
        val q = p.comParticipantes(listOf("Caio", "Davi", "Ana"))
        assertEquals(listOf(33, 0, 11), q.totais())
        assertEquals(q, q.desfazer()) // as rodadas antigas têm outras colunas: não dá para voltar a elas
        assertEquals(p, p.comParticipantes(p.participantes))
    }

    @Test fun novaPartidaDaParaDesfazer() {
        val p = PlacarRodadas(participantes = listOf("Ana", "Bia")).lancar(listOf(10, 20))
        assertEquals(p.rodadas, p.novaPartida().desfazer().rodadas)
    }

    @Test fun nomesRepetidosNaoDobramOsPontos() {
        val p = PlacarRodadas(participantes = listOf("Ana", "Ana")).lancar(listOf(10, 20))
        assertEquals(listOf(10, 20, 0), p.comParticipantes(listOf("Ana", "Ana", "Ana")).totais())
    }
}
