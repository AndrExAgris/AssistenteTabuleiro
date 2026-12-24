package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.ApostaTruco
import io.github.andrexagris.assistentetabuleiro.logica.PlacarTruco
import io.github.andrexagris.assistentetabuleiro.logica.VarianteTruco
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrucoTest {
    @Test fun somaPontosEAvancaQuemDa() {
        val p = PlacarTruco().marcar(0, ApostaTruco.Normal).marcar(1, ApostaTruco.Truco).marcar(0, ApostaTruco.Seis)
        assertEquals(listOf(7, 3), p.pontos)
        assertEquals(3, p.quemDa)
        assertEquals(0, p.marcar(1, ApostaTruco.Normal).quemDa) // volta ao primeiro lugar depois do quarto
    }

    @Test fun chegarA12FechaAPartida() {
        var p = PlacarTruco().marcar(0, ApostaTruco.Nove)
        p = p.marcar(0, ApostaTruco.Truco) // 12
        assertEquals(listOf(0, 0), p.pontos)
        assertEquals(listOf(1, 0), p.partidas)
        assertEquals(0, p.ultimaPartida)
        assertNull(p.campeao)
    }

    @Test fun passarDe12TambemFecha() {
        val p = PlacarTruco().marcar(1, 10).marcar(1, ApostaTruco.Truco) // 13
        assertEquals(listOf(0, 1), p.partidas)
    }

    @Test fun doisJogosVencemAMelhorDe3() {
        var p = PlacarTruco()
        p = p.marcar(0, ApostaTruco.Doze)
        p = p.marcar(1, ApostaTruco.Doze)
        assertNull(p.campeao)
        p = p.marcar(0, ApostaTruco.Doze)
        assertEquals(0, p.campeao)
        assertEquals(listOf(2, 1), p.partidas)
        // Depois do campeão, nada muda até a nova disputa.
        assertEquals(p, p.marcar(1, ApostaTruco.Normal))
        val nova = p.novaDisputa()
        assertEquals(listOf(0, 0), nova.partidas)
        assertNull(nova.campeao)
        assertEquals(p.nomes, nova.nomes)
    }

    @Test fun desfazerVoltaUmaMao() {
        val a = PlacarTruco().marcar(0, ApostaTruco.Seis)
        val b = a.marcar(1, ApostaTruco.Truco)
        val c = b.desfazer()
        assertEquals(a.pontos, c.pontos)
        assertEquals(a.quemDa, c.quemDa)
        // Desfazer o fim de uma partida devolve os pontos.
        val d = PlacarTruco().marcar(0, ApostaTruco.Nove).marcar(0, ApostaTruco.Truco).desfazer()
        assertEquals(listOf(9, 0), d.pontos)
        assertEquals(listOf(0, 0), d.partidas)
        assertEquals(PlacarTruco(), PlacarTruco().desfazer())
    }

    @Test fun mineiroContaDeDoisEmDois() {
        var p = PlacarTruco(variante = VarianteTruco.Mineiro)
        assertEquals(listOf(2, 4, 8, 10, 12), ApostaTruco.entries.map { p.variante.pontos(it) })
        p = p.marcar(0, ApostaTruco.Normal).marcar(1, ApostaTruco.Truco).marcar(0, ApostaTruco.Seis)
        assertEquals(listOf(10, 4), p.pontos)
        assertEquals(true, p.maoEspecial()?.startsWith("Mão de dez: Nós"))
        assertEquals(VarianteTruco.Mineiro, p.desfazer().variante)
        assertEquals(VarianteTruco.Mineiro, p.novaDisputa().variante)
    }

    @Test fun maoDeOnzeEDeFerro() {
        assertNull(PlacarTruco().marcar(0, 10).maoEspecial())
        val onze = PlacarTruco().marcar(1, 11)
        assertEquals(true, onze.maoEspecial()?.startsWith("Mão de onze: Eles"))
        assertEquals(true, onze.marcar(0, 11).maoEspecial()?.startsWith("Mão de ferro"))
    }

    @Test fun zerarDaParaDesfazer() {
        val p = PlacarTruco().marcar(0, ApostaTruco.Doze).marcar(1, ApostaTruco.Truco)
        val volta = p.novaDisputa().desfazer()
        assertEquals(p, volta)
    }

    @Test fun placarSalvoAntesDaVarianteAbrePaulista() {
        val antigo = """{"nomes":["Nós","Eles"],"pontos":[5,3],"partidas":[1,0],"quemDa":2,"campeao":null,"ultimaPartida":null,"anteriores":[]}"""
        val p = io.github.andrexagris.assistentetabuleiro.dados.Armazem.json.decodeFromString(PlacarTruco.serializer(), antigo)
        assertEquals(VarianteTruco.Paulista, p.variante)
        assertEquals(listOf(5, 3), p.pontos)
    }
}
