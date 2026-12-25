package io.github.andrexagris.assistentetabuleiro.logica.rpg

import java.util.PriorityQueue
import kotlin.math.abs

/** Sala da masmorra, em quadrados; [x1] e [y1] já ficam de fora. */
internal class Sala(val x0: Int, val y0: Int, val x1: Int, val y1: Int) {
    val largura get() = x1 - x0
    val altura get() = y1 - y0
    val meioX get() = (x0 + x1 - 1) / 2
    val meioY get() = (y0 + y1 - 1) / 2
}

/**
 * Masmorra por divisão do espaço: o retângulo é cortado ao meio, e cada metade de novo, até os pedaços ficarem do tamanho
 * de uma sala. Na volta, cada par de metades é ligado por um corredor, então toda sala alcança todas. Os corredores
 * seguem o caminho mais barato na grade: aproveitam os que já existem e só entram numa sala por uma porta.
 */
internal class Masmorra(private val pedido: PedidoMapa) {
    private val s = Sorte(pedido.semente.toLong() * 31 + pedido.tipo.ordinal * 7 + pedido.tamanho.ordinal)
    val w = intArrayOf(22, 30, 40)[pedido.tamanho.ordinal]
    val h = intArrayOf(26, 38, 52)[pedido.tamanho.ordinal]
    val salas = ArrayList<Sala>()
    /** -1 rocha, 0 corredor, 1.. sala. */
    val casas = IntArray(w * h) { ROCHA }
    /** Bordas abertas entre uma sala e um corredor (ou outra sala). */
    val portas = LinkedHashSet<Int>()
    var entrada = 0
        private set

    private class Pedaco(val x: Int, val y: Int, val w: Int, val h: Int) { var a: Pedaco? = null; var b: Pedaco? = null; var sala = -1 }

    init {
        val raiz = Pedaco(1, 1, w - 2, h - 3)
        dividir(raiz)
        ligar(raiz)
        // Alguns caminhos a mais, para o mapa não ser só uma árvore.
        repeat(maxOf(1, salas.size / 5)) {
            val a = s.ate(salas.size)
            val perto = salas.indices.filter { it != a }.sortedBy { abs(salas[it].meioX - salas[a].meioX) + abs(salas[it].meioY - salas[a].meioY) }
            corredor(a, perto[s.ate(minOf(3, perto.size))])
        }
        abrirEntrada()
    }

    private fun dividir(p: Pedaco) {
        val podeX = p.w >= 2 * MINIMO; val podeY = p.h >= 2 * MINIMO
        val para = p.w <= MAXIMO && p.h <= MAXIMO && s.chance(0.2)
        if ((!podeX && !podeY) || para) { criarSala(p); return }
        val deLado = if (podeX && podeY) (if (abs(p.w - p.h) < 4) s.chance(0.5) else p.w > p.h) else podeX
        if (deLado) { val c = s.entre(MINIMO, p.w - MINIMO); p.a = Pedaco(p.x, p.y, c, p.h); p.b = Pedaco(p.x + c, p.y, p.w - c, p.h) }
        else { val c = s.entre(MINIMO, p.h - MINIMO); p.a = Pedaco(p.x, p.y, p.w, c); p.b = Pedaco(p.x, p.y + c, p.w, p.h - c) }
        dividir(p.a!!); dividir(p.b!!)
    }

    private fun criarSala(p: Pedaco) {
        // Sobra pelo menos um quadrado de rocha de cada lado, para caber parede e corredor entre as salas.
        val lw = s.entre(3, minOf(p.w - 2, 9)); val lh = s.entre(3, minOf(p.h - 2, 9))
        val x = p.x + s.entre(1, p.w - lw - 1); val y = p.y + s.entre(1, p.h - lh - 1)
        val sala = Sala(x, y, x + lw, y + lh)
        salas += sala
        p.sala = salas.lastIndex
        for (j in sala.y0 until sala.y1) for (i in sala.x0 until sala.x1) casas[j * w + i] = salas.size
    }

    private fun salasDe(p: Pedaco): List<Int> = if (p.sala >= 0) listOf(p.sala) else salasDe(p.a!!) + salasDe(p.b!!)

    private fun ligar(p: Pedaco) {
        val a = p.a ?: return; val b = p.b!!
        ligar(a); ligar(b)
        // As duas salas mais próximas de cada lado.
        var melhor = Int.MAX_VALUE; var de = 0; var para = 0
        for (i in salasDe(a)) for (j in salasDe(b)) {
            val d = abs(salas[i].meioX - salas[j].meioX) + abs(salas[i].meioY - salas[j].meioY)
            if (d < melhor) { melhor = d; de = i; para = j }
        }
        corredor(de, para)
    }

