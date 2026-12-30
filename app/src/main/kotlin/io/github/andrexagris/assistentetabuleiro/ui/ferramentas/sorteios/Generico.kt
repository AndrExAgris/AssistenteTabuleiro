package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoMascara
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.Chaves
import io.github.andrexagris.assistentetabuleiro.logica.Continente
import io.github.andrexagris.assistentetabuleiro.logica.Monte
import io.github.andrexagris.assistentetabuleiro.logica.NomesCores
import io.github.andrexagris.assistentetabuleiro.logica.Paises
import io.github.andrexagris.assistentetabuleiro.logica.SorteioNumeros
import io.github.andrexagris.assistentetabuleiro.logica.comNovo
import io.github.andrexagris.assistentetabuleiro.logica.dividirEmTimes
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoNumero
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtLinhaContador
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtResultado
import io.github.andrexagris.assistentetabuleiro.ui.kit.textoSobre
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdInterruptor
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.random.Random

enum class TipoSorteio(val nome: String, val icone: ImageVector) {
    Numero("Número", AtIcones.Numbers), Cor("Cor", AtIcones.Palette), Letra("Letra", AtIcones.Abc),
    Lista("Lista", AtIcones.List), Pais("País", AtIcones.World), Data("Data e horário", AtIcones.Calendar),
    Roleta("Roleta", AtIcones.ChartPie),
}

@Serializable
data class ListaSalva(val nome: String, val itens: List<String>)

@Serializable
data class ListasSalvas(val listas: List<ListaSalva> = listOf(ListaSalva("Exemplo", listOf("Pizza", "Hambúrguer", "Sushi", "Comida caseira"))))

@Serializable
data class EstadoGenerico(
    val tipo: TipoSorteio = TipoSorteio.Numero,
    val numeros: SorteioNumeros = SorteioNumeros(),
    val quantosNumeros: Int = 1,
    val ultimoNumero: List<Int> = emptyList(),
    val cor: Int? = null,
    val letraSemKwyxq: Boolean = false,
    val letraSemRepetir: Boolean = false,
    val letras: Monte = Monte(26),
    val ultimaLetra: String? = null,
    val lista: Int = 0,
    val listaSemRepetir: Boolean = false,
    val montesLista: Map<Int, Monte> = emptyMap(),
    val resultadoLista: List<String> = emptyList(),
    val tituloResultadoLista: String = "",
    val times: Int = 2,
    val continentes: Set<Continente> = emptySet(),
    val paisSemRepetir: Boolean = false,
    val paisesSaidos: List<String> = emptyList(),
    val ultimoPais: String? = null,
    val dataDe: String = "",
    val dataAte: String = "",
    val comHorario: Boolean = true,
    val horaDe: String = "00:00",
    val horaAte: String = "23:59",
    val ultimaData: String? = null,
    /** Histórico curto de cada tipo (texto do resultado). */
    val historicos: Map<TipoSorteio, List<String>> = emptyMap(),
) {
    /** Apagaram a lista [i]: as de depois mudam de número, com o que já saiu de cada uma. */
    fun semLista(i: Int) = copy(
        lista = if (lista > i) lista - 1 else if (lista == i) 0 else lista,
        resultadoLista = if (lista == i) emptyList() else resultadoLista,
        montesLista = montesLista.filterKeys { it != i }.mapKeys { (k, _) -> if (k > i) k - 1 else k },
    )

    fun comHistorico(t: TipoSorteio, texto: String) = copy(historicos = historicos + (t to (historicos[t] ?: emptyList()).comNovo(texto, 12)))
}

private val ALFABETO = ('A'..'Z').map { it.toString() }
private val RARAS = setOf("K", "W", "Y", "X", "Q")

@Composable
fun TelaSorteiosGenericos(padding: PaddingValues) {
    var e by remember { Armazem.estado("sorteio.generico") { EstadoGenerico() } }
    AtColuna(padding) {
        // Todos os tipos à vista: grade de 3 colunas, com a roleta (que tem tela própria) numa linha só dela.
        Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            TipoSorteio.entries.chunked(3).forEach { linha ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    linha.forEach { t -> BlocoTipo(t, e.tipo == t, Modifier.weight(1f).fillMaxHeight()) { e = e.copy(tipo = t) } }
                }
            }
        }
        when (e.tipo) {
            TipoSorteio.Numero -> SorteioNumero(e) { e = it }
            TipoSorteio.Cor -> SorteioCor(e) { e = it }
            TipoSorteio.Letra -> SorteioLetra(e) { e = it }
            TipoSorteio.Lista -> SorteioLista(e) { e = it }
            TipoSorteio.Pais -> SorteioPais(e) { e = it }
            TipoSorteio.Data -> SorteioData(e) { e = it }
            TipoSorteio.Roleta -> PainelRoleta()
        }
        val h = e.historicos[e.tipo].orEmpty()
        if (h.size > 1) AtPainel(titulo = "Anteriores") {
            h.drop(1).forEach { Text(it, style = OdTema.tipografia.ui, color = OdTema.cores.texto2) }
        }
    }
}

