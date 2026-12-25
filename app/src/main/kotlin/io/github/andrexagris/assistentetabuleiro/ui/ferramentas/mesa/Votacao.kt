package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa

import io.github.andrexagris.assistentetabuleiro.ui.kit.SeletorGrupo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.TipoVotacao
import io.github.andrexagris.assistentetabuleiro.logica.Votacao
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Etapa da tela de quem está com o celular (não é salva: voltar ao app retoma em "Passe para…"). */
private enum class Passo { Passe, Votando, Confirmado }

@Serializable
data class EstadoVotacao(val votacao: Votacao = Votacao(), val sorteado: Int? = null, /** O grupo já tocou em Revelar. */ val revelado: Boolean = false)

@Composable
fun TelaVotacao(padding: PaddingValues) {
    var e by remember { Armazem.estado("mesa.votacao") { EstadoVotacao() } }
    val v = e.votacao
    when {
        !v.iniciada -> ConfigVotacao(padding, v) { e = EstadoVotacao(it.iniciar()) }
        v.terminou && !e.revelado -> AntesDeRevelar(padding) { e = e.copy(revelado = true) }
        v.terminou -> Revelacao(padding, e, { e = it })
        else -> Rodada(padding, v) { e = e.copy(votacao = it) }
    }
}

@Composable
private fun ConfigVotacao(padding: PaddingValues, v0: Votacao, aoIniciar: (Votacao) -> Unit) {
    val lista by rememberJogadores()
    val nomes = remember { mutableStateListOf<String>().apply { addAll(v0.participantes) } }
    val opcoes = remember { mutableStateListOf<String>().apply { addAll(v0.opcoesPersonalizadas) } }
    var tipo by remember { mutableStateOf(v0.tipo) }
    var emSi by remember { mutableStateOf(v0.votarEmSi) }
    var mostrarQuem by remember { mutableStateOf(v0.mostrarQuem) }
    var novo by remember { mutableStateOf("") }
    var novaOpcao by remember { mutableStateOf("") }
    AtColuna(padding) {
        AtPainel(titulo = "Participantes") {
            SeletorGrupo { g -> nomes.clear(); nomes.addAll(g.jogadores.map { it.nome }.distinct()) }
            nomes.forEachIndexed { i, n ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(n, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                    OdBotaoIcone(OdIcones.Lixeira, "Remover $n", { nomes.removeAt(i) })
                }
            }
            val fora = lista.jogadores.filter { it.nome !in nomes }
            if (fora.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                OdBotao("Todos da lista", { nomes.addAll(fora.map { it.nome }) }, tipo = OdTipoBotao.Terciario)
                fora.forEach { j -> AtChip(j.nome, false, { nomes.add(j.nome) }) }
            }
            val adicionar = { if (novo.isNotBlank() && novo.trim() !in nomes) { nomes.add(novo.trim()); novo = "" } }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                AtCampoTexto(novo, { novo = it }, "Nome", Modifier.weight(1f), aoConcluir = adicionar)
                OdBotao("Adicionar", adicionar, habilitado = novo.isNotBlank() && novo.trim() !in nomes)
            }
        }
        AtPainel(titulo = "Tipo de votação") {
            OdSegmentado(TipoVotacao.entries.map { it to when (it) { TipoVotacao.Pessoa -> "Pessoa"; TipoVotacao.SimNao -> "Sim/não"; TipoVotacao.Opcoes -> "Opções" } }, tipo, { tipo = it }, Modifier.fillMaxWidth())
            when (tipo) {
                TipoVotacao.Pessoa -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pode votar em si mesmo", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                    OdInterruptor(emSi, { emSi = it })
                }
                TipoVotacao.Opcoes -> {
                    opcoes.forEachIndexed { i, o ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(o, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                            OdBotaoIcone(OdIcones.Lixeira, "Remover $o", { opcoes.removeAt(i) })
                        }
                    }
                    val adicionarOpcao = { if (novaOpcao.isNotBlank() && novaOpcao.trim() !in opcoes) { opcoes.add(novaOpcao.trim()); novaOpcao = "" } }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                        AtCampoTexto(novaOpcao, { novaOpcao = it }, "Nova opção", Modifier.weight(1f), aoConcluir = adicionarOpcao)
                        OdBotao("Adicionar", adicionarOpcao, habilitado = novaOpcao.isNotBlank() && novaOpcao.trim() !in opcoes)
                    }
                }
                TipoVotacao.SimNao -> {}
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Mostrar quem votou em quem", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                    AtAjuda("Na revelação. Desligado, só aparece a contagem.")
                }
                OdInterruptor(mostrarQuem, { mostrarQuem = it })
            }
        }
        val podeIniciar = nomes.size >= 2 && (tipo != TipoVotacao.Opcoes || opcoes.size >= 2)
        OdBotao("Começar a votação", {
            aoIniciar(Votacao(nomes.toList(), tipo, emSi, opcoes.toList(), mostrarQuem))
        }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, habilitado = podeIniciar, navega = true)
    }
}