    /** A borda entre duas casas vizinhas: casa de cima ou da esquerda e a direção. */
    fun borda(a: Int, b: Int) = minOf(a, b) * 2 + if (abs(a - b) == 1) 0 else 1

    private fun corredor(de: Int, para: Int) = caminho(salas[de].let { it.meioY * w + it.meioX }) { casas[it] == para + 1 }

    private fun caminho(inicio: Int, chegou: (Int) -> Boolean) {
        val custo = IntArray(w * h) { Int.MAX_VALUE }
        val antes = IntArray(w * h) { -1 }
        // Empate decidido pela ordem de chegada: o resultado é sempre o mesmo.
        val fila = PriorityQueue<LongArray> { a, b -> if (a[0] != b[0]) a[0].compareTo(b[0]) else a[1].compareTo(b[1]) }
        var ordem = 0L
        custo[inicio] = 0; fila += longArrayOf(0, ordem++, inicio.toLong())
        var fim = -1
        while (fila.isNotEmpty()) {
            val (c, _, casaL) = fila.poll()!!
            val k = casaL.toInt()
            if (c > custo[k]) continue
            if (chegou(k)) { fim = k; break }
            for (v in vizinhas(k)) {
                val novo = c.toInt() + passo(k, v, antes[k])
                if (novo < custo[v]) { custo[v] = novo; antes[v] = k; fila += longArrayOf(novo.toLong(), ordem++, v.toLong()) }
            }
        }
        var k = fim
        while (k >= 0 && antes[k] >= 0) {
            val a = antes[k]
            if (casas[k] == ROCHA) casas[k] = CORREDOR
            if (casas[a] == ROCHA) casas[a] = CORREDOR
            if (casas[a] != casas[k]) portas += borda(a, k)
            k = a
        }
    }

    private fun vizinhas(k: Int): List<Int> {
        val x = k % w; val y = k / w
        return buildList(4) { if (y > 1) add(k - w); if (x < w - 2) add(k + 1); if (y < h - 2) add(k + w); if (x > 1) add(k - 1) }
    }

    private fun passo(a: Int, b: Int, antes: Int): Int {
        val reto = antes < 0 || a - antes == b - a
        val chao = when (casas[b]) { ROCHA -> if (encostaEmSala(b)) 7 else 4; CORREDOR -> 1; else -> 3 }
        // Atravessar uma parede custa uma porta, salvo onde já há uma; na quina da sala não abre.
        val porta = if (casas[a] == casas[b] || (casas[a] <= 0 && casas[b] <= 0)) 0 else if (borda(a, b) in portas) 1 else if (quina(a, b)) 60 else 14
        return chao + porta + if (reto) 0 else 2
    }

    private fun encostaEmSala(k: Int) = casas[k - 1] > 0 || casas[k + 1] > 0 || casas[k - w] > 0 || casas[k + w] > 0

    private fun quina(a: Int, b: Int): Boolean {
        val dentro = if (casas[a] > 0) a else b
        val r = salas[casas[dentro] - 1]; val x = dentro % w; val y = dentro / w
        return if (abs(a - b) == 1) (y == r.y0 || y == r.y1 - 1) else (x == r.x0 || x == r.x1 - 1)
    }

    /** Um corredor da borda de baixo até a sala mais perto dela. */
    private fun abrirEntrada() {
        val baixo = salas.maxOf { it.y1 }
        val sala = s.um(salas.indices.filter { salas[it].y1 >= baixo - 2 })
        val r = salas[sala]
        val x = s.entre(r.x0 + 1, r.x1 - 2)
        var k = (r.y1 - 1) * w + x
        entrada = (h - 1) * w + x
        while (k != entrada) {
            val v = k + w
            if (casas[v] == ROCHA) casas[v] = CORREDOR
            if (casas[v] != casas[k]) portas += borda(k, v)
            k = v
        }
    }

    fun aberta(a: Int, b: Int): Boolean = casas[a] != ROCHA && casas[b] != ROCHA && (casas[a] == casas[b] || borda(a, b) in portas)

    /** Passos da entrada até cada casa (-1 = não chega). */
    fun distancias(): IntArray {
        val d = IntArray(w * h) { -1 }
        val fila = ArrayDeque<Int>(); fila += entrada; d[entrada] = 0
        while (fila.isNotEmpty()) {
            val k = fila.removeFirst(); val x = k % w; val y = k / w
            fun ver(v: Int) { if (d[v] < 0 && aberta(k, v)) { d[v] = d[k] + 1; fila += v } }
            if (x > 0) ver(k - 1); if (x < w - 1) ver(k + 1); if (y > 0) ver(k - w); if (y < h - 1) ver(k + w)
        }
        return d
    }