@Composable
private fun LinhaSemRepetir(ligado: Boolean, aoMudar: (Boolean) -> Unit, detalhe: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Sem repetir", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
            AtAjuda(detalhe ?: "Os que já saíram ficam de fora até acabar.")
        }
        OdInterruptor(ligado, aoMudar)
    }
}

/** O resultado num espaço reservado: o botão embaixo não pula quando sai o primeiro. */
@Composable
private fun EspacoResultado(altura: Dp, dica: String?, conteudo: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = altura), contentAlignment = Alignment.Center) {
        if (dica != null) AtAjuda(dica) else conteudo()
    }
}

@Composable
private fun SorteioNumero(e: EstadoGenerico, mudar: (EstadoGenerico) -> Unit) {
    val s = e.numeros
    EspacoResultado(96.dp, "O número aparece aqui.".takeIf { e.ultimoNumero.isEmpty() }) {
        // Muitos números de uma vez: menores, para caberem sem empurrar a tela inteira.
        if (e.ultimoNumero.size <= 6) AtResultado(e.ultimoNumero.joinToString("  "))
        else Text(e.ultimoNumero.joinToString("  "), style = OdTema.tipografia.leitura, color = OdTema.cores.texto, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    if (s.esgotado) {
        AtPainel {
            Text("Todos os números já saíram.", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
            OdBotao("Começar de novo", { mudar(e.copy(numeros = s.reiniciar())) }, tipo = OdTipoBotao.Primario, icone = OdIcones.Restaurar)
        }
    } else OdBotao("Sortear", {
        val (r, novo) = s.sortear(e.quantosNumeros, Random.Default)
        mudar(e.copy(numeros = novo, ultimoNumero = r).comHistorico(TipoSorteio.Numero, r.joinToString(", ")))
    }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.ArrowsShuffle, habilitado = s.max >= s.min)
    AtPainel {
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AtCampoNumero(s.min, { mudar(e.copy(numeros = s.copy(min = it ?: 0).reiniciar())) }, "De", Modifier.weight(1f), negativo = true)
            AtCampoNumero(s.max, { mudar(e.copy(numeros = s.copy(max = it ?: 0).reiniciar())) }, "Até", Modifier.weight(1f), negativo = true)
        }
        if (s.max < s.min) AtAjuda("O \"até\" precisa ser maior ou igual ao \"de\".")
        AtLinhaContador("Quantos por sorteio", e.quantosNumeros, { mudar(e.copy(quantosNumeros = it)) }, min = 1, max = 50, passoSegurar = 5)
        LinhaSemRepetir(s.semRepeticao, { mudar(e.copy(numeros = s.copy(semRepeticao = it).reiniciar())) },
            if (s.semRepeticao) "Faltam ${s.restantes} de ${s.tamanho}." else null)
        if (s.semRepeticao && s.sorteados.isNotEmpty()) {
            AtAjuda("Já saíram: " + s.sorteados.joinToString(", "))
            OdBotao("Devolver todos", { mudar(e.copy(numeros = s.reiniciar())) }, tipo = OdTipoBotao.Terciario, icone = OdIcones.Restaurar)
        }
    }
}

@Composable
private fun SorteioCor(e: EstadoGenerico, mudar: (EstadoGenerico) -> Unit) {
    val cor = e.cor
    if (cor == null) EspacoResultado(220.dp, "A cor aparece aqui.") {} else {
        // A cor sorteada é o conteúdo, não a interface: por isso é desenhada como veio.
        val c = Color(0xFF000000.toInt() or cor)
        Box(
            Modifier.fillMaxWidth().height(220.dp).background(c, RoundedCornerShape(OdRaios.painel)).border(OdMedidas.bordaFina, OdTema.cores.borda, RoundedCornerShape(OdRaios.painel)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(NomesCores.nome(cor), style = OdTema.tipografia.uiTitulo, color = textoSobre(c))
                Text(NomesCores.hex(cor), style = OdTema.tipografia.leitura, color = textoSobre(c))
            }
        }
    }
    OdBotao("Sortear cor", {
        val n = Random.nextInt(0x1000000)
        mudar(e.copy(cor = n).comHistorico(TipoSorteio.Cor, "${NomesCores.nome(n)} (${NomesCores.hex(n)})"))
    }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Palette)
}

@Composable
private fun SorteioLetra(e: EstadoGenerico, mudar: (EstadoGenerico) -> Unit) {
    val alfabeto = if (e.letraSemKwyxq) ALFABETO.filter { it !in RARAS } else ALFABETO
    val monte = e.letras.copy(total = alfabeto.size, semRepeticao = e.letraSemRepetir)
    EspacoResultado(96.dp, "A letra aparece aqui.".takeIf { e.ultimaLetra == null }) { AtResultado(e.ultimaLetra.orEmpty()) }
    if (monte.esgotado) {
        AtPainel {
            Text("Todas as letras já saíram.", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
            OdBotao("Começar de novo", { mudar(e.copy(letras = monte.reembaralhar())) }, tipo = OdTipoBotao.Primario, icone = OdIcones.Restaurar)
        }
    } else OdBotao("Sortear letra", {
        val (r, novo) = monte.tirar(1, Random.Default)
        val l = alfabeto[r.first()]
        mudar(e.copy(letras = novo, ultimaLetra = l).comHistorico(TipoSorteio.Letra, l))
    }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.ArrowsShuffle)
    AtPainel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Sem K, W, Y, X e Q", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
            OdInterruptor(e.letraSemKwyxq, { mudar(e.copy(letraSemKwyxq = it, letras = Monte(if (it) 21 else 26))) })
        }
        LinhaSemRepetir(e.letraSemRepetir, { mudar(e.copy(letraSemRepetir = it, letras = monte.reembaralhar())) },
            if (e.letraSemRepetir) "Faltam ${monte.restantes} de ${alfabeto.size}." else null)
    }
}

@Composable
private fun SorteioLista(e: EstadoGenerico, mudar: (EstadoGenerico) -> Unit) {
    var salvas by remember { Armazem.estado(Chaves.LISTAS_SALVAS) { ListasSalvas() } }
    var roleta by rememberEstadoRoleta()
    var editando by remember { mutableStateOf<Int?>(null) }
    val atual = salvas.listas.getOrNull(e.lista)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        salvas.listas.forEachIndexed { i, l -> AtChip(l.nome, i == e.lista, { mudar(e.copy(lista = i, resultadoLista = emptyList())) }) }
        OdBotao("Nova lista", { salvas = salvas.copy(listas = salvas.listas + ListaSalva("Lista ${salvas.listas.size + 1}", emptyList())); editando = salvas.listas.lastIndex; mudar(e.copy(lista = salvas.listas.lastIndex, resultadoLista = emptyList())) }, tipo = OdTipoBotao.Terciario, icone = AtIcones.Plus)
    }
    if (atual == null) { AtAjuda("Crie uma lista para sortear."); return }
    if (e.resultadoLista.isNotEmpty()) AtPainel(titulo = e.tituloResultadoLista) {
        e.resultadoLista.forEach { Text(it, style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto) }
    }
    val monte = (e.montesLista[e.lista] ?: Monte(atual.itens.size)).copy(total = atual.itens.size, semRepeticao = e.listaSemRepetir)
    Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        OdBotao("Sortear item", {
            if (monte.esgotado) return@OdBotao
            val (r, novo) = monte.tirar(1, Random.Default)
            val item = atual.itens[r.first()]
            mudar(e.copy(montesLista = e.montesLista + (e.lista to novo), resultadoLista = listOf(item), tituloResultadoLista = "Sorteado").comHistorico(TipoSorteio.Lista, item))
        }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = AtIcones.ArrowsShuffle, habilitado = atual.itens.isNotEmpty() && !monte.esgotado)
        OdBotao("Embaralhar", {
            val r = atual.itens.shuffled().mapIndexed { i, s -> "${i + 1}. $s" }
            mudar(e.copy(resultadoLista = r, tituloResultadoLista = "Nova ordem"))
        }, icone = AtIcones.ArrowsShuffle, habilitado = atual.itens.size > 1)
    }
    if (monte.esgotado) OdBotao("Todos já saíram: começar de novo", { mudar(e.copy(montesLista = e.montesLista + (e.lista to monte.reembaralhar()))) }, icone = OdIcones.Restaurar)
    AtPainel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AtLinhaContador("Times", e.times, { mudar(e.copy(times = it)) }, Modifier.weight(1f), min = 2, max = 10, passoSegurar = 1)
        }
        OdBotao("Dividir em ${e.times} times", {
            val t = dividirEmTimes(atual.itens, e.times, Random.Default)
            mudar(e.copy(resultadoLista = t.mapIndexed { i, l -> "Time ${i + 1}: ${l.joinToString(", ")}" }, tituloResultadoLista = "Times"))
        }, Modifier.fillMaxWidth(), icone = AtIcones.Users, habilitado = atual.itens.size >= 2)
        LinhaSemRepetir(e.listaSemRepetir, { mudar(e.copy(listaSemRepetir = it, montesLista = e.montesLista - e.lista)) }, if (e.listaSemRepetir) "Faltam ${monte.restantes} de ${atual.itens.size}." else null)
    }
    AtPainel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(atual.nome, style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto)
                AtAjuda(if (atual.itens.isEmpty()) "Lista vazia" else atual.itens.joinToString(", "))
            }
            OdBotaoIcone(AtIcones.Pencil, "Editar a lista", { editando = e.lista })
        }
    }
    editando?.let { i ->
        val l = salvas.listas.getOrNull(i) ?: return@let
        var nome by remember(i) { mutableStateOf(l.nome) }
        var apagar by remember(i) { mutableStateOf(false) }
        var itens by remember(i) { mutableStateOf(l.itens.joinToString("\n")) }
        AtDialogo("Editar a lista", "Um item por linha.", "Salvar", {
            val nova = ListaSalva(nome.ifBlank { l.nome }, itens.lines().map { it.trim() }.filter { it.isNotEmpty() })
            salvas = salvas.copy(listas = salvas.listas.mapIndexed { k, x -> if (k == i) nova else x })
            mudar(e.copy(montesLista = e.montesLista - i, resultadoLista = emptyList())); editando = null
        }, { editando = null }) {
            AtCampoTexto(nome, { nome = it }, "Nome da lista")
            OutlinedTextField(itens, { itens = it }, label = { Text("Itens") }, textStyle = OdTema.tipografia.ui, modifier = Modifier.fillMaxWidth().height(200.dp).padding(top = OdEspacos.e2))
            // Dois toques: uma lista digitada à mão não pode sumir por um esbarrão.
            OdBotao(if (apagar) "Apagar mesmo?" else "Apagar a lista", {
                if (!apagar) { apagar = true; return@OdBotao }
                salvas = salvas.copy(listas = salvas.listas.filterIndexed { k, _ -> k != i })
                mudar(e.semLista(i)); roleta = roleta.semLista(i); editando = null
            }, Modifier.padding(top = OdEspacos.e2), tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
        }
    }
}

