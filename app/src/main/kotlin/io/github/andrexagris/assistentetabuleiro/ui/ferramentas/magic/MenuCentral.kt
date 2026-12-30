package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import androidx.compose.runtime.MutableState
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.ContadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.RelogioMagic
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.SeletorGrupo
import io.github.andrexagris.opendesign.OdLinhaInterruptor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.dados.DadoAnimado
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.EstadoMoeda
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.MoedaGirando
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.nomeLado
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.assistentetabuleiro.ui.telas.FolhaUtilitarios
import io.github.andrexagris.opendesign.odClicavel
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlin.random.Random

private enum class TelaMenu(val titulo: String) {
    Principal("Opções da partida"), Perfis("Perfis dos jogadores"), Dados("Rolar dados"), Moeda("Jogar uma moeda"),
    QuemComeca("Sortear um jogador"), VidaDeVarios("Mudar a vida de vários"), NovaPartida("Nova partida"),
}

/** Opções do botão central, por cima da mesa (sem girar: quem tocou lê). */
@Composable
fun MenuCentral(partida: PartidaMagic, mudar: Atualizar, aoFechar: () -> Unit, aoNovaPartida: (PartidaMagic) -> Unit,
    /** Volta a última mudança de qualquer jogador; null quando não há o que desfazer. */
    aoDesfazer: (() -> Unit)?, ultimaMudanca: String?,
    /** O relógio da mesa; null com os dois tempos desligados. */
    relogio: MutableState<RelogioMagic>? = null,
) {
    val c = OdTema.cores
    val nav = LocalNavegacao.current
    var tela by remember { mutableStateOf(TelaMenu.Principal) }
    var confirmarReinicio by remember { mutableStateOf(false) }
    var utilitarios by remember { mutableStateOf(false) }
    BackHandler { if (tela == TelaMenu.Principal) aoFechar() else tela = TelaMenu.Principal }

    Box(
        Modifier.fillMaxSize().background(c.sobreposicaoModal)
            .clickable(remember { MutableInteractionSource() }, indication = null) { aoFechar() },
        contentAlignment = Alignment.Center,
    ) {
        val forma = RoundedCornerShape(OdRaios.flutuante)
        Column(
            Modifier.padding(OdEspacos.e4).widthIn(max = 460.dp).fillMaxWidth()
                .background(c.superficieElevada, forma).border(OdMedidas.bordaFina, c.borda, forma)
                .clickable(remember { MutableInteractionSource() }, indication = null) {}
                .padding(OdEspacos.e4),
            verticalArrangement = Arrangement.spacedBy(OdEspacos.e3),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (tela != TelaMenu.Principal) {
                    io.github.andrexagris.opendesign.OdBotaoIcone(OdIcones.Voltar, "Voltar às opções", { tela = TelaMenu.Principal })
                }
                Text(tela.titulo, style = OdTema.tipografia.uiTitulo, color = c.texto, modifier = Modifier.weight(1f))
                io.github.andrexagris.opendesign.OdBotaoIcone(OdIcones.Fechar, "Fechar", aoFechar)
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                when (tela) {
                    TelaMenu.Principal -> {
                        // Não fecha o menu: dá para voltar várias mudanças seguidas vendo o que cada toque desfaz.
                        ItemMenu("Desfazer", AtIcones.ArrowBackUp, detalhe = ultimaMudanca ?: "Nada para desfazer", habilitado = aoDesfazer != null) { aoDesfazer?.invoke() }
                        if (relogio != null) ItemMenu(if (relogio.value.correndo) "Pausar o relógio" else "Continuar o relógio", if (relogio.value.correndo) OdIcones.Pausar else OdIcones.Iniciar) {
                            val agora = System.currentTimeMillis()
                            relogio.value = if (relogio.value.correndo) relogio.value.pausar(agora) else relogio.value.retomar(agora)
                        }
                        ItemMenu("Mudar a vida de vários", AtIcones.Heart, navega = true) { tela = TelaMenu.VidaDeVarios }
                        ItemMenu("Perfis dos jogadores", AtIcones.Users, navega = true) { tela = TelaMenu.Perfis }
                        ItemMenu("Rolar dados", AtIcones.Dice5, navega = true) { tela = TelaMenu.Dados }
                        ItemMenu("Jogar uma moeda", AtIcones.Coin, navega = true) { tela = TelaMenu.Moeda }
                        ItemMenu("Sortear um jogador", AtIcones.ArrowsShuffle, navega = true) { tela = TelaMenu.QuemComeca }
                        ItemMenu("Utilitários", AtIcones.Tool) { utilitarios = true }
                        ItemMenu("Reiniciar partida", OdIcones.Restaurar) { confirmarReinicio = true }
                        ItemMenu("Nova partida", AtIcones.Plus, navega = true) { tela = TelaMenu.NovaPartida }
                        ItemMenu("Voltar ao início do app", OdIcones.Inicio, navega = true) { aoFechar(); nav.inicio() }
                    }
                    TelaMenu.Perfis -> Perfis(partida, mudar)
                    TelaMenu.Dados -> DadosMagic()
                    TelaMenu.Moeda -> MoedaMagic()
                    TelaMenu.QuemComeca -> QuemComeca(partida)
                    TelaMenu.VidaDeVarios -> VidaDeVarios(partida, mudar)
                    TelaMenu.NovaPartida -> NovaPartida(partida) { aoNovaPartida(it); aoFechar() }
                }
            }
        }
    }
    if (confirmarReinicio) OdDialogo(
        "Reiniciar a partida?", "A vida, os contadores e o dano voltam ao início; jogadores e formato continuam. O Desfazer deste menu traz a partida de volta.",
        "Reiniciar", { aoNovaPartida(partida.reiniciada()); confirmarReinicio = false; aoFechar() }, { confirmarReinicio = false },
        icone = OdIcones.Restaurar,
    )
    if (utilitarios) FolhaUtilitarios { utilitarios = false }
}

