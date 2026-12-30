package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.Chaves
import io.github.andrexagris.assistentetabuleiro.dados.Jogador
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.Roleta
import io.github.andrexagris.assistentetabuleiro.logica.comNovo
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtResultado
import io.github.andrexagris.assistentetabuleiro.ui.kit.CORES_JOGADOR
import io.github.andrexagris.assistentetabuleiro.ui.kit.FolhaJogadores
import io.github.andrexagris.assistentetabuleiro.ui.kit.SeletorGrupo
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable

enum class ModoRoleta(val nome: String) { Jogadores("Jogadores"), Numeros("Números"), Letras("Letras"), Lista("Lista") }

/** Configuração e último resultado da roleta. */
@Serializable
data class EstadoRoleta(
    val modo: ModoRoleta = ModoRoleta.Numeros,
    val de: Int = 1,
    val ate: Int = 10,
    val semRaras: Boolean = false,
    val lista: Int = 0,
    val som: Boolean = true,
    /** Balançar o celular sorteia de novo, com a janela da roleta aberta. */
    val balancar: Boolean = true,
    /** Onde a seta parou (graus), para reabrir do mesmo jeito. */
    val angulo: Float = 0f,
    val resultado: String? = null,
    /** O item sorteado, para destacar o arco dele; null também no que foi salvo antes da v0.17.0. */
    val indice: Int? = null,
    val historico: List<String> = emptyList(),
) {
    fun semResultado() = copy(resultado = null, indice = null)

    /** Apagaram a lista salva [i] nos Sorteios: a escolhida aqui continua a mesma, com o número novo. */
    fun semLista(i: Int) = if (lista > i) copy(lista = lista - 1) else if (lista == i) copy(lista = 0).let { if (modo == ModoRoleta.Lista) it.semResultado() else it } else this
}

const val CHAVE_ROLETA = "roleta"

@Composable
fun rememberEstadoRoleta() = remember { Armazem.estado(CHAVE_ROLETA) { EstadoRoleta() } }

/** Os jogadores da lista como itens da roleta. */
fun itensDosJogadores(jogadores: List<Jogador>) = jogadores.map { ItemRoleta(it.nome, it.cor, it.foto, jogador = true) }

/** Itens que não são jogadores: as cores se alternam, e o último nunca repete a do primeiro, que fica do lado dele. */
private fun itensDeTexto(textos: List<String>) = textos.mapIndexed { k, t ->
    val cores = CORES_JOGADOR.size
    ItemRoleta(t, if (k == textos.lastIndex && k > 0 && k % cores == 0) 3 else k % cores)
}

