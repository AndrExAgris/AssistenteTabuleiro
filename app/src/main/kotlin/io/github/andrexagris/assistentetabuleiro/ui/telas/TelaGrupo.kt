package io.github.andrexagris.assistentetabuleiro.ui.telas

import androidx.compose.runtime.Composable
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.catalogo.Ferramenta
import io.github.andrexagris.assistentetabuleiro.catalogo.Grupo
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdLinhaValor
import io.github.andrexagris.opendesign.OdTelaApp

/** Ferramentas de um grupo. */
@Composable
fun TelaGrupo(grupo: Grupo, aoAbrir: (Ferramenta) -> Unit, aoVoltar: () -> Unit) {
    OdTelaApp(grupo.nome, aoVoltar = aoVoltar) { padding ->
        AtColuna(padding) {
            OdGrupoConfig(null) {
                Catalogo.doGrupo(grupo).forEach { f -> OdLinhaValor(f.nome, null, { aoAbrir(f) }, f.descricao, f.icone) }
            }
        }
    }
}
