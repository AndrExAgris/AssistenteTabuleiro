package io.github.andrexagris.assistentetabuleiro.ui.kit

import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.AnnotatedString
import io.github.andrexagris.opendesign.OdDialogo
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.Job
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.opendesign.odCorCategoria
import io.github.andrexagris.opendesign.OdCor
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Ações de navegação que as ferramentas usam: abrir outra ferramenta (atalho dos utilitários), voltar, ir ao início e abrir o modo mesa de um placar. */
class Navegacao(val abrir: (String) -> Unit, val voltar: () -> Unit, val inicio: () -> Unit, val mesa: (String) -> Unit = {})

val LocalNavegacao = staticCompositionLocalOf { Navegacao({}, {}, {}) }

/** Tempo até o toque virar "segurar" e o intervalo das repetições (meio segundo, como pede o contador de vida). */
const val MS_SEGURAR = 500L

/**
 * Toque e segurar: um toque chama [aoTocar]; segurar chama [aoSegurar] em meio segundo e, mantendo o dedo,
 * de novo a cada meio segundo. Não anima nada: só há trabalho enquanto o dedo está na tela.
 */
@Composable
fun Modifier.toqueSegurar(descricao: String, aoTocar: () -> Unit, aoSegurar: () -> Unit, circulo: Boolean = false): Modifier {
    val tocar by rememberUpdatedState(aoTocar)
    val segurar by rememberUpdatedState(aoSegurar)
    // Uma vibração curta em cada passo do segurar: sem olhar, dá para sentir que mudou 10. Segue o ajuste do Android.
    val tato by rememberUpdatedState(LocalHapticFeedback.current)
    return this
        // Nó próprio: dentro de um painel clicável, o leitor de tela via o painel inteiro como um botão só.
        .semantics(mergeDescendants = true) {
            contentDescription = descricao
            role = Role.Button
            onClick { tocar(); true }
            onLongClick { segurar(); true }
        }
        .pointerInput(Unit) {
            coroutineScope {
                // Cada dedo é acompanhado sozinho: com dois polegares alternando, o segundo desce antes de o primeiro
                // subir, e os dois toques contam.
                val dedos = HashMap<PointerId, DedoSegurando>()
                awaitPointerEventScope {
                    while (true) {
                        val evento = awaitPointerEvent()
                        evento.changes.forEach { ch ->
                            val dedo = dedos[ch.id]
                            when {
                                // [circulo]: só vale o toque dentro do círculo inscrito (os cantos do quadrado não contam).
                                ch.changedToDownIgnoreConsumed() -> if (!circulo || dentroDoCirculo(ch.position, size)) {
                                    // O toque é deste botão: quem está em volta (o fundo clicável de um painel) não o pega.
                                    ch.consume()
                                    val novo = DedoSegurando()
                                    novo.repeticao = launch {
                                        delay(MS_SEGURAR)
                                        novo.segurou = true
                                        while (true) {
                                            segurar()
                                            tato.performHapticFeedback(HapticFeedbackType.LongPress)
                                            delay(MS_SEGURAR)
                                        }
                                    }
                                    dedos[ch.id] = novo
                                }
                                dedo == null -> {}
                                ch.changedToUp() -> {
                                    dedo.repeticao?.cancel()
                                    dedos.remove(ch.id)
                                    if (!dedo.segurou) {
                                        ch.consume()
                                        tocar()
                                    }
                                }
                                // Saiu do botão, ou a tela começou a rolar: não é toque.
                                !ch.pressed || ch.isConsumed || ch.isOutOfBounds(size, extendedTouchPadding) -> {
                                    dedo.repeticao?.cancel()
                                    dedos.remove(ch.id)
                                }
                            }
                        }
                        // A rolagem de quem está em volta consome o movimento depois daqui: confere na última passagem.
                        if (dedos.isNotEmpty()) awaitPointerEvent(PointerEventPass.Final).changes.forEach { ch ->
                            if (ch.isConsumed && ch.previousPressed) dedos.remove(ch.id)?.repeticao?.cancel()
                        }
                    }
                }
            }
        }
}

