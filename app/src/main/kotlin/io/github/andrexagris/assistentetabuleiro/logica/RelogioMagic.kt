package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable

/**
 * Relógio da partida de Magic. Guarda só o que já passou e a hora em que voltou a correr ([desde]): nada roda nem grava
 * a cada segundo, e com os dois tempos desligados ele nem é criado.
 */
@Serializable
data class RelogioMagic(
    val partidaMs: Long = 0,
    val turnoMs: Long = 0,
    /** Hora em que começou a correr; null = parado. */
    val desde: Long? = null,
    /** Hora em que a tela saiu de vista, para uma ausência longa não contar como jogo. */
    val saiu: Long? = null,
) {
    val correndo get() = desde != null
    private fun passou(agora: Long) = desde?.let { maxOf(0, agora - it) } ?: 0
    fun partida(agora: Long) = partidaMs + passou(agora)
    fun turno(agora: Long) = turnoMs + passou(agora)

    fun pausar(agora: Long) = RelogioMagic(partida(agora), turno(agora))
    fun retomar(agora: Long) = if (correndo) this else copy(desde = agora, saiu = null)
    fun novoTurno(agora: Long) = RelogioMagic(partida(agora), 0, desde = agora)

    fun sair(agora: Long) = if (correndo && saiu == null) copy(saiu = agora) else this

    /** De volta à tela: até [AUSENCIA_MS] (uma consulta à calculadora, a tela que apagou) o tempo contou; mais que isso, não. */
    fun voltar(agora: Long): RelogioMagic {
        val s = saiu ?: return this
        return if (agora - s in 0..AUSENCIA_MS) copy(saiu = null) else pausar(s).retomar(agora)
    }

    companion object {
        const val AUSENCIA_MS = 30 * 60_000L
        fun novo(agora: Long) = RelogioMagic(desde = agora)
    }
}
