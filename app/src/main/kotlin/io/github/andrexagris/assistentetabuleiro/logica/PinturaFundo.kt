package io.github.andrexagris.assistentetabuleiro.logica

import kotlin.math.floor
import kotlin.math.pow

/**
 * Pinta os mapas em tons de cinza dos fundos do Magic (gerados por ferramentas/gerar_fundos.py) com as cores do deck.
 * Roda uma vez por estilo e cores; o resultado é guardado como imagem parada. Código puro: as cores entram e saem
 * como 0xRRGGBB e os canais do mapa como valores de 0 a 255.
 *
 * Os canais de cada estilo estão descritos no gerador. [principais] e [apoios] vêm na ordem do nome da combinação.
 */
object PinturaFundo {

    enum class Estilo(val arquivo: String, val porQuantidade: Boolean = false) {
        Marmore("marmore"), Atmosfera("atmosfera"), Vitral("vitral"), Fluido("fluido", porQuantidade = true),
    }

    /** Nome do mapa (sem a extensão) em assets/fundos. */
    fun arquivo(estilo: Estilo, nCores: Int, variacao: Int) =
        if (estilo.porQuantidade) "${estilo.arquivo}_n${nCores.coerceIn(1, 5)}_$variacao" else "${estilo.arquivo}_$variacao"

    /** Pixels pintados (0xFFRRGGBB) e a luminosidade relativa média deles (0 = preto, 1 = branco). */
    class Resultado(val pixels: IntArray, val luminancia: Float)

    /** [canais]: os canais do mapa, cada um com [n] valores de 0 a 255. */
    fun pintar(estilo: Estilo, canais: List<IntArray>, principais: List<Int>, apoios: List<Int>): Resultado {
        require(principais.isNotEmpty() && principais.size == apoios.size)
        val p = principais.map(::rgb)
        val a = apoios.map(::rgb)
        val pixels = when (estilo) {
            Estilo.Marmore -> porTabela(canais[0], canais[1], tabelaMarmore(p, a))
            Estilo.Atmosfera -> porTabela(canais[0], canais[1], tabelaAtmosfera(p, a))
            Estilo.Vitral -> vitral(canais, p, a)
            Estilo.Fluido -> fluido(canais, p, a)
        }
        return Resultado(pixels, luminanciaMedia(pixels))
    }

    // ---------------------------------------------------------------- cores (r, g, b de 0 a 1)