/** Um dedo no botão: a repetição do segurar e se ela já começou (aí soltar não conta como toque). */
private class DedoSegurando {
    var repeticao: Job? = null
    var segurou = false
}

private fun dentroDoCirculo(p: Offset, tamanho: IntSize): Boolean {
    val raio = minOf(tamanho.width, tamanho.height) / 2f
    val dx = p.x - tamanho.width / 2f
    val dy = p.y - tamanho.height / 2f
    return dx * dx + dy * dy <= raio * raio
}

/**
 * Gira o conteúdo em múltiplos de 90° e troca largura e altura quando preciso, para cada jogador ver o
 * próprio bloco de frente. Os toques são convertidos junto com o desenho.
 */
fun Modifier.girado(graus: Int): Modifier = layout { medivel, restricoes ->
    val deLado = graus % 180 != 0
    val r = if (deLado) restricoes.copy(
        minWidth = restricoes.minHeight, maxWidth = restricoes.maxHeight,
        minHeight = restricoes.minWidth, maxHeight = restricoes.maxWidth,
    ) else restricoes
    val p = medivel.measure(r)
    val w = if (deLado) p.height else p.width
    val h = if (deLado) p.width else p.height
    layout(w, h) {
        p.placeWithLayer((w - p.width) / 2, (h - p.height) / 2) { rotationZ = graus.toFloat() }
    }
}

/** Esconde as barras do sistema enquanto a tela está aberta (deslizar da borda mostra de novo). */
@Composable
fun SemBarrasDoSistema() {
    val atividade = LocalActivity.current ?: return
    DisposableEffect(atividade) {
        val controle = WindowCompat.getInsetsController(atividade.window, atividade.window.decorView)
        controle.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controle.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controle.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

/**
 * As 10 cores de jogador, na ordem dos índices já salvos (Jogador.cor). Os índices vêm da lista de cores do
 * Open Design 1.x; cada um aponta para a família 2.0 equivalente, para as cores salvas não mudarem.
 */
val CORES_JOGADOR = listOf(
    OdCor.Laranja, OdCor.VerdePetroleo, OdCor.Violeta, OdCor.AzulAbissal, OdCor.Ameixa,
    OdCor.Esmeralda, OdCor.Vinho, OdCor.Samambaia, OdCor.Cobre, OdCor.Grafite,
)

/** Cor de um jogador da lista (uma das 10 cores de jogador, famílias do Open Design). */
@Composable
fun corJogador(indice: Int): Color = odCorCategoria(CORES_JOGADOR[((indice % CORES_JOGADOR.size) + CORES_JOGADOR.size) % CORES_JOGADOR.size])

/** Texto legível sobre uma cor qualquer (jogadores, decks): escuro sobre cores claras, claro sobre escuras. */
fun textoSobre(fundo: Color): Color = if (fundo.luminance() > 0.40f) Color(0xFF14181C) else Color(0xFFFFFFFF)

/**
 * Encolhe a área com o teclado aberto, para o campo em uso rolar para cima dele. O conteúdo vai de borda a borda, então
 * o Android não encolhe a janela sozinho e o teclado cobria os campos de baixo. [padding]: o que o `OdTelaApp` já reservou.
 */
fun Modifier.acimaDoTeclado(padding: PaddingValues): Modifier = consumeWindowInsets(padding).imePadding()

/** Coluna rolável com as margens das telas de ferramenta. */
@Composable
fun AtColuna(padding: PaddingValues, modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxSize().acimaDoTeclado(padding).verticalScroll(rememberScrollState()).padding(padding)
            .padding(horizontal = OdMedidas.gradeMargemCompacta, vertical = OdEspacos.e4),
        verticalArrangement = Arrangement.spacedBy(OdEspacos.e4),
        content = conteudo,
    )
}

/**
 * Coluna rolável com a ação principal presa embaixo. Nas ferramentas de sortear e rolar, o botão fica sempre no mesmo
 * lugar, perto do polegar, em vez de descer quando o resultado aparece ou muda de tamanho.
 */
@Composable
fun AtColunaComAcao(padding: PaddingValues, acao: @Composable ColumnScope.() -> Unit, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().acimaDoTeclado(padding).padding(padding)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = OdMedidas.gradeMargemCompacta, vertical = OdEspacos.e4),
            verticalArrangement = Arrangement.spacedBy(OdEspacos.e4), content = conteudo,
        )
        Column(
            Modifier.fillMaxWidth().padding(horizontal = OdMedidas.gradeMargemCompacta, vertical = OdEspacos.e3),
            verticalArrangement = Arrangement.spacedBy(OdEspacos.e2), content = acao,
        )
    }
}

