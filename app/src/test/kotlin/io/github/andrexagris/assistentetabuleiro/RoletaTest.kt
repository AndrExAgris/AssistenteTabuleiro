package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.Roleta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RoletaTest {
    @Test fun fatiaDoTopoSemGirar() {
        assertEquals(0, Roleta.fatiaNoPonteiro(0f, 4))
        // Girando 90° no sentido horário, a fatia que estava à esquerda (a última, com 4) chega ao topo.
        assertEquals(3, Roleta.fatiaNoPonteiro(90f, 4))
        assertEquals(2, Roleta.fatiaNoPonteiro(180f, 4))
        assertEquals(1, Roleta.fatiaNoPonteiro(-90f, 4))
    }

    @Test fun paraNaFatiaSorteada() {
        val r = Random(7)
        repeat(2000) {
            val n = r.nextInt(2, 201)
            val alvo = r.nextInt(n)
            val atual = r.nextFloat() * 5000f
            val voltas = r.nextInt(3, 8)
            val final = Roleta.anguloFinal(atual, alvo, n, voltas, r.nextFloat() - 0.5f)
            assertEquals("n=$n alvo=$alvo", alvo, Roleta.fatiaNoPonteiro(final, n))
            assertTrue(final >= atual + voltas * 360f)
            assertTrue(final < atual + (voltas + 1) * 360f)
        }
    }

    @Test fun itens() {
        assertEquals(50, Roleta.numeros(1, 50).size)
        assertEquals(listOf("-1", "0", "1"), Roleta.numeros(-1, 1))
        assertTrue(Roleta.numeros(5, 4).isEmpty())
        assertTrue(Roleta.numeros(1, 201).isEmpty())
        assertEquals(26, Roleta.letras(false).size)
        assertEquals(21, Roleta.letras(true).size)
    }
}
