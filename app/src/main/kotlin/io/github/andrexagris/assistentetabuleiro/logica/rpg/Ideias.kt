package io.github.andrexagris.assistentetabuleiro.logica.rpg

import kotlin.random.Random

/** Ideias rápidas para a mesa. Cada uma junta pedaços sorteados de listas escritas para o app, sem sistema de regras. */
enum class TipoIdeia(val nome: String) { Taverna("Taverna"), Personagem("Personagem"), Clima("Clima"), Tesouro("Tesouro"), Gancho("Gancho") }

/** Uma ideia pronta: o título e as linhas (rótulo e texto). */
@kotlinx.serialization.Serializable
data class Ideia(val tipo: TipoIdeia, val titulo: String, val linhas: List<Pair<String, String>>) {
    fun texto() = titulo + linhas.joinToString("") { (r, t) -> "\n$r: $t" }
}

object Ideias {
    private fun nome(r: Random): String = cadeias[r.nextInt(cadeias.size)].gerar(1, r).firstOrNull() ?: "Tareja"
    private val cadeias by lazy { listOf(EstiloNomes.Reino, EstiloNomes.Reino, EstiloNomes.Floresta, EstiloNomes.Montanha, EstiloNomes.Norte, EstiloNomes.Deserto).map { CadeiaNomes(it.exemplos) } }
    private val lugares by lazy { CadeiaNomes(EstiloNomes.Lugares.exemplos) }

    fun gerar(t: TipoIdeia, r: Random = Random.Default): Ideia = when (t) {
        TipoIdeia.Taverna -> {
            // O nome concorda com o bicho ou objeto: cada um traz o próprio artigo.
            val (coisa, feminino) = COISAS.random(r)
            val jeito = JEITOS.random(r)
            Ideia(t, (if (feminino) "A $coisa " else "O $coisa ") + (if (feminino) jeito.second else jeito.first), listOf(
                "Ambiente" to AMBIENTES.random(r), "Quem atende" to "${nome(r)}, ${ATENDENTES.random(r)}", "Especialidade" to PRATOS.random(r),
                "Hoje à noite" to NOITES.random(r), "Boato" to BOATOS.random(r),
            ))
        }
        TipoIdeia.Personagem -> Ideia(t, nome(r), listOf(
            "Ofício" to OFICIOS.random(r), "Aparência" to APARENCIAS.random(r), "Jeito" to JEITOS_DE_SER.random(r), "Quer" to DESEJOS.random(r), "Segredo" to SEGREDOS.random(r),
        ))
        TipoIdeia.Clima -> {
            val c = CEUS.random(r)
            Ideia(t, c.first, listOf("Como está" to c.second, "Vento" to VENTOS.random(r), "Na viagem" to EFEITOS.random(r), "Sinal" to SINAIS.random(r)))
        }
        TipoIdeia.Tesouro -> {
            val objetos = OBJETOS.shuffled(r).take(2)
            Ideia(t, RECIPIENTES.random(r), listOf(
                "Moedas" to MOEDAS.random(r), "Objetos" to objetos.joinToString(" e ").replaceFirstChar { it.uppercase() } + ".", "Peça especial" to "${ESPECIAIS.random(r)}, ${MARCAS.random(r)}", "Complicação" to COMPLICACOES.random(r),
            ))
        }
        TipoIdeia.Gancho -> {
            val lugar = lugares.gerar(1, r).firstOrNull() ?: "Pedrabranca"
            Ideia(t, "Em $lugar", listOf(
                "O que aconteceu" to ACONTECIDOS.random(r), "Quem pede ajuda" to "${nome(r)}, ${PEDINTES.random(r)}", "O que oferece" to PAGAS.random(r), "Por trás disso" to REVIRAVOLTAS.random(r),
            ))
        }
    }

