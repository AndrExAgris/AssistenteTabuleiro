package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Um termo da expressão: [qtd] dados de [faces] faces (faces 0 = número fixo [qtd]) com [sinal] +1 ou −1. */
@Serializable
data class TermoDados(val qtd: Int, val faces: Int, val sinal: Int = 1)

/** Descartar os menores ou os maiores da rolagem (ex.: 4d6 tirando o menor). */
enum class Descarte(val nome: String) { Nenhum("Nenhum"), Menor("Tirar o menor"), Maior("Tirar o maior") }

@Serializable
data class DadoRolado(val faces: Int, val valor: Int, val sinal: Int = 1, val descartado: Boolean = false)

@Serializable
data class ResultadoDados(val expressao: String, val dados: List<DadoRolado>, val fixo: Int) {
    val total: Int get() = dados.filter { !it.descartado }.sumOf { it.valor * it.sinal } + fixo
}

/**
 * Notação de dados: termos com + ou −, cada um "NdF" (N opcional; "d%" é d100) ou um número fixo.
 * Exemplos: "3d6+2d4", "d20+5", "2d10-1d4". Até 100 dados por termo e de 2 a 1000 faces.
 */
object ExpressaoDados {
    class ErroExpressao(msg: String) : Exception(msg)

    private val termo = Regex("""^(\d*)[dD](\d+|%)$""")

    fun ler(texto: String): List<TermoDados> {
        val limpo = texto.replace(" ", "").replace('−', '-')
        if (limpo.isEmpty()) throw ErroExpressao("Escreva uma expressão, como 3d6+2.")
        val partes = Regex("""[+-]?[^+-]+""").findAll(limpo).map { it.value }.toList()
        if (partes.joinToString("") != limpo) throw ErroExpressao("Expressão incompleta.")
        return partes.map { p ->
            val sinal = if (p.startsWith("-")) -1 else 1
            val corpo = p.trimStart('+', '-')
            val m = termo.matchEntire(corpo)
            when {
                m != null -> {
                    val q = m.groupValues[1].ifEmpty { "1" }.toIntOrNull() ?: 0 // grande demais para um Int cai no aviso abaixo
                    val f = if (m.groupValues[2] == "%") 100 else m.groupValues[2].toIntOrNull() ?: 0
                    if (q !in 1..MAX_DADOS) throw ErroExpressao("Use de 1 a 100 dados por termo.")
                    if (f !in 2..1000) throw ErroExpressao("Um dado precisa ter de 2 a 1000 faces.")
                    TermoDados(q, f, sinal)
                }
                corpo.isNotEmpty() && corpo.all { it.isDigit() } && corpo.length <= 6 -> TermoDados(corpo.toInt(), 0, sinal)
                else -> throw ErroExpressao("Não entendi \"$corpo\". Use algo como 3d6, d20 ou 2.")
            }
        }
    }

    private const val MAX_DADOS = 100

    /** Escreve os termos de volta em notação, juntando dados iguais ("2d6+d4+3"). */
    fun escrever(termos: List<TermoDados>): String {
        val juntos = linkedMapOf<Pair<Int, Int>, Int>()
        for (t in termos) juntos[t.faces to t.sinal] = (juntos[t.faces to t.sinal] ?: 0) + t.qtd
        val sb = StringBuilder()
        juntos.entries.sortedWith(compareBy({ it.key.first == 0 }, { -it.key.second })).forEach { (k, q) ->
            if (q == 0) return@forEach
            val (f, s) = k
            sb.append(if (s < 0) "-" else if (sb.isNotEmpty()) "+" else "")
            sb.append(if (f == 0) "$q" else if (q == 1) "d$f" else "${q}d$f")
        }
        return sb.toString()
    }

    /** Acrescenta um dado de [faces] à expressão (tocar no d6 três vezes = 3d6). Expressão inválida recomeça. */
    fun adicionar(texto: String, faces: Int): String {
        val termos = runCatching { ler(texto) }.getOrDefault(emptyList())
        // No limite, mais um toque não muda nada (passar dele deixaria a expressão inválida, e o toque seguinte a apagaria).
        if (termos.filter { it.faces == faces && it.sinal > 0 }.sumOf { it.qtd } >= MAX_DADOS) return texto
        return escrever(termos + TermoDados(1, faces))
    }

    /** Soma [quanto] ao número fixo da expressão (tocar no +1 três vezes = 2d6+3); chegando a 0, ele some. */
    fun somarFixo(texto: String, quanto: Int): String {
        // Texto que não dá para ler fica como está, para a pessoa corrigir.
        val termos = if (texto.isBlank()) emptyList() else runCatching { ler(texto) }.getOrNull() ?: return texto
        val fixo = termos.filter { it.faces == 0 }.sumOf { it.qtd * it.sinal } + quanto
        val dados = termos.filter { it.faces > 0 }
        return escrever(if (fixo == 0) dados else dados + TermoDados(kotlin.math.abs(fixo), 0, if (fixo < 0) -1 else 1))
    }