@Composable
private fun ItemMenu(texto: String, icone: ImageVector, navega: Boolean = false, detalhe: String? = null, habilitado: Boolean = true, aoClicar: () -> Unit) {
    val c = OdTema.cores
    Row(
        Modifier.fillMaxWidth().sizeIn(minHeight = OdMedidas.alvoToque).odClicavel(aoClicar, navega = navega, habilitado = habilitado).padding(horizontal = OdEspacos.e2),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3),
    ) {
        Icon(icone, null, Modifier.size(22.dp), tint = if (habilitado) c.texto2 else c.textoDesabilitado)
        Column(Modifier.weight(1f)) {
            Text(texto, style = OdTema.tipografia.uiMedio, color = if (habilitado) c.texto else c.textoDesabilitado)
            if (detalhe != null) Text(detalhe, style = OdTema.tipografia.uiPequeno, color = if (habilitado) c.texto2 else c.textoDesabilitado, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (navega) Icon(OdIcones.Seta, null, Modifier.size(18.dp), tint = c.texto2)
    }
}

@Composable
private fun Perfis(partida: PartidaMagic, mudar: Atualizar) {
    var aberto by remember { mutableStateOf<Int?>(null) }
    partida.jogadores.forEachIndexed { i, j ->
        val combinacao = io.github.andrexagris.assistentetabuleiro.logica.CoresDeck.combinacao(j.cores)
        ItemMenu("${j.nome}: ${combinacao.nome}", AtIcones.User) { aberto = if (aberto == i) null else i }
        if (aberto == i) Box(Modifier.padding(start = OdEspacos.e4)) { EditorPerfil(i, partida, mudar) }
    }
}

/** O mesmo dano ou ganho em vários jogadores de uma vez ("cada oponente perde 1"). Fica aberto para repetir. */
@Composable
private fun VidaDeVarios(partida: PartidaMagic, mudar: Atualizar) {
    var quem by remember { mutableStateOf(partida.noJogo().toSet()) }
    var quanto by remember { mutableIntStateOf(1) }
    AtAjuda("Toque em quem não é atingido para tirar da conta.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        partida.jogadores.forEachIndexed { i, j ->
            AtChip("${j.nome}: ${j.vida}".replace('-', '−'), i in quem, { quem = if (i in quem) quem - i else quem + i })
        }
    }
    AtLinhaContador("Quanto", quanto, { quanto = it }, min = 1, max = 999)
    Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        OdBotao("Tirar $quanto", { mudar { it.mudarVidas(quem, -quanto) } }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = AtIcones.Minus, habilitado = quem.isNotEmpty())
        OdBotao("Dar $quanto", { mudar { it.mudarVidas(quem, quanto) } }, Modifier.weight(1f), icone = AtIcones.Plus, habilitado = quem.isNotEmpty())
    }
}

