package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.andrexagris.assistentetabuleiro.logica.ExtrasMagic
import io.github.andrexagris.assistentetabuleiro.logica.RelogioMagic
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.AoSairDaTela
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.formatarTempo
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdTema
import kotlinx.coroutines.delay

/**
 * Largura e altura de cada tempo; o toque tem 48 dp de altura. Na divisa entre os blocos ele é estreito e sem ícone, para
 * não cobrir a taxa e a mana dos dois lados.
 */
private val LARGURA_TEMPO = 84.dp
private val LARGURA_ESTREITO = 58.dp
private val ALTURA_TEMPO = 26.dp

/**
 * O tempo do turno e o da partida, encostados no botão central: na divisa vertical entre os blocos (os nomes ficam no meio
 * dos lados, longe daqui) ou, com 2 jogadores, dos dois lados do botão. Acorda uma vez por segundo, só com a tela à
 * vista e o relógio correndo.
 */
@Composable
fun BoxScope.RelogiosDaMesa(relogio: MutableState<RelogioMagic>, extras: ExtrasMagic, n: Int) {
    var agora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val r = relogio.value
    val dono = LocalLifecycleOwner.current
    AoSairDaTela { relogio.value = relogio.value.sair(System.currentTimeMillis()) }
    LaunchedEffect(dono) {
        dono.repeatOnLifecycle(Lifecycle.State.STARTED) { relogio.value = relogio.value.voltar(System.currentTimeMillis()); agora = System.currentTimeMillis() }
    }
    LaunchedEffect(dono, r) {
        agora = System.currentTimeMillis()
        if (!r.correndo) return@LaunchedEffect
        dono.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                agora = System.currentTimeMillis()
                delay(1000 - (r.partida(agora) % 1000))
            }
        }
    }
    val fora = TAMANHO_BOTAO_CENTRAL / 2 + OdMedidas.alvoToque / 2 + 1.dp
    val lado = TAMANHO_BOTAO_CENTRAL / 2 + LARGURA_TEMPO / 2 + 4.dp
    // (deslocamento, para que lado o desenho encosta): o primeiro lugar é o do turno.
    val lugares: List<Triple<Dp, Dp, Alignment>> = when (n) {
        2 -> listOf(Triple(lado, 0.dp, Alignment.Center), Triple(-lado, 0.dp, Alignment.Center))
        // Em cima do botão, com 3, está o nome do jogador de cima: os dois tempos ficam embaixo.
        3 -> listOf(Triple(0.dp, fora, Alignment.TopCenter), Triple(0.dp, fora + ALTURA_TEMPO + 4.dp, Alignment.TopCenter))
        else -> listOf(Triple(0.dp, fora, Alignment.TopCenter), Triple(0.dp, -fora, Alignment.BottomCenter))
    }
    val largura = if (n == 2) LARGURA_TEMPO else LARGURA_ESTREITO
    // O tempo da partida vem primeiro na pilha: onde as áreas se tocam, vale o toque no do turno.
    if (extras.tempoPartida) Tempo(AtIcones.Clock, r, r.partida(agora), "Tempo de partida", lugares[if (extras.tempoTurno) 1 else 0], largura, principal = !extras.tempoTurno, aoTocar = if (r.correndo) null else { { relogio.value = r.retomar(System.currentTimeMillis()) } })
    if (extras.tempoTurno) Tempo(AtIcones.Hourglass, r, r.turno(agora), "Tempo do turno", lugares[0], largura, principal = true) {
        val t = System.currentTimeMillis()
        relogio.value = if (r.correndo) r.novoTurno(t) else r.retomar(t)
    }
}

@Composable
private fun BoxScope.Tempo(icone: ImageVector, r: RelogioMagic, ms: Long, nome: String, lugar: Triple<Dp, Dp, Alignment>, largura: Dp, principal: Boolean, aoTocar: (() -> Unit)?) {
    val c = OdTema.cores
    val texto = formatarTempo(ms / 1000 * 1000)
    val acao = if (r.correndo) "Começar o próximo turno" else "Continuar o relógio"
    Box(
        Modifier.align(Alignment.Center).offset(lugar.first, lugar.second).size(largura, if (aoTocar != null) OdMedidas.alvoToque else ALTURA_TEMPO)
            .then(if (aoTocar != null) Modifier.clickable(onClickLabel = acao, onClick = aoTocar) else Modifier)
            .clearAndSetSemantics {
                contentDescription = "$nome: $texto" + if (r.correndo) "" else ", pausado"
                if (aoTocar != null) { role = Role.Button; onClick(acao) { aoTocar(); true } }
            },
        contentAlignment = lugar.third,
    ) {
        Row(
            Modifier.height(ALTURA_TEMPO).width(largura).background(c.fundo, CircleShape).border(1.dp, if (principal) c.primaria.cor else c.bordaControle, CircleShape),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        ) {
            if (largura == LARGURA_TEMPO) Icon(if (r.correndo) icone else OdIcones.Pausar, null, Modifier.size(14.dp), tint = c.texto2)
            // Sem lugar para o ícone, o próprio tempo diz que está parado.
            Text(if (largura != LARGURA_TEMPO && principal && !r.correndo) "Pausado" else texto, style = OdTema.tipografia.uiPequeno, color = if (r.correndo) c.texto else c.texto2, maxLines = 1)
        }
    }
}
