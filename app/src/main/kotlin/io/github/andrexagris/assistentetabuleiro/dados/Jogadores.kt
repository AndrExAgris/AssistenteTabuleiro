package io.github.andrexagris.assistentetabuleiro.dados

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import kotlinx.serialization.Serializable

/**
 * Jogador da lista da partida, compartilhada entre as ferramentas.
 * [cor] é o índice de uma das 10 cores de jogador (CORES_JOGADOR em ui/kit/Kit.kt, famílias do Open Design).
 * [foto]: nome do arquivo na pasta de fotos do app ([FotosJogadores]), ou null.
 */
@Serializable
data class Jogador(val id: Long, val nome: String, val cor: Int, val foto: String? = null)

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

    /** Troca a lista pelos jogadores do [grupo]. Os ids são os de quando ele foi salvo: os contadores de cada um voltam junto. */
    fun comGrupo(grupo: GrupoJogadores) =
        ListaJogadores(grupo.jogadores, maxOf(proximoId, (grupo.jogadores.maxOfOrNull { it.id } ?: 0) + 1))

    /** A primeira cor ainda não usada (ou a seguinte em ciclo). */
    fun proximaCor(): Int = (0 until TOTAL_CORES).firstOrNull { c -> jogadores.none { it.cor == c } } ?: (jogadores.size % TOTAL_CORES)

    companion object { const val TOTAL_CORES = 10 }
}

/** Uma turma salva: os jogadores como estavam na lista (nome, cor, foto e ordem). */
@Serializable
data class GrupoJogadores(val nome: String, val jogadores: List<Jogador>)

@Serializable
data class GruposJogadores(val grupos: List<GrupoJogadores> = emptyList()) {
    fun comNome(nome: String) = grupos.firstOrNull { it.nome.equals(nome.trim(), ignoreCase = true) }

    /** Salva a lista com este nome; se o grupo já existe, troca os jogadores dele. */
    fun salvar(nome: String, jogadores: List<Jogador>): GruposJogadores {
        val limpo = nome.trim()
        if (limpo.isEmpty() || jogadores.isEmpty()) return this
        val novo = GrupoJogadores(comNome(limpo)?.nome ?: limpo, jogadores)
        return if (comNome(limpo) == null) copy(grupos = grupos + novo) else copy(grupos = grupos.map { if (it.nome == novo.nome) novo else it })
    }

    /** A lista está guardada em algum grupo, do jeito que está? (Trocar de grupo não perde nada.) */
    fun guarda(jogadores: List<Jogador>) = jogadores.isEmpty() || grupos.any { it.jogadores == jogadores }
}

@Composable
fun rememberGrupos(): MutableState<GruposJogadores> = remember { Armazem.estado(Chaves.GRUPOS) { GruposJogadores() } }

@Composable
fun rememberJogadores(): MutableState<ListaJogadores> = remember { Armazem.estado(Chaves.JOGADORES) { ListaJogadores() } }
