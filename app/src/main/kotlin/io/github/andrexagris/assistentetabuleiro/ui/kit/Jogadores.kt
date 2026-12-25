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
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import io.github.andrexagris.assistentetabuleiro.dados.FotosJogadores
import io.github.andrexagris.assistentetabuleiro.dados.GrupoJogadores
import io.github.andrexagris.assistentetabuleiro.dados.GruposJogadores
import io.github.andrexagris.assistentetabuleiro.dados.rememberFoto
import io.github.andrexagris.assistentetabuleiro.dados.rememberGrupos
import io.github.andrexagris.opendesign.OdDialogo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Editor da lista de jogadores da partida: adicionar, renomear, trocar a cor ou a foto, mudar a ordem, remover e guardar
 * a turma num grupo. A ordem da lista é a ordem em que estão sentados.
 */
@Composable
fun EditorJogadores(lista: ListaJogadores, aoMudar: (ListaJogadores) -> Unit, modifier: Modifier = Modifier) {
    var aberto by remember { mutableStateOf<Long?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        SeletorGrupo()
        if (lista.jogadores.isEmpty()) AtAjuda("Nenhum jogador ainda. A lista vale para todas as ferramentas e fica salva.")
        lista.jogadores.forEachIndexed { i, j ->
            // A chave troca com o grupo: o campo de um jogador não pode ficar com o nome digitado de outro.
            key(j.id) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                    Row(
                        Modifier.size(OdMedidas.alvoToque).clickable(role = Role.Button, onClickLabel = "Trocar a cor ou a foto de ${j.nome}") {
                            aberto = if (aberto == j.id) null else j.id
                        },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) { AtAvatar(j) }
                    var nome by remember { mutableStateOf(j.nome) }
                    // O nome mudou por fora (outro grupo com a mesma pessoa): o campo acompanha.
                    LaunchedEffect(j.nome) { if (nome.isNotBlank() && nome.trim() != j.nome) nome = j.nome }
                    OutlinedTextField(
                        value = nome,
                        onValueChange = { nome = it; if (it.isNotBlank()) aoMudar(lista.trocar(j.copy(nome = it.trim()))) },
                        singleLine = true, textStyle = OdTema.tipografia.ui, modifier = Modifier.weight(1f),
                    )
                    OdBotaoIcone(AtIcones.ChevronUp, "Subir ${j.nome}", { aoMudar(lista.mover(i, i - 1)) }, habilitado = i > 0)
                    OdBotaoIcone(AtIcones.ChevronDown, "Descer ${j.nome}", { aoMudar(lista.mover(i, i + 1)) }, habilitado = i < lista.jogadores.lastIndex)
                    OdBotaoIcone(OdIcones.Lixeira, "Remover ${j.nome}", { aoMudar(lista.sem(j.id)) })
                }
                if (aberto == j.id) {
                    SeletorCor(j.cor) { aoMudar(lista.trocar(j.copy(cor = it))); aberto = null }
                    EscolherFoto(j) { foto -> aoMudar(lista.trocar(j.copy(foto = foto))) }
                }
            }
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
        GuardarGrupo(lista)
    }
}

/** Bolinha do jogador: a foto com a borda na cor dele ou, sem foto, só a cor. */
@Composable
fun AtAvatar(j: Jogador, tamanho: Dp = 24.dp) {
    val foto = rememberFoto(j.foto)
    if (foto == null) AtBolinha(corJogador(j.cor), tamanho = tamanho)
    else Image(foto, null, Modifier.size(tamanho + 12.dp).clip(CircleShape).border(OdMedidas.bordaFina, corJogador(j.cor), CircleShape), contentScale = ContentScale.Crop)
}

/** Escolhe a foto pelo seletor do Android (sem permissão). Ela aparece na roleta e na lista. */
@Composable
private fun EscolherFoto(j: Jogador, aoMudar: (String?) -> Unit) {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var erro by remember { mutableStateOf(false) }
    val mudar by rememberUpdatedState(aoMudar)
    val seletor = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) escopo.launch {
            val nova = withContext(Dispatchers.IO) { FotosJogadores.salvar(contexto, uri) }
            erro = nova == null
            if (nova != null) mudar(nova)
        }
    }
    FlowRow(Modifier.padding(start = OdEspacos.e2), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
        OdBotao(if (j.foto == null) "Escolher foto" else "Trocar foto", { seletor.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, icone = AtIcones.Photo)
        if (j.foto != null) OdBotao("Tirar a foto", { mudar(null) }, tipo = OdTipoBotao.Terciario)
    }
    if (erro) AtAjuda("Não consegui abrir essa imagem.")
}

/**
 * Os grupos salvos: tocar troca a lista da partida pela do grupo, que passa a valer em todas as ferramentas. Só pergunta
 * se a lista atual não estiver guardada em nenhum grupo. Sem grupos salvos, não aparece nada.
 */