@Composable
private fun SorteioPais(e: EstadoGenerico, mudar: (EstadoGenerico) -> Unit) {
    val candidatos = Paises.todos.filter { e.continentes.isEmpty() || it.continente in e.continentes }
    val livres = if (e.paisSemRepetir) candidatos.filter { it.codigo !in e.paisesSaidos } else candidatos
    val pais = Paises.todos.firstOrNull { it.codigo == e.ultimoPais }
    EspacoResultado(190.dp, "O país aparece aqui.".takeIf { pais == null }) {
        pais?.let { p ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(p.bandeira, style = OdTema.tipografia.leituraDestaque.copy(fontSize = OdTema.tipografia.leituraDestaque.fontSize * 3))
            Text(p.nome, style = OdTema.tipografia.uiTitulo, color = OdTema.cores.texto, textAlign = TextAlign.Center)
            AtAjuda(p.continente.nome)
        }
        }
    }
    if (livres.isEmpty() && candidatos.isNotEmpty()) {
        OdBotao("Todos já saíram: começar de novo", { mudar(e.copy(paisesSaidos = e.paisesSaidos.filter { c -> candidatos.none { it.codigo == c } })) }, Modifier.fillMaxWidth(), icone = OdIcones.Restaurar)
    } else OdBotao("Sortear país", {
        val p = livres.random()
        mudar(e.copy(ultimoPais = p.codigo, paisesSaidos = if (e.paisSemRepetir) e.paisesSaidos + p.codigo else e.paisesSaidos).comHistorico(TipoSorteio.Pais, "${p.bandeira} ${p.nome}"))
    }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.World, habilitado = livres.isNotEmpty())
    AtPainel(titulo = "Continentes") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AtChip("Todos", e.continentes.isEmpty(), { mudar(e.copy(continentes = emptySet())) })
            Continente.entries.forEach { c -> AtChip(c.nome, c in e.continentes, { mudar(e.copy(continentes = if (c in e.continentes) e.continentes - c else e.continentes + c)) }) }
        }
        LinhaSemRepetir(e.paisSemRepetir, { mudar(e.copy(paisSemRepetir = it, paisesSaidos = emptyList())) }, if (e.paisSemRepetir) "Faltam ${livres.size} de ${candidatos.size}." else null)
    }
}

