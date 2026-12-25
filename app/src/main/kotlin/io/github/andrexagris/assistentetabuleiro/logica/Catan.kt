package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.random.Random

/** Terrenos do tabuleiro e o recurso que cada um produz. */
enum class Terreno(val nome: String, val recurso: String?) {
    Floresta("Floresta", "Madeira"),
    Colina("Colina", "Tijolo"),
    Pasto("Pasto", "Lã"),
    Campo("Campo", "Trigo"),
    Montanha("Montanha", "Minério"),
    Deserto("Deserto", null),
}

/**
 * Versões do tabuleiro: o jogo base (3 e 4 jogadores) e a expansão para 5 e 6 jogadores. [linhas]: quantos
 * hexágonos há em cada linha, de cima para baixo.
 */
enum class VersaoCatan(val nome: String, val linhas: List<Int>, val terrenos: Map<Terreno, Int>, val numeros: List<Int>) {
    Base(
        "Jogo base (3 e 4 jogadores)", listOf(3, 4, 5, 4, 3),
        mapOf(Terreno.Floresta to 4, Terreno.Colina to 3, Terreno.Pasto to 4, Terreno.Campo to 4, Terreno.Montanha to 3, Terreno.Deserto to 1),
        listOf(2, 3, 3, 4, 4, 5, 5, 6, 6, 8, 8, 9, 9, 10, 10, 11, 11, 12),
    ),
    CincoSeis(
        "Expansão (5 e 6 jogadores)", listOf(3, 4, 5, 6, 5, 4, 3),
        mapOf(Terreno.Floresta to 6, Terreno.Colina to 5, Terreno.Pasto to 6, Terreno.Campo to 6, Terreno.Montanha to 5, Terreno.Deserto to 2),
        listOf(2, 2, 3, 3, 3, 4, 4, 4, 5, 5, 5, 6, 6, 6, 8, 8, 8, 9, 9, 9, 10, 10, 10, 11, 11, 11, 12, 12),
    ),
}

/**
 * Um hexágono na posição ([linha], [x]); [x] conta em meios hexágonos (coordenada "dobrada"): vizinhos na mesma
 * linha ficam a 2 de distância, e nas linhas de cima e de baixo, a 1.
 */
@Serializable
data class HexCatan(val linha: Int, val x: Int, val terreno: Terreno, val numero: Int? = null)

/** Lados de um hexágono de ponta para cima, em sentido horário a partir do nordeste. */
enum class LadoHex { NE, L, SE, SO, O, NO }

/** Porto: [recurso] null é o genérico (3 iguais por 1 qualquer); com recurso, 2 daquele por 1 qualquer. */
@Serializable
data class PortoCatan(val linha: Int, val x: Int, val lado: LadoHex, val recurso: Terreno?) {
    val troca get() = if (recurso == null) "3:1" else "2:1"
}

@Serializable
data class TabuleiroCatan(val versao: VersaoCatan, val hexagonos: List<HexCatan>, val portos: List<PortoCatan> = emptyList())

/**
 * Portos das regras oficiais (Catan Studio, 2020): 9 no jogo base (um 2:1 de cada recurso e quatro 3:1) e mais dois na
 * expansão de 5 e 6 jogadores (um 2:1 de lã e um 3:1). Os lugares são os da moldura montada, nas ilustrações do manual;
 * o que se embaralha são as peças de porto.
 */
object PortosCatan {
    /** (linha, coluna na linha, lado) de cada porto da moldura, em sentido horário. */
    private val lugaresBase = listOf(
        Triple(0, 0, LadoHex.NO), Triple(0, 1, LadoHex.NE), Triple(1, 3, LadoHex.NE), Triple(2, 4, LadoHex.L), Triple(3, 3, LadoHex.SE),
        Triple(4, 1, LadoHex.SE), Triple(4, 0, LadoHex.SO), Triple(3, 0, LadoHex.O), Triple(1, 0, LadoHex.O),
    )
    private val lugaresCincoSeis = listOf(
        Triple(0, 0, LadoHex.NO), Triple(0, 1, LadoHex.NE), Triple(1, 3, LadoHex.NE), Triple(3, 5, LadoHex.L), Triple(5, 3, LadoHex.L), Triple(6, 2, LadoHex.L),
        Triple(6, 1, LadoHex.SE), Triple(6, 0, LadoHex.SO), Triple(5, 0, LadoHex.O), Triple(4, 0, LadoHex.O), Triple(2, 0, LadoHex.O),
    )

