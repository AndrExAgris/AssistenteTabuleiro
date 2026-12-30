package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Cores de mana. A ordem é a canônica (WUBRG) seguida do incolor. */
enum class CorMagic(val letra: Char, val nome: String) {
    W('W', "Branco"), U('U', "Azul"), B('B', "Preto"), R('R', "Vermelho"), G('G', "Verde"), C('C', "Incolor");

    companion object {
        val coloridas = listOf(W, U, B, R, G)
        fun deLetra(ch: Char) = entries.firstOrNull { it.letra == ch }
    }
}

/** Formato da partida: vida inicial e se mostra dano e taxa de comandante. */
enum class FormatoMagic(val nome: String, val vidaInicial: Int, val comandante: Boolean) {
    Sessenta("60 cartas", 20, false),
    Commander("100 cartas (Commander)", 40, true),
}

/**
 * Identidade de cor de um deck: o nome da combinação e as cores na ordem em que aparecem (faixas ou degradê).
 * Incolor só vale sozinho: marcar uma cor tira o incolor, e marcar o incolor tira as cores.
 */
data class Combinacao(val nome: String, val ordem: List<CorMagic>)

object CoresDeck {
    private fun s(letras: String) = letras.map { CorMagic.deLetra(it)!! }

    // Nome e ordem das faixas de cada combinação (a ordem tradicional de cada nome).
    private val tabela: Map<Set<CorMagic>, Combinacao> = buildMap {
        fun add(nome: String, letras: String) { val l = s(letras); put(l.toSet(), Combinacao(nome, l)) }
        add("Mono branco", "W"); add("Mono azul", "U"); add("Mono preto", "B"); add("Mono vermelho", "R"); add("Mono verde", "G")
        add("Azorius", "WU"); add("Dimir", "UB"); add("Rakdos", "BR"); add("Gruul", "RG"); add("Selesnya", "GW")
        add("Orzhov", "WB"); add("Izzet", "UR"); add("Golgari", "BG"); add("Boros", "RW"); add("Simic", "GU")
        add("Bant", "GWU"); add("Esper", "WUB"); add("Grixis", "UBR"); add("Jund", "BRG"); add("Naya", "RGW")
        add("Abzan", "WBG"); add("Jeskai", "URW"); add("Sultai", "BGU"); add("Mardu", "RWB"); add("Temur", "GUR")
        add("Sem o branco", "UBRG"); add("Sem o azul", "BRGW"); add("Sem o preto", "RGWU"); add("Sem o vermelho", "GWUB"); add("Sem o verde", "WUBR")
        add("Cinco cores", "WUBRG")
        add("Incolor/Eldrazi", "C")
    }

    /** Reconhece a combinação. Sem nenhuma cor marcada, trata como incolor. */
    fun combinacao(cores: Set<CorMagic>): Combinacao {
        val limpas = normalizar(cores)
        return tabela[limpas] ?: tabela.getValue(setOf(CorMagic.C))
    }

    /** Incolor sozinho; se houver cor, o incolor sai. */
    fun normalizar(cores: Set<CorMagic>): Set<CorMagic> {
        val coloridas = cores - CorMagic.C
        return if (coloridas.isEmpty()) setOf(CorMagic.C) else coloridas
    }

    /** Marca ou desmarca uma cor seguindo a regra do incolor. */
    fun alternar(cores: Set<CorMagic>, cor: CorMagic): Set<CorMagic> = when {
        cor == CorMagic.C -> setOf(CorMagic.C)
        cor in cores -> (cores - cor).ifEmpty { setOf(CorMagic.C) }
        else -> cores - CorMagic.C + cor
    }
}

/**
 * Como o bloco do jogador é pintado, na ordem em que aparece para escolher (a imagem sempre por último). O Liso é a
 * antiga "Chapada" (o nome salvo continua o mesmo); quem estava no neon ou na texturizada volta ao padrão.
 */
@Serializable
enum class AparenciaMagic(val nome: String) {
    @SerialName("Chapada") Liso("Liso"),
    Marmorizada("Tinta marmorizada"),
    Atmosferica("Atmosférico"),
    Fluida("Fluido"),
    Vitral("Vitral"),
    Imagem("Imagem"),
}

