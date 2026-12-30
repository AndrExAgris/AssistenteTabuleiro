package io.github.andrexagris.assistentetabuleiro.catalogo

import androidx.compose.ui.graphics.vector.ImageVector
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones

/** [abreDireto]: tocar no grupo abre a única ferramenta dele, sem a lista. */
enum class Grupo(val id: String, val nome: String, val descricao: String, val icone: ImageVector, val abreDireto: Boolean = false) {
    Magic("magic", "Magic", "Contador de vida", AtIcones.Cards, abreDireto = true),
    Calculadoras("calculadoras", "Jogos", "7 Wonders, Catan e Detetive", AtIcones.Calculator),
    Placares("placares", "Placares", "Pontos, truco e contadores", AtIcones.Scoreboard),
    Mesa("mesa", "Mesa", "Turnos, tempo, escolher pelo dedo e votação", AtIcones.Users),
    Sorteios("sorteios", "Sorteios", "Sorteios diversos, roleta, cartas, moeda e Stop", AtIcones.ArrowsShuffle),
    Dados("dados", "Dados", "Dados comuns e World of Darkness", AtIcones.Dice5),
    Rpg("rpg", "RPG", "Iniciativa, nomes, mapas e ideias", AtIcones.Compass),
    Utilitarios("utilitarios", "Utilitários", "Notas, quadro branco e calculadora", AtIcones.Tool);

