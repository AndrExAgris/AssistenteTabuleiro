package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Combatente
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Iniciativa
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtBotaoPasso
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColunaComAcao
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtVazio
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao

const val CHAVE_INICIATIVA = "rpg.iniciativa"

/** Ordem de iniciativa: quem entra vai para o lugar do seu valor; o botão grande passa a vez e conta as rodadas. */
@Composable
fun TelaIniciativa(padding: PaddingValues) {
    var combate by remember { Armazem.estado(CHAVE_INICIATIVA) { Iniciativa() } }
    var editando by remember { mutableStateOf<Long?>(null) }
    var movendo by remember { mutableStateOf(false) }
    var recomecando by remember { mutableStateOf(false) }
    val c = OdTema.cores

    AtColunaComAcao(padding, acao = {
        // Preso embaixo: com muita gente na lista, quem está na vez pode estar fora da tela.
        if (combate.emCurso) Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text("Rodada ${combate.rodada}", style = OdTema.tipografia.uiPequeno, color = c.texto2)
            Text("Vez de ${combate.combatentes.firstOrNull { it.id == combate.vez }?.nome.orEmpty()}", style = OdTema.tipografia.uiTitulo, color = c.texto)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalAlignment = Alignment.CenterVertically) {
            OdBotaoIcone(AtIcones.ArrowBackUp, "Desfazer", { combate = combate.desfazer() }, habilitado = combate.anteriores.isNotEmpty())
            OdBotao(
                if (combate.emCurso) "Próximo turno" else "Começar o combate", { combate = combate.proximo() }, Modifier.weight(1f),
                tipo = OdTipoBotao.Primario, icone = if (combate.emCurso) OdIcones.Seta else AtIcones.Sword, habilitado = combate.combatentes.isNotEmpty(),
            )
        }
    }) {
        if (combate.combatentes.isEmpty()) AtVazio(AtIcones.Sword, "Quem está no combate?", "Escreva o nome e o valor de iniciativa. A lista se ordena sozinha, do maior para o menor. A vida é opcional.")
        Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            combate.combatentes.forEachIndexed { i, x ->
                LinhaCombatente(
                    x, daVez = x.id == combate.vez, movendo, primeiro = i == 0, ultimo = i == combate.combatentes.lastIndex,
                    aoAbrir = { editando = x.id }, aoMudarVida = { combate = combate.mudarVida(x.id, it) }, aoMover = { combate = combate.mover(x.id, it) },
                )
            }
        }
        if (combate.combatentes.size > 1 || movendo) FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao(if (movendo) "Pronto" else "Reordenar", { movendo = !movendo }, icone = if (movendo) OdIcones.Marca else AtIcones.ArrowsDownUp)
            if (!movendo) OdBotao("Recomeçar", { recomecando = true }, icone = OdIcones.Restaurar)
        }
        if (!movendo) NovoCombatente { n, v, vida -> combate = combate.com(n, v, vida) }
    }

    combate.combatentes.firstOrNull { it.id == editando }?.let { x ->
        EditarCombatente(
            x, aoSalvar = { combate = combate.editar(it); editando = null },
            aoRemover = { combate = combate.sem(x.id); editando = null }, aoFechar = { editando = null },
        )
    }
    if (recomecando) AtDialogo("Recomeçar o combate?", null, "Mesmos combatentes", { combate = combate.recomecar(); recomecando = false }, { recomecando = false }) {
        Text("A contagem volta ao começo, a vida volta ao valor inicial e as condições saem. O Desfazer traz tudo de volta.", style = OdTema.tipografia.ui, color = c.texto2)
        OdBotao("Esvaziar a lista", { combate = combate.esvaziar(); recomecando = false }, Modifier.fillMaxWidth(), icone = OdIcones.Lixeira)
    }
}

