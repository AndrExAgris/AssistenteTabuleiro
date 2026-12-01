package io.github.andrexagris.assistentetabuleiro.logica

import kotlin.math.floor

/**
 * Roleta montada na hora: uma fatia por item, todas do mesmo tamanho. A fatia 0 começa no topo e as outras seguem no
 * sentido horário. O ponteiro fica parado no topo; a roleta gira no sentido horário ([graus] acumulados).
 *
 * O resultado é sorteado antes de girar (cada fatia tem a mesma chance) e a animação só leva a roleta até ele.
 */
object Roleta {
    const val MAX_FATIAS = 200

    /** Fatia que está embaixo do ponteiro com a roleta girada [graus]. */
    fun fatiaNoPonteiro(graus: Float, n: Int): Int {
        if (n <= 1) return 0
        val noTopo = (((-graus) % 360f) + 360f) % 360f // ângulo da roleta que ficou no topo
        return floor(noTopo / (360f / n)).toInt().coerceIn(0, n - 1)
    }

    /**
     * Ângulo final para parar na fatia [alvo], com pelo menos [voltas] voltas a partir de [atual].
     * [desvio] (de -0,5 a 0,5) tira o ponteiro do meio exato da fatia, para não parar sempre no centro.
     */
    fun anguloFinal(atual: Float, alvo: Int, n: Int, voltas: Int, desvio: Float = 0f): Float {
        val fatia = 360f / n
        val d = desvio.coerceIn(-0.45f, 0.45f)
        val alvoNoTopo = (alvo + 0.5f + d) * fatia
        val resto = ((-alvoNoTopo % 360f) + 360f) % 360f // giro (módulo 360) que põe esse ponto no topo
        val base = atual + voltas * 360f
        val baseMod = ((base % 360f) + 360f) % 360f
        var final = base - baseMod + resto
        if (final < base) final += 360f
        return final
    }

    /** Números de [de] a [ate] (no máximo [MAX_FATIAS]); vazio se a faixa for inválida ou grande demais. */
    fun numeros(de: Int, ate: Int): List<String> =
        if (ate < de || ate.toLong() - de + 1 > MAX_FATIAS) emptyList() else (de..ate).map { it.toString() }

    private val RARAS = setOf('K', 'W', 'Y', 'X', 'Q')

    fun letras(semRaras: Boolean): List<String> = ('A'..'Z').filter { !semRaras || it !in RARAS }.map { it.toString() }
}
