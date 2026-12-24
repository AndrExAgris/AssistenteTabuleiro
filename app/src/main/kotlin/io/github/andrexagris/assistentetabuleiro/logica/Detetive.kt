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

/**
 * O que se anota em cada carta: nada, descartada (alguém tem, então não está no envelope), no envelope, ou suspeita.
 * Os nomes do enum ficam como estão por compatibilidade com o que já foi salvo.
 */
enum class MarcaDetetive(val simbolo: String, val descricao: String) {
    Vazia("", "sem marca"), NaoTem("✕", "descartada"), Tem("✓", "no envelope"), Talvez("?", "suspeita");

    /** Próxima marca ao tocar: vazia → descartada → no envelope → suspeita → vazia. */
    fun proxima(): MarcaDetetive = entries[(ordinal + 1) % entries.size]
}

/**
 * A ficha de quem está com o celular (a ficha é secreta: cada jogador usa a sua). Uma marca por carta: [marcas]
 * guarda só as cartas marcadas, pela chave "grupo:linha". [nomes] guarda os nomes trocados pela pessoa, pela chave
 * "edição:grupo:linha".
 */
@Serializable
data class FichaDetetive(
    val edicao: EdicaoDetetive = EdicaoDetetive.DetetiveAtual,
    val marcas: Map<String, MarcaDetetive> = emptyMap(),
    val nomes: Map<String, String> = emptyMap(),
) {
    fun nome(g: GrupoDetetive, linha: Int): String =
        nomes["${edicao.name}:${g.name}:$linha"] ?: edicao.listas.getValue(g)[linha]

    fun marca(g: GrupoDetetive, linha: Int): MarcaDetetive = marcas["${g.name}:$linha"] ?: MarcaDetetive.Vazia

    fun marcar(g: GrupoDetetive, linha: Int, m: MarcaDetetive): FichaDetetive {
        val chave = "${g.name}:$linha"
        return copy(marcas = if (m == MarcaDetetive.Vazia) marcas - chave else marcas + (chave to m))
    }

    fun renomear(g: GrupoDetetive, linha: Int, novo: String): FichaDetetive {
        val chave = "${edicao.name}:${g.name}:$linha"
        val original = edicao.listas.getValue(g).getOrNull(linha) ?: return this // campo da edição anterior, que ainda escrevia
        return copy(nomes = if (novo.isBlank() || novo == original) nomes - chave else nomes + (chave to novo))
    }

    /** Carta descartada: alguém tem, então não está no envelope. */
    fun descartada(g: GrupoDetetive, linha: Int): Boolean = marca(g, linha) == MarcaDetetive.NaoTem

    /**
     * A carta é a do envelope: marcada assim, ou a única do grupo que sobrou sem descartar (e nenhuma outra do grupo
     * marcada como do envelope).
     */
    fun noEnvelope(g: GrupoDetetive, linha: Int): Boolean {
        if (marca(g, linha) == MarcaDetetive.Tem) return true
        if (descartada(g, linha)) return false
        val outras = edicao.listas.getValue(g).indices.filter { it != linha }
        return outras.all { descartada(g, it) }
    }

    /** Ficha nova (mesma edição), sem marcas; os nomes trocados ficam. */
    fun limpa() = copy(marcas = emptyMap())
}
