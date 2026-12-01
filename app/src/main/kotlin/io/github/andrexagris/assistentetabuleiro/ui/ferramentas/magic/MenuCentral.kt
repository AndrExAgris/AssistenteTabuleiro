package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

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
import androidx.compose.ui.semantics.Role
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
    QuemComeca("Sortear quem começa"), NovaPartida("Nova partida"),
}

/** Opções do botão central, por cima da mesa (sem girar: quem tocou lê). */
@Composable
fun MenuCentral(partida: PartidaMagic, mudar: Atualizar, aoFechar: () -> Unit, aoNovaPartida: (PartidaMagic) -> Unit) {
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
                        ItemMenu("Perfis dos jogadores", AtIcones.Users) { tela = TelaMenu.Perfis }
                        ItemMenu("Rolar dados", AtIcones.Dice5) { tela = TelaMenu.Dados }
                        ItemMenu("Jogar uma moeda", AtIcones.Coin) { tela = TelaMenu.Moeda }
                        ItemMenu("Sortear quem começa", AtIcones.ArrowsShuffle) { tela = TelaMenu.QuemComeca }
                        ItemMenu("Utilitários", AtIcones.Tool) { utilitarios = true }
                        ItemMenu("Reiniciar partida", OdIcones.Restaurar) { confirmarReinicio = true }
                        ItemMenu("Nova partida", AtIcones.Plus) { tela = TelaMenu.NovaPartida }
                        ItemMenu("Voltar ao início do app", OdIcones.Inicio) { aoFechar(); nav.inicio() }
                    }
                    TelaMenu.Perfis -> Perfis(partida, mudar)
                    TelaMenu.Dados -> DadosMagic()
                    TelaMenu.Moeda -> MoedaMagic()
                    TelaMenu.QuemComeca -> QuemComeca(partida)
                    TelaMenu.NovaPartida -> NovaPartida(partida) { aoNovaPartida(it); aoFechar() }
                }
            }
        }
    }
    if (confirmarReinicio) OdDialogo(
        "Reiniciar a partida?", "A vida, os contadores e o dano voltam ao início. Os jogadores e o formato continuam.",
        "Reiniciar", { mudar { it.reiniciada() }; confirmarReinicio = false; aoFechar() }, { confirmarReinicio = false },
        icone = OdIcones.Restaurar,
    )
    if (utilitarios) FolhaUtilitarios { utilitarios = false }
}

@Composable
private fun ItemMenu(texto: String, icone: ImageVector, aoClicar: () -> Unit) {
    val c = OdTema.cores
    Row(
        Modifier.fillMaxWidth().sizeIn(minHeight = OdMedidas.alvoToque).clickable(role = Role.Button, onClick = aoClicar).padding(horizontal = OdEspacos.e2),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3),
    ) {
        Icon(icone, null, Modifier.size(22.dp), tint = c.texto2)
        Text(texto, style = OdTema.tipografia.uiMedio, color = c.texto, modifier = Modifier.weight(1f))
        Icon(OdIcones.Seta, null, Modifier.size(18.dp), tint = c.texto2)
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

@Composable
private fun QuemComeca(partida: PartidaMagic) {
    var sorteado by remember { mutableStateOf<Int?>(null) }
    OdBotao("Sortear", { sorteado = Random.nextInt(partida.n) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.ArrowsShuffle)
    sorteado?.let {
        Text(partida.jogadores[it].nome, style = OdTema.tipografia.leituraDestaque, color = OdTema.cores.texto, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        AtAjuda("Começa a partida.", Modifier.fillMaxWidth())
    }
}

@Composable
private fun NovaPartida(atual: PartidaMagic, aoComecar: (PartidaMagic) -> Unit) {
    var formato by remember { mutableStateOf(atual.formato) }
    var n by remember { mutableStateOf(atual.n) }
    Text("Formato", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
    OdSegmentado(listOf(FormatoMagic.Sessenta to "60 cartas (20)", FormatoMagic.Commander to "Commander (40)"), formato, { formato = it }, Modifier.fillMaxWidth())
    Text("Jogadores", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
    OdSegmentado((PartidaMagic.MIN_JOGADORES..PartidaMagic.MAX_JOGADORES).map { it to it.toString() }, n, { n = it }, Modifier.fillMaxWidth())
    if (formato == FormatoMagic.Sessenta) AtAjuda("Em 60 cartas, dano e taxa de comandante ficam escondidos.")
    OdBotao("Começar", { aoComecar(PartidaMagic.nova(formato, n, atual)) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario)
}
