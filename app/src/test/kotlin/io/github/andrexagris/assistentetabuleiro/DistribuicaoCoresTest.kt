package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.DistribuicaoCores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DistribuicaoCoresTest {
    @Test fun duasCoresDividemNoMeio() {
        val s = DistribuicaoCores.sementes(2, 123)
        assertEquals(listOf(0, 1), s.map { it.cor })
        assertEquals(0.5f, (s[0].x + s[1].x) / 2, 1e-6f)
        assertEquals(s[0].y, s[1].y, 1e-6f)
    }

    @Test fun todaCorApareceEFicaDentroDoBloco() {
        for (n in 1..5) for (semente in 0 until 200) {
            val s = DistribuicaoCores.sementes(n, semente)
            assertEquals((0 until n).toSet(), s.map { it.cor }.toSet())
            assertTrue(s.size <= DistribuicaoCores.MAX_SEMENTES)
            assertTrue(s.all { it.x in 0f..1f && it.y in 0f..1f })
        }
    }

    @Test fun mesmaSementeMesmoDesenho() {
        assertEquals(DistribuicaoCores.sementes(5, 42), DistribuicaoCores.sementes(5, 42))
        assertTrue(DistribuicaoCores.sementes(5, 42) != DistribuicaoCores.sementes(5, 43))
    }
}
