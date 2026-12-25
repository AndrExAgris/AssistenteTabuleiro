package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras

import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import io.github.andrexagris.assistentetabuleiro.ui.kit.acimaDoTeclado
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.andrexagris.assistentetabuleiro.logica.Categoria
import io.github.andrexagris.assistentetabuleiro.logica.ExpansaoSW
import io.github.andrexagris.assistentetabuleiro.logica.FichaSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.SeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.opendesign.OdCor
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdFamilia
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---------------------------------------------------------------- formas dos selos e dos campos

/** Engrenagem de [dentes] dentes. */
private fun engrenagem(dentes: Int = 8) = GenericShape { s, _ ->
    val cx = s.width / 2; val cy = s.height / 2
    val fora = minOf(cx, cy); val dentro = fora * 0.80f
    val passos = dentes * 4
    for (k in 0 until passos) {
        // Cada dente: subida, topo, descida e vale, com os lados um pouco inclinados.
        val r = if (k % 4 == 1 || k % 4 == 2) fora else dentro
        val a = 2 * PI * (k + if (k % 4 == 0 || k % 4 == 2) 0.15 else -0.15) / passos - PI / 2
        val x = cx + r * cos(a).toFloat(); val y = cy + r * sin(a).toFloat()
        if (k == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Polígono de cantos arredondados (triângulo, hexágono, losango), com [raio] em fração do lado menor. */
private fun poligono(pontos: List<Offset>, raio: Float = 0.14f) = GenericShape { s, _ ->
    val p = pontos.map { Offset(it.x * s.width, it.y * s.height) }
    val r = raio * minOf(s.width, s.height)
    fun rumo(de: Offset, para: Offset, d: Float): Offset {
        val v = para - de; val l = v.getDistance()
        return de + v * (minOf(d, l / 2) / l)
    }
    p.indices.forEach { i ->
        val ant = p[(i - 1 + p.size) % p.size]; val atual = p[i]; val prox = p[(i + 1) % p.size]
        val a = rumo(atual, ant, r); val b = rumo(atual, prox, r)
        if (i == 0) moveTo(a.x, a.y) else lineTo(a.x, a.y)
        quadraticTo(atual.x, atual.y, b.x, b.y)
    }
    close()
}

private val TRIANGULO = poligono(listOf(Offset(0.5f, 0.02f), Offset(0.98f, 0.92f), Offset(0.02f, 0.92f)), 0.16f)
private val HEXAGONO = poligono((0 until 6).map { k -> val a = PI / 3 * k; Offset(0.5f + 0.5f * cos(a).toFloat(), 0.5f + 0.47f * sin(a).toFloat()) }, 0.10f)
private val LOSANGO = poligono(listOf(Offset(0.5f, 0f), Offset(1f, 0.5f), Offset(0.5f, 1f), Offset(0f, 0.5f)), 0.12f)
private val ESCUDO = GenericShape { s, _ ->
    val w = s.width; val h = s.height
    moveTo(w * 0.5f, 0f)
    cubicTo(w * 0.72f, h * 0.10f, w * 0.88f, h * 0.10f, w, h * 0.12f)
    cubicTo(w, h * 0.55f, w * 0.82f, h * 0.82f, w * 0.5f, h)
    cubicTo(w * 0.18f, h * 0.82f, 0f, h * 0.55f, 0f, h * 0.12f)
    cubicTo(w * 0.12f, h * 0.10f, w * 0.28f, h * 0.10f, w * 0.5f, 0f)
    close()
}
private val QUADRADO = RoundedCornerShape(28)
private val TABUA = RoundedCornerShape(percent = 22)
private val ENGRENAGEM = engrenagem()

// ---------------------------------------------------------------- páginas

/** Um campo de valor: ícone do cabeçalho, forma, se aceita negativo, e onde fica na ficha. */
private class CampoSW(
    val nome: String,
    val icone: ImageVector,
    val forma: Shape,
    val negativo: Boolean,
    val ler: (FichaSeteWonders) -> Int,
    val gravar: (FichaSeteWonders, Int) -> FichaSeteWonders,
    /** Campo que só existe com esta expansão ligada, numa página do jogo base. */
    val expansao: ExpansaoSW? = null,
)

/** Uma página da pontuação: uma categoria da folha (ou o total, sem [categoria]). */
private class PaginaSW(
    val nome: String,
    val categoria: Categoria?,
    val icone: ImageVector,
    val selo: Shape,
    val regra: String,
    val todosOsCampos: List<CampoSW>,
    /** O que cada expansão muda nesta página. */
    val extras: Map<ExpansaoSW, String> = emptyMap(),
) {
    fun campos(ex: Set<ExpansaoSW>) = todosOsCampos.filter { it.expansao == null || it.expansao in ex }
    fun regraCom(ex: Set<ExpansaoSW>) = (listOf(regra) + extras.filterKeys { it in ex }.values).joinToString("\n\n")
}

/** As páginas desta partida: as do jogo base, as das expansões ligadas e o total. */
private fun paginasDe(ex: Set<ExpansaoSW>) = paginas.filter { it.categoria?.expansao.let { x -> x == null || x in ex } }

private val paginas = listOf(
    PaginaSW(
        "Militar", Categoria.Militar, AtIcones.Sword, ESCUDO,
        "Some as fichas de conflito que você ganhou no fim de cada era: vitória vale +1 na era I, +3 na II e +5 na III, e cada derrota vale −1. Digite o total (pode ser negativo).",
        listOf(CampoSW("Fichas militares", AtIcones.Sword, ESCUDO, true, { it.militar }, { f, v -> f.copy(militar = v) })),
    ),
    PaginaSW(
        "Tesouro", Categoria.Moedas, AtIcones.Coin, CircleShape,
        "Cada 3 moedas valem 1 ponto, arredondando para baixo. Digite quantas moedas você tem; o app faz a conta. Em empate no total, vence quem tem mais moedas.",
        listOf(CampoSW("Moedas", AtIcones.Coin, CircleShape, false, { it.moedas }, { f, v -> f.copy(moedas = v) }), CampoSW("Pontos de dívida", AtIcones.ReceiptTax, QUADRADO, false, { it.dividas }, { f, v -> f.copy(dividas = v) }, ExpansaoSW.Cities)),
        mapOf(ExpansaoSW.Cities to "Cities: no segundo campo, some o valor das suas fichas de dívida (1 ou 5 cada). O app tira esses pontos aqui, como na folha do jogo."),
    ),
    PaginaSW(
        "Maravilha", Categoria.Maravilha, AtIcones.BuildingMonument, TRIANGULO,
        "Some os pontos de vitória das etapas da maravilha que você construiu (só as etapas que mostram pontos).",
        listOf(CampoSW("Pontos da maravilha", AtIcones.BuildingMonument, TRIANGULO, false, { it.maravilha }, { f, v -> f.copy(maravilha = v) })),
    ),
    PaginaSW(
        "Civil", Categoria.Civis, AtIcones.BuildingBank, QUADRADO,
        "Some os pontos de vitória das cartas azuis (estruturas civis).",
        listOf(CampoSW("Pontos das cartas azuis", AtIcones.BuildingBank, QUADRADO, false, { it.civis }, { f, v -> f.copy(civis = v) }), CampoSW("Pontos da frota azul", AtIcones.Ship, ESCUDO, false, { it.frotaAzul }, { f, v -> f.copy(frotaAzul = v) }, ExpansaoSW.Armada)),
        mapOf(ExpansaoSW.Armada to "Armada: no segundo campo, digite os pontos da casa em que está a sua frota azul."),
    ),
    PaginaSW(
        "Comércio", Categoria.Comercio, AtIcones.BuildingStore, HEXAGONO,
        "Some os pontos das cartas amarelas. Só algumas da era III dão pontos (por cartas suas ou por etapas da maravilha); as das eras I e II não dão.",
        listOf(CampoSW("Pontos das cartas amarelas", AtIcones.BuildingStore, HEXAGONO, false, { it.comercio }, { f, v -> f.copy(comercio = v) })),
    ),
    PaginaSW(
        "Guildas", Categoria.Guildas, AtIcones.UsersGroup, LOSANGO,
        "Some os pontos das cartas roxas. Cada guilda diz como pontua, quase sempre contando cartas das cidades vizinhas. A Guilda dos Cientistas não dá pontos aqui: ela vira um curinga na ciência.",
        listOf(CampoSW("Pontos das guildas", AtIcones.UsersGroup, LOSANGO, false, { it.guildas }, { f, v -> f.copy(guildas = v) })),
        mapOf(ExpansaoSW.Armada to "Armada: cada carta roxa vale no máximo 10 pontos."),
    ),
    PaginaSW(
        "Ciência", Categoria.Ciencia, AtIcones.Flask, ENGRENAGEM,
        "Conte cada símbolo: engrenagens, tábuas e compassos. Cada tipo vale o número de símbolos ao quadrado, e cada trio completo (um de cada) vale mais 7. Exemplo: 3 engrenagens, 2 tábuas e 1 compasso = 9 + 4 + 1 + 7 = 21.\n\n" +
            "Coringa: cada um vale o símbolo que você quiser (Babilônia e Guilda dos Cientistas). Digite quantos você tem; o app escolhe onde cada um rende mais.",
        listOf(
            CampoSW("Engrenagens", AtIcones.Settings, ENGRENAGEM, false, { it.engrenagens }, { f, v -> f.copy(engrenagens = v) }),
            CampoSW("Tábuas", AtIcones.Script, TABUA, false, { it.tabuas }, { f, v -> f.copy(tabuas = v) }),
            CampoSW("Compassos", AtIcones.Geometry, TRIANGULO, false, { it.compassos }, { f, v -> f.copy(compassos = v) }),
            CampoSW("Coringas", AtIcones.Sparkles, CircleShape, false, { it.curingas }, { f, v -> f.copy(curingas = v) }),
        ),
    ),
    PaginaSW(
        "Líderes", Categoria.Lideres, AtIcones.Crown, QUADRADO,
        "Leaders: some os pontos de vitória dos líderes que você recrutou. Os líderes com símbolo de ciência ou escudo contam nas outras páginas.",
        listOf(CampoSW("Pontos dos líderes", AtIcones.Crown, QUADRADO, false, { it.lideres }, { f, v -> f.copy(lideres = v) })),
    ),
    PaginaSW(
        "Cidades", Categoria.Cidades, AtIcones.BuildingSkyscraper, LOSANGO,
        "Cities: some os pontos de vitória das cartas pretas. As dívidas vão na página Tesouro.",
        listOf(CampoSW("Pontos das cartas pretas", AtIcones.BuildingSkyscraper, LOSANGO, false, { it.cidades }, { f, v -> f.copy(cidades = v) })),
    ),
    PaginaSW(
        "Naval", Categoria.Naval, AtIcones.Anchor, ESCUDO,
        "Armada: some as fichas de conflito naval. As vitórias valem 3 ou 1 na era I, 5 ou 3 na II e 7 ou 5 na III, e as derrotas −1, −2 e −3. Digite o total (pode ser negativo).",
        listOf(CampoSW("Fichas navais", AtIcones.Anchor, ESCUDO, true, { it.naval }, { f, v -> f.copy(naval = v) })),
    ),
    PaginaSW(
        "Ilhas", Categoria.Ilhas, AtIcones.Beach, CircleShape,
        "Armada: some os pontos de vitória das suas cartas de ilha.",
        listOf(CampoSW("Pontos das ilhas", AtIcones.Beach, CircleShape, false, { it.ilhas }, { f, v -> f.copy(ilhas = v) })),
    ),
    PaginaSW(
        "Edifícios", Categoria.Edificio, AtIcones.BuildingArch, HEXAGONO,
        "Edifice: some os pontos das suas peças de participação e tire as fichas de dívida (2, 3 ou 5 cada). Digite o total (pode ser negativo).",
        listOf(CampoSW("Pontos dos edifícios", AtIcones.BuildingArch, HEXAGONO, true, { it.edificio }, { f, v -> f.copy(edificio = v) })),
    ),
    PaginaSW(
        "Total", null, AtIcones.Trophy, CircleShape,
        "O total é a soma de todas as categorias. Em empate, vence quem tem mais moedas; se as moedas também empatarem, a vitória é dividida.",
        emptyList(),
    ),
)

/** Cor de cada categoria, das famílias do tema (as cores da folha: vermelho, amarelo, azul, roxo, verde). */
@Composable
private fun familia(c: Categoria?): OdFamilia {
    val t = OdTema.cores
    return when (c) {
        Categoria.Militar -> t.erro
        Categoria.Moedas -> t.aviso
        Categoria.Maravilha -> t.familias[OdCor.Cobre.ordinal]
        Categoria.Civis -> t.info
        Categoria.Comercio -> t.familias[OdCor.Laranja.ordinal]
        Categoria.Guildas -> t.familias[OdCor.Violeta.ordinal]
        Categoria.Ciencia -> t.sucesso
        Categoria.Lideres -> t.familias[OdCor.Dourado.ordinal]
        Categoria.Cidades -> t.familias[OdCor.Grafite.ordinal]
        Categoria.Naval -> t.familias[OdCor.AzulAbissal.ordinal]
        Categoria.Ilhas -> t.familias[OdCor.VerdePetroleo.ordinal]
        Categoria.Edificio -> t.familias[OdCor.Ameixa.ordinal]
        null -> t.primaria
    }
}

private val TAM_CAMPO: Dp = 54.dp
private val ESPACO_CAMPO: Dp = 6.dp

/**
 * Pontuação de fim de jogo, uma categoria por página, na ordem da folha. Arrastar para o lado passa de categoria;
 * os selos no topo mostram onde se está e levam direto a qualquer uma.
 */
@Composable
fun PontuacaoSeteWonders(padding: PaddingValues, e: EstadoSeteWonders, mudar: (EstadoSeteWonders) -> Unit) {
    val c = OdTema.cores
    val paginas = remember(e.expansoes) { paginasDe(e.expansoes) }
    val pager = rememberPagerState(initialPage = e.pagina.coerceIn(0, paginas.lastIndex)) { paginas.size }
    val escopo = rememberCoroutineScope()
    val selos = rememberLazyListState()
    var explicando by remember { mutableStateOf<PaginaSW?>(null) }
    var focarPagina by remember { mutableStateOf<Int?>(null) }
    val foco = LocalFocusManager.current
    LaunchedEffect(pager.currentPage) {
        if (pager.currentPage != e.pagina) mudar(e.copy(pagina = pager.currentPage))
        selos.animateScrollToItem((pager.currentPage - 1).coerceAtLeast(0))
    }
    Column(Modifier.fillMaxSize().acimaDoTeclado(padding).padding(padding)) {
        // Título.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = OdMedidas.gradeMargemCompacta, vertical = OdEspacos.e2),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2),
        ) {
            Icon(AtIcones.BuildingMonument, null, Modifier.size(22.dp), tint = c.primaria.texto)
            Text("PONTUAÇÃO", style = OdTema.tipografia.uiSubtitulo.copy(letterSpacing = 0.25.em, fontWeight = FontWeight.SemiBold), color = c.texto)
        }
        HorizontalDivider(Modifier.padding(horizontal = OdMedidas.gradeMargemCompacta), thickness = OdMedidas.bordaFina, color = c.borda)
        // Selos das categorias.
        LazyRow(
            state = selos,
            contentPadding = PaddingValues(horizontal = OdMedidas.gradeMargemCompacta, vertical = OdEspacos.e3),
            horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(paginas) { k, p ->
                Selo(p, ativo = k == pager.currentPage) { escopo.launch { pager.animateScrollToPage(k) } }
            }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { k ->
            val p = paginas[k]
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = OdMedidas.gradeMargemCompacta)) {
                val campos = p.campos(e.expansoes)
                CabecalhoPagina(p, campos) { explicando = p }
                val focos = remember(e.jogadores.size, k) { List(e.jogadores.size * campos.size) { FocusRequester() } }
                // Chegou aqui pelo "próximo" do teclado: continua digitando no primeiro jogador.
                LaunchedEffect(focarPagina, pager.settledPage) {
                    if (focarPagina == k && pager.settledPage == k) { focos.firstOrNull()?.requestFocus(); focarPagina = null }
                }
                e.jogadores.forEachIndexed { i, j ->
                    LinhaJogador(
                        p, campos, e.expansoes, j.nome, j.ficha, focos.drop(i * campos.size).take(campos.size),
                        // Próximo: o mesmo campo do jogador de baixo; no último, a próxima coluna e depois a próxima página.
                        aoAvancar = { n ->
                            val coluna = campos.size
                            val alvo = if (i < e.jogadores.lastIndex) (i + 1) * coluna + n else if (n < coluna - 1) n + 1 else -1
                            if (alvo >= 0) focos[alvo].requestFocus()
                            else {
                                if (paginas[k + 1].todosOsCampos.isEmpty()) foco.clearFocus() else focarPagina = k + 1
                                escopo.launch { pager.animateScrollToPage(k + 1) }
                            }
                        },
                    ) { ficha ->
                        mudar(e.copy(jogadores = e.jogadores.mapIndexed { n, x -> if (n == i) x.copy(ficha = ficha) else x }))
                    }
                    HorizontalDivider(thickness = OdMedidas.bordaFina, color = c.borda)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = OdMedidas.gradeMargemCompacta, vertical = OdEspacos.e3),
            horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2),
        ) {
            OdBotao("Jogadores", { mudar(e.copy(etapa = EtapaSeteWonders.Jogadores)) }, icone = OdIcones.Voltar)
            OdBotao("Contabilizar", { mudar(e.copy(etapa = EtapaSeteWonders.Resultado)) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = AtIcones.Trophy, navega = true)
        }
    }
    explicando?.let { p ->
        OdDialogo("Como pontuar: ${p.nome.lowercase()}", p.regraCom(e.expansoes), "Entendi", { explicando = null }, { explicando = null }, cancelar = null)
    }
}

/** Selo de uma categoria: cinza quando inativo; o ativo fica colorido e mostra o nome ao lado. */
@Composable
fun SeloCategoria(c: Categoria?, ativo: Boolean, modifier: Modifier = Modifier, tamanho: Dp = 44.dp) {
    val p = paginas.first { it.categoria == c }
    val f = familia(c)
    val t = OdTema.cores
    Box(
        modifier.size(tamanho).background(if (ativo) f.cor else t.superficieSutil, p.selo)
            .border(OdMedidas.bordaFina, if (ativo) f.cor else t.borda, p.selo),
        contentAlignment = Alignment.Center,
    ) {
        Icon(p.icone, null, Modifier.size(tamanho * 0.48f).padding(top = if (p.selo === TRIANGULO) tamanho * 0.08f else 0.dp), tint = if (ativo) f.sobre else t.texto2)
    }
}

@Composable
private fun Selo(p: PaginaSW, ativo: Boolean, aoClicar: () -> Unit) {
    val f = familia(p.categoria)
    val forma = RoundedCornerShape(OdRaios.total)
    Row(
        Modifier.heightIn(min = OdMedidas.alvoToque)
            .then(if (ativo) Modifier.background(f.fundo, forma) else Modifier)
            .clickable(role = Role.Tab, onClickLabel = p.nome, onClick = aoClicar)
            .semantics(mergeDescendants = true) { contentDescription = p.nome + if (ativo) ", aberta" else "" }
            .padding(end = if (ativo) OdEspacos.e3 else 0.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2),
    ) {
        SeloCategoria(p.categoria, ativo)
        if (ativo) Text(p.nome.uppercase(), style = OdTema.tipografia.uiMedio.copy(letterSpacing = 0.12.em, fontWeight = FontWeight.Bold), color = f.texto)
    }
}

/**
 * "JOGADOR", o botão "Como pontuar ?" e, à direita, os ícones dos campos da página. Com muitos campos (a ciência), os
 * ícones vão para uma linha própria, para o botão não quebrar.
 */
@Composable
private fun CabecalhoPagina(p: PaginaSW, campos: List<CampoSW>, aoExplicar: () -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.total)
    val icones: @Composable () -> Unit = {
        if (p.categoria == null) {
            Icon(AtIcones.Trophy, "Total", Modifier.size(22.dp), tint = c.texto2)
        } else {
            Row(Modifier.padding(horizontal = ESPACO_CAMPO), horizontalArrangement = Arrangement.spacedBy(ESPACO_CAMPO)) {
                campos.forEach { campo ->
                    Box(Modifier.width(TAM_CAMPO), contentAlignment = Alignment.Center) { Icon(campo.icone, campo.nome, Modifier.size(22.dp), tint = c.texto2) }
                }
            }
        }
    }
    val emDuas = campos.size > 2
    Column(Modifier.fillMaxWidth().padding(vertical = OdEspacos.e2)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("JOGADOR", style = OdTema.tipografia.uiPequeno.copy(letterSpacing = 0.15.em, fontWeight = FontWeight.SemiBold), color = c.texto2)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.heightIn(min = OdMedidas.alvoToque).clickable(role = Role.Button, onClickLabel = "Como pontuar", onClick = aoExplicar),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "COMO PONTUAR ?", style = OdTema.tipografia.uiPequeno.copy(letterSpacing = 0.08.em, fontWeight = FontWeight.SemiBold), color = c.texto,
                        maxLines = 1, softWrap = false,
                        modifier = Modifier.border(OdMedidas.bordaFina, c.bordaControle, forma).padding(horizontal = OdEspacos.e3, vertical = 6.dp),
                    )
                }
            }
            if (!emDuas) icones()
        }
        if (emDuas) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { icones() }
    }
}

