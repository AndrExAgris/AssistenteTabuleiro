package io.github.andrexagris.assistentetabuleiro.logica.rpg

import kotlinx.serialization.Serializable

@Serializable
data class Combatente(
    val id: Long, val nome: String, val valor: Int,
    /** Vida atual e a do começo; null = não contar. */
    val vida: Int? = null, val vidaMaxima: Int? = null,
    val condicoes: List<String> = emptyList(),
) {
    val caido get() = vida != null && vida <= 0
}

/** O combate num instante, para o Desfazer. */
@Serializable
data class InstanteCombate(val combatentes: List<Combatente>, val vez: Long?, val rodada: Int)

/**
 * Ordem de iniciativa: a lista já está na ordem de agir (maior valor primeiro; empate fica na ordem de chegada, e dá para
 * mover à mão). [rodada] 0 = ainda não começou. Toda mudança guarda o instante anterior.
 */
@Serializable
data class Iniciativa(
    val combatentes: List<Combatente> = emptyList(),
    val vez: Long? = null,
    val rodada: Int = 0,
    val proximoId: Long = 1,
    val anteriores: List<InstanteCombate> = emptyList(),
) {
    val emCurso get() = rodada > 0
    private fun guardar() = copy(anteriores = (anteriores + InstanteCombate(combatentes, vez, rodada)).takeLast(LIMITE))
    private fun trocar(id: Long, f: (Combatente) -> Combatente): Iniciativa {
        val nova = combatentes.map { if (it.id == id) f(it) else it }
        return if (nova == combatentes) this else guardar().copy(combatentes = nova)
    }

    private fun lugar(l: List<Combatente>, valor: Int) = l.indexOfFirst { it.valor < valor }.let { if (it < 0) l.size else it }

    /** Entra no lugar do valor. Nome repetido ganha número ("Lobo 2"). */
    fun com(nome: String, valor: Int, vida: Int? = null): Iniciativa {
        val limpo = nome.trim()
        if (limpo.isEmpty()) return this
        val livre = if (combatentes.none { it.nome == limpo }) limpo else generateSequence(2) { it + 1 }.map { "$limpo $it" }.first { n -> combatentes.none { it.nome == n } }
        val novo = Combatente(proximoId, livre, valor, vida, vida)
        val l = combatentes.toMutableList().apply { add(lugar(combatentes, valor), novo) }
        return guardar().copy(combatentes = l, proximoId = proximoId + 1)
    }

    /** Muda nome, valor e vida. Com valor novo, o combatente vai para o lugar dele. */
    fun editar(c: Combatente): Iniciativa {
        val velho = combatentes.firstOrNull { it.id == c.id } ?: return this
        if (velho == c) return this
        if (velho.valor == c.valor) return trocar(c.id) { c }
        val resto = combatentes.filter { it.id != c.id }
        return guardar().copy(combatentes = resto.toMutableList().apply { add(lugar(resto, c.valor), c) })
    }

    /** Quem sai na própria vez passa a vez para o seguinte. */
    fun sem(id: Long): Iniciativa {
        val i = combatentes.indexOfFirst { it.id == id }
        if (i < 0) return this
        val resto = combatentes.filter { it.id != id }
        if (resto.isEmpty()) return guardar().copy(combatentes = resto, vez = null, rodada = 0)
        val passou = vez == id && i == combatentes.lastIndex
        return guardar().copy(combatentes = resto, vez = if (vez == id) resto[if (passou) 0 else i].id else vez, rodada = if (passou && emCurso) rodada + 1 else rodada)
    }

    fun mover(id: Long, passo: Int): Iniciativa {
        val i = combatentes.indexOfFirst { it.id == id }
        val j = i + passo
        if (i < 0 || j !in combatentes.indices) return this
        return guardar().copy(combatentes = combatentes.toMutableList().apply { add(j, removeAt(i)) })
    }

    fun mudarVida(id: Long, delta: Int) = trocar(id) { it.copy(vida = maxOf(0, (it.vida ?: 0) + delta)) }

    fun alternarCondicao(id: Long, condicao: String): Iniciativa {
        val c = condicao.trim()
        return if (c.isEmpty()) this else trocar(id) { it.copy(condicoes = if (c in it.condicoes) it.condicoes - c else it.condicoes + c) }
    }

    /** Começa o combate ou passa a vez; depois do último, começa outra rodada. */
    fun proximo(): Iniciativa {
        if (combatentes.isEmpty()) return this
        if (!emCurso) return guardar().copy(vez = combatentes.first().id, rodada = 1)
        val i = combatentes.indexOfFirst { it.id == vez }
        return if (i == combatentes.lastIndex) guardar().copy(vez = combatentes.first().id, rodada = rodada + 1) else guardar().copy(vez = combatentes[i + 1].id)
    }

    /** Volta para antes da primeira rodada, com os mesmos combatentes, vida cheia e sem condições. */
    fun recomecar() = guardar().copy(combatentes = combatentes.map { it.copy(vida = it.vidaMaxima, condicoes = emptyList()) }, vez = null, rodada = 0)
    fun esvaziar() = if (combatentes.isEmpty()) this else guardar().copy(combatentes = emptyList(), vez = null, rodada = 0)

    fun desfazer(): Iniciativa {
        val a = anteriores.lastOrNull() ?: return this
        return copy(combatentes = a.combatentes, vez = a.vez, rodada = a.rodada, anteriores = anteriores.dropLast(1))
    }

    companion object {
        private const val LIMITE = 60
        val CONDICOES = listOf("Caído", "Envenenado", "Atordoado", "Cego", "Com medo", "Agarrado", "Invisível", "Concentrado", "Protegido", "Sangrando", "Dormindo", "Lento")
    }
}
