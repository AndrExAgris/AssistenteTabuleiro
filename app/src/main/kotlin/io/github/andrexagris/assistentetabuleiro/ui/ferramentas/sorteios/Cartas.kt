package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.Baralho
import io.github.andrexagris.assistentetabuleiro.logica.Baralhos
import io.github.andrexagris.assistentetabuleiro.logica.Carta
import io.github.andrexagris.assistentetabuleiro.logica.Monte
import io.github.andrexagris.assistentetabuleiro.logica.comNovo
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColunaComAcao
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Cores das cartas francesas desenhadas, as mesmas do Jogos Abertos. São peças, não interface. */
private val CARTA_BRANCA = Color(0xFFFAFCFD)
private val CARTA_PRETA = Color(0xFF1B2329)
private val CARTA_VERMELHA = Color(0xFFC0272D)

/** Uma carta sorteada: índice no baralho e se saiu invertida (tarô). */
@Serializable
data class Sorteada(val indice: Int, val invertida: Boolean = false)

/** Jeitos de tirar o tarô: cada carta cai numa posição com nome. Livre é só a quantidade escolhida. */
enum class Tiragem(val nome: String, val posicoes: List<String>) {
    Livre("Livre", emptyList()),
    TresCartas("Três cartas", listOf("Passado", "Presente", "Futuro")),
    CruzCelta(
        "Cruz celta",
        listOf("Situação", "Desafio", "Base", "Passado", "Objetivo", "Em breve", "Você", "Ambiente", "Esperança", "Resultado"),
    ),
}

@Serializable
data class EstadoCartas(
    val baralho: Baralho = Baralho.Frances,
    val semRepetir: Boolean = true,
    val quantas: Int = 1,
    val invertidas: Boolean = false,
    /** Monte de cada baralho (o que já saiu, no modo sem repetir). */
    val montes: Map<Baralho, Monte> = emptyMap(),
    val ultima: List<Sorteada> = emptyList(),
    /** Até a v0.17.0 o histórico era um só: os números das cartas de um baralho apareciam com os nomes do outro. */
    val historico: List<List<Sorteada>> = emptyList(),
    val historicos: Map<Baralho, List<List<Sorteada>>> = emptyMap(),
    val tiragem: Tiragem = Tiragem.Livre,
) {
    /** As posições só existem no tarô. */
    val posicoes get() = if (baralho == Baralho.Taro) tiragem.posicoes else emptyList()

    val porSorteio get() = posicoes.size.takeIf { it > 0 } ?: quantas

    /** O histórico deste baralho; o salvo no formato antigo é do que estava aberto. */
    fun historicoAtual() = historicos[baralho] ?: historico

    fun trocarBaralho(b: Baralho) = copy(baralho = b, ultima = emptyList(), historico = emptyList(), historicos = historicos + (baralho to historicoAtual()))

    fun comSorteio(r: List<Sorteada>, monte: Monte) = copy(
        montes = montes + (baralho to monte), ultima = r, historico = emptyList(),
        historicos = historicos + (baralho to historicoAtual().comNovo(r, 30)),
    )

    fun monte(): Monte = (montes[baralho] ?: Monte(baralho.cartas.size)).copy(total = baralho.cartas.size, semRepeticao = semRepetir)
}

