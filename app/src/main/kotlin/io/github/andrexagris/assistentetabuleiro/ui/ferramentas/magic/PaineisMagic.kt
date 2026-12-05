package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.AparenciaMagic
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CoresDeck
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.textoSobre
import io.github.andrexagris.opendesign.OdBotao
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao

@Composable
fun EditorPerfil(i: Int, partida: PartidaMagic, mudar: Atualizar) {
    val j = partida.jogadores[i]
    val lista by rememberJogadores()
    var nome by remember(i) { mutableStateOf(j.nome) }
    Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        OutlinedTextField(
            value = nome, onValueChange = { nome = it; if (it.isNotBlank()) mudar { p -> p.perfil(i, it.trim(), p.jogadores[i].cores) } },
            label = { Text("Nome") }, singleLine = true, textStyle = OdTema.tipografia.ui, modifier = Modifier.fillMaxWidth(),
        )
        if (lista.jogadores.isNotEmpty()) {
            AtAjuda("Da lista de jogadores da partida:")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                lista.jogadores.forEach { lj ->
                    AtChip(lj.nome, j.nome == lj.nome, { nome = lj.nome; mudar { p -> p.perfil(i, lj.nome, p.jogadores[i].cores) } })
                }
            }
        }
        Text("Cores do deck", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            CorMagic.entries.forEach { cor ->
                SimboloMana(cor, cor in j.cores && !(cor == CorMagic.C && j.cores.size > 1)) {
                    mudar { p -> p.perfil(i, p.jogadores[i].nome, CoresDeck.alternar(p.jogadores[i].cores, cor)) }
                }
            }
        }
        Text(CoresDeck.combinacao(j.cores).nome, style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto)
        Text("Aparência do bloco", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AparenciaMagic.entries.forEach { a -> AtChip(a.nome, j.aparencia == a, { mudar { it.mudarAparencia(i, a) } }, marca = false) }
        }
        AtAjuda(
            when (j.aparencia) {
                AparenciaMagic.Liso -> if (CoresDeck.combinacao(j.cores).ordem.size == 1) "O tom claro da cor com o símbolo de mana grande."
                else "Degradê diagonal entre as cores do deck, numa direção sorteada a cada vez que o contador abre."
                AparenciaMagic.Marmorizada -> "Redemoinhos de tinta líquida nas cores do deck."
                AparenciaMagic.Atmosferica -> "Névoa suave das cores, como fumaça ou nuvens."
                AparenciaMagic.Fluida -> "Tinta não misturada, com três tons de cada cor, espalhadas pelo bloco."
                AparenciaMagic.Vitral -> "Células de vidro nas cores do deck, com contornos escuros de chumbo."
                AparenciaMagic.Imagem -> "Uma imagem sua no fundo do bloco."
            },
        )
        if (j.aparencia == AparenciaMagic.Imagem) EscolherImagem(i, j.imagem, mudar)
        Text("Cor do texto e dos símbolos", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
        OdSegmentado(listOf(false to "Branco", true to "Preto"), j.textoPreto, { preto -> mudar { it.mudarTexto(i, preto) } })
    }
}

/**
 * Escolhe a imagem de fundo pelo seletor de fotos do Android (não precisa de permissão). A imagem é copiada,
 * reduzida, para a pasta do app; a anterior do jogador é apagada.
 */
@Composable
private fun EscolherImagem(i: Int, atual: String?, mudar: Atualizar) {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var erro by remember { mutableStateOf(false) }
    val seletor = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        escopo.launch {
            val novo = withContext(Dispatchers.IO) { ImagensFundo.salvar(contexto, uri) }
            erro = novo == null
            if (novo != null) {
                atual?.let { ImagensFundo.apagar(contexto, it) }
                mudar { it.mudarImagem(i, novo) }
            }
        }
    }
    OdBotao(
        if (atual == null) "Escolher imagem" else "Trocar imagem",
        { seletor.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        Modifier.fillMaxWidth(), icone = AtIcones.Photo,
    )
    if (erro) AtAjuda("Não consegui abrir essa imagem.")
    else if (atual == null) AtAjuda("Sem imagem, o bloco fica no estilo Liso.")
}

/** Símbolo de mana marcável: círculo na cor da mana com a letra. */
@Composable
fun SimboloMana(cor: CorMagic, marcado: Boolean, aoClicar: () -> Unit) {
    val c = OdTema.cores
    val fundo = corMana(cor)
    Box(
        Modifier.size(OdMedidas.alvoToque).clickable(role = Role.Checkbox, onClickLabel = cor.nome, onClick = aoClicar)
            .semantics { contentDescription = cor.nome + if (marcado) ", marcado" else "" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(if (marcado) 42.dp else 34.dp).background(fundo, CircleShape)
                .border(if (marcado) 3.dp else OdMedidas.bordaFina, if (marcado) c.primaria.cor else c.borda, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(cor.letra.toString(), style = OdTema.tipografia.uiMedio.copy(fontWeight = FontWeight.Bold), color = textoSobre(fundo))
        }
    }
}

/** Jogador marcado como derrotado, com opção de desfazer. */
@Composable
fun BoxScope.AvisoDerrota(motivo: String, aoDesfazer: () -> Unit) {
    val c = OdTema.cores
    Column(
        Modifier.matchParentSize().background(c.sobreposicaoModal, RoundedCornerShape(OdEspacos.e2))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {}),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.widthIn(max = 280.dp).background(c.superficieElevada, RoundedCornerShape(OdRaios.flutuante)).padding(OdEspacos.e3)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    Icon(AtIcones.Skull, null, Modifier.size(22.dp), tint = c.erro.texto)
                    Text("Derrotado", style = OdTema.tipografia.uiTitulo, color = c.texto)
                }
                Text(motivo, style = OdTema.tipografia.ui, color = c.texto2, textAlign = TextAlign.Center)
                OdBotao("Desfazer", aoDesfazer, icone = AtIcones.ArrowBackUp)
            }
        }
    }
}

