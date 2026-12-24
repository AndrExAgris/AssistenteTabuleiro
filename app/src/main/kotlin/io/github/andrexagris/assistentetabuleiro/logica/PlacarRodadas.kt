package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable

/**
 * Placar por rodadas (canastra, buraco, pife, cacheta…): uma coluna por jogador ou dupla e uma linha por rodada.
 * Modo vidas: cada um começa com N vidas, perde o que for lançado na rodada e é eliminado ao zerar.
 */
@Serializable
data class PlacarRodadas(
    val participantes: List<String> = emptyList(),
    val rodadas: List<List<Int>> = emptyList(),
    /** Meta de pontos opcional: a partida acaba quando alguém chega nela. */
    val meta: Int? = null,
    /** Vence quem tem mais pontos (false: quem tem menos, como no pife em algumas mesas). */
    val venceMaior: Boolean = true,
    /** Modo vidas: as rodadas lançam vidas perdidas. null = modo pontos. */
    val vidas: Int? = null,
    val anteriores: List<List<List<Int>>> = emptyList(),
) {
    val n get() = participantes.size

    fun totais(): List<Int> = List(n) { j -> rodadas.sumOf { it.getOrElse(j) { 0 } } }

    /** No modo vidas: quantas vidas restam a cada um. */
    fun vidasRestantes(): List<Int>? = vidas?.let { v -> totais().map { maxOf(0, v - it) } }

    fun eliminados(): Set<Int> = vidasRestantes()?.withIndex()?.filter { it.value <= 0 }?.map { it.index }?.toSet() ?: emptySet()

    /** Quem está na frente agora (empatados juntos). No modo vidas, quem tem mais vidas. */
    fun lideres(): Set<Int> {
        if (n == 0 || rodadas.isEmpty()) return emptySet()
        val v = vidasRestantes()
        if (v != null) { val m = v.max(); return v.indices.filter { v[it] == m }.toSet() }
        val t = totais()
        val alvo = if (venceMaior) t.max() else t.min()
        return t.indices.filter { t[it] == alvo }.toSet()
    }

    /**
     * Partida terminada? Com meta: alguém chegou nela (vence quem tem mais/menos, conforme a regra).
     * No modo vidas: sobrou só um com vidas.
     */
    fun vencedores(): Set<Int>? {
        if (n == 0 || rodadas.isEmpty()) return null
        val v = vidasRestantes()
        if (v != null) {
            val vivos = v.indices.filter { v[it] > 0 }
            return when { vivos.size == 1 -> vivos.toSet(); vivos.isEmpty() -> v.indices.toSet(); else -> null }
        }
        val m = meta ?: return null
        val t = totais()
        if (t.none { it >= m }) return null
        return lideres()
    }

    fun lancar(rodada: List<Int>) = copy(rodadas = rodadas + listOf(List(n) { rodada.getOrElse(it) { 0 } }), anteriores = guardar())
    fun editar(k: Int, rodada: List<Int>) =
        if (k !in rodadas.indices) this else copy(rodadas = rodadas.mapIndexed { i, r -> if (i == k) List(n) { rodada.getOrElse(it) { 0 } } else r }, anteriores = guardar())
    fun apagar(k: Int) = if (k !in rodadas.indices) this else copy(rodadas = rodadas.filterIndexed { i, _ -> i != k }, anteriores = guardar())
    fun desfazer() = anteriores.lastOrNull()?.let { copy(rodadas = it, anteriores = anteriores.dropLast(1)) } ?: this

    /** Rodadas apagadas, mesmos jogadores e regras. O Desfazer ainda traz a partida de volta. */
    fun novaPartida() = if (rodadas.isEmpty()) this else copy(rodadas = emptyList(), anteriores = guardar())

    /** Troca os participantes no meio do jogo: quem continua leva os seus pontos, quem entra começa com 0. */
    fun comParticipantes(novos: List<String>): PlacarRodadas {
        if (novos == participantes) return this
        // Dois participantes podem ter o mesmo nome: cada lugar antigo só vale uma vez, senão os pontos dobrariam.
        val livres = participantes.indices.toMutableList()
        val origem = novos.map { nome -> livres.firstOrNull { participantes[it] == nome }?.also { livres.remove(it) } ?: -1 }
        fun remontar(r: List<Int>) = origem.map { k -> r.getOrElse(k) { 0 } }
        return copy(participantes = novos, rodadas = rodadas.map(::remontar), anteriores = emptyList())
    }

    private fun guardar() = (anteriores + listOf(rodadas)).takeLast(50)
}
