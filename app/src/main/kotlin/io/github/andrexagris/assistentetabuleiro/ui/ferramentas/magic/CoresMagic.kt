package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import android.graphics.BitmapFactory
import android.graphics.RuntimeShader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.logica.AparenciaMagic
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CoresDeck
import io.github.andrexagris.assistentetabuleiro.logica.DistribuicaoCores
import io.github.andrexagris.opendesign.OdTema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Cores das manas do Magic. São cores do jogo, não da interface, por isso ficam fora do Open Design: é a exceção do
 * app à regra de não escrever cores à mão.
 *
 * Cor principal: a do símbolo de mana no canto das cartas (a paleta de cores do Magic que todo mundo conhece; os
 * mesmos valores da biblioteca mtggplot). O incolor, #C6C5C5, vem da mesma paleta.
 */
fun corMana(c: CorMagic): Color = when (c) {
    CorMagic.W -> Color(0xFFF9FAF4)
    CorMagic.U -> Color(0xFF0E68AB)
    CorMagic.B -> Color(0xFF150B00)
    CorMagic.R -> Color(0xFFD3202A)
    CorMagic.G -> Color(0xFF00733E)
    CorMagic.C -> Color(0xFFC6C5C5)
}

/** Tom claro de apoio de cada cor (pastel e fraco: só para clarões, veios e realces). O do incolor segue a mesma proporção. */
fun corApoio(c: CorMagic): Color = when (c) {
    CorMagic.W -> Color(0xFFF8E7B9)
    CorMagic.U -> Color(0xFFB3CEEA)
    CorMagic.B -> Color(0xFFA69F9D)
    CorMagic.R -> Color(0xFFEB9F82)
    CorMagic.G -> Color(0xFFC4D3CA)
    CorMagic.C -> Color(0xFFE2E0DD)
}

/** Cor acesa de cada mana (aparência neon, sobre o preto). O preto vira um violeta forte para aparecer. */
fun corNeon(c: CorMagic): Color = when (c) {
    CorMagic.W -> Color(0xFFFFF1B8)
    CorMagic.U -> Color(0xFF2FD3FF)
    CorMagic.B -> Color(0xFFC27BFF)
    CorMagic.R -> Color(0xFFFF3B4E)
    CorMagic.G -> Color(0xFF3DFF7A)
    CorMagic.C -> Color(0xFFE2E6EA)
}

/** Cor do texto e dos ícones do bloco em cada aparência. */
fun corTexto(aparencia: AparenciaMagic, cores: Set<CorMagic>): Color {
    val ordem = CoresDeck.combinacao(cores).ordem
    val escuro = Color(0xFF17151A)
    return when (aparencia) {
        AparenciaMagic.Neon -> corNeon(ordem.first())
        AparenciaMagic.Imagem -> Color.White
        else -> if (ordem.map { corMana(it).luminance() }.average() > 0.5) escuro else Color.White
    }
}

/** Sombra do texto: no neon é um brilho da própria cor; na imagem, uma sombra forte; nas outras, o tom oposto. */
fun sombraTexto(aparencia: AparenciaMagic, texto: Color): Shadow = when (aparencia) {
    AparenciaMagic.Neon -> Shadow(texto.copy(alpha = 0.95f), Offset.Zero, 22f)
    AparenciaMagic.Imagem -> Shadow(Color(0xE6000000), Offset(0f, 2f), 10f)
    else -> Shadow(if (texto.luminance() > 0.5f) Color(0xB3000000) else Color(0x99FFFFFF), Offset(0f, 1f), 6f)
}

/** Pincel com as cores acesas do deck (número e borda no neon). */
fun pincelNeon(cores: Set<CorMagic>): Brush {
    val l = CoresDeck.combinacao(cores).ordem.map(::corNeon)
    return if (l.size == 1) SolidColor(l[0]) else Brush.linearGradient(l)
}

/**
 * Fundo do bloco conforme a aparência. Tudo parado: nenhuma aparência tem animação (bateria). [semente] fixa onde
 * cada cor fica na fluida (distribuição aleatória); a chapada usa faixas organizadas.
 */
@Composable
fun FundoJogador(aparencia: AparenciaMagic, cores: Set<CorMagic>, semente: Int, forma: androidx.compose.ui.graphics.Shape, imagem: String? = null) {
    when (aparencia) {
        AparenciaMagic.Chapada -> FundoShader(MODO_CHAPADA, cores, semente)
        AparenciaMagic.Fluida -> FundoShader(MODO_FLUIDA, cores, semente)
        AparenciaMagic.Neon -> FundoNeon(cores)
        AparenciaMagic.Imagem -> FundoImagem(imagem, cores, semente)
    }
}

