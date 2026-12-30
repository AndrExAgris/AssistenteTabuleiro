package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import kotlinx.serialization.Serializable
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.AoSairDaTela
import androidx.compose.runtime.MutableState
import io.github.andrexagris.assistentetabuleiro.logica.RelogioMagic
import io.github.andrexagris.assistentetabuleiro.logica.descreverMudanca
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.activity.compose.LocalActivity
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TravarRetrato
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.ContadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.SemBarrasDoSistema
import io.github.andrexagris.assistentetabuleiro.ui.kit.girado
import io.github.andrexagris.assistentetabuleiro.ui.kit.toqueSegurar
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdTema
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs
import kotlin.random.Random

/** Lugar de um bloco na tela, em frações da largura e da altura, e o giro para ficar de frente para o jogador. */
data class Lugar(val esq: Float, val topo: Float, val dir: Float, val base: Float, val graus: Int) {
    /**
     * O botão central (centro da tela) cai no meio da borda de cima deste bloco, como o jogador o vê?
     * Nesse caso o nome desce para o botão não cobrir. Nos cantos do bloco ele não atrapalha o nome centralizado.
     */
    val botaoNoTopo: Boolean
        get() {
            val e = 0.001f
            val (naBorda, s) = when (graus) {
                0 -> (abs(topo - .5f) < e) to (.5f - esq) / (dir - esq)
                180 -> (abs(base - .5f) < e) to (dir - .5f) / (dir - esq)
                90 -> (abs(dir - .5f) < e) to (.5f - topo) / (base - topo)
                else -> (abs(esq - .5f) < e) to (base - .5f) / (base - topo)
            }
            return naBorda && s in .15f..0.85f
        }

    /**
     * Este lugar como é visto por quem está sentado no lado girado [graus] (o conteúdo girado [graus] no sentido
     * horário volta a coincidir com a tela). Serve para desenhar a mesa dentro de um pop-up virado para um jogador.
     */
    fun vistoDe(graus: Int): Lugar = when (((graus % 360) + 360) % 360) {
        90 -> Lugar(topo, 1 - dir, base, 1 - esq, 0)
        180 -> Lugar(1 - dir, 1 - base, 1 - esq, 1 - topo, 0)
        270 -> Lugar(1 - base, esq, 1 - topo, dir, 0)
        else -> copy(graus = 0)
    }
}

/**
 * Distribuição dos blocos por número de jogadores (celular deitado na mesa, em retrato). O jogador 1 fica embaixo
 * à esquerda e os outros seguem no sentido horário (com 4: 1 embaixo à esquerda, 2 em cima à esquerda, 3 em cima
 * à direita, 4 embaixo à direita). Em todas, o centro da tela fica numa divisa entre blocos, onde vai o botão central.
 * Esquerda gira 90° (o "chão" do bloco aponta para a borda esquerda), direita 270°, topo 180°.
 */
fun lugares(n: Int): List<Lugar> = when (n) {
    2 -> listOf(Lugar(0f, .5f, 1f, 1f, 0), Lugar(0f, 0f, 1f, .5f, 180))
    3 -> listOf(Lugar(0f, .5f, .5f, 1f, 90), Lugar(0f, 0f, 1f, .5f, 180), Lugar(.5f, .5f, 1f, 1f, 270))
    4 -> listOf(Lugar(0f, .5f, .5f, 1f, 90), Lugar(0f, 0f, .5f, .5f, 90), Lugar(.5f, 0f, 1f, .5f, 270), Lugar(.5f, .5f, 1f, 1f, 270))
    5 -> listOf(
        Lugar(0f, .5f, .5f, 1f, 90), Lugar(0f, .2f, .5f, .5f, 90),
        Lugar(0f, 0f, 1f, .2f, 180),
        Lugar(.5f, .2f, 1f, .5f, 270), Lugar(.5f, .5f, 1f, 1f, 270),
    )
    else -> listOf(
        Lugar(0f, .5f, .5f, .8f, 90), Lugar(0f, .2f, .5f, .5f, 90),
        Lugar(0f, 0f, 1f, .2f, 180),
        Lugar(.5f, .2f, 1f, .5f, 270), Lugar(.5f, .5f, 1f, .8f, 270),
        Lugar(0f, .8f, 1f, 1f, 0),
    )
}