/**
 * [OdDialogo] com conteúdo que rola quando não cabe. O do Open Design não rola sozinho: num celular pequeno, um
 * formulário comprido empurrava Salvar e Cancelar para fora da tela.
 */
@Composable
fun AtDialogo(
    titulo: String,
    texto: String?,
    confirmar: String,
    aoConfirmar: () -> Unit,
    aoFechar: () -> Unit,
    cancelar: String? = "Cancelar",
    conteudo: @Composable ColumnScope.() -> Unit,
) = OdDialogo(titulo, texto, confirmar, aoConfirmar, aoFechar, cancelar) {
    // O que sobra da tela depois do título, das margens e dos dois botões empilhados.
    val densidade = LocalDensity.current
    val janela = with(densidade) { (LocalWindowInfo.current.containerSize.height - WindowInsets.ime.getBottom(densidade)).toDp() }
    val reservado = if (texto == null) 270.dp else 330.dp
    Column(Modifier.heightIn(max = maxOf(140.dp, janela - reservado)).verticalScroll(rememberScrollState()), content = conteudo)
}

/** Painel: agrupa um bloco com função (superfície container, sem contorno, como o painel do Open Design 2.0). */
@Composable
fun AtPainel(modifier: Modifier = Modifier, titulo: String? = null, conteudo: @Composable ColumnScope.() -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.painel)
    Column(
        modifier.fillMaxWidth().background(c.superficie, forma).padding(OdEspacos.e4),
        verticalArrangement = Arrangement.spacedBy(OdEspacos.e3),
    ) {
        if (titulo != null) Text(titulo, style = OdTema.tipografia.uiSubtitulo, color = c.texto)
        conteudo()
    }
}

/** Texto secundário de ajuda. */
@Composable
fun AtAjuda(texto: String, modifier: Modifier = Modifier) {
    Text(texto, style = OdTema.tipografia.uiPequeno, color = OdTema.cores.texto2, modifier = modifier)
}

/** Botão redondo de passo (−/+) com toque e segurar. */
@Composable
fun AtBotaoPasso(
    icone: ImageVector,
    descricao: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    aoSegurar: () -> Unit = aoTocar,
    habilitado: Boolean = true,
) {
    val c = OdTema.cores
    Box(
        modifier.size(OdMedidas.alvoToque)
            .then(if (habilitado) Modifier.toqueSegurar(descricao, aoTocar, aoSegurar) else Modifier)
            .background(c.superficieSutil, CircleShape).border(OdMedidas.bordaFina, c.bordaControle, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, null, Modifier.size(20.dp), tint = if (habilitado) c.texto else c.textoDesabilitado)
    }
}

