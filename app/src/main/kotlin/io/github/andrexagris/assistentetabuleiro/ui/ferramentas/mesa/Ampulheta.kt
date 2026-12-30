package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa

import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.AreiaAmpulheta
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

/** Temporizador: a areia corre com os botões. De verdade: virar o celular inverte o sentido da areia. */
enum class ModoAmpulheta(val nome: String) { Temporizador("Temporizador"), DeVerdade("De verdade") }

/**
 * Estado da ampulheta, salvo. No modo de verdade, quem manda é [areia]. Rodando: [fimEm] é a hora (relógio do sistema) em que acaba.
 * Pausada: [restanteMs] guarda o que falta. Assim ela continua certa mesmo se o app fechar.
 */
@Serializable
data class EstadoAmpulheta(
    val duracaoMs: Long = 60_000,
    val fimEm: Long? = null,
    val restanteMs: Long = 60_000,
    val virarReinicia: Boolean = false,
    /** De verdade com o celular deitado: tela para cima ou para baixo, em vez de em pé ou de cabeça para baixo. */
    val deitado: Boolean = false,
    val acabou: Boolean = false,
    val modo: ModoAmpulheta = ModoAmpulheta.Temporizador,
    val areia: AreiaAmpulheta = AreiaAmpulheta(duracaoMs, duracaoMs),
) {
    val rodando get() = fimEm != null
    fun restante(agora: Long) = fimEm?.let { maxOf(0, it - agora) } ?: restanteMs
    /** A hora em que o tempo acaba, no modo em uso; null parada (ou já acabada). */
    val fim: Long? get() = when {
        modo == ModoAmpulheta.Temporizador -> fimEm
        acabou -> null
        else -> areia.marco?.let { it + areia.restante(it) }
    }
    fun terminar() = if (modo == ModoAmpulheta.Temporizador) copy(fimEm = null, restanteMs = 0, acabou = true) else copy(acabou = true)
    fun iniciar(agora: Long) = copy(fimEm = agora + duracaoMs, restanteMs = duracaoMs, acabou = false)
    fun pausar(agora: Long) = copy(fimEm = null, restanteMs = restante(agora))
    fun retomar(agora: Long) = copy(fimEm = agora + restanteMs)
    fun comDuracao(ms: Long) = EstadoAmpulheta(duracaoMs = ms, restanteMs = ms, virarReinicia = virarReinicia, deitado = deitado, modo = modo, areia = AreiaAmpulheta(ms, ms, areia.sentido))
}

/** Depois disso, o aviso de fim já não ajuda ninguém. */
private const val ATRASO_AVISO_MS = 10_000L

private val PRESETS = listOf(30_000L to "30 s", 60_000L to "1 min", 120_000L to "2 min", 180_000L to "3 min", 300_000L to "5 min")

const val CHAVE_AMPULHETA = "mesa.ampulheta"

/**
 * Encerra a ampulheta e toca o aviso na hora certa em qualquer tela do app: durante a partida, quem abre o placar ou a
 * calculadora também precisa saber que o tempo acabou. Dorme até a hora do fim; parada, não faz nada.
 */
@Composable
fun VigiaAmpulheta() {
    val contexto = LocalContext.current
    var e by remember { Armazem.estado(CHAVE_AMPULHETA) { EstadoAmpulheta() } }
    LaunchedEffect(e.fim) {
        val fim = e.fim ?: return@LaunchedEffect
        delay(fim - System.currentTimeMillis())
        // Se acabou com o app fechado há mais de alguns segundos, mostra que acabou sem tocar o aviso atrasado.
        val atraso = System.currentTimeMillis() - fim
        e = e.terminar()
        if (atraso < ATRASO_AVISO_MS) Aviso.fimDoTempo(contexto)
    }
}

