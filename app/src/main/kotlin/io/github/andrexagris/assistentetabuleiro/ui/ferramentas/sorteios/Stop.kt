package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.Stop
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.odClicavel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.random.Random

enum class ParteStop(val nome: String) { Letra("Letra"), Categorias("Categorias") }

/** Estado do Stop: letras de fora (padrão K, W, Y, X e Q), as que já saíram e as categorias escolhidas. */
@Serializable
data class EstadoStop(
    val parte: ParteStop = ParteStop.Letra,
    val excluidas: String = Stop.EXCLUIDAS_PADRAO,
    val saidas: String = "",
    val letra: String? = null,
    val escolhidas: List<String> = emptyList(),
)

/**
 * Stop (Adedanha) com papel e caneta: sorteio de letra, com letras excluídas e sem repetir até todas saírem, e a lista
 * de categorias, da mais usada para a menos usada, para o grupo escolher as colunas da rodada. O app não marca pontos.
 */
@Composable
fun TelaStop(padding: PaddingValues) {
    var e by remember { Armazem.estado("stop") { EstadoStop() } }
    AtColuna(padding) {
        OdSegmentado(ParteStop.entries.map { it to it.nome }, e.parte, { e = e.copy(parte = it) }, Modifier.fillMaxWidth())
        when (e.parte) {
            ParteStop.Letra -> SorteioLetraStop(e, atual = { e }) { e = it }
            ParteStop.Categorias -> CategoriasStop(e) { e = it }
        }
    }
}