    /** As peças de porto da caixa (null = 3:1). */
    fun pecas(v: VersaoCatan): List<Terreno?> {
        val base = Terreno.entries.filter { it.recurso != null } + List(4) { null }
        return if (v == VersaoCatan.Base) base else base + listOf(Terreno.Pasto, null)
    }

    fun sortear(v: VersaoCatan, aleatorio: Random = Random.Default): List<PortoCatan> {
        val maior = v.linhas.max()
        val pecas = pecas(v).shuffled(aleatorio)
        return (if (v == VersaoCatan.Base) lugaresBase else lugaresCincoSeis).mapIndexed { i, (l, c, lado) -> PortoCatan(l, maior - v.linhas[l] + 2 * c, lado, pecas[i]) }
    }

    /** O hexágono do outro lado do [p]: sempre mar. */
    fun vizinho(p: PortoCatan): Pair<Int, Int> = when (p.lado) {
        LadoHex.NE -> p.linha - 1 to p.x + 1
        LadoHex.L -> p.linha to p.x + 2
        LadoHex.SE -> p.linha + 1 to p.x + 1
        LadoHex.SO -> p.linha + 1 to p.x - 1
        LadoHex.O -> p.linha to p.x - 2
        LadoHex.NO -> p.linha - 1 to p.x - 1
    }
}

object Catan {
    /** Posições (linha, x) do tabuleiro, linha por linha, da esquerda para a direita. */
    fun posicoes(v: VersaoCatan): List<Pair<Int, Int>> {
        val maior = v.linhas.max()
        return v.linhas.flatMapIndexed { l, n -> (0 until n).map { c -> l to (maior - n + 2 * c) } }
    }

    fun vizinhos(a: Pair<Int, Int>, b: Pair<Int, Int>): Boolean {
        val dl = abs(a.first - b.first); val dx = abs(a.second - b.second)
        return (dl == 0 && dx == 2) || (dl == 1 && dx == 1)
    }

    /**
     * Os vértices (onde se constrói) como conjuntos das posições que se tocam nele, contando também posições fora
     * do tabuleiro (o mar), para cada vértice aparecer uma vez só.
     */
    fun vertices(v: VersaoCatan): List<Set<Pair<Int, Int>>> {
        val dentro = posicoes(v).toSet()
        val todos = LinkedHashSet<Set<Pair<Int, Int>>>()
        for ((l, x) in dentro) {
            listOf(
                setOf(l to x, l - 1 to x - 1, l - 1 to x + 1), setOf(l to x, l - 1 to x + 1, l to x + 2),
                setOf(l to x, l to x + 2, l + 1 to x + 1), setOf(l to x, l + 1 to x + 1, l + 1 to x - 1),
                setOf(l to x, l + 1 to x - 1, l to x - 2), setOf(l to x, l to x - 2, l - 1 to x - 1),
            ).forEach { todos += it }
        }
        return todos.map { t -> t.filter { it in dentro }.toSet() }
    }

    /** As posições do meio: uma no jogo base; na expansão, as duas do meio da linha central (a de 6). */
    fun centro(v: VersaoCatan): List<Pair<Int, Int>> {
        val p = posicoes(v)
        val meio = v.linhas.size / 2
        val daLinha = p.filter { it.first == meio }
        return if (daLinha.size % 2 == 1) listOf(daLinha[daLinha.size / 2]) else listOf(daLinha[daLinha.size / 2 - 1], daLinha[daLinha.size / 2])
    }

    /** Pontinhos do número (a chance de sair em 2d6, em 36 avos): 6 e 8 valem 5; 2 e 12 valem 1. */
    fun pips(n: Int?): Int = if (n == null) 0 else 6 - abs(7 - n)

