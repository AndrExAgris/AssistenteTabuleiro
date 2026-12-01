package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import kotlin.math.PI
import kotlin.math.sin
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
        AtAjuda("Cara é o dragão; coroa é o imperador. Moeda comemorativa de 1916, em domínio público.")
        if (e.historico.size > 1) AtPainel(titulo = "Últimas jogadas") {
            e.historico.drop(1).take(10).forEach { r ->
                Text(r.joinToString(", ") { nomeLado(it) }, style = OdTema.tipografia.ui, color = OdTema.cores.texto2)
            }
        }
    }
}

/**
 * Moeda jogada para o alto, no estilo dos dados: sobe girando no eixo Y (alternando as faces), cai e assenta com um
 * pequeno quique no lado sorteado (cerca de 1 s). Sem animação quando a pessoa pediu menos movimento.
 */
@Composable
fun MoedaGirando(cara: Boolean, jogada: Int, indice: Int, tamanho: Dp) {
    val reduzido = OdTema.movimentoReduzido
    val t = remember { Animatable(1f) }
    val voltas = remember(jogada, indice) { 4 + Random.nextInt(3) }
    LaunchedEffect(jogada) {
        if (jogada == 0 || reduzido) { t.snapTo(1f); return@LaunchedEffect }
        t.snapTo(0f)
        t.animateTo(1f, tween(1000 + indice * 80, easing = LinearEasing))
    }
    val p = t.value
    // Giro desacelerando até o lado sorteado.
    val fim = (if (cara) 0f else 180f) + 360f * voltas
    val giro = fim * FastOutSlowInEasing.transform(p)
    // Altura: arco de subida e descida nos primeiros 80% e um quique pequeno no fim.
    val altura = if (p < 0.8f) sin(PI * (p / 0.8f)).toFloat() else 0.12f * sin(PI * ((p - 0.8f) / 0.2f)).toFloat()
    val a = ((giro % 360f) + 360f) % 360f
    val mostraCara = a < 90f || a > 270f
    Box(
        Modifier.size(tamanho).graphicsLayer {
            translationY = -altura * tamanho.toPx() * 0.45f
            rotationY = giro
            val escala = 1f + 0.12f * altura
            scaleX = escala; scaleY = escala
            cameraDistance = 14f * density
        }.semantics { contentDescription = nomeLado(cara) },
    ) {
        Image(
            painterResource(if (mostraCara) R.drawable.moeda_cara else R.drawable.moeda_coroa), null,
            // A face de trás aparece espelhada pelo giro; desespelha.
            Modifier.size(tamanho).graphicsLayer { if (!mostraCara) rotationY = 180f },
        )
    }
}
