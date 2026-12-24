package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.utilitarios

import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.input.pointer.PointerId
import io.github.andrexagris.assistentetabuleiro.ui.kit.acimaDoTeclado
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.Calculadora
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.assistentetabuleiro.ui.kit.SemBarrasDoSistema
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.odCores
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------- Bloco de notas

/** Um único texto, salvo a cada letra. */
@Composable
fun TelaNotas(padding: PaddingValues) {
    var texto by remember { Armazem.estado("util.notas") { "" } }
    var limpar by remember { mutableStateOf(false) }
    val c = OdTema.cores
    Column(Modifier.fillMaxSize().acimaDoTeclado(padding).padding(padding).padding(OdEspacos.e4), verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
        BasicTextField(
            value = texto, onValueChange = { texto = it },
            textStyle = OdTema.tipografia.ui.copy(color = c.texto, fontSize = OdTema.tipografia.uiSubtitulo.fontSize),
            cursorBrush = SolidColor(c.primaria.cor),
            modifier = Modifier.fillMaxWidth().weight(1f).background(c.superficie, RoundedCornerShape(OdRaios.painel))
                .border(OdMedidas.bordaFina, c.borda, RoundedCornerShape(OdRaios.painel)).padding(OdEspacos.e4)
                .semantics { contentDescription = "Notas" },
            decorationBox = { campo ->
                if (texto.isEmpty()) Text("Escreva aqui. O texto fica salvo mesmo se o app fechar.", style = OdTema.tipografia.ui, color = c.textoDesabilitado)
                campo()
            },
        )
        OdBotao("Limpar", { limpar = true }, tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira, habilitado = texto.isNotEmpty())
    }
    if (limpar) OdDialogo("Apagar as notas?", "O texto inteiro é apagado e não dá para desfazer.", "Apagar", { texto = ""; limpar = false }, { limpar = false }, destrutivo = true)
}

// ---------------------------------------------------------------- Quadro branco

/** Um traço: cor (índice da paleta, -1 = borracha), espessura (0 fina, 1 grossa) e pontos em frações da tela. */
@Serializable
data class Traco(val cor: Int, val grosso: Boolean, val pontos: List<Float>)

@Serializable
data class EstadoQuadro(val tracos: List<Traco> = emptyList(), val cor: Int = 0, val grosso: Boolean = false, val borracha: Boolean = false)

/**
 * Quadro de fundo escuro, branco e mais 4 cores vivas (as cores de estado do Open Design no modo escuro).
 * Os pontos ficam em frações da tela, então o desenho se ajusta ao girar entre retrato e paisagem.
 */
