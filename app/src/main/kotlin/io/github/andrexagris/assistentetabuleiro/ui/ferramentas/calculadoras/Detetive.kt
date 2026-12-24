package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras

import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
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
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import androidx.compose.foundation.layout.FlowRow

/**
 * Ficha do Detetive: a folha de anotações de quem está com o celular (a ficha é secreta, cada jogador usa a sua).
 * Uma linha por carta; tocar troca a marca (✕ descartada, ✓ no envelope, ? suspeita), segurar apaga.
 */
@Composable
fun TelaDetetive(padding: PaddingValues) {
    var ficha by remember { Armazem.estado("jogo.detetive") { FichaDetetive() } }
    var editandoNomes by remember { mutableStateOf(false) }
    var limpando by remember { mutableStateOf(false) }
    var trocandoEdicao by remember { mutableStateOf<EdicaoDetetive?>(null) }
    val c = OdTema.cores
    // Marcas da v0.10.0, uma por jogador ("grupo:linha:coluna"), não valem mais.
    LaunchedEffect(Unit) {
        if (ficha.marcas.keys.any { it.count { ch -> ch == ':' } != 1 }) ficha = ficha.copy(marcas = ficha.marcas.filterKeys { it.count { ch -> ch == ':' } == 1 })
    }

    AtColuna(padding) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            EdicaoDetetive.entries.forEach { ed ->
                AtChip(ed.nome, ficha.edicao == ed, { if (ed != ficha.edicao) { if (ficha.marcas.isEmpty()) ficha = ficha.copy(edicao = ed) else trocandoEdicao = ed } })
            }
        }
        AtAjuda("Toque numa carta para marcar: ✕ descartada (alguém tem), ✓ no envelope, ? suspeita. Segure para apagar. Quando só sobra uma carta sem ✕ no grupo, ela fica em destaque.")

        Column {
            GrupoDetetive.entries.forEach { g ->
                Text(
                    g.nome.uppercase(), style = OdTema.tipografia.uiPequeno.copy(fontWeight = FontWeight.Bold, letterSpacing = OdTema.tipografia.uiPequeno.letterSpacing),
                    color = c.primaria.texto, modifier = Modifier.padding(top = OdEspacos.e3, bottom = OdEspacos.e1),
                )
                ficha.edicao.listas.getValue(g).indices.forEach { linha ->
                    if (editandoNomes) {
                        // O texto fica aqui enquanto se edita: apagar tudo para escrever outro nome não traz o original de volta.
                        key(ficha.edicao, linha) {
                            var texto by remember { mutableStateOf(ficha.nome(g, linha)) }
                            AtCampoTexto(texto, { texto = it; ficha = ficha.renomear(g, linha, it) }, "${g.nome}: ${ficha.edicao.listas.getValue(g)[linha]}", Modifier.fillMaxWidth().padding(vertical = 2.dp))
                        }
                    } else {
                        LinhaFicha(ficha, g, linha) { m -> ficha = ficha.marcar(g, linha, m) }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao(if (editandoNomes) "Pronto" else "Editar nomes", { editandoNomes = !editandoNomes }, icone = if (editandoNomes) OdIcones.Marca else AtIcones.Pencil)
            OdBotao("Limpar", { limpando = true }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Restaurar)
        }
    }
    if (limpando) {
        OdDialogo("Limpar a ficha?", "Apaga todas as marcas para uma partida nova. A edição e os nomes ficam.", "Limpar", {
            ficha = ficha.limpa(); limpando = false
        }, { limpando = false }, destrutivo = true)
    }
    trocandoEdicao?.let { ed ->
        OdDialogo("Trocar para ${ed.nome}?", "As marcas da ficha atual serão apagadas.", "Trocar", {
            ficha = ficha.copy(edicao = ed).limpa(); trocandoEdicao = null
        }, { trocandoEdicao = null })
    }
}

/**
 * Uma carta: o nome (riscado se descartada; em destaque se é a do envelope) e a marca à direita. A linha inteira é
 * o alvo do toque.
 */
@Composable
private fun LinhaFicha(f: FichaDetetive, g: GrupoDetetive, linha: Int, aoMarcar: (MarcaDetetive) -> Unit) {
    val c = OdTema.cores
    val nome = f.nome(g, linha)
    val m = f.marca(g, linha)
    val fora = f.descartada(g, linha)
    val envelope = f.noEnvelope(g, linha)
    val forma = RoundedCornerShape(OdRaios.controle)
    val (fundo, texto) = when (m) {
        MarcaDetetive.Vazia -> c.superficieSutil to c.texto2
        MarcaDetetive.NaoTem -> c.erro.fundo to c.erro.texto
        MarcaDetetive.Tem -> c.sucesso.fundo to c.sucesso.texto
        MarcaDetetive.Talvez -> c.aviso.fundo to c.aviso.texto
    }
    Column {
        Row(
            Modifier.fillMaxWidth().height(48.dp)
                .combinedClickable(role = Role.Button, onClickLabel = "Trocar marca", onLongClickLabel = "Apagar", onLongClick = { aoMarcar(MarcaDetetive.Vazia) }) { aoMarcar(m.proxima()) }
                .semantics(mergeDescendants = true) { contentDescription = "$nome: ${m.descricao}" + if (envelope && m != MarcaDetetive.Tem) ", só sobrou esta" else "" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                nome,
                style = OdTema.tipografia.uiMedio.copy(
                    textDecoration = if (fora) TextDecoration.LineThrough else null,
                    fontWeight = if (envelope) FontWeight.Bold else null,
                ),
                color = when { envelope -> c.sucesso.texto; fora -> c.textoDesabilitado; else -> c.texto },
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = OdEspacos.e2),
            )
            Box(Modifier.width(56.dp).height(38.dp).background(fundo, forma).border(OdMedidas.bordaFina, c.borda, forma), contentAlignment = Alignment.Center) {
                Text(m.simbolo, style = OdTema.tipografia.uiTitulo.copy(fontWeight = FontWeight.Bold), color = texto)
            }
        }
        HorizontalDivider(thickness = OdMedidas.bordaFina, color = c.borda)
    }
}
