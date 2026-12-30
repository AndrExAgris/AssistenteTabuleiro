package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable

/** Expansões do 7 Wonders. Cada uma só acrescenta as suas maravilhas e linhas da folha de pontos (manuais da Repos Production). */
enum class ExpansaoSW(val nome: String) { Leaders("Leaders"), Cities("Cities"), Armada("Armada"), Edifice("Edifice") }

/** As maravilhas: as sete do jogo base e as que vêm em cada expansão. */
enum class Maravilha(val nome: String, val expansao: ExpansaoSW? = null) {
    Alexandria("Alexandria"), Babilonia("Babilônia"), Efeso("Éfeso"), Gize("Gizé"),
    Halicarnasso("Halicarnasso"), Olimpia("Olímpia"), Rodes("Rodes"),
    Roma("Roma", ExpansaoSW.Leaders), AbuSimbel("Abu Simbel", ExpansaoSW.Leaders),
    Bizancio("Bizâncio", ExpansaoSW.Cities), Petra("Petra", ExpansaoSW.Cities),
    Siracusa("Siracusa", ExpansaoSW.Armada),
    Ur("Ur", ExpansaoSW.Edifice), Cartago("Cartago", ExpansaoSW.Edifice);

    companion object {
        /** As que podem sair numa partida com as [expansoes]. */
        fun da(expansoes: Set<ExpansaoSW>) = entries.filter { it.expansao == null || it.expansao in expansoes }
    }
}

enum class Lado { A, B }

/** Categorias da tabela de fim de jogo, na ordem das colunas: as do jogo base e as linhas de cada expansão. */
enum class Categoria(val nome: String, val expansao: ExpansaoSW? = null) {
    Militar("Militar"), Moedas("Moedas"), Maravilha("Maravilha"), Civis("Civis"),
    Comercio("Comércio"), Guildas("Guildas"), Ciencia("Ciência"),
    Lideres("Líderes", ExpansaoSW.Leaders), Cidades("Cartas pretas", ExpansaoSW.Cities),
    Naval("Conflitos navais", ExpansaoSW.Armada), Ilhas("Ilhas", ExpansaoSW.Armada),
    Edificio("Edifícios", ExpansaoSW.Edifice);

    companion object {
        fun da(expansoes: Set<ExpansaoSW>) = entries.filter { it.expansao == null || it.expansao in expansoes }
    }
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
    // Leaders
    val lideres: Int = 0,
    // Cities: as cartas pretas e as dívidas (pontos que saem, contados na linha das moedas, como na folha oficial)
    val cidades: Int = 0,
    val dividas: Int = 0,
    // Armada: a frota azul conta na linha das cartas azuis, como na folha oficial
    val naval: Int = 0,
    val ilhas: Int = 0,
    val frotaAzul: Int = 0,
    // Edifice: peças de participação menos as dívidas (pode ser negativo)
    val edificio: Int = 0,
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

    /** Pontos da ficha. O que foi digitado de uma expansão desligada fica guardado, mas não conta. */
    fun pontuar(f: FichaSeteWonders, expansoes: Set<ExpansaoSW> = emptySet()): Pontuacao {
        val ci = ciencia(f.tabuas, f.compassos, f.engrenagens, f.curingas)
        return Pontuacao(
            Categoria.da(expansoes).associateWith { cat ->
                when (cat) {
                    Categoria.Militar -> f.militar
                    Categoria.Moedas -> pontosMoedas(f.moedas) - dividas(f, expansoes)
                    Categoria.Maravilha -> f.maravilha
                    Categoria.Civis -> f.civis + frotaAzul(f, expansoes)
                    Categoria.Comercio -> f.comercio
                    Categoria.Guildas -> f.guildas
                    Categoria.Ciencia -> ci.pontos
                    Categoria.Lideres -> f.lideres
                    Categoria.Cidades -> f.cidades
                    Categoria.Naval -> f.naval
                    Categoria.Ilhas -> f.ilhas
                    Categoria.Edificio -> f.edificio
                }
            },
            ci,
        )
    }

    private fun dividas(f: FichaSeteWonders, ex: Set<ExpansaoSW>) = if (ExpansaoSW.Cities in ex) f.dividas else 0
    private fun frotaAzul(f: FichaSeteWonders, ex: Set<ExpansaoSW>) = if (ExpansaoSW.Armada in ex) f.frotaAzul else 0

    /** Como cada número foi calculado (a bolinha de explicação da tela de resultado). */
    fun explicacao(cat: Categoria, f: FichaSeteWonders, expansoes: Set<ExpansaoSW> = emptySet()): String = when (cat) {
        Categoria.Moedas -> "${f.moedas} moedas ÷ 3, arredondando para baixo = ${pontosMoedas(f.moedas)}" +
            dividas(f, expansoes).let { d -> if (d != 0) "; menos $d de dívidas = ${pontosMoedas(f.moedas) - d}".replace("= -", "= −") else "" }
        Categoria.Civis -> frotaAzul(f, expansoes).let { a -> if (a != 0) "Cartas azuis: ${f.civis}, mais $a da frota azul = ${f.civis + a}" else "Civis: valor digitado (${f.civis})" }
        Categoria.Ciencia -> {
            val ci = ciencia(f.tabuas, f.compassos, f.engrenagens, f.curingas)
            val base = "Ciência: ${ci.explicacao()}"
            if (f.curingas > 0) "$base (${f.tabuas} tábuas, ${f.compassos} compassos, ${f.engrenagens} engrenagens e ${f.curingas} ${if (f.curingas > 1) "coringas" else "coringa"}, " +
                "usados como ${descreverCuringas(f, ci)})" else base
        }
        Categoria.Militar -> "Soma das fichas militares: ${f.militar}"
        else -> "${cat.nome}: valor digitado (${pontuar(f, setOfNotNull(cat.expansao))[cat]})"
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
    fun ranking(fichas: List<FichaSeteWonders>, expansoes: Set<ExpansaoSW> = emptySet()): List<Colocacao> {
        val pts = fichas.map { pontuar(it, expansoes) }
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
    fun vencedoresPorCategoria(fichas: List<FichaSeteWonders>, expansoes: Set<ExpansaoSW> = emptySet()): Map<Categoria, Set<Int>> {
        val pts = fichas.map { pontuar(it, expansoes) }
        return Categoria.da(expansoes).associateWith { cat ->
            val max = pts.maxOfOrNull { it[cat] } ?: return@associateWith emptySet()
            if (pts.all { it[cat] == max } && max == 0) emptySet() else pts.indices.filter { pts[it][cat] == max }.toSet()
        }
    }

    /**
     * Sorteia maravilhas para quem ainda não tem, sem repetir as já usadas. [ladoFixo] null sorteia o lado também.
     * Quem já tinha maravilha mantém (inclusive o lado, se já tinha).
     */
    fun sortearMaravilhas(jogadores: List<JogadorSeteWonders>, ladoFixo: Lado?, aleatorio: kotlin.random.Random, expansoes: Set<ExpansaoSW> = emptySet()): List<JogadorSeteWonders> {
        val livres = (Maravilha.da(expansoes) - jogadores.mapNotNull { it.maravilha }.toSet()).shuffled(aleatorio).toMutableList()
        return jogadores.map { j ->
            if (j.maravilha != null) j.copy(lado = j.lado ?: ladoFixo ?: Lado.entries.random(aleatorio))
            else if (livres.isEmpty()) j
            else j.copy(maravilha = livres.removeAt(0), lado = ladoFixo ?: Lado.entries.random(aleatorio))
        }
    }
}
