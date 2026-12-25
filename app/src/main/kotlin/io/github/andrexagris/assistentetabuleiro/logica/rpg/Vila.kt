package io.github.andrexagris.assistentetabuleiro.logica.rpg

import kotlin.math.abs

/**
 * Vila: uma rua principal que sobe o mapa em curvas suaves, ruas que saem dela e casas de frente para as ruas. O rio
 * (que cruza a rua numa ponte) e a floresta saem de um ruído suave; as casas mais perto do meio viram os lugares da legenda.
 */
internal class Vila(private val pedido: PedidoMapa) {
    private val s = Sorte(pedido.semente.toLong() * 41 + 211 + pedido.tamanho.ordinal)
    private val ruido = Ruido(s.longo())
    val w = intArrayOf(44, 60, 80)[pedido.tamanho.ordinal]
    val h = intArrayOf(54, 76, 100)[pedido.tamanho.ordinal]

    class Casa(val cantos: List<Ponto>, val centro: Ponto, val frente: Ponto)

    val rio: List<Ponto>
    private val larguraRio: Double
    val ruas = ArrayList<List<Ponto>>()
    val casas = ArrayList<Casa>()
    val arvores = ArrayList<Disco>()
    private val largo: Ponto

    init {
        val comRio = OpcaoMapa.Rio in pedido.opcoes
        larguraRio = s.entre(2.8, 4.2)
        val nivel = h * (if (s.chance(0.5)) s.entre(0.2, 0.36) else s.entre(0.64, 0.8))
        rio = if (comRio) List(w / 3 + 3) { i -> val x = i * 3.0 - 2; Ponto(x, nivel + (ruido.em(x / 17, 3.5) - 0.5) * h * 0.2) } else emptyList()

        val desvio = s.entre(-0.06, 0.06) * w
        val principal = List(h / 3 + 3) { i -> val y = h + 1.0 - i * 3; Ponto(w / 2.0 + desvio + (ruido.em(9.5, y / 21) - 0.5) * w * 0.32, y) }
        ruas += principal
        // O largo do poço: no meio da rua principal, longe do rio.
        largo = principal.filter { it.y > h * 0.25 && it.y < h * 0.75 && longeDoRio(it, 7.0) }.minByOrNull { abs(it.y - h / 2.0) } ?: principal[principal.size / 2]
        val saidas = s.embaralhar(principal.filter { it.y > h * 0.14 && it.y < h * 0.86 && longeDoRio(it, 6.0) })
        val usadas = ArrayList<Double>()
        var lado = if (s.chance(0.5)) 1 else -1
        saidas.forEach { p ->
            if (usadas.size < intArrayOf(2, 3, 5)[pedido.tamanho.ordinal] && usadas.all { abs(it - p.y) > 9 }) { usadas += p.y; travessa(p, lado); lado = -lado }
        }
        // Se a sorte deu poucas casas, passa de novo pelas ruas.
        for (vez in 0 until 4) { construir(); if (casas.size >= MINIMO_CASAS[pedido.tamanho.ordinal]) break }
        plantar()
    }

    private fun longeDoRio(p: Ponto, d: Double) = rio.isEmpty() || distanciaALinha(p, rio) > d

    private fun travessa(de: Ponto, lado: Int) {
        val pontos = arrayListOf(de)
        val inclinacao = s.entre(-0.35, 0.35)
        var p = de
        while (p.x > -2 && p.x < w + 2) {
            p = Ponto(p.x + lado * 3, p.y + inclinacao * 3 + (ruido.em(p.x / 9, de.y / 5) - 0.5) * 1.8)
            // Encosta no rio ou em outra rua: acaba antes.
            if (!longeDoRio(p, larguraRio / 2 + 2.4) || p.y < 3 || p.y > h - 3) break
            if (pontos.size > 2 && ruas.drop(1).any { distanciaALinha(p, it) < 5 }) break
            pontos += p
        }
        if (pontos.size > 2) ruas += pontos
    }