@Composable
fun TelaAmpulheta(padding: PaddingValues) {
    var e by remember { Armazem.estado(CHAVE_AMPULHETA) { EstadoAmpulheta() } }
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var personalizado by remember { mutableStateOf(false) }
    val deVerdade = e.modo == ModoAmpulheta.DeVerdade
    // Só redesenha enquanto o tempo corre; quem encerra e avisa é a VigiaAmpulheta.
    LaunchedEffect(e.fim) {
        while (e.fim != null) {
            agora = System.currentTimeMillis()
            delay(50)
        }
        agora = System.currentTimeMillis()
    }
    AoVirarOCelular(!deVerdade && e.virarReinicia) { e = e.iniciar(System.currentTimeMillis()) }
    SentidoDoCelular(deVerdade, e.deitado) { s ->
        val t = System.currentTimeMillis()
        val nova = e.areia.virar(s, t)
        if (nova != e.areia) e = e.copy(areia = nova, acabou = nova.escorrendo && nova.acabou(t))
    }
    TravarRetrato(deVerdade || e.virarReinicia)
    val restante = if (deVerdade) e.areia.restante(agora) else e.restante(agora)
    val fracao = if (e.duracaoMs > 0) restante.toFloat() / e.duracaoMs else 0f
    // De cabeça para baixo, a ampulheta e o tempo são desenhados virados, para ficarem de pé para quem olha.
    val deCabeca = deVerdade && !e.deitado && e.areia.sentido == -1
    fun reiniciar() {
        val t = System.currentTimeMillis()
        e = if (deVerdade) e.copy(areia = e.areia.iniciar(t), acabou = false) else e.iniciar(t)
    }

    val janela = LocalWindowInfo.current.containerSize
    val deitada = janela.width > janela.height
    val modos: @Composable () -> Unit = {
        OdSegmentado(ModoAmpulheta.entries.map { it to it.nome }, e.modo, { e = e.copy(modo = it, fimEm = null, restanteMs = e.duracaoMs, acabou = false, areia = AreiaAmpulheta(e.duracaoMs, e.duracaoMs, e.areia.sentido)) }, Modifier.fillMaxWidth())
    }
    val desenho: @Composable () -> Unit = {
        // Desenho: tocar reinicia.
        DesenhoAmpulheta(
            fracao,
            Modifier.fillMaxWidth().height(if (deitada) 250.dp else 300.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Reiniciar") { reiniciar() }
                .semantics { contentDescription = "Ampulheta: faltam ${formatarTempo(restante)}" },
            escorrendo = if (deVerdade) e.areia.escorrendo else e.rodando,
        )
    }
    val tempo: @Composable () -> Unit = {
        // Maior enquanto conta, para ler de longe; nos últimos 10 segundos muda de cor (e o número já está pequeno).
        val correndo = if (deVerdade) e.areia.escorrendo else e.rodando
        val estilo = OdTema.tipografia.leituraDestaque
        Text(
            if (e.acabou) "Acabou o tempo" else formatarTempo(restante),
            style = if (e.acabou) estilo else estilo.copy(fontSize = estilo.fontSize * 1.5f, lineHeight = estilo.fontSize * 1.7f),
            color = when { e.acabou -> OdTema.cores.erro.texto; correndo && restante <= 10_000 -> OdTema.cores.aviso.texto; else -> OdTema.cores.texto },
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
    val controles: @Composable ColumnScope.() -> Unit = {
        AtAjuda(
            if (deVerdade && e.deitado) "Deixe o celular deitado na mesa. Virar com a tela para baixo faz a areia escorrer para o outro lado; com a tela para cima, ela volta."
            else if (deVerdade) "Deixe o celular em pé, apoiado. Virar de cabeça para baixo faz a areia escorrer para o outro lado, como numa ampulheta de verdade."
            else "Toque na ampulheta para reiniciar.",
            Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            val t = System.currentTimeMillis()
            if (deVerdade) {
                val a = e.areia
                when {
                    a.escorrendo -> OdBotao("Pausar", { e = e.copy(areia = a.pausar(t)) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Pausar)
                    a.restante(t) in 1 until e.duracaoMs -> OdBotao("Retomar", { e = e.copy(areia = a.retomar(t)) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Iniciar)
                    else -> OdBotao("Iniciar", { reiniciar() }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Iniciar)
                }
            } else when {
                e.rodando -> OdBotao("Pausar", { e = e.pausar(t) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Pausar)
                e.restanteMs in 1 until e.duracaoMs -> OdBotao("Retomar", { e = e.retomar(t) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Iniciar)
                else -> OdBotao("Iniciar", { e = e.iniciar(t) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Iniciar)
            }
            OdBotao("Reiniciar", { reiniciar() }, icone = OdIcones.Restaurar)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            PRESETS.forEach { (ms, rotulo) -> AtChip(rotulo, e.duracaoMs == ms, { e = e.comDuracao(ms) }) }
            AtChip(if (PRESETS.none { it.first == e.duracaoMs }) "Personalizado: ${formatarTempo(e.duracaoMs)}" else "Personalizado", PRESETS.none { it.first == e.duracaoMs }, { personalizado = true })
        }
        if (deVerdade) Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Usar com o celular deitado", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                AtAjuda("Vira com a tela para cima ou para baixo, em vez de em pé. Só vira com o celular parado no lado novo.")
            }
            OdInterruptor(e.deitado, { d ->
                val t = System.currentTimeMillis()
                // O sentido salvo era do outro jeito de segurar: recomeça pausada, cheia em cima, até o sensor ler o novo.
                e = e.copy(deitado = d, acabou = false, areia = AreiaAmpulheta(e.duracaoMs, e.duracaoMs, 1).let { if (e.areia.escorrendo) it.iniciar(t, 1) else it })
            })
        }
        if (!deVerdade) Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Virar o celular reinicia", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                AtAjuda("Usa o acelerômetro só com esta tela aberta.")
            }
            OdInterruptor(e.virarReinicia, { e = e.copy(virarReinicia = it) })
        }
    }
    AtColuna(padding) {
        // Deitado, o desenho fica ao lado do tempo e dos botões: um embaixo do outro, eles saíam da tela.
        if (deitada) Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e4)) {
            Box(Modifier.weight(0.8f)) { desenho() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                tempo()
                controles()
                modos()
            }
        } else {
            modos()
            Column(Modifier.fillMaxWidth().rotate(if (deCabeca) 180f else 0f), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                desenho()
                tempo()
            }
            controles()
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

/** Cores da ampulheta (madeira e areia): são do objeto desenhado, não da interface. */
private val MADEIRA_ESCURA = Color(0xFF6E4220)
private val MADEIRA = Color(0xFF9C6532)
private val MADEIRA_CLARA = Color(0xFFC8925A)
private val AREIA = Color(0xFFE9BC6C)
private val AREIA_ESCURA = Color(0xFFC9923F)

/**
 * Ampulheta desenhada: moldura de madeira com colunas torneadas, vidro curvo com reflexo e areia dourada.
 * A areia de cima afunda no meio conforme escoa e a de baixo forma um monte. [fracao] é o que falta (1 = cheia em cima).
 */
@Composable
fun DesenhoAmpulheta(fracao: Float, modifier: Modifier, escorrendo: Boolean = true) {
    val vidro = OdTema.cores.texto2
    Canvas(modifier) {
        val h = size.height
        val alturaTampa = h * 0.07f
        val larguraTampa = minOf(size.width * 0.62f, h * 0.62f)
        val cx = size.width / 2
        val topo = h * 0.02f
        val base = h * 0.98f
        val y0 = topo + alturaTampa
        val y1 = base - alturaTampa
        val meio = (y0 + y1) / 2
        val larguraVidro = larguraTampa * 0.74f
        val pescoco = larguraVidro * 0.06f
        val f = fracao.coerceIn(0f, 1f)

        // Bulbo: curvas suaves do topo até o pescoço e do pescoço até a base.
        fun bulbo(): Path = Path().apply {
            val l = cx - larguraVidro / 2; val r = cx + larguraVidro / 2
            moveTo(l, y0)
            cubicTo(l, meio - (meio - y0) * 0.25f, cx - pescoco, meio - (meio - y0) * 0.35f, cx - pescoco, meio)
            cubicTo(cx - pescoco, meio + (y1 - meio) * 0.35f, l, y1 - (y1 - meio) * 0.25f, l, y1)
            lineTo(r, y1)
            cubicTo(r, y1 - (y1 - meio) * 0.25f, cx + pescoco, meio + (y1 - meio) * 0.35f, cx + pescoco, meio)
            cubicTo(cx + pescoco, meio - (meio - y0) * 0.35f, r, meio - (meio - y0) * 0.25f, r, y0)
            close()
        }
        val corpo = bulbo()
        drawPath(corpo, Color.White.copy(alpha = 0.06f))
        clipPath(corpo) {
            val areia = Brush.verticalGradient(listOf(AREIA, AREIA_ESCURA))
            // Areia de cima: superfície que afunda no meio conforme escoa.
            if (f > 0.001f) {
                val nivel = meio - (meio - y0) * 0.92f * f
                val afundar = (meio - y0) * 0.18f * (1 - f) + (meio - y0) * 0.04f
                val cima = Path().apply {
                    moveTo(0f, nivel); quadraticTo(cx, nivel + afundar * 2, size.width, nivel)
                    lineTo(size.width, meio); lineTo(0f, meio); close()
                }
                drawPath(cima, areia)
            }
            // Monte de baixo: cresce a partir da base, com o pico no meio.
            val alturaMonte = (y1 - meio) * 0.9f * (1 - f)
            if (alturaMonte > 0.5f) {
                val pico = y1 - alturaMonte
                val monte = Path().apply {
                    moveTo(0f, y1); lineTo(0f, pico + alturaMonte * 0.55f)
                    quadraticTo(cx, pico - alturaMonte * 0.45f, size.width, pico + alturaMonte * 0.55f)
                    lineTo(size.width, y1); close()
                }
                drawPath(monte, areia)
            }
            // Fio de areia caindo enquanto há areia em cima.
            if (escorrendo && f in 0.001f..0.999f) drawLine(AREIA, Offset(cx, meio), Offset(cx, y1 - alturaMonte * 0.9f), strokeWidth = pescoco * 0.9f)
        }
        // Vidro: contorno e um reflexo na esquerda.
        drawPath(corpo, vidro.copy(alpha = 0.7f), style = Stroke(width = 2.5.dp.toPx()))
        drawLine(Color.White.copy(alpha = 0.35f), Offset(cx - larguraVidro * 0.36f, y0 + (meio - y0) * 0.12f), Offset(cx - larguraVidro * 0.30f, y0 + (meio - y0) * 0.55f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.25f), Offset(cx - larguraVidro * 0.30f, y1 - (y1 - meio) * 0.55f), Offset(cx - larguraVidro * 0.36f, y1 - (y1 - meio) * 0.12f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        // Colunas torneadas nas laterais, presas nas tampas.
        val colunaW = larguraTampa * 0.055f
        fun coluna(x: Float, cor: Color) {
            drawRoundRect(cor, Offset(x - colunaW / 2, y0), Size(colunaW, y1 - y0), CornerRadius(colunaW / 2))
            for (k in 1..3) drawOval(MADEIRA_CLARA.copy(alpha = 0.6f), Offset(x - colunaW * 0.8f, y0 + (y1 - y0) * k / 4f - colunaW * 0.5f), Size(colunaW * 1.6f, colunaW))
        }
        coluna(cx - larguraTampa / 2 + colunaW * 1.2f, MADEIRA)
        coluna(cx + larguraTampa / 2 - colunaW * 1.2f, MADEIRA)
        // Tampas de madeira com degradê.
        val madeira = Brush.verticalGradient(listOf(MADEIRA_CLARA, MADEIRA, MADEIRA_ESCURA))
        drawRoundRect(madeira, Offset(cx - larguraTampa / 2, topo), Size(larguraTampa, alturaTampa), CornerRadius(alturaTampa * 0.35f))
        drawRoundRect(madeira, Offset(cx - larguraTampa / 2, y1), Size(larguraTampa, alturaTampa), CornerRadius(alturaTampa * 0.35f))
        drawLine(MADEIRA_CLARA, Offset(cx - larguraTampa / 2 + alturaTampa * 0.3f, topo + alturaTampa * 0.25f), Offset(cx + larguraTampa / 2 - alturaTampa * 0.3f, topo + alturaTampa * 0.25f), strokeWidth = 2.dp.toPx())
    }
}
