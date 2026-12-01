package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.ContadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CoresDeck
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.textoSobre
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao

/** Painel que cobre o bloco do jogador (já girado para ele), com "Voltar ao jogo" embaixo. */
@Composable
private fun BoxScope.PainelNoBloco(titulo: String, aoVoltar: () -> Unit, conteudo: @Composable ColumnScope.() -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdEspacos.e2)
    Column(
        Modifier.matchParentSize().background(c.superficieElevada, forma).border(OdMedidas.bordaFina, c.borda, forma)
            // Segura os toques para não passarem para o bloco por baixo.
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {})
            .padding(OdEspacos.e2),
    ) {
        Text(titulo, style = OdTema.tipografia.uiSubtitulo, color = c.texto, modifier = Modifier.padding(horizontal = OdEspacos.e1))
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = OdEspacos.e1),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = conteudo,
        )
        OdBotao("Voltar ao jogo", aoVoltar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario)
    }
}

/** Dano de comandante recebido de cada oponente; toggle de partner embaixo divide o dano daquele oponente em dois. */
@Composable
fun BoxScope.PainelDano(i: Int, partida: PartidaMagic, mudar: Atualizar, aoVoltar: () -> Unit) {
    val j = partida.jogadores[i]
    PainelNoBloco("Dano de comandante em ${j.nome}", aoVoltar) {
        AtAjuda("O dano desconta da vida automaticamente. 21 de um mesmo comandante derrota.")
        partida.jogadores.forEachIndexed { k, o ->
            if (k == i) return@forEachIndexed
            val d = j.dano[k]
            if (d?.partner == true) {
                AtLinhaContador("${o.nome} (1)", d.a, { v -> mudar { it.mudarDano(i, k, v - d.a) } }, min = 0, passoSegurar = 10)
                AtLinhaContador("${o.nome} (2)", d.b, { v -> mudar { it.mudarDano(i, k, v - d.b, segundo = true) } }, min = 0, passoSegurar = 10)
            } else {
                val a = d?.a ?: 0
                AtLinhaContador(o.nome, a, { v -> mudar { it.mudarDano(i, k, v - a) } }, min = 0, passoSegurar = 10)
            }
        }
        Text("Partner", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto2, modifier = Modifier.padding(top = OdEspacos.e2))
        partida.jogadores.forEachIndexed { k, o ->
            if (k == i) return@forEachIndexed
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${o.nome} tem dois comandantes", style = OdTema.tipografia.ui, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                OdInterruptor(j.dano[k]?.partner == true, { mudar { it.alternarPartner(i, k) } })
            }
        }
    }
}

/** Todos os contadores do jogador. No bloco só aparecem os que têm valor. */
@Composable
fun BoxScope.PainelContadores(i: Int, partida: PartidaMagic, mudar: Atualizar, aoVoltar: () -> Unit) {
    val j = partida.jogadores[i]
    PainelNoBloco("Contadores de ${j.nome}", aoVoltar) {
        ContadorMagic.entries.forEach { c ->
            val v = partida.valorContador(i, c)
            if (c.sim) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(iconeContador(c), null, Modifier.size(22.dp), tint = OdTema.cores.secundaria.texto)
                    Text(
                        c.nome + if (c.unico) " (só um na mesa)" else "", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto,
                        modifier = Modifier.weight(1f).padding(start = OdEspacos.e3),
                    )
                    OdInterruptor(v > 0, { liga -> mudar { it.mudarContador(i, c, if (liga) 1 else -1) } })
                }
            } else {
                AtLinhaContador(c.nome, v, { novo -> mudar { it.mudarContador(i, c, novo - v) } }, min = 0, icone = iconeContador(c))
            }
        }
    }
}

/** Perfil do jogador: nome (ou puxado da lista da partida) e cores do deck. */
@Composable
fun BoxScope.PainelPerfil(i: Int, partida: PartidaMagic, mudar: Atualizar, aoVoltar: () -> Unit) {
    PainelNoBloco("Perfil", aoVoltar) { EditorPerfil(i, partida, mudar) }
}

@Composable
fun EditorPerfil(i: Int, partida: PartidaMagic, mudar: Atualizar) {
    val j = partida.jogadores[i]
    val lista by rememberJogadores()
    var nome by remember(i) { mutableStateOf(j.nome) }
    Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        OutlinedTextField(
            value = nome, onValueChange = { nome = it; if (it.isNotBlank()) mudar { p -> p.perfil(i, it.trim(), p.jogadores[i].cores) } },
            label = { Text("Nome") }, singleLine = true, textStyle = OdTema.tipografia.ui, modifier = Modifier.fillMaxWidth(),
        )
        if (lista.jogadores.isNotEmpty()) {
            AtAjuda("Da lista de jogadores da partida:")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                lista.jogadores.forEach { lj ->
                    AtChip(lj.nome, j.nome == lj.nome, { nome = lj.nome; mudar { p -> p.perfil(i, lj.nome, p.jogadores[i].cores) } })
                }
            }
        }
        Text("Cores do deck", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            CorMagic.entries.forEach { cor ->
                SimboloMana(cor, cor in j.cores && !(cor == CorMagic.C && j.cores.size > 1)) {
                    mudar { p -> p.perfil(i, p.jogadores[i].nome, CoresDeck.alternar(p.jogadores[i].cores, cor)) }
                }
            }
        }
        Text(CoresDeck.combinacao(j.cores).nome, style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto)
    }
}

/** Símbolo de mana marcável: círculo na cor da mana com a letra. */
@Composable
fun SimboloMana(cor: CorMagic, marcado: Boolean, aoClicar: () -> Unit) {
    val c = OdTema.cores
    val fundo = corMana(cor)
    Box(
        Modifier.size(OdMedidas.alvoToque).clickable(role = Role.Checkbox, onClickLabel = cor.nome, onClick = aoClicar)
            .semantics { contentDescription = cor.nome + if (marcado) ", marcado" else "" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(if (marcado) 42.dp else 34.dp).background(fundo, CircleShape)
                .border(if (marcado) 3.dp else OdMedidas.bordaFina, if (marcado) c.primaria.cor else c.borda, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(cor.letra.toString(), style = OdTema.tipografia.uiMedio.copy(fontWeight = FontWeight.Bold), color = textoSobre(fundo))
        }
    }
}

/** Jogador marcado como derrotado, com opção de desfazer. */
@Composable
fun BoxScope.AvisoDerrota(motivo: String, aoDesfazer: () -> Unit) {
    val c = OdTema.cores
    Column(
        Modifier.matchParentSize().background(c.sobreposicaoModal, RoundedCornerShape(OdEspacos.e2))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {}),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.widthIn(max = 280.dp).background(c.superficieElevada, RoundedCornerShape(OdRaios.flutuante)).padding(OdEspacos.e3)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    Icon(AtIcones.Skull, null, Modifier.size(22.dp), tint = c.erro.texto)
                    Text("Derrotado", style = OdTema.tipografia.uiTitulo, color = c.texto)
                }
                Text(motivo, style = OdTema.tipografia.ui, color = c.texto2, textAlign = TextAlign.Center)
                OdBotao("Desfazer", aoDesfazer, icone = AtIcones.ArrowBackUp)
            }
        }
    }
}

