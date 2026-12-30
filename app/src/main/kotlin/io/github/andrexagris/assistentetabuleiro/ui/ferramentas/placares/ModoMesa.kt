package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.ApostaTruco
import io.github.andrexagris.assistentetabuleiro.logica.PlacarRodadas
import io.github.andrexagris.assistentetabuleiro.logica.PlacarTruco
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TravarRetrato
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.assistentetabuleiro.ui.kit.SemBarrasDoSistema
import io.github.andrexagris.assistentetabuleiro.ui.kit.corJogador
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.odClicavel

/** Botão da barra que abre o modo mesa do placar. */
@Composable
fun AcaoModoMesa(id: String) {
    val nav = LocalNavegacao.current
    val pronto = when (id) {
        "placar.rodadas" -> remember { Armazem.estado(id) { EstadoRodadas() } }.value.let { !it.configurando && it.placar.n > 0 }
        "placar.contadores" -> remember { Armazem.estado(id) { EstadoContadores() } }.value.contadores.isNotEmpty()
        else -> true
    }
    OdBotaoIcone(AtIcones.ArrowsDownUp, "Modo mesa", { nav.mesa(id) }, habilitado = pronto, navega = true)
}

@Composable
fun TelaModoMesa(id: String) {
    SemBarrasDoSistema()
    TravarRetrato(true)
    when (id) {
        "placar.truco" -> MesaTruco()
        "placar.rodadas" -> MesaRodadas()
        "placar.contadores" -> MesaContadores()
    }
}

/** As duas metades (a de cima de cabeça para baixo, para quem está do outro lado) e a faixa do meio, com os botões. */
@Composable
private fun DuasMetades(botoes: @Composable RowScope.() -> Unit, metade: @Composable (Int) -> Unit) {
    val nav = LocalNavegacao.current
    Column(Modifier.fillMaxSize().background(OdTema.cores.fundo).safeDrawingPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth().rotate(180f).padding(OdEspacos.e2)) { metade(1) }
        Row(Modifier.fillMaxWidth().padding(horizontal = OdEspacos.e2), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            OdBotaoIcone(OdIcones.Voltar, "Sair do modo mesa", nav.voltar, navega = true)
            botoes()
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(OdEspacos.e2)) { metade(0) }
    }
}

/** Número que ocupa o que der da altura e da largura que tem. */
@Composable
private fun NumeroGrande(texto: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val t = with(LocalDensity.current) { minOf(maxHeight * 0.8f, maxWidth / (0.62f * maxOf(2, texto.length)), 200.dp).toSp() }
        Text(texto, style = OdTema.tipografia.leituraDestaque.copy(fontSize = t, lineHeight = t, fontWeight = FontWeight.SemiBold), color = OdTema.cores.texto, maxLines = 1, softWrap = false)
    }
}

// ---------------------------------------------------------------- Truco

@Composable
private fun MesaTruco() {
    var p by remember { Armazem.estado("placar.truco") { PlacarTruco() } }
    DuasMetades(botoes = {
        OdBotaoIcone(AtIcones.ArrowBackUp, "Desfazer", { p = p.desfazer() }, habilitado = p.anteriores.isNotEmpty())
        if (p.campeao != null) OdBotao("Nova melhor de 3", { p = p.novaDisputa() }, tipo = OdTipoBotao.Primario, icone = OdIcones.Restaurar)
    }) { d -> MetadeTruco(p, d) { a -> p = p.marcar(d, a) } }
}

