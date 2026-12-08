package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.logica.JogadorMagic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Contorno do que fica sobre o fundo do bloco: o tom oposto ao do texto (texto branco, contorno preto; texto preto,
 * contorno branco). Assim vida, nome e botões se leem também sobre uma imagem do mesmo tom.
 */
fun corContorno(j: JogadorMagic): Color = if (j.textoPreto) Color.White else Color.Black

/** Espessura padrão do contorno de textos pequenos e ícones (a vida usa uma maior). */
val CONTORNO_PADRAO = 1.25.dp

/**
 * Texto com contorno: o mesmo texto desenhado duas vezes, primeiro só o traço (com o dobro da espessura, porque o
 * traço fica metade para dentro) e depois o preenchimento por cima.
 */
@Composable
fun TextoContornado(
    texto: String,
    estilo: TextStyle,
    cor: Color,
    contorno: Color,
    modifier: Modifier = Modifier,
    espessura: Dp = CONTORNO_PADRAO,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val px = with(LocalDensity.current) { espessura.toPx() }
    Box(modifier) {
        Text(
            texto, style = estilo.copy(shadow = null, drawStyle = Stroke(width = 2 * px, join = StrokeJoin.Round)), color = contorno,
            textAlign = textAlign, maxLines = maxLines, overflow = overflow,
        )
        Text(texto, style = estilo.copy(shadow = null), color = cor, textAlign = textAlign, maxLines = maxLines, overflow = overflow)
    }
}

/**
 * Ícone com contorno: os ícones Tabler são traços, sem como engrossar; o contorno é o ícone no tom oposto desenhado
 * em volta (12 deslocamentos em círculo) e o ícone por cima. Desenhado uma vez, parado.
 */
@Composable
fun IconeContornado(icone: ImageVector, cor: Color, contorno: Color, modifier: Modifier, espessura: Dp = CONTORNO_PADRAO) {
    val pintor = rememberVectorPainter(icone)
    Canvas(modifier) {
        val e = espessura.toPx()
        val filtroContorno = ColorFilter.tint(contorno)
        repeat(12) { k ->
            val a = 2 * PI * k / 12
            translate((cos(a) * e).toFloat(), (sin(a) * e).toFloat()) {
                with(pintor) { draw(size, colorFilter = filtroContorno) }
            }
        }
        with(pintor) { draw(size, colorFilter = ColorFilter.tint(cor)) }
    }
}
