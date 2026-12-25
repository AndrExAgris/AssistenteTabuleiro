package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg

import android.content.ClipData
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.rpg.CadeiaNomes
import io.github.andrexagris.assistentetabuleiro.logica.rpg.EstiloNomes
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Ideia
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Ideias
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TipoIdeia
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColunaComAcao
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtVazio
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** Toque que copia um texto (o Android mostra o aviso de copiado). */
@Composable
private fun copiador(): (String) -> Unit {
    val area = LocalClipboard.current
    val escopo = rememberCoroutineScope()
    return { t -> escopo.launch { area.setClipEntry(ClipEntry(ClipData.newPlainText("RPG", t))) } }
}

@Serializable
data class EstadoNomes(val estilo: EstiloNomes = EstiloNomes.Reino, val propria: Boolean = false, val lista: String = "", val nomes: List<String> = emptyList())

@Composable
fun TelaNomes(padding: PaddingValues) {
    var e by remember { Armazem.estado("rpg.nomes") { EstadoNomes() } }
    val copiar = copiador()
    val c = OdTema.cores
    // A cadeia só é montada de novo quando a lista muda.
    val cadeia = remember(e.propria, if (e.propria) e.lista else e.estilo) { CadeiaNomes(if (e.propria) CadeiaNomes.lista(e.lista) else e.estilo.exemplos) }
    AtColunaComAcao(padding, acao = {
        OdBotao(if (e.nomes.isEmpty()) "Gerar nomes" else "Gerar outros", { e = e.copy(nomes = cadeia.gerar(10)) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Refresh, habilitado = cadeia.servem)
    }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            EstiloNomes.entries.forEach { s -> AtChip(s.nome, !e.propria && e.estilo == s, { if (e.propria || e.estilo != s) e = e.copy(estilo = s, propria = false, nomes = CadeiaNomes(s.exemplos).gerar(10)) }) }
            AtChip("Minha lista", e.propria, { if (!e.propria) e = e.copy(propria = true, nomes = emptyList()) })
        }
        if (e.propria) {
            OutlinedTextField(
                e.lista, { e = e.copy(lista = it.take(20_000)) }, Modifier.fillMaxWidth().heightIn(min = 140.dp), label = { Text("Nomes de exemplo") },
                minLines = 4, maxLines = 8, textStyle = OdTema.tipografia.ui,
            )
            AtAjuda(if (cadeia.servem) "Um nome por linha ou separados por vírgula. Quanto mais nomes parecidos entre si, melhor o resultado." else "Cole ou escreva pelo menos ${CadeiaNomes.MINIMO} nomes, um por linha ou separados por vírgula.")
        }
        if (e.nomes.isEmpty()) {
            if (cadeia.servem) AtVazio(AtIcones.AlphabetLatin, "Nomes novos", "Os nomes são inventados na hora, com o som da lista escolhida.")
        } else AtPainel(titulo = "Toque para copiar") {
            Column { e.nomes.forEach { n ->
                Row(Modifier.fillMaxWidth().heightIn(min = OdMedidas.alvoToque).clickable(role = Role.Button, onClickLabel = "Copiar") { copiar(n) }, verticalAlignment = Alignment.CenterVertically) {
                    Text(n, style = OdTema.tipografia.uiSubtitulo, color = c.texto, modifier = Modifier.weight(1f))
                    Icon(AtIcones.Copy, null, Modifier.size(18.dp), tint = c.texto2)
                }
            } }
        }
    }
}

@Serializable
data class EstadoIdeias(val tipo: TipoIdeia = TipoIdeia.Taverna, val ideias: Map<TipoIdeia, Ideia> = emptyMap())

@Composable
fun TelaIdeias(padding: PaddingValues) {
    var e by remember { Armazem.estado("rpg.ideias") { EstadoIdeias() } }
    val copiar = copiador()
    val c = OdTema.cores
    val ideia = e.ideias[e.tipo]
    fun gerar(t: TipoIdeia) { e = e.copy(tipo = t, ideias = e.ideias + (t to Ideias.gerar(t))) }
    AtColunaComAcao(padding, acao = {
        OdBotao(if (ideia == null) "Gerar ideia" else "Outra ideia", { gerar(e.tipo) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Refresh)
    }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            TipoIdeia.entries.forEach { t -> AtChip(t.nome, e.tipo == t, { if (e.tipo != t) { if (t in e.ideias) e = e.copy(tipo = t) else gerar(t) } }) }
        }
        if (ideia == null) AtVazio(AtIcones.Sparkles, "Uma ideia na hora", "Taverna, personagem, clima, tesouro ou um gancho para a aventura, sem sistema de regras.")
        else AtPainel(titulo = ideia.titulo) {
            ideia.linhas.forEach { (rotulo, texto) ->
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(rotulo, style = OdTema.tipografia.uiPequeno, color = c.texto2)
                    Text(texto, style = OdTema.tipografia.ui, color = c.texto)
                }
            }
            OdBotao("Copiar", { copiar(ideia.texto()) }, icone = AtIcones.Copy)
        }
    }
}
