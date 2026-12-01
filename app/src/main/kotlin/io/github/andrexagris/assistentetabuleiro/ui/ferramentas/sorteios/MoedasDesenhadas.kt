package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/*
 * Moedas desenhadas pelo app. As cores são do objeto (metal, tinta do cartoon), não da interface.
 */

private val OURO_CLARO = Color(0xFFF2D27A)
private val OURO = Color(0xFFD1A23E)
private val OURO_ESCURO = Color(0xFF8F6A1F)
private val PRATA_CLARA = Color(0xFFF1F3F5)
private val PRATA = Color(0xFFC4C9CE)
private val PRATA_ESCURA = Color(0xFF7D848B)

/**
 * Inspirada na moeda de 1 real: bimetálica, com anel dourado e centro prateado. Cara: um perfil feminino com louros
 * (a efígie da República) e "BRASIL" no anel. Coroa: o valor "1 REAL". É um desenho simplificado, não uma cópia.
 */
@Composable
fun MoedaReal(cara: Boolean, modifier: Modifier) {
    val medidor = rememberTextMeasurer()
    Canvas(modifier) {
        val r = size.minDimension / 2
        val c = center
        drawCircle(Brush.radialGradient(listOf(OURO_CLARO, OURO, OURO_ESCURO), c, r * 1.05f), r, c)
        drawCircle(OURO_ESCURO, r * 0.985f, c, style = Stroke(r * 0.03f))
        val ri = r * 0.64f
        drawCircle(Brush.radialGradient(listOf(PRATA_CLARA, PRATA, PRATA_ESCURA), c - Offset(ri * 0.3f, ri * 0.3f), ri * 1.6f), ri, c)
        drawCircle(PRATA_ESCURA, ri, c, style = Stroke(r * 0.025f))
        // Pontinhos no anel, como a serrilha decorativa.
        for (k in 0 until 48) {
            val a = k * (2 * Math.PI / 48)
            drawCircle(OURO_ESCURO.copy(alpha = 0.55f), r * 0.012f, Offset(c.x + cos(a).toFloat() * r * 0.92f, c.y + sin(a).toFloat() * r * 0.92f))
        }
        if (cara) {
            textoEmArco(medidor, "BRASIL", r * 0.78f, r * 0.17f, OURO_ESCURO, inicioGraus = -50f, fimGraus = 50f)
            clipPath(Path().apply { addOval(Rect(c, ri * 0.97f)) }) { efigie(Offset(c.x - ri * 1.08f, c.y - ri * 1.02f), ri * 2.1f) }
        } else {
            textoEmArco(medidor, "2026", r * 0.80f, r * 0.13f, OURO_ESCURO, inicioGraus = 18f, fimGraus = -18f, embaixo = true)
            val um = medidor.measure("1", TextStyle(fontSize = (ri * 1.15f / density).sp, fontWeight = FontWeight.Black, color = PRATA_ESCURA))
            drawText(um, topLeft = Offset(c.x - um.size.width / 2f, c.y - um.size.height * 0.62f))
            val real = medidor.measure("REAL", TextStyle(fontSize = (ri * 0.26f / density).sp, fontWeight = FontWeight.Bold, color = PRATA_ESCURA, letterSpacing = (ri * 0.03f / density).sp))
            drawText(real, topLeft = Offset(c.x - real.size.width / 2f, c.y + ri * 0.36f))
            // Linhas finas em diagonal no fundo prateado.
            for (k in -3..3) {
                val d = k * ri * 0.22f
                drawLine(PRATA_ESCURA.copy(alpha = 0.18f), Offset(c.x - ri * 0.7f + d, c.y + ri * 0.55f), Offset(c.x + ri * 0.1f + d, c.y - ri * 0.65f), strokeWidth = ri * 0.025f)
            }
        }
    }
}