const val CHAVE_MAGIC = "magic.partida"
const val CHAVE_RELOGIO_MAGIC = "magic.relogio"

/** Aplica uma mudança à partida a partir do estado mais novo. */
typealias Atualizar = ((PartidaMagic) -> PartidaMagic) -> Unit

/** Pop-up grande aberto por um jogador: perfil, marcadores, dano de comandante ou a mana do pool dele. */
enum class PainelBloco { Dano, Contadores, Perfil, Mana }

const val CHAVE_DESFAZER_MAGIC = "magic.desfazer"

/** O fim da fila do Desfazer, guardado ao sair da tela. Só vale para a partida [de]: a que estava na mesa nessa hora. */
@Serializable
data class DesfazerMagic(val de: PartidaMagic? = null, val partidas: List<PartidaMagic> = emptyList())

/** Quantas mudanças o Desfazer lembra depois que o Android fecha o app. Poucas: o arquivo inteiro é regravado a cada toque. */
private const val DESFAZERES_SALVOS = 15

/**
 * O histórico do Desfazer vive enquanto o app está aberto: abrir um utilitário e voltar para a partida não o perde. Ao
 * sair da tela o fim da fila é gravado (e não a cada toque), para um Reiniciar sem querer ter volta mesmo se o Android
 * fechar o app.
 */
private object HistoricoMagic {
    private var dono: Any? = null
    private var importacoes = 0
    private var fila = ArrayDeque<PartidaMagic>()

    fun de(estado: MutableState<PartidaMagic>): ArrayDeque<PartidaMagic> {
        // Depois de importar um arquivo, desfazer não pode trazer a partida de antes.
        if (dono !== estado || importacoes != Armazem.importacoes) { dono = estado; importacoes = Armazem.importacoes; fila = ArrayDeque(salvas(estado.value)) }
        return fila
    }

    private fun salvo() = Armazem.estado(CHAVE_DESFAZER_MAGIC) { DesfazerMagic() }

    private fun salvas(atual: PartidaMagic) = salvo().value.let { if (it.de == atual) it.partidas else emptyList() }

    fun guardar(estado: MutableState<PartidaMagic>) {
        if (dono === estado && importacoes == Armazem.importacoes) salvo().value = DesfazerMagic(estado.value, fila.takeLast(DESFAZERES_SALVOS))
    }
}

/**
 * Contador de vida de Magic. Nenhuma animação: a tela só redesenha quando alguém toca (e quando a variação
 * acumulada some, uma vez). Pede 60 Hz, esconde as barras do sistema e salva a partida a cada mudança.
 */
