package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.Recentes
import io.github.andrexagris.assistentetabuleiro.logica.DetectorBalanco
import io.github.andrexagris.assistentetabuleiro.logica.Roleta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.AjustesEquipes
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.EstadoRoleta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.inicial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

class RoletaTest {
    @Test fun arcoApontadoPelaSeta() {
        // O arco 0 é centrado no alto: vai de -45° a 45° com quatro itens.
        assertEquals(0, Roleta.itemNaSeta(0f, 4))
        assertEquals(0, Roleta.itemNaSeta(44f, 4))
        assertEquals(1, Roleta.itemNaSeta(46f, 4))
        assertEquals(1, Roleta.itemNaSeta(90f, 4))
        assertEquals(3, Roleta.itemNaSeta(-90f, 4))
        assertEquals(0, Roleta.itemNaSeta(316f, 4))
        assertEquals(2, Roleta.itemNaSeta(180f + 720f, 4))
    }

    @Test fun paraNoMeioDoArcoSorteado() {
        val r = Random(7)
        repeat(2000) {
            val n = r.nextInt(2, 201)
            val alvo = r.nextInt(n)
            val atual = r.nextFloat() * 360f
            val voltas = r.nextInt(3, 8)
            val final = Roleta.anguloFinal(atual, alvo, n, voltas)
            assertEquals("n=$n alvo=$alvo", alvo, Roleta.itemNaSeta(final, n))
            val meio = alvo * 360f / n
            val d = abs(((final - meio) % 360f + 540f) % 360f - 180f)
            assertTrue("$d", d < 0.05f)
            assertTrue(final >= atual + voltas * 360f)
            assertTrue(final <= atual + (voltas + 1) * 360f)
        }
    }

    @Test fun itens() {
        assertEquals(50, Roleta.numeros(1, 50).size)
        assertEquals(listOf("-1", "0", "1"), Roleta.numeros(-1, 1))
        assertTrue(Roleta.numeros(5, 4).isEmpty())
        assertTrue(Roleta.numeros(1, 201).isEmpty())
        assertEquals(26, Roleta.letras(false).size)
        assertEquals(21, Roleta.letras(true).size)
        assertEquals("É", inicial(" érica"))
        assertEquals("?", inicial("  "))
        assertEquals("😀", inicial("😀 Ana"))
    }

    /** Com nomes enormes e curtos, em anéis pequenos e grandes: nada se cobre, nada sai do quadro, a seta fica livre. */
    @Test fun etiquetasECirculosNaoSeCobrem() {
        val altura = 26f
        listOf(110f, 150f, 200f).forEach { metade ->
            for (n in 2..Roleta.MAX_COM_ETIQUETA) listOf(30f, 500f).forEach { natural ->
                val fora = metade - 4; val dentro = fora * 0.8f
                val h = if (n <= 8) altura else 20f
                val c = if (n <= 4) 22f else if (n <= 6) 19f else if (n <= 8) 16f else 0f
                val l = Roleta.disposicao(List(n) { natural }, 112f, h, metade, metade, fora, dentro, c, fora * 0.32f, 3f)
                l.forEachIndexed { i, a ->
                    assertTrue("n=$n fora do quadro", abs(a.x) + a.largura / 2 <= metade + 0.01f && abs(a.y) + h / 2 <= metade + 0.01f)
                    l.forEachIndexed { j, b ->
                        if (j > i) {
                            assertTrue("n=$n metade=$metade etiquetas $i e $j", abs(a.x - b.x) >= (a.largura + b.largura) / 2 || abs(a.y - b.y) >= h)
                            if (c > 0) assertTrue("n=$n círculos $i e $j", hypot(a.circuloX - b.circuloX, a.circuloY - b.circuloY) >= 2 * c)
                        }
                        // Nenhum círculo embaixo de uma etiqueta.
                        if (c > 0) {
                            val fx = maxOf(0f, abs(a.circuloX - b.x) - b.largura / 2); val fy = maxOf(0f, abs(a.circuloY - b.y) - h / 2)
                            assertTrue("n=$n metade=$metade círculo $i e etiqueta $j", hypot(fx, fy) >= c)
                        }
                    }
                    if (c > 0 && metade >= 150f) assertTrue("n=$n seta", hypot(a.circuloX, a.circuloY) >= fora * 0.32f + c - 1f)
                }
            }
        }
    }

    @Test fun balancarTresVezes() {
        val d = DetectorBalanco()
        // Parado e andando: nada.
        for (t in 0L..2000L step 60) assertFalse(d.ler(0.3f, 2f, 9.6f, t))
        assertFalse(d.ler(20f, 5f, 9f, 3000)); assertFalse(d.ler(-20f, 5f, 9f, 3200)); assertTrue(d.ler(20f, 5f, 9f, 3400))
        // O resto do mesmo balançar não conta de novo; outro, depois, conta.
        listOf(3600L, 3800L, 4000L).forEach { assertFalse(d.ler(25f, 0f, 0f, it)) }
        assertFalse(d.ler(25f, 0f, 0f, 6000)); assertFalse(d.ler(-25f, 0f, 0f, 6200)); assertTrue(d.ler(25f, 0f, 0f, 6400))
        // Pancadas separadas (largar na mesa) não somam.
        listOf(9000L, 11000L, 13000L, 15000L).forEach { assertFalse(d.ler(30f, 0f, 0f, it)) }
    }

    @Test fun idsAntigosContinuamValendo() {
        assertEquals("mesa.dedo", Catalogo.idAtual("mesa.equipes"))
        assertEquals("sorteio.generico", Catalogo.idAtual("roleta"))
        assertEquals("mesa.turnos", Catalogo.idAtual("mesa.turnos"))
        listOf("mesa.equipes", "roleta").forEach { assertTrue(Catalogo.ferramenta(Catalogo.idAtual(it)) != null) }
        assertEquals(listOf("mesa.dedo", "sorteio.generico", "placar.truco"), Recentes(listOf("mesa.equipes", "roleta", "mesa.dedo", "placar.truco")).atualizados(Catalogo::idAtual).ids)
    }

    @Test fun estadosSalvosAntesDaMudancaAbrem() {
        val r = Armazem.json.decodeFromString(EstadoRoleta.serializer(), """{"modo":"Lista","de":1,"ate":10,"semRaras":false,"lista":2,"som":false,"angulo":211.5,"resultado":"Sushi","historico":["Sushi","Pizza"]}""")
        assertEquals(2, r.lista); assertFalse(r.som); assertTrue(r.balancar); assertEquals(null, r.indice); assertEquals(2, r.historico.size)
        assertEquals(AjustesEquipes(3, false), Armazem.json.decodeFromString(AjustesEquipes.serializer(), """{"equipes":3}"""))
    }
}
