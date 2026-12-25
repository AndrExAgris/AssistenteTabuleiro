package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa

import io.github.andrexagris.assistentetabuleiro.ui.kit.SeletorGrupo
import androidx.compose.foundation.layout.BoxWithConstraints
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.assistentetabuleiro.ui.kit.SemBarrasDoSistema
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdTema
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

/**
 * Relógio de xadrez salvo. [vez] é quem está com o relógio correndo (0 = metade de baixo, 1 = de cima).
 * Correndo: [desde] é a hora em que a vez começou; [restante] guarda o tempo de cada um no início da vez.
 */
@Serializable
data class EstadoXadrez(
    val inicialMs: Long = 5 * 60_000L,
    val acrescimoMs: Long = 0,
    val restante: List<Long> = listOf(5 * 60_000L, 5 * 60_000L),
    val vez: Int? = null,
    val desde: Long = 0,
    val pausado: Boolean = false,
    val jogadas: List<Int> = listOf(0, 0),
    /** Jogador da lista da partida em cada metade (id), ou null para não mostrar nome. */
    val jogadores: List<Long?> = listOf(null, null),
) {
    fun tempo(j: Int, agora: Long) = if (vez == j && !pausado) maxOf(0, restante[j] - (agora - desde)) else restante[j]
    fun esgotou(agora: Long) = (0..1).firstOrNull { tempo(it, agora) <= 0 }

    /** O jogador [j] tocou na própria metade: encerra a vez dele (com acréscimo) e liga o relógio do outro. */
    fun tocar(j: Int, agora: Long): EstadoXadrez {
        if (esgotou(agora) != null || pausado) return this
        if (vez == null) return copy(vez = 1 - j, desde = agora) // primeiro toque: liga o relógio do outro
        if (vez != j) return this
        val novo = restante.mapIndexed { k, v -> if (k == j) tempo(j, agora) + acrescimoMs else v }
        return copy(restante = novo, vez = 1 - j, desde = agora, jogadas = jogadas.mapIndexed { k, v -> if (k == j) v + 1 else v })
    }

    fun pausar(agora: Long) = if (vez == null || pausado) this else copy(restante = restante.mapIndexed { k, _ -> tempo(k, agora) }, pausado = true)
    fun retomar(agora: Long) = copy(pausado = false, desde = agora)
    fun reiniciar() = EstadoXadrez(inicialMs, acrescimoMs, listOf(inicialMs, inicialMs), jogadores = jogadores)
}