    /**
     * Gera um tabuleiro aleatório e equilibrado. Regras que nunca quebram: 6 e 8 nunca vizinhos (nem entre si), o
     * mesmo número nunca vizinho, deserto sem número e nenhum vértice com mais de 11 pontinhos (12 só se não houver
     * jeito). Entre várias tentativas, fica a que tem menos terrenos iguais lado a lado, menos 2 e 12 juntos e os
     * recursos com chances parecidas (nenhum recurso concentrando os números bons).
     */
    fun gerar(v: VersaoCatan, desertoNoCentro: Boolean, aleatorio: Random = Random.Default, tentativas: Int = 150): TabuleiroCatan {
        val pos = posicoes(v)
        val viz = pos.indices.map { i -> pos.indices.filter { j -> j != i && vizinhos(pos[i], pos[j]) } }
        val vert = vertices(v).map { s -> s.map { pos.indexOf(it) } }.filter { it.size >= 2 }
        val centro = centro(v).map { pos.indexOf(it) }
        val nDesertos = v.terrenos.getValue(Terreno.Deserto)
        val semDeserto = v.terrenos.filterKeys { it != Terreno.Deserto }.flatMap { (t, n) -> List(n) { t } }

        var melhor: Array<Terreno>? = null
        var melhoresNumeros: Array<Int?>? = null
        var melhorNota = Double.MAX_VALUE
        repeat(tentativas) {
            // Terrenos.
            val desertos = if (desertoNoCentro) centro else pos.indices.shuffled(aleatorio).take(nDesertos)
            val terrenos = arrayOfNulls<Terreno>(pos.size)
            desertos.forEach { terrenos[it] = Terreno.Deserto }
            val livres = pos.indices.filter { terrenos[it] == null }
            semDeserto.shuffled(aleatorio).forEachIndexed { k, t -> terrenos[livres[k]] = t }
            val t = terrenos.requireNoNulls()
            // Números: colocados com as regras fixas e nenhum vértice acima de 11 pontinhos (se não der, 12).
            repeat(4) {
                val numeros = colocarNumeros(livres, viz, vert, v, aleatorio, 11) ?: colocarNumeros(livres, viz, vert, v, aleatorio, 12) ?: return@repeat
                val nota = nota(t, numeros, viz, vert, v)
                if (nota < melhorNota) { melhorNota = nota; melhor = t; melhoresNumeros = numeros }
            }
        }
        // Se nenhuma tentativa passou nas regras fixas (muito raro), monta os números à mão.
        val terrenos = melhor ?: run {
            val t = pos.indices.map { Terreno.Deserto }.toTypedArray()
            val d = if (desertoNoCentro) centro else pos.indices.shuffled(aleatorio).take(nDesertos)
            val l = pos.indices.filter { it !in d }
            semDeserto.shuffled(aleatorio).forEachIndexed { k, x -> t[l[k]] = x }
            t
        }
        val numeros = melhoresNumeros ?: numerosValidos(terrenos, viz, v, aleatorio)
        return TabuleiroCatan(v, pos.mapIndexed { i, (l, x) -> HexCatan(l, x, terrenos[i], numeros[i]) })
    }

    private fun vermelho(n: Int?) = n == 6 || n == 8

    /**
     * Coloca os números nas posições [livres]: primeiro os de mais pontinhos (6 e 8, depois 5 e 9…), cada um num
     * lugar sorteado que respeite as regras fixas e não leve nenhum vértice acima de [limite] pontinhos. Volta
     * atrás quando trava; desiste (null) depois de um número limite de passos.
     */
    private fun colocarNumeros(livres: List<Int>, viz: List<List<Int>>, vert: List<List<Int>>, v: VersaoCatan, aleatorio: Random, limite: Int): Array<Int?>? {
        val tamanho = viz.size
        val n = arrayOfNulls<Int>(tamanho)
        val soma = IntArray(vert.size)
        val vertsDe = List(tamanho) { i -> vert.indices.filter { i in vert[it] } }
        val ordem = v.numeros.shuffled(aleatorio).sortedByDescending { pips(it) }
        var passos = 0
        fun colocar(k: Int): Boolean {
            if (k == ordem.size) return true
            if (++passos > 4000) return false
            val x = ordem[k]; val px = pips(x)
            for (i in livres.shuffled(aleatorio)) {
                if (n[i] != null) continue
                if (viz[i].any { j -> n[j] == x || (vermelho(x) && vermelho(n[j])) }) continue
                if (vertsDe[i].any { soma[it] + px > limite }) continue
                n[i] = x; vertsDe[i].forEach { soma[it] += px }
                if (colocar(k + 1)) return true
                n[i] = null; vertsDe[i].forEach { soma[it] -= px }
                if (passos > 4000) return false
            }
            return false
        }
        return if (colocar(0)) n else null
    }