/** A roleta dentro de Sorteios diversos: o que entra nela e o botão que abre a janela. */
@Composable
internal fun PainelRoleta() {
    var r by rememberEstadoRoleta()
    var salvas by remember { Armazem.estado(Chaves.LISTAS_SALVAS) { ListasSalvas() } }
    val lista by rememberJogadores()
    var editando by remember { mutableStateOf<Int?>(null) }
    var jogadores by remember { mutableStateOf(false) }
    var aberta by rememberSaveable { mutableStateOf(false) }
    val itens = when (r.modo) {
        ModoRoleta.Jogadores -> itensDosJogadores(lista.jogadores)
        ModoRoleta.Numeros -> itensDeTexto(Roleta.numeros(r.de, r.ate))
        ModoRoleta.Letras -> itensDeTexto(Roleta.letras(r.semRaras))
        ModoRoleta.Lista -> itensDeTexto(salvas.listas.getOrNull(r.lista)?.itens.orEmpty())
    }
    val n = itens.size
    val sobra = n > Roleta.MAX_ITENS

    Box(Modifier.fillMaxWidth().heightIn(min = 64.dp), contentAlignment = Alignment.Center) {
        r.resultado?.let { AtResultado(it) } ?: AtAjuda("O sorteado aparece aqui.")
    }
    OdBotao("Abrir a roleta", { aberta = true }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.ChartPie, habilitado = n >= 2 && !sobra)
    AtPainel {
        OdSegmentado(ModoRoleta.entries.map { it to it.nome }, r.modo, { r = r.copy(modo = it).semResultado() }, Modifier.fillMaxWidth())
        when (r.modo) {
            ModoRoleta.Jogadores -> {
                SeletorGrupo()
                AtAjuda(if (n < 2) "A roleta precisa de pelo menos 2 jogadores na lista." else lista.jogadores.joinToString(", ") { it.nome })
                OdBotao("Editar os jogadores", { jogadores = true }, Modifier.fillMaxWidth(), icone = AtIcones.Users)
            }
            ModoRoleta.Numeros -> {
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    AtCampoNumero(r.de, { r = r.copy(de = it ?: 0).semResultado() }, "De", Modifier.weight(1f), negativo = true)
                    AtCampoNumero(r.ate, { r = r.copy(ate = it ?: 0).semResultado() }, "Até", Modifier.weight(1f), negativo = true)
                }
                AtAjuda(
                    when {
                        r.ate < r.de -> "O \"até\" precisa ser maior ou igual ao \"de\"."
                        r.ate.toLong() - r.de + 1 > Roleta.MAX_ITENS -> "No máximo ${Roleta.MAX_ITENS} números."
                        else -> "$n números."
                    },
                )
            }
            ModoRoleta.Letras -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sem K, W, Y, X e Q", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                OdInterruptor(r.semRaras, { r = r.copy(semRaras = it).semResultado() })
            }
            ModoRoleta.Lista -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                    salvas.listas.forEachIndexed { i, l -> AtChip(l.nome, i == r.lista, { r = r.copy(lista = i).semResultado() }, marca = false) }
                    OdBotao("Nova lista", {
                        salvas = salvas.copy(listas = salvas.listas + ListaSalva("Lista ${salvas.listas.size + 1}", emptyList()))
                        r = r.copy(lista = salvas.listas.lastIndex).semResultado(); editando = salvas.listas.lastIndex
                    }, tipo = OdTipoBotao.Terciario, icone = AtIcones.Plus)
                }
                if (salvas.listas.getOrNull(r.lista) != null) OdBotao("Editar a lista", { editando = r.lista }, Modifier.fillMaxWidth(), icone = AtIcones.Pencil)
                AtAjuda(
                    when {
                        n < 2 -> "A roleta precisa de pelo menos 2 itens. Um item por linha na lista."
                        sobra -> "No máximo ${Roleta.MAX_ITENS} itens na roleta."
                        else -> "$n itens. As mesmas listas do sorteio de Lista."
                    },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Som", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                AtAjuda("O \"tec, tec, tec\" da seta passando.")
            }
            OdInterruptor(r.som, { r = r.copy(som = it) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Balançar para sortear", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                AtAjuda("Com a roleta aberta, balançar o celular sorteia de novo.")
            }
            OdInterruptor(r.balancar, { r = r.copy(balancar = it) })
        }
    }
    if (r.historico.size > 1) AtPainel(titulo = "Anteriores") {
        r.historico.drop(1).forEach { Text(it, style = OdTema.tipografia.ui, color = OdTema.cores.texto2) }
    }

    if (aberta && n >= 2 && !sobra) JanelaRoleta(
        itens, giro = r.indice?.takeIf { itens.getOrNull(it)?.nome == r.resultado }?.let { GiroRoleta(r.angulo, it) }, som = r.som, balancar = r.balancar,
        // Salvo já no começo do giro: sair no meio não perde o sorteio.
        aoSortear = { g -> r = r.copy(angulo = g.angulo % 360f, indice = g.indice, resultado = itens[g.indice].nome, historico = r.historico.comNovo(itens[g.indice].nome, 12)) },
        aoFechar = { aberta = false },
    )
    if (jogadores) FolhaJogadores { jogadores = false }
    editando?.let { i ->
        val l = salvas.listas.getOrNull(i) ?: return@let
        var nome by remember(i) { mutableStateOf(l.nome) }
        var itensTexto by remember(i) { mutableStateOf(l.itens.joinToString("\n")) }
        AtDialogo("Editar a lista", "Um item por linha.", "Salvar", {
            val nova = ListaSalva(nome.ifBlank { l.nome }, itensTexto.lines().map { it.trim() }.filter { it.isNotEmpty() })
            salvas = salvas.copy(listas = salvas.listas.mapIndexed { k, x -> if (k == i) nova else x })
            r = r.semResultado(); editando = null
        }, { editando = null }) {
            AtCampoTexto(nome, { nome = it }, "Nome da lista")
            OutlinedTextField(itensTexto, { itensTexto = it }, label = { Text("Itens") }, textStyle = OdTema.tipografia.ui, modifier = Modifier.fillMaxWidth().height(200.dp).padding(top = OdEspacos.e2))
        }
    }
}