/**
 * Marcadores numéricos de cada jogador. Só os que têm valor aparecem no bloco, embaixo da vida. Monarca e iniciativa não
 * são daqui: são um só na mesa ([PartidaMagic.monarca]). A ascensão saiu na v0.12.0; [Ascensao] fica só para ler partidas salvas antes (uma
 * chave desconhecida no mapa estragaria a leitura da partida inteira) e nunca aparece.
 */
enum class ContadorMagic(val nome: String, val removido: Boolean = false) {
    Ascensao("Ascensão", removido = true),
    Energia("Energia"),
    Veneno("Veneno"),
    Experiencia("Experiência"),
    Anel("O Anel"),
    Storm("Storm"),
    ;

    companion object {
        /** Os marcadores que existem hoje, na ordem em que aparecem. */
        val ativos = entries.filterNot { it.removido }
    }
}

/** Dano de comandante recebido de um oponente. Com partner, são dois contadores separados. */
@Serializable
data class DanoComandante(val a: Int = 0, val b: Int = 0, val partner: Boolean = false) {
    val total get() = a + (if (partner) b else 0)
    val maior get() = if (partner) maxOf(a, b) else a
}

@Serializable
data class JogadorMagic(
    val nome: String,
    val cores: Set<CorMagic> = setOf(CorMagic.C),
    val vida: Int,
    /** Quantas vezes o comandante foi lançado. A taxa é 2 por lançamento anterior. */
    val lancamentos: Int = 0,
    /** Dano de comandante recebido, por índice de quem é o comandante (pode ser o próprio, se o roubaram). */
    val dano: Map<Int, DanoComandante> = emptyMap(),
    /** Marcadores numéricos (energia, veneno, experiência, o Anel, storm). */
    val contadores: Map<ContadorMagic, Int> = emptyMap(),
    val aparencia: AparenciaMagic = AparenciaMagic.Fluida,
    /** Mana flutuando no pool deste jogador, na ordem W, U, B, R, G, C. */
    val mana: List<Int> = List(6) { 0 },
    /** Arquivo (na pasta do app) da imagem de fundo escolhida pelo jogador, para a aparência Imagem. */
    val imagem: String? = null,
    /** Texto e símbolos do bloco em preto (o padrão é branco). O jogador escolhe no perfil. */
    val textoPreto: Boolean = false,
    /**
     * Símbolo atrás da vida (id do índice de símbolos), independente das cores e do estilo. null = automático (o
     * símbolo de mana da cor no Liso de uma cor); "nenhum" = sem símbolo.
     */
    val simbolo: String? = null,
) {
    val taxa get() = 2 * lancamentos
    fun contador(c: ContadorMagic) = contadores[c] ?: 0
}

/** Valor de [JogadorMagic.simbolo] para "sem símbolo" (null é o automático). */
const val SEM_SIMBOLO = "nenhum"

/**
 * O símbolo que aparece atrás da vida (id do índice de símbolos): o escolhido; sem escolha (automático), o símbolo de
 * mana da cor no Liso de uma cor (também o incolor) e nenhum nos outros casos.
 */
fun simboloEfetivo(j: JogadorMagic): String? = when (val s = j.simbolo) {
    SEM_SIMBOLO -> null
    null -> CoresDeck.combinacao(j.cores).ordem.singleOrNull()?.takeIf { j.aparencia == AparenciaMagic.Liso }?.letra?.lowercase()
    else -> s
}

/** Por que um jogador está derrotado (ou null). */
enum class MotivoDerrota(val texto: String) {
    Vida("Vida chegou a 0"),
    Veneno("10 marcadores de veneno"),
    Comandante("21 de dano de um mesmo comandante"),
}

/** O que a mesa usa além da vida, escolhido na Nova partida. Os extras começam desligados; os marcadores, todos à vista. */
@Serializable
data class ExtrasMagic(
    val tempoTurno: Boolean = false,
    val tempoPartida: Boolean = false,
    val monarca: Boolean = false,
    val iniciativa: Boolean = false,
    val marcadores: Set<ContadorMagic> = ContadorMagic.ativos.toSet(),
) {
    val relogio get() = tempoTurno || tempoPartida
}

