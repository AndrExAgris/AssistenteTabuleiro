package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.rememberAjustes
import io.github.andrexagris.assistentetabuleiro.logica.ContadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.SemBarrasDoSistema
import io.github.andrexagris.assistentetabuleiro.ui.kit.girado
import io.github.andrexagris.assistentetabuleiro.ui.kit.toqueSegurar
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdTema
import kotlinx.coroutines.delay
import kotlin.math.abs

/** Lugar de um bloco na tela, em frações da largura e da altura, e o giro para ficar de frente para o jogador. */
data class Lugar(val esq: Float, val topo: Float, val dir: Float, val base: Float, val graus: Int)

/**
 * Distribuição dos blocos por número de jogadores (celular deitado na mesa, em retrato). Os lugares seguem o
 * sentido horário a partir do topo. Em todas, o centro da tela fica numa divisa entre blocos, onde vai o botão central.
 * Esquerda gira 90° (o "chão" do bloco aponta para a borda esquerda), direita 270°, topo 180°.
 */
fun lugares(n: Int): List<Lugar> = when (n) {
    2 -> listOf(Lugar(0f, 0f, 1f, .5f, 180), Lugar(0f, .5f, 1f, 1f, 0))
    3 -> listOf(Lugar(0f, 0f, 1f, .5f, 180), Lugar(.5f, .5f, 1f, 1f, 270), Lugar(0f, .5f, .5f, 1f, 90))
    4 -> listOf(Lugar(0f, 0f, .5f, .5f, 90), Lugar(.5f, 0f, 1f, .5f, 270), Lugar(.5f, .5f, 1f, 1f, 270), Lugar(0f, .5f, .5f, 1f, 90))
    5 -> listOf(
        Lugar(0f, 0f, 1f, .2f, 180),
        Lugar(.5f, .2f, 1f, .5f, 270), Lugar(.5f, .5f, 1f, 1f, 270),
        Lugar(0f, .5f, .5f, 1f, 90), Lugar(0f, .2f, .5f, .5f, 90),
    )
    else -> listOf(
        Lugar(0f, 0f, 1f, .2f, 180),
        Lugar(.5f, .2f, 1f, .5f, 270), Lugar(.5f, .5f, 1f, .8f, 270),
        Lugar(0f, .8f, 1f, 1f, 0),
        Lugar(0f, .5f, .5f, .8f, 90), Lugar(0f, .2f, .5f, .5f, 90),
    )
}

const val CHAVE_MAGIC = "magic.partida"

/** Aplica uma mudança à partida a partir do estado mais novo. */
typealias Atualizar = ((PartidaMagic) -> PartidaMagic) -> Unit

/** O que está aberto por cima de um bloco (no próprio bloco, virado para o jogador). */
enum class PainelBloco { Nenhum, Dano, Contadores, Perfil }

/**
 * Contador de vida de Magic. Nenhuma animação: a tela só redesenha quando alguém toca (e quando a variação
 * acumulada some, uma vez). Pede 60 Hz, esconde as barras do sistema e salva a partida a cada mudança.
 */
@Composable
fun TelaContadorVida() {
    SemBarrasDoSistema()
    Pedir60Hz()
    val estado = remember { Armazem.estado(CHAVE_MAGIC) { PartidaMagic.nova(FormatoMagic.Commander, 4) } }
    val partida = estado.value
    val ajustes by rememberAjustes()
    // Desfazer: as últimas mudanças ficam na memória (a partida em si fica salva).
    val historico = remember { ArrayDeque<PartidaMagic>() }
    // Toda mudança parte do valor mais novo (dois jogadores tocando ao mesmo tempo não se atropelam).
    val mudar: Atualizar = { f ->
        val atual = estado.value
        val nova = f(atual)
        if (nova != atual) {
            historico.addLast(atual)
            if (historico.size > 200) historico.removeFirst()
            estado.value = nova
        }
    }
    // Desfazer a derrota: volta ao último estado em que o jogador ainda não estava derrotado
    // (segurar o botão gera várias mudanças seguidas). Sem histórico (app reaberto), só tira a marca.
    fun desfazer(i: Int) {
        while (historico.isNotEmpty()) {
            val anterior = historico.removeLast()
            if (anterior.n == estado.value.n && !anterior.derrotado(i)) { estado.value = anterior; return }
        }
        estado.value = estado.value.ignorarDerrota(i)
    }
    var menu by remember { mutableStateOf(false) }
    val paineis = remember(partida.n) { List(partida.n) { mutableStateOf(PainelBloco.Nenhum) } }

    BoxWithConstraints(Modifier.fillMaxSize().background(OdTema.cores.fundo)) {
        val w = maxWidth
        val h = maxHeight
        lugares(partida.n).forEachIndexed { i, l ->
            Box(
                Modifier.absoluteOffset(w * l.esq, h * l.topo).size(w * (l.dir - l.esq), h * (l.base - l.topo))
                    .padding(1.5.dp),
            ) {
                Box(Modifier.fillMaxSize().girado(l.graus)) {
                    BlocoJogador(
                        i, partida, mudar, ajustes.degradeNoDeck,
                        painel = paineis[i].value, aoAbrirPainel = { paineis[i].value = it },
                        aoDesfazer = { desfazer(i) },
                    )
                }
            }
        }
        BotaoCentral(Modifier.align(Alignment.Center)) { menu = true }
    }
    if (menu) MenuCentral(partida, mudar, aoFechar = { menu = false }, aoNovaPartida = { historico.clear(); estado.value = it })
}