    private fun rgb(c: Int) = floatArrayOf(((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f)

    private fun mix(x: FloatArray, y: FloatArray, t: Float) =
        floatArrayOf(x[0] + (y[0] - x[0]) * t, x[1] + (y[1] - x[1]) * t, x[2] + (y[2] - x[2]) * t)

    private fun vezes(x: FloatArray, k: Float) = floatArrayOf(x[0] * k, x[1] * k, x[2] * k)

    private fun argb(c: FloatArray): Int {
        fun b(v: Float) = (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        return (0xFF shl 24) or (b(c[0]) shl 16) or (b(c[1]) shl 8) or b(c[2])
    }

    private fun smoothstep(a: Float, b: Float, x: Float): Float {
        val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }

    /**
     * Rampa de cores: [cores] distribuídas por igual de 0 a 1 (cada uma no centro da sua faixa), com transição suave
     * de largura [largura] (0 = corte seco, 1 = degradê contínuo) entre vizinhas. Devolve a cor e o peso da transição.
     */
    fun rampa(v: Float, cores: List<FloatArray>, largura: Float): Pair<Int, Float> {
        val n = cores.size
        if (n == 1) return 0 to 0f
        val x = v * n - 0.5f
        if (x <= 0f) return 0 to 0f
        if (x >= n - 1) return n - 2 to 1f
        val k = floor(x).toInt()
        val t = x - k
        val l = largura.coerceIn(0.001f, 1f)
        return k to smoothstep(0.5f - l / 2, 0.5f + l / 2, t)
    }

    private fun naRampa(v: Float, cores: List<FloatArray>, largura: Float): FloatArray {
        if (cores.size == 1) return cores[0]
        val (k, w) = rampa(v, cores, largura)
        return mix(cores[k], cores[k + 1], w)
    }

    /** Escurece (g < 0,5) ou clareia na direção do [claro] (g > 0,5). */
    private fun luz(c: FloatArray, claro: FloatArray, g: Float, escurecer: Float, clarear: Float) =
        if (g < 0.5f) mix(c, vezes(c, 0.45f), (0.5f - g) * 2 * escurecer) else mix(c, claro, (g - 0.5f) * 2 * clarear)

    private fun porTabela(campo: IntArray, luz: IntArray, tabela: IntArray) = IntArray(campo.size) { tabela[(campo[it] shl 8) or luz[it]] }

    /** Tabela 256 x 256 (campo x luz) → cor: o mapa inteiro é pintado com uma consulta por pixel. */
    private fun tabela(f: (Float, Float) -> FloatArray) = IntArray(65536) { f((it shr 8) / 255f, (it and 255) / 255f).let(::argb) }

    /** Mármore: faixas de cor com transição curta (veios), sombra nos redemoinhos e veios claros. */
    private fun tabelaMarmore(p: List<FloatArray>, a: List<FloatArray>): IntArray {
        // Com uma cor só, a rampa vai do escuro ao principal e a um claro puxado para o apoio.
        val cores = if (p.size == 1) listOf(vezes(p[0], 0.62f), p[0], mix(p[0], a[0], 0.55f)) else p
        val claros = if (p.size == 1) List(3) { a[0] } else a
        return tabela { v, g -> luz(naRampa(v, cores, 0.45f), naRampa(v, claros, 0.45f), g, 0.45f, 0.55f) }
    }

    /** Atmosférico: degradê contínuo entre as cores, um pouco puxadas para o apoio, e luz fraca (névoa). */
    private fun tabelaAtmosfera(p: List<FloatArray>, a: List<FloatArray>): IntArray {
        val suaves = p.indices.map { mix(p[it], a[it], 0.22f) }
        val cores = if (p.size == 1) listOf(suaves[0], mix(p[0], a[0], 0.55f)) else suaves
        val claros = if (p.size == 1) List(2) { a[0] } else a
        return tabela { v, g -> luz(naRampa(v, cores, 1f), naRampa(v, claros, 1f), g, 0.30f, 0.30f) }
    }

    /** Chumbo do vitral. */
    private val CHUMBO = floatArrayOf(0.10f, 0.095f, 0.11f)

    /** Vitral: cada célula na sua cor (corte seco), com o tom dela, e o chumbo por cima. */
    private fun vitral(canais: List<IntArray>, p: List<FloatArray>, a: List<FloatArray>): IntArray {
        val vidro = tabela { v, g ->
            val k = (v * p.size).toInt().coerceIn(0, p.size - 1)
            luz(p[k], a[k], g, 0.55f, 0.50f)
        }
        val chumbo = argb(CHUMBO)
        val (campo, tom, cobertura) = canais
        return IntArray(campo.size) {
            val c = vidro[(campo[it] shl 8) or tom[it]]
            val t = cobertura[it]
            if (t >= 255) c else misturarArgb(chumbo, c, t)
        }
    }

    private fun misturarArgb(x: Int, y: Int, t255: Int): Int {
        fun canal(s: Int) = (((x shr s) and 255) * (255 - t255) + ((y shr s) and 255) * t255 + 127) / 255
        return (0xFF shl 24) or (canal(16) shl 16) or (canal(8) shl 8) or canal(0)
    }

    /**
     * Fluido (o mesmo desenho do shader da v0.6.0): em cada região, tinta em três tons (escuro, principal e um clarão
     * puxado para o apoio), misturada com a vizinha perto da divisa.
     */
    private fun fluido(canais: List<IntArray>, p: List<FloatArray>, a: List<FloatArray>): IntArray {
        val (regioes, tinta, divisa) = canais
        val n = p.size
        return IntArray(regioes.size) {
            val r = regioes[it] / 10
            val i1 = (r / 5).coerceAtMost(n - 1)
            val i2 = (r % 5).coerceAtMost(n - 1)
            val f = tinta[it] / 255f
            val mistura = 0.5f + 0.5f * smoothstep(0f, 1f, divisa[it] / 255f)
            val b = mix(p[i2], p[i1], mistura)
            val clarao = mix(b, mix(a[i2], a[i1], mistura), 0.75f)
            val c1 = mix(vezes(b, 0.55f), b, smoothstep(0.30f, 0.48f, f))
            argb(mix(c1, clarao, smoothstep(0.58f, 0.78f, f)))
        }
    }

    // ---------------------------------------------------------------- contraste

    /** Canal sRGB (0 a 255) para linear. */
    private fun linear(v: Int): Float {
        val s = v / 255f
        return if (s <= 0.04045f) s / 12.92f else ((s + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }

    private val TABELA_LIN = FloatArray(256) { linear(it) }

    /** Luminosidade relativa (WCAG) de uma cor 0xRRGGBB. */
    fun luminancia(c: Int): Float =
        0.2126f * TABELA_LIN[(c shr 16) and 255] + 0.7152f * TABELA_LIN[(c shr 8) and 255] + 0.0722f * TABELA_LIN[c and 255]

    /** Média da luminosidade relativa dos pixels (amostrando um a cada [passo]). */
    fun luminanciaMedia(pixels: IntArray, passo: Int = 7): Float {
        if (pixels.isEmpty()) return 0f
        var soma = 0.0
        var n = 0
        var i = 0
        while (i < pixels.size) {
            soma += luminancia(pixels[i])
            n++
            i += passo
        }
        return (soma / n).toFloat()
    }

    /**
     * Luminosidade média do estilo Liso. Uma cor: o fundo no tom de apoio com o símbolo grande na cor principal
     * (uns 22% da área). Várias: o degradê diagonal, com peso maior no meio (a diagonal atravessa mais área ali).
     */
    fun luminanciaLiso(principais: List<Int>, apoios: List<Int>): Float {
        if (principais.size == 1) return 0.78f * luminancia(apoios[0]) + 0.22f * luminancia(principais[0])
        val p = principais.map(::rgb)
        var soma = 0f
        var pesos = 0f
        for (k in 0..64) {
            val t = k / 64f
            val x = t * (p.size - 1)
            val i = floor(x).toInt().coerceAtMost(p.size - 2)
            val peso = 1.05f - kotlin.math.abs(2 * t - 1)
            soma += peso * luminancia(argb(mix(p[i], p[i + 1], x - i)))
            pesos += peso
        }
        return soma / pesos
    }

    /** Texto branco ou preto, o que tiver mais contraste (razão de contraste da WCAG) com a luminosidade [l]. */
    fun textoBranco(l: Float): Boolean = 1.05f / (l + 0.05f) >= (l + 0.05f) / 0.05f
}
