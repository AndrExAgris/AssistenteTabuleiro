package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.translate
import io.github.andrexagris.assistentetabuleiro.logica.comNovo
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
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
import androidx.compose.runtime.rememberUpdatedState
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
    val historico: List<String> = emptyList(),
)

/**
 * Cores das fatias, vivas como numa roleta de programa de TV. São do objeto desenhado, não da interface (como os
 * dados e as cartas). Por cima delas vai um degradê que dá volume (mais claro no meio, mais escuro na borda).
 */
private val CORES_FATIA = listOf(
    Color(0xFFE5383B), Color(0xFFFFBA08), Color(0xFF3A86FF), Color(0xFF2DC653),
    Color(0xFFF48C06), Color(0xFF8338EC), Color(0xFF00B4D8), Color(0xFFFF006E),
)
private val OURO_CLARO = Color(0xFFFFE8A3)
private val OURO = Color(0xFFE0A93B)
private val OURO_ESCURO = Color(0xFF8A5A12)
private val CONTORNO = Color(0xFF2A1A08)
private val LAMPADA = Color(0xFFFFF6D0)
private val PONTEIRO = Color(0xFFD62839)

@Composable
fun TelaRoleta(padding: PaddingValues) {
    var r by remember { Armazem.estado("roleta") { EstadoRoleta() } }
    AtColuna(padding) {
        SorteioRoleta(r, { r = it }) { angulo, texto -> r = r.copy(angulo = angulo, resultado = texto, historico = r.historico.comNovo(texto, 12)) }
        if (r.historico.size > 1) AtPainel(titulo = "Anteriores") {
            r.historico.drop(1).forEach { Text(it, style = OdTema.tipografia.ui, color = OdTema.cores.texto2) }
        }
    }
}

