package io.github.andrexagris.assistentetabuleiro.logica

/** Nomes de cores em português para o sorteio de cor: a cor sorteada recebe o nome da mais parecida. */
object NomesCores {
    private val tabela = listOf(
        "Preto" to 0x000000, "Branco" to 0xFFFFFF, "Cinza" to 0x808080, "Cinza-claro" to 0xC8C8C8, "Grafite" to 0x3C3C3C,
        "Vermelho" to 0xE02020, "Vinho" to 0x722F37, "Bordô" to 0x800020, "Rosa" to 0xFF8FB0, "Rosa-choque" to 0xFF1493,
        "Salmão" to 0xFA8072, "Coral" to 0xFF7F50, "Laranja" to 0xFF8C00, "Pêssego" to 0xFFCBA4, "Marrom" to 0x8B4513,
        "Chocolate" to 0x5C3317, "Caramelo" to 0xC68E3F, "Bege" to 0xE8D8B8, "Creme" to 0xFFFDD0, "Amarelo" to 0xFFE020,
        "Mostarda" to 0xC9A227, "Dourado" to 0xD4AF37, "Oliva" to 0x808000, "Verde-limão" to 0x9ACD32, "Verde" to 0x22A040,
        "Verde-escuro" to 0x0B5D2A, "Verde-menta" to 0x98FFB3, "Verde-água" to 0x40E0C0, "Turquesa" to 0x30C8D0, "Ciano" to 0x00E5FF,
        "Azul-celeste" to 0x87CEEB, "Azul" to 0x1E60D0, "Azul-marinho" to 0x0B1F5C, "Azul-petróleo" to 0x0F5560, "Anil" to 0x3F3FA0,
        "Lilás" to 0xC8A2C8, "Lavanda" to 0xB4A8E8, "Roxo" to 0x7A2DB8, "Violeta" to 0x9B30FF, "Magenta" to 0xE020C0, "Ameixa" to 0x5E2750,
    )

    /** Nome da cor nomeada mais próxima (distância RGB ponderada pela percepção). */
    fun nome(rgb: Int): String = tabela.minBy { (_, c) -> distancia(rgb, c) }.first

    private fun distancia(a: Int, b: Int): Double {
        val r1 = (a shr 16) and 255; val g1 = (a shr 8) and 255; val b1 = a and 255
        val r2 = (b shr 16) and 255; val g2 = (b shr 8) and 255; val b2 = b and 255
        val rm = (r1 + r2) / 2.0
        val dr = (r1 - r2).toDouble(); val dg = (g1 - g2).toDouble(); val db = (b1 - b2).toDouble()
        return (2 + rm / 256) * dr * dr + 4 * dg * dg + (2 + (255 - rm) / 256) * db * db
    }

    fun hex(rgb: Int) = "#%06X".format(rgb and 0xFFFFFF)
}