@Composable
private fun SorteioLetraStop(e: EstadoStop, atual: () -> EstadoStop, mudar: (EstadoStop) -> Unit) {
    val c = OdTema.cores
    val escopo = rememberCoroutineScope()
    val reduzido = OdTema.movimentoReduzido
    var girando by remember { mutableStateOf(false) }
    var passando by remember { mutableStateOf<Char?>(null) }
    val permitidas = Stop.permitidas(e.excluidas)

    // A letra grande: durante o giro, letras passando; depois, a sorteada.
    val mostrada = if (girando) passando?.toString() else e.letra
    Box(
        Modifier.fillMaxWidth().height(180.dp).background(c.superficie, RoundedCornerShape(OdRaios.painel))
            .semantics { liveRegion = LiveRegionMode.Polite; if (!girando && e.letra != null) contentDescription = "Letra ${e.letra}" },
        contentAlignment = Alignment.Center,
    ) {
        if (mostrada != null) Text(mostrada, style = OdTema.tipografia.leituraDestaque.copy(fontSize = 120.sp, lineHeight = 132.sp), color = if (girando) c.texto2 else c.texto)
        else AtAjuda("Toque em Sortear letra.")
    }
    OdBotao(if (girando) "Sorteando…" else "Sortear letra", {
        if (girando) return@OdBotao
        val final = Stop.sortearLetra(e.excluidas, e.saidas, Random.Default) ?: return@OdBotao
        // Parte do estado de agora (não do de antes do giro), para não desfazer o que mudou durante o giro.
        val registrar = { val a = atual(); mudar(a.copy(letra = final.toString(), saidas = Stop.registrar(a.saidas, a.excluidas, final))) }
        if (reduzido) { registrar(); return@OdBotao }
        // Um giro curto com letras passando, para dar suspense (o mesmo do Minijogos: 12 letras, 60 ms cada).
        girando = true
        escopo.launch {
            repeat(12) { passando = permitidas[Random.nextInt(permitidas.size)]; delay(60) }
            girando = false
            registrar()
        }
    }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.ArrowsShuffle, habilitado = permitidas.isNotEmpty() && !girando)
    if (permitidas.isEmpty()) AtAjuda("Todas as letras estão de fora: devolva pelo menos uma.")

    if (e.saidas.isNotEmpty()) AtPainel(titulo = "Já saíram") {
        Text(e.saidas.toList().joinToString("  "), style = OdTema.tipografia.uiSubtitulo, color = c.texto)
        val faltam = permitidas.count { it !in e.saidas }
        AtAjuda(if (faltam == 0) "Todas as letras que valem já saíram: o próximo sorteio recomeça." else "Faltam $faltam de ${permitidas.size}. Nenhuma se repete até todas saírem.")
        OdBotao("Zerar", { mudar(e.copy(saidas = "", letra = null)) }, tipo = OdTipoBotao.Terciario, icone = OdIcones.Restaurar, habilitado = !girando)
    }

    AtPainel(titulo = "Letras que valem: ${permitidas.size} de ${Stop.ALFABETO.length}") {
        AtAjuda("Toque numa letra para tirar ou devolver. As riscadas ficam de fora do sorteio.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            Stop.ALFABETO.forEach { l ->
                val vale = l !in e.excluidas
                TeclaLetra(l, vale) {
                    mudar(e.copy(excluidas = if (vale) e.excluidas + l else e.excluidas.replace(l.toString(), "")))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Padrão", { mudar(e.copy(excluidas = Stop.EXCLUIDAS_PADRAO)) }, icone = OdIcones.Restaurar)
            OdBotao("Todas", { mudar(e.copy(excluidas = "")) })
        }
    }
}

/** Tecla de uma letra: cheia quando vale, riscada e apagada quando está de fora (estado também no texto, não só na cor). */
@Composable
private fun TeclaLetra(l: Char, vale: Boolean, aoClicar: () -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.controle)
    Box(
        Modifier.size(OdMedidas.alvoToque).background(if (vale) c.primaria.fundo else c.superficieAlta, forma)
            .border(OdMedidas.bordaFina, if (vale) c.primaria.cor else c.borda, forma)
            .odClicavel(aoClicar, papel = Role.Checkbox, rotulo = if (vale) "Tirar $l" else "Devolver $l")
            .semantics { stateDescription = if (vale) "vale" else "fora" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            l.toString(),
            style = OdTema.tipografia.uiSubtitulo.copy(
                fontWeight = if (vale) FontWeight.SemiBold else FontWeight.Normal,
                textDecoration = if (vale) null else TextDecoration.LineThrough,
            ),
            color = if (vale) c.primaria.fundoTexto else c.texto2,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CategoriasStop(e: EstadoStop, mudar: (EstadoStop) -> Unit) {
    val c = OdTema.cores
    AtAjuda("${Stop.CATEGORIAS.size} categorias, da mais usada para a menos usada. Marque as que o grupo escolheu para as colunas da rodada: elas aparecem juntas no fim da lista.")
    var posicao = 0
    Stop.GRUPOS.forEach { g ->
        val inicio = posicao
        posicao += g.itens.size
        AtPainel(titulo = g.nome) {
            g.itens.forEachIndexed { i, nome ->
                val marcada = nome in e.escolhidas
                LinhaCategoria(inicio + i + 1, nome, marcada) {
                    mudar(e.copy(escolhidas = if (marcada) e.escolhidas - nome else e.escolhidas + nome))
                }
            }
        }
    }
    // As escolhidas ficam no fim, na ordem da lista, para copiar no papel. Em cima, o painel crescia a cada toque e
    // empurrava a lista, e o toque seguinte caía na linha errada.
    val escolhidas = Stop.CATEGORIAS.filter { it in e.escolhidas }
    AtPainel(titulo = "Escolhidas: ${escolhidas.size}") {
        if (escolhidas.isEmpty()) AtAjuda("Nenhuma ainda.")
        escolhidas.forEachIndexed { i, nome -> Text("${i + 1}. $nome", style = OdTema.tipografia.uiMedio, color = c.texto) }
        if (escolhidas.isNotEmpty()) OdBotao("Limpar a escolha", { mudar(e.copy(escolhidas = emptyList())) }, tipo = OdTipoBotao.Terciario, icone = OdIcones.Restaurar)
    }
}

@Composable
private fun LinhaCategoria(posicao: Int, nome: String, marcada: Boolean, aoMudar: () -> Unit) {
    val c = OdTema.cores
    Row(
        Modifier.fillMaxWidth().heightIn(min = OdMedidas.alvoToque)
            .toggleable(marcada, role = Role.Checkbox, onValueChange = { aoMudar() }),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2),
    ) {
        Text("$posicao", style = OdTema.tipografia.uiPequeno, color = c.texto2, textAlign = TextAlign.End, modifier = Modifier.width(24.dp))
        Text(nome, style = OdTema.tipografia.uiMedio, color = c.texto, modifier = Modifier.weight(1f).padding(vertical = OdEspacos.e1))
        Checkbox(marcada, onCheckedChange = null)
    }
}