/** Passa o celular de mão em mão. A confirmação é sempre igual, para ninguém deduzir o voto espiando. */
@Composable
private fun Rodada(padding: PaddingValues, v: Votacao, mudar: (Votacao) -> Unit) {
    val quem = v.vezDe ?: return
    var passo by remember { mutableStateOf(Passo.Passe) }
    val c = OdTema.cores
    AtColuna(padding) {
        when (passo) {
            Passo.Passe -> {
                Box(Modifier.fillMaxWidth().height(260.dp).background(c.superficie, RoundedCornerShape(OdRaios.painel)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                        Icon(AtIcones.DeviceMobile, null, Modifier.size(40.dp), tint = c.texto2)
                        Text("Passe para", style = OdTema.tipografia.uiTitulo, color = c.texto2)
                        Text(v.participantes[quem], style = OdTema.tipografia.leituraDestaque, color = c.texto, textAlign = TextAlign.Center)
                    }
                }
                OdBotao("Sou ${v.participantes[quem]}: votar", { passo = Passo.Votando }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario)
                AtAjuda("Votaram ${v.votos.count { it != null }} de ${v.participantes.size}.", Modifier.fillMaxWidth())
                v.restritoA?.let { AtAjuda("Desempate: só entre ${it.joinToString(", ") { o -> v.opcoes()[o] }}.") }
            }
            Passo.Votando -> {
                Text("${v.participantes[quem]}, escolha:", style = OdTema.tipografia.uiTitulo, color = c.texto)
                v.opcoesPara(quem).forEach { o ->
                    OdBotao(v.opcoes()[o], { mudar(v.votar(quem, o)); passo = Passo.Confirmado }, Modifier.fillMaxWidth())
                }
            }
            Passo.Confirmado -> {
                Box(Modifier.fillMaxWidth().height(260.dp).background(c.superficie, RoundedCornerShape(OdRaios.painel)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                        Icon(OdIcones.Sucesso, null, Modifier.size(40.dp), tint = c.texto2)
                        Text("Voto registrado", style = OdTema.tipografia.uiTitulo, color = c.texto)
                    }
                }
                OdBotao("Continuar", { passo = Passo.Passe }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario)
            }
        }
    }
}

/** O último voto não abre o resultado só para quem votou: o celular volta para o meio da mesa antes. */
@Composable
private fun AntesDeRevelar(padding: PaddingValues, aoRevelar: () -> Unit) {
    val c = OdTema.cores
    AtColuna(padding) {
        Box(Modifier.fillMaxWidth().height(260.dp).background(c.superficie, RoundedCornerShape(OdRaios.painel)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                Icon(OdIcones.Sucesso, null, Modifier.size(40.dp), tint = c.texto2)
                Text("Todos votaram", style = OdTema.tipografia.uiTitulo, color = c.texto)
                Text("Ponha o celular no meio da mesa.", style = OdTema.tipografia.ui, color = c.texto2)
            }
        }
        OdBotao("Revelar o resultado", aoRevelar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario)
    }
}

@Composable
private fun Revelacao(padding: PaddingValues, e: EstadoVotacao, mudar: (EstadoVotacao) -> Unit) {
    val v = e.votacao
    val c = OdTema.cores
    val contagem = v.contagem()
    val empatados = v.empatados()
    val total = v.votos.size
    AtColuna(padding) {
        Text("Resultado", style = OdTema.tipografia.uiTitulo, color = c.texto)
        contagem.forEach { (o, n) ->
            val lider = o in empatados
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(v.opcoes()[o], style = OdTema.tipografia.uiMedio, color = c.texto, modifier = Modifier.weight(1f))
                    Text("$n voto${if (n == 1) "" else "s"}", style = OdTema.tipografia.uiMedio, color = if (lider) c.primaria.texto else c.texto2)
                }
                Box(Modifier.fillMaxWidth().height(10.dp).background(c.superficieSutil, RoundedCornerShape(OdRaios.total))) {
                    Box(Modifier.fillMaxWidth(if (total == 0) 0f else n.toFloat() / total).height(10.dp).background(if (lider) c.primaria.cor else c.bordaControle, RoundedCornerShape(OdRaios.total)))
                }
                if (v.mostrarQuem) {
                    val quem = v.votos.indices.filter { v.votos[it] == o }.map { v.participantes[it] }
                    if (quem.isNotEmpty()) AtAjuda("Votaram: " + quem.joinToString(", "))
                }
            }
        }
        if (empatados.size > 1) {
            AtPainel(titulo = "Empate") {
                Text(empatados.joinToString(" e ") { v.opcoes()[it] } + " empataram.", style = OdTema.tipografia.ui, color = c.texto)
                e.sorteado?.let { Text("Sorteado: ${v.opcoes()[it]}", style = OdTema.tipografia.uiSubtitulo, color = c.primaria.texto) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    OdBotao("Votar de novo entre eles", { mudar(EstadoVotacao(v.desempatar())) }, icone = OdIcones.Restaurar)
                    OdBotao("Sortear", { mudar(e.copy(sorteado = empatados.random(Random.Default))) }, icone = AtIcones.ArrowsShuffle)
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Nova votação", { mudar(EstadoVotacao(v.iniciar())) }, tipo = OdTipoBotao.Primario, icone = OdIcones.Restaurar)
            OdBotao("Mudar participantes", { mudar(EstadoVotacao(v.encerrar())) }, icone = OdIcones.Configuracoes, navega = true)
        }
    }
}