@Composable
fun TelaQuadro() {
    SemBarrasDoSistema()
    val nav = LocalNavegacao.current
    var e by remember { Armazem.estado("util.quadro") { EstadoQuadro() } }
    val escuro = remember { odCores() }
    val paleta = listOf(escuro.texto to "Branco", escuro.erro.cor to "Vermelho", escuro.aviso.cor to "Amarelo", escuro.sucesso.cor to "Verde", escuro.info.cor to "Azul")
    var tamanho by remember { mutableStateOf(IntSize(1, 1)) }
    val atual = remember { mutableStateListOf<Float>() }
    var limpar by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(escuro.fundo)) {
        Canvas(
            Modifier.fillMaxSize().onSizeChanged { tamanho = it }.pointerInput(Unit) {
                awaitPointerEventScope {
                    // Só o primeiro dedo desenha: a mão apoiada ou outra pessoa encostando não risca de um lado ao outro.
                    var dono: PointerId? = null
                    while (true) {
                        val ev = awaitPointerEvent()
                        if (dono == null || ev.changes.none { it.id == dono }) dono = ev.changes.firstOrNull { it.pressed }?.id
                        val ch = ev.changes.firstOrNull { it.id == dono } ?: continue
                        val w = size.width.toFloat().coerceAtLeast(1f); val h = size.height.toFloat().coerceAtLeast(1f)
                        if (ch.pressed) {
                            atual.add(ch.position.x / w); atual.add(ch.position.y / h)
                            ch.consume()
                        } else if (atual.isNotEmpty()) {
                            val pts = if (atual.size == 2) atual + listOf(atual[0] + 0.0005f, atual[1]) else atual.toList()
                            e = e.copy(tracos = e.tracos + Traco(if (e.borracha) -1 else e.cor, e.grosso, pts))
                            atual.clear()
                            dono = null
                        } else dono = null
                    }
                }
            },
        ) {
            val w = size.width; val h = size.height
            fun desenhar(t: Traco) {
                val p = Path()
                for (k in t.pontos.indices step 2) {
                    val x = t.pontos[k] * w; val y = t.pontos[k + 1] * h
                    if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                val cor = if (t.cor < 0) escuro.fundo else paleta.getOrNull(t.cor)?.first ?: escuro.texto
                val larg = (if (t.cor < 0) 28.dp else if (t.grosso) 10.dp else 4.dp).toPx()
                drawPath(p, cor, style = Stroke(larg, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            e.tracos.forEach(::desenhar)
            if (atual.size >= 2) desenhar(Traco(if (e.borracha) -1 else e.cor, e.grosso, atual.toList()))
        }
        // Cores em cima; espessura, borracha, desfazer e limpar embaixo (cabe em 360 dp, retrato ou paisagem).
        val fundoBarra = escuro.superficie.copy(alpha = 0.92f)
        Row(
            Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(OdEspacos.e2)
                .background(fundoBarra, RoundedCornerShape(OdRaios.total)).padding(horizontal = OdEspacos.e1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OdBotaoIcone(OdIcones.Voltar, "Voltar", nav.voltar, navega = true)
            paleta.forEachIndexed { i, (cor, nome) ->
                val sel = !e.borracha && e.cor == i
                Box(
                    Modifier.size(OdMedidas.alvoToque).clickable(role = Role.RadioButton, onClickLabel = nome) { e = e.copy(cor = i, borracha = false) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(if (sel) 30.dp else 22.dp).background(cor, CircleShape).border(if (sel) 3.dp else 1.dp, if (sel) escuro.primaria.cor else escuro.borda, CircleShape))
                }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(OdEspacos.e2)
                .background(fundoBarra, RoundedCornerShape(OdRaios.total)).padding(horizontal = OdEspacos.e1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(OdMedidas.alvoToque).clickable(role = Role.Button, onClickLabel = if (e.grosso) "Traço grosso; tocar para fino" else "Traço fino; tocar para grosso") { e = e.copy(grosso = !e.grosso) },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(if (e.grosso) 14.dp else 6.dp).background(escuro.texto, CircleShape)) }
            Box(
                Modifier.size(OdMedidas.alvoToque).background(if (e.borracha) escuro.primaria.fundo else Color.Transparent, CircleShape),
                contentAlignment = Alignment.Center,
            ) { OdBotaoIcone(AtIcones.Eraser, if (e.borracha) "Borracha ligada" else "Borracha", { e = e.copy(borracha = !e.borracha) }) }
            OdBotaoIcone(AtIcones.ArrowBackUp, "Desfazer", { e = e.copy(tracos = e.tracos.dropLast(1)) }, habilitado = e.tracos.isNotEmpty())
            OdBotaoIcone(OdIcones.Lixeira, "Limpar", { limpar = true }, habilitado = e.tracos.isNotEmpty())
        }
    }
    if (limpar) OdDialogo("Limpar o quadro?", "O desenho inteiro é apagado.", "Limpar", { e = e.copy(tracos = emptyList()); limpar = false }, { limpar = false }, destrutivo = true)
}

// ---------------------------------------------------------------- Calculadora

@Serializable
data class EstadoCalculadora(val expressao: String = "", val ultimo: String? = null, val historico: List<String> = emptyList())

private val TECLAS = listOf(
    listOf("C", "(", ")", "⌫"),
    listOf("√", "^", "%", "÷"),
    listOf("7", "8", "9", "×"),
    listOf("4", "5", "6", "−"),
    listOf("1", "2", "3", "+"),
    listOf("Ans", "0", ",", "⌊÷⌋"),
)

/**
 * Calculadora de mesa. A expressão aparece inteira enquanto se digita; o resultado aparece embaixo.
 * ⌊÷⌋ divide arredondando para baixo (moedas ÷ 3). Histórico da sessão e "Ans" reaproveita o último resultado.
 */
@Composable
fun TelaCalculadora(padding: PaddingValues) {
    var e by remember { Armazem.estado("util.calculadora") { EstadoCalculadora() } }
    val c = OdTema.cores
    val previa = remember(e.expressao) {
        if (e.expressao.isBlank()) null else runCatching { Calculadora.formatar(Calculadora.calcular(e.expressao)) }.getOrNull()
    }
    var erro by remember { mutableStateOf<String?>(null) }
    fun tecla(t: String) {
        erro = null
        e = when (t) {
            "C" -> e.copy(expressao = "")
            "⌫" -> e.copy(expressao = if (e.expressao.endsWith("⌊÷⌋")) e.expressao.dropLast(3) else e.expressao.dropLast(1))
            "Ans" -> e.copy(expressao = e.expressao + (e.ultimo ?: ""))
            else -> e.copy(expressao = e.expressao + t)
        }
    }
    fun calcular() {
        try {
            val r = Calculadora.formatar(Calculadora.calcular(e.expressao))
            e = e.copy(expressao = r, ultimo = r, historico = (listOf("${e.expressao} = $r") + e.historico).take(30))
        } catch (x: Calculadora.ErroConta) {
            erro = x.message
        }
    }
    val historico: @Composable ColumnScope.() -> Unit = {
        // Histórico da sessão (toque reaproveita o resultado).
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState(), reverseScrolling = true), verticalArrangement = Arrangement.Bottom) {
            if (e.historico.isEmpty()) AtAjuda("As contas feitas aparecem aqui. Toque numa para usar o resultado.")
            e.historico.reversed().forEach { h ->
                Text(
                    h, style = OdTema.tipografia.ui, color = c.texto2, textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Usar o resultado") {
                        e = e.copy(expressao = e.expressao + h.substringAfterLast("= "))
                    }.padding(vertical = 4.dp),
                )
            }
        }
    }
    val visor: @Composable () -> Unit = {
        // Conta comprida: a letra diminui e passa para outra linha, sem empurrar as teclas para fora da tela.
        val destaque = OdTema.tipografia.leituraDestaque
        val escala = when { e.expressao.length <= 14 -> 1f; e.expressao.length <= 40 -> 0.6f; else -> 0.4f }
        Text(
            // O fim é o que está sendo digitado: é ele que fica à vista.
            e.expressao.ifEmpty { "0" }.let { if (it.length > 90) "…" + it.takeLast(90) else it }, style = destaque.copy(fontSize = destaque.fontSize * escala, lineHeight = destaque.fontSize * escala * 1.2f),
            maxLines = 5, color = c.texto, textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Conta: ${e.expressao.ifEmpty { "vazia" }}" },
        )
        Text(
            erro ?: previa?.let { "= $it" } ?: " ", style = OdTema.tipografia.leitura, color = if (erro != null) c.erro.texto else c.texto2,
            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth(),
        )
    }
    val teclas: @Composable (Dp) -> Unit = { altura ->
        TECLAS.forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                linha.forEach { t -> Tecla(t, Modifier.weight(1f).height(altura)) { tecla(t) } }
            }
        }
    }
    val igual: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Limpar histórico", { e = e.copy(historico = emptyList()) }, tipo = OdTipoBotao.Terciario)
            Box(
                Modifier.weight(1f).height(56.dp).background(c.primaria.cor, RoundedCornerShape(OdRaios.controle))
                    .clickable(role = Role.Button, onClickLabel = "Calcular", onClick = { calcular() }).semantics { contentDescription = "Igual" },
                contentAlignment = Alignment.Center,
            ) { Text("=", style = OdTema.tipografia.leituraDestaque, color = c.primaria.sobre) }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().acimaDoTeclado(padding).padding(padding).padding(OdEspacos.e3)) {
        // Deitado: conta à esquerda e teclas à direita (rolam se ainda não couberem), em vez de sumirem embaixo.
        if (maxHeight < 440.dp) Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) { historico(); visor(); igual() }
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) { teclas(48.dp) }
        } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) { historico(); visor(); teclas(52.dp); igual() }
    }
}

@Composable
private fun Tecla(t: String, modifier: Modifier, aoClicar: () -> Unit) {
    val c = OdTema.cores
    val operador = t in setOf("÷", "×", "−", "+", "^", "√", "%", "⌊÷⌋", "(", ")")
    val forma = RoundedCornerShape(OdRaios.controle)
    val descricao = when (t) { "⌫" -> "Apagar"; "⌊÷⌋" -> "Dividir arredondando para baixo"; "√" -> "Raiz"; "^" -> "Potência"; "Ans" -> "Último resultado"; "C" -> "Limpar"; else -> t }
    Box(
        modifier.background(if (operador) c.superficieElevada else c.superficieSutil, forma).border(OdMedidas.bordaFina, c.borda, forma)
            .clickable(role = Role.Button, onClickLabel = descricao, onClick = aoClicar).semantics { contentDescription = descricao },
        contentAlignment = Alignment.Center,
    ) {
        Text(t, style = OdTema.tipografia.leitura.copy(fontWeight = FontWeight.SemiBold), color = if (operador) c.primaria.texto else c.texto)
    }
}