@Serializable
data class PartidaMagic(
    val formato: FormatoMagic = FormatoMagic.Commander,
    val jogadores: List<JogadorMagic> = List(4) { JogadorMagic("Jogador ${it + 1}", vida = 40) },
    /** Jogadores marcados como derrotados que alguém escolheu manter no jogo (desfazer a derrota). */
    val derrotaIgnorada: Set<Int> = emptySet(),
    val extras: ExtrasMagic = ExtrasMagic(),
    /** Quem é o monarca e quem tem a iniciativa: um só na mesa, ou ninguém. */
    val monarca: Int? = null,
    val iniciativa: Int? = null,
    /** Vida de começo escolhida na Nova partida; null = a do formato. */
    val vidaInicial: Int? = null,
) {
    val n get() = jogadores.size

    fun motivoDerrota(i: Int): MotivoDerrota? {
        val j = jogadores[i]
        return when {
            j.vida <= 0 -> MotivoDerrota.Vida
            j.contador(ContadorMagic.Veneno) >= 10 -> MotivoDerrota.Veneno
            formato.comandante && j.dano.values.any { it.maior >= 21 } -> MotivoDerrota.Comandante
            else -> null
        }
    }

    fun derrotado(i: Int) = motivoDerrota(i) != null && i !in derrotaIgnorada

    /** Quem ainda está no jogo, para os sorteios no meio da partida; com menos de dois, a partida acabou e valem todos. */
    fun noJogo(): List<Int> = jogadores.indices.filterNot { derrotado(it) }.takeIf { it.size >= 2 } ?: jogadores.indices.toList()

    private fun trocar(i: Int, f: (JogadorMagic) -> JogadorMagic): PartidaMagic {
        val antes = motivoDerrota(i)
        val nova = copy(jogadores = jogadores.mapIndexed { k, j -> if (k == i) f(j) else j })
        // Se o motivo da derrota sumiu (curou a vida, tirou veneno), a marca de "ignorar" também sai.
        return if (nova.motivoDerrota(i) == null || nova.motivoDerrota(i) != antes) nova.copy(derrotaIgnorada = derrotaIgnorada - i) else nova
    }

    fun mudarVida(i: Int, delta: Int) = trocar(i) { it.copy(vida = it.vida + delta) }

    /** O mesmo efeito em vários jogadores ("cada oponente perde 2"), num passo só do Desfazer. */
    fun mudarVidas(quem: Collection<Int>, delta: Int) = quem.fold(this) { p, i -> p.mudarVida(i, delta) }

    fun mudarLancamentos(i: Int, delta: Int) = trocar(i) { it.copy(lancamentos = maxOf(0, it.lancamentos + delta)) }

    /**
     * Dano de comandante do oponente [de] no jogador [para]. [segundo] escolhe o contador do partner.
     * O dano desconta da vida automaticamente (e devolve a vida quando se tira dano).
     */
    fun mudarDano(para: Int, de: Int, delta: Int, segundo: Boolean = false): PartidaMagic {
        val atual = jogadores[para].dano[de] ?: DanoComandante()
        val novo = if (segundo) atual.copy(b = maxOf(0, atual.b + delta)) else atual.copy(a = maxOf(0, atual.a + delta))
        val efetivo = (if (segundo) novo.b - atual.b else novo.a - atual.a)
        if (efetivo == 0) return this
        return trocar(para) { it.copy(vida = it.vida - efetivo, dano = it.dano + (de to novo)) }
    }

    fun alternarPartner(para: Int, de: Int): PartidaMagic {
        val atual = jogadores[para].dano[de] ?: DanoComandante()
        // Desligar o partner apaga o segundo contador e devolve à vida o dano que ele tinha descontado.
        return if (atual.partner) trocar(para) { it.copy(vida = it.vida + atual.b, dano = it.dano + (de to atual.copy(partner = false, b = 0))) }
        else trocar(para) { it.copy(dano = it.dano + (de to atual.copy(partner = true))) }
    }

    /** Muda um marcador (nunca fica negativo). */
    fun mudarContador(i: Int, c: ContadorMagic, delta: Int): PartidaMagic = if (c.removido) this else trocar(i) { j ->
        val v = (j.contador(c) + delta).coerceAtLeast(0)
        j.copy(contadores = if (v == 0) j.contadores - c else j.contadores + (c to v))
    }

    fun valorContador(i: Int, c: ContadorMagic): Int = if (c.removido) 0 else jogadores[i].contador(c)

    /** Passa o monarca para o jogador [i] (sai de quem tinha); se já era dele, fica sem ninguém. */
    fun passarMonarca(i: Int) = copy(monarca = i.takeIf { it != monarca })
    fun passarIniciativa(i: Int) = copy(iniciativa = i.takeIf { it != iniciativa })
    fun ehMonarca(i: Int) = extras.monarca && monarca == i
    fun temIniciativa(i: Int) = extras.iniciativa && iniciativa == i

    /** Os marcadores com valor do jogador, na ordem da lista (é o que aparece no bloco). */
    fun contadoresVisiveis(i: Int): List<Pair<ContadorMagic, Int>> =
        marcadoresEmUso.map { it to valorContador(i, it) }.filter { it.second > 0 }

    /** Os marcadores que esta mesa escolheu usar. */
    val marcadoresEmUso get() = ContadorMagic.ativos.filter { it in extras.marcadores }

    /** O jogador [i] como estava em [anterior]; os outros ficam como estão (podem ter jogado depois). */
    fun restaurarJogador(i: Int, anterior: PartidaMagic) = copy(
        jogadores = jogadores.mapIndexed { k, j -> if (k == i) anterior.jogadores[i] else j },
        derrotaIgnorada = if (i in anterior.derrotaIgnorada) derrotaIgnorada + i else derrotaIgnorada - i,
    )

    fun ignorarDerrota(i: Int) = copy(derrotaIgnorada = derrotaIgnorada + i)

    /** Mana do pool do jogador [i]; [cor] é o índice em W, U, B, R, G, C. Não fica negativa. */
    fun mudarMana(i: Int, cor: Int, delta: Int) = copy(
        jogadores = jogadores.mapIndexed { k, j ->
            if (k != i) j else j.copy(mana = List(6) { c -> (j.mana.getOrElse(c) { 0 } + if (c == cor) delta else 0).coerceAtLeast(0) })
        },
    )

    fun esvaziarMana(i: Int) = copy(jogadores = jogadores.mapIndexed { k, j -> if (k == i) j.copy(mana = List(6) { 0 }) else j })

    fun perfil(i: Int, nome: String, cores: Set<CorMagic>) = copy(
        jogadores = jogadores.mapIndexed { k, j -> if (k == i) j.copy(nome = nome, cores = CoresDeck.normalizar(cores)) else j },
    )

    fun mudarAparencia(i: Int, a: AparenciaMagic) = copy(
        jogadores = jogadores.mapIndexed { k, j -> if (k == i) j.copy(aparencia = a) else j },
    )

    fun mudarTexto(i: Int, preto: Boolean) = copy(
        jogadores = jogadores.mapIndexed { k, j -> if (k == i) j.copy(textoPreto = preto) else j },
    )

    fun mudarSimbolo(i: Int, simbolo: String?) = copy(
        jogadores = jogadores.mapIndexed { k, j -> if (k == i) j.copy(simbolo = simbolo) else j },
    )

    fun mudarImagem(i: Int, arquivo: String?) = copy(
        jogadores = jogadores.mapIndexed { k, j -> if (k == i) j.copy(imagem = arquivo, aparencia = if (arquivo != null) AparenciaMagic.Imagem else j.aparencia) else j },
    )

    /** Mesmos jogadores (nome, cores, aparência, cor do texto e símbolo), formato e extras, tudo zerado. */
    fun reiniciada() = nova(formato, n, this, vidaInicial = vidaInicial)

    companion object {
        const val MIN_JOGADORES = 2
        const val MAX_JOGADORES = 6

        /**
         * Partida nova. Reaproveita nome, cores e aparência de quem estava sentado em cada lugar, se houver, e os extras.
         * Com [nomes] (a lista de jogadores), cada nome conhecido leva o próprio perfil para o lugar novo.
         */
        fun nova(formato: FormatoMagic, n: Int, anterior: PartidaMagic? = null, extras: ExtrasMagic = anterior?.extras ?: ExtrasMagic(), nomes: List<String> = emptyList(), vidaInicial: Int? = null): PartidaMagic {
            val q = n.coerceIn(MIN_JOGADORES, MAX_JOGADORES)
            return PartidaMagic(
                formato = formato,
                jogadores = List(q) { i ->
                    val nome = nomes.getOrNull(i)
                    val doLugar = anterior?.jogadores?.getOrNull(i)
                    // Quem é novo na mesa herda a aparência do lugar só se o dono dela não está sentado em outro.
                    val velho = if (nome == null) doLugar else anterior?.jogadores?.firstOrNull { it.nome == nome } ?: doLugar?.takeIf { it.nome !in nomes }
                    JogadorMagic(
                        nome ?: velho?.nome?.takeIf { it !in nomes } ?: "Jogador ${i + 1}", velho?.cores ?: setOf(CorMagic.C), vida = vidaInicial ?: formato.vidaInicial,
                        aparencia = velho?.aparencia ?: AparenciaMagic.Fluida,
                        imagem = velho?.imagem,
                        textoPreto = velho?.textoPreto ?: false,
                        simbolo = velho?.simbolo,
                    )
                },
                extras = extras,
                vidaInicial = vidaInicial,
            )
        }
    }
}

