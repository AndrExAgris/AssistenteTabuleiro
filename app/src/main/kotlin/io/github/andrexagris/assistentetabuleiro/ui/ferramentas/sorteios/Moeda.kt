package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdMedidas
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.imageResource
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
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColunaComAcao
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

/** As moedas que dá para escolher: três fotos de moedas de verdade e uma de videogame, em pixel art. */
enum class TipoMoeda(val nome: String, val legenda: String) {
    Dragao("Dragão", "Cara é o dragão; coroa é o imperador. Moeda chinesa comemorativa de 1916, em domínio público."),
    Classica("Clássica", "Cara é D. Pedro II; coroa é o brasão com a coroa imperial. 2000 réis de 1889 (foto de Windrain, CC BY-SA 4.0)."),
    Real("R$ 1", "Cara é a efígie da República; coroa é o valor. Moeda de 1 real de 1998 (Banco Central do Brasil, domínio público)."),
    Pixel("Pixel", "Moeda de videogame em pixel art. Cara tem a estrela; coroa, a coroa. Ícone de 7Soul1 (CC0)."),
}

/** true = cara, false = coroa. */
@Serializable
data class EstadoMoeda(
    val tipo: TipoMoeda = TipoMoeda.Dragao,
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
    AtColunaComAcao(padding, acao = {
        OdBotao(if (e.quantas == 1) "Jogar" else "Jogar ${e.quantas} moedas", { jogar() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Coin)
    }) {
        val tamanho = when (e.ultima.size) { 0, 1 -> 220.dp; 2 -> 150.dp; in 3..4 -> 120.dp; else -> 90.dp }
        FlowRow(Modifier.fillMaxWidth().padding(vertical = OdEspacos.e2), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
            if (e.ultima.isEmpty()) MoedaGirando(true, 0, 0, tamanho, e.tipo)
            else e.ultima.forEachIndexed { i, cara -> MoedaGirando(cara, jogadas, i, tamanho, e.tipo) }
        }
        if (e.ultima.isNotEmpty()) {
            val caras = e.ultima.count { it }
            val texto = if (e.ultima.size == 1) nomeLado(e.ultima[0]) else "$caras cara${if (caras == 1) "" else "s"} e ${e.ultima.size - caras} coroa${if (e.ultima.size - caras == 1) "" else "s"}"
            Text(texto, style = OdTema.tipografia.leituraDestaque, color = OdTema.cores.texto, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (e.ultima.size == 1 && e.sequencia > 1) AtAjuda("${nomeLado(e.ultima[0])} ${e.sequencia} vezes seguidas.", Modifier.fillMaxWidth())
        }
        AtLinhaContador("Moedas", e.quantas, { e = e.copy(quantas = it) }, min = 1, max = 10, passoSegurar = 1)
        AtPainel(titulo = "Moeda") {
            EscolhaMoeda(e.tipo) { e = e.copy(tipo = it) }
            AtAjuda(e.tipo.legenda)
        }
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
fun MoedaGirando(cara: Boolean, jogada: Int, indice: Int, tamanho: Dp, tipo: TipoMoeda = TipoMoeda.Dragao) {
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
        // A face de trás aparece espelhada pelo giro; desespelha.
        FaceMoeda(tipo, mostraCara, Modifier.size(tamanho).graphicsLayer { if (!mostraCara) rotationY = 180f })
    }
}

/** Fileira com as moedas disponíveis, cada uma mostrando a cara; a escolhida fica marcada. */
@Composable
fun EscolhaMoeda(atual: TipoMoeda, aoEscolher: (TipoMoeda) -> Unit) {
    val c = OdTema.cores
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        TipoMoeda.entries.forEach { t ->
            val escolhida = t == atual
            val forma = RoundedCornerShape(OdRaios.controle)
            Column(
                Modifier.weight(1f).clip(forma)
                    .background(if (escolhida) c.primaria.fundo else c.superficieSutil, forma)
                    .border(if (escolhida) 2.dp else OdMedidas.bordaFina, if (escolhida) c.primaria.cor else c.bordaControle, forma)
                    .selectable(escolhida, role = Role.RadioButton, onClick = { aoEscolher(t) })
                    .padding(vertical = OdEspacos.e2, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e1),
            ) {
                FaceMoeda(t, true, Modifier.size(52.dp))
                Text(t.nome, style = OdTema.tipografia.uiPequeno, color = c.texto, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

/** Um lado da moeda. A de pixel art é ampliada sem suavizar, para os pixels ficarem nítidos. */
@Composable
fun FaceMoeda(tipo: TipoMoeda, cara: Boolean, modifier: Modifier) {
    val (desenho, filtro) = when (tipo) {
        TipoMoeda.Dragao -> (if (cara) R.drawable.moeda_cara else R.drawable.moeda_coroa) to FilterQuality.Low
        TipoMoeda.Classica -> (if (cara) R.drawable.moeda_classica_cara else R.drawable.moeda_classica_coroa) to FilterQuality.Low
        TipoMoeda.Real -> (if (cara) R.drawable.moeda_real_cara else R.drawable.moeda_real_coroa) to FilterQuality.Low
        TipoMoeda.Pixel -> (if (cara) R.drawable.moeda_pixel_cara else R.drawable.moeda_pixel_coroa) to FilterQuality.None
    }
    Image(BitmapPainter(ImageBitmap.imageResource(desenho), filterQuality = filtro), null, modifier)
}