/** Nome à esquerda e, à direita, a pílula com os campos da categoria (ou o total, na última página). */
@Composable
private fun LinhaJogador(p: PaginaSW, campos: List<CampoSW>, expansoes: Set<ExpansaoSW>, nome: String, ficha: FichaSeteWonders, focos: List<FocusRequester>, aoAvancar: (Int) -> Unit, aoMudar: (FichaSeteWonders) -> Unit) {
    val c = OdTema.cores
    val pts = SeteWonders.pontuar(ficha, expansoes)
    Row(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(vertical = OdEspacos.e2), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(nome, style = OdTema.tipografia.uiSubtitulo, color = c.texto, maxLines = 1)
            // Onde o digitado não é o próprio resultado, mostra quantos pontos deu.
            val nota = p.categoria?.takeIf { it == Categoria.Moedas || campos.size > 1 }?.let { "${pts[it]} ponto${if (pts[it] == 1) "" else "s"}".replace('-', '−') }
            if (nota != null) Text(nota, style = OdTema.tipografia.uiPequeno, color = c.texto2)
            Text("Total ${pts.total}", style = OdTema.tipografia.uiPequeno.copy(fontWeight = FontWeight.SemiBold), color = c.primaria.texto)
        }
        if (p.categoria == null) {
            Text(pts.total.toString(), style = OdTema.tipografia.leituraDestaque, color = c.texto)
        } else {
            val f = familia(p.categoria)
            // Derrotas somam pontos negativos e os teclados numéricos escondem o menos.
            campos.singleOrNull()?.takeIf { it.negativo }?.let { campo ->
                OdBotao("+/−", { aoMudar(campo.gravar(ficha, -campo.ler(ficha))) }, Modifier.padding(end = OdEspacos.e2).semantics { contentDescription = "Trocar o sinal de $nome" }, tipo = OdTipoBotao.Terciario, habilitado = campo.ler(ficha) != 0)
            }
            Row(
                Modifier.background(c.superficieSutil, RoundedCornerShape(OdRaios.total)).padding(ESPACO_CAMPO),
                horizontalArrangement = Arrangement.spacedBy(ESPACO_CAMPO),
            ) {
                campos.forEachIndexed { n, campo ->
                    CampoForma(campo.ler(ficha), campo.forma, f, campo.negativo, "${campo.nome} de $nome", Modifier.focusRequester(focos[n]), { aoAvancar(n) }) { v -> aoMudar(campo.gravar(ficha, v ?: 0)) }
                }
            }
        }
    }
}

