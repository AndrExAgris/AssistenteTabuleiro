package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares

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
    fun comecar() = aoComecar(
        PlacarRodadas(
            participantes = nomes.toList(),
            rodadas = if (mesmos) atual.rodadas else emptyList(),
            meta = if (!modoVidas && temMeta) meta else null,
            venceMaior = venceMaior,
            vidas = if (modoVidas) maxOf(1, vidas) else null,
        ),
    )
    AtColuna(padding) {
        AtPainel(titulo = "Jogadores ou duplas") {
            nomes.forEachIndexed { i, n ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(n, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                    OdBotaoIcone(OdIcones.Lixeira, "Remover $n", { nomes.removeAt(i) })
                }
            }
            val fora = lista.jogadores.filter { it.nome !in nomes }
            if (fora.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                fora.forEach { j -> AtChip(j.nome, false, { nomes.add(j.nome) }) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                AtCampoTexto(novo, { novo = it }, "Nome ou dupla (ex.: Ana e Bia)", Modifier.weight(1f))
                OdBotao("Adicionar", { if (novo.isNotBlank()) { nomes.add(novo.trim()); novo = "" } }, habilitado = novo.isNotBlank())
            }
            OdBotao("Editar a lista da partida", { editandoLista = true }, icone = AtIcones.Users, tipo = OdTipoBotao.Terciario)
        }
        AtPainel(titulo = "Regras") {
            OdSegmentado(listOf(false to "Pontos", true to "Vidas (cacheta)"), modoVidas, { modoVidas = it }, Modifier.fillMaxWidth())
            if (modoVidas) {
                AtAjuda("Cada um começa com estas vidas; cada rodada lança as vidas perdidas. Quem zera é eliminado.")
                AtCampoNumero(vidas, { vidas = it ?: 1 }, "Vidas de cada um")
            } else {
                OdSegmentado(listOf(true to "Vence quem tem mais", false to "Vence quem tem menos"), venceMaior, { venceMaior = it }, Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Meta de pontos", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                    OdInterruptor(temMeta, { temMeta = it })
                }
                if (temMeta) AtCampoNumero(meta, { meta = it }, "A partida acaba quando alguém chegar a")
            }
        }
        OdBotao("Começar", {
            if (!mesmos && atual.rodadas.isNotEmpty()) confirmarApagar = true else comecar()
        }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, habilitado = nomes.size >= 1, navega = true)
    }
    if (editandoLista) FolhaJogadores { editandoLista = false }
    if (confirmarApagar) OdDialogo(
        "Apagar as rodadas?",
        "Os participantes mudaram, então as ${atual.rodadas.size} rodadas já lançadas são apagadas. Para mantê-las, volte os participantes como estavam.",
        "Apagar e começar", { confirmarApagar = false; comecar() }, { confirmarApagar = false }, destrutivo = true,
    )
}

private val COL_RODADA: Dp = 44.dp
private val COL_PONTO: Dp = 84.dp
private const val COLUNAS_SEM_ROLAR = 4

