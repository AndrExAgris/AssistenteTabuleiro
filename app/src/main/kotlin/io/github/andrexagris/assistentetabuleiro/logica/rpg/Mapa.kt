package io.github.andrexagris.assistentetabuleiro.logica.rpg

/**
 * Sorte dos geradores de mapa (SplitMix64). Própria, e não a do Kotlin, porque o código de um mapa precisa dar o mesmo
 * mapa em qualquer celular e em qualquer versão futura do app: não mude nem a conta nem a ordem dos sorteios.
 */
class Sorte(private var estado: Long) {
    fun longo(): Long {
        estado += -0x61c8864680b583ebL
        var z = estado
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /** De 0 a [n] - 1. */
    fun ate(n: Int): Int = ((longo() ushr 33) % n).toInt()
    /** De [a] a [b], com os dois. */
    fun entre(a: Int, b: Int): Int = if (b <= a) a else a + ate(b - a + 1)
    /** De 0 (com) a 1 (sem). */
    fun real(): Double = (longo() ushr 11) * (1.0 / (1L shl 53))
    fun entre(a: Double, b: Double): Double = a + (b - a) * real()
    fun chance(p: Double): Boolean = real() < p
    fun <T> um(l: List<T>): T = l[ate(l.size)]
    fun <T> embaralhar(l: List<T>): List<T> = l.toMutableList().also { m -> for (i in m.lastIndex downTo 1) { val j = ate(i + 1); val t = m[i]; m[i] = m[j]; m[j] = t } }
}

/** Seno e cosseno iguais em todo aparelho (os de `Math` podem variar no último algarismo). */
internal fun sen(a: Double) = StrictMath.sin(a)
internal fun cos(a: Double) = StrictMath.cos(a)

/** Ruído suave de duas dimensões, de 0 a 1: valores sorteados numa grade, misturados entre os vizinhos. */
class Ruido(private val semente: Long) {
    private fun no(x: Int, y: Int) = Sorte(semente xor (x * 0x1f1f1f1fL) xor (y * 0x5f356495L shl 7)).real()
    private fun suave(t: Double) = t * t * (3 - 2 * t)
    fun em(x: Double, y: Double): Double {
        val xi = StrictMath.floor(x).toInt(); val yi = StrictMath.floor(y).toInt()
        val fx = suave(x - xi); val fy = suave(y - yi)
        val a = no(xi, yi) * (1 - fx) + no(xi + 1, yi) * fx
        val b = no(xi, yi + 1) * (1 - fx) + no(xi + 1, yi + 1) * fx
        return a * (1 - fy) + b * fy
    }
}

data class Ponto(val x: Double, val y: Double) {
    operator fun plus(o: Ponto) = Ponto(x + o.x, y + o.y)
    operator fun minus(o: Ponto) = Ponto(x - o.x, y - o.y)
    operator fun times(k: Double) = Ponto(x * k, y * k)
    val tamanho get() = StrictMath.sqrt(x * x + y * y)
    fun unitario() = tamanho.let { if (it < 1e-9) Ponto(1.0, 0.0) else Ponto(x / it, y / it) }
    /** Um quarto de volta. */
    fun lado() = Ponto(-y, x)
}

/** As cores do desenho; quem desenha escolhe o tom de cada uma. */
enum class Tinta { Rocha, Chao, Parede, Agua, Margem, Mato, Copa, Tronco, Caminho, Telhado, TelhadoEspecial, Contorno, Praca, Muralha }

sealed interface Traco
/** Área fechada. Com mais de um anel, os de dentro são buracos (par e ímpar). */
data class Area(val aneis: List<List<Ponto>>, val tinta: Tinta?, val contorno: Tinta? = null, val espessura: Double = 0.0) : Traco
data class Linha(val pontos: List<Ponto>, val tinta: Tinta, val espessura: Double) : Traco
data class Disco(val centro: Ponto, val raio: Double, val tinta: Tinta?, val contorno: Tinta? = null, val espessura: Double = 0.0) : Traco

/** Lugar numerado no mapa, com o nome na legenda. */
data class Local(val numero: Int, val nome: String, val em: Ponto)

/** Um mapa pronto, em unidades de [largura] × [altura]. A grade opcional tem quadrados de [grade] unidades. */
class Mapa(val pedido: PedidoMapa, val largura: Int, val altura: Int, val grade: Int, val tracos: List<Traco>, val locais: List<Local>, val entrada: Ponto? = null)

enum class TipoMapa(val nome: String, val opcoes: List<OpcaoMapa>) {
    Masmorra("Masmorra", emptyList()), Caverna("Caverna", emptyList()),
    Vila("Vila", listOf(OpcaoMapa.Rio, OpcaoMapa.Floresta)), Cidade("Cidade", listOf(OpcaoMapa.Praca, OpcaoMapa.Muralha, OpcaoMapa.Porto)),
}
enum class OpcaoMapa(val nome: String) { Rio("Rio"), Floresta("Floresta"), Praca("Praça"), Muralha("Muralha"), Porto("Porto") }
enum class TamanhoMapa(val nome: String) { Pequeno("Pequeno"), Medio("Médio"), Grande("Grande") }

/**
 * Tudo o que define um mapa. O [codigo] é isso num texto curto ("7KQ-2MX-9AB"): quem o digitar recebe o mesmo mapa.
 * São 45 bits em nove letras e números sem os que se confundem: versão, tipo, tamanho, opções, semente e conferência.
 */
data class PedidoMapa(val tipo: TipoMapa, val tamanho: TamanhoMapa, val opcoes: Set<OpcaoMapa>, val semente: Int) {
    val codigo: String
        get() {
            var v = VERSAO.toLong()
            v = (v shl 2) or tipo.ordinal.toLong()
            v = (v shl 2) or tamanho.ordinal.toLong()
            v = (v shl 3) or tipo.opcoes.foldIndexed(0L) { i, s, o -> if (o in opcoes) s or (1L shl i) else s }
            v = (v shl BITS_SEMENTE) or semente.toLong()
            v = (v shl 6) or conferencia(v)
            return List(9) { LETRAS[((v ushr (5 * (8 - it))) and 31).toInt()] }.joinToString("").chunked(3).joinToString("-")
        }

