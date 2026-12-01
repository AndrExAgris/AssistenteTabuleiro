package io.github.andrexagris.assistentetabuleiro.logica

/** Os baralhos do sorteio de cartas. "Frances" no código é o baralho padrão (o nome fica, porque está salvo). Cada carta tem um nome em português e, se tiver arte, o arquivo em assets/cartas. */
enum class Baralho(val nome: String) {
    Frances("Padrão (52)"), FrancesCoringas("Padrão com coringas (54)"), Espanhol("Espanhol (40)"), Taro("Tarô (78)");

    val cartas: List<Carta> by lazy {
        when (this) {
            Frances -> Baralhos.frances(false)
            FrancesCoringas -> Baralhos.frances(true)
            Espanhol -> Baralhos.espanhol()
            Taro -> Baralhos.taro()
        }
    }
}

/**
 * Uma carta, com a arte em [arquivo] (assets). [valor] e [naipe] só existem nas francesas.
 * [naipe] das francesas: 0 espadas, 1 copas, 2 ouros, 3 paus; -1 para coringa.
 */
data class Carta(val nome: String, val arquivo: String? = null, val valor: String = "", val naipe: Int = -1) {
    val vermelha get() = naipe == 1 || naipe == 2
}

object Baralhos {
    val SIMBOLOS_NAIPE = listOf("♠", "♥", "♦", "♣")
    private val NAIPES_FR = listOf("espadas", "copas", "ouros", "paus")
    private val VALORES_FR = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")
    private val NOMES_FR = listOf("Ás", "2", "3", "4", "5", "6", "7", "8", "9", "10", "Valete", "Dama", "Rei")

    fun frances(coringas: Boolean): List<Carta> {
        val l = (0..3).flatMap { n ->
            VALORES_FR.indices.map { v -> Carta("${NOMES_FR[v]} de ${NAIPES_FR[n]}", "cartas/padrao/${NAIPES_FR[n]}_%02d.webp".format(v + 1), VALORES_FR[v], n) }
        }
        return if (coringas) l + Carta("Coringa vermelho", "cartas/padrao/coringa_vermelho.webp", "★") + Carta("Coringa preto", "cartas/padrao/coringa_preto.webp", "★") else l
    }

    private val NAIPES_ES = listOf("oros" to "ouros", "copas" to "copas", "espadas" to "espadas", "bastos" to "paus")
    private val VALORES_ES = listOf(1, 2, 3, 4, 5, 6, 7, 10, 11, 12)

    private fun nomeEs(v: Int) = when (v) { 1 -> "Ás"; 10 -> "Sota"; 11 -> "Cavalo"; 12 -> "Rei"; else -> v.toString() }

    fun espanhol(): List<Carta> = NAIPES_ES.flatMap { (arq, pt) ->
        VALORES_ES.map { v -> Carta("${nomeEs(v)} de $pt", "cartas/espanhol/${arq}_%02d.webp".format(v)) }
    }

    private val ARCANOS_MAIORES = listOf(
        "fool" to "O Louco", "magician" to "O Mago", "high_priestess" to "A Sacerdotisa", "empress" to "A Imperatriz",
        "emperor" to "O Imperador", "hierophant" to "O Hierofante", "lovers" to "Os Enamorados", "chariot" to "O Carro",
        "strength" to "A Força", "hermit" to "O Eremita", "wheel_of_fortune" to "A Roda da Fortuna", "justice" to "A Justiça",
        "hanged_man" to "O Enforcado", "death" to "A Morte", "temperance" to "A Temperança", "devil" to "O Diabo",
        "tower" to "A Torre", "star" to "A Estrela", "moon" to "A Lua", "sun" to "O Sol",
        "judgement" to "O Julgamento", "world" to "O Mundo",
    )
    private val NAIPES_TARO = listOf("wands" to "paus", "cups" to "copas", "swords" to "espadas", "pentacles" to "ouros")

    private fun nomeTaro(v: Int) = when (v) { 1 -> "Ás"; 11 -> "Valete"; 12 -> "Cavaleiro"; 13 -> "Rainha"; 14 -> "Rei"; else -> v.toString() }

    fun taro(): List<Carta> =
        ARCANOS_MAIORES.mapIndexed { i, (arq, nome) -> Carta(nome, "cartas/tarot/%02d_%s.webp".format(i, arq)) } +
            NAIPES_TARO.flatMap { (arq, pt) -> (1..14).map { v -> Carta("${nomeTaro(v)} de $pt", "cartas/tarot/${arq}_%02d.webp".format(v)) } }
}
