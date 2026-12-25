package io.github.andrexagris.assistentetabuleiro.logica.rpg

/**
 * Caverna por autômato celular: casas sorteadas entre rocha e vão e, em alguns passos, cada uma copia a maioria das
 * vizinhas, o que junta o ruído em galerias. As áreas que sobram soltas são ligadas à maior por um túnel, ou fechadas se
 * forem pequenas demais: nada fica isolado.
 */
internal class Caverna(private val pedido: PedidoMapa) {
    private val s = Sorte(pedido.semente.toLong() * 37 + 101 + pedido.tamanho.ordinal)
    val w = intArrayOf(40, 54, 72)[pedido.tamanho.ordinal]
    val h = intArrayOf(48, 68, 92)[pedido.tamanho.ordinal]
    var vao = BooleanArray(w * h)
        private set
    var entrada = 0
        private set

    init {
        // Quase sempre sai de primeira; se vier rocha demais, sorteia de novo com a mesma sorte (e o mesmo código).
        for (tentativa in 0 until 12) {
            escavar()
            juntar()
            if (vao.count { it } >= w * h * 0.34) break
        }
        abrirEntrada()
    }

    private fun escavar() {
        vao = BooleanArray(w * h) { k -> val x = k % w; val y = k / w; x > 1 && y > 1 && x < w - 2 && y < h - 2 && s.chance(0.56) }
        repeat(5) {
            val antes = vao
            vao = BooleanArray(w * h) { k ->
                val x = k % w; val y = k / w
                if (x < 2 || y < 2 || x >= w - 2 || y >= h - 2) return@BooleanArray false
                var n = 0
                for (j in -1..1) for (i in -1..1) if ((i != 0 || j != 0) && antes[k + j * w + i]) n++
                n >= 5 || (n == 4 && antes[k])
            }
        }
    }

    /** Áreas ligadas entre si (pelos quatro lados), da maior para a menor. */
    fun regioes(): List<List<Int>> {
        val vista = BooleanArray(w * h)
        val r = ArrayList<List<Int>>()
        for (k in vao.indices) if (vao[k] && !vista[k]) {
            val area = ArrayList<Int>(); area += k; vista[k] = true
            var i = 0
            while (i < area.size) { val c = area[i++]; for (v in intArrayOf(c - 1, c + 1, c - w, c + w)) if (v in vao.indices && vao[v] && !vista[v]) { vista[v] = true; area += v } }
            r += area
        }
        return r.sortedByDescending { it.size }
    }

    private fun juntar() {
        val r = regioes()
        val principal = ArrayList(r.firstOrNull() ?: return)
        r.drop(1).forEach { area ->
            if (area.size < 24) { area.forEach { vao[it] = false }; return@forEach }
            var melhor = Int.MAX_VALUE; var de = 0; var para = 0
            // Uma casa sim, outra não: basta para achar um bom lugar para o túnel.
            for (i in area.indices step 2) for (j in principal.indices step 2) {
                val dx = area[i] % w - principal[j] % w; val dy = area[i] / w - principal[j] / w
                val d = dx * dx + dy * dy
                if (d < melhor) { melhor = d; de = area[i]; para = principal[j] }
            }
            tunel(de, para)
            principal += area
        }
    }

    /** Túnel de duas casas de largura, torto. */
    private fun tunel(de: Int, para: Int) {
        var x = de % w; var y = de / w
        val fx = para % w; val fy = para / w
        fun abrir() { for (j in 0..1) for (i in 0..1) { val a = (x + i).coerceIn(2, w - 3); val b = (y + j).coerceIn(2, h - 3); vao[b * w + a] = true } }
        abrir()
        while (x != fx || y != fy) {
            val dx = fx - x; val dy = fy - y
            if (dy == 0 || (dx != 0 && s.chance(kotlin.math.abs(dx).toDouble() / (kotlin.math.abs(dx) + kotlin.math.abs(dy))))) x += if (dx > 0) 1 else -1
            else y += if (dy > 0) 1 else -1
            abrir()
        }
    }

    private fun abrirEntrada() {
        val fundo = vao.indices.last { vao[it] } / w
        val x = s.um((1 until w - 1).filter { vao[fundo * w + it] }).coerceIn(2, w - 4)
        // Sobe um pouco para dentro do vão e desce até a borda, com três casas de largura.
        for (y in fundo until h) for (i in 0..2) vao[y * w + x + i] = true
        entrada = (h - 1) * w + x + 1
    }

    /** Distância de cada casa até a rocha, em passos. */
    private fun folga(): IntArray {
        val d = IntArray(w * h) { if (vao[it]) -1 else 0 }
        val fila = ArrayDeque<Int>()
        for (k in d.indices) if (d[k] == 0) fila += k
        while (fila.isNotEmpty()) {
            val k = fila.removeFirst(); val x = k % w; val y = k / w
            for (j in -1..1) for (i in -1..1) { val a = x + i; val b = y + j; if (a in 0 until w && b in 0 until h && d[b * w + a] < 0) { d[b * w + a] = d[k] + 1; fila += b * w + a } }
        }
        return d
    }

