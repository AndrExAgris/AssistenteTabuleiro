package io.github.andrexagris.assistentetabuleiro.ui.ferramentas

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.TelaContadorVida

/** A tela de uma ferramenta: o conteúdo e, opcionalmente, ícones de ação para a barra superior. */
class TelaDeFerramenta(
    val acoes: @Composable RowScope.() -> Unit = {},
    val conteudo: @Composable (PaddingValues) -> Unit,
)

/** id do catálogo → tela. */
object Registro {
    private val telas: Map<String, TelaDeFerramenta> by lazy {
        mapOf(
            "magic.vida" to TelaDeFerramenta { TelaContadorVida() },
        )
    }

    val ids: Set<String> get() = telas.keys

    fun tela(id: String): TelaDeFerramenta = telas[id] ?: TelaDeFerramenta { }
}
