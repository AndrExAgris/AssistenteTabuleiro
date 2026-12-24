package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.Catan
import io.github.andrexagris.assistentetabuleiro.logica.CustosCatan
import io.github.andrexagris.assistentetabuleiro.logica.TabuleiroCatan
import io.github.andrexagris.assistentetabuleiro.logica.Terreno
import io.github.andrexagris.assistentetabuleiro.logica.VersaoCatan
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.serialization.Serializable
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Serializable
data class EstadoCatan(
    val versao: VersaoCatan = VersaoCatan.Base,
    val desertoNoCentro: Boolean = false,
    val tabuleiro: TabuleiroCatan? = null,
    /** O tabuleiro de antes do último "Gerar", para um toque sem querer no meio da partida não perder o que está na mesa. */
    val anterior: TabuleiroCatan? = null,
)

/** Gerador de tabuleiro de Catan: terrenos e números aleatórios, mas equilibrados, e o custo de construção. */
@Composable
fun TelaCatan(padding: PaddingValues) {
    var estado by remember { Armazem.estado("jogo.catan") { EstadoCatan() } }
    val contexto = LocalContext.current
    val imagens = remember { carregarTerrenos(contexto) }
    val escopo = rememberCoroutineScope()
    // Gerar testa muitos tabuleiros: fora da linha da interface, para o toque não engasgar.
    fun gerar(e: EstadoCatan = estado) {
        estado = e
        escopo.launch {
            val t = withContext(Dispatchers.Default) { Catan.gerar(e.versao, e.desertoNoCentro) }
            if (estado.versao == e.versao && estado.desertoNoCentro == e.desertoNoCentro) estado = estado.copy(tabuleiro = t, anterior = estado.tabuleiro)
        }
    }
    LaunchedEffect(Unit) { if (estado.tabuleiro == null) gerar() }
    Column(Modifier.fillMaxSize().padding(padding)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = OdMedidas.gradeMargemCompacta, vertical = OdEspacos.e3),
            verticalArrangement = Arrangement.spacedBy(OdEspacos.e3),
        ) {
            OdSegmentado(
                listOf(VersaoCatan.Base to "3 e 4 jogadores", VersaoCatan.CincoSeis to "5 e 6 jogadores"), estado.versao,
                { v -> gerar(estado.copy(versao = v)) }, Modifier.fillMaxWidth(),
            )
            OdSegmentado(
                listOf(true to "Deserto no centro", false to "Em qualquer lugar"), estado.desertoNoCentro,
                { c -> gerar(estado.copy(desertoNoCentro = c)) }, Modifier.fillMaxWidth(),
            )
            estado.tabuleiro?.let { DesenhoTabuleiro(it, imagens) }
            AtAjuda(
                "Equilibrado: 6 e 8 nunca ficam lado a lado, números iguais também não, nenhum cruzamento passa de 11 " +
                    "pontinhos e os recursos ficam espalhados, cada um com chances parecidas.",
            )
            AtPainel(titulo = "Custo de construção") {
                CustosCatan.itens.forEach { item -> LinhaCusto(item, imagens) }
            }
            AtAjuda("Catan é marca da Catan GmbH. Este gerador não é oficial; a arte dos terrenos é própria do app.")
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = OdMedidas.gradeMargemCompacta, vertical = OdEspacos.e3), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            // Troca o atual com o anterior: tocar de novo volta ao mais novo.
            if (estado.anterior != null) OdBotao("Anterior", {
                val volta = estado.anterior
                if (volta != null) estado = estado.copy(tabuleiro = volta, anterior = estado.tabuleiro, versao = volta.versao)
            }, icone = AtIcones.ArrowBackUp)
            OdBotao("Gerar tabuleiro", { gerar() }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = AtIcones.ArrowsShuffle)
        }
    }
}

private fun carregarTerrenos(c: Context): Map<Terreno, ImageBitmap> = Terreno.entries.mapNotNull { t ->
    runCatching {
        c.assets.open("catan/${t.name.lowercase()}.webp").use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
    }.getOrNull()?.let { t to it }
}.toMap()

private val FICHA = Color(0xFFF3E8CF)
private val FICHA_BORDA = Color(0xFF8A7652)
private val NUMERO = Color(0xFF2B2118)
private val NUMERO_VERMELHO = Color(0xFFC3352B)
private val MAR = Color(0xFF2D6C93)

