package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares

import io.github.andrexagris.assistentetabuleiro.ui.telas.LocalToasts
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtBolinha
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtVazio
import io.github.andrexagris.assistentetabuleiro.ui.kit.SeletorCor
import io.github.andrexagris.assistentetabuleiro.ui.kit.corJogador
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable

/** Ícones que a pessoa pode escolher para um contador. */
val iconesContador: List<Pair<String, ImageVector>> = listOf(
    "Estrela" to AtIcones.Star, "Coração" to AtIcones.Heart, "Moeda" to AtIcones.Coin, "Raio" to AtIcones.Bolt,
    "Escudo" to AtIcones.Shield, "Espada" to AtIcones.Sword, "Gota" to AtIcones.Droplet, "Coroa" to AtIcones.Crown,
    "Bandeira" to AtIcones.Flag, "Diamante" to AtIcones.Diamond, "Folha" to AtIcones.Leaf, "Caveira" to AtIcones.Skull,
)

/**
 * Um contador livre. [jogador] null = contador da mesa inteira; com id, é de um jogador da lista da partida.
 * Um "modelo" criado para todos os jogadores vira um contador por jogador, com o mesmo [grupo].
 */
@Serializable
data class ContadorLivre(
    val id: Long,
    val nome: String,
    val icone: Int = 0,
    val cor: Int = 0,
    val jogador: Long? = null,
    val valor: Int = 0,
    val inicial: Int = 0,
    val min: Int? = null,
    val max: Int? = null,
) {
    fun limitar(v: Int) = v.let { if (min != null) maxOf(min, it) else it }.let { if (max != null) minOf(max, it) else it }
}

@Serializable
data class EstadoContadores(val contadores: List<ContadorLivre> = emptyList(), val proximoId: Long = 1)

@Composable
fun TelaContadoresLivres(padding: PaddingValues) {
    var estado by remember { Armazem.estado("placar.contadores") { EstadoContadores() } }
    val lista by rememberJogadores()
    var criando by remember { mutableStateOf(false) }
    var editando by remember { mutableStateOf<ContadorLivre?>(null) }
    var zerarTudo by remember { mutableStateOf(false) }
    val toasts = LocalToasts.current
    /** Avisa e deixa voltar atrás: um esbarrão não pode custar a contagem da partida. */
    fun comVolta(aviso: String, novo: EstadoContadores) {
        val antes = estado
        estado = novo
        toasts?.mostrar(aviso, acao = "Desfazer", aoAgir = { estado = antes })
    }
    fun trocar(c: ContadorLivre) { estado = estado.copy(contadores = estado.contadores.map { if (it.id == c.id) c else it }) }

    AtColuna(padding) {
        if (estado.contadores.isEmpty()) {
            AtVazio(AtIcones.Numbers, "Nenhum contador", "Crie contadores da mesa ou um para cada jogador da lista da partida.", "Criar contador") { criando = true }
        } else {
            val daMesa = estado.contadores.filter { it.jogador == null }
            if (daMesa.isNotEmpty()) AtPainel(titulo = "Mesa") { daMesa.forEach { LinhaContador(it, ::trocar) { editando = it } } }
            lista.jogadores.forEach { j ->
                val doJogador = estado.contadores.filter { it.jogador == j.id }
                if (doJogador.isNotEmpty()) AtPainel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                        AtBolinha(corJogador(j.cor))
                        Text(j.nome, style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto)
                    }
                    doJogador.forEach { LinhaContador(it, ::trocar) { editando = it } }
                }
            }
            val orfaos = estado.contadores.filter { c -> c.jogador != null && lista.jogadores.none { it.id == c.jogador } }
            if (orfaos.isNotEmpty()) AtPainel(titulo = "Jogadores que saíram da lista") { orfaos.forEach { LinhaContador(it, ::trocar) { editando = it } } }
            AtAjuda("Toque para mudar 1, segure para mudar 10. Toque no nome para editar, zerar ou apagar.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                OdBotao("Criar contador", { criando = true }, tipo = OdTipoBotao.Primario, icone = AtIcones.Plus)
                OdBotao("Zerar tudo", { zerarTudo = true }, icone = OdIcones.Restaurar)
            }
        }
    }
    if (criando) DialogoCriar(lista.jogadores.isNotEmpty(), aoFechar = { criando = false }) { modelo, paraCada ->
        var id = estado.proximoId
        val novos = if (paraCada) lista.jogadores.map { j -> modelo.copy(id = id++, jogador = j.id, cor = j.cor) } else listOf(modelo.copy(id = id++))
        estado = estado.copy(contadores = estado.contadores + novos, proximoId = id)
        criando = false
    }
    editando?.let { c ->
        DialogoEditar(c, aoFechar = { editando = null }, aoSalvar = { trocar(it); editando = null }, aoApagar = {
            comVolta("${c.nome} apagado.", estado.copy(contadores = estado.contadores.filterNot { it.id == c.id })); editando = null
        })
    }
    if (zerarTudo) OdDialogo(
        "Zerar todos os contadores?", "Cada contador volta ao valor inicial.", "Zerar",
        { comVolta("Contadores zerados.", estado.copy(contadores = estado.contadores.map { it.copy(valor = it.inicial) })); zerarTudo = false }, { zerarTudo = false },
        icone = OdIcones.Restaurar,
    )
}

