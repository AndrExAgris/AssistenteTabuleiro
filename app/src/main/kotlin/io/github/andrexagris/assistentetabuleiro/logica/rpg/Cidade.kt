package io.github.andrexagris.assistentetabuleiro.logica.rpg

/**
 * Cidade: pontos espalhados dividem o terreno em bairros (diagrama de Voronoi), as ruas são os vãos entre eles e cada
 * bairro é cortado em lotes até virar casas. A praça ocupa o bairro do meio, a muralha segue o contorno (com portões onde
 * uma rua chega nela) e o porto troca um lado da cidade por água, com cais.
 */
internal class Cidade(private val pedido: PedidoMapa) {
    private val s = Sorte(pedido.semente.toLong() * 43 + 307 + pedido.tamanho.ordinal)
    private val ruido = Ruido(s.longo())
    val w = intArrayOf(58, 78, 102)[pedido.tamanho.ordinal]
    val h = intArrayOf(68, 92, 120)[pedido.tamanho.ordinal]
    private val centro = Ponto(w / 2.0, h / 2.0)

    /** Bairro: [cantos] e, para cada lado (canto i ao i+1), o vizinho do outro lado (-1 = beira do mapa). */
    class Celula(val cantos: List<Ponto>, val vizinhos: List<Int>)

    val pontos: List<Ponto>
    val celulas: List<Celula>
    val agua: Set<Int>
    val bairros: Set<Int>
    val praca: Int?
    val portoes = ArrayList<Ponto>()
    /** Lados dos bairros que dão para fora da cidade: (de, até, vizinho). */
    private val contorno = ArrayList<Triple<Ponto, Ponto, Int>>()

    init {
        val passo = doubleArrayOf(9.5, 10.5, 11.5)[pedido.tamanho.ordinal]
        var p = ArrayList<Ponto>().apply {
            var y = passo / 2; while (y < h) { var x = passo / 2; while (x < w) { add(Ponto(x + s.entre(-0.45, 0.45) * passo, y + s.entre(-0.45, 0.45) * passo)); x += passo }; y += passo }
        }.toList()
        // Leva cada ponto para o meio do seu bairro uma vez: some o bairro fininho, continua irregular.
        p = voronoi(p).map { centroide(it.cantos) }
        pontos = p
        celulas = voronoi(p)

        val rx = w * 0.37; val ry = h * 0.37
        val porto = OpcaoMapa.Porto in pedido.opcoes
        val mar = s.entre(0.0, 2 * StrictMath.PI).let { Ponto(cos(it), sen(it)) }
        val recuo = s.entre(0.5, 0.62)
        fun raio(q: Ponto): Double { val x = (q.x - centro.x) / rx; val y = (q.y - centro.y) / ry; return StrictMath.sqrt(x * x + y * y) }
        agua = if (!porto) emptySet() else p.indices.filter { val q = p[it] - centro; (q.x / rx * mar.x + q.y / ry * mar.y) > recuo + (ruido.em(p[it].x / 15, p[it].y / 15) - 0.5) * 0.3 }.toSet()
        val secos = p.indices.filter { it !in agua && -1 !in celulas[it].vizinhos && raio(p[it]) < 0.9 + ruido.em(p[it].x / 13 + 50, p[it].y / 13) * 0.25 }.toSet()
        // Só o que se liga ao bairro do meio: nada de quarteirão do outro lado da água.
        val meio = secos.minBy { (p[it] - centro).tamanho }
        val juntos = linkedSetOf(meio)
        val fila = ArrayDeque<Int>(); fila += meio
        while (fila.isNotEmpty()) celulas[fila.removeFirst()].vizinhos.forEach { v -> if (v >= 0 && v in secos && juntos.add(v)) fila += v }
        bairros = juntos
        praca = if (OpcaoMapa.Praca in pedido.opcoes) meio else null
        bairros.sorted().forEach { b -> val c = celulas[b]; c.cantos.indices.forEach { i -> if (c.vizinhos[i] !in bairros) contorno += Triple(c.cantos[i], c.cantos[(i + 1) % c.cantos.size], c.vizinhos[i]) } }
        abrirPortoes()
    }

