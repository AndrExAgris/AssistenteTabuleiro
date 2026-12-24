package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.dados

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.ResultadoWod
import io.github.andrexagris.assistentetabuleiro.logica.RolagemWod
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.assistentetabuleiro.logica.TipoWod
import io.github.andrexagris.assistentetabuleiro.logica.WoD
import io.github.andrexagris.assistentetabuleiro.logica.comNovo
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColunaComAcao
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdFamilia
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable

@Serializable
data class EstadoWod(
    val quantos: Int = 5,
    val alvo: Int = WoD.ALVO_PADRAO,
    /** O "crítico": cada 10 rola de novo. Desligado em rolagens sem crítico, como as de dano. */
    val dezRolaDeNovo: Boolean = true,
    /** Cada 1 tira um sucesso. Desligado em dano e absorção (sem falha crítica). */
    val umTiraSucesso: Boolean = true,
    /** Tipo de rolagem escolhido; trocar põe o padrão dele no 10 e no 1. */
    val rolagem: RolagemWod = RolagemWod.Acao,
    val ultima: ResultadoWod? = null,
    val historico: List<ResultadoWod> = emptyList(),
)

/** Parada de d10 do World of Darkness: sucessos a partir do alvo, 1 tira sucesso, 10 rola de novo. */
@Composable
fun TelaWorldOfDarkness(padding: PaddingValues) {
    var e by remember { Armazem.estado("dados.wod") { EstadoWod() } }
    var rolagens by remember { mutableIntStateOf(0) }
    val c = OdTema.cores
    AtColunaComAcao(padding, acao = {
        OdBotao("Rolar ${e.quantos}d10", {
            val novo = WoD.rolar(e.quantos, e.alvo, dezRolaDeNovo = e.dezRolaDeNovo, umTiraSucesso = e.umTiraSucesso)
            e = e.copy(ultima = novo, historico = e.historico.comNovo(novo, 15)); rolagens++
        }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Dice5)
    }) {
        val r = e.ultima
        if (r == null) AtAjuda("Escolha quantos d10 e a dificuldade, e toque em Rolar.")
        else {
            val (familia, icone) = when (r.tipo) {
                TipoWod.SucessoCritico -> c.sucesso to AtIcones.Trophy
                TipoWod.Sucesso -> c.sucesso to OdIcones.Sucesso
                TipoWod.Falha -> c.aviso to OdIcones.Aviso
                TipoWod.FalhaCritica -> c.erro to AtIcones.Skull
            }
            FaixaResultado(familia, icone, r)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                r.dados.forEachIndexed { i, v ->
                    val extra = i >= r.dados.size - r.extras
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.alpha(if (v in 2 until r.alvo) 0.45f else 1f)) { DadoAnimado(10, v, rolagens, i, 56.dp) }
                        val marca = when { v == 1 && r.umTiraSucesso -> "−1"; v == 10 && v >= r.alvo && r.dezRolouDeNovo -> "✓ +dado"; v >= r.alvo -> "✓"; else -> "" }
                        Text(
                            (if (extra) "extra " else "") + marca, style = OdTema.tipografia.uiPequeno,
                            color = when { v == 1 && r.umTiraSucesso -> c.erro.texto; v >= r.alvo -> c.sucesso.texto; else -> c.texto2 },
                        )
                    }
                }
            }
        }
        AtPainel {
            OdSegmentado(
                RolagemWod.entries.map { it to it.nome }, e.rolagem,
                { t -> e = e.copy(rolagem = t, dezRolaDeNovo = t.dezRolaDeNovo, umTiraSucesso = t.umTiraSucesso) }, Modifier.fillMaxWidth(),
            )
            AtLinhaContador("Dados (d10)", e.quantos, { e = e.copy(quantos = it) }, min = 1, max = 30, passoSegurar = 5)
            AtLinhaContador("Dificuldade", e.alvo, { e = e.copy(alvo = it) }, min = 2, max = 10, passoSegurar = 1, descricao = "Sucesso com ${e.alvo} ou mais")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Crítico: 10 rola de novo", style = OdTema.tipografia.uiMedio, color = c.texto)
                    AtAjuda(if (e.dezRolaDeNovo) "Cada 10 ganha um dado extra, que conta normalmente." else "Desligado (dano, por exemplo): o 10 é só um sucesso.")
                }
                OdInterruptor(e.dezRolaDeNovo, { e = e.copy(dezRolaDeNovo = it) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("O 1 tira um sucesso", style = OdTema.tipografia.uiMedio, color = c.texto)
                    AtAjuda(
                        if (e.umTiraSucesso) "Cada 1 cancela um sucesso. Falha crítica: nenhum sucesso e pelo menos um 1."
                        else "Desligado (dano e absorção): o 1 não cancela nada e não há falha crítica.",
                    )
                }
                OdInterruptor(e.umTiraSucesso, { e = e.copy(umTiraSucesso = it) })
            }
            AtAjuda("Sucesso crítico: ${WoD.SUCESSOS_CRITICO} ou mais sucessos. Em dano e absorção o livro não permite falha crítica; se o 1 tira sucesso nelas varia de mesa para mesa, por isso a opção.")
        }
        if (e.historico.size > 1) AtPainel(titulo = "Últimas rolagens") {
            e.historico.drop(1).take(10).forEach { h ->
                Row {
                    Text("${h.dados.size - h.extras}d10 (dif. ${h.alvo}): " + h.dados.joinToString(" "), style = OdTema.tipografia.ui, color = c.texto2, modifier = Modifier.weight(1f))
                    Text("${h.tipo.nome}, ${h.liquido}", style = OdTema.tipografia.uiMedio, color = c.texto)
                }
            }
        }
    }
}

/** Resultado em destaque: estado sempre com ícone e texto, não só cor. */
@Composable
private fun FaixaResultado(f: OdFamilia, icone: androidx.compose.ui.graphics.vector.ImageVector, r: ResultadoWod) {
    val forma = RoundedCornerShape(OdRaios.painel)
    Row(
        Modifier.fillMaxWidth().background(f.fundo, forma).border(OdMedidas.bordaFina, f.cor, forma).padding(OdEspacos.e4)
            .semantics(mergeDescendants = true) { contentDescription = "${r.tipo.nome}: ${r.liquido} sucessos" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3),
    ) {
        Box(Modifier.size(44.dp).background(f.cor, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icone, null, Modifier.size(26.dp), tint = f.sobre)
        }
        Column(Modifier.weight(1f)) {
            Text(r.tipo.nome, style = OdTema.tipografia.uiTitulo, color = OdTema.cores.texto)
            Text("${r.sucessos} sucesso${if (r.sucessos == 1) "" else "s"}, ${r.uns} um${if (r.uns == 1) "" else "s"}" + if (r.extras > 0) ", ${r.extras} extra${if (r.extras == 1) "" else "s"}" else "", style = OdTema.tipografia.ui, color = OdTema.cores.texto2)
        }
        Text(r.liquido.toString(), style = OdTema.tipografia.leituraDestaque, color = OdTema.cores.texto, modifier = Modifier.padding(end = OdEspacos.e1))
    }
}