@Composable
private fun LinhaContador(c: ContadorLivre, trocar: (ContadorLivre) -> Unit, aoEditar: () -> Unit) {
    AtLinhaContador(
        c.nome, c.valor, { trocar(c.copy(valor = c.limitar(it))) },
        descricao = listOfNotNull(c.min?.let { "mín. $it" }, c.max?.let { "máx. $it" }).joinToString(", ").ifEmpty { null },
        min = c.min, max = c.max, icone = iconesContador.getOrNull(c.icone)?.second, corIcone = corJogador(c.cor),
        aoClicarTitulo = aoEditar,
    )
}

@Composable
private fun DialogoCriar(temJogadores: Boolean, aoFechar: () -> Unit, aoCriar: (ContadorLivre, Boolean) -> Unit) {
    var c by remember { mutableStateOf(ContadorLivre(0, "")) }
    var paraCada by remember { mutableStateOf(temJogadores) }
    AtDialogo("Criar contador", null, "Criar", { aoCriar(c.copy(nome = c.nome.ifBlank { "Contador" }, valor = c.limitar(c.inicial)), paraCada) }, aoFechar) {
        if (temJogadores) OdSegmentado(listOf(true to "Um por jogador", false to "Da mesa"), paraCada, { paraCada = it }, Modifier.fillMaxWidth().padding(bottom = OdEspacos.e2))
        else AtAjuda("A lista de jogadores da partida está vazia: o contador será da mesa.")
        CamposContador(c, mostrarCor = !paraCada) { c = it }
    }
}

@Composable
private fun DialogoEditar(c0: ContadorLivre, aoFechar: () -> Unit, aoSalvar: (ContadorLivre) -> Unit, aoApagar: () -> Unit) {
    var c by remember { mutableStateOf(c0) }
    AtDialogo("Editar ${c0.nome}", null, "Salvar", { aoSalvar(c.copy(nome = c.nome.ifBlank { c0.nome }, valor = c.limitar(c.valor))) }, aoFechar) {
        CamposContador(c, mostrarCor = true) { c = it }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), modifier = Modifier.padding(top = OdEspacos.e2)) {
            OdBotao("Zerar", { c = c.copy(valor = c.inicial) }, icone = OdIcones.Restaurar)
            OdBotao("Apagar", aoApagar, tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
        }
    }
}

@Composable
private fun CamposContador(c: ContadorLivre, mostrarCor: Boolean, mudar: (ContadorLivre) -> Unit) {
    androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        AtCampoTexto(c.nome, { mudar(c.copy(nome = it)) }, "Nome")
        Text("Ícone", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
        FlowRow {
            iconesContador.forEachIndexed { i, (nome, icone) ->
                Box(
                    Modifier.size(OdMedidas.alvoToque).clickable(role = Role.RadioButton, onClickLabel = nome) { mudar(c.copy(icone = i)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icone, nome, Modifier.size(if (c.icone == i) 28.dp else 20.dp), tint = if (c.icone == i) OdTema.cores.primaria.texto else OdTema.cores.texto2)
                }
            }
        }
        if (mostrarCor) {
            Text("Cor", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
            SeletorCor(c.cor) { mudar(c.copy(cor = it)) }
        }
        AtCampoNumero(c.inicial, { mudar(c.copy(inicial = it ?: 0)) }, "Valor inicial", Modifier.fillMaxWidth(), negativo = true)
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AtCampoNumero(c.min, { mudar(c.copy(min = it)) }, "Mínimo", Modifier.weight(1f), negativo = true)
            AtCampoNumero(c.max, { mudar(c.copy(max = it)) }, "Máximo", Modifier.weight(1f), negativo = true)
        }
    }
}
