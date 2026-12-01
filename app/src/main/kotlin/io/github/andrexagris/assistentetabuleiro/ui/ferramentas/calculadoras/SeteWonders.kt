package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.logica.Categoria
import io.github.andrexagris.assistentetabuleiro.logica.FichaSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.JogadorSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.Lado
import io.github.andrexagris.assistentetabuleiro.logica.Maravilha
import io.github.andrexagris.assistentetabuleiro.logica.SeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.assistentetabuleiro.ui.kit.FolhaJogadores
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable
import kotlin.random.Random

enum class EtapaSeteWonders { Jogadores, Tabela, Resultado }

@Serializable
data class EstadoSeteWonders(
    val jogadores: List<JogadorSeteWonders> = emptyList(),
    /** Lado usado no sorteio: null sorteia A ou B. */
    val ladoFixo: Lado? = null,
    val etapa: EtapaSeteWonders = EtapaSeteWonders.Jogadores,
)

/** Calculadora de fim de jogo do 7 Wonders base. */
@Composable
fun TelaSeteWonders(padding: androidx.compose.foundation.layout.PaddingValues) {
    var estado by remember { Armazem.estado("calc.7wonders") { EstadoSeteWonders() } }
    when (estado.etapa) {
        EtapaSeteWonders.Jogadores -> EtapaJogadores(padding, estado) { estado = it }
        EtapaSeteWonders.Tabela -> EtapaTabela(padding, estado) { estado = it }
        EtapaSeteWonders.Resultado -> EtapaResultado(padding, estado) { estado = it }
    }
}

