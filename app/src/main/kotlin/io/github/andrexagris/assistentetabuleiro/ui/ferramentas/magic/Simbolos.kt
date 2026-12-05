package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.JogadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.SEM_SIMBOLO
import io.github.andrexagris.assistentetabuleiro.logica.simboloEfetivo
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import kotlinx.serialization.Serializable

/** Um símbolo de fundo do índice (assets/simbolos.json, gerado por ferramentas/gerar_simbolos.py). */
@Serializable
data class SimboloFundo(
    val id: String,
    val nome: String,
    val grupo: String,
    val largura: Float = 0f,
    val altura: Float = 0f,
    val caminho: String? = null,
    val parImpar: Boolean = false,
    /** Grupos de quatro cores: não há símbolo oficial; desenha estes símbolos de mana em grade 2 x 2. */
    val composto: List<String> = emptyList(),
)

@Serializable
data class GrupoSimbolos(val id: String, val nome: String)

@Serializable
data class IndiceSimbolos(val grupos: List<GrupoSimbolos>, val simbolos: List<SimboloFundo>)

/** Os símbolos, lidos uma vez do índice, e o desenho de cada um. */
object Simbolos {
    @Volatile private var indice: IndiceSimbolos? = null
    private val desenhos = HashMap<String, Path>()

    fun indice(contexto: Context): IndiceSimbolos = indice ?: synchronized(this) {
        indice ?: runCatching {
            contexto.assets.open("simbolos.json").bufferedReader().use { Armazem.json.decodeFromString(IndiceSimbolos.serializer(), it.readText()) }
        }.getOrDefault(IndiceSimbolos(emptyList(), emptyList())).also { indice = it }
    }

    fun porId(contexto: Context, id: String?): SimboloFundo? = id?.let { i -> indice(contexto).simbolos.firstOrNull { it.id == i } }

    /** O caminho do símbolo, nas medidas do SVG original (largura × altura). Lido uma vez e guardado. */
    fun caminho(s: SimboloFundo): Path? {
        val d = s.caminho ?: return null
        return synchronized(desenhos) {
            desenhos.getOrPut(s.id) {
                PathParser().parsePathString(d).toPath().apply { fillType = if (s.parImpar) PathFillType.EvenOdd else PathFillType.NonZero }
            }
        }
    }
}

/** Cor do símbolo de fundo: a inversa do texto (texto branco, símbolo preto; texto preto, símbolo branco). */
fun corSimbolo(j: JogadorMagic): Color = if (j.textoPreto) Color.White else Color.Black

/**
 * Desenha um símbolo (ou a grade 2 x 2 dos compostos) numa cor só, ocupando o [modifier]. [contorno]: uma linha fina
 * nessa cor em volta do desenho (no bloco, a cor do texto, para o símbolo se destacar do fundo).
 */
@Composable
fun DesenhoSimbolo(id: String, cor: Color, modifier: Modifier, contorno: Color? = null) {
    val contexto = LocalContext.current
    val s = remember(id) { Simbolos.porId(contexto, id) } ?: return
    if (s.composto.isNotEmpty()) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            s.composto.chunked(2).forEach { linha ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    linha.forEach { DesenhoSimbolo(it, cor, Modifier.weight(1f).fillMaxSize(), contorno) }
                }
            }
        }
        return
    }
    val caminho = remember(s) { Simbolos.caminho(s) } ?: return
    Canvas(modifier) {
        val escala = minOf(size.width / s.largura, size.height / s.altura)
        translate((size.width - s.largura * escala) / 2, (size.height - s.altura * escala) / 2) {
            scale(escala, escala, pivot = Offset.Zero) {
                // O traço fica centrado na borda: com o dobro da espessura, metade aparece por fora e o
                // preenchimento cobre a metade de dentro.
                if (contorno != null) drawPath(caminho, contorno, style = Stroke(width = 2 * ESPESSURA_CONTORNO.toPx() / escala, join = StrokeJoin.Round))
                drawPath(caminho, cor)
            }
        }
    }
}

/** O símbolo do jogador no meio do bloco, atrás da vida. Parado: é desenhado uma vez. */
@Composable
fun SimboloDoBloco(j: JogadorMagic, modifier: Modifier = Modifier) {
    val id = simboloEfetivo(j) ?: return
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        DesenhoSimbolo(id, corSimbolo(j), Modifier.fillMaxSize(0.62f), contorno = if (j.textoPreto) Color.Black else Color.White)
    }
}

/** Contorno do símbolo de fundo: 1 dp (1 px seria quase invisível nas telas de alta densidade). */
private val ESPESSURA_CONTORNO = 1.dp

/** Nome do símbolo escolhido, para o botão do perfil. */
fun nomeSimbolo(contexto: Context, j: JogadorMagic): String = when (j.simbolo) {
    SEM_SIMBOLO -> "Sem símbolo"
    null -> simboloEfetivo(j)?.let { Simbolos.porId(contexto, it)?.nome } ?: "Sem símbolo"
    else -> Simbolos.porId(contexto, j.simbolo)?.nome ?: "Sem símbolo"
}

/** Grade de escolha do símbolo: "Sem símbolo" e todos os grupos do índice. */
@Composable
fun EscolhaSimbolo(j: JogadorMagic, aoEscolher: (String) -> Unit) {
    val contexto = LocalContext.current
    val indice = remember { Simbolos.indice(contexto) }
    val atual = simboloEfetivo(j) ?: SEM_SIMBOLO
    Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        CelulaSimbolo("Sem símbolo", atual == SEM_SIMBOLO, { aoEscolher(SEM_SIMBOLO) }) {
            Icon(OdIcones.Fechar, null, Modifier.size(26.dp), tint = OdTema.cores.texto2)
        }
        indice.grupos.forEach { g ->
            val doGrupo = indice.simbolos.filter { it.grupo == g.id }
            if (doGrupo.isEmpty()) return@forEach
            Text(g.nome, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                doGrupo.forEach { s ->
                    CelulaSimbolo(s.nome, atual == s.id, { aoEscolher(s.id) }) {
                        DesenhoSimbolo(s.id, OdTema.cores.texto, Modifier.fillMaxSize().padding(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CelulaSimbolo(nome: String, escolhido: Boolean, aoClicar: () -> Unit, desenho: @Composable () -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.controle)
    Column(
        Modifier.width(76.dp).clickable(role = Role.RadioButton, onClickLabel = nome, onClick = aoClicar)
            .semantics(mergeDescendants = true) { contentDescription = nome + if (escolhido) ", escolhido" else "" }
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).background(c.superficie, forma)
                .border(if (escolhido) 3.dp else 1.dp, if (escolhido) c.primaria.cor else c.borda, forma),
            contentAlignment = Alignment.Center,
        ) { desenho() }
        Text(nome, style = OdTema.tipografia.uiPequeno, color = if (escolhido) c.texto else c.texto2, textAlign = TextAlign.Center, maxLines = 2)
    }
}
