package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import androidx.compose.foundation.layout.wrapContentWidth
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.andrexagris.assistentetabuleiro.dados.rememberFoto
import io.github.andrexagris.assistentetabuleiro.logica.DetectorBalanco
import io.github.andrexagris.assistentetabuleiro.logica.Roleta
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.assistentetabuleiro.ui.kit.corJogador
import io.github.andrexagris.assistentetabuleiro.ui.kit.textoSobre
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdCor
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdEvento
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.odVibrar
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

/** Um item da roleta. [cor] é o índice da cor de jogador; só os jogadores têm círculo (com a foto ou a inicial). */
data class ItemRoleta(val nome: String, val cor: Int, val foto: String? = null, val jogador: Boolean = false)

/** Um sorteio: para onde a seta vai (graus acumulados) e o item em que ela para. */
data class GiroRoleta(val angulo: Float, val indice: Int)

/**
 * A janela da roleta: o anel fica parado e a seta gira no meio. O sorteado é escolhido antes, com a mesma chance para
 * todos, e a seta só vai até ele. [aoComecar] (pelo Turno e rodada) mostra "Começa jogando".
 */
@Composable
fun JanelaRoleta(
    itens: List<ItemRoleta>, giro: GiroRoleta?, som: Boolean, balancar: Boolean, aoSortear: (GiroRoleta) -> Unit, aoFechar: () -> Unit,
    aoComecar: ((Int) -> Unit)? = null,
) {
    val n = itens.size
    val c = OdTema.cores
    val nav = LocalNavegacao.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val reduzido = OdTema.movimentoReduzido
    val angulo = remember { Animatable(giro?.angulo ?: 0f) }
    var girando by remember { mutableStateOf(false) }
    val sorteado = giro?.indice?.takeIf { !girando && it < n }
    val apontado by remember(n) { derivedStateOf { Roleta.itemNaSeta(angulo.value, n) } }

    // Um "tec" e um toque de vibração a cada divisória. O som chega depois da primeira composição: ler sempre o atual.
    val tec by rememberUpdatedState(rememberTec(som))
    LaunchedEffect(n) {
        var anterior = Roleta.itemNaSeta(angulo.value, n)
        var ultimo = 0L
        snapshotFlow { angulo.value }.collect { a ->
            val k = Roleta.itemNaSeta(a, n)
            if (k == anterior) return@collect
            anterior = k
            val agora = System.nanoTime()
            // No máximo uns 25 por segundo: mais que isso vira zumbido, no som e na mão.
            if (!girando || agora - ultimo < 40_000_000L) return@collect
            ultimo = agora
            tec?.tocar()
            odVibrar(contexto, OdEvento.Toque)
        }
    }

    fun sortear() {
        if (girando || n < 2) return
        val alvo = Random.nextInt(n)
        val final = Roleta.anguloFinal(angulo.value % 360f, alvo, n, voltas = 5 + Random.nextInt(2))
        girando = true
        aoSortear(GiroRoleta(final, alvo))
        escopo.launch {
            angulo.snapTo(angulo.value % 360f)
            if (reduzido) { angulo.snapTo(final); odVibrar(contexto, OdEvento.Toque) }
            else angulo.animateTo(final, tween(4200 + Random.nextInt(1000), easing = CubicBezierEasing(0.12f, 0.6f, 0.2f, 1f)))
            girando = false
        }
    }
    if (balancar) AoBalancar { sortear() }

    Dialog(aoFechar, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BoxWithConstraints(
            Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClick = aoFechar).safeDrawingPadding().padding(OdEspacos.e3),
            contentAlignment = Alignment.Center,
        ) {
            val deitado = maxWidth > maxHeight
            val alturaTela = maxHeight
            val forma = RoundedCornerShape(CANTO_JANELA)
            val dentro = Modifier.widthIn(max = if (deitado) 820.dp else 460.dp).fillMaxWidth()
                .background(c.superficieElevada, forma).border(1.dp, c.primaria.cor, forma)
                .clickable(remember { MutableInteractionSource() }, indication = null) {}
                .padding(OdEspacos.e4)
            val resultado = @Composable { Resultado(itens, n, sorteado, girando, apontado) }
            val botoes = @Composable {
                if (balancar) AtAjuda("Balance o celular para sortear de novo", Modifier.fillMaxWidth().wrapContentWidth())
                OdBotao("Escolher pelo toque", { aoFechar(); nav.abrir("mesa.dedo") }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Terciario, icone = AtIcones.Fingerprint, navega = true)
                OdBotao(if (girando) "Sorteando…" else "Sortear", { sortear() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.ArrowsShuffle, habilitado = !girando)
                if (aoComecar != null) OdBotao("Começa jogando", { sorteado?.let(aoComecar) }, Modifier.fillMaxWidth(), icone = AtIcones.Flag, habilitado = sorteado != null)
                OdBotao("Fechar", aoFechar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Terciario)
            }
            Column(dentro, verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Roleta", style = OdTema.tipografia.uiTitulo, color = c.texto, modifier = Modifier.weight(1f).semantics { heading() })
                    Box(Modifier.background(c.superficieAlta, CircleShape)) { OdBotaoIcone(OdIcones.Fechar, "Fechar a roleta", aoFechar) }
                }
                if (deitado) Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e4), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(minOf(alturaTela - 96.dp, 420.dp))) { Anel(itens, sorteado) { angulo.value } }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) { resultado(); botoes() }
                } else Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2), horizontalAlignment = Alignment.CenterHorizontally) {
                    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        // Tela baixa: o anel cede antes dos botões.
                        Box(Modifier.fillMaxWidth().height(minOf(maxWidth, maxOf(alturaTela - 380.dp, 220.dp)))) { Anel(itens, sorteado) { angulo.value } }
                    }
                    resultado(); botoes()
                }
            }
        }
    }
}