    /** Contornos do vão: as bordas entre vão e rocha encadeadas em anéis. */
    private fun contornos(): List<List<Ponto>> {
        // Cada borda anda com o vão à direita; no encontro de duas quinas, vira sempre para o mesmo lado.
        val saidas = HashMap<Int, ArrayList<Int>>()
        val bordas = ArrayList<IntArray>()
        val q = w + 1
        fun borda(de: Int, para: Int) { saidas.getOrPut(de) { ArrayList(2) } += bordas.size; bordas += intArrayOf(de, para) }
        fun livre(x: Int, y: Int) = x in 0 until w && y in 0 until h && vao[y * w + x]
        for (y in 0 until h) for (x in 0 until w) if (vao[y * w + x]) {
            if (!livre(x, y - 1)) borda(y * q + x, y * q + x + 1)
            if (!livre(x + 1, y)) borda(y * q + x + 1, (y + 1) * q + x + 1)
            if (!livre(x, y + 1)) borda((y + 1) * q + x + 1, (y + 1) * q + x)
            if (!livre(x - 1, y)) borda((y + 1) * q + x, y * q + x)
        }
        val usada = BooleanArray(bordas.size)
        val aneis = ArrayList<List<Ponto>>()
        for (i in bordas.indices) if (!usada[i]) {
            val anel = ArrayList<Ponto>()
            var b = i
            while (!usada[b]) {
                usada[b] = true
                val (de, para) = bordas[b]
                anel += Ponto((de % q).toDouble(), (de / q).toDouble())
                val opcoes = saidas.getValue(para).filter { !usada[it] }
                val dir = para - de
                b = opcoes.minByOrNull { val nova = bordas[it][1] - para; if (nova == direita(dir, q)) 0 else if (nova == dir) 1 else 2 } ?: break
            }
            aneis += anel
        }
        return aneis
    }

    private fun direita(dir: Int, q: Int) = when (dir) { 1 -> q; q -> -1; -1 -> -q; else -> 1 }

    fun mapa(): Mapa {
        val t = ArrayList<Traco>()
        t += Area(listOf(listOf(Ponto(0.0, 0.0), Ponto(w.toDouble(), 0.0), Ponto(w.toDouble(), h.toDouble()), Ponto(0.0, h.toDouble()))), Tinta.Rocha)
        // O meio de cada borda em vez das quinas, e uma suavizada: o serrilhado da grade vira parede de caverna.
        val aneis = contornos().map { a -> suavizar(a.indices.map { (a[it] + a[(it + 1) % a.size]) * 0.5 }, fechada = true, vezes = 1) }
            // Na entrada, a parede de baixo sai do papel: a boca da caverna fica aberta.
            .map { a -> a.map { if (it.y > h - 0.5) Ponto(it.x, h + 2.0) else it } }
        t += Area(aneis, Tinta.Chao, Tinta.Parede, 0.45)
        val d = folga()
        // Pedras soltas no chão, longe das paredes.
        repeat(w * h / 160) {
            val k = s.ate(w * h)
            if (d[k] >= 3) t += Disco(Ponto(k % w + s.real(), k / w + s.real()), s.entre(0.18, 0.4), Tinta.Rocha, Tinta.Parede, 0.14)
        }
        // As câmaras: os pontos mais folgados, longe uns dos outros.
        val quantas = intArrayOf(6, 9, 13)[pedido.tamanho.ordinal]
        val afastamento = intArrayOf(9, 11, 12)[pedido.tamanho.ordinal]
        val centros = ArrayList<Int>()
        for (k in vao.indices.filter { d[it] >= 2 }.sortedWith(compareByDescending<Int> { d[it] }.thenBy { it })) {
            if (centros.size == quantas) break
            if (centros.all { c -> val dx = c % w - k % w; val dy = c / w - k / w; dx * dx + dy * dy >= afastamento * afastamento }) centros += k
        }
        // Um lago na maior delas, quando há espaço.
        val lago = centros.firstOrNull()?.takeIf { d[it] >= 5 && s.chance(0.7) }
        if (lago != null) {
            val c = Ponto(lago % w + 0.5, lago / w + 0.5); val r = d[lago] * 0.62
            val margem = List(14) { i -> val a = i * StrictMath.PI * 2 / 14; val q = r * s.entre(0.75, 1.05); Ponto(c.x + cos(a) * q, c.y + sen(a) * q) }
            t += Area(listOf(suavizar(margem, true, 2)), Tinta.Agua, Tinta.Margem, 0.25)
        }
        val e = Ponto(entrada % w + 0.5, h - 1.0)
        val nomes = s.embaralhar(NOMES_CAMARA)
        val ordem = centros.sortedByDescending { it / w }
        val locais = ordem.mapIndexed { i, k -> Local(i + 1, if (k == lago) "Lago subterrâneo" else nomes[i % nomes.size], Ponto(k % w + 0.5, k / w + 0.5)) }
        return Mapa(pedido, w, h, 2, t, locais, e)
    }

    private companion object {
        val NOMES_CAMARA = listOf(
            "Galeria dos ecos", "Câmara dos cristais", "Jardim de cogumelos", "Toca abandonada", "Ninho de morcegos", "Salão das estalactites", "Garganta estreita",
            "Acampamento antigo", "Fenda sem fundo", "Câmara dos ossos", "Passagem úmida", "Pinturas na parede", "Covil", "Fonte quente", "Teias velhas", "Veio de minério",
            "Pedra caída", "Câmara do vento",
        )
    }
}