@Composable
fun TelaContadorVida() {
    SemBarrasDoSistema()
    TravarRetrato(true)
    Pedir60Hz()
    val estado = remember { Armazem.estado(CHAVE_MAGIC) { PartidaMagic.nova(FormatoMagic.Commander, 4) } }
    val partida = estado.value
    // Desfazer: as últimas mudanças ficam na memória (a partida em si fica salva).
    val historico = remember { HistoricoMagic.de(estado) }
    // Para o menu saber se há o que desfazer (a fila em si não avisa a tela).
    var desfazeres by remember { mutableIntStateOf(historico.size) }
    fun guardar(p: PartidaMagic) {
        historico.addLast(p)
        if (historico.size > 200) historico.removeFirst()
        desfazeres = historico.size
    }
    AoSairDaTela { HistoricoMagic.guardar(estado) }
    val contexto = LocalContext.current
    LaunchedEffect(Unit) {
        // As imagens das partidas que ainda dá para desfazer também ficam.
        val emUso = (historico + estado.value).flatMap { it.jogadores }.mapNotNull { it.imagem }.toSet()
        withContext(Dispatchers.IO) { ImagensFundo.limparSemUso(contexto, emUso) }
    }
    // Toda mudança parte do valor mais novo (dois jogadores tocando ao mesmo tempo não se atropelam).
    val mudar: Atualizar = { f ->
        val atual = estado.value
        val nova = f(atual)
        if (nova != atual) {
            guardar(atual)
            estado.value = nova
        }
    }
    // Desfazer a derrota: o jogador volta a como estava antes de ser derrotado (segurar o botão gera várias mudanças
    // seguidas); o que os outros fizeram depois fica. Sem histórico (app reaberto), só tira a marca.
    fun desfazer(i: Int) {
        val anterior = historico.lastOrNull { it.n == estado.value.n && !it.derrotado(i) }
        mudar { if (anterior != null) it.restaurarJogador(i, anterior) else it.ignorarDerrota(i) }
    }
    // O relógio só existe com um dos tempos ligado (senão nada é criado, lido nem gravado).
    val relogio = if (partida.extras.relogio) remember { Armazem.estado(CHAVE_RELOGIO_MAGIC) { RelogioMagic() } } else null
    // O relógio da partida que acabou de ser trocada, para o Desfazer trazer os dois de volta.
    var relogioTrocado by remember { mutableStateOf<Pair<PartidaMagic, RelogioMagic>?>(null) }
    fun novaPartida(nova: PartidaMagic) {
        relogioTrocado = relogio?.let { partida to it.value }
        mudar { nova }
        if (nova.extras.relogio) Armazem.estado(CHAVE_RELOGIO_MAGIC) { RelogioMagic() }.value = RelogioMagic.novo(System.currentTimeMillis())
    }
    fun desfazerUltima() {
        if (historico.isEmpty()) return
        estado.value = historico.removeLast()
        relogioTrocado?.let { (p, r) -> if (p === estado.value) { Armazem.estado(CHAVE_RELOGIO_MAGIC) { RelogioMagic() }.value = r; relogioTrocado = null } }
        desfazeres = historico.size
    }
    var menu by remember { mutableStateOf(false) }
    var popup by remember { mutableStateOf<Pair<Int, PainelBloco>?>(null) }
    val todos = lugares(partida.n)
    // Direção do degradê do Liso de cada jogador, sorteada cada vez que a tela abre.
    val direcoes = remember { IntArray(PartidaMagic.MAX_JOGADORES) { Random.nextInt(4) } }

    CompositionLocalProvider(LocalDirecoesLiso provides direcoes) {
        BoxWithConstraints(Modifier.fillMaxSize().background(OdTema.cores.fundo)) {
            val w = maxWidth
            val h = maxHeight
            todos.forEachIndexed { i, l ->
                Box(
                    Modifier.absoluteOffset(w * l.esq, h * l.topo).size(w * (l.dir - l.esq), h * (l.base - l.topo))
                        .padding(1.5.dp),
                ) {
                    Box(Modifier.fillMaxSize().girado(l.graus)) {
                        BlocoJogador(
                            i, partida, mudar, l.botaoNoTopo,
                            aoAbrirPainel = { p -> popup = i to p },
                            aoDesfazer = { desfazer(i) },
                            aoSeguir = { mudar { it.ignorarDerrota(i) } },
                        )
                    }
                }
            }
            BotaoCentral(Modifier.align(Alignment.Center)) { menu = true }
            if (relogio != null) RelogiosDaMesa(relogio, partida.extras, partida.n)
        }
        popup?.let { (i, p) ->
            val fechar = { popup = null }
            when (p) {
                PainelBloco.Contadores -> PopupContadores(i, partida, mudar, fechar)
                PainelBloco.Dano -> PopupDano(i, partida, mudar, fechar)
                PainelBloco.Perfil -> PopupPerfil(i, partida, mudar, fechar)
                PainelBloco.Mana -> PopupMana(i, partida, mudar, fechar)
            }
        }
        if (menu) MenuCentral(partida, mudar, aoFechar = { menu = false }, aoNovaPartida = ::novaPartida, relogio = relogio,
            aoDesfazer = if (desfazeres > 0) ::desfazerUltima else null, ultimaMudanca = historico.lastOrNull()?.let { descreverMudanca(it, partida) })
    }
}

/** Botão central: sempre exatamente no centro da tela, entre os blocos. */
@Composable
private fun BotaoCentral(modifier: Modifier, aoClicar: () -> Unit) {
    val c = OdTema.cores
    Box(
        modifier.size(TAMANHO_BOTAO_CENTRAL).background(c.fundo, CircleShape).border(2.dp, c.bordaControle, CircleShape)
            .clickable(role = Role.Button, onClickLabel = "Opções da partida", onClick = aoClicar),
        contentAlignment = Alignment.Center,
    ) {
        Icon(AtIcones.Menu2, "Opções da partida", Modifier.size(26.dp), tint = c.texto)
    }
}

