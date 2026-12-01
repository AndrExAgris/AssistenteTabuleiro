package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable

enum class TipoVotacao(val nome: String) { Pessoa("Votar em uma pessoa"), SimNao("Sim ou não"), Opcoes("Opções personalizadas") }

/**
 * Votação anônima: o celular passa de mão em mão. [votos] guarda, para cada participante na ordem,
 * o índice da opção escolhida (ou null se ainda não votou).
 */
@Serializable
data class Votacao(
    val participantes: List<String> = emptyList(),
    val tipo: TipoVotacao = TipoVotacao.Pessoa,
    val votarEmSi: Boolean = false,
    val opcoesPersonalizadas: List<String> = listOf("Opção 1", "Opção 2"),
    val mostrarQuem: Boolean = false,
    val votos: List<Int?> = emptyList(),
    /** Em uma nova rodada de desempate, só estas opções valem (índices das opções originais). */
    val restritoA: List<Int>? = null,
    val iniciada: Boolean = false,
) {
    /** As opções da votação (nomes). */
    fun opcoes(): List<String> = when (tipo) {
        TipoVotacao.Pessoa -> participantes
        TipoVotacao.SimNao -> listOf("Sim", "Não")
        TipoVotacao.Opcoes -> opcoesPersonalizadas
    }

    /** Opções que o participante [quem] pode escolher (índices). */
    fun opcoesPara(quem: Int): List<Int> {
        val base = restritoA ?: opcoes().indices.toList()
        return if (tipo == TipoVotacao.Pessoa && !votarEmSi) base.filter { it != quem } else base
    }

    val vezDe: Int? get() = votos.indexOfFirst { it == null }.takeIf { it >= 0 }
    val terminou get() = iniciada && votos.isNotEmpty() && votos.all { it != null }

    fun iniciar() = copy(votos = List(participantes.size) { null }, iniciada = true, restritoA = null)
    fun votar(quem: Int, opcao: Int) = if (opcao in opcoesPara(quem)) copy(votos = votos.mapIndexed { i, v -> if (i == quem) opcao else v }) else this

    /** Contagem por opção (índice → votos), só das opções válidas, das mais votadas para as menos. */
    fun contagem(): List<Pair<Int, Int>> {
        val validas = restritoA ?: opcoes().indices.toList()
        return validas.map { o -> o to votos.count { it == o } }.sortedByDescending { it.second }
    }

    fun empatados(): List<Int> {
        val c = contagem()
        val max = c.firstOrNull()?.second ?: return emptyList()
        if (max == 0) return emptyList()
        return c.filter { it.second == max }.map { it.first }
    }

    /** Nova votação só entre os empatados. */
    fun desempatar() = copy(votos = List(participantes.size) { null }, restritoA = empatados())
    fun encerrar() = copy(votos = emptyList(), iniciada = false, restritoA = null)
}
