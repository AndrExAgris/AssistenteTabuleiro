package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import io.github.andrexagris.assistentetabuleiro.R
import io.github.andrexagris.assistentetabuleiro.logica.AparenciaMagic
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CoresDeck
import io.github.andrexagris.assistentetabuleiro.logica.JogadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.PinturaFundo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Cores das manas do Magic. São cores do jogo, não da interface, por isso ficam fora do Open Design: é a exceção do
 * app à regra de não escrever cores à mão.
 *
 * Cor principal: a do símbolo de mana (a paleta que todo mundo conhece; os mesmos valores da biblioteca mtggplot).
 * O incolor, #C6C5C5, vem da mesma paleta.
 */
fun corMana(c: CorMagic): Color = when (c) {
    CorMagic.W -> Color(0xFFF9FAF4)
    CorMagic.U -> Color(0xFF0E68AB)
    CorMagic.B -> Color(0xFF150B00)
    CorMagic.R -> Color(0xFFD3202A)
    CorMagic.G -> Color(0xFF00733E)
    CorMagic.C -> Color(0xFFC6C5C5)
}

/**
 * Tom claro de apoio de cada cor: o círculo claro dos símbolos de mana. O do incolor, #CAC5C0, é o cinza do símbolo
 * incolor na fonte Mana, de Andrew Gioia (a fonte de reserva dos símbolos).
 */
fun corApoio(c: CorMagic): Color = when (c) {
    CorMagic.W -> Color(0xFFF8E7B9)
    CorMagic.U -> Color(0xFFB3CEEA)
    CorMagic.B -> Color(0xFFA69F9D)
    CorMagic.R -> Color(0xFFEB9F82)
    CorMagic.G -> Color(0xFFC4D3CA)
    CorMagic.C -> Color(0xFFCAC5C0)
}

/**
 * Fundo do Liso de uma cor: o tom de apoio com a saturação aumentada (o apoio puro ficava apagado demais). Preto e
 * incolor são cinzas e ficam como estão.
 */
fun corFundoLiso(c: CorMagic): Color = when (c) {
    CorMagic.W -> Color(0xFFEECE79)
    CorMagic.U -> Color(0xFF75AAE1)
    CorMagic.R -> Color(0xFFE27C55)
    CorMagic.G -> Color(0xFF80CB9E)
    else -> corApoio(c)
}

/** Símbolo de mana de cada cor (res/drawable/mana_*.xml, gerados de arte/mana por ferramentas/gerar_simbolos_mana.py). */
@DrawableRes
fun simboloMana(c: CorMagic): Int = when (c) {
    CorMagic.W -> R.drawable.mana_w
    CorMagic.U -> R.drawable.mana_u
    CorMagic.B -> R.drawable.mana_b
    CorMagic.R -> R.drawable.mana_r
    CorMagic.G -> R.drawable.mana_g
    CorMagic.C -> R.drawable.mana_c
}

/** Texto e ícones do bloco: branco ou preto, como o jogador escolheu no perfil. */
fun corTexto(j: JogadorMagic): Color = if (j.textoPreto) Color.Black else Color.White

/** Sombra leve no tom oposto ao do texto, para ler bem também nos trechos mais claros ou escuros do fundo. */
fun sombraTexto(texto: Color): Shadow =
    if (texto == Color.White) Shadow(Color(0x99000000), Offset(0f, 1f), 6f) else Shadow(Color(0x66FFFFFF), Offset(0f, 1f), 6f)

/**
 * Direção do degradê do Liso de cada jogador (0 a 3: as quatro diagonais). Sorteada cada vez que o contador abre
 * (TelaContadorVida); os pop-ups usam a mesma.
 */
val LocalDirecoesLiso = staticCompositionLocalOf { IntArray(PARTIDA_MAX) }
private const val PARTIDA_MAX = 6

/** O fundo pronto de um bloco: o que desenhar. [textoPreto] escolhe o tom do véu sobre a imagem do jogador. */
@Immutable
class FundoBloco(
    val aparencia: AparenciaMagic,
    val ordem: List<CorMagic>,
    val imagem: ImageBitmap? = null,
    val direcao: Int = 0,
    val textoPreto: Boolean = false,
)

