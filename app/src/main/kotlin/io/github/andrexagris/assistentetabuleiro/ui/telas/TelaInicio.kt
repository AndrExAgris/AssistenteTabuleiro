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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import io.github.andrexagris.assistentetabuleiro.catalogo.Ferramenta
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.Recentes
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCartaoGrade
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtGrade2
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtQuadroIcone
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.ClipEntry
import android.content.ClipData
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import io.github.andrexagris.assistentetabuleiro.dados.RegistroErros
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.opendesign.odClicavel
import io.github.andrexagris.opendesign.OdCor
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdTipoBotao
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

/**
 * Tela inicial: as ferramentas usadas por último e os grupos em grade de 2 colunas (como no Minijogos). A engrenagem
 * no canto superior direito abre as configurações.
 */
@Composable
fun TelaInicio(aoAbrirGrupo: (Grupo) -> Unit, aoAbrirConfiguracoes: () -> Unit) {
    val nav = LocalNavegacao.current
    val recentes by remember { Armazem.estado(Recentes.CHAVE) { Recentes() } }
    OdTelaApp(
        "Assistente de Tabuleiro",
        acoes = { OdBotaoIcone(OdIcones.Configuracoes, "Configurações", aoAbrirConfiguracoes, navega = true) },
    ) { padding ->
        AtColuna(padding) {
            AvisoErro()
            val usadas = recentes.ids.mapNotNull { Catalogo.ferramenta(it) }
            if (usadas.isNotEmpty()) {
                Text("Usadas por último", style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto2)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
                    usadas.forEach { f -> Recente(f, Modifier.weight(1f)) { nav.abrir(f.id) } }
                    repeat(Recentes.MAXIMO - usadas.size) { Box(Modifier.weight(1f)) }
                }
            }
            AtGrade2(Grupo.entries) { g, m ->
                val texto = if (g.abreDireto) g.descricao else Catalogo.doGrupo(g).joinToString(", ") { it.nome }
                AtCartaoGrade(g.icone, corGrupo(g), g.nome, texto, { aoAbrirGrupo(g) }, m)
            }
        }
    }
}

@Composable
private fun Recente(f: Ferramenta, modifier: Modifier, aoClicar: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(OdRaios.painel)).odClicavel(aoClicar, navega = true, rotulo = f.nome, linha = false).padding(vertical = OdEspacos.e2, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AtQuadroIcone(f.icone, corGrupo(f.grupo), 56.dp)
        Text(f.nome, style = OdTema.tipografia.uiPequeno, color = OdTema.cores.texto, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Cor de cada grupo, das famílias do tema (o ícone e o quadro usam essa cor). */
@Composable
fun corGrupo(g: Grupo): Color {
    val t = OdTema.cores
    return when (g) {
        Grupo.Magic -> t.familias[OdCor.Laranja.ordinal].cor
        Grupo.Calculadoras -> t.familias[OdCor.Cobre.ordinal].cor
        Grupo.Placares -> t.familias[OdCor.AzulAbissal.ordinal].cor
        Grupo.Mesa -> t.familias[OdCor.VerdePetroleo.ordinal].cor
        Grupo.Sorteios -> t.familias[OdCor.Violeta.ordinal].cor
        Grupo.Dados -> t.familias[OdCor.Vinho.ordinal].cor
        Grupo.Utilitarios -> t.familias[OdCor.Grafite.ordinal].cor
    }
}

/** Se o app fechou por um erro da última vez, oferece copiar o relatório (para mandar ao desenvolvimento). */
@Composable
private fun AvisoErro() {
    val contexto = LocalContext.current
    var texto by remember { mutableStateOf(RegistroErros.ultimo(contexto)) }
    val relatorio = texto ?: return
    val area = LocalClipboard.current
    val escopo = rememberCoroutineScope()
    AtPainel(titulo = "O app fechou por um erro") {
        AtAjuda("Da última vez o app fechou sozinho. Copie o relatório e mande para quem cuida do app; ele diz onde foi o erro (só o erro, sem dados pessoais).")
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Copiar relatório", { escopo.launch { area.setClipEntry(ClipEntry(ClipData.newPlainText("Relatório de erro", relatorio))) } }, tipo = OdTipoBotao.Primario, icone = AtIcones.Copy)
            OdBotao("Dispensar", { RegistroErros.apagar(contexto); texto = null }, tipo = OdTipoBotao.Terciario)
        }
    }
}
