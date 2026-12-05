package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.EdicaoDetetive
import io.github.andrexagris.assistentetabuleiro.logica.FichaDetetive
import io.github.andrexagris.assistentetabuleiro.logica.GrupoDetetive
import io.github.andrexagris.assistentetabuleiro.logica.MarcaDetetive
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import androidx.compose.foundation.layout.FlowRow

/**
 * Ficha do Detetive: a folha de anotações do Detetive/Clue. Uma coluna por jogador e uma linha por carta; tocar numa
 * célula troca a marca (✕ não tem, ✓ tem, ? talvez), segurar apaga.
 */
@Composable
fun TelaDetetive(padding: PaddingValues) {
    var ficha by remember { Armazem.estado("jogo.detetive") { FichaDetetive() } }
    val lista by rememberJogadores()
    var editandoNomes by remember { mutableStateOf(false) }
    var limpando by remember { mutableStateOf(false) }
    var trocandoEdicao by remember { mutableStateOf<EdicaoDetetive?>(null) }
    val rotulos = (0 until ficha.colunas).map { k -> lista.jogadores.getOrNull(k)?.nome ?: "J${k + 1}" }
    val c = OdTema.cores

    AtColuna(padding) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            EdicaoDetetive.entries.forEach { ed ->
                AtChip(ed.nome, ficha.edicao == ed, { if (ed != ficha.edicao) { if (ficha.marcas.isEmpty()) ficha = ficha.copy(edicao = ed) else trocandoEdicao = ed } })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Jogadores: ${ficha.colunas}", style = OdTema.tipografia.uiMedio, color = c.texto, modifier = Modifier.weight(1f))
            OdBotaoIcone(AtIcones.Minus, "Menos um jogador", { ficha = ficha.copy(colunas = ficha.colunas - 1) }, habilitado = ficha.colunas > FichaDetetive.MIN_COLUNAS)
            OdBotaoIcone(AtIcones.Plus, "Mais um jogador", { ficha = ficha.copy(colunas = ficha.colunas + 1) }, habilitado = ficha.colunas < FichaDetetive.MAX_COLUNAS)
        }
        AtAjuda("Toque numa célula para marcar: ✕ não tem, ✓ tem, ? talvez. Segure para apagar. Os nomes das colunas vêm da lista de jogadores da partida.")

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val largNome = (maxWidth * 0.36f).coerceIn(104.dp, 170.dp)
            val largCelula = ((maxWidth - largNome) / ficha.colunas).coerceAtMost(64.dp)
            Column {
                // Cabeçalho com os jogadores.
                Row(Modifier.padding(bottom = OdEspacos.e1)) {
                    Box(Modifier.width(largNome))
                    rotulos.forEach { r ->
                        Text(
                            r, style = OdTema.tipografia.uiPequeno.copy(fontWeight = FontWeight.SemiBold), color = c.texto2, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.width(largCelula).padding(horizontal = 2.dp),
                        )
                    }
                }
                GrupoDetetive.entries.forEach { g ->
                    Text(
                        g.nome.uppercase(), style = OdTema.tipografia.uiPequeno.copy(fontWeight = FontWeight.Bold, letterSpacing = OdTema.tipografia.uiPequeno.letterSpacing),
                        color = c.primaria.texto, modifier = Modifier.padding(top = OdEspacos.e3, bottom = OdEspacos.e1),
                    )
                    ficha.edicao.listas.getValue(g).indices.forEach { linha ->
                        if (editandoNomes) {
                            AtCampoTexto(ficha.nome(g, linha), { ficha = ficha.renomear(g, linha, it) }, "${g.nome}: ${ficha.edicao.listas.getValue(g)[linha]}", Modifier.fillMaxWidth().padding(vertical = 2.dp))
                        } else {
                            LinhaFicha(ficha, g, linha, rotulos, largNome, largCelula) { col, m -> ficha = ficha.marcar(g, linha, col, m) }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao(if (editandoNomes) "Pronto" else "Editar nomes", { editandoNomes = !editandoNomes }, icone = if (editandoNomes) OdIcones.Marca else AtIcones.Pencil)
            OdBotao("Limpar ficha", { limpando = true }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Restaurar)
        }
    }
    if (limpando) {
        OdDialogo("Limpar a ficha?", "Apaga todas as marcas para uma partida nova. A edição, os jogadores e os nomes ficam.", "Limpar", {
            ficha = ficha.limpa(); limpando = false
        }, { limpando = false }, destrutivo = true)
    }
    trocandoEdicao?.let { ed ->
        OdDialogo("Trocar para ${ed.nome}?", "As marcas da ficha atual serão apagadas.", "Trocar", {
            ficha = ficha.copy(edicao = ed).limpa(); trocandoEdicao = null
        }, { trocandoEdicao = null })
    }
}

/** Uma carta: o nome (riscado se alguém tem; em destaque se ninguém tem, a carta do envelope) e as células. */
@Composable
private fun LinhaFicha(
    f: FichaDetetive, g: GrupoDetetive, linha: Int, rotulos: List<String>,
    largNome: androidx.compose.ui.unit.Dp, largCelula: androidx.compose.ui.unit.Dp,
    aoMarcar: (Int, MarcaDetetive) -> Unit,
) {
    val c = OdTema.cores
    val nome = f.nome(g, linha)
    val fora = f.descartada(g, linha)
    val envelope = f.noEnvelope(g, linha)
    Column {
        Row(Modifier.height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                nome,
                style = OdTema.tipografia.uiMedio.copy(
                    textDecoration = if (fora) TextDecoration.LineThrough else null,
                    fontWeight = if (envelope) FontWeight.Bold else null,
                ),
                color = when { envelope -> c.sucesso.texto; fora -> c.textoDesabilitado; else -> c.texto },
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(largNome).padding(end = OdEspacos.e1)
                    .semantics { contentDescription = nome + when { envelope -> ", no envelope"; fora -> ", descartada"; else -> "" } },
            )
            rotulos.forEachIndexed { col, r ->
                Celula(f.marca(g, linha, col), largCelula, "$nome, $r") { m -> aoMarcar(col, m) }
            }
        }
        HorizontalDivider(thickness = OdMedidas.bordaFina, color = c.borda)
    }
}

@Composable
private fun Celula(m: MarcaDetetive, largura: androidx.compose.ui.unit.Dp, descricao: String, aoMudar: (MarcaDetetive) -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.controle)
    val (fundo, texto) = when (m) {
        MarcaDetetive.Vazia -> c.superficieSutil to c.texto2
        MarcaDetetive.NaoTem -> c.erro.fundo to c.erro.texto
        MarcaDetetive.Tem -> c.sucesso.fundo to c.sucesso.texto
        MarcaDetetive.Talvez -> c.aviso.fundo to c.aviso.texto
    }
    Box(
        Modifier.width(largura).height(44.dp)
            .combinedClickable(role = Role.Button, onClickLabel = "Trocar marca", onLongClickLabel = "Apagar", onLongClick = { aoMudar(MarcaDetetive.Vazia) }) { aoMudar(m.proxima()) }
            .semantics { contentDescription = "$descricao: ${m.descricao}" }
            .padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxWidth().height(36.dp).background(fundo, forma).border(OdMedidas.bordaFina, c.borda, forma), contentAlignment = Alignment.Center) {
            Text(m.simbolo, style = OdTema.tipografia.uiTitulo.copy(fontWeight = FontWeight.Bold), color = texto)
        }
    }
}
