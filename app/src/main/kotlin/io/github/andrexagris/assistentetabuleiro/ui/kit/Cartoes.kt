package io.github.andrexagris.assistentetabuleiro.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema

/**
 * Quadro do ícone de grupos e ferramentas (o mesmo do Minijogos): grafite com 12% da cor, ícone na cor clareada,
 * um fio de luz em cima e sombra leve. Nunca usa o "fundo" da família (com o laranja vira marrom).
 */
@Composable
fun AtQuadroIcone(icone: ImageVector, cor: Color, tamanho: Dp, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(tamanho * 0.26f)
    Box(
        modifier.size(tamanho).shadow(3.dp, forma).clip(forma)
            .background(lerp(Color(0xFF24282C), cor, 0.12f))
            .drawWithContent {
                drawContent()
                drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, 0.5f), Offset(size.width, 0.5f), strokeWidth = 1.dp.toPx())
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, null, Modifier.size(tamanho * 0.48f), tint = lerp(cor, Color.White, 0.22f))
    }
}

/** Cartão de grade (2 colunas): quadro do ícone em cima, nome e um texto curto embaixo. */
@Composable
fun AtCartaoGrade(icone: ImageVector, cor: Color, nome: String, texto: String, aoClicar: () -> Unit, modifier: Modifier = Modifier) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.painel)
    Column(
        modifier.fillMaxHeight().shadow(2.dp, forma).clip(forma).background(c.superficie)
            .drawWithContent {
                drawContent()
                drawLine(Color.White.copy(alpha = 0.07f), Offset(0f, 0.5f), Offset(size.width, 0.5f), strokeWidth = 1.dp.toPx())
            }
            .clickable(role = Role.Button, onClick = aoClicar)
            .padding(horizontal = OdEspacos.e2, vertical = OdEspacos.e3),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AtQuadroIcone(icone, cor, 76.dp, Modifier.padding(bottom = 6.dp))
        Text(nome, style = OdTema.tipografia.uiSubtitulo, color = c.texto, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(texto, style = OdTema.tipografia.uiPequeno, color = c.texto2, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** Grade de 2 colunas com cartões da mesma altura em cada linha. */
@Composable
fun <T> AtGrade2(itens: List<T>, cartao: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
        itens.chunked(2).forEach { linha ->
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                linha.forEach { cartao(it, Modifier.weight(1f)) }
                if (linha.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}