    private fun voronoi(p: List<Ponto>): List<Celula> = p.indices.map { i ->
        var cantos = listOf(Ponto(0.0, 0.0), Ponto(w.toDouble(), 0.0), Ponto(w.toDouble(), h.toDouble()), Ponto(0.0, h.toDouble()))
        var viz = listOf(-1, -1, -1, -1)
        for (j in p.indices.sortedBy { (p[it] - p[i]).tamanho }) {
            if (j == i) continue
            val meio = (p[i] + p[j]) * 0.5; val n = p[j] - p[i]
            // Longe demais para cortar mais alguma coisa (e os seguintes também).
            if ((meio - p[i]).tamanho > cantos.maxOf { (it - p[i]).tamanho }) break
            val nc = ArrayList<Ponto>(); val nv = ArrayList<Int>()
            for (k in cantos.indices) {
                val a = cantos[k]; val b = cantos[(k + 1) % cantos.size]
                val da = (a.x - meio.x) * n.x + (a.y - meio.y) * n.y; val db = (b.x - meio.x) * n.x + (b.y - meio.y) * n.y
                fun corte(): Ponto { val t = da / (da - db); return Ponto(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t) }
                if (da <= 0) { nc += a; if (db > 0) { nv += viz[k]; nc += corte(); nv += j } else nv += viz[k] }
                else if (db <= 0) { nc += corte(); nv += viz[k] }
            }
            cantos = nc; viz = nv
        }
        Celula(cantos, viz)
    }

    private fun chave(p: Ponto) = StrictMath.round(p.x * 100) * 100_000 + StrictMath.round(p.y * 100)

    /** Portões: cantos do contorno em que dois bairros se encontram (uma rua chega ali), espalhados e longe da água. */
    private fun abrirPortoes() {
        val quantos = HashMap<Long, Int>()
        bairros.forEach { b -> celulas[b].cantos.forEach { c -> quantos[chave(c)] = (quantos[chave(c)] ?: 0) + 1 } }
        val molhados = contorno.filter { it.third in agua }.flatMap { listOf(chave(it.first), chave(it.second)) }.toSet()
        val candidatos = s.embaralhar(contorno.map { it.first }.filter { quantos[chave(it)] == 2 && chave(it) !in molhados }.sortedWith(compareBy({ it.x }, { it.y })))
        val max = intArrayOf(3, 4, 5)[pedido.tamanho.ordinal]
        candidatos.forEach { c ->
            val v = (c - centro).unitario()
            val seco = (1..60).all { k -> val q = c + v * k.toDouble(); q.x < 0 || q.y < 0 || q.x > w || q.y > h || agua.none { a -> contem(celulas[a].cantos, q) } }
            if (portoes.size < max && seco && portoes.all { o -> val u = (o - centro).unitario(); u.x * v.x + u.y * v.y < 0.35 }) portoes += c
        }
    }

    private fun contem(p: List<Ponto>, q: Ponto): Boolean = p.indices.all { i -> val a = p[i]; val b = p[(i + 1) % p.size]; (b.x - a.x) * (q.y - a.y) - (b.y - a.y) * (q.x - a.x) >= 0 }

    /** Corta o quarteirão ao meio, pelo lado mais comprido, até os pedaços terem o tamanho de uma casa. */
    private fun lotear(p: List<Ponto>, alvo: Double, saida: MutableList<List<Ponto>>) {
        if (kotlin.math.abs(area(p)) < alvo * s.entre(0.8, 1.7) || saida.size > 400) { saida += p; return }
        val i = p.indices.maxBy { (p[(it + 1) % p.size] - p[it]).tamanho }
        val a = p[i]; val b = p[(i + 1) % p.size]
        val m = a + (b - a) * s.entre(0.4, 0.6)
        val v = (b - a).unitario().let { val g = s.entre(-0.1, 0.1); Ponto(it.x * cos(g) - it.y * sen(g), it.x * sen(g) + it.y * cos(g)) }
        val u = cortar(p, m, v); val o = cortar(p, m, v * -1.0)
        if (u.size < 3 || o.size < 3) { saida += p; return }
        lotear(u, alvo, saida); lotear(o, alvo, saida)
    }