/** Linha de contador: título, −, valor e +. Tocar muda 1; segurar muda [passoSegurar]. */
@Composable
fun AtLinhaContador(
    titulo: String,
    valor: Int,
    aoMudar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    descricao: String? = null,
    passoSegurar: Int = 10,
    min: Int? = null,
    max: Int? = null,
    icone: ImageVector? = null,
    corIcone: Color? = null,
    aoClicarTitulo: (() -> Unit)? = null,
    /** Falso quando algo ao lado já diz o que é (o símbolo da mana): os botões continuam falando o título. */
    mostrarTitulo: Boolean = true,
) {
    val c = OdTema.cores
    Row(modifier.fillMaxWidth().sizeIn(minHeight = OdMedidas.alvoToque), verticalAlignment = Alignment.CenterVertically) {
        if (icone != null) {
            Icon(icone, null, Modifier.size(22.dp), tint = corIcone ?: c.secundaria.texto)
            Box(Modifier.size(OdEspacos.e3))
        }
        Column(
            Modifier.weight(1f).sizeIn(minHeight = OdMedidas.alvoToque)
                .then(if (aoClicarTitulo != null) Modifier.clickable(role = Role.Button, onClickLabel = "Editar $titulo", onClick = aoClicarTitulo) else Modifier),
            verticalArrangement = Arrangement.Center,
        ) {
            if (mostrarTitulo) Text(titulo, style = OdTema.tipografia.uiMedio, color = c.texto)
            if (descricao != null) Text(descricao, style = OdTema.tipografia.uiPequeno, color = c.texto2)
        }
        fun limitar(v: Int) = v.let { if (min != null) maxOf(min, it) else it }.let { if (max != null) minOf(max, it) else it }
        AtBotaoPasso(AtIcones.Minus, "Diminuir $titulo", { aoMudar(limitar(valor - 1)) }, aoSegurar = { aoMudar(limitar(valor - passoSegurar)) }, habilitado = min == null || valor > min)
        Text(
            valor.toString().replace('-', '−'), style = OdTema.tipografia.leitura, color = c.texto, maxLines = 1, textAlign = TextAlign.Center,
            modifier = Modifier.sizeIn(minWidth = 56.dp).padding(horizontal = OdEspacos.e1),
        )
        AtBotaoPasso(AtIcones.Plus, "Aumentar $titulo", { aoMudar(limitar(valor + 1)) }, aoSegurar = { aoMudar(limitar(valor + passoSegurar)) }, habilitado = max == null || valor < max)
    }
}

