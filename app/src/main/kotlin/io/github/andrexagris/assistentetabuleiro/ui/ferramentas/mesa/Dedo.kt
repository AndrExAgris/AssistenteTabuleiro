package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.assistentetabuleiro.ui.kit.SemBarrasDoSistema
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class AjustesDedo(val times: Int = 1)

/** Tempo com os dedos parados (sem entrar nem sair dedo) até o sorteio. */
private const val MS_ESPERA = 3000L

/**
 * Todo mundo encosta um dedo; depois de uns segundos sem mudança, o app destaca um dedo sorteado
 * (ou divide os dedos em times por cor). Até 10 dedos.
 */
@Composable
fun TelaDedo() {
    SemBarrasDoSistema()
    val nav = LocalNavegacao.current
    val contexto = LocalContext.current
    var ajustes by remember { Armazem.estado("mesa.dedo") { AjustesDedo() } }
    val dedos = remember { mutableStateMapOf<PointerId, Offset>() }
    val ordem = remember { mutableStateMapOf<PointerId, Int>() } // cor de cada dedo, pela ordem de chegada
    var mudancas by remember { mutableStateOf(0) }
    var resultado by remember { mutableStateOf<Map<PointerId, Int>?>(null) } // dedo → time (ou 0 = escolhido)
    val familias = OdTema.cores.familias

    LaunchedEffect(mudancas, ajustes.times) {
        if (resultado != null || dedos.size < 2) return@LaunchedEffect
        delay(MS_ESPERA)
        val ids = dedos.keys.toList().shuffled(Random.Default)
        resultado = if (ajustes.times <= 1) mapOf(ids.first() to 0)
        else ids.mapIndexed { i, id -> id to (i % ajustes.times) }.toMap()
        Aviso.vibrar(contexto, 120)
    }

    Box(Modifier.fillMaxSize().background(OdTema.cores.fundo)) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        var mudou = false
                        ev.changes.forEach { ch ->
                            if (ch.pressed) {
                                if (ch.id !in dedos && dedos.size < 10) {
                                    mudou = true
                                    ordem[ch.id] = (0 until 10).first { c -> ordem.values.none { it == c } || ordem.size >= 10 }
                                }
                                if (ch.id in dedos || mudou) dedos[ch.id] = ch.position
                            } else if (ch.id in dedos) {
                                dedos.remove(ch.id); ordem.remove(ch.id); mudou = true
                            }
                            ch.consume()
                        }
                        if (mudou) {
                            // Depois de um sorteio, tirar todos os dedos prepara a próxima rodada.
                            if (dedos.isEmpty()) resultado = null
                            if (resultado == null) mudancas++
                        }
                    }
                }
            },
        ) {
            val r = 46.dp.toPx()
            dedos.forEach { (id, pos) ->
                val res = resultado
                val cor = when {
                    res == null -> familias[(ordem[id] ?: 0) % familias.size].cor
                    ajustes.times <= 1 -> if (id in res) familias[0].cor else familias[0].cor.copy(alpha = 0.18f)
                    else -> familias[(res[id] ?: 0) % familias.size].cor
                }
                val escolhido = res != null && ajustes.times <= 1 && id in res
                drawCircle(cor, if (escolhido) r * 1.6f else r, pos)
                drawCircle(cor, (if (escolhido) r * 1.6f else r) + 10.dp.toPx(), pos, style = Stroke(4.dp.toPx()))
            }
        }
        Column(Modifier.fillMaxWidth().safeDrawingPadding().padding(OdEspacos.e2)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                OdBotaoIcone(OdIcones.Voltar, "Voltar", nav.voltar)
                OdSegmentado(listOf(1 to "Um", 2 to "2 times", 3 to "3", 4 to "4"), ajustes.times, { ajustes = ajustes.copy(times = it); resultado = null })
            }
        }
        val texto = when {
            resultado != null && ajustes.times <= 1 -> "Escolhido! Tire os dedos para jogar de novo."
            resultado != null -> "Times divididos pelas cores. Tire os dedos para jogar de novo."
            dedos.size >= 2 -> "Não mexam os dedos…"
            dedos.size == 1 -> "Esperando mais dedos"
            else -> "Todo mundo encosta um dedo na tela"
        }
        Text(
            texto, style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto2, textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(OdEspacos.e6),
        )
    }
}
