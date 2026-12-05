package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable

/** As três listas da ficha. */
enum class GrupoDetetive(val nome: String) { Suspeitos("Suspeitos"), Armas("Armas"), Locais("Locais") }

/**
 * Edições do jogo, com as cartas de cada uma. Os nomes podem mudar entre tiragens; a ficha deixa editar qualquer
 * nome (fica salvo por edição).
 */
enum class EdicaoDetetive(val nome: String, val listas: Map<GrupoDetetive, List<String>>) {
    DetetiveAtual(
        "Detetive (Estrela, 8 suspeitos)",
        mapOf(
            GrupoDetetive.Suspeitos to listOf("Sargento Bigode", "Chef Tony Gourmet", "Dona Violeta", "Sérgio Soturno", "Sr. Marinho", "Mordomo James", "Srta. Rosa", "Dona Branca"),
            GrupoDetetive.Armas to listOf("Arma química", "Espingarda", "Faca", "Pá", "Pé de cabra", "Soco inglês", "Tesoura", "Veneno"),
            GrupoDetetive.Locais to listOf("Banco", "Boate", "Cemitério", "Estação de trem", "Floricultura", "Hospital", "Hotel", "Mansão", "Praça", "Prefeitura", "Restaurante"),
        ),
    ),
    DetetiveClassico(
        "Detetive clássico (6 suspeitos)",
        mapOf(
            GrupoDetetive.Suspeitos to listOf("Srta. Rosa", "Coronel Mostarda", "Dona Branca", "Sr. Marinho", "Dona Violeta", "Professor Black"),
            GrupoDetetive.Armas to listOf("Castiçal", "Faca", "Cano", "Revólver", "Corda", "Chave inglesa"),
            GrupoDetetive.Locais to listOf("Cozinha", "Salão de festas", "Jardim de inverno", "Sala de jantar", "Sala de jogos", "Biblioteca", "Sala de estar", "Hall", "Escritório"),
        ),
    ),
    Clue(
        "Clue (cartas em inglês)",
        mapOf(
            GrupoDetetive.Suspeitos to listOf("Miss Scarlett", "Colonel Mustard", "Mrs. White", "Mr. Green", "Mrs. Peacock", "Professor Plum"),
            GrupoDetetive.Armas to listOf("Candlestick", "Knife", "Lead Pipe", "Revolver", "Rope", "Wrench"),
            GrupoDetetive.Locais to listOf("Kitchen", "Ballroom", "Conservatory", "Dining Room", "Billiard Room", "Library", "Lounge", "Hall", "Study"),
        ),
    ),
}

/** O que se anota numa célula: nada, não tem, tem, ou talvez. */
enum class MarcaDetetive(val simbolo: String, val descricao: String) {
    Vazia("", "sem marca"), NaoTem("✕", "não tem"), Tem("✓", "tem"), Talvez("?", "talvez");

    /** Próxima marca ao tocar: vazia → não tem → tem → talvez → vazia. */
    fun proxima(): MarcaDetetive = entries[(ordinal + 1) % entries.size]
}

/**
 * A ficha: uma coluna por jogador, uma linha por carta. [marcas] guarda só as células marcadas, pela chave
 * "grupo:linha:coluna". [nomes] guarda os nomes trocados pela pessoa, pela chave "edição:grupo:linha".
 */
@Serializable
data class FichaDetetive(
    val edicao: EdicaoDetetive = EdicaoDetetive.DetetiveAtual,
    val colunas: Int = 4,
    val marcas: Map<String, MarcaDetetive> = emptyMap(),
    val nomes: Map<String, String> = emptyMap(),
) {
    fun nome(g: GrupoDetetive, linha: Int): String =
        nomes["${edicao.name}:${g.name}:$linha"] ?: edicao.listas.getValue(g)[linha]

    fun marca(g: GrupoDetetive, linha: Int, coluna: Int): MarcaDetetive = marcas["${g.name}:$linha:$coluna"] ?: MarcaDetetive.Vazia

    fun marcar(g: GrupoDetetive, linha: Int, coluna: Int, m: MarcaDetetive): FichaDetetive {
        val chave = "${g.name}:$linha:$coluna"
        return copy(marcas = if (m == MarcaDetetive.Vazia) marcas - chave else marcas + (chave to m))
    }

    fun renomear(g: GrupoDetetive, linha: Int, novo: String): FichaDetetive {
        val chave = "${edicao.name}:${g.name}:$linha"
        val original = edicao.listas.getValue(g)[linha]
        return copy(nomes = if (novo.isBlank() || novo == original) nomes - chave else nomes + (chave to novo))
    }

    /** Alguém tem a carta (algum ✓ na linha): ela está fora do envelope. */
    fun descartada(g: GrupoDetetive, linha: Int): Boolean = (0 until colunas).any { marca(g, linha, it) == MarcaDetetive.Tem }

    /** Todos marcaram que não têm: é a carta do envelope. */
    fun noEnvelope(g: GrupoDetetive, linha: Int): Boolean = colunas > 0 && (0 until colunas).all { marca(g, linha, it) == MarcaDetetive.NaoTem }

    /** Ficha nova (mesma edição e jogadores), sem marcas; os nomes trocados ficam. */
    fun limpa() = copy(marcas = emptyMap())

    companion object {
        const val MIN_COLUNAS = 2
        const val MAX_COLUNAS = 8
    }
}