/** Perfil virado para a esquerda, com coroa de louros, num quadrado de lado [lado] a partir de [o]. */
private fun DrawScope.efigie(o: Offset, lado: Float) {
    fun p(x: Float, y: Float) = Offset(o.x + x * lado, o.y + y * lado)
    val perfil = Path().apply {
        val a = p(.60f, .90f); moveTo(a.x, a.y)
        fun c(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) {
            val q1 = p(x1, y1); val q2 = p(x2, y2); val q = p(x, y); cubicTo(q1.x, q1.y, q2.x, q2.y, q.x, q.y)
        }
        c(.66f, .80f, .74f, .72f, .74f, .62f) // nuca
        c(.80f, .58f, .80f, .46f, .74f, .40f) // coque
        c(.74f, .26f, .62f, .18f, .50f, .19f) // alto da cabeça
        c(.42f, .19f, .36f, .25f, .35f, .33f) // testa
        c(.34f, .36f, .33f, .38f, .30f, .43f) // sobrancelha ao nariz
        c(.29f, .45f, .28f, .47f, .29f, .48f) // ponta do nariz
        c(.31f, .49f, .32f, .50f, .32f, .51f) // embaixo do nariz
        c(.31f, .53f, .32f, .54f, .32f, .55f) // lábios
        c(.31f, .57f, .32f, .59f, .33f, .60f)
        c(.33f, .63f, .35f, .66f, .39f, .66f) // queixo
        c(.42f, .70f, .44f, .76f, .44f, .82f) // pescoço
        c(.40f, .86f, .36f, .89f, .34f, .92f) // colo
        lineTo(p(.60f, .92f).x, p(.60f, .92f).y)
        close()
    }
    // Relevo: o perfil mais escuro que o fundo, com luz na borda da frente e sombra atrás.
    translate(lado * 0.012f, lado * 0.012f) { drawPath(perfil, Color(0x55394047)) }
    drawPath(perfil, Brush.linearGradient(listOf(Color(0xFFB9BFC5), Color(0xFF6B7279)), p(.3f, .2f), p(.78f, .85f)))
    drawPath(perfil, Color(0xFF555B61), style = Stroke(lado * 0.012f))
    clipPath(perfil) { translate(-lado * 0.012f, -lado * 0.008f) { drawPath(perfil, Color.White.copy(alpha = 0.45f), style = Stroke(lado * 0.02f)) } }
    // Louros: folhas ao longo do alto da cabeça.
    for (k in 0..6) {
        val t = k / 6f
        val a = Math.toRadians((200.0 + 120.0 * t))
        val cx = .55f + .21f * cos(a).toFloat(); val cy = .40f + .20f * sin(a).toFloat()
        rotate((110f + 120f * t), pivot = p(cx, cy)) {
            drawOval(Color(0xFF6E5A1E), p(cx - .04f, cy - .018f), Size(lado * .08f, lado * .036f))
        }
    }
    // Cabelo: algumas linhas curvas.
    for (k in 0..2) {
        val y = .30f + k * .08f
        drawLine(Color(0xFF4A5056).copy(alpha = 0.7f), p(.55f, y), p(.70f, y + .05f), strokeWidth = lado * .012f, cap = StrokeCap.Round)
    }
}

/**
 * Letras uma a uma ao longo de um arco, da esquerda para a direita e sempre de pé. Em cima, os ângulos contam a partir
 * do topo (negativo à esquerda); com [embaixo], a partir da base (positivo à esquerda, pois o giro é horário).
 */
private fun DrawScope.textoEmArco(medidor: TextMeasurer, texto: String, raio: Float, alturaLetra: Float, cor: Color, inicioGraus: Float, fimGraus: Float, embaixo: Boolean = false) {
    val estilo = TextStyle(fontSize = (alturaLetra / density).sp, fontWeight = FontWeight.Bold, color = cor)
    val n = texto.length
    texto.forEachIndexed { k, ch ->
        val g = if (n == 1) (inicioGraus + fimGraus) / 2 else inicioGraus + (fimGraus - inicioGraus) * k / (n - 1)
        val medida = medidor.measure(ch.toString(), estilo)
        rotate(g, pivot = center) {
            val y = if (embaixo) center.y + raio - medida.size.height / 2f else center.y - raio - medida.size.height / 2f
            drawText(medida, topLeft = Offset(center.x - medida.size.width / 2f, y))
        }
    }
}

private val CARTOON_AMARELO = Color(0xFFFFD84D)
private val CARTOON_LARANJA = Color(0xFFF2A516)
private val CARTOON_CONTORNO = Color(0xFF3B2A14)
private val CARTOON_ROSA = Color(0xFFFF8A80)
private val CARTOON_VERMELHO = Color(0xFFE53935)
private val CARTOON_AZUL = Color(0xFF1E88E5)

