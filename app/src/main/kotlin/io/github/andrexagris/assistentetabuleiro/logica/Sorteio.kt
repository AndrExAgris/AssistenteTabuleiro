package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Sorteio de números inteiros num intervalo, com ou sem repetição.
 * Sem repetição, os já sorteados saem do monte até ele esvaziar: de 1 a 4, se saiu 3, o próximo só pode
 * ser 1, 2 ou 4. Guarda só os já sorteados, então funciona com intervalos enormes.
 */
@Serializable
data class SorteioNumeros(
    val min: Int = 1,
    val max: Int = 10,
    val semRepeticao: Boolean = false,
    val sorteados: List<Int> = emptyList(),
) {
    val tamanho: Long get() = if (max < min) 0 else max.toLong() - min.toLong() + 1
    val restantes: Long get() = if (semRepeticao) tamanho - sorteados.toSet().size else tamanho
    val esgotado get() = semRepeticao && restantes <= 0

    /**
     * Sorteia [quantos] números. Sem repetição, nunca repete nem dentro do mesmo sorteio nem com os anteriores,
     * e para quando o monte acaba (devolve menos números). Com repetição, cada número é independente.
     */
    fun sortear(quantos: Int, aleatorio: Random): Pair<List<Int>, SorteioNumeros> {
        if (tamanho <= 0) return emptyList<Int>() to this
        if (!semRepeticao) {
            val r = List(maxOf(0, quantos)) { (min.toLong() + aleatorio.nextLong(tamanho)).toInt() }
            return r to copy(sorteados = (sorteados + r).takeLast(LIMITE))
        }
        val usados = sorteados.toMutableSet()
        val novos = mutableListOf<Int>()
        repeat(maxOf(0, quantos)) {
            val livres = tamanho - usados.size
            if (livres <= 0) return@repeat
            val n = kEsimoLivre(aleatorio.nextLong(livres), usados)
            usados += n; novos += n
        }
        return novos to copy(sorteados = sorteados + novos)
    }

    /** O k-ésimo número (a partir de 0) do intervalo que ainda não saiu. */
    private fun kEsimoLivre(k: Long, usados: Set<Int>): Int {
        var alvo = min.toLong() + k
        // Cada usado menor ou igual ao alvo empurra o alvo uma casa para a frente.
        for (u in usados.filter { it in min..max }.sorted()) {
            if (u <= alvo) alvo++ else break
        }
        return alvo.toInt()
    }

    /** Devolve todos ao monte (reembaralhar). */
    fun reiniciar() = copy(sorteados = emptyList())

    companion object { const val LIMITE = 200 }
}

/**
 * Monte de itens genérico (letras, cartas, itens de lista, países), com ou sem repetição.
 * [saidos] são os índices já tirados quando é sem repetição.
 */
@Serializable
data class Monte(val total: Int, val semRepeticao: Boolean = false, val saidos: List<Int> = emptyList()) {
    val restantes get() = if (semRepeticao) total - saidos.toSet().size else total
    val esgotado get() = semRepeticao && restantes <= 0

    fun tirar(quantos: Int, aleatorio: Random): Pair<List<Int>, Monte> {
        if (total <= 0) return emptyList<Int>() to this
        if (!semRepeticao) {
            val r = List(maxOf(0, quantos)) { aleatorio.nextInt(total) }
            return r to this
        }
        val livres = ((0 until total).toSet() - saidos.toSet()).shuffled(aleatorio)
        val r = livres.take(maxOf(0, quantos))
        return r to copy(saidos = saidos + r)
    }

    fun reembaralhar() = copy(saidos = emptyList())
}

/** Divide uma lista em [n] times o mais equilibrados possível, em ordem aleatória. */
fun <T> dividirEmTimes(itens: List<T>, n: Int, aleatorio: Random): List<List<T>> {
    val q = n.coerceIn(1, maxOf(1, itens.size))
    val embaralhados = itens.shuffled(aleatorio)
    return List(q) { t -> embaralhados.filterIndexed { i, _ -> i % q == t } }
}

/** Histórico curto: os mais novos primeiro, no máximo [limite]. */
fun <T> List<T>.comNovo(item: T, limite: Int = 20): List<T> = (listOf(item) + this).take(limite)