@Composable
private fun SorteioRoleta(r: EstadoRoleta, mudar: (EstadoRoleta) -> Unit, aoSortear: (angulo: Float, resultado: String) -> Unit) {
    var salvas by remember { Armazem.estado(Chaves.LISTAS_SALVAS) { ListasSalvas() } }
    var editando by remember { mutableStateOf<Int?>(null) }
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
    // O SoundPool só existe depois da primeira composição (rememberTec cria no DisposableEffect), e o efeito abaixo
    // não recomeça quando ele fica pronto: por isso o efeito lê o som atual por rememberUpdatedState (senão guardaria
    // o null da primeira composição e a roleta giraria muda).
    val som by rememberUpdatedState(rememberTec(r.som))

    // A cada fatia que passa pelo ponteiro: "tec" e o ponteiro dá um tranco. Só enquanto gira. Como cada tec é uma
    // fatia passando, o som acelera e desacelera junto com a roleta.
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
        // O resultado é salvo já no começo (e só aparece quando a roleta para): sair no meio do giro não perde o
        // sorteio, e o que se mudar durante o giro não é apagado quando ele termina.
        aoSortear(final % 360f, itens[alvo])
        escopo.launch {
            if (reduzido) angulo.snapTo(final)
            // Arranca rápido e desacelera devagar até parar, como a roleta de programa de TV.
            else angulo.animateTo(final, tween(5200 + Random.nextInt(1400), easing = CubicBezierEasing(0.15f, 0.55f, 0.2f, 1f)))
            girando = false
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                    salvas.listas.forEachIndexed { i, l -> AtChip(l.nome, i == r.lista, { mudar(r.copy(lista = i, resultado = null)) }, marca = false) }
                    OdBotao("Nova lista", {
                        salvas = salvas.copy(listas = salvas.listas + ListaSalva("Lista ${salvas.listas.size + 1}", emptyList()))
                        mudar(r.copy(lista = salvas.listas.lastIndex, resultado = null)); editando = salvas.listas.lastIndex
                    }, tipo = OdTipoBotao.Terciario, icone = AtIcones.Plus)
                }
                if (salvas.listas.getOrNull(r.lista) != null) OdBotao("Editar a lista", { editando = r.lista }, Modifier.fillMaxWidth(), icone = AtIcones.Pencil)
                AtAjuda(if (n < 2) "A roleta precisa de pelo menos 2 itens. Um item por linha na lista." else "$n fatias. As mesmas listas do sorteio de Lista.")
            }
        }
        editando?.let { i ->
            val l = salvas.listas.getOrNull(i) ?: return@let
            var nome by remember(i) { mutableStateOf(l.nome) }
            var itensTexto by remember(i) { mutableStateOf(l.itens.joinToString("\n")) }
            AtDialogo("Editar a lista", "Um item por linha.", "Salvar", {
                val nova = ListaSalva(nome.ifBlank { l.nome }, itensTexto.lines().map { it.trim() }.filter { it.isNotEmpty() })
                salvas = salvas.copy(listas = salvas.listas.mapIndexed { k, x -> if (k == i) nova else x })
                mudar(r.copy(resultado = null)); editando = null
            }, { editando = null }) {
                AtCampoTexto(nome, { nome = it }, "Nome da lista")
                OutlinedTextField(itensTexto, { itensTexto = it }, label = { Text("Itens") }, textStyle = OdTema.tipografia.ui, modifier = Modifier.fillMaxWidth().height(200.dp).padding(top = OdEspacos.e2))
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
 * A roleta: sombra no chão, fatias com volume e divisas brancas, aro dourado com lâmpadas acesas, miolo dourado e o
 * ponteiro vermelho no topo ([chute]: o tranco, em graus, quando bate numa divisa). Desenho parado: só muda quando
 * a roleta gira.
 */
@Composable
private fun DesenhoRoleta(itens: List<String>, graus: Float, chute: Float) {
    val medidor = rememberTextMeasurer()
    val corVazia = OdTema.cores.superficieSutil
    Canvas(Modifier.fillMaxSize()) {
        val n = itens.size
        val raioTotal = size.minDimension / 2
        val aro = raioTotal * 0.085f
        val espacoPonteiro = raioTotal * 0.09f
        val r0 = raioTotal - aro - espacoPonteiro * 0.5f
        val centro = Offset(size.width / 2, size.height / 2 + espacoPonteiro * 0.25f)
        val rAro = r0 + aro
        // Sombra embaixo da roleta.
        drawCircle(Brush.radialGradient(listOf(Color(0x66000000), Color.Transparent), centro + Offset(0f, aro * 0.7f), rAro * 1.12f), rAro * 1.12f, centro + Offset(0f, aro * 0.7f))
        // Aro dourado (degradê em volta, como metal) com filetes escuros.
        drawCircle(Brush.sweepGradient(listOf(OURO_CLARO, OURO, OURO_ESCURO, OURO, OURO_CLARO, OURO, OURO_ESCURO, OURO, OURO_CLARO), centro), rAro, centro)
        drawCircle(CONTORNO, rAro, centro, style = Stroke(aro * 0.10f))
        drawCircle(CONTORNO.copy(alpha = 0.6f), r0 + aro * 0.06f, centro, style = Stroke(aro * 0.12f))
        if (n < 2) {
            drawCircle(corVazia, r0, centro)
        } else {
            val fatia = 360f / n
            rotate(graus, pivot = centro) {
                for (k in 0 until n) {
                    // Ângulos do Compose: 0° = direita; o topo é -90°.
                    drawArc(corDaFatia(k, n), -90f + k * fatia, fatia, true, Offset(centro.x - r0, centro.y - r0), Size(r0 * 2, r0 * 2))
                }
                // Volume: claro no meio, escuro na borda.
                drawCircle(Brush.radialGradient(0f to Color(0x33FFFFFF), 0.55f to Color.Transparent, 1f to Color(0x40000000), center = centro, radius = r0), r0, centro)
                // Divisas brancas.
                if (n <= 120) for (k in 0 until n) {
                    val a = Math.toRadians((-90.0 + k * fatia))
                    drawLine(Color(0xCCFFFFFF), centro, Offset(centro.x + r0 * cos(a).toFloat(), centro.y + r0 * sin(a).toFloat()), strokeWidth = if (n <= 40) 2.dp.toPx() else 1.dp.toPx())
                }
                // Rótulos ao longo do raio do meio da fatia; a letra diminui até o mais comprido caber.
                val corda = (2 * PI * r0 * 0.62 / n).toFloat()
                var alturaFonte = min(corda * 0.75f, r0 * 0.14f)
                val larguraMax = r0 * 0.62f
                val maisLargo = itens.maxOf { medidor.measure(it, TextStyle(fontSize = (alturaFonte / density).sp, fontWeight = FontWeight.Bold)).size.width }
                if (maisLargo > larguraMax) alturaFonte = maxOf(alturaFonte * larguraMax / maisLargo, 10.dp.toPx())
                if (alturaFonte >= 7.dp.toPx()) {
                    val estilo = TextStyle(fontSize = (alturaFonte / density).sp, fontWeight = FontWeight.ExtraBold)
                    for (k in 0 until n) {
                        val meio = -90f + (k + 0.5f) * fatia
                        val claro = corDaFatia(k, n).luminance() > 0.5f
                        val cor = if (claro) Color(0xFF2A1A08) else Color.White
                        val sombra = Shadow(if (claro) Color(0x55FFFFFF) else Color(0x88000000), Offset(0f, 1.5f), 3f)
                        val texto = medidor.measure(itens[k], estilo.copy(color = cor, shadow = sombra), overflow = TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = larguraMax.toInt()))
                        rotate(meio, pivot = centro) {
                            drawText(texto, topLeft = Offset(centro.x + r0 * 0.90f - texto.size.width, centro.y - texto.size.height / 2f))
                        }
                    }
                }
                // Lâmpadas no aro (giram junto), com um brilho em volta.
                val lampadas = if (n <= 36) n else 36
                for (k in 0 until lampadas) {
                    val a = Math.toRadians(-90.0 + k * 360.0 / lampadas)
                    val p = Offset(centro.x + (r0 + aro * 0.52f) * cos(a).toFloat(), centro.y + (r0 + aro * 0.52f) * sin(a).toFloat())
                    drawCircle(Brush.radialGradient(listOf(LAMPADA.copy(alpha = 0.7f), Color.Transparent), p, aro * 0.5f), aro * 0.5f, p)
                    drawCircle(LAMPADA, aro * 0.17f, p)
                }
            }
        }
        // Miolo dourado, com reflexo.
        val rMiolo = r0 * 0.17f
        drawCircle(CONTORNO, rMiolo * 1.08f, centro)
        drawCircle(Brush.radialGradient(listOf(OURO_CLARO, OURO, OURO_ESCURO), centro - Offset(rMiolo * 0.35f, rMiolo * 0.35f), rMiolo * 1.4f), rMiolo, centro)
        drawCircle(Color(0x66FFFFFF), rMiolo * 0.35f, centro - Offset(rMiolo * 0.3f, rMiolo * 0.3f))
        // Ponteiro no topo: gota vermelha com contorno claro, presa num pino dourado; gira um pouco quando bate.
        val pino = Offset(centro.x, centro.y - rAro + aro * 0.15f)
        rotate(chute, pivot = pino) {
            val ponta = Offset(pino.x, pino.y + aro * 2.4f)
            val larg = aro * 0.95f
            val ponteiro = Path().apply {
                moveTo(ponta.x, ponta.y)
                cubicTo(pino.x + larg * 0.4f, ponta.y - aro * 0.9f, pino.x + larg, pino.y + aro * 0.2f, pino.x, pino.y - aro * 0.55f)
                cubicTo(pino.x - larg, pino.y + aro * 0.2f, pino.x - larg * 0.4f, ponta.y - aro * 0.9f, ponta.x, ponta.y)
                close()
            }
            translate(aro * 0.12f, aro * 0.2f) { drawPath(ponteiro, Color(0x55000000)) }
            drawPath(ponteiro, Brush.verticalGradient(listOf(Color(0xFFFF5A5F), PONTEIRO, Color(0xFF8E0F1C)), pino.y - aro, ponta.y))
            drawPath(ponteiro, Color(0xFFFFF3E0), style = Stroke(aro * 0.14f))
            drawCircle(Brush.radialGradient(listOf(OURO_CLARO, OURO_ESCURO), pino, aro * 0.4f), aro * 0.32f, pino)
        }
    }
}

/** Cor de cada fatia, alternando a paleta; a última nunca repete a cor da primeira, que fica do lado dela. */
private fun corDaFatia(k: Int, n: Int): Color {
    var i = k % CORES_FATIA.size
    if (k == n - 1 && i == 0 && n > 1) i = 3
    return CORES_FATIA[i]
}

/** O "tec" da roleta: um clique curto gerado na hora (sem arquivo de áudio), tocado pelo SoundPool. */
class SomTec(contexto: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(4)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private var id = 0
    @Volatile private var pronto = false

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
