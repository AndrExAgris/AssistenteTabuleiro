package io.github.andrexagris.assistentetabuleiro.ui.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdLinhaConfig
import io.github.andrexagris.opendesign.OdLinhaValor
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema

/** Um componente de terceiros e o arquivo de licença dele em assets/licencas/. */
data class Licenca(val nome: String, val detalhe: String, val arquivo: String)

val licencaDoApp = Licenca("Assistente de Tabuleiro", "GNU GPL 3.0. Você pode usar, estudar, modificar e redistribuir.", "GPL-3.0.txt")

val licencasDeTerceiros = listOf(
    Licenca("Open Design", "Design system do app (github.com/AndrExAgris/OpenDesign). GNU GPL 3.0", "GPL-3.0.txt"),
    Licenca("Inter", "Fonte da interface. SIL Open Font License 1.1", "Inter-OFL.txt"),
    Licenca("Source Serif 4", "Fonte editorial. SIL Open Font License 1.1", "SourceSerif4-OFL.txt"),
    Licenca("JetBrains Mono", "Fonte dos números. SIL Open Font License 1.1", "JetBrainsMono-OFL.txt"),
    Licenca("Tabler Icons 3.50.0", "Ícones. Licença MIT", "TablerIcons-MIT.txt"),
    Licenca("Android Jetpack e Kotlin", "Compose, Navigation, DataStore, kotlinx.serialization e Kotlin. Apache 2.0", "Apache-2.0.txt"),
    Licenca("Cartas, moedas e outras artes", "Tarô de 1909 e moedas de 1916 e de R$ 1 (domínio público), moeda de 1889 (CC BY-SA 4.0), baralho espanhol (CC BY-SA 3.0) e baralho padrão (CC0)", "Artes.txt"),
    Licenca("mtg-vectors", "Símbolos de mana, guildas e clãs do contador de vida. Mozilla Public License 2.0", "MPL-2.0.txt"),
)

fun licencaPorArquivo(arquivo: String?): Licenca =
    (listOf(licencaDoApp) + licencasDeTerceiros).firstOrNull { it.arquivo == arquivo } ?: licencaDoApp

@Composable
fun TelaLicencas(aoAbrir: (Licenca) -> Unit, aoVoltar: () -> Unit) {
    OdTelaApp("Créditos e licenças", aoVoltar = aoVoltar) { padding ->
        AtColuna(padding) {
            OdGrupoConfig("Créditos") {
                OdLinhaConfig("Idealização e design", descricao = "André")
                OdLinhaConfig("Programação", descricao = "Claude (Claude Code), a partir das instruções do André")
            }
            OdGrupoConfig("Este app") { OdLinhaValor(licencaDoApp.nome, null, { aoAbrir(licencaDoApp) }, licencaDoApp.detalhe) }
            OdGrupoConfig("Terceiros") { licencasDeTerceiros.forEach { l -> OdLinhaValor(l.nome, null, { aoAbrir(l) }, l.detalhe) } }
            AtAjuda("O visual vem do Open Design, o design system do autor, copiado para o módulo opendesign do código-fonte.")
        }
    }
}

@Composable
fun TelaTextoLicenca(licenca: Licenca, aoVoltar: () -> Unit) {
    val contexto = LocalContext.current
    val texto = remember(licenca.arquivo) {
        runCatching { contexto.assets.open("licencas/${licenca.arquivo}").bufferedReader().use { it.readText() } }
            .getOrElse { "Não foi possível abrir o texto. Ele também está no código-fonte, em app/src/main/assets/licencas/${licenca.arquivo}." }
    }
    OdTelaApp(licenca.nome, aoVoltar = aoVoltar) { padding ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).background(OdTema.cores.superficieCodigo)) {
            Text(texto, style = OdTema.tipografia.codigo, color = OdTema.cores.texto, modifier = Modifier.padding(OdEspacos.e4))
        }
    }
}