    companion object {
        /** Mude só se algum gerador mudar de resultado (e aí o código antigo precisa do gerador antigo). */
        private const val VERSAO = 1
        private const val BITS_SEMENTE = 28
        const val SEMENTES = 1 shl BITS_SEMENTE
        private const val LETRAS = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

        private fun conferencia(v: Long): Long = Sorte(v).longo() and 63

        /** O pedido de um código digitado (maiúsculas, traços e espaços não importam; O vale 0, I e L valem 1), ou null. */
        fun ler(codigo: String): PedidoMapa? {
            val limpo = codigo.uppercase().filter { it.isLetterOrDigit() }.map { when (it) { 'O' -> '0'; 'I', 'L' -> '1'; else -> it } }
            if (limpo.size != 9) return null
            var v = 0L
            limpo.forEach { c -> val k = LETRAS.indexOf(c); if (k < 0) return null; v = (v shl 5) or k.toLong() }
            val semConferencia = v ushr 6
            if (v and 63 != conferencia(semConferencia)) return null
            val semente = (semConferencia and (SEMENTES - 1L)).toInt()
            var r = semConferencia ushr BITS_SEMENTE
            val bits = (r and 7).toInt(); r = r ushr 3
            val tamanho = TamanhoMapa.entries.getOrNull((r and 3).toInt()) ?: return null; r = r ushr 2
            val tipo = TipoMapa.entries[(r and 3).toInt()]; r = r ushr 2
            if (r != VERSAO.toLong()) return null
            return PedidoMapa(tipo, tamanho, tipo.opcoes.filterIndexed { i, _ -> bits and (1 shl i) != 0 }.toSet(), semente)
        }
    }
}

fun gerarMapa(p: PedidoMapa): Mapa = when (p.tipo) {
    TipoMapa.Masmorra -> Masmorra(p).mapa()
    TipoMapa.Caverna -> Caverna(p).mapa()
    TipoMapa.Vila -> Vila(p).mapa()
    TipoMapa.Cidade -> Cidade(p).mapa()
}

// ---------------------------------------------------------------- Geometria

internal fun area(p: List<Ponto>): Double { var s = 0.0; for (i in p.indices) { val a = p[i]; val b = p[(i + 1) % p.size]; s += a.x * b.y - b.x * a.y }; return s / 2 }

internal fun centroide(p: List<Ponto>): Ponto {
    val a = area(p)
    if (a > -1e-9 && a < 1e-9) return p.reduce { s, q -> s + q } * (1.0 / p.size)
    var x = 0.0; var y = 0.0
    for (i in p.indices) { val u = p[i]; val v = p[(i + 1) % p.size]; val c = u.x * v.y - v.x * u.y; x += (u.x + v.x) * c; y += (u.y + v.y) * c }
    return Ponto(x / (6 * a), y / (6 * a))
}

/** A parte do polígono convexo [p] em que (q - [o]) · [n] <= 0. */
internal fun cortar(p: List<Ponto>, o: Ponto, n: Ponto): List<Ponto> {
    val r = ArrayList<Ponto>(p.size + 2)
    for (i in p.indices) {
        val a = p[i]; val b = p[(i + 1) % p.size]
        val da = (a.x - o.x) * n.x + (a.y - o.y) * n.y
        val db = (b.x - o.x) * n.x + (b.y - o.y) * n.y
        if (da <= 0) r += a
        if ((da < 0 && db > 0) || (da > 0 && db < 0)) { val t = da / (da - db); r += Ponto(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t) }
    }
    return r
}

/** O polígono convexo [p] com todos os lados [d] para dentro; vazio se não sobrar nada. */
internal fun encolher(p: List<Ponto>, d: Double): List<Ponto> {
    val sentido = if (area(p) > 0) 1.0 else -1.0
    var r = p
    for (i in p.indices) {
        val a = p[i]; val b = p[(i + 1) % p.size]
        if ((b - a).tamanho < 1e-6) continue
        val fora = (b - a).unitario().let { Ponto(it.y * sentido, -it.x * sentido) }
        r = cortar(r, a - fora * d, fora)
        if (r.size < 3) return emptyList()
    }
    return if (area(r).let { it < 0 && it > -0.05 || it in 0.0..0.05 }) emptyList() else r
}

internal fun distanciaAoTrecho(p: Ponto, a: Ponto, b: Ponto): Double {
    val d = b - a
    val q = d.x * d.x + d.y * d.y
    val t = if (q < 1e-12) 0.0 else (((p.x - a.x) * d.x + (p.y - a.y) * d.y) / q).coerceIn(0.0, 1.0)
    return (p - (a + d * t)).tamanho
}

internal fun distanciaALinha(p: Ponto, l: List<Ponto>): Double {
    var m = Double.MAX_VALUE
    for (i in 0 until l.size - 1) m = minOf(m, distanciaAoTrecho(p, l[i], l[i + 1]))
    return m
}

/** Os polígonos convexos [a] e [b] se tocam? (eixos separadores) */
internal fun tocam(a: List<Ponto>, b: List<Ponto>): Boolean {
    for (p in listOf(a, b)) for (i in p.indices) {
        val n = (p[(i + 1) % p.size] - p[i]).lado()
        fun faixa(q: List<Ponto>): Pair<Double, Double> { var lo = Double.MAX_VALUE; var hi = -Double.MAX_VALUE; q.forEach { val v = it.x * n.x + it.y * n.y; if (v < lo) lo = v; if (v > hi) hi = v }; return lo to hi }
        val (a0, a1) = faixa(a); val (b0, b1) = faixa(b)
        if (a1 < b0 || b1 < a0) return false
    }
    return true
}

/** Suaviza cortando os cantos (Chaikin). */
internal fun suavizar(l: List<Ponto>, fechada: Boolean, vezes: Int): List<Ponto> {
    var r = l
    repeat(vezes) {
        if (r.size < 3) return r
        val n = ArrayList<Ponto>(r.size * 2)
        if (!fechada) n += r.first()
        for (i in 0 until if (fechada) r.size else r.size - 1) { val a = r[i]; val b = r[(i + 1) % r.size]; n += a * 0.75 + b * 0.25; n += a * 0.25 + b * 0.75 }
        if (!fechada) n += r.last()
        r = n
    }
    return r
}
