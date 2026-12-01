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
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Cores das manas do Magic. São cores do jogo, não da interface, por isso ficam fora do Open Design: é a exceção do
 * app à regra de não escrever cores à mão.
 *
 * As cores base são as dos símbolos de mana impressos nas cartas (o círculo atrás do símbolo, como o Scryfall
 * reproduz: svgs.scryfall.io/card-symbols). No jogo, o preto e o incolor usam o mesmo cinza.
 */
fun corMana(c: CorMagic): Color = when (c) {
    CorMagic.W -> Color(0xFFF8F6D8)
    CorMagic.U -> Color(0xFFC1D7E9)
    CorMagic.B -> Color(0xFFCAC5C0)
    CorMagic.R -> Color(0xFFE49977)
    CorMagic.G -> Color(0xFFA3C095)
    CorMagic.C -> Color(0xFFCAC5C0)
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

/** Luminância média de cada textura (para escolher texto claro ou escuro): céu claro, água, névoa, fogo, mata, pedra. */
private fun luzDaTextura(c: CorMagic): Float = when (c) {
    CorMagic.W -> 0.85f; CorMagic.U -> 0.18f; CorMagic.B -> 0.05f; CorMagic.R -> 0.30f; CorMagic.G -> 0.18f; CorMagic.C -> 0.40f
}

/** Cor do texto e dos ícones do bloco em cada aparência. */
fun corTexto(aparencia: AparenciaMagic, cores: Set<CorMagic>): Color {
    val ordem = CoresDeck.combinacao(cores).ordem
    val escuro = Color(0xFF17151A)
    return when (aparencia) {
        AparenciaMagic.Neon -> corNeon(ordem.first())
        AparenciaMagic.Imagem -> Color.White
        AparenciaMagic.Texturizada -> if (ordem.map(::luzDaTextura).average() > 0.5) escuro else Color.White
        else -> if (ordem.map { corMana(it).luminance() }.average() > 0.40) escuro else Color.White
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
 * Fundo do bloco conforme a aparência. [semente] fixa onde cada cor fica; [animar] desliga o movimento (nas
 * miniaturas do dano de comandante, por exemplo).
 */
@Composable
fun FundoJogador(aparencia: AparenciaMagic, cores: Set<CorMagic>, semente: Int, forma: androidx.compose.ui.graphics.Shape, imagem: String? = null, animar: Boolean = true) {
    when (aparencia) {
        AparenciaMagic.Chapada -> FundoShader(MODO_CHAPADA, cores, semente, false)
        AparenciaMagic.Fluida -> FundoShader(MODO_FLUIDA, cores, semente, animar)
        AparenciaMagic.Texturizada -> FundoShader(MODO_TEXTURA, cores, semente, animar)
        AparenciaMagic.Neon -> FundoNeon(cores)
        AparenciaMagic.Imagem -> FundoImagem(imagem, cores, semente)
    }
}

private const val MODO_CHAPADA = 0f
private const val MODO_FLUIDA = 1f
private const val MODO_TEXTURA = 2f

/**
 * Tempo em segundos para as aparências com movimento. Avança umas 20 vezes por segundo (é lento: não precisa de
 * mais) e para quando a pessoa pediu menos movimento ou quando [ativo] é falso.
 */
@Composable
private fun tempoAnimado(ativo: Boolean): Float {
    val reduzido = OdTema.movimentoReduzido
    val t by produceState(0f, ativo, reduzido) {
        if (!ativo || reduzido) return@produceState
        val inicio = System.nanoTime() - (value * 1e9f).toLong()
        while (true) {
            value = ((System.nanoTime() - inicio) / 1e9).toFloat()
            delay(50)
        }
    }
    return t
}

/** Chapada, fluida e texturizada: um shader AGSL (GPU) só, com as regiões de [DistribuicaoCores]. */
@Composable
private fun FundoShader(modo: Float, cores: Set<CorMagic>, semente: Int, animar: Boolean) {
    val ordem = CoresDeck.combinacao(cores).ordem
    val sementes = remember(ordem.size, semente) { DistribuicaoCores.sementes(ordem.size, semente) }
    val shader = remember { RuntimeShader(SHADER_FUNDO) }
    val tempo = tempoAnimado(animar && modo != MODO_CHAPADA)
    val sx = remember(sementes) { FloatArray(DistribuicaoCores.MAX_SEMENTES) { sementes.getOrNull(it)?.x ?: 0f } }
    val sy = remember(sementes) { FloatArray(DistribuicaoCores.MAX_SEMENTES) { sementes.getOrNull(it)?.y ?: 0f } }
    val sc = remember(sementes) { FloatArray(DistribuicaoCores.MAX_SEMENTES) { (sementes.getOrNull(it)?.cor ?: 0).toFloat() } }
    val cr = FloatArray(5) { corMana(ordem.getOrElse(it) { ordem[0] }).red }
    val cg = FloatArray(5) { corMana(ordem.getOrElse(it) { ordem[0] }).green }
    val cb = FloatArray(5) { corMana(ordem.getOrElse(it) { ordem[0] }).blue }
    val mk = FloatArray(5) { ordem.getOrElse(it) { ordem[0] }.ordinal.toFloat() }
    Canvas(Modifier.fillMaxSize()) {
        shader.setFloatUniform("tam", size.width, size.height)
        shader.setFloatUniform("tempo", tempo)
        shader.setFloatUniform("modo", modo)
        shader.setFloatUniform("n", sementes.size.toFloat())
        shader.setFloatUniform("sx", sx)
        shader.setFloatUniform("sy", sy)
        shader.setFloatUniform("sc", sc)
        shader.setFloatUniform("cr", cr)
        shader.setFloatUniform("cg", cg)
        shader.setFloatUniform("cb", cb)
        shader.setFloatUniform("mk", mk)
        drawRect(ShaderBrush(shader))
    }
}

/**
 * Shader dos fundos. Coordenadas em "unidades do lado curto" (q); v vai de 0 (topo do bloco) a 1 (base, o lado do
 * jogador). Cada pixel pega a cor da semente mais perto, com as divisas distorcidas por ruído (menos na chapada de
 * duas cores, que é uma divisão reta no meio).
 *
 * Texturas (mk: 0 W, 1 U, 2 B, 3 R, 4 G, 5 C), na linha dos terrenos básicos do jogo:
 * branco = céu claro com nuvens e raios de sol (Planície); azul = água com reflexos (Ilha); preto = névoa e fumaça
 * escura (Pântano); vermelho = fogo subindo (Montanha); verde = grama e folhagem (Floresta); incolor = pedra com fendas.
 */
private const val SHADER_FUNDO = """
uniform float2 tam;
uniform float tempo;
uniform float modo;
uniform float n;
uniform float sx[16];
uniform float sy[16];
uniform float sc[16];
uniform float cr[5];
uniform float cg[5];
uniform float cb[5];
uniform float mk[5];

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

float3 corDe(float idx) {
    float3 c = float3(cr[0], cg[0], cb[0]);
    for (int k = 1; k < 5; k++) { if (abs(float(k) - idx) < 0.5) { c = float3(cr[k], cg[k], cb[k]); } }
    return c;
}

float manaDe(float idx) {
    float m = mk[0];
    for (int k = 1; k < 5; k++) { if (abs(float(k) - idx) < 0.5) { m = mk[k]; } }
    return m;
}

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

float3 textura(float m, float2 q, float v, float t) {
    if (m < 0.5) {
        float nuvem = fbm(q * 1.8 + float2(t * 0.015, 0.0));
        float3 ceu = mix(float3(1.0, 0.97, 0.86), float3(0.97, 0.86, 0.58), v);
        float raios = pow(max(0.0, sin(atan(q.x - 0.5, q.y + 0.6) * 18.0 + t * 0.05)), 8.0) * 0.12 * (1.0 - v);
        return mix(ceu, float3(1.0, 1.0, 0.98), smoothstep(0.45, 0.78, nuvem)) + raios;
    } else if (m < 1.5) {
        float onda = fbm(q * 2.6 + float2(t * 0.03, -t * 0.02));
        float3 agua = mix(float3(0.02, 0.17, 0.36), float3(0.09, 0.45, 0.74), onda);
        float c = abs(sin(fbm(q * 2.2 + float2(t * 0.02, t * 0.05)) * 9.0 + t * 0.35));
        float brilho = pow(1.0 - c, 5.0) * smoothstep(0.35, 0.75, onda);
        return agua + brilho * float3(0.45, 0.78, 1.0) * 0.35;
    } else if (m < 2.5) {
        float2 w = float2(fbm(q * 1.6 + t * 0.025), fbm(q * 1.6 - t * 0.02 + 4.0));
        float f = fbm(q * 1.4 + w * 2.2);
        return mix(float3(0.04, 0.03, 0.06), float3(0.34, 0.28, 0.42), smoothstep(0.38, 0.88, f));
    } else if (m < 3.5) {
        float chama = fbm(float2(q.x * 3.2, q.y * 2.0 + t * 0.9));
        float lingua = fbm(float2(q.x * 6.0, q.y * 3.0 + t * 1.4));
        float calor = 0.34 + v * 0.42 + (chama - 0.5) * 1.1 + (lingua - 0.5) * 0.5;
        float3 c = mix(float3(0.10, 0.01, 0.0), float3(0.70, 0.08, 0.02), smoothstep(0.05, 0.40, calor));
        c = mix(c, float3(1.0, 0.42, 0.05), smoothstep(0.40, 0.70, calor));
        return mix(c, float3(1.0, 0.86, 0.38), smoothstep(0.72, 0.98, calor));
    } else if (m < 4.5) {
        float vento = sin(q.y * 3.0 + t * 0.9) * 0.012 * v;
        float lamina = fbm(float2((q.x + vento) * 26.0, q.y * 2.6));
        float folha = fbm(q * 5.0 + 7.0 + float2(sin(t * 0.35) * 0.06, cos(t * 0.27) * 0.05));
        float3 grama = mix(float3(0.06, 0.24, 0.06), float3(0.26, 0.55, 0.14), lamina);
        float3 mata = mix(float3(0.04, 0.17, 0.07), float3(0.45, 0.70, 0.22), smoothstep(0.42, 0.80, folha));
        return mix(mata, grama, smoothstep(0.35, 0.75, v + (folha - 0.5) * 0.3));
    }
    float f = fbm(q * 2.8);
    float rid = 1.0 - abs(ruido(q * 5.5) * 2.0 - 1.0);
    float fenda = smoothstep(0.93, 1.0, rid);
    return mix(float3(0.40, 0.39, 0.38), float3(0.73, 0.71, 0.68), f) - fenda * 0.22;
}

half4 main(float2 p) {
    float escala = min(tam.x, tam.y);
    float2 q = p / escala;
    float v = p.y / tam.y;
    float t = tempo;
    float2 qw = q;
    float amp = 0.0;
    if (modo > 0.5 && modo < 1.5) { amp = 0.14; }
    else if (n > 2.5) { amp = 0.07; }
    if (amp > 0.0) {
        qw = q + (float2(fbm(q * 1.7 + float2(0.0, t * 0.06)), fbm(q * 1.7 + float2(5.2, 1.3) - t * 0.05)) - 0.5) * amp * 2.0;
    }
    float3 r = regiao(qw, escala);
    float3 cor;
    if (modo < 0.5) {
        cor = corDe(r.x);
    } else if (modo < 1.5) {
        float2 w = float2(fbm(q * 1.5 + float2(0.0, t * 0.07)), fbm(q * 1.5 + float2(5.2, 1.3) - t * 0.05));
        float f = fbm(q * 2.1 + 3.0 * w + t * 0.03);
        float3 b1 = corDe(r.x);
        float3 b2 = corDe(r.y);
        float mistura = 0.5 + 0.5 * smoothstep(0.0, 0.10, r.z);
        float3 b = mix(b2, b1, mistura);
        float3 escuro = b * 0.82;
        float3 claro = mix(b, float3(1.0), 0.6);
        float3 c1 = mix(escuro, b, smoothstep(0.30, 0.48, f));
        cor = mix(c1, claro, smoothstep(0.58, 0.78, f));
    } else {
        float3 t1 = textura(manaDe(r.x), q, v, t);
        float3 t2 = textura(manaDe(r.y), q, v, t);
        cor = mix(t2, t1, 0.5 + 0.5 * smoothstep(0.0, 0.04, r.z));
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
    if (img == null) { FundoShader(MODO_CHAPADA, cores, semente, false); return }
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