@Composable
private fun LinhaCombatente(
    x: Combatente, daVez: Boolean, movendo: Boolean, primeiro: Boolean, ultimo: Boolean,
    aoAbrir: () -> Unit, aoMudarVida: (Int) -> Unit, aoMover: (Int) -> Unit,
) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.painel)
    Row(
        Modifier.fillMaxWidth().clip(forma).background(if (daVez) c.primaria.fundo else c.superficie)
            .border(if (daVez) 2.dp else OdMedidas.bordaFina, if (daVez) c.primaria.cor else c.borda, forma).padding(end = OdEspacos.e1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "Editar", onClick = aoAbrir).heightIn(min = 60.dp).padding(horizontal = OdEspacos.e3, vertical = OdEspacos.e2)
                .semantics(mergeDescendants = true) { if (daVez) stateDescription = "É a vez" },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3),
        ) {
            Text(x.valor.toString().replace('-', '−'), style = OdTema.tipografia.uiTitulo, color = if (daVez) c.primaria.fundoTexto else c.texto2, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 32.dp))
            Column(Modifier.weight(1f)) {
                Text(x.nome, style = OdTema.tipografia.uiMedio.copy(textDecoration = if (x.caido) TextDecoration.LineThrough else null), color = if (x.caido) c.texto2 else c.texto)
                if (x.condicoes.isNotEmpty()) Text(x.condicoes.joinToString(", "), style = OdTema.tipografia.uiPequeno, color = c.aviso.texto)
            }
        }
        if (movendo) {
            AtBotaoPasso(AtIcones.ChevronUp, "Subir ${x.nome}", { aoMover(-1) }, habilitado = !primeiro)
            AtBotaoPasso(AtIcones.ChevronDown, "Descer ${x.nome}", { aoMover(1) }, habilitado = !ultimo)
        } else if (x.vida != null) {
            AtBotaoPasso(AtIcones.Minus, "Tirar vida de ${x.nome}", { aoMudarVida(-1) }, aoSegurar = { aoMudarVida(-10) }, habilitado = x.vida > 0)
            Column(Modifier.widthIn(min = 40.dp).semantics(mergeDescendants = true) { contentDescription = "Vida ${x.vida}" }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(x.vida.toString(), style = OdTema.tipografia.uiSubtitulo, color = if (x.caido) c.erro.texto else c.texto)
                if (x.vidaMaxima != null) Text("de ${x.vidaMaxima}", style = OdTema.tipografia.uiPequeno, color = c.texto2)
            }
            AtBotaoPasso(AtIcones.Plus, "Dar vida a ${x.nome}", { aoMudarVida(1) }, aoSegurar = { aoMudarVida(10) })
        }
    }
}

@Composable
private fun NovoCombatente(aoAdicionar: (String, Int, Int?) -> Unit) {
    var nome by remember { mutableStateOf("") }
    var valor by remember { mutableStateOf<Int?>(null) }
    var vida by remember { mutableStateOf<Int?>(null) }
    fun adicionar() {
        if (nome.isBlank()) return
        aoAdicionar(nome.take(30), valor ?: 0, vida)
        nome = ""; valor = null; vida = null
    }
    AtPainel(titulo = "Adicionar") {
        AtCampoTexto(nome, { nome = it.take(30) }, "Nome", aoConcluir = ::adicionar)
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AtCampoNumero(valor, { valor = it }, "Iniciativa", Modifier.weight(1f), negativo = true)
            AtCampoNumero(vida, { vida = it }, "Vida", Modifier.weight(1f))
        }
        OdBotao("Adicionar", ::adicionar, Modifier.fillMaxWidth(), icone = AtIcones.Plus, habilitado = nome.isNotBlank())
    }
}

@Composable
private fun EditarCombatente(x: Combatente, aoSalvar: (Combatente) -> Unit, aoRemover: () -> Unit, aoFechar: () -> Unit) {
    var nome by remember(x.id) { mutableStateOf(x.nome) }
    var valor by remember(x.id) { mutableStateOf<Int?>(x.valor) }
    var vida by remember(x.id) { mutableStateOf(x.vida) }
    var condicao by remember(x.id) { mutableStateOf("") }
    var condicoes by remember(x.id) { mutableStateOf(x.condicoes) }
    fun alternar(k: String) { condicoes = if (k in condicoes) condicoes - k else condicoes + k }
    fun marcarPropria() { condicao.trim().let { if (it.isNotEmpty() && it !in condicoes) condicoes = condicoes + it }; condicao = "" }
    AtDialogo("Editar ${x.nome}", null, "Salvar", {
        marcarPropria()
        // Vida digitada acima da inicial passa a ser a inicial.
        val maxima = if (vida == null) null else maxOf(vida!!, x.vidaMaxima ?: 0)
        aoSalvar(x.copy(nome = nome.trim().ifEmpty { x.nome }, valor = valor ?: 0, vida = vida, vidaMaxima = maxima, condicoes = condicoes))
    }, aoFechar) {
        AtCampoTexto(nome, { nome = it.take(30) }, "Nome")
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AtCampoNumero(valor, { valor = it }, "Iniciativa", Modifier.weight(1f), negativo = true)
            AtCampoNumero(vida, { vida = it }, "Vida", Modifier.weight(1f))
        }
        Text("Condições", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            (Iniciativa.CONDICOES + (x.condicoes + condicoes).distinct().filter { it !in Iniciativa.CONDICOES }).forEach { k -> AtChip(k, k in condicoes, { alternar(k) }) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            AtCampoTexto(condicao, { condicao = it.take(24) }, "Outra condição", Modifier.weight(1f), aoConcluir = ::marcarPropria)
            OdBotaoIcone(AtIcones.Plus, "Adicionar condição", ::marcarPropria, habilitado = condicao.isNotBlank())
        }
        OdBotao("Tirar do combate", aoRemover, Modifier.fillMaxWidth(), icone = OdIcones.Lixeira)
    }
}