    private val COISAS = listOf("Javali" to false, "Corvo" to false, "Barril" to false, "Dragão" to false, "Caldeirão" to false, "Cavalo" to false, "Machado" to false, "Galo" to false, "Lampião" to false, "Gigante" to false, "Bode" to false, "Escudo" to false,
        "Raposa" to true, "Caneca" to true, "Coruja" to true, "Âncora" to true, "Sereia" to true, "Bota" to true, "Lanterna" to true, "Cabra" to true, "Espada" to true, "Panela" to true, "Lebre" to true, "Coroa" to true)
    private val JEITOS = listOf("Dourado" to "Dourada", "Manco" to "Manca", "Sonolento" to "Sonolenta", "Caolho" to "Caolha", "Cantor" to "Cantora", "Sem Dono" to "Sem Dono", "Furado" to "Furada", "Sorridente" to "Sorridente", "do Rei" to "do Rei",
        "Vermelho" to "Vermelha", "Teimoso" to "Teimosa", "Perdido" to "Perdida", "Torto" to "Torta", "da Meia-Noite" to "da Meia-Noite", "Enferrujado" to "Enferrujada", "Silencioso" to "Silenciosa")
    private val AMBIENTES = listOf("Teto baixo, vigas escuras e cheiro de cebola frita.", "Mesas compridas onde estranhos acabam dividindo o banco.", "Um navio virado de cabeça para baixo serve de telhado.", "Limpa demais; o dono espana as cadeiras vazias.",
        "Uma lareira no meio do salão e bancos em volta.", "Quadros de antigos fregueses cobrem as paredes.", "O chão afunda para o lado e as canecas escorregam.", "Porão de pedra, frio até no verão.", "Metade taverna, metade ferraria: há faíscas no balcão.", "Cortinas grossas separam cada mesa.",
        "Um jardim interno com uma árvore mais velha que a casa.", "Barulhenta: três músicos e nenhum combina com o outro.")
    private val ATENDENTES = listOf("que nunca esquece uma dívida", "que fala com as canecas", "que já foi soldado e conta sempre a mesma batalha", "que finge não ouvir perguntas", "que cobra adiantado de quem usa capuz", "que aposta em tudo", "que tem um lobo velho dormindo atrás do balcão",
        "que serve primeiro quem elogia a sopa", "que troca bebida por histórias", "que está procurando quem compre a casa", "que tem medo de magia", "que conhece todos pelo apelido")
    private val PRATOS = listOf("Ensopado de cogumelos com pão preto.", "Torta de enguia, melhor do que parece.", "Queijo defumado em folhas de carvalho.", "Cerveja escura com mel e pimenta.", "Javali assado, só às sextas.", "Sopa que ferve há onze anos na mesma panela.", "Pão recheado com maçã e toucinho.", "Vinho de amora que mancha os dentes.",
        "Peixe salgado com molho de ervas azedas.", "Um licor verde que ninguém sabe do que é feito.", "Bolinhos fritos de abóbora.", "Chá de casca de árvore, amargo e forte.")
    private val NOITES = listOf("Um casamento que ninguém parece comemorar.", "Um torneio de queda de braço com prêmio estranho.", "Mercadores comparam mapas que não batem.", "Um hóspede não desce do quarto há três dias.", "A guarda procura alguém e olha cada rosto.", "Um bardo canta sobre gente que está no salão.",
        "Todos param de falar quando a porta abre.", "Uma criança vende amuletos de mesa em mesa.", "Dois velhos inimigos dividem a mesma mesa.", "Falta luz: alguém comprou todas as velas da cidade.")
    private val BOATOS = listOf("O moinho anda de noite, sem vento.", "O novo cobrador de impostos não come nem bebe.", "Acharam uma escada no fundo do poço.", "As vacas só dão leite de um lado do rio.", "Há um prêmio por um gato de três cores.", "O sino toca sozinho antes de cada morte.", "Um navio voltou sem ninguém, mas com o jantar quente.",
        "A floresta avançou vinte passos desde o inverno.", "O conde trocou de escudo e não explicou.", "Quem dorme no quarto sete sonha com a mesma porta.")