@Composable
private fun MetadeTruco(p: PlacarTruco, d: Int, aoMarcar: (ApostaTruco) -> Unit) {
    val c = OdTema.cores
    val livre = p.campeao == null
    Column(
        Modifier.fillMaxSize().background(if (p.campeao == d) c.primaria.fundo else c.superficie, RoundedCornerShape(OdRaios.painel)).padding(OdEspacos.e3),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e1),
    ) {
        Text(p.nomes[d], style = OdTema.tipografia.uiTitulo, color = c.texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
        // Tocar no número marca a mão simples, como no placar comum.
        NumeroGrande(
            p.pontos[d].toString(),
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(OdRaios.controle))
                .odClicavel({ aoMarcar(ApostaTruco.Normal) }, habilitado = livre, rotulo = "Mais ${p.variante.pontos(ApostaTruco.Normal)} para ${p.nomes[d]}")
                .semantics { contentDescription = "${p.nomes[d]}: ${p.pontos[d]}" },
        )
        Text(
            when {
                p.campeao == d -> "Venceu a melhor de 3"
                p.maoEspecial() != null -> p.maoEspecial()!!
                else -> "${p.nomes[1 - d]}: ${p.pontos[1 - d]}. Partidas: ${p.partidas[d]} a ${p.partidas[1 - d]}. Dá as cartas: ${p.lugares[p.quemDa]}."
            },
            style = OdTema.tipografia.uiPequeno, color = c.texto2, textAlign = TextAlign.Center,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            ApostaTruco.entries.forEach { a ->
                val vale = p.variante.pontos(a)
                OdBotao(
                    "+$vale", { aoMarcar(a) }, Modifier.weight(1f).semantics { contentDescription = "Mais $vale para ${p.nomes[d]}" + if (a == ApostaTruco.Normal) "" else " (${a.nome.lowercase()})" },
                    tipo = if (a == ApostaTruco.Normal) OdTipoBotao.Primario else OdTipoBotao.Secundario, habilitado = livre,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Placar por rodadas

@Composable
private fun MesaRodadas() {
    var estado by remember { Armazem.estado("placar.rodadas") { EstadoRodadas() } }
    val p = estado.placar
    var lancando by remember { mutableStateOf(false) }
    val vidas = p.vidas != null
    DuasMetades(botoes = {
        OdBotaoIcone(AtIcones.ArrowBackUp, "Desfazer", { estado = estado.copy(placar = p.desfazer()) }, habilitado = p.anteriores.isNotEmpty())
        // Acabou: o próximo passo é outra partida (o Desfazer do lado traz esta de volta).
        if (p.vencedores() != null) OdBotao("Nova partida", { estado = estado.copy(placar = p.novaPartida()) }, tipo = OdTipoBotao.Primario, icone = OdIcones.Restaurar)
        else OdBotao(if (vidas) "Lançar vidas perdidas" else "Lançar rodada", { lancando = true }, tipo = OdTipoBotao.Primario, icone = AtIcones.Plus)
    }) { MetadeRodadas(p) }
    if (lancando) {
        val valores = remember { mutableStateListOf<Int?>().apply { repeat(p.n) { add(null) } } }
        val fora = p.eliminados()
        AtDialogo("Rodada ${p.rodadas.size + 1}", if (vidas) "Vidas perdidas por cada um." else "Campo vazio conta como 0.", "Lançar", {
            if (valores.any { it != null }) estado = estado.copy(placar = p.lancar(valores.map { it ?: 0 }))
            lancando = false
        }, { lancando = false }) {
            p.participantes.forEachIndexed { j, n -> if (j !in fora) AtCampoNumero(valores[j], { valores[j] = it }, n, Modifier.fillMaxWidth().padding(bottom = OdEspacos.e1), negativo = true) }
        }
    }
}

@Composable
private fun MetadeRodadas(p: PlacarRodadas) {
    val c = OdTema.cores
    val totais = p.vidasRestantes() ?: p.totais()
    val lideres = p.lideres()
    val fora = p.eliminados()
    val vencedores = p.vencedores()
    Column(Modifier.fillMaxSize().background(c.superficie, RoundedCornerShape(OdRaios.painel)).padding(OdEspacos.e3), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
        Text(
            if (vencedores != null) vencedores.joinToString(" e ") { p.participantes[it] } + if (vencedores.size > 1) " empataram" else " venceu"
            else "${p.rodadas.size} rodada${if (p.rodadas.size == 1) "" else "s"}" + (p.meta?.takeIf { p.vidas == null }?.let { ", até $it pontos" } ?: ""),
            style = OdTema.tipografia.uiMedio, color = if (vencedores != null) c.primaria.texto else c.texto2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        // Uma linha por jogador, dividindo a altura; com muitos, a metade rola.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val altura = (maxHeight / maxOf(1, p.n)).coerceIn(36.dp, 96.dp)
            val t = with(LocalDensity.current) { (altura * 0.62f).toSp() }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) {
                p.participantes.forEachIndexed { j, n ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                        val cor = when (j) { in fora -> c.textoDesabilitado; in lideres -> c.primaria.texto; else -> c.texto }
                        Text(n, style = OdTema.tipografia.uiTitulo, color = cor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(
                            totais[j].toString().replace('-', '−'), color = cor, maxLines = 1,
                            style = OdTema.tipografia.leituraDestaque.copy(fontSize = t, lineHeight = t * 1.1f, fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Contadores

/**
 * O que cada metade mostra: com dois jogadores, cada um fica com os seus contadores e os da mesa; com mais (ou só com
 * contadores da mesa), as duas mostram todos.
 */
fun contadoresDaMetade(contadores: List<ContadorLivre>, ordem: List<Long>, lado: Int): List<ContadorLivre> {
    val donos = ordem.filter { id -> contadores.any { it.jogador == id } }
    val outros = contadores.any { it.jogador != null && it.jogador !in ordem }
    val todos = contadores.filter { it.jogador == null } + donos.flatMap { id -> contadores.filter { it.jogador == id } }
    return if (donos.size == 2 && !outros) todos.filter { it.jogador == null || it.jogador == donos[lado] } else todos + contadores.filter { it !in todos }
}

@Composable
private fun MesaContadores() {
    var estado by remember { Armazem.estado("placar.contadores") { EstadoContadores() } }
    val lista by rememberJogadores()
    val c = OdTema.cores
    DuasMetades(botoes = { AtAjuda("Toque muda 1, segurar muda 10.") }) { lado ->
        val meus = contadoresDaMetade(estado.contadores, lista.jogadores.map { it.id }, lado)
        Column(
            Modifier.fillMaxSize().background(c.superficie, RoundedCornerShape(OdRaios.painel)).verticalScroll(rememberScrollState()).padding(OdEspacos.e3),
            verticalArrangement = Arrangement.spacedBy(OdEspacos.e1, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            meus.forEach { k ->
                val dono = lista.jogadores.firstOrNull { it.id == k.jogador }
                AtLinhaContador(
                    if (dono == null) k.nome else "${dono.nome}: ${k.nome}", k.valor,
                    { v -> estado = estado.copy(contadores = estado.contadores.map { if (it.id == k.id) it.copy(valor = it.limitar(v)) else it }) },
                    Modifier.widthIn(max = 520.dp), min = k.min, max = k.max, icone = iconesContador.getOrNull(k.icone)?.second, corIcone = corJogador(k.cor),
                )
            }
        }
    }
}
