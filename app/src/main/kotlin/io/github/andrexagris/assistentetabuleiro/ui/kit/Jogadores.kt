package io.github.andrexagris.assistentetabuleiro.ui.kit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Jogador
import io.github.andrexagris.assistentetabuleiro.dados.ListaJogadores
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdFolhaInferior
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao

/**
 * Editor da lista de jogadores da partida: adicionar, renomear, trocar a cor, mudar a ordem e remover.
 * A ordem da lista é a ordem em que estão sentados.
 */
@Composable
fun EditorJogadores(lista: ListaJogadores, aoMudar: (ListaJogadores) -> Unit, modifier: Modifier = Modifier) {
    var escolhendoCor by remember { mutableStateOf<Long?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        if (lista.jogadores.isEmpty()) AtAjuda("Nenhum jogador ainda. A lista vale para todas as ferramentas e fica salva.")
        lista.jogadores.forEachIndexed { i, j ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                Row(
                    Modifier.size(OdMedidas.alvoToque).clickable(role = Role.Button, onClickLabel = "Trocar a cor de ${j.nome}") {
                        escolhendoCor = if (escolhendoCor == j.id) null else j.id
                    },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) { AtBolinha(corJogador(j.cor), tamanho = 24.dp) }
                var nome by remember(j.id) { mutableStateOf(j.nome) }
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it; if (it.isNotBlank()) aoMudar(lista.trocar(j.copy(nome = it.trim()))) },
                    singleLine = true, textStyle = OdTema.tipografia.ui, modifier = Modifier.weight(1f),
                )
                OdBotaoIcone(AtIcones.ChevronUp, "Subir ${j.nome}", { aoMudar(lista.mover(i, i - 1)) }, habilitado = i > 0)
                OdBotaoIcone(AtIcones.ChevronDown, "Descer ${j.nome}", { aoMudar(lista.mover(i, i + 1)) }, habilitado = i < lista.jogadores.lastIndex)
                OdBotaoIcone(OdIcones.Lixeira, "Remover ${j.nome}", { aoMudar(lista.sem(j.id)) })
            }
            if (escolhendoCor == j.id) SeletorCor(j.cor) { aoMudar(lista.trocar(j.copy(cor = it))); escolhendoCor = null }
        }
        var novo by rememberSaveable { mutableStateOf("") }
        fun adicionar() {
            if (novo.isNotBlank()) { aoMudar(lista.com(novo)); novo = "" }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OutlinedTextField(
                value = novo, onValueChange = { novo = it }, singleLine = true, label = { Text("Nome do jogador") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { adicionar() }),
                textStyle = OdTema.tipografia.ui, modifier = Modifier.weight(1f),
            )
            OdBotao("Adicionar", { adicionar() }, tipo = OdTipoBotao.Primario, icone = AtIcones.Plus, habilitado = novo.isNotBlank())
        }
    }
}

/** As 10 cores de jogador (cores de destaque do Open Design). */
@Composable
fun SeletorCor(selecionada: Int, aoEscolher: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1), modifier = Modifier.padding(start = OdEspacos.e2)) {
        repeat(ListaJogadores.TOTAL_CORES) { i ->
            Row(
                Modifier.size(OdMedidas.alvoToque).clickable(role = Role.RadioButton, onClickLabel = "Cor ${i + 1}") { aoEscolher(i) },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                AtBolinha(corJogador(i), tamanho = if (i == selecionada) 32.dp else 24.dp)
            }
        }
    }
}

/** Folha inferior para editar a lista de jogadores sem sair da ferramenta. */
@Composable
fun FolhaJogadores(aoFechar: () -> Unit) {
    var lista by rememberJogadores()
    OdFolhaInferior(aoFechar, titulo = "Jogadores da partida", descricao = "A mesma lista vale para todas as ferramentas.") {
        EditorJogadores(lista, { lista = it }, Modifier.padding(horizontal = OdEspacos.e4))
        OdBotao("Pronto", aoFechar, Modifier.fillMaxWidth().padding(OdEspacos.e4), tipo = OdTipoBotao.Secundario)
    }
}

/**
 * Escolha de jogadores da lista da partida para uma ferramenta: mostra os chips, e "Editar lista" abre a folha.
 * [selecionados] são ids; a ordem final segue a ordem da lista.
 */
@Composable
fun EscolhaJogadores(
    selecionados: Set<Long>,
    aoMudar: (Set<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lista by rememberJogadores()
    var editando by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        if (lista.jogadores.isEmpty()) AtAjuda("A lista de jogadores da partida está vazia. Toque em Editar lista para cadastrar.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            lista.jogadores.forEach { j ->
                AtChip(j.nome, j.id in selecionados, { aoMudar(if (j.id in selecionados) selecionados - j.id else selecionados + j.id) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Editar lista", { editando = true }, icone = AtIcones.Users)
            if (lista.jogadores.isNotEmpty()) OdBotao("Todos", { aoMudar(lista.jogadores.map { it.id }.toSet()) }, tipo = OdTipoBotao.Terciario)
        }
    }
    if (editando) FolhaJogadores { editando = false }
}

/** Linha com a bolinha da cor e o nome do jogador. */
@Composable
fun NomeJogador(j: Jogador, modifier: Modifier = Modifier) {
    Row(modifier.sizeIn(minHeight = 32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        AtBolinha(corJogador(j.cor), tamanho = 14.dp)
        Text(j.nome, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
    }
}

/** Ícone para a barra superior das ferramentas que usam a lista. */
@Composable
fun AcaoJogadores() {
    var aberta by remember { mutableStateOf(false) }
    OdBotaoIcone(AtIcones.Users, "Jogadores da partida", { aberta = true })
    if (aberta) FolhaJogadores { aberta = false }
}

