package io.github.andrexagris.assistentetabuleiro.dados

import kotlinx.serialization.Serializable

/** As ferramentas abertas por último (a mais recente primeiro), para o atalho da tela inicial. */
@Serializable
data class Recentes(val ids: List<String> = emptyList()) {
    fun com(id: String) = Recentes((listOf(id) + ids.filter { it != id }).take(MAXIMO))

    companion object {
        const val MAXIMO = 4
        const val CHAVE = "recentes"
    }
}