/** Moeda de desenho animado: amarela com contorno grosso. Cara é uma carinha sorrindo; coroa, uma coroa. */
@Composable
fun MoedaCartoon(cara: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2
        val c = center
        val linha = r * 0.07f
        drawCircle(CARTOON_LARANJA, r - linha / 2, c)
        drawCircle(CARTOON_AMARELO, r * 0.82f, c)
        drawCircle(CARTOON_CONTORNO, r - linha / 2, c, style = Stroke(linha))
        drawCircle(CARTOON_CONTORNO.copy(alpha = 0.35f), r * 0.82f, c, style = Stroke(linha * 0.45f))
        // Brilho no canto de cima.
        drawArc(Color.White.copy(alpha = 0.7f), 200f, 50f, false, Offset(c.x - r * 0.68f, c.y - r * 0.68f), Size(r * 1.36f, r * 1.36f), style = Stroke(linha * 0.8f, cap = StrokeCap.Round))
        if (cara) {
            // Olhos ovais com brilho, bochechas e um sorriso largo.
            for (lado in listOf(-1f, 1f)) {
                val o = Offset(c.x + lado * r * 0.26f, c.y - r * 0.14f)
                drawOval(CARTOON_CONTORNO, o - Offset(r * 0.09f, r * 0.15f), Size(r * 0.18f, r * 0.30f))
                drawCircle(Color.White, r * 0.045f, o + Offset(-r * 0.025f, -r * 0.07f))
                drawCircle(CARTOON_ROSA.copy(alpha = 0.8f), r * 0.10f, Offset(c.x + lado * r * 0.45f, c.y + r * 0.18f))
            }
            val boca = Path().apply {
                moveTo(c.x - r * 0.36f, c.y + r * 0.16f)
                quadraticTo(c.x, c.y + r * 0.70f, c.x + r * 0.36f, c.y + r * 0.16f)
                quadraticTo(c.x, c.y + r * 0.34f, c.x - r * 0.36f, c.y + r * 0.16f)
                close()
            }
            drawPath(boca, CARTOON_CONTORNO)
            drawPath(boca, CARTOON_CONTORNO, style = Stroke(linha * 0.6f))
        } else {
            // Coroa de três pontas com pedras.
            val w = r * 1.0f; val h = r * 0.72f
            val x0 = c.x - w / 2; val y0 = c.y - h * 0.48f
            val coroa = Path().apply {
                moveTo(x0, y0 + h * 0.30f)
                lineTo(x0 + w * 0.22f, y0 + h * 0.58f)
                lineTo(x0 + w * 0.5f, y0)
                lineTo(x0 + w * 0.78f, y0 + h * 0.58f)
                lineTo(x0 + w, y0 + h * 0.30f)
                lineTo(x0 + w * 0.90f, y0 + h)
                lineTo(x0 + w * 0.10f, y0 + h)
                close()
            }
            drawPath(coroa, Color(0xFFFFF3C4))
            drawPath(coroa, CARTOON_CONTORNO, style = Stroke(linha * 0.7f))
            drawLine(CARTOON_CONTORNO, Offset(x0 + w * 0.12f, y0 + h * 0.82f), Offset(x0 + w * 0.88f, y0 + h * 0.82f), strokeWidth = linha * 0.5f)
            listOf(Offset(x0, y0 + h * 0.30f) to CARTOON_AZUL, Offset(x0 + w * 0.5f, y0) to CARTOON_VERMELHO, Offset(x0 + w, y0 + h * 0.30f) to CARTOON_AZUL).forEach { (o, cor) ->
                drawCircle(cor, r * 0.08f, o); drawCircle(CARTOON_CONTORNO, r * 0.08f, o, style = Stroke(linha * 0.4f))
            }
            drawCircle(CARTOON_VERMELHO, r * 0.075f, Offset(c.x, y0 + h * 0.66f))
            drawCircle(CARTOON_CONTORNO, r * 0.075f, Offset(c.x, y0 + h * 0.66f), style = Stroke(linha * 0.4f))
        }
    }
}
