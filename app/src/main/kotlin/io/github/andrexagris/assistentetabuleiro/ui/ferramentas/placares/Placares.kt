package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares

import androidx.compose.ui.platform.LocalWindowInfo
import io.github.andrexagris.assistentetabuleiro.ui.kit.SeletorGrupo
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import io.github.andrexagris.assistentetabuleiro.ui.kit.acimaDoTeclado
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.style.TextOverflow
import io.github.andrexagris.assistentetabuleiro.logica.VarianteTruco
import io.github.andrexagris.opendesign.odClicavel
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.ApostaTruco
import io.github.andrexagris.assistentetabuleiro.logica.PlacarRodadas
import io.github.andrexagris.assistentetabuleiro.logica.PlacarTruco
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.assistentetabuleiro.ui.kit.FolhaJogadores
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao

// ---------------------------------------------------------------- Placar por rodadas

@kotlinx.serialization.Serializable
data class EstadoRodadas(val placar: PlacarRodadas = PlacarRodadas(), val configurando: Boolean = true)

@Composable
fun TelaPlacarRodadas(padding: PaddingValues) {
    var estado by remember { Armazem.estado("placar.rodadas") { EstadoRodadas() } }
    if (estado.configurando || estado.placar.n == 0) ConfigRodadas(padding, estado.placar) { estado = EstadoRodadas(it, configurando = false) }
    else JogoRodadas(padding, estado.placar, { estado = estado.copy(placar = it) }, aoConfigurar = { estado = estado.copy(configurando = true) })
}

