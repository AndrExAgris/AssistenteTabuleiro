package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.R
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.comNovo
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** true = cara (dragão), false = coroa (imperador). */
@Serializable
data class EstadoMoeda(
    val quantas: Int = 1,
    val ultima: List<Boolean> = emptyList(),
    /** Sequência atual de resultados iguais (com uma moeda): quantas vezes seguidas deu o mesmo lado. */
    val sequencia: Int = 0,
    val historico: List<List<Boolean>> = emptyList(),
)

fun nomeLado(cara: Boolean) = if (cara) "Cara" else "Coroa"

@Composable
fun TelaMoeda(padding: PaddingValues) {
    var e by remember { Armazem.estado("sorteio.moeda") { EstadoMoeda() } }
    var jogadas by remember { mutableIntStateOf(0) }
    fun jogar() {
        val r = List(e.quantas) { Random.nextBoolean() }
        val seq = if (r.size == 1 && e.ultima.size == 1 && e.ultima[0] == r[0]) e.sequencia + 1 else if (r.size == 1) 1 else 0
        e = e.copy(ultima = r, sequencia = seq, historico = e.historico.comNovo(r, 20))
        jogadas++
    }
    AtColuna(padding) {
        val tamanho = when (e.ultima.size) { 0, 1 -> 220.dp; 2 -> 150.dp; in 3..4 -> 120.dp; else -> 90.dp }
        FlowRow(Modifier.fillMaxWidth().padding(vertical = OdEspacos.e2), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
            if (e.ultima.isEmpty()) MoedaGirando(true, 0, 0, tamanho)
            else e.ultima.forEachIndexed { i, cara -> MoedaGirando(cara, jogadas, i, tamanho) }
        }
        if (e.ultima.isNotEmpty()) {
            val caras = e.ultima.count { it }
            val texto = if (e.ultima.size == 1) nomeLado(e.ultima[0]) else "$caras cara${if (caras == 1) "" else "s"} e ${e.ultima.size - caras} coroa${if (e.ultima.size - caras == 1) "" else "s"}"
            Text(texto, style = OdTema.tipografia.leituraDestaque, color = OdTema.cores.texto, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (e.ultima.size == 1 && e.sequencia > 1) AtAjuda("${nomeLado(e.ultima[0])} ${e.sequencia} vezes seguidas.", Modifier.fillMaxWidth())
        }
        OdBotao("Jogar", { jogar() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Coin)
        AtLinhaContador("Moedas", e.quantas, { e = e.copy(quantas = it) }, min = 1, max = 10, passoSegurar = 1)
        AtAjuda("Cara é o dragão; coroa é o imperador.")
        if (e.historico.size > 1) AtPainel(titulo = "Últimas jogadas") {
            e.historico.drop(1).take(10).forEach { r ->
                Text(r.joinToString(", ") { nomeLado(it) }, style = OdTema.tipografia.ui, color = OdTema.cores.texto2)
            }
        }
    }
}

/**
 * Moeda com animação de giro no eixo Y: alterna as faces conforme o ângulo e para no lado sorteado (cerca de 1 s).
 */
@Composable
fun MoedaGirando(cara: Boolean, jogada: Int, indice: Int, tamanho: Dp) {
    val reduzido = OdTema.movimentoReduzido
    val angulo = remember { Animatable(0f) }
    LaunchedEffect(jogada) {
        val fim = (if (cara) 0f else 180f) + 360f * (4 + indice % 2)
        if (jogada == 0 || reduzido) { angulo.snapTo(if (cara) 0f else 180f); return@LaunchedEffect }
        angulo.snapTo(0f)
        angulo.animateTo(fim, tween(950 + indice * 70, easing = FastOutSlowInEasing))
    }
    val a = ((angulo.value % 360f) + 360f) % 360f
    val mostraCara = a < 90f || a > 270f
    Box(
        Modifier.size(tamanho).graphicsLayer { rotationY = angulo.value; cameraDistance = 12f * density }
            .semantics { contentDescription = nomeLado(cara) },
    ) {
        Image(
            painterResource(if (mostraCara) R.drawable.moeda_dragao else R.drawable.moeda_imperador), null,
            // A face de trás aparece espelhada pelo giro; desespelha.
            Modifier.size(tamanho).graphicsLayer { if (!mostraCara) rotationY = 180f },
        )
    }
}