/** O que mudou de [antes] para [depois], em poucas palavras, para o Desfazer dizer o que vai voltar. */
fun descreverMudanca(antes: PartidaMagic, depois: PartidaMagic): String {
    if (antes.n != depois.n || antes.formato != depois.formato) return "Voltar à partida anterior"
    val mudaram = antes.jogadores.indices.filter { antes.jogadores[it] != depois.jogadores[it] }
    fun dono(i: Int?) = i?.let { depois.jogadores.getOrNull(it)?.nome } ?: "ninguém"
    if (mudaram.isEmpty()) return when {
        antes.extras != depois.extras -> "Voltar à partida anterior"
        antes.monarca != depois.monarca -> "Monarca: ${dono(antes.monarca)} → ${dono(depois.monarca)}"
        antes.iniciativa != depois.iniciativa -> "Iniciativa: ${dono(antes.iniciativa)} → ${dono(depois.iniciativa)}"
        else -> "Derrota ignorada"
    }
    if (mudaram.size > 1) {
        val passos = mudaram.map { depois.jogadores[it].vida - antes.jogadores[it].vida }.distinct()
        val soVida = mudaram.all { antes.jogadores[it].copy(vida = depois.jogadores[it].vida) == depois.jogadores[it] }
        return if (soVida && passos.size == 1) "Vida de ${mudaram.size} jogadores: ${if (passos[0] > 0) "+" else "−"}${kotlin.math.abs(passos[0])}" else "Voltar à partida anterior"
    }
    val a = antes.jogadores[mudaram[0]]
    val d = depois.jogadores[mudaram[0]]
    fun passo(de: Int, para: Int) = "$de → $para".replace('-', '−')
    val marcador = ContadorMagic.ativos.firstOrNull { a.contador(it) != d.contador(it) }
    return when {
        a.dano != d.dano -> "${d.nome}: dano de comandante"
        a.vida != d.vida -> "${d.nome}: vida ${passo(a.vida, d.vida)}"
        a.lancamentos != d.lancamentos -> "${d.nome}: taxa ${passo(a.taxa, d.taxa)}"
        marcador != null -> "${d.nome}: ${marcador.nome.lowercase()} ${passo(a.contador(marcador), d.contador(marcador))}"
        a.mana != d.mana -> "${d.nome}: mana"
        else -> "${d.nome}: perfil"
    }
}
