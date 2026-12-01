package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.Chaves
import io.github.andrexagris.assistentetabuleiro.logica.Roleta
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtResultado
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class ModoRoleta(val nome: String) { Numeros("Números"), Letras("Letras"), Lista("Lista") }

/** Configuração e último resultado da roleta (dentro do estado dos sorteios). */
@Serializable
data class EstadoRoleta(
    val modo: ModoRoleta = ModoRoleta.Numeros,
    val de: Int = 1,
    val ate: Int = 10,
    val semRaras: Boolean = false,
    val lista: Int = 0,
    val som: Boolean = true,
    /** Onde a roleta parou (graus acumulados), para reabrir do mesmo jeito. */
    val angulo: Float = 0f,
    val resultado: String? = null,
)

/**
 * Cores das fatias, como numa roleta de programa de TV: vivas e alternadas. São do objeto desenhado, não da
 * interface (como os dados e as cartas).
 */
private val CORES_FATIA = listOf(
    Color(0xFFE53935), Color(0xFFFDD835), Color(0xFF1E88E5), Color(0xFF43A047),
    Color(0xFFFB8C00), Color(0xFF8E24AA), Color(0xFF00ACC1), Color(0xFFD81B60),
)
private val ARO = Color(0xFF2B1B4A)
private val LAMPADA = Color(0xFFFFF3B0)
private val PONTEIRO = Color(0xFFFFFFFF)

@Composable
fun SorteioRoleta(r: EstadoRoleta, mudar: (EstadoRoleta) -> Unit, aoResultado: (String) -> Unit) {
    val salvas by remember { Armazem.estado(Chaves.LISTAS_SALVAS) { ListasSalvas() } }
    val itens = when (r.modo) {
        ModoRoleta.Numeros -> Roleta.numeros(r.de, r.ate)
        ModoRoleta.Letras -> Roleta.letras(r.semRaras)
        ModoRoleta.Lista -> salvas.listas.getOrNull(r.lista)?.itens.orEmpty()
    }
    val n = itens.size
    val escopo = rememberCoroutineScope()
    val reduzido = OdTema.movimentoReduzido
    val angulo = remember { Animatable(r.angulo) }
    val chute = remember { Animatable(0f) } // o ponteiro bate em cada divisa e volta
    var girando by remember { mutableStateOf(false) }
    val som = rememberTec(r.som)

    // A cada fatia que passa pelo ponteiro: "tec" e o ponteiro dá um tranco. Só enquanto gira.
    LaunchedEffect(n) {
        if (n < 2) return@LaunchedEffect
        var anterior = Roleta.fatiaNoPonteiro(angulo.value, n)
        var ultimoTec = 0L
        snapshotFlow { angulo.value }.collect { a ->
            val f = Roleta.fatiaNoPonteiro(a, n)
            if (f != anterior) {
                anterior = f
                val agora = System.nanoTime()
                if (agora - ultimoTec > 28_000_000L) { // no máximo uns 35 por segundo, para o som não embolar
                    ultimoTec = agora
                    som?.tocar()
                    escopo.launch { chute.snapTo(-18f); chute.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 900f)) }
                }
            }
        }
    }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.widthIn(max = 380.dp).fillMaxWidth().aspectRatio(1f)
                .semantics { contentDescription = if (n < 2) "Roleta vazia" else "Roleta com $n fatias" },
        ) {
            DesenhoRoleta(itens, angulo.value, chute.value)
        }
    }
    // Resultado num espaço fixo embaixo da roleta, para ela não pular quando ele aparece.
    Box(Modifier.fillMaxWidth().heightIn(min = 64.dp), contentAlignment = Alignment.Center) {
        val texto = r.resultado?.takeIf { !girando }
        if (texto != null) AtResultado(texto)
        else if (!girando) AtAjuda(if (n < 2) "A roleta precisa de pelo menos 2 fatias." else "Toque em Girar.")
    }
    OdBotao(if (girando) "Girando…" else "Girar", {
        if (n < 2 || girando) return@OdBotao
        val alvo = Random.nextInt(n)
        val final = Roleta.anguloFinal(angulo.value, alvo, n, voltas = 5 + Random.nextInt(3), desvio = Random.nextFloat() - 0.5f)
        girando = true
        escopo.launch {
            if (reduzido) angulo.snapTo(final)
            // Arranca rápido e desacelera devagar até parar, como a roleta de programa de TV.
            else angulo.animateTo(final, tween(5200 + Random.nextInt(1400), easing = CubicBezierEasing(0.15f, 0.55f, 0.2f, 1f)))
            girando = false
            mudar(r.copy(angulo = final % 360f, resultado = itens[alvo]))
            aoResultado(itens[alvo])
        }
    }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Refresh, habilitado = n >= 2 && !girando)

    AtPainel {
        OdSegmentado(ModoRoleta.entries.map { it to it.nome }, r.modo, { if (!girando) mudar(r.copy(modo = it, resultado = null)) }, Modifier.fillMaxWidth())
        when (r.modo) {
            ModoRoleta.Numeros -> {
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    AtCampoNumero(r.de, { mudar(r.copy(de = it ?: 0, resultado = null)) }, "De", Modifier.weight(1f), negativo = true)
                    AtCampoNumero(r.ate, { mudar(r.copy(ate = it ?: 0, resultado = null)) }, "Até", Modifier.weight(1f), negativo = true)
                }
                AtAjuda(
                    when {
                        r.ate < r.de -> "O \"até\" precisa ser maior ou igual ao \"de\"."
                        r.ate.toLong() - r.de + 1 > Roleta.MAX_FATIAS -> "No máximo ${Roleta.MAX_FATIAS} fatias."
                        else -> "$n fatias."
                    },
                )
            }
            ModoRoleta.Letras -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sem K, W, Y, X e Q", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                OdInterruptor(r.semRaras, { mudar(r.copy(semRaras = it, resultado = null)) })
            }
            ModoRoleta.Lista -> {
                if (salvas.listas.isEmpty()) AtAjuda("Crie uma lista no sorteio de Lista.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    salvas.listas.forEachIndexed { i, l -> AtChip(l.nome, i == r.lista, { mudar(r.copy(lista = i, resultado = null)) }) }
                }
                AtAjuda(if (n < 2) "A roleta precisa de pelo menos 2 itens. As listas são editadas no sorteio de Lista." else "$n fatias. As listas são editadas no sorteio de Lista.")
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Som", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                AtAjuda("O \"tec, tec, tec\" das fatias passando.")
            }
            OdInterruptor(r.som, { mudar(r.copy(som = it)) })
        }
    }
}