    fun casasDe(b: Int): List<List<Ponto>> {
        val quadra = encolher(celulas[b].cantos, RUA / 2)
        if (quadra.isEmpty()) return emptyList()
        val lotes = ArrayList<List<Ponto>>()
        lotear(quadra, 5.0, lotes)
        val beira = celulas[b].vizinhos.any { it !in bairros }
        return lotes.mapNotNull { l ->
            val c = centroide(l)
            val fundo = quadra.indices.minOf { i -> distanciaAoTrecho(c, quadra[i], quadra[(i + 1) % quadra.size]) }
            val vazio = s.chance(if (beira) 0.12 else 0.04)
            // O miolo do quarteirão, sem saída para a rua, fica de quintal.
            if (fundo > 2.6 || vazio) null else encolher(l, 0.16).ifEmpty { null }
        }
    }

    fun mapa(): Mapa {
        val t = ArrayList<Traco>()
        t += Area(listOf(listOf(Ponto(0.0, 0.0), Ponto(w.toDouble(), 0.0), Ponto(w.toDouble(), h.toDouble()), Ponto(0.0, h.toDouble()))), Tinta.Mato)
        agua.sorted().forEach { t += Area(listOf(celulas[it].cantos), Tinta.Agua, Tinta.Agua, 0.2) }
        // A costa: onde a água encontra a terra.
        agua.sorted().forEach { a -> val c = celulas[a]; c.cantos.indices.forEach { i -> if (c.vizinhos[i] >= 0 && c.vizinhos[i] !in agua) t += Linha(listOf(c.cantos[i], c.cantos[(i + 1) % c.cantos.size]), Tinta.Margem, 0.5) } }
        // Estradas, dos portões até a beira do mapa.
        portoes.forEach { p ->
            val v = (p - centro).unitario()
            val estrada = arrayListOf(p - v * 1.0)
            var k = 0
            while (estrada.last().let { it.x > -3 && it.y > -3 && it.x < w + 3 && it.y < h + 3 } && k < 60) { k++; estrada += p + v * (k * 3.0) + v.lado() * ((ruido.em(p.x + k / 3.0, p.y) - 0.5) * minOf(k, 4) * 0.7) }
            val curva = suavizar(estrada, false, 2)
            t += Linha(curva, Tinta.Contorno, RUA + 0.3); t += Linha(curva, Tinta.Caminho, RUA)
        }
        // Árvores soltas no campo em volta.
        repeat(w * h / 26) {
            val p = Ponto(s.entre(1.0, w - 1.0), s.entre(1.0, h - 1.0)); val r = s.entre(0.6, 1.0)
            if (ruido.em(p.x / 10 + 90, p.y / 10) > 0.5 && (bairros + agua).none { contem(celulas[it].cantos, p) } && contorno.all { distanciaAoTrecho(p, it.first, it.second) > r + 1.2 } &&
                agua.none { a -> celulas[a].cantos.let { c -> c.indices.any { i -> distanciaAoTrecho(p, c[i], c[(i + 1) % c.size]) < r + 0.4 } } } &&
                portoes.none { g -> val v = (g - centro).unitario(); distanciaAoTrecho(p, g, g + v * (w * 2.0)) < r + 2.2 }
            ) t += Disco(p, r, Tinta.Copa, Tinta.Contorno, 0.12)
        }
        bairros.sorted().forEach { t += Area(listOf(celulas[it].cantos), Tinta.Caminho, Tinta.Caminho, 0.25) }
        // O cais: tábuas saindo da margem para a água.
        val pontas = ArrayList<Ponto>()
        contorno.filter { it.third in agua }.forEach { (a, b, m) ->
            val v = (b - a).unitario(); val c = (b - a).tamanho
            val fora = v.lado().let { n -> if ((pontos[m] - a).let { it.x * n.x + it.y * n.y } > 0) n else n * -1.0 }
            t += Linha(listOf(a, b), Tinta.Muralha, 0.6)
            var d = 1.6
            while (d < c - 1.2) { val base = a + v * d; val ponta = base + fora * s.entre(2.6, 4.4); d += s.entre(2.6, 4.0)
                // Nas quinas da costa, um cais não cruza o outro.
                if (pontas.any { (it - ponta).tamanho < 2.2 } || pontas.any { (it - (base + ponta) * 0.5).tamanho < 1.8 }) continue
                pontas += ponta; t += Linha(listOf(base, ponta), Tinta.Contorno, 1.1); t += Linha(listOf(base, ponta), Tinta.Tronco, 0.8) }
        }
        val marcantes = ArrayList<Pair<Int, Ponto>>()
        bairros.sorted().forEach { b ->
            val c = celulas[b]
            if (b == praca) {
                t += Area(listOf(encolher(c.cantos, RUA / 2 + 0.2)), Tinta.Praca, Tinta.Contorno, 0.15)
                val m = centroide(c.cantos)
                t += Disco(m, 1.3, Tinta.Muralha, Tinta.Contorno, 0.15); t += Disco(m, 0.85, Tinta.Agua, Tinta.Contorno, 0.12)
                return@forEach
            }
            val casas = casasDe(b)
            // Uma construção que se destaca por bairro: a maior.
            val maior = casas.indices.maxByOrNull { kotlin.math.abs(area(casas[it])) }
            casas.forEachIndexed { i, casa -> t += Area(listOf(casa), if (i == maior) Tinta.TelhadoEspecial else Tinta.Telhado, Tinta.Contorno, 0.14) }
            if (maior != null) marcantes += b to centroide(casas[maior])
        }
        if (OpcaoMapa.Muralha in pedido.opcoes) {
            val seco = contorno.filter { it.third !in agua }
            seco.forEach { t += Linha(listOf(it.first, it.second), Tinta.Contorno, 1.25) }
            seco.forEach { t += Linha(listOf(it.first, it.second), Tinta.Muralha, 0.9) }
            val portao = portoes.map(::chave).toSet()
            seco.flatMap { listOf(it.first, it.second) }.distinctBy(::chave).filter { chave(it) !in portao }.forEach { t += Disco(it, 0.95, Tinta.Muralha, Tinta.Contorno, 0.18) }
            // O portão: a rua passa entre duas torres.
            portoes.forEach { p ->
                val v = (p - centro).unitario(); val u = v.lado() * (RUA / 2 + 0.75)
                t += Linha(listOf(p - v * 1.1, p + v * 1.1), Tinta.Caminho, RUA)
                listOf(p - u, p + u).forEach { t += Disco(it, 0.9, Tinta.Muralha, Tinta.Contorno, 0.18) }
            }
        }
        // A legenda: a praça, o porto, os portões e os bairros mais perto do centro.
        val locais = ArrayList<Pair<String, Ponto>>()
        if (praca != null) locais += "Praça central" to centroide(celulas[praca].cantos)
        contorno.filter { it.third in agua }.maxByOrNull { (it.second - it.first).tamanho }?.let { locais += "Porto" to (it.first + it.second) * 0.5 }
        val nomes = s.embaralhar(NOMES_BAIRRO)
        val vagas = intArrayOf(7, 10, 14)[pedido.tamanho.ordinal] - locais.size
        marcantes.sortedBy { (it.second - centro).tamanho }.filterIndexed { i, _ -> i % 2 == 0 || marcantes.size < vagas * 2 }.take(vagas).forEachIndexed { i, (_, p) -> locais += nomes[i % nomes.size] to p }
        if (OpcaoMapa.Muralha in pedido.opcoes) portoes.forEachIndexed { i, p -> locais += (if (portoes.size == 1) "Portão" else "Portão ${ORDINAIS[i]}") to p + (p - centro).unitario() * 2.6 }
        return Mapa(pedido, w, h, 5, t, locais.mapIndexed { i, (n, p) -> Local(i + 1, n, p) })
    }

    companion object {
        private const val RUA = 1.7
        private val ORDINAIS = listOf("velho", "novo", "dos mercadores", "dos peregrinos", "da guarda")
        private val NOMES_BAIRRO = listOf(
            "Mercado coberto", "Templo maior", "Quartel da guarda", "Casa dos ofícios", "Palácio", "Biblioteca", "Banhos públicos", "Teatro", "Hospedaria", "Tribunal", "Arena",
            "Armazéns", "Escola de magia", "Casa da moeda", "Hospital", "Jardins", "Prisão", "Ferreiros", "Tecelões", "Cemitério antigo",
        )
    }
}