internal val TAMANHO_BOTAO_CENTRAL = 56.dp

/** Largura das colunas de botões dos dois lados do bloco. */
private val LARGURA_LADO = 58.dp

/** Contorno da vida e dos sinais: maior que o dos textos pequenos, porque o número é grande. */
private val CONTORNO_VIDA = 2.25.dp

/** Afastamento entre os botões de cada lado (taxa e dano à esquerda; mana e "+" à direita), igual nos dois. */
private val AFASTAMENTO_LADO = 12.dp

/** Ícone do dano de comandante: mais ou menos a largura de um "11" no número de 32 sp. */
private val ICONE_DANO = 28.dp

/** Ícone da taxa de comandante: um pouco menor que a espada. */
private val ICONE_TAXA = 22.dp

/** Ícone de cada contador do lado direito. */
fun iconeContador(c: ContadorMagic): ImageVector = when (c) {
    ContadorMagic.Ascensao -> AtIcones.Sun
    ContadorMagic.Energia -> AtIcones.Bolt
    ContadorMagic.Veneno -> AtIcones.Droplet
    ContadorMagic.Experiencia -> AtIcones.Star
    ContadorMagic.Anel -> AtIcones.CircleDot
    ContadorMagic.Storm -> AtIcones.CloudStorm
}