/**
 * Prepara o fundo do bloco do jogador [i]. Os estilos de mapa são pintados uma vez, fora da linha da interface, e
 * guardados (o mesmo deck no mesmo estilo reaproveita a imagem); enquanto isso, o bloco fica na cor principal.
 */
@Composable
fun rememberFundo(j: JogadorMagic, i: Int): FundoBloco {
    val contexto = LocalContext.current.applicationContext
    val ordem = CoresDeck.combinacao(j.cores).ordem
    val direcao = LocalDirecoesLiso.current.getOrElse(i) { 0 }
    val semente = i * 7919 + j.nome.hashCode()
    val liso = FundoBloco(AparenciaMagic.Liso, ordem, direcao = direcao)
    val provisorio = FundoBloco(AparenciaMagic.Liso, listOf(ordem[0]), direcao = direcao)
    val pronto by produceState<FundoBloco?>(FundosMagic.daMemoria(j.aparencia, ordem, semente, j.imagem), j.aparencia, ordem, semente, j.imagem) {
        value = FundosMagic.daMemoria(j.aparencia, ordem, semente, j.imagem)
            ?: withContext(Dispatchers.Default) { FundosMagic.preparar(contexto, j.aparencia, ordem, semente, j.imagem) }
    }
    return when (j.aparencia) {
        AparenciaMagic.Liso -> liso
        // Sem imagem (ou se o arquivo sumiu), a imagem mostra o Liso.
        AparenciaMagic.Imagem -> pronto?.takeIf { it.aparencia == AparenciaMagic.Imagem && it.imagem != null }
            ?.let { FundoBloco(it.aparencia, it.ordem, it.imagem, textoPreto = j.textoPreto) } ?: liso
        else -> pronto?.takeIf { it.aparencia == j.aparencia && it.ordem == ordem } ?: provisorio
    }
}

/** Desenha o fundo. Tudo parado: nenhum estilo tem animação (bateria), e os mapas já vêm pintados. */
@Composable
fun FundoJogador(fundo: FundoBloco) {
    val img = fundo.imagem
    when {
        img != null -> Box(Modifier.fillMaxSize()) {
            Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            // Atmosférico: a fumaça se dissolve no preto nas bordas do bloco, seja qual for o formato dele (o mapa
            // quadrado é cortado pelo meio, então as bordas pretas dele nem sempre aparecem).
            if (fundo.aparencia == AparenciaMagic.Atmosferica) Canvas(Modifier.fillMaxSize()) {
                // Uma elipse do tamanho do bloco: transparente no meio, preta nas bordas (sem quinas).
                val m = size.minDimension
                scale(size.width / m, size.height / m, pivot = center) {
                    val preto = Color.Black
                    drawRect(
                        Brush.radialGradient(
                            0f to Color.Transparent, 0.55f to Color.Transparent, 0.78f to preto.copy(alpha = 0.45f),
                            0.94f to preto.copy(alpha = 0.92f), 1f to preto, center = center, radius = m * 0.56f,
                        ),
                        topLeft = Offset(-size.width, -size.height), size = size * 3f,
                    )
                }
            }
            if (fundo.aparencia == AparenciaMagic.Imagem) {
                // Véu leve no tom oposto ao texto, para o número ler bem sobre fotos cheias de detalhe.
                val veu = if (fundo.textoPreto) Color(0x33FFFFFF) else Color(0x33000000)
                Box(Modifier.fillMaxSize().background(veu))
            }
        }
        fundo.ordem.size == 1 -> {
            val c = fundo.ordem[0]
            Box(Modifier.fillMaxSize().background(corFundoLiso(c)), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(simboloMana(c)), null, Modifier.fillMaxSize(0.62f),
                    contentScale = ContentScale.Fit, colorFilter = ColorFilter.tint(corMana(c)),
                )
            }
        }
        else -> {
            val cores = fundo.ordem.map(::corMana)
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val (de, ate) = when (fundo.direcao and 3) {
                    0 -> Offset(0f, h) to Offset(w, 0f)
                    1 -> Offset(0f, 0f) to Offset(w, h)
                    2 -> Offset(w, 0f) to Offset(0f, h)
                    else -> Offset(w, h) to Offset(0f, 0f)
                }
                drawRect(Brush.linearGradient(cores, de, ate))
            }
        }
    }
}