private const val MODO_CHAPADA = 0f
private const val MODO_FLUIDA = 1f

/**
 * Chapada, fluida e texturizada: um shader AGSL (GPU) só, desenhado uma vez (é imagem parada: só redesenha quando
 * o bloco muda). A fluida usa as regiões aleatórias de [DistribuicaoCores]; chapada e texturizada, faixas iguais.
 */
@Composable
private fun FundoShader(modo: Float, cores: Set<CorMagic>, semente: Int) {
    val ordem = CoresDeck.combinacao(cores).ordem
    val sementes = remember(ordem.size, semente) { DistribuicaoCores.sementes(ordem.size, semente) }
    val shader = remember { RuntimeShader(SHADER_FUNDO) }
    val sx = remember(sementes) { FloatArray(DistribuicaoCores.MAX_SEMENTES) { sementes.getOrNull(it)?.x ?: 0f } }
    val sy = remember(sementes) { FloatArray(DistribuicaoCores.MAX_SEMENTES) { sementes.getOrNull(it)?.y ?: 0f } }
    val sc = remember(sementes) { FloatArray(DistribuicaoCores.MAX_SEMENTES) { (sementes.getOrNull(it)?.cor ?: 0).toFloat() } }
    val cr = FloatArray(5) { corMana(ordem.getOrElse(it) { ordem[0] }).red }
    val cg = FloatArray(5) { corMana(ordem.getOrElse(it) { ordem[0] }).green }
    val cb = FloatArray(5) { corMana(ordem.getOrElse(it) { ordem[0] }).blue }
    val ar = FloatArray(5) { corApoio(ordem.getOrElse(it) { ordem[0] }).red }
    val ag = FloatArray(5) { corApoio(ordem.getOrElse(it) { ordem[0] }).green }
    val ab = FloatArray(5) { corApoio(ordem.getOrElse(it) { ordem[0] }).blue }
    Canvas(Modifier.fillMaxSize()) {
        shader.setFloatUniform("tam", size.width, size.height)
        shader.setFloatUniform("nc", ordem.size.toFloat())
        shader.setFloatUniform("modo", modo)
        shader.setFloatUniform("n", sementes.size.toFloat())
        shader.setFloatUniform("sx", sx)
        shader.setFloatUniform("sy", sy)
        shader.setFloatUniform("sc", sc)
        shader.setFloatUniform("cr", cr)
        shader.setFloatUniform("cg", cg)
        shader.setFloatUniform("cb", cb)
        shader.setFloatUniform("ar", ar)
        shader.setFloatUniform("ag", ag)
        shader.setFloatUniform("ab", ab)
        drawRect(ShaderBrush(shader))
    }
}

/**
 * Shader dos fundos (parado). Coordenadas em "unidades do lado curto" (q); u vai de 0 a 1 na largura do bloco.
 *
 * - Chapada: faixas iguais, lado a lado, na ordem do nome da combinação, na cor principal.
 * - Fluida: tinta não misturada, em três tons (escuro, principal e um clarão puxado para o tom de apoio), nas
 *   regiões aleatórias das sementes, com divisas onduladas e um pouco misturadas.
 */