private val DADOS_MAGIC = listOf(4, 6, 8, 10, 12, 20)

/** Rolar dados, com os mesmos dados desenhados e a mesma animação da ferramenta de dados. */
@Composable
private fun DadosMagic() {
    val quantos = remember { mutableStateListOf(0, 0, 0, 0, 0, 1) }
    var resultado by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    var rolagens by remember { mutableIntStateOf(0) }
    DADOS_MAGIC.forEachIndexed { k, faces ->
        AtLinhaContador("d$faces", quantos[k], { quantos[k] = it }, min = 0, max = 20, passoSegurar = 5)
    }
    OdBotao("Rolar", {
        resultado = DADOS_MAGIC.flatMapIndexed { k, f -> List(quantos[k]) { f to Random.nextInt(1, f + 1) } }
        rolagens++
    }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Dice5, habilitado = quantos.any { it > 0 })
    if (resultado.isNotEmpty()) {
        val tamanho = if (resultado.size <= 4) 64.dp else 48.dp
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            resultado.forEachIndexed { i, (f, v) -> DadoAnimado(f, v, rolagens, i, tamanho) }
        }
        Text(
            if (resultado.size > 1) "Soma: ${resultado.sumOf { it.second }}" else resultado[0].second.toString(),
            style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Cara ou coroa com a moeda girando, a mesma escolhida na ferramenta de moeda. */
@Composable
private fun MoedaMagic() {
    val tipo = remember { Armazem.estado("sorteio.moeda") { EstadoMoeda() } }.value.tipo
    var resultado by remember { mutableStateOf<Boolean?>(null) }
    var jogadas by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth().padding(vertical = OdEspacos.e3), contentAlignment = Alignment.Center) {
        MoedaGirando(resultado ?: true, jogadas, 0, 150.dp, tipo)
    }
    resultado?.let { Text(nomeLado(it), style = OdTema.tipografia.leituraDestaque, color = OdTema.cores.texto, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
    OdBotao("Jogar", { resultado = Random.nextBoolean(); jogadas++ }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Coin)
}

/**
 * Sorteia um jogador (quem começa ou qualquer outro sorteio). A cada sorteio o nome some e aparecem reticências por
 * menos de um segundo antes do resultado: se o mesmo jogador sair de novo, fica claro que houve outro sorteio.
 */
@Composable
private fun QuemComeca(partida: PartidaMagic) {
    var sorteado by remember { mutableStateOf<Int?>(null) }
    var sorteios by remember { mutableIntStateOf(0) }
    var pontos by remember { mutableIntStateOf(0) }
    LaunchedEffect(sorteios) {
        if (sorteios == 0) return@LaunchedEffect
        for (k in 1..PASSOS_RETICENCIAS) { pontos = (k - 1) % 3 + 1; delay(PASSO_RETICENCIAS_MS) }
        pontos = 0
    }
    OdBotao("Sortear", { sorteado = partida.noJogo().random(); sorteios++ }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.ArrowsShuffle)
    val s = sorteado ?: return
    val texto = if (pontos > 0) ".".repeat(pontos) else partida.jogadores[s].nome
    Text(
        texto, style = OdTema.tipografia.leituraDestaque, color = OdTema.cores.texto, textAlign = TextAlign.Center, maxLines = 1,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite; if (pontos > 0) contentDescription = "Sorteando" },
    )
}

/** Reticências do sorteio: ".", "..", "..." duas vezes, 130 ms cada (menos de 1 s no total). */
private const val PASSOS_RETICENCIAS = 6
private const val PASSO_RETICENCIAS_MS = 130L

@Composable
private fun NovaPartida(atual: PartidaMagic, aoComecar: (PartidaMagic) -> Unit) {
    var formato by remember { mutableStateOf(atual.formato) }
    var n by remember { mutableIntStateOf(atual.n) }
    var vida by remember { mutableIntStateOf(atual.vidaInicial ?: atual.formato.vidaInicial) }
    var extras by remember { mutableStateOf(atual.extras) }
    val lista by rememberJogadores()
    var usarLista by remember { mutableStateOf(false) }
    // Trocar de grupo (ou editar a lista) com a chave ligada acerta também o número de jogadores.
    LaunchedEffect(usarLista, lista.jogadores.size) { if (usarLista) n = lista.jogadores.size.coerceIn(PartidaMagic.MIN_JOGADORES, PartidaMagic.MAX_JOGADORES) }
    Text("Formato", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
    OdSegmentado(listOf(FormatoMagic.Sessenta to "60 cartas (20)", FormatoMagic.Commander to "Commander (40)"), formato, { formato = it; vida = it.vidaInicial }, Modifier.fillMaxWidth())
    AtLinhaContador("Vida inicial", vida, { vida = it }, min = 1, max = 999, passoSegurar = 5)
    Text("Jogadores", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
    OdSegmentado((PartidaMagic.MIN_JOGADORES..PartidaMagic.MAX_JOGADORES).map { it to it.toString() }, n, { n = it }, Modifier.fillMaxWidth())
    if (formato == FormatoMagic.Sessenta) AtAjuda("Em 60 cartas, dano e taxa de comandante ficam escondidos.")
    if (lista.jogadores.isNotEmpty()) {
        OdLinhaInterruptor("Usar os nomes da lista", usarLista, { usarLista = it }, "Senta ${lista.jogadores.take(PartidaMagic.MAX_JOGADORES).joinToString(", ") { it.nome }}, nesta ordem.")
        if (usarLista) SeletorGrupo()
    }
    Text("Usar na partida", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        AtChip("Tempo de turno", extras.tempoTurno, { extras = extras.copy(tempoTurno = !extras.tempoTurno) })
        AtChip("Tempo de partida", extras.tempoPartida, { extras = extras.copy(tempoPartida = !extras.tempoPartida) })
        AtChip("Monarca", extras.monarca, { extras = extras.copy(monarca = !extras.monarca) })
        AtChip("Iniciativa", extras.iniciativa, { extras = extras.copy(iniciativa = !extras.iniciativa) })
    }
    if (extras.tempoTurno) AtAjuda("Toque no tempo do turno, junto ao botão central, para começar o turno seguinte.")
    Text("Marcadores", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        ContadorMagic.ativos.forEach { m -> AtChip(m.nome, m in extras.marcadores, { extras = extras.copy(marcadores = if (m in extras.marcadores) extras.marcadores - m else extras.marcadores + m) }) }
    }
    val nomes = if (usarLista) lista.jogadores.map { it.nome } else emptyList()
    OdBotao("Começar", { aoComecar(PartidaMagic.nova(formato, n, atual, extras, nomes, vida.takeIf { it != formato.vidaInicial })) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, navega = true)
}
