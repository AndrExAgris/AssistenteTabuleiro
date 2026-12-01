package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.andrexagris.assistentetabuleiro.logica.CoresDeck
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Cores das manas do Magic. São cores do jogo (identidade de cor dos decks), não da interface, por isso ficam fora
 * do Open Design: é a única exceção do app à regra de não escrever cores à mão.
 *
 * Cada mana tem três tons vivos, como tinta num balde ainda não misturada: o tom principal, um mais claro e um mais
 * escuro, puxados para matizes vizinhos (no verde, manchas amareladas e outras amarronzadas). O preto é um roxo bem
 * escuro, para não sumir no tema escuro.
 */
data class TonsMana(val escuro: Color, val base: Color, val claro: Color)

fun tonsMana(c: CorMagic): TonsMana = when (c) {
    CorMagic.W -> TonsMana(Color(0xFFC9B27A), Color(0xFFEADDB2), Color(0xFFFFF6DA))
    CorMagic.U -> TonsMana(Color(0xFF0E3F86), Color(0xFF1D6FCB), Color(0xFF3FB0E8))
    CorMagic.B -> TonsMana(Color(0xFF1A1026), Color(0xFF3A2752), Color(0xFF66407F))
    CorMagic.R -> TonsMana(Color(0xFF8A1420), Color(0xFFD32F2A), Color(0xFFF2832B))
    CorMagic.G -> TonsMana(Color(0xFF5B4A1E), Color(0xFF238A43), Color(0xFF93C33A))
    CorMagic.C -> TonsMana(Color(0xFF55595F), Color(0xFF8E9298), Color(0xFFC6CACF))
}

/** Cor "chapada" de cada mana (símbolos de mana, pontos de cor). */
fun corMana(c: CorMagic): Color = tonsMana(c).base

/** Texto do bloco: decide pela luminância média das cores do deck; a sombra do outro tom garante o contraste. */
fun textoDoDeck(cores: Set<CorMagic>): Color {
    val ordem = CoresDeck.combinacao(cores).ordem.map(::corMana)
    val media = ordem.map { it.luminance() }.average()
    return if (media > 0.40) Color(0xFF14181C) else Color(0xFFFFFFFF)
}

fun sombraDoTexto(texto: Color): Color = if (texto.luminance() > 0.5f) Color(0xB3000000) else Color(0x99FFFFFF)

/**
 * Fundo de tinta do bloco. Enquanto a imagem é calculada (alguns milissegundos, fora da tela principal) aparece um
 * degradê simples com as mesmas cores. Depois é só uma imagem parada: nada é redesenhado sem toque.
 */
@Composable
fun FundoTinta(cores: Set<CorMagic>, semente: Int) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val densidade = LocalDensity.current
        val wPx = with(densidade) { maxWidth.roundToPx() }
        val hPx = with(densidade) { maxHeight.roundToPx() }
        val ordem = CoresDeck.combinacao(cores).ordem
        val imagem by produceState<ImageBitmap?>(null, ordem, semente, wPx, hPx) {
            value = if (wPx <= 0 || hPx <= 0) null else withContext(Dispatchers.Default) { Tinta.pintar(ordem.map(::tonsMana), semente, wPx, hPx) }
        }
        Canvas(Modifier.fillMaxSize()) {
            val img = imagem
            if (img == null) {
                val base = ordem.map(::corMana)
                drawRect(if (base.size == 1) Brush.linearGradient(listOf(base[0], base[0])) else Brush.horizontalGradient(base))
            } else {
                drawImage(img, srcSize = IntSize(img.width, img.height), dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Low)
            }
        }
    }
}

/**
 * "Tinta não totalmente misturada": ruído com distorção do domínio (domain warping) dá ondas e redemoinhos; o valor
 * do ruído escolhe entre os três tons de cada mana. Com várias cores, um degradê ao longo do bloco (na ordem do nome
 * da combinação) passa de uma tinta para a outra, também torcido pelo ruído, como cores se misturando no balde.
 * Calculado em 1/4 da resolução e ampliado com filtro: as manchas são suaves, então não perde nada.
 */
object Tinta {
    private const val ESCALA = 4

