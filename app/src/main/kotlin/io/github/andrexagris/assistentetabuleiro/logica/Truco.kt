package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable

/** Valores dos botões do placar: rodada normal, truco, seis, nove e doze. */
enum class ApostaTruco(val nome: String, val pontos: Int) {
    Normal("+1", 1), Truco("Truco", 3), Seis("Seis", 6), Nove("Nove", 9), Doze("Doze", 12),
}

/**
 * Placar de truco: duas duplas, cada partida vai até 12 e a disputa é melhor de 3.
 * Quem dá as cartas avança a cada mão, pelos quatro lugares da mesa (dupla 1, dupla 2, dupla 1, dupla 2).
 * Cada mão guarda o estado anterior para desfazer.
 */
@Serializable
data class PlacarTruco(
    val nomes: List<String> = listOf("Nós", "Eles"),
    /** Os quatro lugares na ordem da mesa: 0 e 2 são da primeira dupla, 1 e 3 da segunda. */
    val lugares: List<String> = listOf("Jogador 1", "Jogador 2", "Jogador 3", "Jogador 4"),
    val pontos: List<Int> = listOf(0, 0),
    val partidas: List<Int> = listOf(0, 0),
    val quemDa: Int = 0,
    /** Dupla que venceu a melhor de 3 (até alguém tocar em "nova melhor de 3"). */
    val campeao: Int? = null,
    /** Última partida terminada: a dupla que fez 12 (para o aviso). */
    val ultimaPartida: Int? = null,
    val anteriores: List<PlacarTrucoSemHistorico> = emptyList(),
) {
    val dupla get() = quemDa % 2

    /** Marca pontos para a dupla [d]. Chegar a 12 fecha a partida; duas partidas fecham a melhor de 3. */
    fun marcar(d: Int, pontosMao: Int): PlacarTruco {
        if (campeao != null) return this
        val novos = pontos.mapIndexed { k, v -> if (k == d) v + pontosMao else v }
        val base = salvarHistorico().copy(quemDa = (quemDa + 1) % 4, ultimaPartida = null)
        return if (novos[d] >= META) {
            val p = partidas.mapIndexed { k, v -> if (k == d) v + 1 else v }
            base.copy(pontos = listOf(0, 0), partidas = p, ultimaPartida = d, campeao = if (p[d] >= PARTIDAS_PARA_VENCER) d else null)
        } else base.copy(pontos = novos)
    }

    fun marcar(d: Int, aposta: ApostaTruco) = marcar(d, aposta.pontos)

    fun desfazer(): PlacarTruco {
        val ultimo = anteriores.lastOrNull() ?: return this
        return ultimo.restaurar(nomes, lugares, anteriores.dropLast(1))
    }

    /** Nova melhor de 3: zera pontos e partidas e mantém os nomes e quem dá as cartas. */
    fun novaDisputa() = PlacarTruco(nomes = nomes, lugares = lugares, quemDa = quemDa)

    private fun salvarHistorico() = copy(anteriores = (anteriores + PlacarTrucoSemHistorico(pontos, partidas, quemDa, campeao, ultimaPartida)).takeLast(LIMITE_HISTORICO))

    companion object {
        const val META = 12
        const val PARTIDAS_PARA_VENCER = 2
        const val LIMITE_HISTORICO = 100
    }
}

@Serializable
data class PlacarTrucoSemHistorico(val pontos: List<Int>, val partidas: List<Int>, val quemDa: Int, val campeao: Int?, val ultimaPartida: Int?) {
    fun restaurar(nomes: List<String>, lugares: List<String>, anteriores: List<PlacarTrucoSemHistorico>) =
        PlacarTruco(nomes, lugares, pontos, partidas, quemDa, campeao, ultimaPartida, anteriores)
}
