package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable

/** As sete maravilhas do 7 Wonders base. */
enum class Maravilha(val nome: String) {
    Alexandria("Alexandria"), Babilonia("Babilônia"), Efeso("Éfeso"), Gize("Gizé"),
    Halicarnasso("Halicarnasso"), Olimpia("Olímpia"), Rodes("Rodes"),
}

enum class Lado { A, B }

/** Categorias da tabela de fim de jogo, na ordem das colunas. */
enum class Categoria(val nome: String) {
    Militar("Militar"), Moedas("Moedas"), Maravilha("Maravilha"), Civis("Civis"),
    Comercio("Comércio"), Guildas("Guildas"), Ciencia("Ciência"),
}

/** O que o jogador digita no fim do jogo. Campos vazios contam como 0. */
@Serializable
data class FichaSeteWonders(
    val militar: Int = 0,
    val moedas: Int = 0,
    val maravilha: Int = 0,
    val civis: Int = 0,
    val comercio: Int = 0,
    val guildas: Int = 0,
    val tabuas: Int = 0,
    val compassos: Int = 0,
    val engrenagens: Int = 0,
    val curingas: Int = 0,
)

@Serializable
data class JogadorSeteWonders(
    val nome: String,
    val maravilha: Maravilha? = null,
    val lado: Lado? = null,
    val ficha: FichaSeteWonders = FichaSeteWonders(),
)

/** Ciência já resolvida: quantos de cada símbolo ficaram depois de distribuir os curingas, e os pontos. */
data class Ciencia(val t: Int, val c: Int, val e: Int, val pontos: Int) {
    /** "3² + 2² + 1² + 7 × 1 = 21" */
    fun explicacao(): String = "$t² + $c² + $e² + 7 × ${minOf(t, c, e)} = $pontos"
}

data class Pontuacao(
    val pontos: Map<Categoria, Int>,
    val ciencia: Ciencia,
) {
    val total get() = pontos.values.sum()
    operator fun get(c: Categoria) = pontos.getValue(c)
}

/** Resultado de um jogador no ranking. [vencedor] vale para todos os empatados quando a vitória é dividida. */
data class Colocacao(val indice: Int, val pontuacao: Pontuacao, val moedas: Int, val posicao: Int, val vencedor: Boolean)

object SeteWonders {
    /** Pontos de ciência: T² + C² + E² + 7 × min(T, C, E). */
    fun pontosCiencia(t: Int, c: Int, e: Int): Int = t * t + c * c + e * e + 7 * minOf(t, c, e)

    /**
     * Distribui os curingas testando todas as combinações e fica com a de maior pontuação.
     * Em empate de pontos, fica a primeira encontrada (tábuas, depois compassos, depois engrenagens).
     */
    fun ciencia(t: Int, c: Int, e: Int, curingas: Int): Ciencia {
        val t0 = maxOf(0, t); val c0 = maxOf(0, c); val e0 = maxOf(0, e); val k = maxOf(0, curingas)
        var melhor: Ciencia? = null
        for (a in 0..k) for (b in 0..(k - a)) {
            val d = k - a - b
            val p = pontosCiencia(t0 + a, c0 + b, e0 + d)
            if (melhor == null || p > melhor.pontos) melhor = Ciencia(t0 + a, c0 + b, e0 + d, p)
        }
        return melhor!!
    }

    /** 1 ponto a cada 3 moedas, arredondando para baixo. */
    fun pontosMoedas(moedas: Int): Int = if (moedas <= 0) 0 else moedas / 3

    fun pontuar(f: FichaSeteWonders): Pontuacao {
        val ci = ciencia(f.tabuas, f.compassos, f.engrenagens, f.curingas)
        return Pontuacao(
            mapOf(
                Categoria.Militar to f.militar,
                Categoria.Moedas to pontosMoedas(f.moedas),
                Categoria.Maravilha to f.maravilha,
                Categoria.Civis to f.civis,
                Categoria.Comercio to f.comercio,
                Categoria.Guildas to f.guildas,
                Categoria.Ciencia to ci.pontos,
            ),
            ci,
        )
    }

