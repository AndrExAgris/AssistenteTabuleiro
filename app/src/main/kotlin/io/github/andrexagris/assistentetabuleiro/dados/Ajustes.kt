package io.github.andrexagris.assistentetabuleiro.dados

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import kotlinx.serialization.Serializable

/** Opções do app (as de aparência ficam no Open Design). */
@Serializable
data class Ajustes(
    /** Decks de duas ou mais cores: faixas chapadas (false) ou degradê (true). */
    val degradeNoDeck: Boolean = false,
)

@Composable
fun rememberAjustes(): MutableState<Ajustes> = remember { Armazem.estado(Chaves.AJUSTES) { Ajustes() } }