    /** Quanto menor, mais equilibrado. */
    private fun nota(t: Array<Terreno>, n: Array<Int?>, viz: List<List<Int>>, vert: List<List<Int>>, v: VersaoCatan): Double {
        var nota = 0.0
        // Terrenos iguais lado a lado.
        for (i in t.indices) for (j in viz[i]) if (j > i && t[i] == t[j] && t[i] != Terreno.Deserto) nota += 3.0
        // 2 e 12 lado a lado (os dois piores juntos) e muitos pontinhos num vértice.
        for (i in n.indices) for (j in viz[i]) if (j > i && pips(n[i]) == 1 && pips(n[j]) == 1) nota += 2.0
        for (vx in vert) {
            val soma = vx.sumOf { pips(n[it]) }
            if (soma > 11) nota += (soma - 11) * 12.0
        }
        // Cada recurso com chances parecidas: média de pontinhos por terreno perto da média geral.
        val media = v.numeros.sumOf { pips(it) }.toDouble() / v.numeros.size
        Terreno.entries.filter { it != Terreno.Deserto }.forEach { ter ->
            val deste = t.indices.filter { t[it] == ter }
            val m = deste.sumOf { pips(n[it]) }.toDouble() / deste.size
            nota += abs(m - media) * deste.size * 1.5
            // Dois números vermelhos no mesmo recurso concentram demais.
            val vermelhos = deste.count { vermelho(n[it]) }
            if (vermelhos > (if (v == VersaoCatan.Base) 1 else 2)) nota += (vermelhos - 1) * 4.0
        }
        return nota
    }

    /** Monta os números passo a passo, desfazendo quando trava, até passar nas regras fixas. */
    private fun numerosValidos(t: Array<Terreno>, viz: List<List<Int>>, v: VersaoCatan, aleatorio: Random): Array<Int?> {
        val alvo = t.indices.filter { t[it] != Terreno.Deserto }
        val n = arrayOfNulls<Int>(t.size)
        fun colocar(k: Int, restantes: List<Int>): Boolean {
            if (k == alvo.size) return true
            val i = alvo[k]
            for (x in restantes.distinct().shuffled(aleatorio)) {
                if (viz[i].any { j -> n[j] == x || (vermelho(x) && vermelho(n[j])) }) continue
                n[i] = x
                if (colocar(k + 1, restantes - x)) return true
                n[i] = null
            }
            return false
        }
        colocar(0, v.numeros)
        return n
    }

    /** O que pontua contra o equilíbrio num tabuleiro pronto (para os testes e para conferir): maior soma num vértice. */
    fun maiorVertice(t: TabuleiroCatan): Int {
        val porPos = t.hexagonos.associateBy { it.linha to it.x }
        return vertices(t.versao).maxOf { s -> s.sumOf { pips(porPos[it]?.numero) } }
    }
}

/** Custo de construção (a referência do cartão do jogo). */
object CustosCatan {
    data class Item(val nome: String, val custo: List<Pair<Terreno, Int>>, val vale: String)

    val itens = listOf(
        Item("Estrada", listOf(Terreno.Floresta to 1, Terreno.Colina to 1), "Liga suas construções; 5 seguidas disputam a Maior estrada (2 pontos)"),
        Item("Aldeia", listOf(Terreno.Floresta to 1, Terreno.Colina to 1, Terreno.Pasto to 1, Terreno.Campo to 1), "1 ponto; recebe 1 recurso de cada terreno vizinho"),
        Item("Cidade", listOf(Terreno.Campo to 2, Terreno.Montanha to 3), "Substitui uma aldeia; 2 pontos e 2 recursos por terreno"),
        Item("Carta de desenvolvimento", listOf(Terreno.Pasto to 1, Terreno.Campo to 1, Terreno.Montanha to 1), "Cavaleiro, progresso ou ponto de vitória"),
    )
}