/** Bloco de um jogador, inteiro na "tinta" do deck. */
@Composable
private fun BlocoJogador(
    i: Int,
    partida: PartidaMagic,
    mudar: Atualizar,
    botaoNoTopo: Boolean,
    aoAbrirPainel: (PainelBloco) -> Unit,
    aoDesfazer: () -> Unit,
    aoSeguir: () -> Unit,
) {
    val j = partida.jogadores[i]
    val fundo = rememberFundo(j, i)
    val texto = corTexto(j)
    val contorno = corContorno(j)
    val forma = RoundedCornerShape(OdEspacos.e2)
    // Variação acumulada ("−7"): some 3 s depois do último toque. Só na memória.
    var variacao by remember { mutableIntStateOf(0) }
    var toques by remember { mutableIntStateOf(0) }
    LaunchedEffect(toques) {
        if (toques > 0) { delay(3000); variacao = 0 }
    }
    fun vida(delta: Int) {
        mudar { it.mudarVida(i, delta) }
        variacao += delta
        toques++
    }

    // Onde ficam o "−" e o "+" dentro do bloco (medidos depois do layout): os círculos de toque se centram neles.
    val medidas = remember { MedidasSinais() }
    BoxWithConstraints(Modifier.fillMaxSize().clip(forma).onGloballyPositioned { medidas.bloco = it; medidas.atualizar() }) {
        FundoJogador(fundo)
        SimboloDoBloco(j)
        // A vida e os sinais ao lado precisam caber no centro, entre as colunas dos lados. Com dois algarismos (o
        // normal) o número pode ser maior; com três (100 ou mais, ou −10 para baixo) ele encolhe para caber.
        val larguraCentro = maxWidth - (if (partida.formato.comandante) LARGURA_LADO else 0.dp) - LARGURA_LADO - OdEspacos.e2
        val tresAlgarismos = j.vida >= 100 || j.vida <= -10
        val tamVida: Dp = min(maxHeight * 0.54f, larguraCentro * if (tresAlgarismos) 0.36f else 0.48f)
        val estiloSinal = OdTema.tipografia.leitura.copy(fontSize = (tamVida.value * 0.42f).sp, fontWeight = FontWeight.SemiBold)
        val tamVariacao = (tamVida.value * 0.2f).sp
        val estiloVariacao = OdTema.tipografia.leitura.copy(fontSize = tamVariacao, lineHeight = tamVariacao, fontWeight = FontWeight.SemiBold)

        // "−" e "+": só um círculo em volta de cada sinal muda a vida, para um toque perto da taxa ou dos marcadores
        // não mudar a vida sem querer. Os botões dos lados ficam por cima.
        val diametro = (tamVida * 0.95f).coerceIn(56.dp, 110.dp)
        CirculoVida(medidas.menos, diametro, "Tirar vida de ${j.nome}", { vida(-1) }, { vida(-10) })
        CirculoVida(medidas.mais, diametro, "Dar vida a ${j.nome}", { vida(1) }, { vida(10) })
        // Vida no centro do bloco, com os sinais logo ao lado.
        Column(
            Modifier.align(Alignment.Center).semantics { contentDescription = "Vida de ${j.nome}: ${j.vida}" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextoContornado("−", estiloSinal, texto, contorno, Modifier.padding(end = tamVida * 0.08f).onGloballyPositioned { medidas.sinalMenos = it; medidas.atualizar() }, CONTORNO_VIDA)
                val estiloVida = OdTema.tipografia.leituraDestaque.copy(fontSize = tamVida.value.sp, lineHeight = tamVida.value.sp, fontWeight = FontWeight.SemiBold)
                TextoContornado(j.vida.toString(), estiloVida, texto, contorno, espessura = CONTORNO_VIDA, textAlign = TextAlign.Center, maxLines = 1)
                TextoContornado("+", estiloSinal, texto, contorno, Modifier.padding(start = tamVida * 0.08f).onGloballyPositioned { medidas.sinalMais = it; medidas.atualizar() }, CONTORNO_VIDA)
            }
        }
        // Variação acumulada colada embaixo da vida (em cima ela encostava no nome); a vida continua no centro. Os
        // algarismos ocupam uns 76% da altura da linha, centrados: a variação começa logo abaixo do desenho deles.
        if (variacao != 0) {
            TextoContornado(
                (if (variacao > 0) "+" else "−") + abs(variacao), estiloVariacao, texto, contorno, maxLines = 1,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = maxHeight / 2 + tamVida * 0.4f),
            )
        }
        // Nome centralizado no topo. Se o botão central cai no meio da borda de cima deste bloco, o nome desce.
        TextoContornado(
            // Bloco estreito (mesas de 5 e 6): letra menor, para "Jogador 1" não virar "Joga…".
            j.nome, (if (maxWidth < 260.dp) OdTema.tipografia.uiPequeno else OdTema.tipografia.uiMedio).copy(fontWeight = FontWeight.SemiBold), texto, contorno,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.TopCenter)
                .padding(top = if (botaoNoTopo) TAMANHO_BOTAO_CENTRAL / 2 + 2.dp else OdEspacos.e1)
                .widthIn(max = maxWidth - LARGURA_LADO * 2)
                .clickable(role = Role.Button, onClickLabel = "Editar perfil de ${j.nome}") { aoAbrirPainel(PainelBloco.Perfil) }
                .padding(vertical = 4.dp, horizontal = if (maxWidth < 260.dp) 0.dp else OdEspacos.e2),
        )
        // Lado esquerdo, no meio da altura: taxa e dano de comandante (só no Commander), compactos.
        if (partida.formato.comandante) {
            // Bloco baixo (celular menor que o A24): sem afastamento e com número menor, para o dano não sair pela borda.
            val baixo = maxHeight < 145.dp
            Column(
                Modifier.align(Alignment.CenterStart).padding(start = 2.dp).width(LARGURA_LADO),
                verticalArrangement = Arrangement.spacedBy(if (baixo) 0.dp else AFASTAMENTO_LADO),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BotaoLado(
                    AtIcones.ReceiptTax, if (j.taxa > 0) "+${j.taxa}" else "0", texto, contorno, tamanhoIcone = ICONE_TAXA, valorEmCima = true, valorGrande = !baixo, modifier =
                    Modifier.toqueSegurar(
                        "Taxa de comandante: ${j.taxa}. Tocar registra um lançamento; segurar desfaz um.",
                        aoTocar = { mudar { it.mudarLancamentos(i, 1) } },
                        aoSegurar = { mudar { it.mudarLancamentos(i, -1) } },
                    ),
                )
                val maior = j.dano.values.maxOfOrNull { it.maior } ?: 0
                BotaoLado(
                    AtIcones.Sword, maior.toString(), texto, contorno, tamanhoIcone = ICONE_DANO, valorGrande = !baixo,
                    modifier = Modifier.clickable(role = Role.Button, onClickLabel = "Dano de comandante") { aoAbrirPainel(PainelBloco.Dano) },
                    descricao = "Dano de comandante em ${j.nome}: maior $maior",
                )
            }
        }
        // Lado direito: só os contadores com valor, e o botão que abre todos.
        Column(
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 2.dp).width(LARGURA_LADO).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AFASTAMENTO_LADO, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val mana = j.mana.sum()
            BotaoMana(
                j.mana, texto, contorno,
                Modifier.clickable(role = Role.Button, onClickLabel = "Mana de ${j.nome}") { aoAbrirPainel(PainelBloco.Mana) },
                "Mana de ${j.nome}: " + if (mana == 0) "vazia" else "$mana",
            )
            if (partida.marcadoresEmUso.isNotEmpty() || partida.extras.monarca || partida.extras.iniciativa) BotaoLado(
                AtIcones.Plus, "", texto, contorno,
                Modifier.clickable(role = Role.Button, onClickLabel = "Contadores de ${j.nome}") { aoAbrirPainel(PainelBloco.Contadores) },
                "Contadores de ${j.nome}",
            )
        }
        // Marcadores com valor: numa linha centralizada embaixo da vida, um ao lado do outro.
        val marcadores = partida.contadoresVisiveis(i)
        val daMesa = listOfNotNull((AtIcones.Crown to "Monarca").takeIf { partida.ehMonarca(i) }, (AtIcones.BuildingCastle to "Iniciativa").takeIf { partida.temIniciativa(i) })
        if (marcadores.isNotEmpty() || daMesa.isNotEmpty()) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).widthIn(max = larguraCentro).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                daMesa.forEach { (icone, nome) ->
                    Marcador(icone, "", texto, contorno, Modifier.clickable(role = Role.Button, onClickLabel = nome) { aoAbrirPainel(PainelBloco.Contadores) }, "${j.nome}: $nome")
                }
                marcadores.forEach { (c, v) ->
                    Marcador(
                        iconeContador(c), v.toString(), texto, contorno,
                        Modifier.clickable(role = Role.Button, onClickLabel = "${c.nome}: $v") { aoAbrirPainel(PainelBloco.Contadores) },
                        "${c.nome}: $v",
                    )
                }
            }
        }
        if (partida.derrotado(i)) AvisoDerrota(partida.motivoDerrota(i)!!.texto, aoDesfazer, aoSeguir)
    }
}

