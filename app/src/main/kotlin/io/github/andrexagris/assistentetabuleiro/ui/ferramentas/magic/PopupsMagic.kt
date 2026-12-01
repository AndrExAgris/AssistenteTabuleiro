package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.logica.ContadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CoresDeck
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.toqueSegurar
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao

/**
 * Pop-up grande e centralizado (entre metade e 3/4 da altura da tela), por cima da mesa e sem girar: quem vai mexer
 * pega o celular na mão. "Voltar ao jogo" embaixo; tocar fora ou o Voltar do Android também fecham.
 */
@Composable
fun PopupMesa(titulo: String, aoFechar: () -> Unit, conteudo: @Composable ColumnScope.() -> Unit) {
    val c = OdTema.cores
    BackHandler(onBack = aoFechar)
    BoxWithConstraints(
        Modifier.fillMaxSize().background(c.sobreposicaoModal)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = aoFechar),
        contentAlignment = Alignment.Center,
    ) {
        val forma = RoundedCornerShape(OdRaios.flutuante)
        Column(
            Modifier.width(minOf(maxWidth * 0.94f, 560.dp)).heightIn(min = maxHeight * 0.5f, max = maxHeight * 0.78f)
                .background(c.superficieElevada, forma).border(OdMedidas.bordaFina, c.borda, forma)
                .clickable(remember { MutableInteractionSource() }, indication = null) {}
                .padding(OdEspacos.e4),
            verticalArrangement = Arrangement.spacedBy(OdEspacos.e2),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(titulo, style = OdTema.tipografia.uiTitulo, color = c.texto, modifier = Modifier.weight(1f))
                OdBotaoIcone(OdIcones.Fechar, "Fechar", aoFechar)
            }
            Column(Modifier.weight(1f, fill = true).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1), content = conteudo)
            OdBotao("Voltar ao jogo", aoFechar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario)
        }
    }
}

/** Marcadores do jogador, num pop-up grande. No bloco só aparecem os que têm valor. */
@Composable
fun PopupContadores(i: Int, partida: PartidaMagic, mudar: Atualizar, aoFechar: () -> Unit) {
    val j = partida.jogadores.getOrNull(i) ?: return aoFechar()
    PopupMesa("Marcadores de ${j.nome}", aoFechar) {
        ContadorMagic.entries.forEach { c ->
            val v = partida.valorContador(i, c)
            if (c.sim) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(iconeContador(c), null, Modifier.size(26.dp), tint = OdTema.cores.secundaria.texto)
                    Column(Modifier.weight(1f).padding(start = OdEspacos.e3)) {
                        Text(c.nome, style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto)
                        if (c.unico) AtAjuda("Só um jogador na mesa: dar a este tira de quem tinha.")
                    }
                    OdInterruptor(v > 0, { liga -> mudar { it.mudarContador(i, c, if (liga) 1 else -1) } })
                }
            } else {
                AtLinhaContador(c.nome, v, { novo -> mudar { it.mudarContador(i, c, novo - v) } }, min = 0, icone = iconeContador(c))
            }
        }
    }
}

/**
 * Dano de comandante recebido pelo jogador [i]: um quadrado com a disposição da mesa (os mesmos lugares da tela,
 * vistos com o celular na mão). Cada oponente tem o seu contador no lugar dele; o partner, embaixo, divide o dano
 * daquele oponente em dois contadores. O dano desconta da vida automaticamente.
 */