@Composable
private fun ConfigRodadas(padding: PaddingValues, atual: PlacarRodadas, aoComecar: (PlacarRodadas) -> Unit) {
    val lista by rememberJogadores()
    val nomes = remember { mutableStateListOf<String>().apply { addAll(atual.participantes) } }
    var novo by remember { mutableStateOf("") }
    var temMeta by remember { mutableStateOf(atual.meta != null) }
    var meta by remember { mutableStateOf(atual.meta) }
    var venceMaior by remember { mutableStateOf(atual.venceMaior) }
    var modoVidas by remember { mutableStateOf(atual.vidas != null) }
    var vidas by remember { mutableIntStateOf(atual.vidas ?: 3) }
    var editandoLista by remember { mutableStateOf(false) }
    var confirmarApagar by remember { mutableStateOf(false) }
    val mesmos = nomes.toList() == atual.participantes
    fun comecar(manterPontos: Boolean) = aoComecar(
        (if (manterPontos) atual.comParticipantes(nomes.toList()) else PlacarRodadas(participantes = nomes.toList())).copy(
            meta = if (!modoVidas && temMeta) meta else null,
            venceMaior = venceMaior,
            vidas = if (modoVidas) maxOf(1, vidas) else null,
        ),
    )
    AtColuna(padding) {
        AtPainel(titulo = "Jogadores ou duplas") {
            SeletorGrupo { g -> nomes.clear(); nomes.addAll(g.jogadores.map { it.nome }) }
            nomes.forEachIndexed { i, n ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(n, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                    OdBotaoIcone(OdIcones.Lixeira, "Remover $n", { nomes.removeAt(i) })
                }
            }
            val fora = lista.jogadores.filter { it.nome !in nomes }
            if (fora.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                if (fora.size > 1) AtChip("Todos (${fora.size})", false, { nomes.addAll(fora.map { it.nome }) })
                fora.forEach { j -> AtChip(j.nome, false, { nomes.add(j.nome) }) }
            }
            val adicionar = { if (novo.isNotBlank()) { nomes.add(novo.trim()); novo = "" } }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                AtCampoTexto(novo, { novo = it }, "Nome ou dupla (ex.: Ana e Bia)", Modifier.weight(1f), aoConcluir = adicionar)
                OdBotao("Adicionar", adicionar, habilitado = novo.isNotBlank())
            }
            OdBotao("Editar a lista da partida", { editandoLista = true }, icone = AtIcones.Users, tipo = OdTipoBotao.Terciario)
        }
        AtPainel(titulo = "Regras") {
            OdSegmentado(listOf(false to "Pontos", true to "Vidas (cacheta)"), modoVidas, { modoVidas = it }, Modifier.fillMaxWidth())
            if (modoVidas) {
                AtAjuda("Cada um começa com estas vidas; cada rodada lança as vidas perdidas. Quem zera é eliminado.")
                AtCampoNumero(vidas, { vidas = it ?: 1 }, "Vidas de cada um")
            } else {
                OdSegmentado(listOf(true to "Maior vence", false to "Menor vence"), venceMaior, { venceMaior = it }, Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Meta de pontos", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                    OdInterruptor(temMeta, { temMeta = it })
                }
                if (temMeta) AtCampoNumero(meta, { meta = it }, "A partida acaba quando alguém chegar a")
            }
        }
        OdBotao(if (atual.rodadas.isEmpty()) "Começar" else "Continuar a partida", {
            if (!mesmos && atual.rodadas.isNotEmpty()) confirmarApagar = true else comecar(manterPontos = true)
        }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, habilitado = nomes.size >= 1, navega = true)
    }
    if (editandoLista) FolhaJogadores { editandoLista = false }
    if (confirmarApagar) OdDialogo(
        "Manter os pontos já lançados?",
        "Os participantes mudaram. Quem continua fica com os pontos das ${atual.rodadas.size} rodadas e quem entrou começa com 0.",
        "Manter os pontos", { confirmarApagar = false; comecar(manterPontos = true) }, { confirmarApagar = false },
    ) {
        OdBotao("Apagar as rodadas", { confirmarApagar = false; comecar(manterPontos = false) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
    }
}

private val COL_RODADA: Dp = 30.dp
private val COL_PONTO: Dp = 84.dp
private const val COLUNAS_SEM_ROLAR = 6

/** "−50" com o sinal de menos de verdade, da largura do algarismo. */
private fun pontos(v: Int) = v.toString().replace('-', '−')

private val SalvarLancamento = listSaver<SnapshotStateList<TextFieldValue>, String>(
    save = { l -> l.map { it.text } },
    restore = { l -> l.map { TextFieldValue(it, TextRange(it.length)) }.toMutableStateList() },
)

/**
 * A tabela da partida: nomes e totais presos em cima, a linha de lançamento e o botão presos embaixo, e só as rodadas
 * rolam no meio. Com muitas rodadas ou com o teclado aberto, o total e o campo continuam à vista.
 */
@Composable
private fun JogoRodadas(padding: PaddingValues, p: PlacarRodadas, mudar: (PlacarRodadas) -> Unit, aoConfigurar: () -> Unit) {
    val c = OdTema.cores
    var editando by remember { mutableStateOf<Int?>(null) }
    var confirmarNova by remember { mutableStateOf(false) }
    // O que foi digitado e ainda não lançado continua lá ao voltar da calculadora ou das notas.
    val lancamento = rememberSaveable(p.n, p.rodadas.size, saver = SalvarLancamento) { List(p.n) { TextFieldValue("") }.toMutableStateList() }
    val rolagem = rememberScrollState()
    val rolagemRodadas = rememberScrollState()
    val focos = remember(p.n) { List(p.n) { FocusRequester() } }
    var emFoco by remember { mutableStateOf<Int?>(null) }
    val totais = p.totais()
    val vidas = p.vidasRestantes()
    val eliminados = p.eliminados()
    val lideres = p.lideres()
    val vencedores = p.vencedores()
    LaunchedEffect(p.rodadas.size) { rolagemRodadas.scrollTo(rolagemRodadas.maxValue) }
    fun valor(j: Int) = lancamento[j].text.toIntOrNull()
    val podeLancar = lancamento.indices.any { valor(it) != null }
    fun lancar() { if (podeLancar) mudar(p.lancar(List(p.n) { valor(it) ?: 0 })) }

    BoxWithConstraints(Modifier.fillMaxSize().acimaDoTeclado(padding).padding(padding)) {
        // Deitado com o teclado aberto não sobra altura para prender nada: aí a tela inteira rola.
        val rolarTudo = maxHeight < 280.dp
        val apertado = maxHeight < 460.dp
        val largura = maxWidth - OdMedidas.gradeMargemCompacta * 2
        // Até 6 participantes, as colunas dividem a largura da tela; com mais, têm largura fixa e a tabela rola de lado.
        val cabe = p.n <= COLUNAS_SEM_ROLAR
        val colPonto = if (cabe) (largura - COL_RODADA) / maxOf(1, p.n) else COL_PONTO
        val deLado = if (cabe) Modifier else Modifier.horizontalScroll(rolagem)
        // Todos os números da tabela diminuem juntos quando algum não cabe na coluna.
        val maisLongo = (totais + p.rodadas.flatten()).maxOfOrNull { pontos(it).length }?.coerceAtLeast(4) ?: 4
        val base = OdTema.tipografia.leitura
        val estilo = base.copy(fontSize = minOf(base.fontSize.value, (colPonto - OdEspacos.e2).value / (0.62f * maisLongo)).sp, textAlign = TextAlign.Center)
        Column(
            Modifier.fillMaxSize().then(if (rolarTudo) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = OdMedidas.gradeMargemCompacta, vertical = OdEspacos.e3),
            verticalArrangement = Arrangement.spacedBy(OdEspacos.e2),
        ) {
            if (vencedores != null) {
                Row(Modifier.fillMaxWidth().background(c.primaria.fundo, RoundedCornerShape(OdRaios.painel)).padding(OdEspacos.e3), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                    Icon(AtIcones.Trophy, null, tint = c.primaria.texto)
                    Text(vencedores.joinToString(" e ") { p.participantes[it] } + if (vencedores.size > 1) " empataram" else " venceu", style = OdTema.tipografia.uiSubtitulo, color = c.texto)
                }
            } else if (!apertado) AtAjuda(
                when {
                    p.vidas != null -> "Cada um começou com ${p.vidas} vidas."
                    p.meta != null -> "Até ${p.meta} pontos. " + if (p.venceMaior) "Vence quem tem mais." else "Vence quem tem menos."
                    else -> if (p.venceMaior) "Vence quem tem mais pontos." else "Vence quem tem menos pontos."
                },
            )
            Row(deLado, verticalAlignment = Alignment.Bottom) {
                Text("#", style = OdTema.tipografia.uiPequeno, color = c.texto2, modifier = Modifier.width(COL_RODADA))
                p.participantes.forEachIndexed { j, n ->
                    Column(Modifier.width(colPonto), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            n, style = OdTema.tipografia.uiMedio.copy(fontWeight = FontWeight.SemiBold), color = if (j in eliminados) c.textoDesabilitado else c.texto,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        Text(pontos(vidas?.get(j) ?: totais[j]), style = estilo.copy(fontWeight = FontWeight.Bold), color = if (j in lideres) c.primaria.texto else c.texto, maxLines = 1)
                        if (vidas != null) Text(
                            if (j in eliminados) "fora" else if (vidas[j] == 1) "vida" else "vidas",
                            style = OdTema.tipografia.uiPequeno, color = if (j in eliminados) c.erro.texto else c.texto2,
                        )
                    }
                }
            }
            HorizontalDivider(thickness = OdMedidas.bordaFina, color = c.borda)
            Column(if (rolarTudo) deLado else Modifier.weight(1f, fill = false).verticalScroll(rolagemRodadas).then(deLado)) {
                if (p.rodadas.isEmpty()) AtAjuda("Digite os pontos da primeira rodada e toque em lançar.")
                p.rodadas.forEachIndexed { k, r ->
                    Row(
                        Modifier.height(OdMedidas.alvoToque).clickable(role = Role.Button, onClickLabel = "Editar rodada ${k + 1}") { editando = k },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${k + 1}", style = OdTema.tipografia.uiPequeno, color = c.texto2, modifier = Modifier.width(COL_RODADA))
                        r.forEach { v -> Text(pontos(v), style = estilo, color = c.texto, maxLines = 1, modifier = Modifier.width(colPonto)) }
                    }
                }
            }
            // Linha de lançamento: o Próximo do teclado passa para o jogador seguinte e, no último, lança a rodada.
            Row(deLado, verticalAlignment = Alignment.CenterVertically) {
                Text("${p.rodadas.size + 1}", style = OdTema.tipografia.uiPequeno, color = c.texto2, modifier = Modifier.width(COL_RODADA))
                repeat(p.n) { j ->
                    val proximo = (j + 1 until p.n).firstOrNull { it !in eliminados }
                    CampoPonto(
                        lancamento[j], estilo, j !in eliminados, "${if (vidas != null) "Vidas perdidas" else "Pontos"} de ${p.participantes[j]} na rodada", colPonto,
                        Modifier.focusRequester(focos[j]).onFocusChanged { if (it.isFocused) emFoco = j else if (emFoco == j) emFoco = null },
                        ultimo = proximo == null,
                        aoAvancar = {
                            if (proximo != null) focos[proximo].requestFocus()
                            else if (podeLancar) { lancar(); (0 until p.n).firstOrNull { it !in eliminados }?.let { focos[it].requestFocus() } }
                        },
                    ) { lancamento[j] = it }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                // Os teclados numéricos escondem o sinal de menos: este botão troca o sinal do campo em uso.
                if (vidas == null) OdBotao("+/−", {
                    val j = emFoco ?: return@OdBotao
                    val t = lancamento[j].text.let { if (it.startsWith("-")) it.drop(1) else "-$it" }
                    lancamento[j] = TextFieldValue(t, TextRange(t.length))
                }, Modifier.semantics { contentDescription = "Trocar o sinal" }, habilitado = emFoco != null)
                OdBotao(
                    if (vidas != null) "Lançar vidas perdidas" else "Lançar rodada", { lancar() }, Modifier.weight(1f),
                    tipo = OdTipoBotao.Primario, icone = AtIcones.Plus, habilitado = podeLancar,
                )
            }
            if (!apertado) {
                AtAjuda("Toque numa rodada lançada para editar. Campo vazio conta como 0.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                    OdBotao("Desfazer", { mudar(p.desfazer()) }, icone = AtIcones.ArrowBackUp, tipo = OdTipoBotao.Terciario, habilitado = p.anteriores.isNotEmpty())
                    OdBotao("Regras", aoConfigurar, icone = OdIcones.Configuracoes, tipo = OdTipoBotao.Terciario, navega = true)
                    OdBotao("Nova", { confirmarNova = true }, icone = OdIcones.Restaurar, tipo = OdTipoBotao.Terciario, habilitado = p.rodadas.isNotEmpty())
                }
            }
        }
    }
    editando?.let { k ->
        val valores = remember(k) { mutableStateListOf<Int?>().apply { addAll(p.rodadas[k]) } }
        AtDialogo("Editar a rodada ${k + 1}", null, "Salvar", { mudar(p.editar(k, valores.map { it ?: 0 })); editando = null }, { editando = null }) {
            p.participantes.forEachIndexed { j, n -> AtCampoNumero(valores[j], { valores[j] = it }, n, Modifier.fillMaxWidth().padding(bottom = OdEspacos.e1), negativo = true) }
            OdBotao("Apagar a rodada", { mudar(p.apagar(k)); editando = null }, tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
        }
    }
    if (confirmarNova) OdDialogo(
        "Começar uma nova partida?", "As rodadas são apagadas; jogadores e regras continuam. O Desfazer traz a partida de volta.", "Nova partida",
        { mudar(p.novaPartida()); confirmarNova = false }, { confirmarNova = false }, icone = OdIcones.Restaurar,
    )
}

@Composable
private fun CampoPonto(
    valor: TextFieldValue, estilo: TextStyle, habilitado: Boolean, descricao: String, largura: Dp, modifier: Modifier, ultimo: Boolean,
    aoAvancar: () -> Unit, aoMudar: (TextFieldValue) -> Unit,
) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.controle)
    var foco by remember { mutableStateOf(false) }
    BasicTextField(
        value = valor,
        onValueChange = { n ->
            val limpo = n.text.replace('−', '-').filterIndexed { i, ch -> ch.isDigit() || (ch == '-' && i == 0) }.take(6)
            aoMudar(if (limpo == n.text) n else TextFieldValue(limpo, TextRange(minOf(n.selection.end, limpo.length))))
        },
        enabled = habilitado, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = if (ultimo) ImeAction.Done else ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { aoAvancar() }, onDone = { aoAvancar() }),
        textStyle = estilo.copy(color = if (habilitado) c.texto else c.textoDesabilitado, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(c.primaria.cor),
        modifier = modifier.onFocusChanged { foco = it.isFocused }.padding(horizontal = 2.dp).width(largura - 4.dp).height(52.dp)
            .background(c.superficieSutil, forma).border(if (foco) 2.dp else OdMedidas.bordaFina, if (foco) c.primaria.cor else c.bordaControle, forma)
            .semantics { contentDescription = descricao },
        decorationBox = { campo -> Box(contentAlignment = Alignment.Center) { campo() } },
    )
}

// ---------------------------------------------------------------- Placar de truco

/** Desfazer na barra: um toque errado no meio da mão se acerta sem rolar a tela. */
@Composable
fun AcaoDesfazerTruco() {
    var p by remember { Armazem.estado("placar.truco") { PlacarTruco() } }
    OdBotaoIcone(AtIcones.ArrowBackUp, "Desfazer", { p = p.desfazer() }, habilitado = p.anteriores.isNotEmpty())
}

@Composable
fun TelaPlacarTruco(padding: PaddingValues) {
    val c = OdTema.cores
    var p by remember { Armazem.estado("placar.truco") { PlacarTruco() } }
    var editandoNomes by remember { mutableStateOf(false) }
    var confirmarZerar by remember { mutableStateOf(false) }
    AtColuna(padding) {
        p.campeao?.let { d ->
            Row(Modifier.fillMaxWidth().background(c.primaria.fundo, RoundedCornerShape(OdRaios.painel)).padding(OdEspacos.e4), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                Icon(AtIcones.Trophy, null, tint = c.primaria.texto)
                Column(Modifier.weight(1f)) {
                    Text("${p.nomes[d]} venceu a melhor de 3", style = OdTema.tipografia.uiSubtitulo, color = c.texto)
                    Text("${p.partidas[0]} a ${p.partidas[1]}", style = OdTema.tipografia.ui, color = c.texto2)
                }
            }
            OdBotao("Nova melhor de 3", { p = p.novaDisputa() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Restaurar)
        }
        if (p.campeao == null) p.ultimaPartida?.let { d ->
            AtAjuda("${p.nomes[d]} fez 12 e ganhou a partida. Placar zerado para a próxima. Se foi engano, toque em Desfazer, na barra de cima.")
        }
        p.maoEspecial()?.let { aviso ->
            Row(Modifier.fillMaxWidth().background(c.aviso.fundo, RoundedCornerShape(OdRaios.painel)).padding(OdEspacos.e3), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                Icon(OdIcones.Aviso, null, tint = c.aviso.texto)
                Text(aviso, style = OdTema.tipografia.uiMedio, color = c.texto)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
            repeat(2) { d -> LadoTruco(p, d, Modifier.weight(1f)) { a -> p = p.marcar(d, a) } }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Ajustes", { editandoNomes = true }, icone = AtIcones.Pencil)
            OdBotao("Zerar", { confirmarZerar = true }, icone = OdIcones.Restaurar)
        }
        AtPainel(Modifier.clip(RoundedCornerShape(OdRaios.painel)).odClicavel({ p = p.passarCartas() }, rotulo = "Passar para o próximo")) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                Icon(AtIcones.PlayCard, null, tint = c.secundaria.texto)
                Column(Modifier.weight(1f)) {
                    Text("Dá as cartas", style = OdTema.tipografia.uiPequeno, color = c.texto2)
                    Text("${p.lugares[p.quemDa]} (${p.nomes[p.dupla]})", style = OdTema.tipografia.uiMedio, color = c.texto)
                }
            }
            AtAjuda("Avança a cada mão marcada. Toque para acertar.")
        }
    }
    if (confirmarZerar) OdDialogo(
        "Zerar o placar?", "Os pontos e as partidas vencidas voltam a zero. O Desfazer da barra traz de volta.", "Zerar",
        { p = p.novaDisputa(); confirmarZerar = false }, { confirmarZerar = false }, icone = OdIcones.Restaurar,
    )
    if (editandoNomes) {
        val nomes = remember { mutableStateListOf<String>().apply { addAll(p.nomes) } }
        val lugares = remember { mutableStateListOf<String>().apply { addAll(p.lugares) } }
        var variante by remember { mutableStateOf(p.variante) }
        AtDialogo("Nomes e regras", null, "Salvar", {
            p = p.copy(variante = variante, nomes = nomes.map { it.ifBlank { "Dupla" } }, lugares = lugares.map { it.ifBlank { "Jogador" } }); editandoNomes = false
        }, { editandoNomes = false }) {
            Column(Modifier.fillMaxWidth().padding(bottom = OdEspacos.e2)) {
                Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                    OdSegmentado(VarianteTruco.entries.map { it to it.nome }, variante, { variante = it }, Modifier.fillMaxWidth())
                    AtAjuda("A mão vale " + ApostaTruco.entries.joinToString(", ") { variante.pontos(it).toString() } + ". A partida vai até 12.")
                    AtCampoTexto(nomes[0], { nomes[0] = it }, "Primeira dupla")
                    AtCampoTexto(nomes[1], { nomes[1] = it }, "Segunda dupla")
                    AtAjuda("Os lugares seguem a ordem da mesa: um de cada dupla, alternando.", Modifier.padding(top = OdEspacos.e2))
                    lugares.indices.forEach { k -> AtCampoTexto(lugares[k], { lugares[k] = it }, "Lugar ${k + 1} (${if (k % 2 == 0) "primeira" else "segunda"} dupla)") }
                }
            }
        }
    }
}