/** O tabuleiro: hexágonos de ponta para cima, sobre o mar, com a ficha do número no meio. */
@Composable
private fun DesenhoTabuleiro(t: TabuleiroCatan, imagens: Map<Terreno, ImageBitmap>) {
    val linhas = t.versao.linhas
    val maior = linhas.max()
    val raiz3 = sqrt(3f)
    // Proporção do tabuleiro em unidades do raio do hexágono, com meia unidade de mar em volta.
    val largura = maior * raiz3 + 1f
    val altura = 1.5f * (linhas.size - 1) + 2f + 1f
    val medidor = rememberTextMeasurer()
    val descricao = t.hexagonos.joinToString("; ") { h -> h.terreno.nome + (h.numero?.let { " $it" } ?: "") }
    Box(
        Modifier.fillMaxWidth().aspectRatio(largura / altura).clip(RoundedCornerShape(OdRaios.painel)).background(MAR)
            .semantics { contentDescription = "Tabuleiro: $descricao" },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = minOf(size.width / largura, size.height / altura)
            val ox = (size.width - (maior * raiz3) * s) / 2
            val oy = (size.height - (1.5f * (linhas.size - 1) + 2f) * s) / 2 + s
            t.hexagonos.forEach { h ->
                val cx = ox + (h.x + 1) * raiz3 * s / 2
                val cy = oy + h.linha * 1.5f * s
                val r = s * 0.965f
                val caminho = Path().apply {
                    for (k in 0 until 6) {
                        val a = Math.toRadians((60.0 * k) - 90.0)
                        val p = Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat())
                        if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                    }
                    close()
                }
                val img = imagens[h.terreno]
                clipPath(caminho) {
                    if (img != null) {
                        val lado = (2 * r).toInt()
                        drawImage(img, dstOffset = IntOffset((cx - r).toInt(), (cy - r).toInt()), dstSize = IntSize(lado, lado))
                    } else {
                        drawRect(Color.Gray)
                    }
                }
                drawPath(caminho, Color(0x66000000), style = Stroke(width = s * 0.04f))
                val n = h.numero ?: return@forEach
                val raioFicha = s * 0.36f
                drawCircle(FICHA, raioFicha, Offset(cx, cy))
                drawCircle(FICHA_BORDA, raioFicha, Offset(cx, cy), style = Stroke(width = s * 0.03f))
                val cor = if (n == 6 || n == 8) NUMERO_VERMELHO else NUMERO
                val texto = medidor.measure(
                    n.toString(),
                    TextStyle(fontSize = (raioFicha * (if (n == 6 || n == 8) 0.95f else 0.82f) / density).sp, fontWeight = FontWeight.Bold, color = cor),
                )
                drawText(texto, topLeft = Offset(cx - texto.size.width / 2f, cy - texto.size.height / 2f - raioFicha * 0.14f))
                // Pontinhos: a chance do número.
                val pips = Catan.pips(n)
                val passo = raioFicha * 0.2f
                repeat(pips) { k ->
                    drawCircle(cor, raioFicha * 0.07f, Offset(cx + (k - (pips - 1) / 2f) * passo, cy + raioFicha * 0.56f))
                }
            }
        }
    }
}

/** Uma linha do custo de construção: o item, os recursos (com o terreno de cada um) e o que vale. */
@Composable
private fun LinhaCusto(item: CustosCatan.Item, imagens: Map<Terreno, ImageBitmap>) {
    val c = OdTema.cores
    Column(Modifier.fillMaxWidth().padding(vertical = OdEspacos.e1)) {
        Text(item.nome, style = OdTema.tipografia.uiSubtitulo, color = c.texto)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            item.custo.forEach { (terreno, n) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    imagens[terreno]?.let {
                        Image(it, null, Modifier.size(28.dp).clip(RoundedCornerShape(OdRaios.controle)), contentScale = ContentScale.Crop)
                    }
                    Text("${n}× ${terreno.recurso}", style = OdTema.tipografia.uiMedio, color = c.texto)
                }
            }
        }
        Text(item.vale, style = OdTema.tipografia.uiPequeno, color = c.texto2)
    }
}