private val CANTO_JANELA = 28.dp

/** O nome do sorteado, grande e na cor dele. Com itens demais para as etiquetas, mostra o item apontado o tempo todo. */
@Composable
private fun Resultado(itens: List<ItemRoleta>, n: Int, sorteado: Int?, girando: Boolean, apontado: Int) {
    val semEtiqueta = n > Roleta.MAX_COM_ETIQUETA
    val mostrar = sorteado ?: apontado.takeIf { semEtiqueta }
    Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
        if (mostrar == null || mostrar >= n) { if (!girando) AtAjuda("Toque em Sortear."); return@Box }
        val item = itens[mostrar]
        val cor = clara(corJogador(item.cor))
        Text(
            item.nome, color = cor, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = OdTema.tipografia.leituraDestaque.copy(fontWeight = FontWeight.Bold, shadow = if (sorteado != null) Shadow(cor.copy(alpha = 0.55f), blurRadius = 22f) else null),
            // Só o resultado é falado; os nomes passando durante o giro, não.
            modifier = if (sorteado != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "Sorteado: ${item.nome}" } else Modifier.clearAndSetSemantics { },
        )
    }
}

/** A cor do jogador, clareada o bastante para texto e brilho sobre o fundo escuro. */
private fun clara(cor: Color) = lerp(cor, Color.White, 0.25f)

/** O anel com as etiquetas e os círculos (parados) e a seta por cima, a única parte que muda durante o giro. */
@Composable
private fun Anel(itens: List<ItemRoleta>, sorteado: Int?, angulo: () -> Float) {
    val n = itens.size
    val c = OdTema.cores
    val cores = itens.map { corJogador(it.cor) }
    val descricao = "Roleta com $n itens" + if (n <= Roleta.MAX_COM_ETIQUETA) ": " + itens.joinToString(", ") { it.nome } else ""
    BoxWithConstraints(Modifier.fillMaxSize().clearAndSetSemantics { contentDescription = descricao }) {
        // O desenho pode ser mais largo que o anel: a sobra é das etiquetas dos lados.
        val largura = maxWidth
        val altura = maxHeight
        val fora = minOf(largura, altura) / 2 - 4.dp
        val dentro = fora * 0.8f
        Canvas(Modifier.fillMaxSize()) { desenharAnel(cores, sorteado, fora.toPx(), dentro.toPx(), c.fundo) }
        if (n <= Roleta.MAX_COM_ETIQUETA) Etiquetas(itens, cores, sorteado, largura, altura, fora, dentro)
        val ouro = c.familias[OdCor.Dourado.ordinal].cor
        Canvas(Modifier.fillMaxSize()) { drawCircle(c.bordaControle, fora.toPx() * 0.17f, style = Stroke(1.dp.toPx())) }
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = angulo() }) { desenharSeta(ouro, fora.toPx()) }
    }
}

