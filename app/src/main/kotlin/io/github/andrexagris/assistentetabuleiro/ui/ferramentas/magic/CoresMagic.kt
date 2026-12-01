package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.andrexagris.assistentetabuleiro.logica.CoresDeck
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic

/**
 * Cores das manas do Magic. São cores do jogo (identidade de cor dos decks), não da interface, por isso
 * ficam fora do Open Design: é a única exceção do app à regra de não escrever cores à mão.
 * O preto é um roxo bem escuro para não sumir no tema escuro; todas têm contraste com o texto escolhido
 * por [textoDoDeck] (branco ou quase preto).
 */
fun corMana(c: CorMagic): Color = when (c) {
    CorMagic.W -> Color(0xFFEDE3C2)
    CorMagic.U -> Color(0xFF1C6CB5)
    CorMagic.B -> Color(0xFF3B2D4D)
    CorMagic.R -> Color(0xFFC4302B)
    CorMagic.G -> Color(0xFF1F7D45)
    CorMagic.C -> Color(0xFF8C9096)
}

/** Fundo do bloco: cor chapada, faixas chapadas (uma por cor) ou degradê. */
fun fundoDoDeck(cores: Set<CorMagic>, degrade: Boolean): Brush {
    val ordem = CoresDeck.combinacao(cores).ordem.map(::corMana)
    if (ordem.size == 1) return Brush.linearGradient(listOf(ordem[0], ordem[0]))
    if (degrade) return Brush.horizontalGradient(ordem)
    val n = ordem.size
    val paradas = ordem.flatMapIndexed { i, c -> listOf(i.toFloat() / n to c, (i + 1).toFloat() / n to c) }
    return Brush.horizontalGradient(*paradas.toTypedArray())
}

/** Texto do bloco: decide pela luminância média das cores do deck; a sombra do outro tom garante o contraste nas faixas. */
fun textoDoDeck(cores: Set<CorMagic>): Color {
    val ordem = CoresDeck.combinacao(cores).ordem.map(::corMana)
    val media = ordem.map { it.luminance() }.average()
    return if (media > 0.40) Color(0xFF14181C) else Color(0xFFFFFFFF)
}

fun sombraDoTexto(texto: Color): Color = if (texto.luminance() > 0.5f) Color(0xB3000000) else Color(0x99FFFFFF)