/** Botão central: sempre exatamente no centro da tela, entre os blocos. */
@Composable
private fun BotaoCentral(modifier: Modifier, aoClicar: () -> Unit) {
    val c = OdTema.cores
    Box(
        modifier.size(56.dp).background(c.fundo, CircleShape).border(2.dp, c.bordaControle, CircleShape)
            .clickable(role = Role.Button, onClickLabel = "Opções da partida", onClick = aoClicar),
        contentAlignment = Alignment.Center,
    ) {
        Icon(AtIcones.Menu2, "Opções da partida", Modifier.size(26.dp), tint = c.texto)
    }
}

/** Ícone de cada contador do lado direito. */
fun iconeContador(c: ContadorMagic): ImageVector = when (c) {
    ContadorMagic.Monarca -> AtIcones.Crown
    ContadorMagic.Iniciativa -> AtIcones.BuildingCastle
    ContadorMagic.Ascensao -> AtIcones.Sun
    ContadorMagic.Energia -> AtIcones.Bolt
    ContadorMagic.Veneno -> AtIcones.Droplet
    ContadorMagic.Experiencia -> AtIcones.Star
    ContadorMagic.Anel -> AtIcones.CircleDot
    ContadorMagic.Storm -> AtIcones.CloudStorm
}

/** Bloco de um jogador, inteiro na cor do deck. */
@Composable
private fun BlocoJogador(
    i: Int,
    partida: PartidaMagic,
    mudar: Atualizar,
    degrade: Boolean,
    painel: PainelBloco,
    aoAbrirPainel: (PainelBloco) -> Unit,
    aoDesfazer: () -> Unit,
) {
    val j = partida.jogadores[i]
    val texto = textoDoDeck(j.cores)
    val sombra = Shadow(sombraDoTexto(texto), Offset(0f, 1f), 6f)
    val forma = RoundedCornerShape(OdEspacos.e2)
    // Variação acumulada ("−7"): some 3 s depois do último toque. Só na memória.
    var variacao by remember { mutableIntStateOf(0) }
    var toques by remember { mutableIntStateOf(0) }
    LaunchedEffect(toques) {
        if (toques > 0) { delay(3000); variacao = 0 }
    }
    fun vida(delta: Int) {
        mudar { it.mudarVida(i, delta) }
        variacao += delta
        toques++
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(fundoDoDeck(j.cores, degrade), forma)) {
        val larguraNome = maxWidth / 2 - 36.dp
        // A vida (até 3 algarismos) mais o "−" e o "+" precisam caber no centro, entre as colunas dos lados.
        val larguraCentro = maxWidth - (if (partida.formato.comandante) 52.dp else 0.dp) - 52.dp - OdEspacos.e4
        val tamVida: Dp = min(maxHeight * 0.45f, larguraCentro * 0.34f)
        Column(Modifier.fillMaxSize().padding(horizontal = OdEspacos.e2, vertical = OdEspacos.e1)) {
            // Nome (tocar abre o perfil). Fica à esquerda e não passa da metade do bloco, para o botão central
            // (que pode cair no meio da borda do bloco) nunca cobrir o nome.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    j.nome, style = OdTema.tipografia.uiMedio.copy(shadow = sombra, fontWeight = FontWeight.SemiBold),
                    color = texto, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = larguraNome)
                        .clickable(role = Role.Button, onClickLabel = "Editar perfil de ${j.nome}") { aoAbrirPainel(PainelBloco.Perfil) }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                )
            }
            Row(Modifier.fillMaxWidth().weight(1f)) {
                // Lado esquerdo: taxa e dano de comandante (só no Commander).
                if (partida.formato.comandante) {
                    Column(Modifier.fillMaxHeight().width(52.dp), verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                        BotaoLado(
                            AtIcones.ReceiptTax, if (j.taxa > 0) "+${j.taxa}" else "0", texto, sombra,
                            Modifier.toqueSegurar(
                                "Taxa de comandante: ${j.taxa}. Tocar registra um lançamento; segurar desfaz um.",
                                aoTocar = { mudar { it.mudarLancamentos(i, 1) } },
                                aoSegurar = { mudar { it.mudarLancamentos(i, -1) } },
                            ),
                        )
                        val maior = j.dano.values.maxOfOrNull { it.maior } ?: 0
                        BotaoLado(
                            AtIcones.Sword, maior.toString(), texto, sombra,
                            Modifier.clickable(role = Role.Button, onClickLabel = "Dano de comandante") { aoAbrirPainel(PainelBloco.Dano) },
                            "Dano de comandante em ${j.nome}: maior $maior",
                        )
                    }
                }
                // Centro: vida grande embaixo, "−" à esquerda e "+" à direita (as metades inteiras são tocáveis).
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    Row(Modifier.fillMaxSize()) {
                        Box(
                            Modifier.weight(1f).fillMaxHeight().toqueSegurar("Tirar vida de ${j.nome}", { vida(-1) }, { vida(-10) }),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            Text("−", style = OdTema.tipografia.leitura.copy(fontSize = (tamVida.value * 0.45f).sp, shadow = sombra), color = texto, modifier = Modifier.padding(start = 4.dp, bottom = tamVida * 0.12f))
                        }
                        Box(
                            Modifier.weight(1f).fillMaxHeight().toqueSegurar("Dar vida a ${j.nome}", { vida(1) }, { vida(10) }),
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            Text("+", style = OdTema.tipografia.leitura.copy(fontSize = (tamVida.value * 0.45f).sp, shadow = sombra), color = texto, modifier = Modifier.padding(end = 4.dp, bottom = tamVida * 0.12f))
                        }
                    }
                    Column(Modifier.align(Alignment.BottomCenter).semantics { contentDescription = "Vida de ${j.nome}: ${j.vida}" }, horizontalAlignment = Alignment.CenterHorizontally) {
                        if (variacao != 0) {
                            Text(
                                (if (variacao > 0) "+" else "−") + abs(variacao),
                                style = OdTema.tipografia.leitura.copy(fontSize = (tamVida.value * 0.28f).sp, shadow = sombra), color = texto,
                            )
                        }
                        Text(
                            j.vida.toString(),
                            style = OdTema.tipografia.leituraDestaque.copy(fontSize = tamVida.value.sp, lineHeight = tamVida.value.sp, shadow = sombra, fontWeight = FontWeight.SemiBold),
                            color = texto, textAlign = TextAlign.Center, maxLines = 1,
                        )
                    }
                }
                // Lado direito: só os contadores com valor, e o botão que abre todos.
                Column(
                    Modifier.fillMaxHeight().width(52.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    partida.contadoresVisiveis(i).forEach { (c, v) ->
                        BotaoLado(
                            iconeContador(c), if (c.sim || c.unico) "" else v.toString(), texto, sombra,
                            Modifier.clickable(role = Role.Button, onClickLabel = "${c.nome}: $v") { aoAbrirPainel(PainelBloco.Contadores) },
                            "${c.nome}: $v",
                        )
                    }
                    BotaoLado(
                        AtIcones.Plus, "", texto, sombra,
                        Modifier.clickable(role = Role.Button, onClickLabel = "Contadores de ${j.nome}") { aoAbrirPainel(PainelBloco.Contadores) },
                        "Contadores de ${j.nome}",
                    )
                }
            }
        }
        when (painel) {
            PainelBloco.Dano -> PainelDano(i, partida, mudar) { aoAbrirPainel(PainelBloco.Nenhum) }
            PainelBloco.Contadores -> PainelContadores(i, partida, mudar) { aoAbrirPainel(PainelBloco.Nenhum) }
            PainelBloco.Perfil -> PainelPerfil(i, partida, mudar) { aoAbrirPainel(PainelBloco.Nenhum) }
            PainelBloco.Nenhum -> {}
        }
        if (painel == PainelBloco.Nenhum && partida.derrotado(i)) AvisoDerrota(partida.motivoDerrota(i)!!.texto, aoDesfazer)
    }
}

