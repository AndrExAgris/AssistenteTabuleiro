package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa

import androidx.compose.ui.draw.rotate
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.GiroRoleta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.JanelaRoleta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.itensDosJogadores
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.rememberEstadoRoleta
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import io.github.andrexagris.assistentetabuleiro.ui.telas.LocalToasts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.Turnos
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtVazio
import io.github.andrexagris.assistentetabuleiro.ui.kit.FolhaJogadores
import io.github.andrexagris.assistentetabuleiro.ui.kit.corJogador
import io.github.andrexagris.assistentetabuleiro.ui.kit.textoSobre
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Serializable
data class EstadoTurnos(
    val turnos: Turnos = Turnos(),
    /** Os jogadores (ids da lista da partida) na ordem em que estavam quando a contagem começou. */
    val ids: List<Long> = emptyList(),
    val soRodada: Boolean = false,
    /** Integra com a ampulheta: o tempo reinicia a cada troca de vez. */
    val comAmpulheta: Boolean = false,
    val segundosAmpulheta: Int = 60,
    /** Hora em que a vez atual começou (para a ampulheta). */
    val vezDesde: Long = 0,
    /** Quando começou a vez de antes: desfazer uma passada sem querer devolve o tempo como estava. */
    val vezAnterior: Long = 0,
    /** Com o celular no meio da mesa: cada nome virado para o lado de quem está sentado ali. */
    val nomesVirados: Boolean = false,
) {
    fun comVez(t: Turnos, agora: Long) = copy(turnos = t, vezDesde = agora, vezAnterior = vezDesde)
    fun desfazer() = copy(turnos = turnos.desfazer(), vezDesde = if (vezAnterior > 0) vezAnterior else vezDesde, vezAnterior = 0)
}

