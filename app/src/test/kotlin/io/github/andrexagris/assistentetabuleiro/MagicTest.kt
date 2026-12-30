package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.descreverMudanca
import io.github.andrexagris.assistentetabuleiro.logica.RelogioMagic
import io.github.andrexagris.assistentetabuleiro.logica.ExtrasMagic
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

    @Test fun extrasComecamDesligadosESaoLembrados() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 3)
        assertEquals(ExtrasMagic(), p.extras)
        assertFalse(p.extras.relogio || p.extras.monarca || p.extras.iniciativa)
        assertEquals(ContadorMagic.ativos, p.marcadoresEmUso)
        val escolhidos = ExtrasMagic(tempoTurno = true, monarca = true, marcadores = setOf(ContadorMagic.Veneno))
        val nova = PartidaMagic.nova(FormatoMagic.Commander, 3, p, escolhidos)
        assertEquals(escolhidos, nova.reiniciada().extras)
        assertEquals(escolhidos, PartidaMagic.nova(FormatoMagic.Sessenta, 2, nova).extras)
        // Marcador que a mesa não usa não aparece, nem com valor.
        assertEquals(emptyList<Pair<ContadorMagic, Int>>(), nova.mudarContador(0, ContadorMagic.Energia, 2).contadoresVisiveis(0))
        // Partida salva antes desta versão.
        val antiga = """{"formato":"Commander","jogadores":[{"nome":"Ana","vida":40},{"nome":"Bia","vida":31,"contadores":{"Veneno":2,"Ascensao":1}}]}"""
        val lida = Armazem.json.decodeFromString(PartidaMagic.serializer(), antiga)
        assertEquals(ExtrasMagic(), lida.extras)
        assertEquals(listOf(ContadorMagic.Veneno to 2), lida.contadoresVisiveis(1))
    }

    @Test fun monarcaEIniciativaSaoUmSoNaMesa() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 4, extras = ExtrasMagic(monarca = true, iniciativa = true))
        assertTrue((0..3).none { p.ehMonarca(it) || p.temIniciativa(it) })
        val a = p.passarMonarca(1).passarIniciativa(2)
        val b = a.passarMonarca(3)
        assertEquals(listOf(3), (0..3).filter { b.ehMonarca(it) })
        assertEquals(listOf(2), (0..3).filter { b.temIniciativa(it) })
        assertEquals(null, b.passarMonarca(3).monarca)
        assertEquals(null, b.reiniciada().monarca)
        assertEquals("Monarca: Jogador 2 → Jogador 4", descreverMudanca(a, b))
        assertEquals("Iniciativa: ninguém → Jogador 3", descreverMudanca(p.passarMonarca(1), a))
        // Desligado, não aparece mesmo que tenha dono.
        assertFalse(b.copy(extras = ExtrasMagic()).ehMonarca(3))
    }

    @Test fun nomesDaListaLevamOPerfilJunto() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 3, nomes = listOf("Ana", "Bia", "Caio")).perfil(0, "Ana", cores("BG")).perfil(1, "Bia", cores("R"))
        val n = PartidaMagic.nova(FormatoMagic.Commander, 4, p, nomes = listOf("Bia", "Ana", "Dani"))
        assertEquals(listOf("Bia", "Ana", "Dani", "Jogador 4"), n.jogadores.map { it.nome })
        assertEquals(cores("R"), n.jogadores[0].cores)
        assertEquals(cores("BG"), n.jogadores[1].cores)
    }

    @Test fun relogioContaSoOTempoDeJogo() {
        var r = RelogioMagic.novo(1_000)
        assertEquals(9_000, r.partida(10_000))
        r = r.novoTurno(10_000)
        assertEquals(9_000, r.partida(10_000)); assertEquals(0, r.turno(10_000))
        r = r.pausar(15_000)
        assertFalse(r.correndo)
        assertEquals(14_000, r.partida(99_000)); assertEquals(5_000, r.turno(99_000))
        r = r.retomar(100_000)
        assertEquals(15_000, r.partida(101_000))
        // Uma consulta rápida a outra tela conta; o app fechado até o dia seguinte, não.
        assertEquals(74_000, r.sair(101_000).voltar(160_000).partida(160_000))
        val amanha = 101_000 + 20 * 3_600_000L
        val v = r.sair(101_000).voltar(amanha)
        assertTrue(v.correndo)
        assertEquals(15_000, v.partida(amanha))
        assertEquals(16_000, v.partida(amanha + 1_000))
    }

    @Test fun sorteioNoMeioDaPartidaIgnoraQuemPerdeu() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 4).mudarVida(1, -40)
        assertEquals(listOf(0, 2, 3), p.noJogo())
        assertEquals(listOf(0, 1, 2, 3), p.mudarVida(0, -40).mudarVida(2, -40).noJogo())
    }

    @Test fun vidaInicialEscolhidaContinuaNoReinicio() {
        val p = PartidaMagic.nova(FormatoMagic.Sessenta, 2, vidaInicial = 30)
        assertEquals(listOf(30, 30), p.jogadores.map { it.vida })
        assertEquals(listOf(30, 30), p.mudarVida(0, -9).reiniciada().jogadores.map { it.vida })
        assertEquals(listOf(40, 40), PartidaMagic.nova(FormatoMagic.Commander, 2, p).jogadores.map { it.vida })
    }

    @Test fun vidaDeVariosDeUmaVez() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 4)
        val d = p.mudarVidas(setOf(0, 2, 3), -2)
        assertEquals(listOf(38, 40, 38, 38), d.jogadores.map { it.vida })
        assertEquals("Vida de 3 jogadores: −2", descreverMudanca(p, d))
    }
}