@Composable
private fun JogoRodadas(padding: PaddingValues, p: PlacarRodadas, mudar: (PlacarRodadas) -> Unit, aoConfigurar: () -> Unit) {
    val c = OdTema.cores
    var editando by remember { mutableStateOf<Int?>(null) }
    var confirmarNova by remember { mutableStateOf(false) }
    val lancamento = remember(p.n, p.rodadas.size) { mutableStateListOf<Int?>().apply { repeat(p.n) { add(null) } } }
    val rolagem = rememberScrollState()
    val totais = p.totais()
    val vidas = p.vidasRestantes()
    val eliminados = p.eliminados()
    val lideres = p.lideres()
    val vencedores = p.vencedores()
    AtColuna(padding) {
        if (vencedores != null) {
            Row(Modifier.fillMaxWidth().background(c.primaria.fundo, RoundedCornerShape(OdRaios.painel)).padding(OdEspacos.e4), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                Icon(AtIcones.Trophy, null, tint = c.primaria.texto)
                Text(vencedores.joinToString(" e ") { p.participantes[it] } + if (vencedores.size > 1) " empataram" else " venceu", style = OdTema.tipografia.uiSubtitulo, color = c.texto)
            }
        }
        // Até 4 participantes, as colunas dividem a largura da tela; com mais, têm largura fixa e a tabela rola de lado.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        val colPonto = if (p.n <= COLUNAS_SEM_ROLAR) (maxWidth - COL_RODADA) / maxOf(1, p.n) else COL_PONTO
        Column(if (p.n <= COLUNAS_SEM_ROLAR) Modifier else Modifier.horizontalScroll(rolagem)) {
            // Cabeçalho com nomes e totais (sempre visível no topo da tabela).
            Row(verticalAlignment = Alignment.Bottom) {
                Text("#", style = OdTema.tipografia.uiPequeno, color = c.texto2, modifier = Modifier.width(COL_RODADA))
                p.participantes.forEachIndexed { j, n ->
                    Column(Modifier.width(colPonto).padding(end = OdEspacos.e1)) {
                        Text(n, style = OdTema.tipografia.uiPequeno.copy(fontWeight = FontWeight.SemiBold), color = if (j in eliminados) c.textoDesabilitado else c.texto, maxLines = 2)
                        val total = if (vidas != null) "${vidas[j]} vidas" else totais[j].toString()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(total, style = OdTema.tipografia.leitura, color = if (j in lideres) c.primaria.texto else c.texto)
                            if (j in eliminados) Text(" fora", style = OdTema.tipografia.uiPequeno, color = c.erro.texto)
                        }
                    }
                }
            }
            p.rodadas.forEachIndexed { k, r ->
                Row(
                    Modifier.height(OdMedidas.alvoToque).clickable(role = Role.Button, onClickLabel = "Editar rodada ${k + 1}") { editando = k },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${k + 1}", style = OdTema.tipografia.uiPequeno, color = c.texto2, modifier = Modifier.width(COL_RODADA))
                    r.forEach { v -> Text(v.toString(), style = OdTema.tipografia.leitura, color = c.texto, modifier = Modifier.width(colPonto)) }
                }
            }
            // Linha de lançamento.
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = OdEspacos.e2)) {
                Text("${p.rodadas.size + 1}", style = OdTema.tipografia.uiPequeno, color = c.texto2, modifier = Modifier.width(COL_RODADA))
                repeat(p.n) { j ->
                    CampoPonto(lancamento[j], j !in eliminados, "Pontos de ${p.participantes[j]} na rodada", colPonto) { lancamento[j] = it }
                }
            }
        }
        }
        OdBotao(
            if (vidas != null) "Lançar vidas perdidas" else "Lançar rodada",
            { mudar(p.lancar(lancamento.map { it ?: 0 })) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Plus,
            habilitado = lancamento.any { it != null },
        )
        AtAjuda("Toque numa rodada lançada para editar. Campo vazio conta como 0.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Desfazer", { mudar(p.desfazer()) }, icone = AtIcones.ArrowBackUp, habilitado = p.anteriores.isNotEmpty())
            OdBotao("Regras e jogadores", aoConfigurar, icone = OdIcones.Configuracoes, navega = true)
            OdBotao("Nova partida", { confirmarNova = true }, icone = OdIcones.Restaurar)
        }
    }
    editando?.let { k ->
        val valores = remember(k) { mutableStateListOf<Int?>().apply { addAll(p.rodadas[k]) } }
        OdDialogo("Editar a rodada ${k + 1}?", null, "Salvar", { mudar(p.editar(k, valores.map { it ?: 0 })); editando = null }, { editando = null }) {
            p.participantes.forEachIndexed { j, n -> AtCampoNumero(valores[j], { valores[j] = it }, n, Modifier.fillMaxWidth().padding(bottom = OdEspacos.e1), negativo = true) }
            OdBotao("Apagar a rodada", { mudar(p.apagar(k)); editando = null }, tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
        }
    }
    if (confirmarNova) OdDialogo(
        "Começar uma nova partida?", "As rodadas são apagadas. Jogadores e regras continuam.", "Nova partida",
        { mudar(p.novaPartida()); confirmarNova = false }, { confirmarNova = false }, icone = OdIcones.Restaurar,
    )
}