    /** Como cada número foi calculado (a bolinha de explicação da tela de resultado). */
    fun explicacao(cat: Categoria, f: FichaSeteWonders): String = when (cat) {
        Categoria.Moedas -> "${f.moedas} moedas ÷ 3, arredondando para baixo = ${pontosMoedas(f.moedas)}"
        Categoria.Ciencia -> {
            val ci = ciencia(f.tabuas, f.compassos, f.engrenagens, f.curingas)
            val base = "Ciência: ${ci.explicacao()}"
            if (f.curingas > 0) "$base (${f.tabuas} tábuas, ${f.compassos} compassos, ${f.engrenagens} engrenagens e ${f.curingas} curinga${if (f.curingas > 1) "s" else ""}, " +
                "usados como ${descreverCuringas(f, ci)})" else base
        }
        Categoria.Militar -> "Soma das fichas militares: ${f.militar}"
        else -> "${cat.nome}: valor digitado (${pontuar(f)[cat]})"
    }

    private fun descreverCuringas(f: FichaSeteWonders, ci: Ciencia): String {
        val partes = listOf(
            "tábua" to (ci.t - maxOf(0, f.tabuas)), "compasso" to (ci.c - maxOf(0, f.compassos)), "engrenagem" to (ci.e - maxOf(0, f.engrenagens)),
        ).filter { it.second > 0 }.map { (n, q) -> "$q ${if (q > 1) plural(n) else n}" }
        return partes.joinToString(" e ")
    }

    private fun plural(n: String) = when (n) { "engrenagem" -> "engrenagens"; else -> n + "s" }

    /**
     * Ranking. Ordena pelo total; empate no total, vence quem tem mais moedas; se as moedas também empatarem,
     * a posição é dividida (e a vitória também, se for o primeiro lugar).
     */
    fun ranking(fichas: List<FichaSeteWonders>): List<Colocacao> {
        val pts = fichas.map { pontuar(it) }
        val ordem = fichas.indices.sortedWith(compareByDescending<Int> { pts[it].total }.thenByDescending { fichas[it].moedas })
        val resultado = mutableListOf<Colocacao>()
        var posicao = 0
        ordem.forEachIndexed { k, i ->
            val anterior = ordem.getOrNull(k - 1)
            val empatado = anterior != null && pts[anterior].total == pts[i].total && fichas[anterior].moedas == fichas[i].moedas
            if (!empatado) posicao = k + 1
            resultado += Colocacao(i, pts[i], fichas[i].moedas, posicao, vencedor = posicao == 1)
        }
        return resultado
    }

    /** Quem ganhou cada categoria (todos os empatados no maior valor). Categoria sem nenhum ponto não tem vencedor. */
    fun vencedoresPorCategoria(fichas: List<FichaSeteWonders>): Map<Categoria, Set<Int>> {
        val pts = fichas.map { pontuar(it) }
        return Categoria.entries.associateWith { cat ->
            val max = pts.maxOfOrNull { it[cat] } ?: return@associateWith emptySet()
            if (pts.all { it[cat] == max } && max == 0) emptySet() else pts.indices.filter { pts[it][cat] == max }.toSet()
        }
    }

    /**
     * Sorteia maravilhas para quem ainda não tem, sem repetir as já usadas. [ladoFixo] null sorteia o lado também.
     * Quem já tinha maravilha mantém (inclusive o lado, se já tinha).
     */
    fun sortearMaravilhas(jogadores: List<JogadorSeteWonders>, ladoFixo: Lado?, aleatorio: kotlin.random.Random): List<JogadorSeteWonders> {
        val livres = (Maravilha.entries - jogadores.mapNotNull { it.maravilha }.toSet()).shuffled(aleatorio).toMutableList()
        return jogadores.map { j ->
            if (j.maravilha != null) j.copy(lado = j.lado ?: ladoFixo ?: Lado.entries.random(aleatorio))
            else if (livres.isEmpty()) j
            else j.copy(maravilha = livres.removeAt(0), lado = ladoFixo ?: Lado.entries.random(aleatorio))
        }
    }
}