    private val OFICIOS = listOf("Relojoeira que conserta também fechaduras", "Coveiro da vila", "Vendedora de mapas usados", "Pastor com ovelhas demais", "Escriba de cartas de amor", "Caçadora aposentada", "Barqueiro do único cais", "Aprendiz de alquimista", "Músico sem instrumento", "Guarda do portão, turno da noite",
        "Parteira e curandeira", "Cozinheiro de um nobre falido", "Tecelã de bandeiras", "Cobrador de pedágio", "Domadora de falcões", "Pedreiro que conhece todas as paredes")
    private val APARENCIAS = listOf("Cicatriz fina do queixo à orelha.", "Roupas caras, muito remendadas.", "Mãos sempre manchadas de tinta.", "Cabelo branco e rosto jovem.", "Um olho de cada cor.", "Botas de tamanhos diferentes.", "Anéis em todos os dedos, menos um.", "Voz que não combina com o tamanho.", "Capa pesada até no calor.", "Um dente de prata que aparece ao sorrir.", "Anda sem fazer barulho.", "Cheiro de fumaça e lavanda.")
    private val JEITOS_DE_SER = listOf("Responde pergunta com pergunta.", "Ri na hora errada.", "Conta moedas enquanto conversa.", "Confia rápido demais.", "Desconfia de quem sorri.", "Fala baixo para fazer os outros chegarem perto.", "Corrige a gramática de todos.", "Promete mais do que pode cumprir.", "Tem uma superstição para cada situação.", "Nunca se senta de costas para a porta.", "Trata bichos melhor que gente.", "Esquece nomes e inventa outros.")
    private val DESEJOS = listOf("Voltar para casa sem ter que explicar por que saiu.", "Provar que uma lenda antiga é verdade.", "Pagar uma dívida antes da lua cheia.", "Encontrar quem escreveu uma carta sem assinatura.", "Ser lembrado por alguma coisa, qualquer coisa.", "Comprar de volta a casa da família.", "Fugir antes de um casamento.", "Achar um substituto para o próprio posto.", "Ver o mar uma vez.", "Vingar um irmão, com calma.", "Aprender a ler sem que ninguém descubra.", "Que parem de fazer perguntas sobre o porão.")
    private val SEGREDOS = listOf("Usa o nome de outra pessoa.", "Guarda a única chave de um lugar proibido.", "Já serviu ao vilão que todos temem.", "Está morrendo e não contou a ninguém.", "É herdeiro de um título que não quer.", "Vende informação para os dois lados.", "Viu o crime e disse que não.", "Conversa com alguém que ninguém mais vê.", "Roubou o objeto que todos procuram.", "Não envelhece há quarenta anos.", "Tem um mapa tatuado nas costas.", "Escreve os boatos que espalha.")

    private val CEUS = listOf("Névoa densa" to "Não se enxerga além de vinte passos e os sons parecem vir de todo lado.", "Chuva fina" to "Molha devagar, o dia inteiro, até a roupa pesar.", "Tempestade" to "Raios a cada minuto e trovões que calam qualquer conversa.", "Céu limpo" to "Sol forte de manhã e muitas estrelas à noite.", "Geada" to "A grama estala sob as botas e a água congela nos cantis.", "Calor parado" to "O ar treme na estrada e ninguém quer andar ao meio-dia.",
        "Neve" to "Flocos grandes cobrem os rastros em poucos minutos.", "Nuvens baixas" to "Um teto cinzento que promete chuva e não cumpre.", "Granizo" to "Pedras do tamanho de nozes, por poucos minutos.", "Garoa e sol" to "Arco-íris duplo e lama no caminho.", "Poeira" to "Um véu amarelo entra nos olhos e na comida.", "Eclipse" to "A luz some no meio do dia e os bichos se calam.")
    private val VENTOS = listOf("Nenhum. Nem uma folha se mexe.", "Brisa fria vinda do norte.", "Rajadas que apagam tochas.", "Constante, empurra para trás quem anda contra ele.", "Muda de lado a cada hora.", "Traz cheiro de mar, mesmo longe dele.", "Assobia nas pedras como se fosse música.", "Quente, como a respiração de um bicho enorme.")
    private val EFEITOS = listOf("O caminho leva o dobro do tempo.", "Rastros são fáceis de seguir, inclusive os do grupo.", "Só dá para acender fogo em lugar coberto.", "Montarias ficam nervosas.", "Mensagens gritadas não chegam longe.", "O rio sobe e a travessia muda de lugar.", "É um bom dia para viajar, e todos pensaram o mesmo.", "Quem dorme ao relento acorda exausto.", "Dá para ouvir quem se aproxima muito antes de ver.", "Arcos e cordas molhados falham mais.")
    private val SINAIS = listOf("Pássaros voando na direção errada.", "Um anel em volta da lua.", "Formigas fechando os buracos.", "O gado deitado todo junto.", "Uma nuvem que não sai do lugar.", "Cheiro de ferro no ar.", "Sinos distantes, sem vila por perto.", "Nada fora do comum, o que já é estranho.")

