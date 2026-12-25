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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.logica.ContadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.girado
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
 * Pop-up grande e centralizado, por cima da mesa. [graus] gira o pop-up para o lado de quem tocou (o mesmo giro do
 * bloco dele): de lado, ele fica em paisagem e ocupa quase toda a altura; de pé, entre metade e 3/4 da tela.
 * "Voltar ao jogo" embaixo; tocar fora ou o Voltar do Android também fecham. Com [rolar] falso o conteúdo não rola
 * e recebe uma altura fixa (para quem precisa saber o espaço que tem).
 */
@Composable
fun PopupMesa(titulo: String, aoFechar: () -> Unit, graus: Int = 0, rolar: Boolean = true, compacto: Boolean = false, conteudo: @Composable ColumnScope.() -> Unit) {
    val c = OdTema.cores
    BackHandler(onBack = aoFechar)
    Box(
        Modifier.fillMaxSize().background(c.sobreposicaoModal)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = aoFechar),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().girado(graus), contentAlignment = Alignment.Center) {
            val forma = RoundedCornerShape(OdRaios.flutuante)
            val paisagem = maxWidth > maxHeight
            // Compacto (dano, mana): uns 60% da tela, para a mesa continuar aparecendo em volta.
            val tamanho = when {
                paisagem && compacto -> Modifier.width(minOf(maxOf(maxWidth * 0.66f, 460.dp), maxWidth * 0.94f, 640.dp)).height(maxHeight * 0.86f)
                paisagem -> Modifier.width(minOf(maxWidth * 0.94f, 820.dp)).height(maxHeight * 0.92f)
                compacto -> Modifier.width(minOf(maxWidth * 0.92f, 480.dp)).heightIn(max = maxHeight * 0.6f)
                else -> Modifier.width(minOf(maxWidth * 0.94f, 560.dp)).heightIn(min = maxHeight * 0.5f, max = maxHeight * 0.78f)
            }
            Column(
                tamanho.background(c.superficieElevada, forma).border(OdMedidas.bordaFina, c.borda, forma)
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .padding(if (paisagem) OdEspacos.e3 else OdEspacos.e4),
                verticalArrangement = Arrangement.spacedBy(OdEspacos.e2),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(titulo, style = OdTema.tipografia.uiTitulo, color = c.texto, modifier = Modifier.weight(1f))
                    OdBotaoIcone(OdIcones.Fechar, "Fechar", aoFechar)
                }
                Column(
                    Modifier.weight(1f, fill = true).fillMaxWidth().then(if (rolar) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(OdEspacos.e1), content = conteudo,
                )
                OdBotao("Voltar ao jogo", aoFechar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario)
            }
        }
    }
}

/** Perfil do jogador: nome, cores do deck e aparência do bloco. De pé, porque o teclado do Android não gira. */
@Composable
fun PopupPerfil(i: Int, partida: PartidaMagic, mudar: Atualizar, aoFechar: () -> Unit) {
    val j = partida.jogadores.getOrNull(i) ?: return aoFechar()
    PopupMesa("Perfil de ${j.nome}", aoFechar) { EditorPerfil(i, partida, mudar, previa = true) }
}

/** Marcadores do jogador, num pop-up grande. No bloco só aparecem os que têm valor. */
@Composable
fun PopupContadores(i: Int, partida: PartidaMagic, mudar: Atualizar, aoFechar: () -> Unit) {
    val j = partida.jogadores.getOrNull(i) ?: return aoFechar()
    val graus = lugares(partida.n)[i].graus
    // Em paisagem, duas colunas: os marcadores cabem sem rolar.
    val porLinha = if (graus % 180 != 0) 2 else 1
    PopupMesa("Marcadores de ${j.nome}", aoFechar, graus) {
        if (partida.extras.monarca || partida.extras.iniciativa) {
            // Um só na mesa: ligar aqui tira de quem tinha.
            fun deQuem(k: Int?) = when (k) { null -> "Com ninguém."; i -> "Com este jogador."; else -> "Com ${partida.jogadores.getOrNull(k)?.nome}." }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e4)) {
                if (partida.extras.monarca) Column {
                    AtChip("Monarca", partida.ehMonarca(i), { mudar { it.passarMonarca(i) } })
                    AtAjuda(deQuem(partida.monarca))
                }
                if (partida.extras.iniciativa) Column {
                    AtChip("Iniciativa", partida.temIniciativa(i), { mudar { it.passarIniciativa(i) } })
                    AtAjuda(deQuem(partida.iniciativa))
                }
            }
        }
        partida.marcadoresEmUso.chunked(porLinha).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e4)) {
                linha.forEach { c -> Box(Modifier.weight(1f)) { LinhaMarcador(i, c, partida, mudar) } }
                if (linha.size < porLinha) Box(Modifier.weight(1f)) {}
            }
        }
    }
}