@Composable
fun TelaXadrez() {
    SemBarrasDoSistema()
    TravarRetrato(true)
    val contexto = LocalContext.current
    val nav = LocalNavegacao.current
    var e by remember { Armazem.estado("mesa.xadrez") { EstadoXadrez() } }
    val lista by rememberJogadores()
    fun nome(j: Int) = e.jogadores.getOrNull(j)?.let { id -> lista.jogadores.firstOrNull { it.id == id }?.nome }
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var config by remember { mutableStateOf(false) }
    // Reabrir com o tempo já esgotado não toca o aviso de novo.
    var avisou by remember { mutableStateOf(e.esgotou(System.currentTimeMillis()) != null) }
    var confirmarReinicio by remember { mutableStateOf(false) }
    // Sair da tela ou do app (uma ligação, por exemplo) pausa: ninguém perde tempo com o relógio fora de vista.
    AoSairDaTela { e = e.pausar(System.currentTimeMillis()) }
    val correndo = e.vez != null && !e.pausado && e.esgotou(agora) == null
    LaunchedEffect(e.vez, e.pausado, e.desde) {
        agora = System.currentTimeMillis()
        while (e.vez != null && !e.pausado) {
            agora = System.currentTimeMillis()
            if (e.esgotou(agora) != null) {
                if (!avisou) { avisou = true; Aviso.fimDoTempo(contexto) }
                break
            }
            delay(100)
        }
    }
    val esgotado = e.esgotou(agora)
    Column(Modifier.fillMaxSize().background(OdTema.cores.fundo).safeDrawingPadding()) {
        Metade(1, nome(1), e, agora, esgotado, Modifier.weight(1f).rotate(180f)) { e = e.tocar(1, System.currentTimeMillis()) }
        Row(Modifier.fillMaxWidth().padding(horizontal = OdEspacos.e2), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            OdBotaoIcone(OdIcones.Voltar, "Sair do relógio", nav.voltar, navega = true)
            if (correndo) OdBotaoIcone(OdIcones.Pausar, "Pausar", { e = e.pausar(System.currentTimeMillis()) })
            else if (e.pausado) OdBotaoIcone(OdIcones.Iniciar, "Retomar", { e = e.retomar(System.currentTimeMillis()) })
            OdBotaoIcone(OdIcones.Restaurar, "Reiniciar", {
                if (e.vez == null) return@OdBotaoIcone
                if (correndo) e = e.pausar(System.currentTimeMillis())
                if (esgotado != null) { e = e.reiniciar(); avisou = false } else confirmarReinicio = true
            }, habilitado = e.vez != null)
            OdBotaoIcone(OdIcones.Configuracoes, "Tempo, acréscimo e nomes", { if (correndo) e = e.pausar(System.currentTimeMillis()); config = true })
        }
        Metade(0, nome(0), e, agora, esgotado, Modifier.weight(1f)) { e = e.tocar(0, System.currentTimeMillis()) }
    }
    if (confirmarReinicio) OdDialogo(
        "Reiniciar o relógio?", "Os tempos dos dois jogadores e a contagem de jogadas voltam ao começo.", "Reiniciar",
        { e = e.reiniciar(); avisou = false; confirmarReinicio = false }, { confirmarReinicio = false }, icone = OdIcones.Restaurar,
    )
    if (config) {
        var min by remember { mutableStateOf<Int?>((e.inicialMs / 60_000).toInt()) }
        var seg by remember { mutableStateOf<Int?>(((e.inicialMs % 60_000) / 1000).toInt()) }
        var acr by remember { mutableStateOf<Int?>((e.acrescimoMs / 1000).toInt()) }
        val escolhidos = remember { mutableStateListOf<Long?>().apply { addAll(e.jogadores) } }
        AtDialogo("Tempo de cada jogador", "Mudar o tempo reinicia o relógio; trocar só os nomes, não.", "Salvar", {
            val ini = ((min ?: 0) * 60_000L + (seg ?: 0) * 1000L).coerceAtLeast(1000L)
            val acrescimo = (acr ?: 0) * 1000L
            if (ini == e.inicialMs && acrescimo == e.acrescimoMs) e = e.copy(jogadores = escolhidos.toList())
            else { e = EstadoXadrez(ini, acrescimo, listOf(ini, ini), jogadores = escolhidos.toList()); avisou = false }
            config = false
        }, { config = false }) {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    AtCampoNumero(min, { min = it }, "Minutos", Modifier.weight(1f))
                    AtCampoNumero(seg, { seg = it }, "Segundos", Modifier.weight(1f))
                }
                AtCampoNumero(acr, { acr = it }, "Acréscimo por jogada (segundos)", Modifier.fillMaxWidth().padding(top = OdEspacos.e2))
                AtAjuda("Use 0 para jogar sem acréscimo.")
                // Trocou de grupo: quem não está nele sai da metade.
                SeletorGrupo { g -> escolhidos.indices.forEach { k -> if (g.jogadores.none { it.id == escolhidos[k] }) escolhidos[k] = null } }
                if (lista.jogadores.isNotEmpty()) listOf(0 to "Nome embaixo", 1 to "Nome em cima").forEach { (j, rotulo) ->
                    Text(rotulo, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.padding(top = OdEspacos.e2))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                        AtChip("Sem nome", lista.jogadores.none { it.id == escolhidos[j] }, { escolhidos[j] = null })
                        lista.jogadores.forEach { lj -> AtChip(lj.nome, escolhidos[j] == lj.id, { escolhidos[j] = lj.id }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metade(j: Int, nome: String?, e: EstadoXadrez, agora: Long, esgotado: Int?, modifier: Modifier, aoTocar: () -> Unit) {
    val c = OdTema.cores
    val daVez = e.vez == j
    val tocar by rememberUpdatedState(aoTocar)
    val perdeu = esgotado == j
    val fundo = when { perdeu -> c.erro.cor; daVez && !e.pausado -> c.primaria.cor; else -> c.superficie }
    val texto = when { perdeu -> c.erro.sobre; daVez && !e.pausado -> c.primaria.sobre; else -> c.texto }
    BoxWithConstraints(
        modifier.fillMaxWidth().padding(OdEspacos.e2).background(fundo, androidx.compose.foundation.shape.RoundedCornerShape(OdEspacos.e4))
            // Vale no encostar, como o botão de um relógio de verdade: soltar pode demorar e o tempo é de quem jogou.
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); tocar() } }
            .semantics { role = Role.Button; onClick("Encerrar a vez") { tocar(); true } },
        contentAlignment = Alignment.Center,
    ) {
        // Deitado, a metade é baixa: número menor, para o nome e a legenda caberem.
        val tamanho = OdTema.tipografia.leituraDestaque.fontSize * if (maxHeight < 200.dp) 1.4f else 2.6f
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (nome != null) Text(nome, style = OdTema.tipografia.uiTitulo, color = texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                formatarRelogio(e.tempo(j, agora)),
                style = OdTema.tipografia.leituraDestaque.copy(fontSize = tamanho, lineHeight = tamanho * 1.1f, fontWeight = FontWeight.SemiBold),
                color = texto,
            )
            val legenda = when {
                perdeu -> "Tempo esgotado"
                e.vez == null -> "Toque para ligar o relógio do outro jogador"
                e.pausado -> "Pausado. Toque em ▶ para continuar."
                daVez -> "Sua vez"
                else -> "Jogadas: ${e.jogadas[j]}"
            }
            Text(legenda, style = OdTema.tipografia.ui, color = texto, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = OdEspacos.e3))
        }
    }
}