/** Posição dos sinais de vida no bloco. As coordenadas chegam depois do layout; os centros viram estado. */
private class MedidasSinais {
    var bloco: LayoutCoordinates? = null
    var sinalMenos: LayoutCoordinates? = null
    var sinalMais: LayoutCoordinates? = null
    var menos by mutableStateOf<Offset?>(null)
    var mais by mutableStateOf<Offset?>(null)

    fun atualizar() {
        val b = bloco?.takeIf { it.isAttached } ?: return
        sinalMenos?.takeIf { it.isAttached }?.let { menos = b.localBoundingBoxOf(it, clipBounds = false).center }
        sinalMais?.takeIf { it.isAttached }?.let { mais = b.localBoundingBoxOf(it, clipBounds = false).center }
    }
}

/** Círculo de toque da vida, centrado no sinal: tocar muda 1, segurar muda 10 (repetindo). */
@Composable
private fun CirculoVida(centro: Offset?, diametro: Dp, descricao: String, aoTocar: () -> Unit, aoSegurar: () -> Unit) {
    val c = centro ?: return
    Box(
        Modifier.offset {
            val r = diametro.toPx() / 2
            IntOffset((c.x - r).roundToInt(), (c.y - r).roundToInt())
        }.size(diametro).toqueSegurar(descricao, aoTocar, aoSegurar, circulo = true),
    )
}

/**
 * Ícone com valor no lado do bloco (área de toque de 48 dp), com contorno. [tamanhoIcone]: ícone menor (taxa e dano).
 * [valorEmCima]: o número acima do ícone (a taxa). [valorGrande]: número grande (taxa e dano de comandante).
 */