@Composable
private fun LinhaMarcador(i: Int, c: ContadorMagic, partida: PartidaMagic, mudar: Atualizar) {
    val v = partida.valorContador(i, c)
    AtLinhaContador(c.nome, v, { novo -> mudar { it.mudarContador(i, c, novo - v) } }, min = 0, icone = iconeContador(c))
}

/**
 * Dano de comandante recebido pelo jogador [i]: a mesa desenhada como se vê do lugar dele (o pop-up gira para o seu
 * lado e os lugares giram junto, então cada oponente aparece onde está sentado). Do lado, em paisagem, a mesa ocupa
 * a altura toda e o partner fica numa coluna à direita. O dano desconta da vida automaticamente.
 */
@Composable
fun PopupDano(i: Int, partida: PartidaMagic, mudar: Atualizar, aoFechar: () -> Unit) {
    val j = partida.jogadores.getOrNull(i) ?: return aoFechar()
    val graus = lugares(partida.n)[i].graus
    val paisagem = graus % 180 != 0
    PopupMesa("Dano de comandante em ${j.nome}", aoFechar, graus, rolar = !paisagem, compacto = true) {
        if (paisagem) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) { MesaDano(i, partida, mudar, graus, maxWidth, maxHeight) }
                Column(Modifier.width(150.dp).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Partner(i, partida, mudar)
                }
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val lado = minOf(maxWidth, 420.dp)
                Box(Modifier.align(Alignment.Center)) { MesaDano(i, partida, mudar, graus, lado, lado) }
            }
            Partner(i, partida, mudar)
        }
    }
}

/** Os lugares da mesa num retângulo [largura] × [altura], vistos por quem está no lugar girado [graus]. */
@Composable
private fun MesaDano(i: Int, partida: PartidaMagic, mudar: Atualizar, graus: Int, largura: Dp, altura: Dp) {
    Box(Modifier.size(largura, altura)) {
        lugares(partida.n).forEachIndexed { k, l ->
            val v = l.vistoDe(graus)
            Box(
                Modifier.absoluteOffset(largura * v.esq, altura * v.topo).size(largura * (v.dir - v.esq), altura * (v.base - v.topo)).padding(2.dp),
            ) { CelulaDano(i, k, partida, mudar) }
        }
    }
}