private const val MASCARA_DATA = "##/##/####"
private const val MASCARA_HORA = "##:##"
private val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val FORMATO_RESULTADO: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))

@Composable
private fun SorteioData(e: EstadoGenerico, mudar: (EstadoGenerico) -> Unit) {
    val hoje = LocalDate.now()
    val de = runCatching { LocalDate.parse(e.dataDe, FORMATO_DATA) }.getOrNull()
    val ate = runCatching { LocalDate.parse(e.dataAte, FORMATO_DATA) }.getOrNull()
    val hDe = runCatching { LocalTime.parse(e.horaDe, FORMATO_HORA) }.getOrNull()
    val hAte = runCatching { LocalTime.parse(e.horaAte, FORMATO_HORA) }.getOrNull()
    val valido = de != null && ate != null && !ate.isBefore(de) && (!e.comHorario || (hDe != null && hAte != null && !hAte.isBefore(hDe)))
    EspacoResultado(96.dp, "A data aparece aqui.".takeIf { e.ultimaData == null }) {
        Text(e.ultimaData.orEmpty(), style = OdTema.tipografia.uiTitulo, color = OdTema.cores.texto, textAlign = TextAlign.Center)
    }
    OdBotao("Sortear", {
        val dia = de!!.plusDays(Random.nextLong(ate!!.toEpochDay() - de.toEpochDay() + 1))
        val texto = if (e.comHorario) {
            val seg = Random.nextInt(hDe!!.toSecondOfDay() / 60, hAte!!.toSecondOfDay() / 60 + 1)
            val hora = LocalTime.ofSecondOfDay(seg * 60L)
            "${FORMATO_RESULTADO.format(dia)} às ${FORMATO_HORA.format(hora)}"
        } else FORMATO_RESULTADO.format(dia)
        mudar(e.copy(ultimaData = texto).comHistorico(TipoSorteio.Data, texto))
    }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = AtIcones.Calendar, habilitado = valido)
    AtPainel(titulo = "Intervalo") {
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AtCampoMascara(e.dataDe, { mudar(e.copy(dataDe = it)) }, "De", MASCARA_DATA, Modifier.weight(1f))
            AtCampoMascara(e.dataAte, { mudar(e.copy(dataAte = it)) }, "Até", MASCARA_DATA, Modifier.weight(1f))
        }
        if (e.dataDe.isEmpty() && e.dataAte.isEmpty()) OdBotao("Usar os próximos 30 dias", {
            mudar(e.copy(dataDe = FORMATO_DATA.format(hoje), dataAte = FORMATO_DATA.format(hoje.plusDays(30))))
        }, tipo = OdTipoBotao.Terciario)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Sortear também o horário", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
            OdInterruptor(e.comHorario, { mudar(e.copy(comHorario = it)) })
        }
        if (e.comHorario) Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            AtCampoMascara(e.horaDe, { mudar(e.copy(horaDe = it)) }, "Das", MASCARA_HORA, Modifier.weight(1f))
            AtCampoMascara(e.horaAte, { mudar(e.copy(horaAte = it)) }, "Até", MASCARA_HORA, Modifier.weight(1f))
        }
        if (!valido) AtAjuda("Digite só os números: dia, mês e ano (e hora e minuto nos horários). O fim vem depois do começo.")
    }
}

/** Um tipo de sorteio na grade: ícone e nome; o escolhido fica destacado (borda grossa e fundo da cor primária). */
@Composable
private fun BlocoTipo(t: TipoSorteio, escolhido: Boolean, modifier: Modifier, aoClicar: () -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.controle)
    Column(
        modifier.heightIn(min = 72.dp).clip(forma)
            .background(if (escolhido) c.primaria.fundo else c.superficieSutil, forma)
            .border(if (escolhido) 2.dp else OdMedidas.bordaFina, if (escolhido) c.primaria.cor else c.bordaControle, forma)
            .selectable(escolhido, role = Role.Tab, onClick = aoClicar)
            .padding(OdEspacos.e2),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(t.icone, null, Modifier.size(24.dp), tint = if (escolhido) c.primaria.texto else c.texto2)
        Text(t.nome, style = OdTema.tipografia.uiMedio, color = c.texto, textAlign = TextAlign.Center, maxLines = 2)
    }
}
