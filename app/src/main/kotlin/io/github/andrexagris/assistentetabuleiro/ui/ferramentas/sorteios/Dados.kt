package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.comNovo
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Cores dos dados, as mesmas do Jogos Abertos (dado branco com pontos pretos). São peças, não interface. */
private val DADO_BRANCO = Color(0xFFFAFCFD)
private val DADO_PRETO = Color(0xFF1B2329)

val TIPOS_DADO = listOf(2, 3, 4, 6, 8, 10, 12, 20, 100)

@Serializable
data class Rolagem(val dados: List<Pair<Int, Int>>) {
    val soma get() = dados.sumOf { it.second }
}

@Serializable
data class EstadoDados(
    /** Quantos de cada dado (faces → quantidade). */
    val copo: Map<Int, Int> = mapOf(6 to 2),
    val personalizado: Int = 7,
    val ultima: Rolagem? = null,
    val historico: List<Rolagem> = emptyList(),
)

@Composable
fun TelaDados(padding: PaddingValues) {
    var e by remember { Armazem.estado("sorteio.dados") { EstadoDados() } }
    var rolagens by remember { mutableStateOf(0) }
    var mudandoN by remember { mutableStateOf(false) }
    val total = e.copo.values.sum()
    fun rolar() {
        val r = Rolagem(e.copo.toSortedMap().flatMap { (f, q) -> List(q) { f to Random.nextInt(1, f + 1) } })
        e = e.copy(ultima = r, historico = e.historico.comNovo(r, 20))
        rolagens++
    }
    AtColuna(padding) {
        // Resultado com a animação de dado rolando.
        val ultima = e.ultima
        Box(Modifier.fillMaxWidth().padding(vertical = OdEspacos.e2), contentAlignment = Alignment.Center) {
            if (ultima == null) AtAjuda("Escolha os dados e toque em Rolar.")
            else FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                ultima.dados.forEachIndexed { i, (f, v) -> DadoAnimado(f, v, rolagens, i, if (ultima.dados.size > 6) 56.dp else 72.dp) }
            }
        }
        if (ultima != null && ultima.dados.size > 1) {
            Text("Soma: ${ultima.soma}", style = OdTema.tipografia.leituraDestaque, color = OdTema.cores.texto, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        OdBotao("Rolar", { rolar() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Dice5, habilitado = total > 0)
        AtPainel(titulo = "Dados") {
            (TIPOS_DADO + e.personalizado).distinct().forEach { f ->
                val personal = f == e.personalizado && f !in TIPOS_DADO
                AtLinhaContador(
                    "d$f", e.copo[f] ?: 0, { q -> e = e.copy(copo = (e.copo + (f to q)).filterValues { it > 0 }) },
                    min = 0, max = 30, passoSegurar = 5, descricao = if (personal) "Personalizado" else null,
                    aoClicarTitulo = if (personal) ({ mudandoN = true }) else null,
                )
            }
            OdBotao("Dado personalizado (dN)", { mudandoN = true }, tipo = OdTipoBotao.Terciario, icone = AtIcones.Pencil)
            OdBotao("Tirar todos", { e = e.copy(copo = emptyMap()) }, tipo = OdTipoBotao.Terciario, icone = OdIcones.Lixeira)
        }
        if (e.historico.size > 1) AtPainel(titulo = "Últimas rolagens") {
            e.historico.drop(1).take(10).forEach { r ->
                Row {
                    Text(r.dados.joinToString("  ") { "d${it.first}: ${it.second}" }, style = OdTema.tipografia.ui, color = OdTema.cores.texto2, modifier = Modifier.weight(1f))
                    if (r.dados.size > 1) Text("= ${r.soma}", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                }
            }
        }
    }
    if (mudandoN) {
        var n by remember { mutableStateOf<Int?>(e.personalizado) }
        OdDialogo("Quantas faces?", "Um dado de 2 a 1000 faces.", "Usar", {
            val novo = (n ?: 7).coerceIn(2, 1000)
            val antigo = e.personalizado
            val copo = if (antigo !in TIPOS_DADO) e.copo - antigo else e.copo
            e = e.copy(personalizado = novo, copo = copo); mudandoN = false
        }, { mudandoN = false }) {
            AtCampoNumero(n, { n = it }, "Faces", Modifier.fillMaxWidth())
        }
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
            Text(
                valor.toString(),
                style = OdTema.tipografia.leitura.copy(fontWeight = FontWeight.Bold, fontSize = (tamanho.value * (if (valor >= 100) 0.26f else 0.34f)).sp),
                color = DADO_PRETO, modifier = Modifier.align(Alignment.Center).padding(top = if (faces == 4) tamanho * 0.12f else 0.dp),
            )
        }
    }
}

/** Faces desenhadas: d6 com pontos; os outros com a silhueta de cada dado e o número. */
private fun DrawScope.desenharDado(faces: Int, valor: Int) {
    val w = size.width
    val borda = Stroke(width = 1.5.dp.toPx())
    val contorno = DADO_PRETO.copy(alpha = 0.35f)
    when (faces) {
        6 -> {
            val raio = CornerRadius(w * 0.2f)
            drawRoundRect(DADO_BRANCO, cornerRadius = raio)
            drawRoundRect(contorno, cornerRadius = raio, style = borda)
            val pontos = mapOf(1 to listOf(4), 2 to listOf(0, 8), 3 to listOf(0, 4, 8), 4 to listOf(0, 2, 6, 8), 5 to listOf(0, 2, 4, 6, 8), 6 to listOf(0, 2, 3, 5, 6, 8))
            val passo = (w * 0.76f) / 3
            pontos[valor]?.forEach { k ->
                val c = Offset(w * 0.12f + passo * (k % 3) + passo / 2, w * 0.12f + passo * (k / 3) + passo / 2)
                drawCircle(DADO_PRETO, passo * 0.35f, c)
            }
        }
        2 -> { drawCircle(DADO_BRANCO); drawCircle(contorno, style = borda) }
        else -> {
            val lados = when (faces) { 3, 4 -> 3; 8 -> 4; 10, 100 -> 4; 12 -> 5; 20 -> 6; else -> 0 }
            if (lados == 0) {
                val raio = CornerRadius(w * 0.2f)
                drawRoundRect(DADO_BRANCO, cornerRadius = raio); drawRoundRect(contorno, cornerRadius = raio, style = borda)
            } else {
                val p = poligono(lados, w, faces == 10 || faces == 100)
                drawPath(p, DADO_BRANCO); drawPath(p, contorno, style = borda)
            }
        }
    }
}

/** Polígono regular centrado (triângulo, losango, pentágono, hexágono). [pipa]: losango alongado (d10). */
private fun poligono(lados: Int, w: Float, pipa: Boolean): Path {
    val r = w / 2
    val c = Offset(w / 2, w / 2)
    return Path().apply {
        for (k in 0 until lados) {
            val a = -PI / 2 + 2 * PI * k / lados
            var x = c.x + r * cos(a).toFloat()
            var y = c.y + r * sin(a).toFloat() * (if (lados == 3) 1.0f else 1f)
            if (pipa) { x = c.x + (x - c.x) * 0.78f; if (k == 2) y = c.y + r * 0.62f }
            if (lados == 3) y += r * 0.18f
            if (k == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

