package io.github.andrexagris.assistentetabuleiro.ui.telas

import androidx.compose.runtime.Composable
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.catalogo.Ferramenta
import io.github.andrexagris.assistentetabuleiro.catalogo.Grupo
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCartaoGrade
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtGrade2

/** Ferramentas de um grupo, em grade de 2 colunas. */
@Composable
fun TelaGrupo(grupo: Grupo, aoAbrir: (Ferramenta) -> Unit, aoVoltar: () -> Unit) {
    io.github.andrexagris.opendesign.OdTelaApp(grupo.nome, aoVoltar = aoVoltar) { padding ->
        AtColuna(padding) {
            val cor = corGrupo(grupo)
            AtGrade2(Catalogo.doGrupo(grupo)) { f, m -> AtCartaoGrade(f.icone, cor, f.nome, f.descricao, { aoAbrir(f) }, m) }
        }
    }
}
