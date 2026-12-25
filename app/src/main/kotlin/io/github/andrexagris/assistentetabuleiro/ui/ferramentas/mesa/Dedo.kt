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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.assistentetabuleiro.ui.kit.SemBarrasDoSistema
import io.github.andrexagris.assistentetabuleiro.ui.kit.textoSobre
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** O modo (escolher um ou dividir em equipes) e quantas equipes (2, 3 ou 4: mais que isso não cabe dedo na tela). */
@Serializable
data class AjustesEquipes(val equipes: Int = 2, val emEquipes: Boolean = false)

const val CHAVE_DEDOS = "mesa.equipes"

/** Tempo com os dedos parados (sem entrar nem sair dedo) até o sorteio. */
private const val MS_ESPERA = 3000L

/**
 * Escolher pelo dedo: todo mundo encosta um dedo (até 10) e, depois de uns segundos sem mudança, o app destaca um. No
 * modo equipes, cada dedo recebe, todos ao mesmo tempo, a cor e o número da sua (do mesmo tamanho, ou com um a mais).
 */
@Composable
fun TelaDedo() {
    SemBarrasDoSistema()
    TravarRetrato(true)
    val nav = LocalNavegacao.current
    val contexto = LocalContext.current
    var ajustes by remember { Armazem.estado(CHAVE_DEDOS) { AjustesEquipes() } }
    val equipes = ajustes.emEquipes
    val times = if (equipes) ajustes.equipes.coerceIn(2, 4) else 1
    val medidor = rememberTextMeasurer()
    val estiloNumero = OdTema.tipografia.uiTitulo.copy(fontWeight = FontWeight.Bold)
    val dedos = remember { mutableStateMapOf<PointerId, Offset>() }
    val ordem = remember { mutableStateMapOf<PointerId, Int>() } // cor de cada dedo, pela ordem de chegada
    var mudancas by remember { mutableIntStateOf(0) }
    var resultado by remember { mutableStateOf<Map<PointerId, Int>?>(null) } // dedo → time (ou 0 = escolhido)
    // Onde estavam os dedos no sorteio: o resultado continua na tela depois que todos tiram a mão da frente.
    var fixados by remember { mutableStateOf<Map<PointerId, Offset>>(emptyMap()) }
    val familias = OdTema.cores.familias
    val neutro = OdTema.cores.texto2

    LaunchedEffect(mudancas, times) {
        // Com equipes, precisa de pelo menos um dedo por equipe.
        if (resultado != null || dedos.size < maxOf(2, times)) return@LaunchedEffect
        delay(MS_ESPERA)
        fixados = dedos.toMap()
        val ids = fixados.keys.shuffled(Random.Default)
        resultado = if (times <= 1) mapOf(ids.first() to 0)
        // A ordem das equipes também é sorteada: com dedos sobrando, a equipe que fica com um a mais varia.
        else (0 until times).shuffled(Random.Default).let { ordemEquipes -> ids.mapIndexed { i, id -> id to ordemEquipes[i % times] }.toMap() }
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
                                // Encostar de novo, depois de todos tirarem o dedo, começa outra rodada.
                                if (resultado != null && dedos.isEmpty()) resultado = null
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
                        if (mudou && resultado == null) mudancas++
                    }
                }
            },
        ) {
            val r = 46.dp.toPx()
            (if (resultado != null) fixados else dedos).forEach { (id, pos) ->
                val res = resultado
                val cor = when {
                    // Antes do sorteio das equipes, todos os dedos ficam iguais: as cores só aparecem juntas no fim.
                    res == null && times > 1 -> neutro
                    res == null -> familias[(ordem[id] ?: 0) % familias.size].cor
                    times <= 1 -> if (id in res) familias[0].cor else familias[0].cor.copy(alpha = 0.18f)
                    else -> familias[(res[id] ?: 0) % familias.size].cor
                }
                val escolhido = res != null && times <= 1 && id in res
                drawCircle(cor, if (escolhido) r * 1.6f else r, pos)
                drawCircle(cor, (if (escolhido) r * 1.6f else r) + 10.dp.toPx(), pos, style = Stroke(4.dp.toPx()))
                // O número da equipe, além da cor (estado nunca só por cor).
                val equipe = res?.get(id)
                if (times > 1 && equipe != null) {
                    val t = medidor.measure("${equipe + 1}", estiloNumero.copy(color = textoSobre(cor)))
                    drawText(t, topLeft = Offset(pos.x - t.size.width / 2f, pos.y - t.size.height / 2f))
                }
            }
        }
        Column(Modifier.fillMaxWidth().safeDrawingPadding().padding(OdEspacos.e2)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                OdBotaoIcone(OdIcones.Voltar, "Voltar", nav.voltar, navega = true)
                OdSegmentado(listOf(false to "Um jogador", true to "Equipes"), equipes, { ajustes = ajustes.copy(emEquipes = it); resultado = null })
            }
            if (equipes) OdSegmentado(listOf(2 to "2 equipes", 3 to "3 equipes", 4 to "4 equipes"), times, { ajustes = ajustes.copy(equipes = it); resultado = null })
        }
        val texto = when {
            resultado != null && times <= 1 -> "Escolhido! Encostem de novo para outro sorteio."
            resultado != null -> "Equipes pela cor e pelo número. Encostem de novo para outro sorteio."
            dedos.size >= maxOf(2, times) -> "Não mexam os dedos…"
            dedos.size >= 1 && times > 1 -> "Esperando mais dedos (pelo menos $times)"
            dedos.size == 1 -> "Esperando mais dedos"
            else -> "Todo mundo encosta um dedo na tela"
        }
        Text(
            texto, style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto2, textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(OdEspacos.e6),
        )
    }
}