@Composable
private fun CampoPonto(valor: Int?, habilitado: Boolean, descricao: String, largura: Dp, aoMudar: (Int?) -> Unit) {
    val c = OdTema.cores
    var texto by remember(valor == null) { mutableStateOf(valor?.toString() ?: "") }
    val forma = RoundedCornerShape(OdRaios.controle)
    BasicTextField(
        value = texto,
        onValueChange = { n ->
            val limpo = n.replace('−', '-').filterIndexed { i, ch -> ch.isDigit() || (ch == '-' && i == 0) }.take(6)
            texto = limpo; aoMudar(limpo.toIntOrNull())
        },
        enabled = habilitado, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        textStyle = OdTema.tipografia.leitura.copy(color = if (habilitado) c.texto else c.textoDesabilitado, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(c.primaria.cor),
        modifier = Modifier.padding(end = OdEspacos.e1).width(largura - OdEspacos.e1).height(52.dp)
            .background(c.superficieSutil, forma).border(OdMedidas.bordaFina, c.bordaControle, forma).semantics { contentDescription = descricao },
        decorationBox = { campo -> Box(contentAlignment = Alignment.Center) { campo() } },
    )
}

// ---------------------------------------------------------------- Placar de truco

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
            AtAjuda("${p.nomes[d]} fez 12 e ganhou a partida. Placar zerado para a próxima.")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
            repeat(2) { d -> LadoTruco(p, d, Modifier.weight(1f)) { pts -> p = p.marcar(d, pts) } }
        }
        AtPainel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                Icon(AtIcones.PlayCard, null, tint = c.secundaria.texto)
                Column(Modifier.weight(1f)) {
                    Text("Dá as cartas", style = OdTema.tipografia.uiPequeno, color = c.texto2)
                    Text("${p.lugares[p.quemDa]} (${p.nomes[p.dupla]})", style = OdTema.tipografia.uiMedio, color = c.texto)
                }
            }
            AtAjuda("Avança a cada mão marcada.")
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Desfazer", { p = p.desfazer() }, icone = AtIcones.ArrowBackUp, habilitado = p.anteriores.isNotEmpty())
            OdBotao("Nomes", { editandoNomes = true }, icone = AtIcones.Pencil)
            OdBotao("Zerar", { confirmarZerar = true }, icone = OdIcones.Restaurar)
        }
    }
    if (confirmarZerar) OdDialogo(
        "Zerar o placar?", "Os pontos e as partidas vencidas voltam a zero, sem como desfazer.", "Zerar",
        { p = p.novaDisputa(); confirmarZerar = false }, { confirmarZerar = false }, destrutivo = true, icone = OdIcones.Restaurar,
    )
    if (editandoNomes) {
        val nomes = remember { mutableStateListOf<String>().apply { addAll(p.nomes) } }
        val lugares = remember { mutableStateListOf<String>().apply { addAll(p.lugares) } }
        OdDialogo("Quais os nomes das duplas?", "Os lugares seguem a ordem da mesa: um de cada dupla, alternando.", "Salvar", {
            p = p.copy(nomes = nomes.map { it.ifBlank { "Dupla" } }, lugares = lugares.map { it.ifBlank { "Jogador" } }); editandoNomes = false
        }, { editandoNomes = false }) {
            Column(Modifier.height(360.dp).fillMaxWidth().padding(bottom = OdEspacos.e2)) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                    AtCampoTexto(nomes[0], { nomes[0] = it }, "Primeira dupla")
                    AtCampoTexto(nomes[1], { nomes[1] = it }, "Segunda dupla")
                    lugares.indices.forEach { k -> AtCampoTexto(lugares[k], { lugares[k] = it }, "Lugar ${k + 1} (${if (k % 2 == 0) "primeira" else "segunda"} dupla)") }
                }
            }
        }
    }
}

@Composable
private fun LadoTruco(p: PlacarTruco, d: Int, modifier: Modifier, aoMarcar: (Int) -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.painel)
    Column(
        modifier.background(c.superficie, forma).padding(OdEspacos.e3),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e2),
    ) {
        Text(p.nomes[d], style = OdTema.tipografia.uiSubtitulo, color = c.texto, maxLines = 1)
        Text(p.pontos[d].toString(), style = OdTema.tipografia.leituraDestaque.copy(fontSize = OdTema.tipografia.leituraDestaque.fontSize * 1.6f), color = c.texto)
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1), verticalAlignment = Alignment.CenterVertically) {
            Text("Partidas", style = OdTema.tipografia.uiPequeno, color = c.texto2)
            repeat(PlacarTruco.PARTIDAS_PARA_VENCER) { k ->
                val ganhou = k < p.partidas[d]
                Box(Modifier.size(14.dp).background(if (ganhou) c.primaria.cor else c.superficieSutil, CircleShape).border(OdMedidas.bordaFina, c.bordaControle, CircleShape))
            }
            Text("${p.partidas[d]}", style = OdTema.tipografia.uiPequeno, color = c.texto2, modifier = Modifier.semantics { contentDescription = "${p.partidas[d]} partidas vencidas" })
        }
        ApostaTruco.entries.forEach { a ->
            OdBotao(
                if (a == ApostaTruco.Normal) "+1" else "${a.nome} (${a.pontos})", { aoMarcar(a.pontos) }, Modifier.fillMaxWidth(),
                tipo = if (a == ApostaTruco.Normal) OdTipoBotao.Primario else OdTipoBotao.Secundario, habilitado = p.campeao == null,
            )
        }
    }
}