/**
 * A roleta: fatias coloridas com os rótulos na direção do raio, aro escuro com lâmpadas nas divisas, miolo e o
 * ponteiro no topo ([chute]: o tranco, em graus, quando bate numa divisa).
 */
@Composable
private fun DesenhoRoleta(itens: List<String>, graus: Float, chute: Float) {
    val medidor = rememberTextMeasurer()
    val corVazia = OdTema.cores.superficieSutil
    Canvas(Modifier.fillMaxSize()) {
        val n = itens.size
        val raioTotal = size.minDimension / 2
        val c = center
        val aro = raioTotal * 0.075f
        val raio = raioTotal - aro
        val topoRoleta = raioTotal * 0.10f // espaço para o ponteiro
        val r0 = raio - topoRoleta * 0.5f
        val centro = Offset(c.x, c.y + topoRoleta * 0.25f)
        // Aro com lâmpadas.
        drawCircle(ARO, r0 + aro, centro)
        if (n < 2) {
            drawCircle(corVazia, r0, centro)
        } else {
            val fatia = 360f / n
            rotate(graus, pivot = centro) {
                for (k in 0 until n) {
                    // Ângulos do Compose: 0° = direita; o topo é -90°.
                    drawArc(corDaFatia(k, n), -90f + k * fatia, fatia, true, Offset(centro.x - r0, centro.y - r0), Size(r0 * 2, r0 * 2))
                }
                // Divisas finas.
                if (n <= 120) for (k in 0 until n) {
                    val a = Math.toRadians((-90.0 + k * fatia))
                    drawLine(Color(0x55000000), centro, Offset(centro.x + r0 * cos(a).toFloat(), centro.y + r0 * sin(a).toFloat()), strokeWidth = 1.2f)
                }
                // Rótulos, do lado de fora para dentro, ao longo do raio do meio da fatia.
                val corda = (2 * PI * r0 * 0.62 / n).toFloat()
                var alturaFonte = min(corda * 0.75f, r0 * 0.14f)
                // Diminui a letra até o rótulo mais comprido caber no raio (com um mínimo; abaixo dele, corta com "…").
                val larguraMax = r0 * 0.66f
                val maisLargo = itens.maxOf { medidor.measure(it, TextStyle(fontSize = (alturaFonte / density).sp, fontWeight = FontWeight.Bold)).size.width }
                if (maisLargo > larguraMax) alturaFonte = maxOf(alturaFonte * larguraMax / maisLargo, 10.dp.toPx())
                if (alturaFonte >= 7.dp.toPx()) {
                    val estilo = TextStyle(fontSize = (alturaFonte / density).sp, fontWeight = FontWeight.Bold)
                    for (k in 0 until n) {
                        val meio = -90f + (k + 0.5f) * fatia
                        // Texto escuro nas fatias claras (amarelo, ciano), branco nas outras.
                        val claro = corDaFatia(k, n).luminance() > 0.45f
                        val cor = if (claro) Color(0xFF1B1430) else Color.White
                        val texto = medidor.measure(itens[k], estilo.copy(color = cor), overflow = TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = larguraMax.toInt()))
                        rotate(meio, pivot = centro) {
                            // Texto deitado sobre o raio, terminando perto da borda.
                            drawText(texto, topLeft = Offset(centro.x + r0 * 0.93f - texto.size.width, centro.y - texto.size.height / 2f))
                        }
                    }
                }
                // Lâmpadas no aro, uma por divisa (no máximo 40).
                val lampadas = if (n <= 40) n else 40
                for (k in 0 until lampadas) {
                    val a = Math.toRadians(-90.0 + k * 360.0 / lampadas)
                    val p = Offset(centro.x + (r0 + aro / 2) * cos(a).toFloat(), centro.y + (r0 + aro / 2) * sin(a).toFloat())
                    drawCircle(LAMPADA, aro * 0.26f, p)
                }
            }
        }
        // Miolo.
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6D5), Color(0xFFE0A93B)), centro, r0 * 0.16f), r0 * 0.15f, centro)
        drawCircle(ARO, r0 * 0.15f, centro, style = Stroke(r0 * 0.025f))
        // Ponteiro no topo, apontando para baixo; gira um pouco em volta da base quando bate.
        val base = Offset(centro.x, centro.y - r0 - aro * 0.9f)
        rotate(chute, pivot = base) {
            val ponta = Offset(base.x, base.y + aro * 2.6f)
            val ponteiro = Path().apply {
                moveTo(base.x - aro * 1.1f, base.y - aro * 0.4f)
                lineTo(base.x + aro * 1.1f, base.y - aro * 0.4f)
                lineTo(ponta.x, ponta.y)
                close()
            }
            drawPath(ponteiro, PONTEIRO)
            drawPath(ponteiro, ARO, style = Stroke(aro * 0.22f))
            drawCircle(Color(0xFFE53935), aro * 0.42f, base)
        }
    }
}