    fun mapa(): Mapa {
        val t = ArrayList<Traco>()
        fun p(x: Int, y: Int) = Ponto(x.toDouble(), y.toDouble())
        t += Area(listOf(listOf(p(0, 0), p(w, 0), p(w, h), p(0, h))), Tinta.Rocha)
        // O chão, uma faixa por linha contínua.
        for (y in 0 until h) {
            var x = 0
            while (x < w) {
                if (casas[y * w + x] == ROCHA) { x++; continue }
                val x0 = x
                while (x < w && casas[y * w + x] != ROCHA) x++
                t += Area(listOf(listOf(p(x0, y), p(x, y), p(x, y + 1), p(x0, y + 1))), Tinta.Chao, Tinta.Chao, 0.04)
            }
        }
        // As paredes, juntando as bordas seguidas na mesma linha.
        fun parede(a: Int, b: Int) = (casas[a] != ROCHA || casas[b] != ROCHA) && !aberta(a, b) && borda(a, b) !in portas
        for (y in 1 until h) { var x = 0; while (x < w) { val x0 = x; while (x < w && parede((y - 1) * w + x, y * w + x)) x++; if (x > x0) t += Linha(listOf(p(x0, y), p(x, y)), Tinta.Parede, ESPESSURA) else x++ } }
        for (x in 1 until w) { var y = 0; while (y < h) { val y0 = y; while (y < h && parede(y * w + x - 1, y * w + x)) y++; if (y > y0) t += Linha(listOf(p(x, y0), p(x, y)), Tinta.Parede, ESPESSURA) else y++ } }
        // As portas: um batente no vão, com a folha clara no meio.
        portas.forEach { b ->
            val k = b / 2; val x = k % w; val y = k / w
            val meio = if (b % 2 == 0) Ponto(x + 1.0, y + 0.5) else Ponto(x + 0.5, y + 1.0)
            val v = if (b % 2 == 0) Ponto(0.0, 1.0) else Ponto(1.0, 0.0)
            t += Linha(listOf(meio - v * 0.5, meio - v * 0.28), Tinta.Parede, ESPESSURA); t += Linha(listOf(meio + v * 0.28, meio + v * 0.5), Tinta.Parede, ESPESSURA)
            val u = v.lado() * 0.15; val c = v * 0.28
            t += Area(listOf(listOf(meio - c - u, meio + c - u, meio + c + u, meio - c + u)), Tinta.TelhadoEspecial, Tinta.Parede, 0.07)
        }
        // A escada da entrada, na última casa.
        val ex = entrada % w
        for (i in 0..3) t += Linha(listOf(Ponto(ex + 0.12, h - 0.88 + i * 0.25), Ponto(ex + 0.88, h - 0.88 + i * 0.25)), Tinta.Parede, 0.07)

        val d = distancias()
        val ordem = salas.indices.sortedBy { d[salas[it].let { r -> r.meioY * w + r.meioX }] }
        val nomes = s.embaralhar(NOMES_SALA)
        val locais = ordem.mapIndexed { i, k ->
            val r = salas[k]
            val nome = when (i) { 0 -> "Sala de entrada"; ordem.lastIndex -> "Sala do tesouro"; else -> nomes[(i - 1) % nomes.size] }
            Local(i + 1, nome, Ponto((r.x0 + r.x1) / 2.0, (r.y0 + r.y1) / 2.0))
        }
        return Mapa(pedido, w, h, 1, t, locais, Ponto(ex + 0.5, h - 0.5))
    }

    companion object {
        const val ROCHA = -1
        const val CORREDOR = 0
        private const val MINIMO = 6
        private const val MAXIMO = 14
        private const val ESPESSURA = 0.2
        private val NOMES_SALA = listOf(
            "Guarita", "Depósito", "Despensa", "Cozinha", "Dormitório", "Refeitório", "Arsenal", "Celas", "Cripta", "Capela esquecida", "Biblioteca", "Oficina",
            "Laboratório", "Poço", "Sala do trono", "Sala dos espelhos", "Canil", "Adega", "Sala de tortura", "Ossário", "Sala das estátuas", "Forja apagada",
            "Sala alagada", "Fosso", "Sala do altar", "Quarto do carcereiro", "Sala de mapas", "Salão das colunas", "Sala desabada", "Ninho",
        )
    }
}
