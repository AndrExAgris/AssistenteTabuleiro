package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
    fun reiniciar() = EstadoXadrez(inicialMs, acrescimoMs, listOf(inicialMs, inicialMs))
}

@Composable
fun TelaXadrez() {
    SemBarrasDoSistema()
    TravarRetrato(true)
    val contexto = LocalContext.current
    val nav = LocalNavegacao.current
    var e by remember { Armazem.estado("mesa.xadrez") { EstadoXadrez() } }
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var config by remember { mutableStateOf(false) }
    var avisou by remember { mutableStateOf(false) }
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
        Metade(1, e, agora, esgotado, Modifier.weight(1f).rotate(180f)) { e = e.tocar(1, System.currentTimeMillis()) }
        Row(Modifier.fillMaxWidth().padding(horizontal = OdEspacos.e2), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            OdBotaoIcone(OdIcones.Voltar, "Sair do relógio", nav.voltar, navega = true)
            if (correndo) OdBotaoIcone(OdIcones.Pausar, "Pausar", { e = e.pausar(System.currentTimeMillis()) })
            else if (e.pausado) OdBotaoIcone(OdIcones.Iniciar, "Retomar", { e = e.retomar(System.currentTimeMillis()) })
            OdBotaoIcone(OdIcones.Restaurar, "Reiniciar", { e = e.reiniciar(); avisou = false })
            OdBotaoIcone(OdIcones.Configuracoes, "Tempo e acréscimo", { if (correndo) e = e.pausar(System.currentTimeMillis()); config = true })
        }
        Metade(0, e, agora, esgotado, Modifier.weight(1f)) { e = e.tocar(0, System.currentTimeMillis()) }
    }
    if (config) {
        var min by remember { mutableStateOf<Int?>((e.inicialMs / 60_000).toInt()) }
        var seg by remember { mutableStateOf<Int?>(((e.inicialMs % 60_000) / 1000).toInt()) }
        var acr by remember { mutableStateOf<Int?>((e.acrescimoMs / 1000).toInt()) }
        OdDialogo("Tempo de cada jogador", "Mudar o tempo reinicia o relógio.", "Salvar e reiniciar", {
            val ini = ((min ?: 0) * 60_000L + (seg ?: 0) * 1000L).coerceAtLeast(1000L)
            e = EstadoXadrez(ini, (acr ?: 0) * 1000L, listOf(ini, ini)); avisou = false; config = false
        }, { config = false }) {
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                AtCampoNumero(min, { min = it }, "Minutos", Modifier.weight(1f))
                AtCampoNumero(seg, { seg = it }, "Segundos", Modifier.weight(1f))
            }
            AtCampoNumero(acr, { acr = it }, "Acréscimo por jogada (segundos)", Modifier.fillMaxWidth().padding(top = OdEspacos.e2))
            AtAjuda("Use 0 para jogar sem acréscimo.")
        }
    }
}

@Composable
private fun Metade(j: Int, e: EstadoXadrez, agora: Long, esgotado: Int?, modifier: Modifier, aoTocar: () -> Unit) {
    val c = OdTema.cores
    val daVez = e.vez == j
    val perdeu = esgotado == j
    val fundo = when { perdeu -> c.erro.cor; daVez && !e.pausado -> c.primaria.cor; else -> c.superficie }
    val texto = when { perdeu -> c.erro.sobre; daVez && !e.pausado -> c.primaria.sobre; else -> c.texto }
    Box(
        modifier.fillMaxWidth().padding(OdEspacos.e2).background(fundo, androidx.compose.foundation.shape.RoundedCornerShape(OdEspacos.e4))
            .clickable(role = Role.Button, onClickLabel = "Encerrar a vez", onClick = aoTocar),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                formatarTempo(e.tempo(j, agora)),
                style = OdTema.tipografia.leituraDestaque.copy(fontSize = OdTema.tipografia.leituraDestaque.fontSize * 2.6f, fontWeight = FontWeight.SemiBold),
                color = texto,
            )
            val legenda = when {
                perdeu -> "Tempo esgotado"
                e.vez == null -> "Toque para ligar o relógio do outro jogador"
                e.pausado -> "Pausado"
                daVez -> "Sua vez"
                else -> "Jogadas: ${e.jogadas[j]}"
            }
            Text(legenda, style = OdTema.tipografia.ui, color = texto)
        }
    }
}

