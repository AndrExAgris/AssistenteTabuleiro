package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.dados

import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.Descarte
import io.github.andrexagris.assistentetabuleiro.logica.ExpressaoDados
import io.github.andrexagris.assistentetabuleiro.logica.ResultadoDados
import io.github.andrexagris.assistentetabuleiro.logica.comNovo
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColunaComAcao
import io.github.andrexagris.assistentetabuleiro.ui.kit.toqueSegurar
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Cores dos dados, as mesmas do Jogos Abertos (dado branco com pontos pretos). São peças, não interface. */
val DADO_BRANCO = Color(0xFFFAFCFD)
val DADO_PRETO = Color(0xFF1B2329)

/** Os dados clássicos de D&D. */
val TIPOS_DADO = listOf(4, 6, 8, 10, 12, 20, 100)

@Serializable
data class EstadoDados(
    val expressao: String = "2d6",
    val descarte: Descarte = Descarte.Nenhum,
    val quantosDescartar: Int = 1,
    val ultima: ResultadoDados? = null,
    val historico: List<ResultadoDados> = emptyList(),
)

@Composable
fun TelaDados(padding: PaddingValues) {
    var e by remember { Armazem.estado("dados.comuns") { EstadoDados() } }
    var rolagens by remember { mutableIntStateOf(0) }
    var erro by remember { mutableStateOf<String?>(null) }
    fun rolar() {
        try {
            val r = ExpressaoDados.rolar(e.expressao, e.descarte, e.quantosDescartar)
            e = e.copy(ultima = r, historico = e.historico.comNovo(r, 20))
            erro = null
            rolagens++
        } catch (x: ExpressaoDados.ErroExpressao) {
            erro = x.message
        }
    }
    var escolhendoFaces by remember { mutableStateOf(false) }
    fun acrescentar(f: Int) { e = e.copy(expressao = ExpressaoDados.adicionar(e.expressao, f)); erro = null }
    AtColunaComAcao(padding, acao = {
        OdBotao(if (e.expressao.isBlank()) "Rolar" else "Rolar ${e.expressao.trim()}", { rolar() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Dice5, habilitado = e.expressao.isNotBlank())
    }) {
        // Resultado com a animação de dado rolando.
        val ultima = e.ultima
        Box(Modifier.fillMaxWidth().padding(vertical = OdEspacos.e2), contentAlignment = Alignment.Center) {
            if (ultima == null) AtAjuda("Toque nos dados para montar a rolagem e depois em Rolar.")
            else FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                val tamanho = when { ultima.dados.size > 12 -> 48.dp; ultima.dados.size > 6 -> 58.dp; else -> 74.dp }
                ultima.dados.forEachIndexed { i, d ->
                    Box(Modifier.alpha(if (d.descartado) 0.35f else 1f)) { DadoAnimado(d.faces, d.valor, rolagens, i, tamanho) }
                }
            }
        }
        if (ultima != null) {
            val partes = buildList {
                if (ultima.dados.any { it.descartado }) add("descartados: " + ultima.dados.filter { it.descartado }.joinToString(", ") { it.valor.toString() })
                if (ultima.fixo != 0) add("fixo: ${if (ultima.fixo > 0) "+" else "−"}${abs(ultima.fixo)}")
            }
            Text("Total: ${ultima.total}", style = OdTema.tipografia.leituraDestaque, color = OdTema.cores.texto, modifier = Modifier.align(Alignment.CenterHorizontally))
            AtAjuda(ultima.expressao + if (partes.isNotEmpty()) " (" + partes.joinToString("; ") + ")" else "", Modifier.align(Alignment.CenterHorizontally))
        }
        // Grade de dados: cada toque acrescenta um dado à rolagem (três toques no d6 = 3d6).
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            TIPOS_DADO.take(4).forEach { f -> BotaoDado(f, Modifier.weight(1f)) { acrescentar(f) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            TIPOS_DADO.drop(4).forEach { f -> BotaoDado(f, Modifier.weight(1f)) { acrescentar(f) } }
            BotaoLimpar(Modifier.weight(1f)) { e = e.copy(expressao = ""); erro = null }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            BotaoDado(2, Modifier.weight(1f)) { acrescentar(2) }
            BotaoDado(3, Modifier.weight(1f)) { acrescentar(3) }
            BotaoDado(0, Modifier.weight(1f)) { escolhendoFaces = true }
            BotaoModificador(Modifier.weight(1f)) { q -> e = e.copy(expressao = ExpressaoDados.somarFixo(e.expressao, q)); erro = null }
        }
        OutlinedTextField(
            value = e.expressao, onValueChange = { e = e.copy(expressao = it); erro = null },
            label = { Text("Expressão (ex.: 3d6+2d4+1)") }, singleLine = true, isError = erro != null,
            supportingText = erro?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { rolar() }),
            textStyle = OdTema.tipografia.leitura, modifier = Modifier.fillMaxWidth(),
        )
        AtPainel(titulo = "Descartar") {
            OdSegmentado(Descarte.entries.map { it to it.nome }, e.descarte, { e = e.copy(descarte = it) }, Modifier.fillMaxWidth())
            if (e.descarte != Descarte.Nenhum) {
                AtLinhaContador("Quantos dados tirar", e.quantosDescartar, { e = e.copy(quantosDescartar = it) }, min = 1, max = 20, passoSegurar = 1)
                AtAjuda(if (e.descarte == Descarte.Menor) "Ex.: 4d6 tirando o menor (atributos de D&D)." else "Ex.: 2d20 tirando o maior (desvantagem).")
            }
        }
        if (e.historico.size > 1) AtPainel(titulo = "Últimas rolagens") {
            e.historico.drop(1).take(10).forEach { r ->
                Row {
                    Text(r.expressao + ": " + r.dados.joinToString(" ") { if (it.descartado) "(${it.valor})" else it.valor.toString() }, style = OdTema.tipografia.ui, color = OdTema.cores.texto2, modifier = Modifier.weight(1f))
                    Text("= ${r.total}", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                }
            }
        }
    }
    if (escolhendoFaces) {
        var faces by remember { mutableStateOf<Int?>(null) }
        val valido = faces in 2..1000
        AtDialogo("Quantas faces?", "De 2 a 1000.", "Acrescentar", {
            if (valido) { acrescentar(faces!!); escolhendoFaces = false }
        }, { escolhendoFaces = false }) {
            AtCampoNumero(faces, { faces = it }, "Faces", Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun BotaoLimpar(modifier: Modifier, aoClicar: () -> Unit) {
    Box(
        modifier.height(ALTURA_BOTAO).background(OdTema.cores.superficieSutil, RoundedCornerShape(OdRaios.controle))
            .border(OdMedidas.bordaFina, OdTema.cores.bordaControle, RoundedCornerShape(OdRaios.controle))
            .clickable(role = Role.Button, onClickLabel = "Limpar a rolagem", onClick = aoClicar),
        contentAlignment = Alignment.Center,
    ) { Text("Limpar", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto) }
}

/** Altura fixa: com o celular deitado, botões quadrados tomariam a tela inteira. */
private val ALTURA_BOTAO = 84.dp

/** Modificador da rolagem: tocar soma 1, segurar tira 1. */
@Composable
private fun BotaoModificador(modifier: Modifier, aoSomar: (Int) -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.controle)
    Column(
        modifier.height(ALTURA_BOTAO).background(c.superficieSutil, forma).border(OdMedidas.bordaFina, c.bordaControle, forma)
            .toqueSegurar("Somar 1 à rolagem. Segurar tira 1.", { aoSomar(1) }, { aoSomar(-1) }).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text("+1", style = OdTema.tipografia.uiTitulo, color = c.texto)
        Text("segurar\ntira 1", style = OdTema.tipografia.uiPequeno, color = c.texto2, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** Botão da grade: o desenho do dado com o nome embaixo. [faces] 0 é o dN, que pergunta quantas faces. */
@Composable
private fun BotaoDado(faces: Int, modifier: Modifier, aoClicar: () -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.controle)
    Column(
        modifier.height(ALTURA_BOTAO).background(c.superficieSutil, forma).border(OdMedidas.bordaFina, c.bordaControle, forma)
            .clickable(role = Role.Button, onClickLabel = if (faces == 0) "Escolher as faces" else "Acrescentar d$faces", onClick = aoClicar)
            .semantics { contentDescription = if (faces == 0) "Acrescentar um dado de quantas faces quiser" else "Acrescentar d$faces" }.padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Canvas(Modifier.weight(1f).aspectRatio(1f)) { desenharDado(faces, if (faces == 6) 5 else null) }
        Text(if (faces == 0) "dN" else "d$faces", style = OdTema.tipografia.uiMedio.copy(fontWeight = FontWeight.SemiBold), color = c.texto)
    }
}

/**
 * Dado com a animação do Jogos Abertos: cai de leve girando e assenta (0,38 s). Cada dado tem um giro
 * diferente. Sem animação quando a pessoa pediu menos movimento.
 */
@Composable
fun DadoAnimado(faces: Int, valor: Int, rolagem: Int, indice: Int, tamanho: Dp) {
    val reduzido = OdTema.movimentoReduzido
    val progresso = remember { Animatable(1f) }
    val giro = remember(rolagem, indice) { Random.nextFloat() * 360f - 180f }
    LaunchedEffect(rolagem) {
        if (rolagem == 0 || reduzido) return@LaunchedEffect
        progresso.snapTo(0f)
        progresso.animateTo(1f, tween(380 + indice * 40, easing = CubicBezierEasing(.2f, .8f, .3f, 1.2f)))
    }
    val t = progresso.value
    Box(
        Modifier.size(tamanho).graphicsLayer {
            val r = 1f - t
            translationY = -18.dp.toPx() * r
            rotationZ = giro * r
            val s = 0.85f + 0.15f * t
            scaleX = s; scaleY = s
            alpha = 0.4f + 0.6f * t.coerceIn(0f, 1f)
        }.semantics { contentDescription = "d$faces: $valor" },
    ) {
        Canvas(Modifier.fillMaxSize()) { desenharDado(faces, valor) }
        if (faces != 6) {
            val desloca = when (faces) { 3, 4 -> 0.12f; 2, 8, 12, 20 -> 0f; else -> -0.06f }
            Text(
                valor.toString(),
                style = OdTema.tipografia.leitura.copy(fontWeight = FontWeight.Bold, fontSize = (tamanho.value * (if (valor >= 100) 0.2f else if (faces <= 4) 0.24f else 0.28f)).sp),
                color = DADO_PRETO,
                modifier = Modifier.align(Alignment.Center).padding(top = if (desloca > 0) tamanho * desloca else 0.dp, bottom = if (desloca < 0) tamanho * -desloca else 0.dp),
            )
        }
    }
}

private fun ponto(c: Offset, r: Float, graus: Double) = Offset(c.x + r * cos(graus * PI / 180).toFloat(), c.y + r * sin(graus * PI / 180).toFloat())

private fun poligono(pts: List<Offset>) = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }

/**
 * Dados desenhados como poliedros vistos de frente: silhueta, a face da frente em branco e as faces laterais
 * sombreadas, com as arestas. d6 com pontos (valor null desenha um 5 no botão); os outros com o número na face.
 */
fun DrawScope.desenharDado(faces: Int, valor: Int?) {
    val w = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    val r = w / 2 * 0.96f
    val aresta = DADO_PRETO.copy(alpha = 0.45f)
    val sombra = DADO_PRETO.copy(alpha = 0.10f)
    val sombraForte = DADO_PRETO.copy(alpha = 0.20f)
    val linha = Stroke(width = maxOf(1f, w * 0.022f))
    fun faceLateral(pts: List<Offset>, forte: Boolean = false) {
        val p = poligono(pts); drawPath(p, DADO_BRANCO); drawPath(p, if (forte) sombraForte else sombra); drawPath(p, aresta, style = linha)
    }
    fun faceFrente(pts: List<Offset>) { val p = poligono(pts); drawPath(p, DADO_BRANCO); drawPath(p, aresta, style = linha) }
    when (faces) {
        2 -> {
            // Moeda: disco com a borda sombreada embaixo e à direita.
            drawCircle(DADO_BRANCO, r * 0.92f, c)
            drawCircle(sombraForte, r * 0.92f, c)
            drawCircle(DADO_BRANCO, r * 0.86f, Offset(c.x - r * 0.04f, c.y - r * 0.04f))
            drawCircle(aresta, r * 0.92f, c, style = linha)
            drawCircle(aresta, r * 0.7f, Offset(c.x - r * 0.04f, c.y - r * 0.04f), style = linha)
        }
        6 -> {
            val lado = w * 0.92f
            val tl = Offset(c.x - lado / 2, c.y - lado / 2)
            val raio = CornerRadius(lado * 0.2f)
            // Base sombreada um pouco deslocada: dá o chanfro de baixo e da direita (luz vindo do alto à esquerda).
            drawRoundRect(DADO_BRANCO, tl, Size(lado, lado), raio)
            drawRoundRect(sombraForte, tl, Size(lado, lado), raio)
            drawRoundRect(DADO_BRANCO, tl, Size(lado * 0.93f, lado * 0.93f), raio)
            drawRoundRect(aresta, tl, Size(lado, lado), raio, style = linha)
            val pontos = mapOf(1 to listOf(4), 2 to listOf(0, 8), 3 to listOf(0, 4, 8), 4 to listOf(0, 2, 6, 8), 5 to listOf(0, 2, 4, 6, 8), 6 to listOf(0, 2, 3, 5, 6, 8))
            val util = lado * 0.93f
            val passo = util * 0.76f / 3
            pontos[valor ?: 5]?.forEach { k ->
                drawCircle(DADO_PRETO, passo * 0.34f, Offset(tl.x + util * 0.12f + passo * (k % 3) + passo / 2, tl.y + util * 0.12f + passo * (k / 3) + passo / 2))
            }
        }
        3, 4 -> {
            // Tetraedro (o d3 usa o mesmo desenho): as três faces se encontram perto do meio; a de baixo fica de frente.
            val cc = Offset(c.x, c.y + r * 0.12f)
            val v = listOf(ponto(cc, r * 1.02f, -90.0), ponto(cc, r * 1.02f, 30.0), ponto(cc, r * 1.02f, 150.0))
            val meio = Offset(cc.x, cc.y - r * 0.1f)
            faceLateral(listOf(v[0], v[1], meio)); faceLateral(listOf(v[0], meio, v[2]), true)
            faceFrente(listOf(meio, v[1], v[2]))
        }
        8 -> {
            // Octaedro de frente: silhueta hexagonal e a face da frente em triângulo.
            val hex = (0 until 6).map { ponto(c, r, -90.0 + 60 * it) }
            faceLateral(listOf(hex[0], hex[1], hex[2])); faceLateral(listOf(hex[2], hex[3], hex[4]), true); faceLateral(listOf(hex[4], hex[5], hex[0]))
            faceFrente(listOf(hex[0], hex[2], hex[4]))
        }
        20 -> {
            // Icosaedro de frente: hexágono com um triângulo central ligado aos vértices de fora.
            val hex = (0 until 6).map { ponto(c, r, -90.0 + 60 * it) }
            val tri = listOf(ponto(c, r * 0.58f, -90.0), ponto(c, r * 0.58f, 30.0), ponto(c, r * 0.58f, 150.0))
            // Faces entre o triângulo e a silhueta: as que tocam uma aresta do triângulo e as dos cantos.
            faceLateral(listOf(tri[0], hex[0], hex[1])); faceLateral(listOf(tri[0], hex[1], tri[1]))
            faceLateral(listOf(tri[1], hex[1], hex[2]), true); faceLateral(listOf(tri[1], hex[2], hex[3]), true)
            faceLateral(listOf(tri[1], hex[3], tri[2]), true); faceLateral(listOf(tri[2], hex[3], hex[4]), true)
            faceLateral(listOf(tri[2], hex[4], hex[5])); faceLateral(listOf(tri[2], hex[5], tri[0])); faceLateral(listOf(tri[0], hex[5], hex[0]))
            faceFrente(tri)
        }
        12 -> {
            // Dodecaedro de frente: decágono com um pentágono central.
            val dec = (0 until 10).map { ponto(c, r, -90.0 + 36 * it) }
            val pen = (0 until 5).map { ponto(c, r * 0.6f, -90.0 + 72 * it) }
            for (k in 0 until 5) faceLateral(listOf(pen[k], dec[2 * k], dec[2 * k + 1], dec[(2 * k + 2) % 10], pen[(k + 1) % 5]), k in 1..2)
            faceFrente(pen)
        }
        else -> {
            // d10 e d100: pipa central com as faces vizinhas.
            val topo = Offset(c.x, c.y - r)
            val fora = listOf(topo, Offset(c.x + r * 0.92f, c.y - r * 0.12f), Offset(c.x + r * 0.78f, c.y + r * 0.42f), Offset(c.x, c.y + r * 0.92f), Offset(c.x - r * 0.78f, c.y + r * 0.42f), Offset(c.x - r * 0.92f, c.y - r * 0.12f))
            val pipa = listOf(topo, Offset(c.x + r * 0.5f, c.y + r * 0.12f), Offset(c.x, c.y + r * 0.55f), Offset(c.x - r * 0.5f, c.y + r * 0.12f))
            faceLateral(listOf(topo, fora[1], fora[2], pipa[1])); faceLateral(listOf(topo, pipa[3], fora[4], fora[5]), true)
            faceLateral(listOf(pipa[1], fora[2], fora[3], pipa[2]), true); faceLateral(listOf(pipa[3], pipa[2], fora[3], fora[4]))
            faceFrente(pipa)
        }
    }
}
