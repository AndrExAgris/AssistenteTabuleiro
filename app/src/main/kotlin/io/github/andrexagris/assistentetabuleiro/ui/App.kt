package io.github.andrexagris.assistentetabuleiro.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.catalogo.Grupo
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.assistentetabuleiro.ui.kit.Navegacao
import io.github.andrexagris.assistentetabuleiro.ui.telas.TelaConfiguracoes
import io.github.andrexagris.assistentetabuleiro.ui.telas.TelaFerramenta
import io.github.andrexagris.assistentetabuleiro.ui.telas.TelaGrupo
import io.github.andrexagris.assistentetabuleiro.ui.telas.TelaInicio
import io.github.andrexagris.assistentetabuleiro.ui.telas.TelaJogadores
import io.github.andrexagris.assistentetabuleiro.ui.telas.TelaLicencas
import io.github.andrexagris.assistentetabuleiro.ui.telas.TelaTextoLicenca
import io.github.andrexagris.assistentetabuleiro.ui.telas.licencaPorArquivo
import io.github.andrexagris.opendesign.OdPreferencias

/** Caminho: Início → grupo → ferramenta. A engrenagem do Início abre as configurações. */
@Composable
fun App(prefs: OdPreferencias, aoMudarPrefs: (OdPreferencias) -> Unit, abrirFerramenta: String? = null) {
    val nav = rememberNavController()
    val navegacao = remember(nav) {
        Navegacao(
            abrir = { id -> nav.navigate("ferramenta/$id") { launchSingleTop = true } },
            voltar = { nav.popBackStack() },
            inicio = { nav.popBackStack("inicio", inclusive = false) },
        )
    }
    CompositionLocalProvider(LocalNavegacao provides navegacao) {
        NavHost(nav, startDestination = "inicio") {
            composable("inicio") {
                TelaInicio(
                    aoAbrirGrupo = { nav.navigate("grupo/${it.id}") },
                    aoAbrirConfiguracoes = { nav.navigate("configuracoes") },
                )
            }
            composable("grupo/{id}") { e ->
                val grupo = Grupo.deId(e.arguments?.getString("id")) ?: Grupo.Magic
                TelaGrupo(grupo, aoAbrir = { navegacao.abrir(it.id) }, aoVoltar = { nav.popBackStack() })
            }
            composable("ferramenta/{id}") { e ->
                val f = Catalogo.ferramenta(e.arguments?.getString("id"))
                if (f != null) TelaFerramenta(f) else LaunchedEffect(Unit) { nav.popBackStack() }
            }
            composable("configuracoes") {
                TelaConfiguracoes(
                    prefs, aoMudarPrefs,
                    aoAbrirJogadores = { nav.navigate("jogadores") },
                    aoAbrirLicencas = { nav.navigate("licencas") },
                    aoVoltar = { nav.popBackStack() },
                )
            }
            composable("jogadores") { TelaJogadores(aoVoltar = { nav.popBackStack() }) }
            composable("licencas") {
                TelaLicencas(aoAbrir = { nav.navigate("licenca/${Uri.encode(it.arquivo)}") }, aoVoltar = { nav.popBackStack() })
            }
            composable("licenca/{arquivo}") { e ->
                TelaTextoLicenca(licencaPorArquivo(e.arguments?.getString("arquivo")), aoVoltar = { nav.popBackStack() })
            }
        }
    }
    if (abrirFerramenta != null) LaunchedEffect(Unit) { abrirDireto(nav, abrirFerramenta) }
}

/** Abre uma ferramenta direto (adb: --es ferramenta <id>), para testar telas uma a uma. */
private fun abrirDireto(nav: NavHostController, id: String) {
    if (Catalogo.ferramenta(id) != null) nav.navigate("ferramenta/$id")
}