    companion object {
        fun deId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

/**
 * Uma ferramenta do app. [telaCheia]: a tela ocupa tudo, sem a barra superior (contador de vida, relógio…).
 * [partida]: é usada durante a partida e mostra o atalho para os utilitários.
 */
data class Ferramenta(
    val id: String,
    val grupo: Grupo,
    val nome: String,
    val descricao: String,
    val icone: ImageVector,
    val telaCheia: Boolean = false,
    val partida: Boolean = true,
    /** Nome na barra superior, quando o inteiro não cabe ao lado das ações. */
    val nomeNaBarra: String = nome,
)

object Catalogo {
    val ferramentas: List<Ferramenta> = listOf(
        Ferramenta("magic.vida", Grupo.Magic, "Contador de vida", "De 2 a 6 jogadores, 60 cartas ou Commander", AtIcones.Heart, telaCheia = true),

        Ferramenta("calc.7wonders", Grupo.Calculadoras, "7 Wonders", "Pontuação de fim de jogo e sorteio de maravilhas", AtIcones.BuildingMonument),
        Ferramenta("jogo.catan", Grupo.Calculadoras, "Gerador de tabuleiro de Catan", "Terrenos e números aleatórios e equilibrados, base ou 5 e 6 jogadores", AtIcones.Hexagon, nomeNaBarra = "Tabuleiro de Catan"),
        Ferramenta("jogo.detetive", Grupo.Calculadoras, "Ficha do Detetive", "Suspeitos, armas e locais para marcar (Detetive e Clue)", AtIcones.Search),

        Ferramenta("placar.rodadas", Grupo.Placares, "Placar por rodadas", "Canastra, buraco, pife, cacheta e qualquer jogo de somar", AtIcones.Table, nomeNaBarra = "Rodadas"),
        Ferramenta("placar.truco", Grupo.Placares, "Placar de truco", "Duas duplas, de 1 a 12, melhor de 3", AtIcones.PlayCard, nomeNaBarra = "Truco"),
        Ferramenta("placar.contadores", Grupo.Placares, "Contadores livres", "Contadores por jogador e da mesa", AtIcones.Numbers, nomeNaBarra = "Contadores"),

        Ferramenta("mesa.turnos", Grupo.Mesa, "Turno e rodada", "De quem é a vez e em que rodada estão", AtIcones.Refresh),
        Ferramenta("mesa.ampulheta", Grupo.Mesa, "Ampulheta", "Temporizador de decisão", AtIcones.Hourglass),
        Ferramenta("mesa.xadrez", Grupo.Mesa, "Relógio de xadrez", "Dois jogadores, com acréscimo opcional", AtIcones.Clock, telaCheia = true),
        Ferramenta("mesa.dedo", Grupo.Mesa, "Escolher pelo dedo", "Todos encostam um dedo e o app escolhe um ou divide em equipes", AtIcones.HandFinger, telaCheia = true),
        Ferramenta("mesa.votacao", Grupo.Mesa, "Votação anônima", "Passe o celular e revele no fim", AtIcones.Checkbox),

        Ferramenta("sorteio.generico", Grupo.Sorteios, "Sorteios diversos", "Número, cor, letra, lista, país, data e roleta", AtIcones.ArrowsShuffle),
        Ferramenta("sorteio.cartas", Grupo.Sorteios, "Cartas", "Baralho padrão, espanhol e tarô", AtIcones.Cards),
        Ferramenta("sorteio.moeda", Grupo.Sorteios, "Cara ou coroa", "Uma ou várias moedas", AtIcones.Coin),
        Ferramenta("sorteio.stop", Grupo.Sorteios, "Stop", "Categorias e sorteio de letra para a Adedanha", AtIcones.AlphabetLatin),

        Ferramenta("dados.comuns", Grupo.Dados, "Dados", "d4 a d100, expressões como 3d6+2 e descarte", AtIcones.Dice5),
        Ferramenta("dados.wod", Grupo.Dados, "World of Darkness", "Parada de d10 com dificuldade: 1 tira sucesso, 10 rola de novo", AtIcones.Moon),

        Ferramenta("rpg.iniciativa", Grupo.Rpg, "Ordem de iniciativa", "Turnos, rodadas, vida e condições do combate", AtIcones.Sword, nomeNaBarra = "Iniciativa"),
        Ferramenta("rpg.nomes", Grupo.Rpg, "Gerador de nomes", "Nomes novos em vários estilos ou com a sua lista", AtIcones.AlphabetLatin, nomeNaBarra = "Nomes"),
        Ferramenta("rpg.masmorra", Grupo.Rpg, "Masmorra", "Mapa de salas e corredores, com portas e entrada", AtIcones.Wall),
        Ferramenta("rpg.caverna", Grupo.Rpg, "Caverna", "Mapa de galerias naturais, todas ligadas", AtIcones.Mountain),
        Ferramenta("rpg.vila", Grupo.Rpg, "Vila", "Mapa com rua principal, casas, rio e floresta", AtIcones.BuildingCottage),
        Ferramenta("rpg.cidade", Grupo.Rpg, "Cidade", "Mapa de bairros, com praça, muralha e porto", AtIcones.BuildingCastle),
        Ferramenta("rpg.ideias", Grupo.Rpg, "Ideias rápidas", "Taverna, NPC, clima, tesouro e gancho", AtIcones.Sparkles),

        Ferramenta("util.notas", Grupo.Utilitarios, "Bloco de notas", "Um texto só, salvo a cada letra", AtIcones.Notes, partida = false),
        Ferramenta("util.quadro", Grupo.Utilitarios, "Quadro branco", "Desenhe com o dedo", AtIcones.Brush, telaCheia = true, partida = false),
        Ferramenta("util.calculadora", Grupo.Utilitarios, "Calculadora", "Com potência, raiz, porcentagem e divisão para baixo", AtIcones.Calculator, partida = false),
    )

    private val porId = ferramentas.associateBy { it.id }
    fun ferramenta(id: String?): Ferramenta? = porId[id]
    fun doGrupo(g: Grupo) = ferramentas.filter { it.grupo == g }

    /** Ferramentas que passaram para dentro de outra (v0.17.0): o id antigo, salvo nos recentes ou num atalho, continua valendo. */
    private val antigos = mapOf("mesa.equipes" to "mesa.dedo", "roleta" to "sorteio.generico")
    fun idAtual(id: String): String = antigos[id] ?: id

    /** Os utilitários do atalho rápido dentro das ferramentas de partida. */
    val utilitarios = listOf("util.notas", "util.calculadora", "util.quadro")
}
