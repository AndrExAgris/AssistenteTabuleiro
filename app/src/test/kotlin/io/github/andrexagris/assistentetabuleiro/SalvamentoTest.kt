package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.logica.PlacarRodadas
import io.github.andrexagris.assistentetabuleiro.logica.PlacarTruco
import io.github.andrexagris.assistentetabuleiro.logica.ApostaTruco
import io.github.andrexagris.assistentetabuleiro.logica.ResultadoWod
import io.github.andrexagris.assistentetabuleiro.logica.Turnos
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoAmpulheta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoTurnos
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoXadrez
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.EstadoRodadas
import kotlinx.serialization.KSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A partida em andamento sai do app e volta igual; o que foi salvo por versões anteriores continua abrindo. */
class SalvamentoTest {
    private fun <T> idaEVolta(s: KSerializer<T>, v: T): T = Armazem.json.decodeFromString(s, Armazem.json.encodeToString(s, v))

    @Test fun partidaDeMagicNoMeioVoltaIgual() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 4).mudarVida(0, -7).mudarVida(2, 3).perfil(1, "Bia", emptySet())
        assertEquals(p, idaEVolta(PartidaMagic.serializer(), p))
    }

    @Test fun placaresNoMeioVoltamIguais() {
        val r = EstadoRodadas(PlacarRodadas(participantes = listOf("Ana", "Bia")).lancar(listOf(10, -5)).lancar(listOf(3, 4)), configurando = false)
        assertEquals(r, idaEVolta(EstadoRodadas.serializer(), r))
        val t = PlacarTruco().marcar(0, ApostaTruco.Truco).marcar(1, ApostaTruco.Normal)
        assertEquals(t, idaEVolta(PlacarTruco.serializer(), t))
        val turnos = EstadoTurnos(Turnos(n = 3).proximo().semLugares(setOf(2)), ids = listOf(1, 2, 3))
        assertEquals(turnos, idaEVolta(EstadoTurnos.serializer(), turnos))
    }

    @Test fun ampulhetaSalvaAntesDaOpcaoDeitadaAbreEmPe() {
        val antiga = """{"duracaoMs":60000,"fimEm":null,"restanteMs":60000,"virarReinicia":true,"acabou":false,"modo":"DeVerdade"}"""
        val e = Armazem.json.decodeFromString(EstadoAmpulheta.serializer(), antiga)
        assertFalse(e.deitado)
        assertTrue(e.virarReinicia)
        val deitada = e.copy(deitado = true)
        assertEquals(deitada, idaEVolta(EstadoAmpulheta.serializer(), deitada))
        assertTrue(deitada.comDuracao(30_000).deitado)
    }

    @Test fun relogioSalvoAntesDosNomesAbreSemNomes() {
        val antigo = """{"inicialMs":300000,"acrescimoMs":0,"restante":[120000,90000],"vez":1,"desde":5,"pausado":true,"jogadas":[3,2]}"""
        val e = Armazem.json.decodeFromString(EstadoXadrez.serializer(), antigo)
        assertEquals(listOf<Long?>(null, null), e.jogadores)
        assertEquals(90_000, e.tempo(1, 999_999))
    }

    @Test fun marcaDoDezSegueARolagem() {
        // Com o 10 rolando de novo, cada 10 trouxe um dado extra; sem, não há extras mesmo com 10.
        assertTrue(ResultadoWod(listOf(10, 3, 8), extras = 1, alvo = 8, sucessos = 2, uns = 0).dezRolouDeNovo)
        assertFalse(ResultadoWod(listOf(10, 3), extras = 0, alvo = 8, sucessos = 1, uns = 0).dezRolouDeNovo)
    }
}