    private fun construir() {
        ruas.forEachIndexed { r, rua ->
            for (lado in intArrayOf(1, -1)) for (fileira in 0..1) {
                var falta = s.entre(0.5, 3.0)
                for (i in 0 until rua.size - 1) {
                    val a = rua[i]; val b = rua[i + 1]
                    val v = (b - a).unitario(); val fora = v.lado() * lado.toDouble()
                    val trecho = (b - a).tamanho
                    while (falta < trecho) {
                        val frente = s.entre(2.4, 4.2); val fundo = s.entre(2.2, 3.4)
                        val pe = a + v * falta
                        falta += frente + s.entre(0.5, 2.0)
                        // Mais casas perto do largo; a segunda fileira e a ponta das ruas são ralas.
                        val longe = (pe - largo).tamanho / (h * 0.55)
                        if (!s.chance((if (fileira == 0) 1.05 else 0.4) - longe * (if (r == 0) 0.75 else 0.85))) continue
                        val c = pe + fora * (LARGURA_RUA / 2 + s.entre(0.4, 1.1) + fundo / 2 + fileira * 4.6)
                        val giro = s.entre(-0.08, 0.08)
                        val e = Ponto(v.x * cos(giro) - v.y * sen(giro), v.x * sen(giro) + v.y * cos(giro))
                        colocar(c, e, frente, fundo)
                    }
                    falta -= trecho
                }
            }
        }
    }

    private fun retangulo(c: Ponto, e: Ponto, a: Double, b: Double): List<Ponto> {
        val u = e * (a / 2); val v = e.lado() * (b / 2)
        return listOf(c - u - v, c + u - v, c + u + v, c - u + v)
    }

    private fun colocar(c: Ponto, e: Ponto, frente: Double, fundo: Double) {
        val folgada = retangulo(c, e, frente + 0.7, fundo + 0.7)
        if (folgada.any { it.x < 0.5 || it.y < 0.5 || it.x > w - 0.5 || it.y > h - 0.5 }) return
        val provas = folgada + c
        if (provas.any { p -> !longeDoRio(p, larguraRio / 2 + 0.6) || (p - largo).tamanho < RAIO_LARGO + 0.4 || ruas.any { distanciaALinha(p, it) < LARGURA_RUA / 2 + 0.15 } }) return
        // A rua não pode passar por dentro de uma casa comprida, entre os cantos.
        if (ruas.any { rua -> rua.any { q -> dentro(q, folgada) } }) return
        if (casas.any { tocam(it.cantos, folgada) }) return
        casas += Casa(retangulo(c, e, frente, fundo), c, e * (frente / 2))
    }

    private fun dentro(q: Ponto, p: List<Ponto>): Boolean {
        var sinal = 0
        for (i in p.indices) { val a = p[i]; val b = p[(i + 1) % p.size]; val k = (b.x - a.x) * (q.y - a.y) - (b.y - a.y) * (q.x - a.x); val g = if (k > 0) 1 else -1; if (sinal == 0) sinal = g else if (g != sinal) return false }
        return true
    }

    private fun plantar() {
        val floresta = OpcaoMapa.Floresta in pedido.opcoes
        val passo = 1.9
        var y = 0.6
        while (y < h) {
            var x = 0.6
            while (x < w) {
                val p = Ponto(x + s.entre(-0.7, 0.7), y + s.entre(-0.7, 0.7))
                val r = s.entre(0.65, 1.1)
                val beira = minOf(p.x, w - p.x, p.y, h - p.y) / (w * 0.5) // a mata fecha nas beiradas do mapa
                val densa = ruido.em(p.x / 11 + 40, p.y / 11 + 40) - beira * 0.35 > 0.36
                val sorteada = s.real()
                if ((if (floresta) (densa && sorteada < 0.9) || sorteada < 0.03 else sorteada < 0.035) &&
                    longeDoRio(p, larguraRio / 2 + r + 0.2) && (p - largo).tamanho > RAIO_LARGO + r && ruas.all { distanciaALinha(p, it) > LARGURA_RUA / 2 + r + 0.2 } &&
                    casas.all { c -> (c.centro - p).tamanho > 5 || c.cantos.indices.all { i -> distanciaAoTrecho(p, c.cantos[i], c.cantos[(i + 1) % 4]) > r + 0.25 } && !dentro(p, c.cantos) }
                ) arvores += Disco(p, r, Tinta.Copa, Tinta.Contorno, 0.12)
                x += passo
            }
            y += passo
        }
    }

