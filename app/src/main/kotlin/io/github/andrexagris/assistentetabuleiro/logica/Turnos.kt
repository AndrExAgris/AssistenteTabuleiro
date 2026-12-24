package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable

/**
 * Contador de turno e rodada. A vez passa para o próximo jogador ativo no sentido atual; quando volta ao
 * primeiro jogador (o que abriu a rodada), a rodada sobe 1. Dá para inverter o sentido e pular (eliminar) jogadores.
 */
@Serializable
data class Turnos(
    val n: Int = 0,
    val vez: Int = 0,
    val rodada: Int = 1,
    val sentido: Int = 1,
    val pulados: Set<Int> = emptySet(),
    /** Quem abriu a rodada: quando a vez chega de novo nele, a rodada sobe. */
    val primeiro: Int = 0,
    val anteriores: List<TurnoSalvo> = emptyList(),
) {
    val ativos get() = (0 until n).filter { it !in pulados }

    fun proximo(): Turnos {
        if (ativos.isEmpty()) return this
        val prox = seguinte(vez, sentido)
        val subiu = prox == primeiroAtivo()
        return guardar().copy(vez = prox, rodada = if (subiu) rodada + 1 else rodada)
    }

    private fun primeiroAtivo(): Int = if (primeiro in pulados) seguinte(primeiro, sentido) else primeiro

    private fun seguinte(de: Int, s: Int): Int {
        var k = de
        repeat(n) {
            k = ((k + s) % n + n) % n
            if (k !in pulados) return k
        }
        return de
    }

    /** Inverter o sentido: quem joga agora passa a ser quem abre a rodada no novo sentido. */
    fun inverter() = guardar().copy(sentido = -sentido, primeiro = vez)

    fun alternarPulo(j: Int): Turnos {
        if (j !in 0 until n) return this
        val novos = if (j in pulados) pulados - j else pulados + j
        if (novos.size >= n) return this
        val base = guardar().copy(pulados = novos)
        return if (base.vez in novos) base.copy(vez = base.seguinte(base.vez, sentido)) else base
    }

    fun desfazer(): Turnos = anteriores.lastOrNull()?.let { copy(vez = it.vez, rodada = it.rodada, sentido = it.sentido, pulados = it.pulados, primeiro = it.primeiro, anteriores = anteriores.dropLast(1)) } ?: this

    /** Volta à rodada 1 com [quem] abrindo, todos dentro e no sentido horário. Dá para desfazer. */
    fun recomecar(quem: Int = 0) = guardar().copy(vez = quem, primeiro = quem, rodada = 1, sentido = 1, pulados = emptySet())

    /** Lugares de quem saiu da lista: ficam de fora para sempre (sem entrar no desfazer), e a vez pula quem saiu. */
    fun semLugares(lugares: Set<Int>): Turnos {
        val novos = pulados + lugares.filter { it in 0 until n }
        if (novos.size >= n || novos == pulados) return this
        val base = copy(pulados = novos, anteriores = anteriores.map { it.copy(pulados = it.pulados + lugares) })
        return if (vez in novos) base.copy(vez = base.seguinte(vez, sentido)) else base
    }

    /** Modo só rodada: tocar sobe a rodada. */
    fun proximaRodada() = guardar().copy(rodada = rodada + 1)

    private fun guardar() = copy(anteriores = (anteriores + TurnoSalvo(vez, rodada, sentido, pulados, primeiro)).takeLast(100))
}

@Serializable
data class TurnoSalvo(val vez: Int, val rodada: Int, val sentido: Int, val pulados: Set<Int>, val primeiro: Int)