    /**
     * Rola a expressão. [descarte] tira os [quantos] menores ou maiores entre os dados somados (os que têm sinal +).
     */
    fun rolar(texto: String, descarte: Descarte = Descarte.Nenhum, quantos: Int = 1, aleatorio: Random = Random.Default): ResultadoDados {
        val termos = ler(texto)
        val dados = termos.filter { it.faces > 0 }.flatMap { t -> List(t.qtd) { DadoRolado(t.faces, aleatorio.nextInt(1, t.faces + 1), t.sinal) } }
        val fixo = termos.filter { it.faces == 0 }.sumOf { it.qtd * it.sinal }
        return ResultadoDados(escrever(termos), descartar(dados, descarte, quantos), fixo)
    }

    fun descartar(dados: List<DadoRolado>, descarte: Descarte, quantos: Int): List<DadoRolado> {
        if (descarte == Descarte.Nenhum || quantos <= 0) return dados
        val positivos = dados.indices.filter { dados[it].sinal > 0 }
        if (positivos.size <= 1) return dados
        val n = minOf(quantos, positivos.size - 1) // sempre sobra pelo menos um dado
        val ordem = if (descarte == Descarte.Menor) positivos.sortedBy { dados[it].valor } else positivos.sortedByDescending { dados[it].valor }
        val fora = ordem.take(n).toSet()
        return dados.mapIndexed { i, d -> if (i in fora) d.copy(descartado = true) else d }
    }
}

/** Resultado de uma parada do World of Darkness. */
/** Tipo de rolagem: cada um traz o seu padrão para o 10 e para o 1. */
enum class RolagemWod(val nome: String, val dezRolaDeNovo: Boolean, val umTiraSucesso: Boolean) {
    Acao("Ação", dezRolaDeNovo = true, umTiraSucesso = true),
    Dano("Dano ou absorção", dezRolaDeNovo = false, umTiraSucesso = false),
}

enum class TipoWod(val nome: String) {
    SucessoCritico("Sucesso crítico"), Sucesso("Sucesso"), Falha("Falha"), FalhaCritica("Falha crítica"),
}

@Serializable
data class ResultadoWod(
    val dados: List<Int>,
    /** Quantos dados vieram de 10 rolados de novo (ficam no fim da lista). */
    val extras: Int,
    val alvo: Int,
    val sucessos: Int,
    val uns: Int,
    /** Cada 1 tira um sucesso (e pode haver falha crítica). Desligado em dano e absorção. */
    val umTiraSucesso: Boolean = true,
) {
    /** Se o 10 rolou de novo nesta rolagem: com o 10 rolando de novo, todo 10 gera um dado extra. */
    val dezRolouDeNovo: Boolean get() = extras > 0 || 10 !in dados
    val liquido: Int get() = if (umTiraSucesso) maxOf(0, sucessos - uns) else sucessos
    val tipo: TipoWod
        get() = when {
            umTiraSucesso && sucessos == 0 && uns > 0 -> TipoWod.FalhaCritica
            liquido == 0 -> TipoWod.Falha
            liquido >= WoD.SUCESSOS_CRITICO -> TipoWod.SucessoCritico
            else -> TipoWod.Sucesso
        }
}

/**
 * Dados do World of Darkness: rola N d10; cada dado com valor igual ou maior que o alvo é um sucesso (padrão: 8, 9
 * ou 10). Cada 1 tirado remove um sucesso; cada 10 é rolado de novo (e o novo dado conta normalmente, inclusive se
 * for outro 10). Falha crítica: nenhum sucesso e pelo menos um 1. Sucesso crítico: 5 ou mais sucessos líquidos.
 *
 * Dano e absorção: o livro diz que essas rolagens não têm falha crítica; se os 1 tiram sucessos nelas é discutido, e
 * o costume mais comum é que não tiram. Por isso, em dano e absorção, o padrão é o 1 não tirar sucesso (e sem falha
 * crítica) e o 10 não rolar de novo; as duas opções podem ser trocadas.
 */
object WoD {
    const val ALVO_PADRAO = 8
    const val SUCESSOS_CRITICO = 5
    private const val LIMITE_EXTRAS = 100

    fun avaliar(dados: List<Int>, alvo: Int, extras: Int = 0, umTiraSucesso: Boolean = true) =
        ResultadoWod(dados, extras, alvo, dados.count { it >= alvo }, dados.count { it == 1 }, umTiraSucesso)

    /** [dezRolaDeNovo] desligado: sem o "crítico" do 10 (rolagens de dano, por exemplo); cada 10 é um sucesso só. */
    fun rolar(
        quantos: Int, alvo: Int = ALVO_PADRAO, aleatorio: Random = Random.Default, dezRolaDeNovo: Boolean = true, umTiraSucesso: Boolean = true,
    ): ResultadoWod {
        val dados = MutableList(maxOf(0, quantos)) { aleatorio.nextInt(1, 11) }
        var pendentes = if (dezRolaDeNovo) dados.count { it == 10 } else 0
        var extras = 0
        while (pendentes > 0 && extras < LIMITE_EXTRAS) {
            val v = aleatorio.nextInt(1, 11)
            dados += v; extras++; pendentes--
            if (v == 10) pendentes++
        }
        return avaliar(dados, alvo.coerceIn(2, 10), extras, umTiraSucesso)
    }
}