@Composable
private fun LadoTruco(p: PlacarTruco, d: Int, modifier: Modifier, aoMarcar: (ApostaTruco) -> Unit) {
    val c = OdTema.cores
    val deitado = LocalWindowInfo.current.containerSize.let { it.width > it.height }
    val forma = RoundedCornerShape(OdRaios.painel)
    Column(
        modifier.background(c.superficie, forma).padding(OdEspacos.e3),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e2),
    ) {
        // O número inteiro também marca a mão simples: é o alvo maior e o lance mais comum.
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(OdRaios.controle))
                .odClicavel({ aoMarcar(ApostaTruco.Normal) }, habilitado = p.campeao == null, rotulo = "Mais ${p.variante.pontos(ApostaTruco.Normal)} para ${p.nomes[d]}"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(p.nomes[d], style = OdTema.tipografia.uiTitulo, color = c.texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // Dois algarismos sempre numa linha só: com tela estreita e letra grande, o número é que diminui.
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val cabe = with(LocalDensity.current) { (maxWidth / 1.4f).toSp() }
                val tamanho = minOf((OdTema.tipografia.leituraDestaque.fontSize * if (deitado) 1.4f else 2.2f).value, cabe.value).sp
                Text(p.pontos[d].toString(), style = OdTema.tipografia.leituraDestaque.copy(fontSize = tamanho, lineHeight = tamanho * 1.1f), color = c.texto, maxLines = 1, softWrap = false)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1), verticalAlignment = Alignment.CenterVertically) {
            Text("Partidas", style = OdTema.tipografia.uiPequeno, color = c.texto2)
            repeat(PlacarTruco.PARTIDAS_PARA_VENCER) { k ->
                val ganhou = k < p.partidas[d]
                Box(Modifier.size(14.dp).background(if (ganhou) c.primaria.cor else c.superficieSutil, CircleShape).border(OdMedidas.bordaFina, c.bordaControle, CircleShape))
            }
            Text("${p.partidas[d]}", style = OdTema.tipografia.uiPequeno, color = c.texto2, modifier = Modifier.semantics { contentDescription = "${p.partidas[d]} partidas vencidas" })
        }
        val aposta: @Composable (ApostaTruco, String, Modifier) -> Unit = { a, texto, m ->
            OdBotao(texto, { aoMarcar(a) }, m, tipo = if (a == ApostaTruco.Normal) OdTipoBotao.Primario else OdTipoBotao.Secundario, habilitado = p.campeao == null)
        }
        // Deitado há largura e falta altura: todos numa linha, só com os pontos, como no modo mesa.
        if (deitado) Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            ApostaTruco.entries.forEach { a ->
                val vale = p.variante.pontos(a)
                aposta(a, "+$vale", Modifier.weight(1f).semantics { contentDescription = "Mais $vale para ${p.nomes[d]}" + if (a == ApostaTruco.Normal) "" else " (${a.nome.lowercase()})" })
            }
        } else ApostaTruco.entries.forEach { a ->
            val vale = p.variante.pontos(a)
            aposta(a, if (a == ApostaTruco.Normal) "+$vale" else "${a.nome} ($vale)", Modifier.fillMaxWidth())
        }
    }
}