@Composable
private fun BotaoLado(
    icone: ImageVector, valor: String, cor: Color, contorno: Color, modifier: Modifier, descricao: String? = null,
    tamanhoIcone: Dp = 38.dp, valorEmCima: Boolean = false, valorGrande: Boolean = false,
) {
    Column(
        modifier.sizeIn(minWidth = OdMedidas.alvoToque, minHeight = OdMedidas.alvoToque).padding(2.dp)
            .then(if (descricao != null) Modifier.semantics(mergeDescendants = true) { contentDescription = descricao } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        val estilo = when {
            valorGrande -> OdTema.tipografia.uiTitulo.copy(fontSize = TAMANHO_NUMERO_COMANDANTE, lineHeight = TAMANHO_NUMERO_COMANDANTE)
            else -> OdTema.tipografia.uiTitulo
        }.copy(fontWeight = FontWeight.SemiBold)
        if (valorEmCima && valor.isNotEmpty()) TextoContornado(valor, estilo, cor, contorno, maxLines = 1)
        IconeContornado(icone, cor, contorno, Modifier.size(tamanhoIcone))
        if (!valorEmCima && valor.isNotEmpty()) TextoContornado(valor, estilo, cor, contorno, maxLines = 1)
    }
}

/** Número da taxa e do dano de comandante. */
private val TAMANHO_NUMERO_COMANDANTE = 32.sp

/** Marcador embaixo da vida: ícone e número lado a lado, um pouco menores que os botões dos lados. */
@Composable
private fun Marcador(icone: ImageVector, valor: String, cor: Color, contorno: Color, modifier: Modifier, descricao: String) {
    Row(
        // Baixo (32 dp) para caber entre a variação e a borda; a largura mantém os 48 dp de toque.
        modifier.sizeIn(minWidth = OdMedidas.alvoToque, minHeight = 32.dp).padding(horizontal = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = descricao },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
    ) {
        IconeContornado(icone, cor, contorno, Modifier.size(26.dp))
        if (valor.isNotEmpty()) TextoContornado(valor, OdTema.tipografia.uiTitulo.copy(fontWeight = FontWeight.SemiBold), cor, contorno, maxLines = 1)
    }
}

/**
 * Pool de mana do jogador no lado do bloco: as bolinhas das cinco cores (e do incolor) em anel. Vazio, só as
 * bolinhas apagadas; com mana, as cores com mana acendem e o total aparece embaixo.
 */
@Composable
private fun BotaoMana(mana: List<Int>, cor: Color, contorno: Color, modifier: Modifier, descricao: String) {
    val total = mana.sum()
    Column(
        modifier.sizeIn(minWidth = OdMedidas.alvoToque, minHeight = OdMedidas.alvoToque).padding(2.dp)
            .semantics(mergeDescendants = true) { contentDescription = descricao },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(38.dp)) {
            val r = size.minDimension * 0.15f
            val raio = size.minDimension / 2 - r
            CorMagic.entries.forEachIndexed { k, c ->
                val acesa = total == 0 || mana.getOrElse(k) { 0 } > 0
                val o = if (c == CorMagic.C) center else {
                    val a = Math.toRadians(-90.0 + 72.0 * k)
                    Offset(center.x + raio * kotlin.math.cos(a).toFloat(), center.y + raio * kotlin.math.sin(a).toFloat())
                }
                drawCircle(corMana(c).copy(alpha = if (acesa) 1f else 0.3f), r, o)
                drawCircle(contorno, r + 1.dp.toPx(), o, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                drawCircle(cor.copy(alpha = 0.8f), r, o, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            }
        }
        if (total > 0) TextoContornado(total.toString(), OdTema.tipografia.uiTitulo.copy(fontWeight = FontWeight.SemiBold), cor, contorno, maxLines = 1)
    }
}

/**
 * Pede 60 Hz enquanto o contador está aberto, em vez dos 120 Hz do S20 FE (gasta menos bateria em sessões longas).
 * Escolhe o modo de tela de mesma resolução mais perto de 60 Hz. Se o sistema ignorar, tudo funciona igual.
 */
@Composable
fun Pedir60Hz() {
    val atividade = LocalActivity.current ?: return
    DisposableEffect(atividade) {
        val janela = atividade.window
        val antes = janela.attributes.preferredDisplayModeId
        val tela = ContextCompat.getDisplayOrDefault(atividade)
        val atual = tela.mode
        val modo = if (atual == null) null else tela.supportedModes
            .filter { it.physicalWidth == atual.physicalWidth && it.physicalHeight == atual.physicalHeight }
            .minByOrNull { abs(it.refreshRate - 60f) }
        if (modo != null) janela.attributes = janela.attributes.apply { preferredDisplayModeId = modo.modeId }
        onDispose { janela.attributes = janela.attributes.apply { preferredDisplayModeId = antes } }
    }
}
