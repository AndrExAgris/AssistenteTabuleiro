package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.AparenciaMagic
import io.github.andrexagris.assistentetabuleiro.logica.ContadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CoresDeck
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.MotivoDerrota
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MagicTest {
    private fun cores(s: String) = s.map { CorMagic.deLetra(it)!! }.toSet()

    @Test fun nomesDasCombinacoes() {
        assertEquals("Mono azul", CoresDeck.combinacao(cores("U")).nome)
        assertEquals("Golgari", CoresDeck.combinacao(cores("GB")).nome)
        assertEquals("Esper", CoresDeck.combinacao(cores("BUW")).nome)
        assertEquals("Sem o verde", CoresDeck.combinacao(cores("WUBR")).nome)
        assertEquals("Cinco cores", CoresDeck.combinacao(cores("WUBRG")).nome)
        assertEquals("Incolor/Eldrazi", CoresDeck.combinacao(cores("C")).nome)
        assertEquals("Incolor/Eldrazi", CoresDeck.combinacao(emptySet()).nome)
        assertEquals("Boros", CoresDeck.combinacao(cores("RWC")).nome) // incolor junto com cor é ignorado
        // Todas as 32 combinações de cores têm nome.
        for (m in 0 until 32) {
            val s = CorMagic.coloridas.filterIndexed { i, _ -> m and (1 shl i) != 0 }.toSet()
            assertEquals(CoresDeck.normalizar(s).size, CoresDeck.combinacao(s).ordem.size)
        }
    }

    @Test fun incolorSoSozinho() {
        assertEquals(cores("C"), CoresDeck.alternar(cores("WU"), CorMagic.C))
        assertEquals(cores("W"), CoresDeck.alternar(cores("C"), CorMagic.W))
        assertEquals(cores("C"), CoresDeck.alternar(cores("W"), CorMagic.W))
    }

    @Test fun vidaInicialPorFormato() {
        assertTrue(PartidaMagic.nova(FormatoMagic.Sessenta, 2).jogadores.all { it.vida == 20 })
        assertTrue(PartidaMagic.nova(FormatoMagic.Commander, 6).jogadores.all { it.vida == 40 })
        assertEquals(6, PartidaMagic.nova(FormatoMagic.Commander, 9).n)
        assertEquals(2, PartidaMagic.nova(FormatoMagic.Commander, 1).n)
    }

    @Test fun danoDeComandanteDescontaDaVidaEDerrotaCom21() {
        var p = PartidaMagic.nova(FormatoMagic.Commander, 4)
        p = p.mudarDano(para = 0, de = 2, delta = 20)
        assertEquals(20, p.jogadores[0].vida)
        assertNull(p.motivoDerrota(0))
        p = p.mudarDano(0, 2, 1)
        assertEquals(MotivoDerrota.Comandante, p.motivoDerrota(0))
        // Tirar dano devolve a vida.
        p = p.mudarDano(0, 2, -5)
        assertEquals(24, p.jogadores[0].vida)
        assertEquals(0, p.mudarDano(0, 2, -100).jogadores[0].dano[2]!!.a)
    }

    @Test fun partnerDivideODano() {
        var p = PartidaMagic.nova(FormatoMagic.Commander, 3).alternarPartner(0, 1)
        p = p.mudarDano(0, 1, 15).mudarDano(0, 1, 15, segundo = true)
        assertEquals(10, p.jogadores[0].vida)
        assertNull(p.motivoDerrota(0)) // 15 + 15 de comandantes diferentes não derrota
        p = p.mudarDano(0, 1, 6, segundo = true)
        assertEquals(MotivoDerrota.Comandante, p.motivoDerrota(0))
        // Desligar o partner devolve o dano do segundo comandante.
        val sem = p.alternarPartner(0, 1)
        assertEquals(p.jogadores[0].vida + 21, sem.jogadores[0].vida)
    }

    @Test fun vidaZeroEVenenoDerrotam() {
        val p = PartidaMagic.nova(FormatoMagic.Sessenta, 2)
        assertEquals(MotivoDerrota.Vida, p.mudarVida(0, -20).motivoDerrota(0))
        assertEquals(MotivoDerrota.Veneno, p.mudarContador(1, ContadorMagic.Veneno, 10).motivoDerrota(1))
        // Em 60 cartas, dano de comandante não conta.
        assertNull(p.mudarDano(0, 1, 21).copy(jogadores = p.jogadores).motivoDerrota(0))
    }

    @Test fun desfazerDerrotaIgnoraAteOMotivoMudar() {
        var p = PartidaMagic.nova(FormatoMagic.Sessenta, 2).mudarVida(0, -20)
        assertTrue(p.derrotado(0))
        p = p.ignorarDerrota(0)
        assertFalse(p.derrotado(0))
        p = p.mudarVida(0, 3)
        assertFalse(p.derrotado(0))
        assertTrue(p.mudarVida(0, -3).derrotado(0)) // voltou a 0: derrotado de novo
    }

    @Test fun partidaSalvaComAscensaoAindaLe() {
        // v0.11.0 salvava a ascensão no mapa de marcadores; a partida tem que continuar abrindo, sem mostrá-la.
        val p = PartidaMagic.nova(FormatoMagic.Commander, 2).mudarContador(0, ContadorMagic.Veneno, 2)
        val texto = Armazem.json.encodeToString(PartidaMagic.serializer(), p)
            .replace("\"contadores\":{\"Veneno\":2}", "\"contadores\":{\"Veneno\":2,\"Ascensao\":1}")
            .replace("\"jogadores\"", "\"monarca\":1,\"jogadores\"")
        assertTrue(texto.contains("Ascensao"))
        val lida = Armazem.json.decodeFromString(PartidaMagic.serializer(), texto)
        assertEquals(listOf(ContadorMagic.Veneno to 2), lida.contadoresVisiveis(0))
        assertFalse(ContadorMagic.Ascensao in ContadorMagic.ativos)
    }

    @Test fun soContadoresComValorAparecem() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 2)
            .mudarContador(0, ContadorMagic.Energia, 2).mudarContador(0, ContadorMagic.Veneno, 1)
        assertEquals(listOf(ContadorMagic.Energia to 2, ContadorMagic.Veneno to 1), p.contadoresVisiveis(0))
        assertEquals(emptyList<Pair<ContadorMagic, Int>>(), p.contadoresVisiveis(1))
        assertEquals(0, p.mudarContador(0, ContadorMagic.Ascensao, 5).valorContador(0, ContadorMagic.Ascensao))
    }

    @Test fun taxaDeComandante() {
        var p = PartidaMagic.nova(FormatoMagic.Commander, 2)
        assertEquals(0, p.jogadores[0].taxa)
        p = p.mudarLancamentos(0, 1).mudarLancamentos(0, 1)
        assertEquals(4, p.jogadores[0].taxa)
        assertEquals(0, p.mudarLancamentos(1, -1).jogadores[1].lancamentos)
    }

    @Test fun reiniciarMantemJogadoresEFormato() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 3).perfil(1, "Ana", cores("BG")).mudarVida(1, -7).mudarContador(1, ContadorMagic.Veneno, 3)
            .mudarAparencia(1, AparenciaMagic.Vitral)
        val r = p.reiniciada()
        assertEquals(AparenciaMagic.Vitral, r.jogadores[1].aparencia)
        assertEquals(AparenciaMagic.Fluida, r.jogadores[0].aparencia)
        assertEquals("Ana", r.jogadores[1].nome)
        assertEquals(cores("BG"), r.jogadores[1].cores)
        assertEquals(40, r.jogadores[1].vida)
        assertEquals(0, r.valorContador(1, ContadorMagic.Veneno))
        assertEquals(3, r.n)
    }

    @Test fun manaDeCadaJogador() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 4).mudarMana(0, 1, 3).mudarMana(2, 4, 2).mudarMana(0, 1, -5)
        assertEquals(listOf(0, 0, 0, 0, 0, 0), p.jogadores[0].mana)
        assertEquals(2, p.jogadores[2].mana[4])
        assertEquals(0, p.esvaziarMana(2).jogadores[2].mana.sum())
        assertEquals(0, p.mudarMana(1, 5, 4).reiniciada().jogadores[1].mana.sum())
    }

    @Test fun danoDoProprioComandante() {
        // Alguém roubou o comandante do jogador 2 e bateu nele com ele.
        val p = PartidaMagic.nova(FormatoMagic.Commander, 4).mudarDano(1, 1, 21)
        assertEquals(19, p.jogadores[1].vida)
        assertEquals(MotivoDerrota.Comandante, p.motivoDerrota(1))
    }
}
