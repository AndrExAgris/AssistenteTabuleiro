package io.github.andrexagris.assistentetabuleiro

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
}
