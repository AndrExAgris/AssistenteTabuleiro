package io.github.andrexagris.assistentetabuleiro.dados

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import kotlinx.serialization.Serializable

/**
 * Jogador da lista da partida, compartilhada entre as ferramentas.
 * [cor] é o índice de uma das 10 cores de jogador (CORES_JOGADOR em ui/kit/Kit.kt, famílias do Open Design).
 */
@Serializable
data class Jogador(val id: Long, val nome: String, val cor: Int)

@Serializable
data class ListaJogadores(val jogadores: List<Jogador> = emptyList(), val proximoId: Long = 1) {
    fun com(nome: String, cor: Int = proximaCor()): ListaJogadores =
        copy(jogadores = jogadores + Jogador(proximoId, nome.trim(), cor), proximoId = proximoId + 1)

    fun sem(id: Long) = copy(jogadores = jogadores.filterNot { it.id == id })
    fun trocar(j: Jogador) = copy(jogadores = jogadores.map { if (it.id == j.id) j else it })
    fun mover(de: Int, para: Int): ListaJogadores {
        if (de !in jogadores.indices || para !in jogadores.indices) return this
        val l = jogadores.toMutableList(); l.add(para, l.removeAt(de)); return copy(jogadores = l)
    }

    /** A primeira cor ainda não usada (ou a seguinte em ciclo). */
    fun proximaCor(): Int = (0 until TOTAL_CORES).firstOrNull { c -> jogadores.none { it.cor == c } } ?: (jogadores.size % TOTAL_CORES)

    companion object { const val TOTAL_CORES = 10 }
}

@Composable
fun rememberJogadores(): MutableState<ListaJogadores> = remember { Armazem.estado(Chaves.JOGADORES) { ListaJogadores() } }