    private val RECIPIENTES = listOf("Um baú sem fechadura", "Uma bolsa costurada por dentro", "Um cofre de parede", "Um caixão pequeno demais", "Um vaso de barro lacrado", "Uma gaveta falsa", "Um saco de farinha pesado demais", "Um ninho de gralhas", "Uma estátua oca", "Um livro com as páginas cortadas", "Um barril de peixe salgado", "Uma caixa de música")
    private val MOEDAS = listOf("Um punhado de cobre e uma moeda de ouro partida ao meio.", "Pratas de um reino que não existe mais.", "Um saquinho cheio, metade falsa.", "Ouro suficiente para um mês sem trabalhar.", "Nenhuma, só um bilhete de penhor.", "Moedas furadas, presas num cordão.", "Poucas, mas de um tipo que colecionadores disputam.", "Uma fortuna em moedas miúdas, difícil de carregar.", "Barras de prata com o selo raspado.", "Fichas de jogo de uma casa famosa.")
    private val OBJETOS = listOf("um pente de osso entalhado", "três rubis pequenos e um de vidro", "um mapa sem o norte", "uma luneta rachada", "um lenço bordado com iniciais", "um punhal cerimonial sem corte", "uma chave de vidro", "um dado com sete lados", "cartas amarradas com fita azul", "um frasco de perfume quase vazio", "um sinete de cera", "uma flauta que não faz som",
        "um espelho de bolso manchado", "sementes num envelope datado", "um retrato em miniatura", "um colar de contas de âmbar", "uma ampulheta com areia preta", "um diário escrito ao contrário")
    private val ESPECIAIS = listOf("Um anel de ferro", "Uma lâmina curta", "Um manto cinzento", "Uma lanterna de cobre", "Um cajado torto", "Um broche de prata", "Uma máscara de madeira", "Um par de luvas", "Um sino sem badalo", "Um escudo pequeno", "Uma pena de escrever", "Uma bússola")
    private val MARCAS = listOf("morno ao toque", "que pesa mais à noite", "com um nome riscado", "que aponta sempre para quem mente", "que nunca se molha", "marcado com o brasão de uma casa rival", "que brilha perto de água parada", "que faz o dono sonhar com o anterior", "que não aparece em espelhos", "que range quando há perigo", "que os animais evitam", "que só funciona nas mãos certas")
    private val COMPLICACOES = listOf("O dono está vivo e procurando.", "Metade pertence a um templo.", "Quem pegou antes devolveu, e ninguém sabe por quê.", "Há uma lista com os nomes de quem já o teve.", "Tudo está coberto por um pó que mancha a pele.", "Alguém do grupo reconhece um dos objetos.", "Só dá para levar uma parte sem fazer barulho.", "É a prova de um crime.", "O recipiente vale mais que o conteúdo.", "Nenhuma: é sorte mesmo.")

    private val ACONTECIDOS = listOf("As crianças da vila acordaram falando uma língua antiga.", "A ponte apareceu do outro lado do rio.", "Sumiram todos os espelhos numa noite só.", "Um forasteiro morreu com o retrato de alguém do grupo no bolso.", "O poço secou e dá para ouvir vozes no fundo.", "Um exército acampou perto e não diz o que espera.", "A colheita nasceu três meses antes, e tem gosto de cinza.", "Alguém está deixando flores em portas, e quem recebe some.", "O fantasma da torre pediu para ser ouvido no tribunal.", "Dois prefeitos dizem ter vencido a mesma eleição.",
        "Um dragão mandou uma carta, muito educada.", "O mapa oficial da região foi trocado por um falso.", "A estátua da praça mudou de posição.", "Uma caravana chegou inteira, menos os condutores.")
    private val PEDINTES = listOf("que perdeu o irmão nisso", "autoridade local sem mais a quem recorrer", "que se sente culpado", "que só quer que seja discreto", "que oferece mais do que tem", "que já contratou outro grupo antes", "que nem devia estar contando isso", "uma criança muito séria", "que representa alguém que prefere não aparecer", "que jura que não é a primeira vez")
    private val PAGAS = listOf("Um bom dinheiro, metade agora.", "Uma casa abandonada, com documento e tudo.", "Um favor de alguém importante.", "Passagem segura por terras fechadas.", "A resposta para uma pergunta que o grupo já fez.", "Uma arma de família.", "Comida e cama enquanto durar.", "O perdão de uma dívida ou de um crime.", "Quase nada, mas a vila inteira vai lembrar.", "Um animal raro e bem treinado.")
    private val REVIRAVOLTAS = listOf("Quem pede ajuda foi quem começou.", "O culpado está tentando evitar algo pior.", "É tudo encenação para esvaziar a vila.", "A criatura só quer voltar para casa.", "Há duas causas, e uma atrapalha a outra.", "Aconteceu igual há cem anos, no mesmo dia.", "Alguém poderoso lucra se nada for resolvido.", "O pagamento é a isca.", "A solução exige desfazer uma boa ação antiga.", "Não há vilão, só um acidente e muito medo.", "Um deus menor fez uma aposta.", "O grupo já esteve aqui e não se lembra.")
}
