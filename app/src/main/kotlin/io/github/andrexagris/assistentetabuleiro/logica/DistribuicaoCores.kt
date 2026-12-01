package io.github.andrexagris.assistentetabuleiro.logica

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Um ponto do bloco (frações de 0 a 1 da largura e da altura) com o índice da cor dele no deck. */
data class SementeCor(val x: Float, val y: Float, val cor: Int)

/**
 * Como as cores de um deck se espalham pelo bloco. Cada pixel pega a cor da semente mais perto (diagrama de Voronoi);
 * o desenho distorce um pouco as divisas para ficarem orgânicas.
 *
 * - 1 cor: o bloco todo.
 * - 2 cores: divisão simples no meio (esquerda e direita, do ponto de vista do jogador).
 * - 3 cores: três regiões em volta do centro, numa posição sorteada (mistura mais livre).
 * - 4 ou 5 cores: várias manchas em posições aleatórias; toda cor aparece pelo menos uma vez.
 *
 * [semente] fixa o sorteio, para o bloco de cada jogador ser sempre igual.
 */
object DistribuicaoCores {
    const val MAX_SEMENTES = 16

    fun sementes(n: Int, semente: Int): List<SementeCor> {
        val r = Random(semente)
        return when {
            n <= 1 -> listOf(SementeCor(0.5f, 0.5f, 0))
            n == 2 -> listOf(SementeCor(0.25f, 0.5f, 0), SementeCor(0.75f, 0.5f, 1))
            n == 3 -> {
                val giro = r.nextFloat() * 2 * PI.toFloat()
                List(3) { k ->
                    val a = giro + k * 2 * PI.toFloat() / 3 + (r.nextFloat() - 0.5f) * 0.5f
                    val raio = 0.28f + r.nextFloat() * 0.12f
                    SementeCor(0.5f + cos(a) * raio, 0.5f + sin(a) * raio, k)
                }
            }
            else -> {
                // Grade 4x3 com cada ponto mexido dentro da sua célula: aleatório, mas sem amontoar.
                val pontos = buildList {
                    for (gy in 0 until 3) for (gx in 0 until 4) add((gx + 0.15f + r.nextFloat() * 0.7f) / 4f to (gy + 0.15f + r.nextFloat() * 0.7f) / 3f)
                }.shuffled(r)
                // Cores: todas uma vez, e o resto sorteado.
                val cores = (List(n) { it } + List(pontos.size - n) { r.nextInt(n) }).shuffled(r)
                pontos.mapIndexed { k, (x, y) -> SementeCor(x, y, cores[k]) }
            }
        }
    }
}
