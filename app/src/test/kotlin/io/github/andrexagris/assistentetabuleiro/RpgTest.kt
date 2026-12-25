package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.rpg.CadeiaNomes
import io.github.andrexagris.assistentetabuleiro.logica.rpg.EstiloNomes
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Ideias
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Iniciativa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TipoIdeia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RpgTest {
    private val base = Iniciativa().com("Ana", 12, 20).com("Lobo", 17, 8).com("Beto", 12).com("Lobo", 5, 8)
    private fun Iniciativa.nomes() = combatentes.map { it.nome }
    private fun Iniciativa.id(n: String) = combatentes.first { it.nome == n }.id
    private fun Iniciativa.daVez() = combatentes.firstOrNull { it.id == vez }?.nome

    @Test fun ordemPeloValorEEmpatePelaChegada() = assertEquals(listOf("Lobo", "Ana", "Beto", "Lobo 2"), base.nomes())

    @Test fun nomeVazioNaoEntra() = assertEquals(base, base.com("  ", 3))

    @Test fun turnosERodadas() {
        var c = base
        assertNull(c.daVez())
        val vistos = List(9) { c = c.proximo(); "${c.rodada} ${c.daVez()}" }
        assertEquals(listOf("1 Lobo", "1 Ana", "1 Beto", "1 Lobo 2", "2 Lobo", "2 Ana", "2 Beto", "2 Lobo 2", "3 Lobo"), vistos)
        assertEquals(Iniciativa(), Iniciativa().proximo())
    }

    @Test fun sairPassaAVez() {
        val c = base.proximo().proximo()
        assertEquals("Beto", c.sem(c.id("Ana")).daVez())
        assertEquals("Ana", c.sem(c.id("Lobo")).daVez())
        val ultimo = c.proximo().proximo().let { it.sem(it.id("Lobo 2")) }
        assertEquals("Lobo", ultimo.daVez()); assertEquals(2, ultimo.rodada)
        var tudo = c; while (tudo.combatentes.isNotEmpty()) tudo = tudo.sem(tudo.combatentes[0].id)
        assertEquals(0, tudo.rodada); assertNull(tudo.vez)
    }

    @Test fun moverEditarEDesfazer() {
        val m = base.mover(base.id("Beto"), -1)
        assertEquals(listOf("Lobo", "Beto", "Ana", "Lobo 2"), m.nomes())
        assertEquals(base, base.mover(base.id("Lobo"), -1))
        val e = m.editar(m.combatentes.first { it.nome == "Lobo 2" }.copy(valor = 30))
        assertEquals("Lobo 2", e.nomes().first())
        assertEquals(m, e.desfazer()); assertEquals(base, m.desfazer())
    }

    @Test fun vidaECondicoes() {
        val id = base.id("Ana")
        var c = base.mudarVida(id, -25)
        assertEquals(0, c.combatentes.first { it.id == id }.vida); assertTrue(c.combatentes.first { it.id == id }.caido)
        c = c.alternarCondicao(id, "Cego").alternarCondicao(id, " Meu efeito ")
        assertEquals(listOf("Cego", "Meu efeito"), c.combatentes.first { it.id == id }.condicoes)
        assertEquals(listOf("Meu efeito"), c.alternarCondicao(id, "Cego").combatentes.first { it.id == id }.condicoes)
        val r = c.proximo().recomecar()
        assertEquals(0, r.rodada); assertEquals(20, r.combatentes.first { it.id == id }.vida); assertTrue(r.combatentes.all { it.condicoes.isEmpty() })
        assertEquals(1, r.desfazer().rodada)
    }

    @Test fun historicoTemLimite() {
        var c = base; repeat(200) { c = c.proximo() }
        assertEquals(60, c.anteriores.size)
    }

    @Test fun nomesNovosEmTodosOsEstilos() = EstiloNomes.entries.forEach { e ->
        assertTrue("${e.nome} ${e.exemplos.size}", e.exemplos.size >= 45)
        assertEquals(e.nome, e.exemplos.size, e.exemplos.toSet().size)
        val n = CadeiaNomes(e.exemplos).gerar(20, Random(3))
        println("NOMES ${e.nome}: $n")
        assertEquals(e.nome, 20, n.toSet().size)
        val conhecidos = e.exemplos.map { it.lowercase() }.toSet()
        n.forEach { assertTrue(it, it[0].isUpperCase() && it.lowercase() !in conhecidos && it.length in 4..14) }
    }

    @Test fun listaPropria() {
        assertEquals(listOf("Ana Maria", "Beto", "Caio"), CadeiaNomes.lista("Ana Maria, Beto;\n\n Caio \nBeto,x"))
        assertTrue(CadeiaNomes(listOf("Ana", "Beto")).gerar(5).isEmpty())
        assertFalse(CadeiaNomes(listOf("Marina", "Mariana", "Carina", "Karina", "Catarina", "Martina")).gerar(5, Random(1)).isEmpty())
        // Lista que não dá nome novo não trava.
        CadeiaNomes(listOf("aa", "bb", "cc", "dd", "ee")).gerar(20, Random(1))
        CadeiaNomes(listOf("李小", "王大", "张三", "陈四", "刘五")).gerar(20, Random(1))
    }

    @Test fun ideiasCompletasESemTravessao() = TipoIdeia.entries.forEach { t ->
        val varias = List(200) { Ideias.gerar(t, Random(it)) }
        println("IDEIA ${varias[0].texto()}")
        varias.forEach { i ->
            assertTrue(i.titulo, i.titulo.isNotBlank() && i.linhas.size >= 4 && i.linhas.all { (r, x) -> r.isNotBlank() && x.isNotBlank() })
            assertFalse(i.texto(), '—' in i.texto() || '–' in i.texto())
        }
        assertTrue("$t repete", varias.map { it.texto() }.toSet().size > 190)
    }
}
