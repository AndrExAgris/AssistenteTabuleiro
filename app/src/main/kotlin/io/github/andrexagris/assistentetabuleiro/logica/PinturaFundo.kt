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

    /** [porQuantidade]: há um conjunto de mapas para cada número de cores (de 1 a 5). */
    enum class Estilo(val arquivo: String, val porQuantidade: Boolean) {
        Marmore("marmore", true), Atmosfera("atmosfera", true), Vitral("vitral", false), Fluido("fluido", true),
    }

    /** Nome do mapa (sem a extensão) em assets/fundos. */
    fun arquivo(estilo: Estilo, nCores: Int, variacao: Int) =
        if (estilo.porQuantidade) "${estilo.arquivo}_n${nCores.coerceIn(1, 5)}_$variacao" else "${estilo.arquivo}_$variacao"

    /** [canais]: os canais do mapa, cada um com o mesmo número de valores de 0 a 255. Devolve os pixels 0xFFRRGGBB. */
    fun pintar(estilo: Estilo, canais: List<IntArray>, principais: List<Int>, apoios: List<Int>): IntArray {
        require(principais.isNotEmpty() && principais.size == apoios.size)
        val p = principais.map(::rgb)
        val a = apoios.map(::rgb)
        return when (estilo) {
            Estilo.Marmore -> marmore(canais, p, a)
            Estilo.Atmosfera -> atmosfera(canais, p, a)
            Estilo.Vitral -> vitral(canais, p, a)
            Estilo.Fluido -> fluido(canais, p, a)
        }
    }

    // ---------------------------------------------------------------- cores (r, g, b de 0 a 1)

    private fun rgb(c: Int) = floatArrayOf(((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f)

    private fun mix(x: FloatArray, y: FloatArray, t: Float) =
        floatArrayOf(x[0] + (y[0] - x[0]) * t, x[1] + (y[1] - x[1]) * t, x[2] + (y[2] - x[2]) * t)

    /** Multiplica a cor (até o branco). */
    private fun vezes(x: FloatArray, k: Float) =
        floatArrayOf((x[0] * k).coerceAtMost(1f), (x[1] * k).coerceAtMost(1f), (x[2] * k).coerceAtMost(1f))

    /** Clareia na direção do branco sem perder o tom ("screen"). */
    private fun claro(x: FloatArray, k: Float) = floatArrayOf(1 - (1 - x[0]) * (1 - k), 1 - (1 - x[1]) * (1 - k), 1 - (1 - x[2]) * (1 - k))

    private fun argb(c: FloatArray): Int {
        fun b(v: Float) = (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        return (0xFF shl 24) or (b(c[0]) shl 16) or (b(c[1]) shl 8) or b(c[2])
    }

    private fun smoothstep(a: Float, b: Float, x: Float): Float {
        val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }

    /** As duas cores de um pixel, empacotadas no 1º canal como 10 * (5 * cor1 + cor2). */
    private fun cor1(v: Int, n: Int) = (v / 10 / 5).coerceAtMost(n - 1)
    private fun cor2(v: Int, n: Int) = (v / 10 % 5).coerceAtMost(n - 1)

    /** Tinta, vidro ou fumaça de uma cor: a principal; a quase preta é puxada para o apoio, senão some no escuro. */
    private fun viva(p: FloatArray, a: FloatArray) = if (luminancia(argb(p)) < 0.03f) mix(p, a, 0.35f) else p

    private val BRANCO_VEIO = floatArrayOf(0.96f, 0.95f, 0.92f)
    private val CHUMBO = floatArrayOf(0.10f, 0.095f, 0.11f)

    /**
     * Tinta marmorizada (óleo e água): cada faixa na sua cor, com borda suave de poucos pixels; o tom em camadas
     * (escurece até a metade ou clareia para o apoio) e veios finos claros ou escuros nas divisas.
     */
    private fun marmore(canais: List<IntArray>, p: List<FloatArray>, a: List<FloatArray>): IntArray {
        val (cores, tom, divisa, veio) = canais
        val n = p.size
        return IntArray(cores.size) {
            val i1 = cor1(cores[it], n)
            val i2 = cor2(cores[it], n)
            val m = 0.5f + 0.5f * smoothstep(0f, 1f, divisa[it] / 255f)
            val base = mix(p[i2], p[i1], m)
            val t = tom[it] / 255f
            var c = if (t < 0.5f) mix(base, vezes(base, 0.5f), (0.5f - t) * 2 * 0.75f) else mix(base, mix(a[i2], a[i1], m), (t - 0.5f) * 2 * 0.6f)
            val v = veio[it] / 255f
            c = if (v > 0.5f) mix(c, BRANCO_VEIO, (v - 0.5f) * 2 * 0.85f) else mix(c, vezes(c, 0.18f), (0.5f - v) * 2 * 0.85f)
            argb(c)
        }
    }

    /**
     * Atmosférico (bombas de fumaça): fundo preto; cada nuvem na sua cor, escurecendo nas reentrâncias e clareando
     * nos topos sem perder a saturação; na divisa, até metade da cor vizinha.
     */
    private fun atmosfera(canais: List<IntArray>, p: List<FloatArray>, a: List<FloatArray>): IntArray {
        val (cores, luz, mistura) = canais
        val n = p.size
        val f = p.indices.map { viva(p[it], a[it]) }
        return IntArray(cores.size) {
            val base = mix(f[cor1(cores[it], n)], f[cor2(cores[it], n)], mistura[it] / 255f * 0.5f)
            val b = luz[it] / 255f
            argb(
                if (b < 0.55f) vezes(base, (b / 0.55f).toDouble().pow(1.3).toFloat())
                else mix(base, claro(vezes(base, 1.25f), 0.30f), (b - 0.55f) / 0.45f),
            )
        }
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
        val l = largura.coerceIn(0.001f, 1f)
        return k to smoothstep(0.5f - l / 2, 0.5f + l / 2, x - k)
    }

    /**
     * Vitral iluminado por trás: a cor da peça sai do degradê de zonas (com uma cor, tons dela do escuro ao claro);
     * cada peça muda brilho e saturação (vidros de espessuras diferentes), a luz de dentro dá manchas e estrias, e o
     * chumbo fica por cima.
     */
    private fun vitral(canais: List<IntArray>, p: List<FloatArray>, a: List<FloatArray>): IntArray {
        val (posicao, propria, luz, vidro) = canais
        val vivas = p.indices.map { viva(p[it], a[it]) }
        val cores = if (p.size == 1) listOf(vezes(vivas[0], 0.55f), vivas[0], mix(vivas[0], a[0], 0.5f)) else vivas
        // A cor de cada valor de posição não muda de pixel para pixel: uma tabela de 256.
        val porPosicao = Array(256) { v ->
            val (k, w) = rampa(v / 255f, cores, 0.6f)
            if (cores.size == 1) cores[0] else mix(cores[k], cores[k + 1], w)
        }
        return IntArray(posicao.size) {
            val pr = propria[it] / 255f
            var c = porPosicao[posicao[it]]
            val sat = 0.65f + 0.6f * ((pr * 7.31f) % 1f)
            val cinza = luminancia(argb(c))
            c = mix(floatArrayOf(cinza, cinza, cinza), c, sat)
            val l = luz[it] / 255f
            c = vezes(c, (0.30f + 0.95f * l) * (0.78f + 0.45f * pr))
            c = mix(c, claro(c, 0.5f), ((l - 0.72f) / 0.28f).coerceIn(0f, 1f) * 0.6f)
            argb(mix(CHUMBO, c, vidro[it] / 255f))
        }
    }

    /**
     * Fluido (o mesmo desenho do shader da v0.6.0): em cada região, tinta em três tons (escuro, principal e um clarão
     * puxado para o apoio), misturada com a vizinha perto da divisa.
     */
    private fun fluido(canais: List<IntArray>, p: List<FloatArray>, a: List<FloatArray>): IntArray {
        val (regioes, tinta, divisa) = canais
        val n = p.size
        return IntArray(regioes.size) {
            val i1 = cor1(regioes[it], n)
            val i2 = cor2(regioes[it], n)
            val f = tinta[it] / 255f
            val mistura = 0.5f + 0.5f * smoothstep(0f, 1f, divisa[it] / 255f)
            val b = mix(p[i2], p[i1], mistura)
            val clarao = mix(b, mix(a[i2], a[i1], mistura), 0.75f)
            val c1 = mix(vezes(b, 0.55f), b, smoothstep(0.30f, 0.48f, f))
            argb(mix(c1, clarao, smoothstep(0.58f, 0.78f, f)))
        }
    }

    /** Canal sRGB (0 a 255) para linear. */
    private fun linear(v: Int): Float {
        val s = v / 255f
        return if (s <= 0.04045f) s / 12.92f else ((s + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }

    private val TABELA_LIN = FloatArray(256) { linear(it) }

    /** Luminosidade relativa (WCAG) de uma cor 0xRRGGBB. */
    fun luminancia(c: Int): Float =
        0.2126f * TABELA_LIN[(c shr 16) and 255] + 0.7152f * TABELA_LIN[(c shr 8) and 255] + 0.0722f * TABELA_LIN[c and 255]
}