@Composable
fun TelaTurnos(padding: PaddingValues) {
    val contexto = LocalContext.current
    val lista by rememberJogadores()
    var e by remember { Armazem.estado("mesa.turnos") { EstadoTurnos() } }
    val toasts = LocalToasts.current
    var opcoes by remember { mutableStateOf(false) }
    var editandoLista by remember { mutableStateOf(false) }
    var sorteando by rememberSaveable { mutableStateOf(false) }
    var giro by remember { mutableStateOf<GiroRoleta?>(null) }
    // Cada jogador com o lugar (índice) que tinha quando a contagem começou: tirar alguém da lista não muda a vez dos outros.
    val jogadores = e.ids.mapIndexedNotNull { k, id -> lista.jogadores.firstOrNull { it.id == id }?.let { k to it } }
    val saidos = e.ids.indices.toSet() - jogadores.map { it.first }.toSet()
    if (!e.soRodada && jogadores.size >= 2 && !e.turnos.pulados.containsAll(saidos)) {
        LaunchedEffect(saidos) { e = e.copy(turnos = e.turnos.semLugares(saidos)) }
    }
    val listaMudou = lista.jogadores.map { it.id } != e.ids
    // Com a mesma lista, recomeçar entra no Desfazer; com outra, os lugares mudaram e a contagem é nova.
    fun comecar(quem: Int = 0) {
        val base = if (listaMudou || e.turnos.n != lista.jogadores.size) Turnos(n = lista.jogadores.size, vez = quem, primeiro = quem) else e.turnos.recomecar(quem)
        e = e.copy(turnos = base, ids = lista.jogadores.map { it.id }, vezDesde = System.currentTimeMillis(), vezAnterior = 0)
    }
    fun passar() {
        e = e.comVez(if (e.soRodada) e.turnos.proximaRodada() else e.turnos.proximo(), System.currentTimeMillis())
    }

    // Ampulheta integrada: só conta enquanto ligada.
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Reabrir com a vez já estourada há tempo não toca o aviso atrasado.
    var avisou by remember(e.vezDesde) { mutableStateOf(System.currentTimeMillis() - e.vezDesde > e.segundosAmpulheta * 1000L + 10_000L) }
    if (e.comAmpulheta) LaunchedEffect(e.vezDesde) {
        while (true) {
            agora = System.currentTimeMillis()
            if (!avisou && agora - e.vezDesde >= e.segundosAmpulheta * 1000L) { avisou = true; Aviso.fimDoTempo(contexto) }
            if (avisou) break
            delay(100)
        }
    }

    Column(Modifier.fillMaxSize().padding(padding)) {
        if (!e.soRodada && jogadores.size < 2) {
            Column(Modifier.padding(OdEspacos.e4)) {
                AtVazio(
                    AtIcones.Users, "Faltam jogadores",
                    "O contador usa a lista de jogadores da partida, na ordem em que estão sentados. Cadastre pelo menos dois.",
                    if (lista.jogadores.size >= 2) "Começar com a lista" else "Editar a lista",
                ) { if (lista.jogadores.size >= 2) comecar() else editandoLista = true }
                OdBotao("Usar só o contador de rodadas", { e = e.copy(soRodada = true) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Terciario)
            }
        } else {
            // Área de toque: qualquer lugar passa a vez.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth()
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Passar a vez") { passar() },
            ) {
                if (e.soRodada) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Rodada", style = OdTema.tipografia.uiTitulo, color = OdTema.cores.texto2)
                        Text(e.turnos.rodada.toString(), style = OdTema.tipografia.leituraDestaque.copy(fontSize = OdTema.tipografia.leituraDestaque.fontSize * 3), color = OdTema.cores.texto)
                        AtAjuda("Toque em qualquer lugar para a próxima rodada.")
                    }
                } else {
                    // Deitado, a roda abre para os lados: num círculo pequeno os nomes cobririam o texto do meio.
                    val raioY = minOf(maxWidth, maxHeight) / 2 - 52.dp
                    val raioX = minOf(maxWidth / 2 - 52.dp, raioY * 2)
                    jogadores.forEachIndexed { posicao, (i, j) ->
                        val ang = -PI / 2 + 2 * PI * posicao / jogadores.size
                        val x = maxWidth / 2 + raioX * cos(ang).toFloat() - 44.dp
                        val y = maxHeight / 2 + raioY * sin(ang).toFloat() - 44.dp
                        val daVez = i == e.turnos.vez
                        val pulado = i in e.turnos.pulados
                        val cor = corJogador(j.cor)
                        Box(
                            Modifier.offset(x, y).size(88.dp)
                                .background(if (daVez) cor else OdTema.cores.superficie, CircleShape)
                                .border(if (daVez) 4.dp else 2.dp, if (pulado) OdTema.cores.borda else cor, CircleShape)
                                .semantics { contentDescription = j.nome + (if (daVez) ", é a vez" else "") + (if (pulado) ", fora" else "") },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                j.nome, style = if (j.nome.split(' ').any { it.length > 7 }) OdTema.tipografia.uiPequeno else OdTema.tipografia.uiMedio, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                color = when { pulado -> OdTema.cores.textoDesabilitado; daVez -> textoSobre(cor); else -> OdTema.cores.texto },
                                modifier = Modifier.padding(OdEspacos.e1).then(if (e.nomesVirados) Modifier.rotate(Math.toDegrees(ang).toFloat() - 90f) else Modifier),
                            )
                        }
                    }
                    Column(Modifier.align(Alignment.Center).width(160.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Rodada ${e.turnos.rodada}", style = OdTema.tipografia.uiTitulo, color = OdTema.cores.texto)
                        jogadores.firstOrNull { it.first == e.turnos.vez }?.second?.let { Text("Vez de ${it.nome}", style = OdTema.tipografia.ui, color = OdTema.cores.texto2, textAlign = TextAlign.Center) }
                        Text(if (e.turnos.sentido > 0) "Sentido horário" else "Sentido anti-horário", style = OdTema.tipografia.uiPequeno, color = OdTema.cores.texto2)
                    }
                }
                if (e.comAmpulheta) {
                    val resta = e.segundosAmpulheta * 1000L - (agora - e.vezDesde)
                    Text(
                        if (resta <= 0) "Tempo esgotado" else formatarTempo(resta),
                        style = if (resta <= 0) OdTema.tipografia.leitura else OdTema.tipografia.leituraDestaque,
                        color = when { resta <= 0 -> OdTema.cores.erro.texto; resta <= 10_000 -> OdTema.cores.aviso.texto; else -> OdTema.cores.texto },
                        modifier = Modifier.align(Alignment.TopEnd).padding(OdEspacos.e4),
                    )
                }
            }
            FlowRow(Modifier.padding(OdEspacos.e3), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                OdBotao("Desfazer", { e = e.desfazer() }, icone = AtIcones.ArrowBackUp, habilitado = e.turnos.anteriores.isNotEmpty())
                if (!e.soRodada) OdBotao("Inverter", { e = e.copy(turnos = e.turnos.inverter(), vezAnterior = 0) }, icone = AtIcones.ArrowsExchange)
                OdBotao("Opções", { opcoes = true }, icone = OdIcones.Configuracoes)
            }
            if (listaMudou && !e.soRodada) AtAjuda("A lista de jogadores mudou. Em Opções, toque em Recomeçar para usar a nova.", Modifier.padding(horizontal = OdEspacos.e3, vertical = OdEspacos.e2))
        }
    }
    if (opcoes) AtDialogo("Opções do contador", null, "Pronto", { opcoes = false }, { opcoes = false }, cancelar = null) {
        Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdSegmentado(listOf(false to "Jogadores em círculo", true to "Só rodada"), e.soRodada, { e = e.copy(soRodada = it) }, Modifier.fillMaxWidth())
            if (!e.soRodada && jogadores.isNotEmpty()) {
                Text("Pular (eliminar)", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                    jogadores.forEach { (i, j) -> AtChip(j.nome, i in e.turnos.pulados, { e = e.copy(turnos = e.turnos.alternarPulo(i), vezAnterior = 0) }) }
                }
            }
            if (!e.soRodada) Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Nomes virados para cada um", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                    AtAjuda("Para o celular deitado no meio da mesa.")
                }
                OdInterruptor(e.nomesVirados, { e = e.copy(nomesVirados = it) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Ampulheta a cada vez", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                    AtAjuda("Reinicia a cada troca de vez e avisa no fim.")
                }
                OdInterruptor(e.comAmpulheta, { e = e.copy(comAmpulheta = it, vezDesde = System.currentTimeMillis()) })
            }
            if (e.comAmpulheta) FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                listOf(30, 60, 120, 180).forEach { s -> AtChip(if (s < 60) "$s s" else "${s / 60} min", e.segundosAmpulheta == s, { e = e.copy(segundosAmpulheta = s) }) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                if (!e.soRodada) OdBotao("Sortear quem começa", { opcoes = false; giro = null; sorteando = true }, icone = AtIcones.ArrowsShuffle, habilitado = lista.jogadores.size >= 2)
                OdBotao("Jogadores", { editandoLista = true }, icone = AtIcones.Users)
                OdBotao("Recomeçar", { comecar(); opcoes = false }, icone = OdIcones.Restaurar, habilitado = lista.jogadores.size >= 2 || e.soRodada)
            }
        }
    }
    if (editandoLista) FolhaJogadores { editandoLista = false }
    if (sorteando && lista.jogadores.size >= 2) {
        val ajustes by rememberEstadoRoleta()
        JanelaRoleta(
            itensDosJogadores(lista.jogadores), giro, ajustes.som, ajustes.balancar, aoSortear = { giro = it }, aoFechar = { sorteando = false },
            aoComecar = { quem -> comecar(quem); sorteando = false; toasts?.mostrar("${lista.jogadores[quem].nome} começa.") },
        )
    }
}