@Composable
fun PopupDano(i: Int, partida: PartidaMagic, mudar: Atualizar, aoFechar: () -> Unit) {
    val j = partida.jogadores.getOrNull(i) ?: return aoFechar()
    PopupMesa("Dano de comandante em ${j.nome}", aoFechar) {
        AtAjuda("Cada lugar é um oponente, na posição dele na mesa. Tocar muda 1, segurar muda 10. 21 de um mesmo comandante derrota.")
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val lado = minOf(maxWidth, 420.dp)
            Box(Modifier.align(Alignment.Center).size(lado)) {
                lugares(partida.n).forEachIndexed { k, l ->
                    Box(
                        Modifier.absoluteOffset(lado * l.esq, lado * l.topo).size(lado * (l.dir - l.esq), lado * (l.base - l.topo)).padding(2.dp),
                    ) { CelulaDano(i, k, partida, mudar) }
                }
            }
        }
        Text("Partner", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.padding(top = OdEspacos.e2))
        AtAjuda("Marque quem joga com dois comandantes: o dano daquele oponente vira dois contadores.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            partida.jogadores.forEachIndexed { k, o ->
                if (k != i) AtChip(o.nome, j.dano[k]?.partner == true, { mudar { it.alternarPartner(i, k) } })
            }
        }
    }
}

@Composable
private fun CelulaDano(i: Int, k: Int, partida: PartidaMagic, mudar: Atualizar) {
    val o = partida.jogadores[k]
    val forma = RoundedCornerShape(OdRaios.controle)
    val base = CoresDeck.combinacao(o.cores).ordem.map(::corMana)
    val texto = textoDoDeck(o.cores)
    Box(
        Modifier.fillMaxSize().clip(forma)
            .background(if (base.size == 1) Brush.linearGradient(listOf(base[0], base[0])) else Brush.horizontalGradient(base)),
        contentAlignment = Alignment.Center,
    ) {
        if (k == i) {
            Box(Modifier.fillMaxSize().background(OdTema.cores.sobreposicaoModal), contentAlignment = Alignment.Center) {
                Text("${o.nome}\n(recebe o dano)", style = OdTema.tipografia.uiPequeno, color = Color.White, textAlign = TextAlign.Center)
            }
            return@Box
        }
        val d = partida.jogadores[i].dano[k]
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(2.dp)) {
            Text(o.nome, style = OdTema.tipografia.uiPequeno.copy(fontWeight = FontWeight.SemiBold), color = texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1, Alignment.CenterHorizontally), verticalArrangement = Arrangement.Center) {
                if (d?.partner == true) {
                    PassoDano("1", d.a, texto, o.nome + ", comandante 1") { delta -> mudar { it.mudarDano(i, k, delta) } }
                    PassoDano("2", d.b, texto, o.nome + ", comandante 2") { delta -> mudar { it.mudarDano(i, k, delta, segundo = true) } }
                } else {
                    PassoDano(null, d?.a ?: 0, texto, o.nome) { delta -> mudar { it.mudarDano(i, k, delta) } }
                }
            }
        }
    }
}

/** −, valor e + compactos (toque 1, segurar 10). [rotulo]: "1"/"2" no partner. */
@Composable
private fun PassoDano(rotulo: String?, valor: Int, cor: Color, nome: String, mudar: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BotaoRedondo("−", cor, 40.dp, Modifier.toqueSegurar("Tirar dano de $nome", { mudar(-1) }, { mudar(-10) }))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(40.dp)) {
            if (rotulo != null) Text(rotulo, style = OdTema.tipografia.uiPequeno, color = cor)
            Text(valor.toString(), style = OdTema.tipografia.leitura.copy(fontWeight = FontWeight.SemiBold), color = if (valor >= 21) OdTema.cores.erro.texto else cor)
        }
        BotaoRedondo("+", cor, 40.dp, Modifier.toqueSegurar("Dar dano de $nome", { mudar(1) }, { mudar(10) }))
    }
}

@Composable
private fun BotaoRedondo(sinal: String, cor: Color, tamanho: Dp, modifier: Modifier) {
    Box(modifier.size(tamanho).border(1.5.dp, cor.copy(alpha = 0.7f), CircleShape), contentAlignment = Alignment.Center) {
        Text(sinal, style = OdTema.tipografia.uiTitulo, color = cor)
    }
}

