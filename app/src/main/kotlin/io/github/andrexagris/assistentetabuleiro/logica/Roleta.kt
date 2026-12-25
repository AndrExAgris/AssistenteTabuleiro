package io.github.andrexagris.assistentetabuleiro.logica

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Roleta: um anel parado, com um arco por item (todos iguais), e uma seta que gira no meio. O arco 0 fica centrado no
 * alto e os outros seguem no sentido horário. O ângulo da seta é em graus acumulados: 0 aponta para cima.
 *
 * O resultado é sorteado antes de girar (cada item tem a mesma chance) e a animação só leva a seta até o meio do arco.
 */
object Roleta {
    const val MAX_ITENS = 200
    /** Acima disto somem os círculos dos jogadores. */
    const val MAX_COM_CIRCULO = 8
    /** Acima disto somem também as etiquetas: só o item apontado aparece, em texto grande. */
    const val MAX_COM_ETIQUETA = 16

    /** Item apontado pela seta no ângulo [graus]. */
    fun itemNaSeta(graus: Float, n: Int): Int {
        if (n <= 1) return 0
        val volta = ((graus % 360f) + 360f) % 360f
        return round(volta / (360f / n)).toInt() % n
    }

    /** Ângulo final da seta no meio do arco [alvo], com pelo menos [voltas] voltas a partir de [atual]. */
    fun anguloFinal(atual: Float, alvo: Int, n: Int, voltas: Int): Float {
        val base = atual + voltas * 360f
        val resto = ((alvo * 360f / n - base) % 360f + 360f) % 360f
        return base + resto
    }

    /** Números de [de] a [ate] (no máximo [MAX_ITENS]); vazio se a faixa for inválida ou grande demais. */
    fun numeros(de: Int, ate: Int): List<String> =
        if (ate < de || ate.toLong() - de + 1 > MAX_ITENS) emptyList() else (de..ate).map { it.toString() }

    private val RARAS = setOf('K', 'W', 'Y', 'X', 'Q')

    fun letras(semRaras: Boolean): List<String> = ('A'..'Z').filter { !semRaras || it !in RARAS }.map { it.toString() }

    /** Lugar de um item, em relação ao centro do anel: a etiqueta (centro e largura) e o centro do círculo. */
    data class Lugar(val x: Float, val y: Float, val largura: Float, val circuloX: Float, val circuloY: Float)

    /**
     * Onde vão as etiquetas (centradas na faixa do anel, sempre em pé) e os círculos (logo abaixo delas, na direção do
     * centro). [naturais] é a largura que cada nome pede; quem encosta em outra etiqueta ou empurra o próprio círculo para
     * cima da seta ([raioSeta]) vai encolhendo, só ele, até caber. Nada sai do desenho ([metadeX] e [metadeY] do centro).
     */
    fun disposicao(
        naturais: List<Float>, larguraMax: Float, altura: Float, metadeX: Float, metadeY: Float, raioFora: Float, raioDentro: Float, raioCirculo: Float, raioSeta: Float, folga: Float,
    ): List<Lugar> {
        val n = naturais.size
        val larguras = FloatArray(n) { min(naturais[it], larguraMax) }
        val passo = maxOf(1f, larguraMax * 0.03f)
        while (true) {
            val lugares = List(n) { k -> lugar(k, n, larguras[k], altura, metadeX, metadeY, (raioFora + raioDentro) / 2, raioDentro, raioCirculo, folga) }
            val apertados = BooleanArray(n)
            lugares.forEachIndexed { i, a ->
                if (raioCirculo > 0f && hypot(a.circuloX, a.circuloY) < raioSeta + raioCirculo) apertados[i] = true
                for (j in i + 1 until n) if (encostam(a, lugares[j], altura, folga)) apertados[if (larguras[i] > larguras[j]) i else j] = true
            }
            var mudou = false
            apertados.forEachIndexed { k, sim -> if (sim && larguras[k] > altura) { larguras[k] = maxOf(altura, larguras[k] - passo); mudou = true } }
            if (!mudou) return lugares
        }
    }

    private fun encostam(a: Lugar, b: Lugar, altura: Float, folga: Float) =
        abs(a.x - b.x) < (a.largura + b.largura) / 2 + folga && abs(a.y - b.y) < altura + folga

    private fun lugar(k: Int, n: Int, largura: Float, altura: Float, metadeX: Float, metadeY: Float, raioFaixa: Float, raioDentro: Float, raioCirculo: Float, folga: Float): Lugar {
        val a = 2 * PI * k / n
        val dx = sin(a).toFloat(); val dy = -cos(a).toFloat()
        val x = (dx * raioFaixa).coerceIn(-metadeX + largura / 2, metadeX - largura / 2)
        val y = (dy * raioFaixa).coerceIn(-metadeY + altura / 2, metadeY - altura / 2)
        // O círculo começa encostado na borda de dentro da faixa e vai para o centro até sair de baixo da etiqueta.
        var r = raioDentro - raioCirculo - folga
        while (r > 0) {
            val fx = maxOf(0f, abs(dx * r - x) - largura / 2); val fy = maxOf(0f, abs(dy * r - y) - altura / 2)
            if (sqrt(fx * fx + fy * fy) >= raioCirculo + folga) break
            r -= 1f
        }
        return Lugar(x, y, largura, dx * maxOf(r, 0f), dy * maxOf(r, 0f))
    }
}

/**
 * Reconhece o balançar do celular pelo acelerômetro: três puxões fortes em menos de um segundo. Andar com ele no bolso ou
 * largá-lo na mesa não chega a isso; depois de valer, espera um pouco para o mesmo balançar não contar duas vezes.
 */
class DetectorBalanco {
    private var puxoes = 0
    private var primeiro = 0L
    private var ultimo = -1_000L
    private var valeu = -10_000L

    /** Uma leitura em m/s² com a hora em ms; true quando o balançar se completa. */
    fun ler(x: Float, y: Float, z: Float, ms: Long): Boolean {
        if (abs(sqrt(x * x + y * y + z * z) - 9.81f) < FORCA || ms - ultimo < 80 || ms - valeu < 1_500) return false
        if (puxoes == 0 || ms - primeiro > 1_000) { puxoes = 0; primeiro = ms }
        puxoes++
        ultimo = ms
        if (puxoes < 3) return false
        puxoes = 0
        valeu = ms
        return true
    }

    private companion object { const val FORCA = 9f }
}