@Composable
private fun Etiquetas(itens: List<ItemRoleta>, cores: List<Color>, sorteado: Int?, larguraDesenho: Dp, alturaDesenho: Dp, fora: Dp, dentro: Dp) {
    val n = itens.size
    val c = OdTema.cores
    val d = LocalDensity.current
    // Tamanhos presos ao anel, não à letra do sistema: ela estouraria os arcos. O nome grande embaixo segue a letra.
    val letra = with(d) { (if (n <= 8) 12.dp else 11.dp).toSp() }
    val estilo = OdTema.tipografia.uiMedio.copy(fontSize = letra, lineHeight = letra * 1.2f)
    val altura = if (n <= 8) 26.dp else 20.dp
    val margem = if (n <= 8) 7.dp else 4.dp
    val comCirculo = n <= Roleta.MAX_COM_CIRCULO && itens.all { it.jogador }
    val maiorCirculo = if (!comCirculo) 0.dp else if (n <= 4) 22.dp else if (n <= 6) 19.dp else 16.dp
    val medidor = rememberTextMeasurer()
    val (raioCirculo, lugares) = remember(itens, larguraDesenho, alturaDesenho, estilo) {
        with(d) {
            val naturais = itens.map { maxOf(medidor.measure(it.nome, estilo, maxLines = 1).size.width + 2 + margem.toPx() * 2, altura.toPx() * 1.2f) }
            // O círculo diminui antes de um nome precisar ser abreviado.
            fun tentar(circulo: Dp) = circulo to Roleta.disposicao(
                naturais, larguraMax = 112.dp.toPx(), altura = altura.toPx(), metadeX = larguraDesenho.toPx() / 2, metadeY = alturaDesenho.toPx() / 2, raioFora = fora.toPx(), raioDentro = dentro.toPx(),
                raioCirculo = circulo.toPx(), raioSeta = fora.toPx() * TAMANHO_SETA, folga = 3.dp.toPx(),
            )
            val tentativas = (if (comCirculo) listOf(1f, 0.9f, 0.8f, 0.7f, 0.6f) else listOf(1f)).asSequence().map { tentar(maiorCirculo * it) }
            tentativas.firstOrNull { (_, l) -> l.indices.all { l[it].largura >= naturais[it] - 1 } } ?: tentar(maiorCirculo * 0.8f)
        }
    }
    val centroX = larguraDesenho / 2
    val centroY = alturaDesenho / 2
    itens.forEachIndexed { k, item ->
        val l = lugares[k]
        val cor = cores[k]
        val escolhido = k == sorteado
        val opacidade = if (sorteado == null || escolhido) 1f else APAGADO
        val largura = with(d) { l.largura.toDp() }
        Box(
            Modifier.offset(centroX + with(d) { l.x.toDp() } - largura / 2, centroY + with(d) { l.y.toDp() } - altura / 2).size(largura, altura).alpha(opacidade)
                .background(c.fundo, RoundedCornerShape(altura / 2)).border(if (escolhido) 2.dp else 1.dp, if (escolhido) clara(cor) else c.bordaControle, RoundedCornerShape(altura / 2))
                .padding(horizontal = margem),
            contentAlignment = Alignment.Center,
        ) { Text(item.nome, style = estilo, color = c.texto, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        if (comCirculo) {
            val foto = rememberFoto(item.foto)
            Box(
                Modifier.offset(centroX + with(d) { l.circuloX.toDp() } - raioCirculo, centroY + with(d) { l.circuloY.toDp() } - raioCirculo).size(raioCirculo * 2).alpha(opacidade)
                    .clip(CircleShape).background(lerp(c.fundo, cor, 0.35f), CircleShape).border(if (escolhido) 3.dp else 2.dp, if (escolhido) clara(cor) else cor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (foto != null) Image(foto, null, Modifier.fillMaxSize().padding(2.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                else {
                    val t = with(d) { (raioCirculo * 0.95f).toSp() }
                    Text(inicial(item.nome), style = OdTema.tipografia.uiTitulo.copy(fontSize = t, lineHeight = t, fontWeight = FontWeight.Bold), color = textoSobre(lerp(c.fundo, cor, 0.35f)), maxLines = 1)
                }
            }
        }
    }
}

/** A primeira letra (ou emoji inteiro) do nome. */
internal fun inicial(nome: String): String = nome.trim().let { if (it.isEmpty()) "?" else String(Character.toChars(it.codePointAt(0))).uppercase() }

/** Os que não saíram, no resultado. */
private const val APAGADO = 0.5f

/** Comprimento da seta, em relação ao raio do anel. */
private const val TAMANHO_SETA = 0.32f

private fun DrawScope.desenharAnel(cores: List<Color>, sorteado: Int?, fora: Float, dentro: Float, escuro: Color) {
    val n = cores.size
    val arco = 360f / n
    val faixa = fora - dentro
    drawCircle(escuro, fora)
    fun caixa(r: Float) = Offset(center.x - r, center.y - r) to Size(2 * r, 2 * r)
    cores.forEachIndexed { k, cor ->
        // Ângulo do Compose: 0° é a direita; o arco 0 é centrado no alto.
        val inicio = -90f + (k - 0.5f) * arco
        val escolhido = k == sorteado
        val forca = when { sorteado == null -> 0.34f; escolhido -> 0.62f; else -> 0.12f }
        // Brilho para dentro, na cor do arco, sumindo até o centro.
        val (o, t) = caixa(dentro)
        drawArc(Brush.radialGradient(0f to cor.copy(alpha = 0f), 0.35f to cor.copy(alpha = forca * 0.12f), 1f to cor.copy(alpha = forca), center = center, radius = dentro), inicio, arco, true, o, t)
        val (oF, tF) = caixa(dentro + faixa / 2)
        drawArc(cor.copy(alpha = if (sorteado == null || escolhido) 1f else APAGADO), inicio, arco, false, oF, tF, style = Stroke(faixa))
    }
    // Divisórias finas e escuras, só na faixa.
    val traco = if (n <= 40) 2.dp.toPx() else 1.dp.toPx()
    for (k in 0 until n) {
        val a = Math.toRadians(-90.0 + (k - 0.5) * arco)
        val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
        drawLine(escuro, center + dir * dentro, center + dir * fora, strokeWidth = traco)
    }
    // O sorteado: borda mais grossa em volta do arco, com um brilho por fora dela.
    if (sorteado != null && sorteado < n) {
        val cor = lerp(cores[sorteado], Color.White, 0.45f)
        val inicio = -90f + (sorteado - 0.5f) * arco
        val contorno = Path().apply {
            arcTo(androidx.compose.ui.geometry.Rect(center, fora), inicio, arco, true)
            arcTo(androidx.compose.ui.geometry.Rect(center, dentro), inicio + arco, -arco, false)
            close()
        }
        listOf(9f to 0.14f, 6f to 0.22f).forEach { (l, alfa) -> drawPath(contorno, cor.copy(alpha = alfa), style = Stroke(l.dp.toPx())) }
        drawPath(contorno, cor, style = Stroke(3.dp.toPx()))
    }
}

/** Ponta de flecha apontada para cima, com uma face clara e outra escura. */
private fun DrawScope.desenharSeta(ouro: Color, raio: Float) {
    val ponta = Offset(center.x, center.y - raio * TAMANHO_SETA)
    val base = center.y + raio * 0.17f
    val meia = raio * 0.14f
    val dobra = Offset(center.x, center.y + raio * 0.08f)
    fun face(sinal: Float) = Path().apply { moveTo(ponta.x, ponta.y); lineTo(center.x + sinal * meia, base); lineTo(dobra.x, dobra.y); close() }
    drawPath(face(-1f), lerp(ouro, Color.White, 0.22f))
    drawPath(face(1f), lerp(ouro, Color.Black, 0.42f))
}

/** Chama [aoBalancar] quando o celular é balançado; o acelerômetro só fica ligado com a janela aberta e o app à frente. */
@Composable
private fun AoBalancar(aoBalancar: () -> Unit) {
    val contexto = LocalContext.current
    val acao by rememberUpdatedState(aoBalancar)
    var aFrente by remember { mutableStateOf(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { aFrente = false }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { aFrente = true }
    DisposableEffect(aFrente) {
        val sm = contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (!aFrente || sensor == null) return@DisposableEffect onDispose { }
        val detector = DetectorBalanco()
        val ouvinte = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { if (detector.ler(e.values[0], e.values[1], e.values[2], e.timestamp / 1_000_000)) acao() }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.registerListener(ouvinte, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(ouvinte) }
    }
}