@Composable
fun SeletorGrupo(aoTrocar: (GrupoJogadores) -> Unit = {}) {
    var lista by rememberJogadores()
    val grupos by rememberGrupos()
    var trocando by remember { mutableStateOf<GrupoJogadores?>(null) }
    if (grupos.grupos.isEmpty()) return
    Column {
        AtAjuda("Grupos salvos:")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            grupos.grupos.forEach { g ->
                AtChip(g.nome, g.jogadores == lista.jogadores, { if (grupos.guarda(lista.jogadores)) { lista = lista.comGrupo(g); aoTrocar(g) } else trocando = g })
            }
        }
    }
    trocando?.let { g ->
        OdDialogo(
            "Trocar para ${g.nome}?", "A lista atual (${lista.jogadores.joinToString(", ") { it.nome }}) não está salva em nenhum grupo e sai da partida.",
            "Trocar", { lista = lista.comGrupo(g); aoTrocar(g); trocando = null }, { trocando = null },
        )
    }
}

/** Salvar a lista como grupo e editar os grupos salvos. */
@Composable
private fun GuardarGrupo(lista: ListaJogadores) {
    var grupos by rememberGrupos()
    var salvando by remember { mutableStateOf(false) }
    var editando by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
        OdBotao("Salvar como grupo", { salvando = true }, icone = AtIcones.UsersGroup, habilitado = lista.jogadores.isNotEmpty() && grupos.grupos.none { it.jogadores == lista.jogadores })
        if (grupos.grupos.isNotEmpty()) OdBotao("Editar grupos", { editando = true }, tipo = OdTipoBotao.Terciario, icone = AtIcones.Pencil)
    }
    if (salvando) {
        var nome by remember { mutableStateOf("") }
        val existe = grupos.comNome(nome) != null
        val salvar = { if (nome.isNotBlank()) { grupos = grupos.salvar(nome, lista.jogadores); salvando = false } }
        AtDialogo("Salvar como grupo", lista.jogadores.joinToString(", ") { it.nome }, if (existe) "Trocar o grupo salvo" else "Salvar", salvar, { salvando = false }) {
            AtCampoTexto(nome, { nome = it }, "Nome do grupo", aoConcluir = salvar)
            if (grupos.grupos.isNotEmpty()) {
                AtAjuda("Para atualizar um grupo, toque nele:", Modifier.padding(top = OdEspacos.e2))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) { grupos.grupos.forEach { g -> AtChip(g.nome, g == grupos.comNome(nome), { nome = g.nome }) } }
            }
        }
    }
    if (editando) {
        // Mexe numa cópia: só o Salvar vale.
        val nomes = remember { mutableStateListOf<String?>().apply { addAll(grupos.grupos.map { it.nome }) } }
        val originais = remember { grupos.grupos }
        AtDialogo("Editar grupos", null, "Salvar", {
            var novos = GruposJogadores()
            originais.forEachIndexed { i, g ->
                val pedido = nomes[i] ?: return@forEachIndexed
                val nome = pedido.trim().ifEmpty { g.nome }
                // Nome repetido fica com o antigo: um grupo não apaga o outro.
                novos = novos.salvar(if (novos.comNome(nome) == null) nome else generateSequence(2) { it + 1 }.map { "$nome ($it)" }.first { novos.comNome(it) == null }, g.jogadores)
            }
            grupos = novos; editando = false
        }, { editando = false }) {
            originais.forEachIndexed { i, g ->
                Row(Modifier.padding(bottom = OdEspacos.e2), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                    val nome = nomes[i]
                    if (nome == null) {
                        Text("${g.nome}: vai ser apagado", style = OdTema.tipografia.ui, color = OdTema.cores.texto2, modifier = Modifier.weight(1f))
                        OdBotaoIcone(AtIcones.ArrowBackUp, "Manter ${g.nome}", { nomes[i] = g.nome })
                    } else {
                        Column(Modifier.weight(1f)) {
                            AtCampoTexto(nome, { nomes[i] = it }, "Nome do grupo")
                            AtAjuda(g.jogadores.joinToString(", ") { it.nome })
                        }
                        OdBotaoIcone(OdIcones.Lixeira, "Apagar ${g.nome}", { nomes[i] = null })
                    }
                }
            }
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
        // Rola sozinha: com muitos jogadores e grupos, o Pronto não pode sair da tela.
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { EditorJogadores(lista, { lista = it }) }
        OdBotao("Pronto", aoFechar, Modifier.fillMaxWidth().padding(top = OdEspacos.e2), tipo = OdTipoBotao.Secundario)
    }
}

/** Ícone para a barra superior das ferramentas que usam a lista. */
@Composable
fun AcaoJogadores() {
    var aberta by remember { mutableStateOf(false) }
    OdBotaoIcone(AtIcones.Users, "Jogadores da partida", { aberta = true })
    if (aberta) FolhaJogadores { aberta = false }
}