/**
 * Fundos pintados, guardados na memória. Cada um sai de um mapa em tons de cinza (assets/fundos, gerados por
 * ferramentas/gerar_fundos.py), pintado com as cores do deck por [PinturaFundo].
 */
private object FundosMagic {
    private val memoria = LruCache<String, FundoBloco>(10)
    private var variacoes: Map<String, Int>? = null

    private fun estilo(a: AparenciaMagic) = when (a) {
        AparenciaMagic.Marmorizada -> PinturaFundo.Estilo.Marmore
        AparenciaMagic.Atmosferica -> PinturaFundo.Estilo.Atmosfera
        AparenciaMagic.Fluida -> PinturaFundo.Estilo.Fluido
        AparenciaMagic.Vitral -> PinturaFundo.Estilo.Vitral
        else -> null
    }

    private fun chave(a: AparenciaMagic, ordem: List<CorMagic>, semente: Int, imagem: String?) =
        if (a == AparenciaMagic.Imagem) "img:$imagem" else "${a.name}:${ordem.joinToString("")}:$semente"

    fun daMemoria(a: AparenciaMagic, ordem: List<CorMagic>, semente: Int, imagem: String?): FundoBloco? =
        if (a == AparenciaMagic.Liso) null else memoria.get(chave(a, ordem, semente, imagem))

    fun preparar(contexto: Context, a: AparenciaMagic, ordem: List<CorMagic>, semente: Int, imagem: String?): FundoBloco? {
        val chave = chave(a, ordem, semente, imagem)
        memoria.get(chave)?.let { return it }
        val pronto = when {
            a == AparenciaMagic.Imagem -> imagem?.let { arq ->
                carregarImagem(arq, 1600)?.let { img -> FundoBloco(a, ordem, img) }
            }
            else -> estilo(a)?.let { pintar(contexto, it, a, ordem, semente) }
        } ?: return null
        memoria.put(chave, pronto)
        return pronto
    }

    /** Quantas variações há de cada mapa (fluido_n3, marmore…), contando os arquivos de assets/fundos. */
    @Synchronized
    private fun variacoes(contexto: Context): Map<String, Int> = variacoes ?: (contexto.assets.list("fundos").orEmpty())
        .map { it.removeSuffix(".webp").substringBeforeLast('_') }
        .groupingBy { it }.eachCount()
        .also { variacoes = it }

    private fun pintar(contexto: Context, e: PinturaFundo.Estilo, a: AparenciaMagic, ordem: List<CorMagic>, semente: Int): FundoBloco? = runCatching {
        val base = PinturaFundo.arquivo(e, ordem.size, 0).substringBeforeLast('_')
        val n = variacoes(contexto)[base] ?: return null
        val nome = PinturaFundo.arquivo(e, ordem.size, Math.floorMod(semente, n))
        val mapa = contexto.assets.open("fundos/$nome.webp").use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 })
        } ?: return null
        val lado = mapa.width
        val px = IntArray(lado * mapa.height)
        mapa.getPixels(px, 0, lado, 0, 0, lado, mapa.height)
        mapa.recycle()
        val porCanal = lado * lado
        val canais = List(px.size / porCanal) { k -> IntArray(porCanal) { (px[k * porCanal + it] shr 16) and 255 } }
        val pixels = PinturaFundo.pintar(e, canais, ordem.map { corMana(it).toArgb() }, ordem.map { corApoio(it).toArgb() })
        val bmp = Bitmap.createBitmap(pixels, lado, lado, Bitmap.Config.ARGB_8888)
        bmp.prepareToDraw()
        FundoBloco(a, ordem, bmp.asImageBitmap())
    }.getOrNull()
}

/** Lê a imagem reduzida (o lado maior no máximo [maximo] px), para não gastar memória com fotos de 12 MP. */
fun carregarImagem(arquivo: String, maximo: Int): ImageBitmap? = runCatching {
    val f = File(arquivo)
    if (!f.exists()) return null
    val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, medidas)
    var amostra = 1
    while (maxOf(medidas.outWidth, medidas.outHeight) / (amostra * 2) >= maximo) amostra *= 2
    BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = amostra })?.asImageBitmap()
}.getOrNull()