/** Ícone com valor no lado do bloco (área de toque de 48 dp). */
@Composable
private fun BotaoLado(icone: ImageVector, valor: String, cor: Color, sombra: Shadow, modifier: Modifier, descricao: String? = null) {
    Column(
        modifier.sizeIn(minWidth = OdMedidas.alvoToque, minHeight = OdMedidas.alvoToque).padding(2.dp)
            .then(if (descricao != null) Modifier.semantics(mergeDescendants = true) { contentDescription = descricao } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(icone, null, Modifier.size(22.dp), tint = cor)
        if (valor.isNotEmpty()) Text(valor, style = OdTema.tipografia.uiMedio.copy(shadow = sombra, fontWeight = FontWeight.SemiBold), color = cor, maxLines = 1)
    }
}

/**
 * Pede 60 Hz enquanto o contador está aberto, em vez dos 120 Hz do S20 FE (gasta menos bateria em sessões longas).
 * Escolhe o modo de tela de mesma resolução mais perto de 60 Hz. Se o sistema ignorar, tudo funciona igual.
 */
@Composable
fun Pedir60Hz() {
    val atividade = LocalActivity.current ?: return
    DisposableEffect(atividade) {
        val janela = atividade.window
        val antes = janela.attributes.preferredDisplayModeId
        val tela = atividade.display
        val atual = tela?.mode
        val modo = if (atual == null) null else tela.supportedModes
            .filter { it.physicalWidth == atual.physicalWidth && it.physicalHeight == atual.physicalHeight }
            .minByOrNull { abs(it.refreshRate - 60f) }
        if (modo != null) janela.attributes = janela.attributes.apply { preferredDisplayModeId = modo.modeId }
        onDispose { janela.attributes = janela.attributes.apply { preferredDisplayModeId = antes } }
    }
}
