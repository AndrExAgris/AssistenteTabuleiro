package io.github.andrexagris.assistentetabuleiro.ui.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.catalogo.Grupo
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema

/** Tela inicial: os seis grupos. A engrenagem no canto superior direito abre as configurações. */
@Composable
fun TelaInicio(aoAbrirGrupo: (Grupo) -> Unit, aoAbrirConfiguracoes: () -> Unit) {
    OdTelaApp(
        "Assistente de Tabuleiro",
        acoes = { OdBotaoIcone(OdIcones.Configuracoes, "Configurações", aoAbrirConfiguracoes) },
    ) { padding ->
        AtColuna(padding) {
            Grupo.entries.forEach { g -> CartaoGrupo(g) { aoAbrirGrupo(g) } }
        }
    }
}

@Composable
private fun CartaoGrupo(g: Grupo, aoClicar: () -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.painel)
    // Grupo de uma ferramenta só (abre direto): a descrição diz mais que o nome repetido.
    val nomes = if (g.abreDireto) g.descricao else Catalogo.doGrupo(g).joinToString(", ") { it.nome }
    Row(
        Modifier.fillMaxWidth().sizeIn(minHeight = 72.dp)
            .background(c.superficie, forma).border(OdMedidas.bordaFina, c.borda, forma)
            .clickable(role = Role.Button, onClick = aoClicar)
            .padding(horizontal = OdEspacos.e4, vertical = OdEspacos.e3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OdEspacos.e4),
    ) {
        Box(Modifier.size(44.dp).background(c.secundaria.fundo, RoundedCornerShape(OdRaios.controle)), contentAlignment = Alignment.Center) {
            Icon(g.icone, null, Modifier.size(24.dp), tint = c.secundaria.texto)
        }
        Column(Modifier.weight(1f)) {
            Text(g.nome, style = OdTema.tipografia.uiSubtitulo, color = c.texto)
            Text(nomes, style = OdTema.tipografia.uiPequeno, color = c.texto2)
        }
        Icon(OdIcones.Seta, null, Modifier.size(20.dp), tint = c.texto2)
    }
}