private const val SHADER_FUNDO = """
uniform float2 tam;
uniform float modo;
uniform float n;
uniform float nc;
uniform float sx[16];
uniform float sy[16];
uniform float sc[16];
uniform float cr[5];
uniform float cg[5];
uniform float cb[5];
uniform float ar[5];
uniform float ag[5];
uniform float ab[5];

float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }

float ruido(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + float2(1.0, 0.0)), u.x), mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), u.x), u.y);
}

float fbm(float2 p) {
    float s = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        s += a * ruido(p);
        p = p * 2.02 + float2(17.1, 9.7);
        a *= 0.5;
    }
    return s / 0.96875;
}

float3 principal(float idx) {
    float3 c = float3(cr[0], cg[0], cb[0]);
    for (int k = 1; k < 5; k++) { if (abs(float(k) - idx) < 0.5) { c = float3(cr[k], cg[k], cb[k]); } }
    return c;
}

float3 apoio(float idx) {
    float3 c = float3(ar[0], ag[0], ab[0]);
    for (int k = 1; k < 5; k++) { if (abs(float(k) - idx) < 0.5) { c = float3(ar[k], ag[k], ab[k]); } }
    return c;
}

// Escuro de cada cor; no preto e no branco, um degrau a menos, para não sumir nem ficar cinza.
float3 escuro(float3 p) { return p * 0.55; }

// x: cor mais perto, y: segunda cor mais perto, z: distância até a divisa
float3 regiao(float2 q, float escala) {
    float d1 = 1e9; float d2 = 1e9; float i1 = 0.0; float i2 = 0.0;
    for (int k = 0; k < 16; k++) {
        if (float(k) >= n) { break; }
        float2 s = float2(sx[k], sy[k]) * tam / escala;
        float d = distance(q, s);
        if (d < d1) { d2 = d1; i2 = i1; d1 = d; i1 = sc[k]; }
        else if (d < d2) { d2 = d; i2 = sc[k]; }
    }
    return float3(i1, i2, d2 - d1);
}

half4 main(float2 p) {
    float escala = min(tam.x, tam.y);
    float2 q = p / escala;
    float u = p.x / tam.x;
    float faixa = clamp(floor(u * nc), 0.0, nc - 1.0);
    float3 cor;
    if (modo < 0.5) {
        cor = principal(faixa);
    } else {
        float2 qw = q + (float2(fbm(q * 1.7), fbm(q * 1.7 + float2(5.2, 1.3))) - 0.5) * 0.28;
        float3 r = regiao(qw, escala);
        float2 w = float2(fbm(q * 1.5), fbm(q * 1.5 + float2(5.2, 1.3)));
        float f = fbm(q * 2.4 + 3.2 * w);
        float mistura = 0.5 + 0.5 * smoothstep(0.0, 0.10, r.z);
        float3 b = mix(principal(r.y), principal(r.x), mistura);
        float3 clarao = mix(b, mix(apoio(r.y), apoio(r.x), mistura), 0.75);
        float3 c1 = mix(escuro(b), b, smoothstep(0.30, 0.48, f));
        cor = mix(c1, clarao, smoothstep(0.58, 0.78, f));
    }
    return half4(half3(clamp(cor, 0.0, 1.0)), 1.0);
}
"""

/**
 * Neon: fundo quase preto com um halo das cores do deck nos cantos, e a borda como um tubo de neon (várias camadas
 * do traço, da mais larga e apagada à mais fina e forte, imitam o brilho).
 */
@Composable
private fun FundoNeon(cores: Set<CorMagic>) {
    val ordem = CoresDeck.combinacao(cores).ordem
    val neons = ordem.map(::corNeon)
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFF07060B))
        // Um halo fraco de cada cor, nos cantos.
        val cantos = listOf(Offset(0f, size.height), Offset(size.width, 0f), Offset(size.width, size.height), Offset(0f, 0f), Offset(size.width / 2, size.height / 2))
        neons.forEachIndexed { k, c ->
            val o = cantos[k % cantos.size]
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.10f), Color.Transparent), o, size.maxDimension * 0.55f), size.maxDimension * 0.55f, o)
        }
        val pincel = if (neons.size == 1) SolidColor(neons[0]) else Brush.linearGradient(neons, Offset.Zero, Offset(size.width, size.height))
        val raio = 10.dp.toPx()
        listOf(16.dp to 0.08f, 9.dp to 0.18f, 4.5.dp to 0.45f, 2.dp to 1f).forEach { (largura, alfa) ->
            val w = largura.toPx()
            val dentro = 6.dp.toPx()
            drawRoundRect(
                pincel, topLeft = Offset(dentro, dentro), size = Size(size.width - 2 * dentro, size.height - 2 * dentro),
                cornerRadius = CornerRadius(raio), style = Stroke(w), alpha = alfa,
            )
        }
    }
}

/**
 * Imagem escolhida pelo jogador, cortada para cobrir o bloco, com um véu escuro para o texto branco ler bem. Sem
 * imagem (ou se o arquivo sumiu), mostra a chapada.
 */
@Composable
private fun FundoImagem(arquivo: String?, cores: Set<CorMagic>, semente: Int) {
    val imagem by produceState<ImageBitmap?>(null, arquivo) {
        value = if (arquivo == null) null else withContext(Dispatchers.IO) { carregarImagem(arquivo, 1600) }
    }
    val img = imagem
    if (img == null) { FundoShader(MODO_CHAPADA, cores, semente); return }
    Box(Modifier.fillMaxSize()) {
        Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x40000000), Color(0x80000000)))))
    }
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
