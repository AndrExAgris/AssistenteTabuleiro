package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

/**
 * Estado da ampulheta, salvo. Rodando: [fimEm] é a hora (relógio do sistema) em que acaba.
 * Pausada: [restanteMs] guarda o que falta. Assim ela continua certa mesmo se o app fechar.
 */
@Serializable
data class EstadoAmpulheta(
    val duracaoMs: Long = 60_000,
    val fimEm: Long? = null,
    val restanteMs: Long = 60_000,
    val virarReinicia: Boolean = false,
    val acabou: Boolean = false,
) {
    val rodando get() = fimEm != null
    fun restante(agora: Long) = fimEm?.let { maxOf(0, it - agora) } ?: restanteMs
    fun iniciar(agora: Long) = copy(fimEm = agora + duracaoMs, restanteMs = duracaoMs, acabou = false)
    fun pausar(agora: Long) = copy(fimEm = null, restanteMs = restante(agora))
    fun retomar(agora: Long) = copy(fimEm = agora + restanteMs)
    fun comDuracao(ms: Long) = EstadoAmpulheta(duracaoMs = ms, restanteMs = ms, virarReinicia = virarReinicia)
}

private val PRESETS = listOf(30_000L to "30 s", 60_000L to "1 min", 120_000L to "2 min", 180_000L to "3 min")

@Composable
fun TelaAmpulheta(padding: PaddingValues) {
    val contexto = LocalContext.current
    var e by remember { Armazem.estado("mesa.ampulheta") { EstadoAmpulheta() } }
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var personalizado by remember { mutableStateOf(false) }
    // Só redesenha enquanto o tempo corre.
    LaunchedEffect(e.fimEm) {
        while (e.rodando) {
            agora = System.currentTimeMillis()
            if (e.restante(agora) <= 0) {
                e = e.copy(fimEm = null, restanteMs = 0, acabou = true)
                Aviso.fimDoTempo(contexto)
                break
            }
            delay(50)
        }
        agora = System.currentTimeMillis()
    }
    AoVirarOCelular(e.virarReinicia) { e = e.iniciar(System.currentTimeMillis()) }
    val restante = e.restante(agora)
    val fracao = if (e.duracaoMs > 0) restante.toFloat() / e.duracaoMs else 0f

    AtColuna(padding) {
        // Desenho: tocar reinicia.
        DesenhoAmpulheta(
            fracao,
            Modifier.fillMaxWidth().height(300.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Reiniciar") { e = e.iniciar(System.currentTimeMillis()) }
                .semantics { contentDescription = "Ampulheta: faltam ${formatarTempo(restante)}" },
        )
        Text(
            if (e.acabou) "Acabou o tempo" else formatarTempo(restante),
            style = OdTema.tipografia.leituraDestaque, color = if (e.acabou) OdTema.cores.erro.texto else OdTema.cores.texto,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        AtAjuda("Toque na ampulheta para reiniciar.", Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            val t = System.currentTimeMillis()
            when {
                e.rodando -> OdBotao("Pausar", { e = e.pausar(t) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Pausar)
                e.restanteMs in 1 until e.duracaoMs -> OdBotao("Retomar", { e = e.retomar(t) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Iniciar)
                else -> OdBotao("Iniciar", { e = e.iniciar(t) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Iniciar)
            }
            OdBotao("Reiniciar", { e = e.iniciar(t) }, icone = OdIcones.Restaurar)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            PRESETS.forEach { (ms, rotulo) -> AtChip(rotulo, e.duracaoMs == ms, { e = e.comDuracao(ms) }) }
            AtChip(if (PRESETS.none { it.first == e.duracaoMs }) "Personalizado: ${formatarTempo(e.duracaoMs)}" else "Personalizado", PRESETS.none { it.first == e.duracaoMs }, { personalizado = true })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                Text("Virar o celular reinicia", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                AtAjuda("Como uma ampulheta de verdade. Usa o acelerômetro só com esta tela aberta.")
            }
            OdInterruptor(e.virarReinicia, { e = e.copy(virarReinicia = it) })
        }
    }
    if (personalizado) {
        var min by remember { mutableStateOf<Int?>((e.duracaoMs / 60_000).toInt()) }
        var seg by remember { mutableStateOf<Int?>(((e.duracaoMs % 60_000) / 1000).toInt()) }
        OdDialogo("Quanto tempo?", null, "Usar", {
            val ms = ((min ?: 0) * 60_000L + (seg ?: 0) * 1000L).coerceIn(1000L, 24 * 3_600_000L)
            e = e.comDuracao(ms); personalizado = false
        }, { personalizado = false }) {
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                AtCampoNumero(min, { min = it }, "Minutos", Modifier.weight(1f))
                AtCampoNumero(seg, { seg = it }, "Segundos", Modifier.weight(1f))
            }
        }
    }
}

/** Ampulheta desenhada: a areia de cima diminui e a de baixo cresce conforme [fracao] (o que falta). */
@Composable
fun DesenhoAmpulheta(fracao: Float, modifier: Modifier) {
    val c = OdTema.cores
    val vidro = c.bordaControle
    val areia = c.aviso.cor
    val moldura = c.texto2
    Canvas(modifier) {
        val h = size.height * 0.9f
        val w = minOf(size.width * 0.5f, h * 0.62f)
        val x0 = (size.width - w) / 2
        val y0 = (size.height - h) / 2
        val meio = Offset(size.width / 2, y0 + h / 2)
        val pescoco = w * 0.06f
        val corpo = Path().apply {
            moveTo(x0, y0); lineTo(x0 + w, y0)
            lineTo(meio.x + pescoco, meio.y); lineTo(x0 + w, y0 + h)
            lineTo(x0, y0 + h); lineTo(meio.x - pescoco, meio.y); close()
        }
        val f = fracao.coerceIn(0f, 1f)
        clipPath(corpo) {
            // Areia de cima: ocupa a parte de baixo do bulbo superior, proporcional ao que falta.
            val alturaCima = (h / 2) * f
            drawRect(areia, Offset(x0, meio.y - alturaCima), androidx.compose.ui.geometry.Size(w, alturaCima))
            // Areia de baixo: monte que cresce a partir da base.
            val alturaBaixo = (h / 2) * (1 - f)
            drawRect(areia, Offset(x0, y0 + h - alturaBaixo), androidx.compose.ui.geometry.Size(w, alturaBaixo))
            // Fio de areia caindo enquanto há areia em cima.
            if (f in 0.001f..0.999f) drawLine(areia, meio, Offset(meio.x, y0 + h - alturaBaixo), strokeWidth = pescoco)
        }
        drawPath(corpo, vidro, style = Stroke(width = 3.dp.toPx()))
        drawLine(moldura, Offset(x0 - 12.dp.toPx(), y0), Offset(x0 + w + 12.dp.toPx(), y0), strokeWidth = 6.dp.toPx())
        drawLine(moldura, Offset(x0 - 12.dp.toPx(), y0 + h), Offset(x0 + w + 12.dp.toPx(), y0 + h), strokeWidth = 6.dp.toPx())
    }
}