@Composable
private fun EtapaJogadores(padding: androidx.compose.foundation.layout.PaddingValues, e: EstadoSeteWonders, mudar: (EstadoSeteWonders) -> Unit) {
    val lista by rememberJogadores()
    var novo by remember { mutableStateOf("") }
    var editandoLista by remember { mutableStateOf(false) }
    var escolhendoMaravilha by remember { mutableStateOf<Int?>(null) }
    fun trocar(i: Int, j: JogadorSeteWonders) = mudar(e.copy(jogadores = e.jogadores.mapIndexed { k, v -> if (k == i) j else v }))
    AtColuna(padding) {
        AtAjuda("A ordem da lista é a ordem em que estão sentados. Maravilha e lado são opcionais, para quando o sorteio foi feito fora do app.")
        e.jogadores.forEachIndexed { i, j ->
            AtPainel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}. ${j.nome}", style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                    OdBotaoIcone(AtIcones.ChevronUp, "Subir ${j.nome}", { mudar(e.copy(jogadores = mover(e.jogadores, i, i - 1))) }, habilitado = i > 0)
                    OdBotaoIcone(AtIcones.ChevronDown, "Descer ${j.nome}", { mudar(e.copy(jogadores = mover(e.jogadores, i, i + 1))) }, habilitado = i < e.jogadores.lastIndex)
                    OdBotaoIcone(OdIcones.Lixeira, "Remover ${j.nome}", { mudar(e.copy(jogadores = e.jogadores.filterIndexed { k, _ -> k != i })) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalAlignment = Alignment.CenterVertically) {
                    OdBotao(j.maravilha?.nome ?: "Escolher maravilha", { escolhendoMaravilha = i }, icone = AtIcones.BuildingMonument)
                    OdSegmentado(listOf<Pair<Lado?, String>>(null to "—", Lado.A to "A", Lado.B to "B"), j.lado, { trocar(i, j.copy(lado = it)) })
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AtCampoTexto(novo, { novo = it }, "Nome do jogador", Modifier.weight(1f))
            OdBotao("Adicionar", { if (novo.isNotBlank()) { mudar(e.copy(jogadores = e.jogadores + JogadorSeteWonders(novo.trim()))); novo = "" } }, tipo = OdTipoBotao.Primario, habilitado = novo.isNotBlank() && e.jogadores.size < 7)
        }
        val fora = lista.jogadores.filter { lj -> e.jogadores.none { it.nome == lj.nome } }
        if (fora.isNotEmpty()) {
            AtAjuda("Da lista de jogadores da partida:")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                fora.forEach { lj -> AtChip(lj.nome, false, { if (e.jogadores.size < 7) mudar(e.copy(jogadores = e.jogadores + JogadorSeteWonders(lj.nome))) }) }
            }
        }
        OdBotao("Editar a lista da partida", { editandoLista = true }, icone = AtIcones.Users, tipo = OdTipoBotao.Terciario)

        AtPainel(titulo = "Sortear maravilhas") {
            AtAjuda("Sorteia para quem ainda não tem, sem repetir.")
            OdSegmentado(listOf<Pair<Lado?, String>>(null to "Lado sorteado", Lado.A to "Sempre A", Lado.B to "Sempre B"), e.ladoFixo, { mudar(e.copy(ladoFixo = it)) }, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                OdBotao("Sortear", { mudar(e.copy(jogadores = SeteWonders.sortearMaravilhas(e.jogadores, e.ladoFixo, Random.Default))) }, icone = AtIcones.ArrowsShuffle, habilitado = e.jogadores.isNotEmpty())
                OdBotao("Limpar maravilhas", { mudar(e.copy(jogadores = e.jogadores.map { it.copy(maravilha = null, lado = null) })) }, tipo = OdTipoBotao.Terciario)
            }
        }
        OdBotao("Ir para a pontuação", { mudar(e.copy(etapa = EtapaSeteWonders.Tabela)) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, habilitado = e.jogadores.isNotEmpty())
    }
    if (editandoLista) FolhaJogadores { editandoLista = false }
    escolhendoMaravilha?.let { i ->
        val usadas = e.jogadores.filterIndexed { k, _ -> k != i }.mapNotNull { it.maravilha }.toSet()
        OdDialogo("Qual a maravilha de ${e.jogadores[i].nome}?", null, "Sem maravilha", {
            trocar(i, e.jogadores[i].copy(maravilha = null)); escolhendoMaravilha = null
        }, { escolhendoMaravilha = null }) {
            Maravilha.entries.forEach { m ->
                val livre = m !in usadas
                Row(
                    Modifier.fillMaxWidth().height(OdMedidas.alvoToque).clickable(enabled = livre, role = Role.RadioButton) {
                        trocar(i, e.jogadores[i].copy(maravilha = m)); escolhendoMaravilha = null
                    }.padding(horizontal = OdEspacos.e2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(m.nome, style = OdTema.tipografia.uiMedio, color = if (livre) OdTema.cores.texto else OdTema.cores.textoDesabilitado, modifier = Modifier.weight(1f))
                    if (!livre) Text("já escolhida", style = OdTema.tipografia.uiPequeno, color = OdTema.cores.textoDesabilitado)
                    if (e.jogadores[i].maravilha == m) Icon(OdIcones.Marca, null, tint = OdTema.cores.primaria.texto)
                }
            }
        }
    }
}

private fun <T> mover(l: List<T>, de: Int, para: Int): List<T> {
    if (para !in l.indices) return l
    val m = l.toMutableList(); m.add(para, m.removeAt(de)); return m
}

/** Colunas da tabela: rótulo curto, ajuda e o campo da ficha. */
private data class Coluna(val rotulo: String, val ajuda: String, val negativo: Boolean, val ler: (FichaSeteWonders) -> Int, val gravar: (FichaSeteWonders, Int) -> FichaSeteWonders)

private val colunas = listOf(
    Coluna("Militar", "Soma das fichas (pode ser negativa)", true, { it.militar }, { f, v -> f.copy(militar = v) }),
    Coluna("Moedas", "Total de moedas", false, { it.moedas }, { f, v -> f.copy(moedas = v) }),
    Coluna("Maravilha", "Pontos das etapas", false, { it.maravilha }, { f, v -> f.copy(maravilha = v) }),
    Coluna("Civis", "Cartas azuis", false, { it.civis }, { f, v -> f.copy(civis = v) }),
    Coluna("Comércio", "Cartas amarelas", false, { it.comercio }, { f, v -> f.copy(comercio = v) }),
    Coluna("Guildas", "Cartas roxas", false, { it.guildas }, { f, v -> f.copy(guildas = v) }),
    Coluna("Tábuas", "Ciência", false, { it.tabuas }, { f, v -> f.copy(tabuas = v) }),
    Coluna("Compassos", "Ciência", false, { it.compassos }, { f, v -> f.copy(compassos = v) }),
    Coluna("Engrenagens", "Ciência", false, { it.engrenagens }, { f, v -> f.copy(engrenagens = v) }),
    Coluna("Curingas", "Babilônia e Guilda dos Cientistas", false, { it.curingas }, { f, v -> f.copy(curingas = v) }),
)

private val LARGURA_NOME: Dp = 104.dp
private val LARGURA_CELULA: Dp = 76.dp

/** Tabela de fim de jogo: uma linha por jogador, total recalculado a cada número. */
@Composable
private fun EtapaTabela(padding: androidx.compose.foundation.layout.PaddingValues, e: EstadoSeteWonders, mudar: (EstadoSeteWonders) -> Unit) {
    val c = OdTema.cores
    val rolagem = rememberScrollState()
    AtColuna(padding) {
        AtAjuda("Deslize a tabela para o lado para ver todas as colunas. Campo vazio conta como 0.")
        Row {
            // Coluna fixa: nome e total.
            Column {
                Cabecalho("Jogador", LARGURA_NOME)
                e.jogadores.forEach { j ->
                    val total = SeteWonders.pontuar(j.ficha).total
                    Column(Modifier.width(LARGURA_NOME).height(64.dp).padding(end = OdEspacos.e2), verticalArrangement = Arrangement.Center) {
                        Text(j.nome, style = OdTema.tipografia.uiMedio, color = c.texto, maxLines = 1)
                        Text("Total $total", style = OdTema.tipografia.uiPequeno.copy(fontWeight = FontWeight.SemiBold), color = c.primaria.texto)
                    }
                }
            }
            Column(Modifier.horizontalScroll(rolagem)) {
                Row { colunas.forEach { Cabecalho(it.rotulo, LARGURA_CELULA) } }
                e.jogadores.forEachIndexed { i, j ->
                    Row(Modifier.height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                        colunas.forEach { col ->
                            CampoCelula(col.ler(j.ficha), col.negativo, "${col.rotulo} de ${j.nome}") { v ->
                                val novo = e.jogadores.mapIndexed { k, x -> if (k == i) x.copy(ficha = col.gravar(x.ficha, v ?: 0)) else x }
                                mudar(e.copy(jogadores = novo))
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Jogadores", { mudar(e.copy(etapa = EtapaSeteWonders.Jogadores)) }, icone = OdIcones.Voltar)
            OdBotao("Ver resultado", { mudar(e.copy(etapa = EtapaSeteWonders.Resultado)) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = AtIcones.Trophy)
        }
    }
}

@Composable
private fun Cabecalho(texto: String, largura: Dp) {
    Text(texto, style = OdTema.tipografia.uiPequeno.copy(fontWeight = FontWeight.SemiBold), color = OdTema.cores.texto2, modifier = Modifier.width(largura).padding(bottom = OdEspacos.e1), maxLines = 1)
}

/** Célula numérica compacta da tabela. Mostra vazio para 0, para digitar direto. */
@Composable
private fun CampoCelula(valor: Int, negativo: Boolean, descricao: String, aoMudar: (Int?) -> Unit) {
    val c = OdTema.cores
    var texto by remember(valor) { mutableStateOf(if (valor == 0) "" else valor.toString()) }
    val forma = RoundedCornerShape(OdRaios.controle)
    BasicTextField(
        value = texto,
        onValueChange = { novo ->
            val limpo = novo.replace('−', '-').filterIndexed { i, ch -> ch.isDigit() || (negativo && ch == '-' && i == 0) }.take(4)
            texto = limpo
            aoMudar(limpo.toIntOrNull())
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (negativo) KeyboardType.Phone else KeyboardType.Number),
        textStyle = OdTema.tipografia.leitura.copy(color = c.texto, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(c.primaria.cor),
        modifier = Modifier.padding(end = OdEspacos.e1).width(LARGURA_CELULA - OdEspacos.e1).height(52.dp)
            .background(c.superficieSutil, forma).border(OdMedidas.bordaFina, c.bordaControle, forma)
            .semantics { contentDescription = descricao },
        decorationBox = { campo -> Box(Modifier.padding(horizontal = OdEspacos.e1), contentAlignment = Alignment.Center) { campo() } },
    )
}

/** Resultado: ranking, vencedor em destaque, vencedores por categoria e o "como foi calculado" de cada número. */
@Composable
private fun EtapaResultado(padding: androidx.compose.foundation.layout.PaddingValues, e: EstadoSeteWonders, mudar: (EstadoSeteWonders) -> Unit) {
    val c = OdTema.cores
    val fichas = e.jogadores.map { it.ficha }
    val ranking = SeteWonders.ranking(fichas)
    val porCategoria = SeteWonders.vencedoresPorCategoria(fichas)
    var explicando by remember { mutableStateOf<Pair<Int, Categoria>?>(null) }
    AtColuna(padding) {
        val vencedores = ranking.filter { it.vencedor }
        val titulo = if (vencedores.size > 1) "Vitória dividida: " + vencedores.joinToString(" e ") { e.jogadores[it.indice].nome }
        else "${e.jogadores[vencedores.first().indice].nome} venceu"
        Row(
            Modifier.fillMaxWidth().background(c.primaria.fundo, RoundedCornerShape(OdRaios.painel)).padding(OdEspacos.e4),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3),
        ) {
            Icon(AtIcones.Trophy, null, Modifier.size(32.dp), tint = c.primaria.texto)
            Column {
                Text(titulo, style = OdTema.tipografia.uiTitulo, color = c.texto)
                Text("${vencedores.first().pontuacao.total} pontos", style = OdTema.tipografia.ui, color = c.texto2)
                val empateMoedas = ranking.size > 1 && ranking[0].pontuacao.total == ranking[1].pontuacao.total && vencedores.size == 1
                if (empateMoedas) Text("Empate no total; venceu quem tem mais moedas.", style = OdTema.tipografia.uiPequeno, color = c.texto2)
            }
        }
        ranking.forEach { col ->
            val j = e.jogadores[col.indice]
            AtPainel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${col.posicao}º", style = OdTema.tipografia.leitura, color = if (col.vencedor) c.primaria.texto else c.texto2, modifier = Modifier.width(48.dp))
                    Column(Modifier.weight(1f)) {
                        Text(j.nome, style = OdTema.tipografia.uiSubtitulo, color = c.texto)
                        if (j.maravilha != null) Text(j.maravilha.nome + (j.lado?.let { " (lado ${it.name})" } ?: ""), style = OdTema.tipografia.uiPequeno, color = c.texto2)
                    }
                    Text(col.pontuacao.total.toString(), style = OdTema.tipografia.leituraDestaque, color = c.texto)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    Categoria.entries.forEach { cat ->
                        val ganhou = col.indice in (porCategoria[cat] ?: emptySet())
                        PontoCategoria(cat.nome, col.pontuacao[cat], ganhou) { explicando = col.indice to cat }
                    }
                }
                explicando?.takeIf { it.first == col.indice }?.let { (_, cat) ->
                    Text(SeteWonders.explicacao(cat, j.ficha), style = OdTema.tipografia.ui, color = c.texto, modifier = Modifier.fillMaxWidth().background(c.superficieSutil, RoundedCornerShape(OdRaios.controle)).padding(OdEspacos.e3))
                }
            }
        }
        AtAjuda("Toque num número para ver como foi calculado. A estrela marca quem ganhou a categoria.")
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Editar valores", { mudar(e.copy(etapa = EtapaSeteWonders.Tabela)) }, icone = AtIcones.Pencil)
            OdBotao("Nova partida", {
                mudar(e.copy(jogadores = e.jogadores.map { it.copy(ficha = FichaSeteWonders(), maravilha = null, lado = null) }, etapa = EtapaSeteWonders.Jogadores))
            }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Restaurar)
        }
    }
}

/** Pílula de uma categoria: nome, pontos e estrela se ganhou. Tocar mostra a explicação. */
@Composable
private fun PontoCategoria(nome: String, pontos: Int, ganhou: Boolean, aoClicar: () -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.total)
    Row(
        Modifier.height(OdMedidas.alvoToque).clickable(role = Role.Button, onClickLabel = "Como foi calculado", onClick = aoClicar),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.background(if (ganhou) c.secundaria.fundo else c.superficieSutil, forma).border(OdMedidas.bordaFina, if (ganhou) c.secundaria.cor else c.borda, forma)
                .padding(horizontal = OdEspacos.e3, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1),
        ) {
            if (ganhou) Icon(AtIcones.StarFilled, "Ganhou a categoria", Modifier.size(14.dp), tint = c.secundaria.texto)
            Text("$nome $pontos", style = OdTema.tipografia.uiPequeno, color = c.texto)
            Box(Modifier.size(16.dp).background(c.superficieElevada, CircleShape), contentAlignment = Alignment.Center) {
                Text("i", style = OdTema.tipografia.uiPequeno, color = c.texto2)
            }
        }
    }
}