@Composable
fun TelaCartas(padding: PaddingValues) {
    var e by remember { Armazem.estado("sorteio.cartas") { EstadoCartas() } }
    val cartas = e.baralho.cartas
    val monte = e.monte()
    fun sortear() {
        val (idx, novo) = monte.tirar(e.porSorteio, Random.Default)
        val r = idx.map { Sorteada(it, e.baralho == Baralho.Taro && e.invertidas && Random.nextBoolean()) }
        e = e.comSorteio(r, novo)
    }
    var ampliada by remember { mutableStateOf<Sorteada?>(null) }
    AtColunaComAcao(padding, acao = {
        // Uma tiragem não sai pela metade.
        if (monte.esgotado || (monte.semRepeticao && monte.restantes < e.posicoes.size)) OdBotao(if (monte.esgotado) "O monte acabou: reembaralhar" else "Poucas cartas no monte: reembaralhar", { e = e.copy(montes = e.montes + (e.baralho to monte.reembaralhar())) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.ArrowsShuffle)
        else OdBotao(if (e.porSorteio == 1) "Sortear uma carta" else "Sortear ${e.porSorteio} cartas", { sortear() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Cards)
    }) {
        if (e.ultima.isNotEmpty()) {
            val largura = when (e.ultima.size) { 1 -> 220.dp; 2 -> 150.dp; in 3..4 -> 108.dp; else -> 80.dp }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                // O nome embaixo de cada carta: numa tiragem de tarô, dá para saber qual é qual sem contar a ordem.
                e.ultima.forEachIndexed { k, s ->
                    cartas.getOrNull(s.indice)?.let { carta ->
                        Column(
                            Modifier.width(largura).clickable(role = Role.Button, onClickLabel = "Ampliar ${carta.nome}") { ampliada = s },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e1),
                        ) {
                            // Só com a tiragem completa na mesa: trocar de tiragem não renomeia as cartas que já saíram.
                            if (e.ultima.size == e.posicoes.size) Text(
                                "${k + 1}. ${e.posicoes[k]}", color = OdTema.cores.primaria.texto, textAlign = TextAlign.Center, style = OdTema.tipografia.uiPequeno,
                            )
                            ImagemCarta(carta, s.invertida, largura)
                            Text(
                                carta.nome + if (s.invertida) " (invertida)" else "", color = OdTema.cores.texto, textAlign = TextAlign.Center,
                                style = if (e.ultima.size <= 2) OdTema.tipografia.uiSubtitulo else OdTema.tipografia.uiPequeno,
                            )
                        }
                    }
                }
            }
        } else AtAjuda("Escolha o baralho e toque em Sortear. Toque numa carta para ampliar.")
        if (e.semRepetir) AtAjuda("${monte.restantes} de ${cartas.size} cartas no monte.")
        AtPainel(titulo = "Baralho") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                Baralho.entries.forEach { b -> AtChip(b.nome, e.baralho == b, { if (b != e.baralho) e = e.trocarBaralho(b) }) }
            }
            OdSegmentado(listOf(true to "Sem repetir", false to "Pode repetir"), e.semRepetir, { e = e.copy(semRepetir = it) }, Modifier.fillMaxWidth())
            if (e.baralho == Baralho.Taro) OdSegmentado(Tiragem.entries.map { it to it.nome }, e.tiragem, { e = e.copy(tiragem = it) }, Modifier.fillMaxWidth())
            if (e.posicoes.isNotEmpty()) AtAjuda("Cada carta sai numa posição: " + e.posicoes.joinToString(", ") { it.lowercase() } + ".")
            else AtLinhaContador("Cartas por sorteio", e.quantas, { e = e.copy(quantas = it) }, min = 1, max = 10, passoSegurar = 1)
            AtAjuda(if (e.semRepetir) "O que já saiu fica de fora até reembaralhar." else "Cada carta volta para o baralho antes da próxima.")
            if (e.baralho == Baralho.Taro) Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Cartas invertidas", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                OdInterruptor(e.invertidas, { e = e.copy(invertidas = it) })
            }
            if (e.semRepetir && monte.saidos.isNotEmpty()) OdBotao("Reembaralhar agora", { e = e.copy(montes = e.montes + (e.baralho to monte.reembaralhar())) }, tipo = OdTipoBotao.Terciario, icone = OdIcones.Restaurar)
        }
        val historico = e.historicoAtual()
        if (historico.size > 1) AtPainel(titulo = "Já saíram") {
            historico.drop(1).take(15).forEach { r ->
                Text(r.mapNotNull { s -> cartas.getOrNull(s.indice)?.let { it.nome + if (s.invertida) " (inv.)" else "" } }.joinToString(", "), style = OdTema.tipografia.ui, color = OdTema.cores.texto2)
            }
        }
    }
    ampliada?.let { s ->
        cartas.getOrNull(s.indice)?.let { carta ->
            Dialog(onDismissRequest = { ampliada = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                BoxWithConstraints(
                    Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Fechar") { ampliada = null },
                    contentAlignment = Alignment.Center,
                ) {
                    // As cartas têm no máximo 1,8 de altura por largura (a do tarô): cabe com folga em pé ou deitado.
                    ImagemCarta(carta, s.invertida, minOf(maxWidth * 0.88f, maxHeight * 0.9f / 1.8f))
                }
            }
        }
    }
}

/** Carta com a arte dos assets. Se a imagem faltar, a francesa é desenhada com o valor e o naipe. */
@Composable
fun ImagemCarta(carta: Carta, invertida: Boolean, largura: Dp) {
    val forma = RoundedCornerShape(largura * 0.06f)
    val mod = Modifier.semantics { contentDescription = carta.nome + if (invertida) ", invertida" else "" }.then(if (invertida) Modifier.rotate(180f) else Modifier)
    if (carta.arquivo != null) {
        val contexto = LocalContext.current
        val imagem = remember(carta.arquivo) {
            runCatching { contexto.assets.open(carta.arquivo).use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull()
        }
        if (imagem != null) {
            val proporcao = imagem.height.toFloat() / imagem.width
            Image(imagem, null, mod.size(largura, largura * proporcao).clip(forma), contentScale = ContentScale.Fit)
            return
        }
    }
    CartaFrancesa(carta, largura, mod, forma)
}

@Composable
private fun CartaFrancesa(carta: Carta, largura: Dp, modifier: Modifier, forma: RoundedCornerShape) {
    val cor = if (carta.vermelha) CARTA_VERMELHA else CARTA_PRETA
    val naipe = Baralhos.SIMBOLOS_NAIPE.getOrNull(carta.naipe) ?: ""
    Box(modifier.size(largura, largura * 1.42f).background(CARTA_BRANCA, forma).border(1.dp, CARTA_PRETA.copy(alpha = 0.3f), forma)) {
        androidx.compose.foundation.layout.Column(Modifier.padding(start = largura * 0.05f, top = largura * 0.03f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(carta.valor, color = cor, style = OdTema.tipografia.ui.copy(fontWeight = FontWeight.Bold, fontSize = (largura.value * 0.26f).sp, lineHeight = (largura.value * 0.28f).sp))
            if (naipe.isNotEmpty()) Text(naipe, color = cor, style = OdTema.tipografia.ui.copy(fontSize = (largura.value * 0.22f).sp, lineHeight = (largura.value * 0.24f).sp))
        }
        Text(
            if (carta.naipe < 0) "Coringa" else naipe, color = cor,
            style = OdTema.tipografia.ui.copy(fontWeight = FontWeight.SemiBold, fontSize = (largura.value * (if (carta.naipe < 0) 0.16f else 0.55f)).sp),
            modifier = Modifier.align(if (carta.naipe < 0) Alignment.Center else Alignment.BottomEnd).padding(end = largura * 0.06f, bottom = largura * 0.02f),
        )
    }
}