    fun mapa(): Mapa {
        val t = ArrayList<Traco>()
        t += Area(listOf(listOf(Ponto(0.0, 0.0), Ponto(w.toDouble(), 0.0), Ponto(w.toDouble(), h.toDouble()), Ponto(0.0, h.toDouble()))), Tinta.Mato)
        val curvaRio = suavizar(rio, false, 2)
        if (rio.isNotEmpty()) { t += Linha(curvaRio, Tinta.Margem, larguraRio + 0.6); t += Linha(curvaRio, Tinta.Agua, larguraRio) }
        val curvas = ruas.map { suavizar(it, false, 2) }
        curvas.forEach { t += Linha(it, Tinta.Contorno, LARGURA_RUA + 0.3) }
        t += Disco(largo, RAIO_LARGO + 0.15, Tinta.Contorno)
        curvas.forEach { t += Linha(it, Tinta.Caminho, LARGURA_RUA) }
        t += Disco(largo, RAIO_LARGO, Tinta.Caminho)
        // A ponte: o pedaço da rua principal por cima do rio.
        if (rio.isNotEmpty()) {
            val ponte = curvas[0].filter { distanciaALinha(it, curvaRio) < larguraRio / 2 + 0.9 }
            if (ponte.size > 1) {
                t += Linha(ponte, Tinta.Contorno, LARGURA_RUA + 1.3); t += Linha(ponte, Tinta.Tronco, LARGURA_RUA + 0.9)
                for (i in 0 until ponte.size - 1) { val v = (ponte[i + 1] - ponte[i]).unitario().lado() * (LARGURA_RUA / 2 + 0.45); t += Linha(listOf(ponte[i] - v, ponte[i] + v), Tinta.Contorno, 0.12) }
            }
        }
        t += Disco(largo, 0.75, Tinta.Agua, Tinta.Contorno, 0.3)

        // Quem é o quê: as casas mais perto do largo ficam com os lugares importantes; o moinho, com a mais perto do rio.
        val porPerto = casas.indices.sortedBy { (casas[it].centro - largo).tamanho }
        val quantos = minOf(intArrayOf(5, 7, 9)[pedido.tamanho.ordinal], casas.size)
        val escolhidas = LinkedHashMap<Int, String>()
        val moinho = if (rio.isEmpty()) null else casas.indices.filter { distanciaALinha(casas[it].centro, rio) < larguraRio / 2 + 7 }.minByOrNull { distanciaALinha(casas[it].centro, rio) }
        val nomes = LUGARES.take(3) + s.embaralhar(LUGARES.drop(3))
        var i = 0
        // Uma sim, outra não, para os lugares não ficarem todos colados.
        porPerto.filterIndexed { k, c -> k % 2 == 0 && c != moinho }.take(quantos - if (moinho != null) 1 else 0).forEach { escolhidas[it] = nomes[i++ % nomes.size] }
        if (moinho != null) escolhidas[moinho] = "Moinho"
        casas.forEachIndexed { k, c ->
            t += Area(listOf(c.cantos), if (k in escolhidas) Tinta.TelhadoEspecial else Tinta.Telhado, Tinta.Contorno, 0.22)
            t += Linha(listOf(c.centro - c.frente, c.centro + c.frente), Tinta.Contorno, 0.12)
        }
        t += arvores
        val locais = listOf("Poço" to largo) + escolhidas.entries.sortedBy { (casas[it.key].centro - largo).tamanho }.map { it.value to casas[it.key].centro }
        return Mapa(pedido, w, h, 4, t, locais.mapIndexed { n, (nome, p) -> Local(n + 1, nome, p) })
    }

    companion object {
        const val LARGURA_RUA = 1.7
        const val RAIO_LARGO = 3.2
        private val MINIMO_CASAS = intArrayOf(16, 26, 44)
        private val LUGARES = listOf(
            "Taverna", "Templo", "Ferraria", "Casa do líder", "Armazém", "Estábulo", "Curandeira", "Padaria", "Carpintaria", "Costureira", "Casa do caçador", "Escola", "Olaria", "Celeiro",
        )
    }
}
