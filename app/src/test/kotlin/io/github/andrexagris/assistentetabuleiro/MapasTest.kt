package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.rpg.Area
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Caverna
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Cidade
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Disco
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Linha
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Mapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Masmorra
import io.github.andrexagris.assistentetabuleiro.logica.rpg.OpcaoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.PedidoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Ponto
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TamanhoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TipoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Vila
import io.github.andrexagris.assistentetabuleiro.logica.rpg.distanciaALinha
import io.github.andrexagris.assistentetabuleiro.logica.rpg.gerarMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.tocam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapasTest {
    private fun pedido(t: TipoMapa, m: TamanhoMapa, semente: Int, o: Set<OpcaoMapa> = t.opcoes.toSet()) = PedidoMapa(t, m, o, semente)
    private fun cada(t: TipoMapa, vezes: Int, f: (PedidoMapa) -> Unit) = TamanhoMapa.entries.forEach { m -> repeat(vezes) { f(pedido(t, m, it * 7919 + 13)) } }

    /** Soma que muda se qualquer ponto do desenho ou nome da legenda mudar. */
    private fun assinatura(m: Mapa): String {
        var h = 17L
        fun soma(v: Long) { h = h * 1_000_003 + v }
        fun soma(p: Ponto) { soma(StrictMath.round(p.x * 1000)); soma(StrictMath.round(p.y * 1000)) }
        m.tracos.forEach { t ->
            when (t) {
                is Area -> { t.aneis.forEach { it.forEach(::soma) }; soma(t.tinta?.ordinal?.toLong() ?: -1) }
                is Linha -> { t.pontos.forEach(::soma); soma(t.tinta.ordinal.toLong()) }
                is Disco -> { soma(t.centro); soma(StrictMath.round(t.raio * 1000)) }
            }
        }
        m.locais.forEach { soma(it.em); it.nome.forEach { c -> soma(c.code.toLong()) } }
        return java.lang.Long.toHexString(h)
    }

    @Test fun codigoVaiEVolta() {
        TipoMapa.entries.forEach { t -> TamanhoMapa.entries.forEach { m ->
            for (bits in 0 until (1 shl t.opcoes.size)) listOf(0, 1, 123_456_789, PedidoMapa.SEMENTES - 1).forEach { s ->
                val p = PedidoMapa(t, m, t.opcoes.filterIndexed { i, _ -> bits and (1 shl i) != 0 }.toSet(), s)
                assertTrue(p.codigo, Regex("[0-9A-Z]{3}-[0-9A-Z]{3}-[0-9A-Z]{3}").matches(p.codigo))
                assertEquals(p, PedidoMapa.ler(p.codigo))
                assertEquals(p, PedidoMapa.ler(" " + p.codigo.lowercase().replace("-", " ").replace('0', 'o').replace('1', 'l')))
            }
        } }
    }

    @Test fun codigoErradoNaoVale() {
        listOf("", "ABC", "ABC-DEF-GHJ-K", "ÀBC-DEF-GHJ", "UUU-UUU-UUU").forEach { assertNull(it, PedidoMapa.ler(it)) }
        // Uma letra trocada quase sempre é percebida (a conferência tem 64 valores).
        val c = pedido(TipoMapa.Cidade, TamanhoMapa.Medio, 4242).codigo
        val aceitos = c.indices.filter { c[it] != '-' }.count { i -> val t = if (c[i] == '7') '8' else '7'; PedidoMapa.ler(c.substring(0, i) + t + c.substring(i + 1)) != null }
        assertTrue("$aceitos", aceitos <= 1)
    }

    @Test fun mesmoCodigoMesmoMapa() {
        TipoMapa.entries.forEach { t ->
            val p = pedido(t, TamanhoMapa.Medio, 987_654)
            assertEquals(assinatura(gerarMapa(p)), assinatura(gerarMapa(PedidoMapa.ler(p.codigo)!!)))
            assertNotEquals(assinatura(gerarMapa(p)), assinatura(gerarMapa(p.copy(semente = 987_655))))
        }
    }

    /** Se este teste falhar, códigos guardados pelas pessoas passariam a dar outro mapa: não mude os geradores sem trocar a versão do código. */
    @Test fun codigosAntigosDaoOMesmoMapa() {
        val vistos = TipoMapa.entries.flatMap { t -> TamanhoMapa.entries.map { m -> pedido(t, m, 20_261_225 + m.ordinal) } }.joinToString("\n") { "${it.codigo} ${assinatura(gerarMapa(it))}" }
        assertEquals(CONGELADOS, vistos)
    }

    @Test fun masmorraTodaLigadaComPortasNoLugar() = cada(TipoMapa.Masmorra, 40) { p ->
        val m = Masmorra(p)
        val d = m.distancias()
        m.casas.forEachIndexed { k, c -> assertEquals("${p.codigo} casa $k", c != Masmorra.ROCHA, d[k] >= 0) }
        assertTrue(p.codigo, m.salas.size >= 4)
        // Salas não se tocam.
        m.salas.forEachIndexed { i, a -> m.salas.drop(i + 1).forEach { b -> assertTrue(p.codigo, a.x1 < b.x0 || b.x1 < a.x0 || a.y1 < b.y0 || b.y1 < a.y0) } }
        // Toda sala tem porta, e toda porta separa duas casas diferentes de chão.
        val comPorta = HashSet<Int>()
        m.portas.forEach { b ->
            val a = b / 2; val c = if (b % 2 == 0) a + 1 else a + m.w
            assertTrue(p.codigo, m.casas[a] != m.casas[c] && m.casas[a] >= 0 && m.casas[c] >= 0)
            comPorta += m.casas[a]; comPorta += m.casas[c]
        }
        assertTrue(p.codigo, comPorta.containsAll((1..m.salas.size).toList()))
        assertEquals(m.salas.size, m.mapa().locais.size)
    }

    @Test fun cavernaSemAreaIsolada() = cada(TipoMapa.Caverna, 40) { p ->
        val c = Caverna(p)
        val r = c.regioes()
        assertEquals(p.codigo, 1, r.size)
        assertTrue(p.codigo, c.entrada in r[0])
        assertTrue("${p.codigo} ${r[0].size}", r[0].size >= c.w * c.h * 0.3)
        assertTrue(p.codigo, c.mapa().locais.size >= 4)
    }

    @Test fun vilaSemCasaNaRuaNemNoRio() = cada(TipoMapa.Vila, 25) { p ->
        val v = Vila(p)
        assertTrue("${p.codigo} ${v.casas.size}", v.casas.size >= 8)
        v.casas.forEachIndexed { i, a ->
            assertTrue(p.codigo, a.cantos.all { q -> v.ruas.all { distanciaALinha(q, it) > Vila.LARGURA_RUA / 2 } && (v.rio.isEmpty() || distanciaALinha(q, v.rio) > 1.4) })
            v.casas.drop(i + 1).forEach { b -> assertTrue(p.codigo, !tocam(a.cantos, b.cantos)) }
        }
        val nomes = v.mapa().locais.map { it.nome }
        assertEquals(p.codigo, nomes.size, nomes.toSet().size)
        assertTrue(p.codigo, "Taverna" in nomes)
        val seca = Vila(p.copy(opcoes = emptySet()))
        assertTrue(seca.rio.isEmpty())
        assertTrue(p.codigo, seca.arvores.size < v.arvores.size)
    }

    @Test fun cidadeComOQueFoiPedido() = cada(TipoMapa.Cidade, 20) { p ->
        val c = Cidade(p)
        assertTrue(p.codigo, c.bairros.size >= 6)
        val nomes = c.mapa().locais.map { it.nome }
        assertTrue(p.codigo, "Praça central" in nomes && "Porto" in nomes)
        assertTrue("${p.codigo} sem portão", c.portoes.isNotEmpty())
        assertTrue(p.codigo, c.bairros.none { it in c.agua })
        assertTrue(p.codigo, c.bairros.filter { it != c.praca }.sumOf { c.casasDe(it).size } > c.bairros.size * 4)
        val simples = Cidade(p.copy(opcoes = emptySet()))
        val lugares = simples.mapa().locais.map { it.nome }
        assertTrue(p.codigo, simples.agua.isEmpty() && simples.praca == null && lugares.none { it.startsWith("Portão") || it == "Porto" || it == "Praça central" })
    }

    @Test fun locaisDentroDoMapaENumerados() = TipoMapa.entries.forEach { t ->
        cada(t, 12) { p ->
            val m = gerarMapa(p)
            assertEquals((1..m.locais.size).toList(), m.locais.map { it.numero })
            m.locais.forEach { assertTrue("${p.codigo} $it", it.em.x > 0 && it.em.y > 0 && it.em.x < m.largura && it.em.y < m.altura) }
        }
    }

    @Test fun rapidos() {
        TipoMapa.entries.forEach { t ->
            gerarMapa(pedido(t, TamanhoMapa.Grande, 1))
            val t0 = System.nanoTime()
            repeat(5) { gerarMapa(pedido(t, TamanhoMapa.Grande, it)) }
            println("TEMPO $t grande: ${(System.nanoTime() - t0) / 5_000_000} ms, ${gerarMapa(pedido(t, TamanhoMapa.Grande, 1)).tracos.size} traços")
        }
    }

    private companion object {
        val CONGELADOS = listOf(
            "201-6MM-PK2 b8ec5c00927fab14",
            "241-6MM-PM5 ccc2cbdd73ca83ae",
            "281-6MM-PQ4 1b4752f0610f2f08",
            "2G1-6MM-PJD d8663ff43d45ee4a",
            "2M1-6MM-PN4 3ef033224c8e812c",
            "2R1-6MM-PQJ cee6432174afaa4",
            "31H-6MM-PKJ 8ce48210381ecdd6",
            "35H-6MM-PMJ 1b68c98f79932d0",
            "39H-6MM-PQ1 c5a7255abbe7890",
            "3KH-6MM-PJ3 157c949b637f039f",
            "3QH-6MM-PNF 69b779fa17892e9a",
            "3VH-6MM-PP0 7d2692e574195730",
        ).joinToString("\n")
    }
}