/** Cor de cada fatia, alternando a paleta; a última nunca repete a cor da primeira, que fica do lado dela. */
private fun corDaFatia(k: Int, n: Int): Color {
    var i = k % CORES_FATIA.size
    if (k == n - 1 && i == 0 && n > 1) i = 2
    return CORES_FATIA[i]
}

/** O "tec" da roleta: um clique curto gerado na hora (sem arquivo de áudio), tocado pelo SoundPool. */
class SomTec(contexto: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(4)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private var id = 0
    private var pronto = false

    init {
        val arquivo = File(contexto.cacheDir, "tec.wav")
        if (!arquivo.exists()) FileOutputStream(arquivo).use { it.write(wavTec()) }
        pool.setOnLoadCompleteListener { _, _, status -> pronto = status == 0 }
        id = pool.load(arquivo.path, 1)
    }

    fun tocar() { if (pronto) pool.play(id, 0.9f, 0.9f, 1, 0, 1f) }

    fun liberar() = pool.release()

    private fun wavTec(): ByteArray {
        val taxa = 44_100
        val n = taxa * 22 / 1000 // 22 ms
        val r = Random(42)
        val amostras = ShortArray(n) { i ->
            val t = i.toDouble() / taxa
            // Batida de madeira/plástico: ruído com decaimento rápido mais um tom agudo curto.
            val env = exp(-t * 260)
            val v = (r.nextDouble() * 2 - 1) * 0.55 * env + sin(2 * PI * 2300 * t) * 0.6 * exp(-t * 420)
            (v.coerceIn(-1.0, 1.0) * 30_000).toInt().toShort()
        }
        val dados = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN).apply { amostras.forEach { putShort(it) } }.array()
        return ByteBuffer.allocate(44 + dados.size).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + dados.size); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1); putInt(taxa); putInt(taxa * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(dados.size); put(dados)
        }.array()
    }
}

/** O som existe só com a tela aberta e o som ligado; é liberado ao sair. */
@Composable
private fun rememberTec(ligado: Boolean): SomTec? {
    val contexto = LocalContext.current
    var som by remember { mutableStateOf<SomTec?>(null) }
    DisposableEffect(ligado) {
        if (!ligado) { som = null; return@DisposableEffect onDispose { } }
        val s = SomTec(contexto.applicationContext)
        som = s
        onDispose { s.liberar(); som = null }
    }
    return som
}