/** Campo de número inteiro. Vazio vira null; aceita negativo quando [negativo]. */
@Composable
fun AtCampoNumero(
    valor: Int?,
    aoMudar: (Int?) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    negativo: Boolean = false,
) {
    // Enquanto o campo está em foco, o texto é o que a pessoa digitou (dá para apagar tudo e digitar de novo, mesmo
    // que quem usa o campo troque o vazio por um padrão); fora do foco, mostra o valor de verdade.
    var texto by remember { mutableStateOf(valor?.toString() ?: "") }
    var emFoco by remember { mutableStateOf(false) }
    if (!emFoco && texto != (valor?.toString() ?: "")) texto = valor?.toString() ?: ""
    OutlinedTextField(
        value = texto,
        onValueChange = { novo ->
            val limpo = novo.filterIndexed { i, ch -> ch.isDigit() || (negativo && ch == '-' && i == 0) }.take(7)
            texto = limpo
            aoMudar(limpo.toIntOrNull())
        },
        label = { Text(rotulo, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (negativo) KeyboardType.Text else KeyboardType.Number),
        textStyle = OdTema.tipografia.ui,
        modifier = modifier.onFocusChanged { emFoco = it.isFocused },
    )
}

/**
 * Campo de data ou hora com os separadores já postos: a pessoa digita só os algarismos, no teclado numérico. Em [mascara]
 * cada # é um algarismo ("##/##/####"); o [valor] entra e sai com os separadores.
 */
@Composable
fun AtCampoMascara(valor: String, aoMudar: (String) -> Unit, rotulo: String, mascara: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = valor.filter { it.isDigit() },
        onValueChange = { n -> aoMudar(comMascara(n.filter { it.isDigit() }.take(mascara.count { it == '#' }), mascara)) },
        label = { Text(rotulo) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = { t ->
            TransformedText(
                AnnotatedString(comMascara(t.text, mascara)),
                object : OffsetMapping {
                    override fun originalToTransformed(offset: Int) = comMascara(t.text.take(offset), mascara).length
                    override fun transformedToOriginal(offset: Int) = mascara.take(offset).count { it == '#' }.coerceAtMost(t.text.length)
                },
            )
        },
        textStyle = OdTema.tipografia.ui, modifier = modifier.fillMaxWidth(),
    )
}

/** Os [algarismos] nos lugares dos # da [mascara]; os separadores só aparecem quando vem algarismo depois. */
fun comMascara(algarismos: String, mascara: String): String = buildString {
    var k = 0
    for (c in mascara) {
        if (k == algarismos.length) break
        append(if (c == '#') algarismos[k++] else c)
    }
}

/** Campo de texto simples de uma linha. */
@Composable
fun AtCampoTexto(valor: String, aoMudar: (String) -> Unit, rotulo: String, modifier: Modifier = Modifier, aoConcluir: (() -> Unit)? = null) {
    OutlinedTextField(
        value = valor, onValueChange = aoMudar, label = { Text(rotulo) }, singleLine = true,
        // Com [aoConcluir], o teclado continua aberto: dá para digitar vários nomes seguidos.
        keyboardOptions = if (aoConcluir != null) KeyboardOptions(imeAction = ImeAction.Done) else KeyboardOptions.Default,
        keyboardActions = if (aoConcluir != null) KeyboardActions(onDone = { aoConcluir() }) else KeyboardActions.Default,
        textStyle = OdTema.tipografia.ui, modifier = modifier.fillMaxWidth(),
    )
}

/** Bolinha de cor (jogador). */
@Composable
fun AtBolinha(cor: Color, modifier: Modifier = Modifier, tamanho: androidx.compose.ui.unit.Dp = 20.dp) {
    Box(modifier.size(tamanho).background(cor, CircleShape).border(OdMedidas.bordaFina, OdTema.cores.borda, CircleShape))
}

/** Estado vazio: ícone, texto e uma ação opcional. */
@Composable
fun AtVazio(icone: ImageVector, titulo: String, texto: String, acao: String? = null, aoAgir: () -> Unit = {}) {
    val c = OdTema.cores
    Column(
        Modifier.fillMaxWidth().padding(vertical = OdEspacos.e6),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(OdEspacos.e2),
    ) {
        Icon(icone, null, Modifier.size(40.dp), tint = c.texto2)
        Text(titulo, style = OdTema.tipografia.uiSubtitulo, color = c.texto, textAlign = TextAlign.Center)
        Text(texto, style = OdTema.tipografia.ui, color = c.texto2, textAlign = TextAlign.Center)
        if (acao != null) io.github.andrexagris.opendesign.OdBotao(acao, aoAgir, tipo = io.github.andrexagris.opendesign.OdTipoBotao.Primario)
    }
}

/** Chip selecionável (filtros e opções rápidas). */
@Composable
fun AtChip(texto: String, selecionado: Boolean, aoClicar: () -> Unit, modifier: Modifier = Modifier, marca: Boolean = true) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.total)
    Box(
        modifier.sizeIn(minHeight = OdMedidas.alvoToque).clickable(role = Role.Checkbox, onClick = aoClicar),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.background(if (selecionado) c.primaria.cor else c.superficieSutil, forma)
                .border(OdMedidas.bordaFina, if (selecionado) c.primaria.cor else c.bordaControle, forma)
                .padding(horizontal = OdEspacos.e3, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1),
        ) {
            if (selecionado && marca) Icon(OdIcones.Marca, null, Modifier.size(16.dp), tint = c.primaria.sobre)
            Text(
                texto, style = OdTema.tipografia.uiMedio.copy(fontWeight = if (selecionado) FontWeight.SemiBold else FontWeight.Medium),
                color = if (selecionado) c.primaria.sobre else c.texto, maxLines = 1,
            )
        }
    }
}

/** Resultado grande no centro (sorteios). */
@Composable
fun AtResultado(texto: String, modifier: Modifier = Modifier, legenda: String? = null) {
    val c = OdTema.cores
    Column(modifier.fillMaxWidth().padding(vertical = OdEspacos.e4), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(texto, style = OdTema.tipografia.leituraDestaque, color = c.texto, textAlign = TextAlign.Center)
        if (legenda != null) Text(legenda, style = OdTema.tipografia.ui, color = c.texto2, textAlign = TextAlign.Center)
    }
}
