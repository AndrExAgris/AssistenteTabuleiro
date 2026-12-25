package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.PortosCatan
import io.github.andrexagris.assistentetabuleiro.logica.TabuleiroCatan
import io.github.andrexagris.assistentetabuleiro.logica.Catan
import io.github.andrexagris.assistentetabuleiro.logica.Terreno
import io.github.andrexagris.assistentetabuleiro.logica.VersaoCatan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CatanTest {
    @Test fun tamanhosDasVersoes() {
        VersaoCatan.entries.forEach { v ->
            assertEquals(v.linhas.sum(), v.terrenos.values.sum())
            assertEquals(v.linhas.sum() - v.terrenos.getValue(Terreno.Deserto), v.numeros.size)
        }
        assertEquals(19, Catan.posicoes(VersaoCatan.Base).size)
        assertEquals(30, Catan.posicoes(VersaoCatan.CincoSeis).size)
        assertEquals(54, Catan.vertices(VersaoCatan.Base).size)
        assertEquals(80, Catan.vertices(VersaoCatan.CincoSeis).size)
    }

    @Test fun vizinhancaDoMeio() {
        val p = Catan.posicoes(VersaoCatan.Base)
        val meio = Catan.centro(VersaoCatan.Base).single()
        assertEquals(6, p.count { it != meio && Catan.vizinhos(it, meio) })
        assertEquals(2, Catan.centro(VersaoCatan.CincoSeis).size)
    }

    @Test fun tabuleirosRespeitamAsRegras() {
        val r = Random(42)
        VersaoCatan.entries.forEach { v ->
            listOf(true, false).forEach { centro ->
                repeat(15) {
                    val t = Catan.gerar(v, centro, r, tentativas = 40)
                    // Quantidades certas.
                    assertEquals(v.terrenos, t.hexagonos.groupingBy { it.terreno }.eachCount())
                    assertEquals(v.numeros.sorted(), t.hexagonos.mapNotNull { it.numero }.sorted())
                    t.hexagonos.filter { it.terreno == Terreno.Deserto }.forEach { assertNull(it.numero) }
                    if (centro) assertEquals(Catan.centro(v).toSet(), t.hexagonos.filter { it.terreno == Terreno.Deserto }.map { it.linha to it.x }.toSet())
                    // 6 e 8 nunca vizinhos; números iguais nunca vizinhos.
                    t.hexagonos.forEach { a ->
                        t.hexagonos.filter { b -> b != a && Catan.vizinhos(a.linha to a.x, b.linha to b.x) }.forEach { b ->
                            if (a.numero != null && b.numero != null) {
                                assertTrue(a.numero != b.numero)
                                assertTrue(!(a.numero in setOf(6, 8) && b.numero in setOf(6, 8)))
                            }
                        }
                    }
                    // Nenhum vértice com chance exagerada.
                    assertTrue(Catan.maiorVertice(t) <= 11)
                }
            }
        }
    }

    @Test fun portosDaCaixa() {
        // Regras de 2020: um 2:1 por recurso e quatro 3:1; a expansão soma um 2:1 de lã e um 3:1.
        val base = PortosCatan.pecas(VersaoCatan.Base)
        assertEquals(9, base.size)
        assertEquals(4, base.count { it == null })
        assertEquals(Terreno.entries.filter { it.recurso != null }.toSet(), base.filterNotNull().toSet())
        val maior = PortosCatan.pecas(VersaoCatan.CincoSeis)
        assertEquals(11, maior.size)
        assertEquals(5, maior.count { it == null })
        assertEquals(2, maior.count { it == Terreno.Pasto })
    }

    @Test fun portosFicamNoMarENaoDividemCruzamento() {
        VersaoCatan.entries.forEach { v ->
            val dentro = Catan.posicoes(v).toSet()
            repeat(20) { semente ->
                val portos = PortosCatan.sortear(v, Random(semente))
                assertEquals(PortosCatan.pecas(v).groupingBy { it }.eachCount(), portos.groupingBy { it.recurso }.eachCount())
                portos.forEach { p ->
                    assertTrue("$p", (p.linha to p.x) in dentro)
                    assertTrue("$p", PortosCatan.vizinho(p) !in dentro)
                }
                // Cada porto usa dois cruzamentos só dele: os cruzamentos que tocam o hexágono e o mar ao lado.
                val pontas = portos.flatMap { p ->
                    val a = p.linha to p.x; val b = PortosCatan.vizinho(p)
                    val comuns = (-1..v.linhas.size).flatMap { l -> (-3..20).map { l to it } }.filter { Catan.vizinhos(it, a) && Catan.vizinhos(it, b) }
                    assertEquals(2, comuns.size)
                    comuns.map { setOf(a, b, it) }
                }
                assertEquals(pontas.size, pontas.toSet().size)
            }
        }
        assertTrue((0..9).map { PortosCatan.sortear(VersaoCatan.Base, Random(it)) }.toSet().size > 5)
    }

    @Test fun tabuleiroSalvoSemPortosContinuaAbrindo() {
        val t = io.github.andrexagris.assistentetabuleiro.dados.Armazem.json.decodeFromString(
            TabuleiroCatan.serializer(), """{"versao":"Base","hexagonos":[{"linha":0,"x":2,"terreno":"Campo","numero":6}]}""",
        )
        assertTrue(t.portos.isEmpty())
    }
}