@Composable
private fun Partner(i: Int, partida: PartidaMagic, mudar: Atualizar) {
    val j = partida.jogadores[i]
    // Um embaixo do outro, para ocupar pouco espaço; ligado fica laranja (sem marca).
    Text("Partner", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
    partida.jogadores.forEachIndexed { k, o ->
        AtChip(o.nome, j.dano[k]?.partner == true, { mudar { it.alternarPartner(i, k) } }, Modifier.fillMaxWidth(), marca = false)
    }
}

@Composable
private fun CelulaDano(i: Int, k: Int, partida: PartidaMagic, mudar: Atualizar) {
    val o = partida.jogadores[k]
    val forma = RoundedCornerShape(OdRaios.controle)
    val fundo = rememberFundo(o, k)
    val texto = corTexto(o)
    // Contorno no tom oposto, como no bloco: legível mesmo com texto branco sobre fundo claro.
    val contorno = corContorno(o)
    Box(Modifier.fillMaxSize().clip(forma), contentAlignment = Alignment.Center) {
        FundoJogador(fundo)
        val d = partida.jogadores[i].dano[k]
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(2.dp)) {
            // O próprio lugar também conta: alguém pode roubar o comandante do jogador e atacar com ele.
            TextoContornado(
                if (k == i) "O próprio" else o.nome, OdTema.tipografia.uiPequeno.copy(fontWeight = FontWeight.SemiBold), texto, contorno,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1, Alignment.CenterHorizontally), verticalArrangement = Arrangement.Center) {
                if (d?.partner == true) {
                    PassoDano("1", d.a, texto, contorno, o.nome + ", comandante 1") { delta -> mudar { it.mudarDano(i, k, delta) } }
                    PassoDano("2", d.b, texto, contorno, o.nome + ", comandante 2") { delta -> mudar { it.mudarDano(i, k, delta, segundo = true) } }
                } else {
                    PassoDano(null, d?.a ?: 0, texto, contorno, o.nome) { delta -> mudar { it.mudarDano(i, k, delta) } }
                }
            }
        }
    }
}

/** −, valor e + compactos (toque 1, segurar 10). [rotulo]: "1"/"2" no partner. */
@Composable
private fun PassoDano(rotulo: String?, valor: Int, cor: Color, contorno: Color, nome: String, mudar: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BotaoRedondo("−", cor, contorno, 40.dp, Modifier.toqueSegurar("Tirar dano de $nome", { mudar(-1) }, { mudar(-10) }))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(40.dp)) {
            if (rotulo != null) TextoContornado(rotulo, OdTema.tipografia.uiPequeno, cor, contorno)
            TextoContornado(valor.toString(), OdTema.tipografia.leitura.copy(fontWeight = FontWeight.SemiBold), if (valor >= 21) OdTema.cores.erro.texto else cor, contorno)
        }
        BotaoRedondo("+", cor, contorno, 40.dp, Modifier.toqueSegurar("Dar dano de $nome", { mudar(1) }, { mudar(10) }))
    }
}

/** Botão redondo de − ou +: aro na cor do texto entre dois fios do contorno, e o sinal contornado. */
@Composable
private fun BotaoRedondo(sinal: String, cor: Color, contorno: Color, tamanho: Dp, modifier: Modifier) {
    Box(
        modifier.size(tamanho).border(1.dp, contorno, CircleShape).padding(1.dp).border(2.dp, cor, CircleShape).padding(2.dp).border(1.dp, contorno, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        TextoContornado(sinal, OdTema.tipografia.uiTitulo.copy(fontWeight = FontWeight.SemiBold), cor, contorno)
    }
}

/**
 * Mana flutuando no pool de um jogador. Gira para o lado dele, como os marcadores: cada um acompanha o seu, e dá para
 * deixar dois abertos um depois do outro numa pilha complicada.
 */
@Composable
fun PopupMana(i: Int, partida: PartidaMagic, mudar: Atualizar, aoFechar: () -> Unit) {
    val j = partida.jogadores.getOrNull(i) ?: return aoFechar()
    val graus = lugares(partida.n)[i].graus
    val porLinha = if (graus % 180 != 0) 2 else 1
    PopupMesa("Mana de ${j.nome}", aoFechar, graus, compacto = true) {
        CorMagic.entries.withIndex().chunked(porLinha).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e4)) {
                linha.forEach { (k, cor) ->
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        SimboloMana(cor, true) {}
                        val v = j.mana.getOrElse(k) { 0 }
                        AtLinhaContador(cor.nome, v, { novo -> mudar { it.mudarMana(i, k, novo - v) } }, Modifier.weight(1f), min = 0, mostrarTitulo = porLinha == 1)
                    }
                }
                if (linha.size < porLinha) Box(Modifier.weight(1f)) {}
            }
        }
        OdBotao("Esvaziar o pool", { mudar { it.esvaziarMana(i) } }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Terciario, habilitado = j.mana.any { it > 0 })
    }
}