    fun pintar(tons: List<TonsMana>, semente: Int, wPx: Int, hPx: Int): ImageBitmap {
        val w = maxOf(8, wPx / ESCALA)
        val h = maxOf(8, hPx / ESCALA)
        val px = IntArray(w * h)
        val curto = minOf(w, h).toFloat()
        val ruido = Ruido(semente)
        val n = tons.size
        for (y in 0 until h) for (x in 0 until w) {
            // Coordenadas em "unidades de mancha": cerca de 2,5 manchas no lado mais curto do bloco.
            val u = x / curto * 2.5f
            val v = y / curto * 2.5f
            val qx = ruido.fbm(u, v)
            val qy = ruido.fbm(u + 5.2f, v + 1.3f)
            val f = ruido.fbm(u + 3.5f * qx, v + 3.5f * qy)
            val cor = if (n == 1) rampa(tons[0], f) else {
                // Posição ao longo do degradê, torcida pelo ruído (as cores invadem umas às outras em ondas).
                val t = (x.toFloat() / (w - 1) + (qx - 0.5f) * 0.55f + (qy - 0.5f) * 0.25f).coerceIn(0f, 1f)
                val s = t * (n - 1)
                val k = floor(s).toInt().coerceIn(0, n - 2)
                val mistura = suave(0.2f, 0.8f, s - k)
                misturar(rampa(tons[k], f), rampa(tons[k + 1], f), mistura)
            }
            px[y * w + x] = cor
        }
        val bmp = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
        return bmp.asImageBitmap()
    }

    /** Três tons: escuro nas partes baixas do ruído, base no meio e claro nas altas, com bordas macias. */
    private fun rampa(t: TonsMana, f: Float): Int {
        val a = suave(0.30f, 0.48f, f)
        val b = suave(0.56f, 0.74f, f)
        val c1 = misturar(argb(t.escuro), argb(t.base), a)
        return misturar(c1, argb(t.claro), b)
    }

    private fun argb(c: Color): Int {
        val r = (c.red * 255).roundToInt(); val g = (c.green * 255).roundToInt(); val b = (c.blue * 255).roundToInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun misturar(a: Int, b: Int, t: Float): Int {
        val r = ((a shr 16 and 255) * (1 - t) + (b shr 16 and 255) * t).roundToInt()
        val g = ((a shr 8 and 255) * (1 - t) + (b shr 8 and 255) * t).roundToInt()
        val bl = ((a and 255) * (1 - t) + (b and 255) * t).roundToInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }

    private fun suave(a: Float, b: Float, x: Float): Float {
        val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }
}

/** Ruído de valor 2D com interpolação suave e soma de oitavas (fbm), determinístico pela semente. */
class Ruido(semente: Int) {
    private val perm = IntArray(512).also { p ->
        val base = (0 until 256).toMutableList().also { it.shuffle(kotlin.random.Random(semente)) }
        for (i in 0 until 512) p[i] = base[i and 255]
    }
    private val valores = FloatArray(256) { kotlin.random.Random(semente * 31 + it).nextFloat() }

    private fun valor(ix: Int, iy: Int): Float = valores[perm[(perm[ix and 255] + iy) and 511] and 255]

    fun ruido(x: Float, y: Float): Float {
        val x0 = floor(x).toInt(); val y0 = floor(y).toInt()
        val fx = x - x0; val fy = y - y0
        val sx = fx * fx * (3 - 2 * fx); val sy = fy * fy * (3 - 2 * fy)
        val a = valor(x0, y0); val b = valor(x0 + 1, y0)
        val c = valor(x0, y0 + 1); val d = valor(x0 + 1, y0 + 1)
        return (a + (b - a) * sx) + ((c + (d - c) * sx) - (a + (b - a) * sx)) * sy
    }

    /** Quatro oitavas; resultado entre 0 e 1. */
    fun fbm(x: Float, y: Float): Float {
        var soma = 0f; var amp = 0.5f; var fx = x; var fy = y
        repeat(4) {
            soma += amp * ruido(fx, fy)
            fx = fx * 2.02f + 17.1f; fy = fy * 2.03f + 9.7f
            amp *= 0.5f
        }
        return soma / 0.9375f
    }
}