/** Campo numérico no formato do símbolo, preenchido na cor da categoria. Mostra vazio para 0, para digitar direto. */
@Composable
private fun CampoForma(valor: Int, forma: Shape, f: OdFamilia, negativo: Boolean, descricao: String, modifier: Modifier, aoAvancar: () -> Unit, aoMudar: (Int?) -> Unit) {
    var texto by remember(valor) { mutableStateOf(if (valor == 0) "" else valor.toString()) }
    BasicTextField(
        value = texto,
        onValueChange = { novo ->
            val limpo = novo.replace('−', '-').filterIndexed { i, ch -> ch.isDigit() || (negativo && ch == '-' && i == 0) }.take(3)
            texto = limpo
            aoMudar(limpo.toIntOrNull())
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (negativo) KeyboardType.Phone else KeyboardType.Number, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { aoAvancar() }),
        textStyle = OdTema.tipografia.uiTitulo.copy(color = f.sobre, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold),
        cursorBrush = SolidColor(f.sobre),
        modifier = modifier.size(TAM_CAMPO).background(f.cor, forma).semantics { contentDescription = descricao },
        decorationBox = { campo ->
            // No triângulo o meio visual fica mais embaixo.
            Box(Modifier.fillMaxSize().padding(top = if (forma === TRIANGULO) 12.dp else 0.dp, start = 4.dp, end = 4.dp), contentAlignment = Alignment.Center) {
                if (texto.isEmpty()) Text("0", style = OdTema.tipografia.uiTitulo.copy(fontWeight = FontWeight.Bold), color = f.sobre.copy(alpha = 0.45f))
                campo()
            }
        },
    )
}

/** Nome da categoria como aparece na pontuação (Tesouro, Civil…). */
fun nomePagina(c: Categoria): String = paginas.first { it.categoria == c }.nome
