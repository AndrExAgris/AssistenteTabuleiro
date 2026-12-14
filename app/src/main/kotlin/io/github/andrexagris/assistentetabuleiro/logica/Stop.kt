package io.github.andrexagris.assistentetabuleiro.logica

import kotlin.random.Random

/** Um grupo de categorias do Stop. */
data class GrupoStop(val nome: String, val itens: List<String>)

/**
 * Stop (Adedanha) com papel e caneta: o app só dá a lista de categorias para o grupo escolher e sorteia a letra.
 * Veio do Minijogos (JogosMobile, data/grupo/stop.json) em 14/12/2026, com as mesmas 90 categorias.
 */
object Stop {
    /** Das mais populares para as menos populares: os grupos nessa ordem e, dentro de cada um, também. */
    val GRUPOS = listOf(
        GrupoStop(
            "Clássicas",
            listOf(
                "Nome",
                "CEP (cidade, estado ou país)",
                "Animal",
                "Cor",
                "Fruta",
                "Objeto",
                "Carro",
                "Marca",
                "Profissão",
                "Comida",
                "Minha sogra é... (MSÉ)",
                "Parte do corpo",
                "Filme",
                "Ator ou atriz",
                "Cantor ou cantora",
                "Time de futebol",
            ),
        ),
        GrupoStop(
            "Muito usadas",
            listOf(
                "FLV (fruta, legume ou verdura)",
                "País",
                "Cidade",
                "Novela",
                "Série",
                "Música",
                "Banda",
                "Personagem",
                "Desenho animado",
                "Flor",
                "Esporte",
                "Bebida",
                "Doce ou sobremesa",
                "Roupa ou acessório",
                "Brinquedo",
                "Instrumento musical",
                "Meio de transporte",
                "Programa de TV",
                "Super-herói",
                "Celebridade",
                "Verbo",
                "Adjetivo",
                "Elogio",
                "Defeito",
            ),
        ),
        GrupoStop(
            "Mais difíceis",
            listOf(
                "Inseto",
                "Ave",
                "Peixe ou bicho do mar",
                "Planta ou árvore",
                "Material escolar",
                "Utensílio de cozinha",
                "Coisa que tem na casa",
                "Remédio",
                "Doença",
                "Escritor ou escritora",
                "Livro",
                "Personagem histórico",
                "Jogo (de tabuleiro, cartas ou videogame)",
                "Palavra em inglês",
                "Estado do Brasil ou capital",
                "Rio, mar ou montanha",
                "Pedra ou metal",
                "Tempero",
                "Prato típico",
                "Cereal ou grão",
                "Ferramenta",
                "Aplicativo ou site",
                "Youtuber ou influenciador",
                "Atleta",
                "Dança ou ritmo musical",
                "Mitologia ou folclore",
                "Nome de cachorro",
                "Apelido",
                "Vilão",
                "Lugar turístico",
            ),
        ),
        GrupoStop(
            "Engraçadas",
            listOf(
                "Tenho na bolsa",
                "Levaria para uma ilha deserta",
                "Motivo para chegar atrasado",
                "Desculpa para não ir à festa",
                "Coisa de mãe",
                "Coisa de vó",
                "Chamaria para um churrasco",
                "Deveria ser crime",
                "Apelido de casal",
                "Coisa que dá vergonha",
                "Coisa que se perde fácil",
                "Presente ruim",
                "Nome de pet estranho",
                "Comida de festa infantil",
                "Coisa que se faz no ônibus",
                "Frase de professor",
                "Motivo para rir",
                "O que tem na geladeira",
                "Coisa que tem na praia",
                "Coisa que faz barulho",
            ),
        )
    )

    val CATEGORIAS: List<String> = GRUPOS.flatMap { it.itens }

    const val ALFABETO = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"

    /** Letras difíceis que costumam ficar de fora. */
    const val EXCLUIDAS_PADRAO = "KWYXQ"

    /** Letras que valem: o alfabeto sem as [excluidas], na ordem do alfabeto. */
    fun permitidas(excluidas: String): List<Char> = ALFABETO.filter { it !in excluidas }.toList()

    /**
     * Sorteia uma letra fora das [excluidas], evitando as que já [saidas]; quando todas as permitidas já saíram,
     * recomeça. Devolve null se todas estiverem excluídas.
     */
    fun sortearLetra(excluidas: String, saidas: String, aleatorio: Random): Char? {
        val possiveis = permitidas(excluidas)
        if (possiveis.isEmpty()) return null
        val novas = possiveis.filter { it !in saidas }
        val lista = novas.ifEmpty { possiveis }
        return lista[aleatorio.nextInt(lista.size)]
    }

    /** As letras que já saíram, depois de sortear [letra]: se a rodada recomeçou (todas tinham saído), só ela. */
    fun registrar(saidas: String, excluidas: String, letra: Char): String {
        val possiveis = permitidas(excluidas)
        val todasSairam = possiveis.all { it in saidas }
        return if (todasSairam) letra.toString() else saidas + letra
    }
}
