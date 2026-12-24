package io.github.andrexagris.assistentetabuleiro.ui

import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdMovimento
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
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
            // Sem launchSingleTop: todas as ferramentas são o mesmo destino ("ferramenta/{id}"), e ele trocaria a
            // ferramenta de cima em vez de empilhar (o Voltar da calculadora aberta pelo contador de vida saía dele).
            abrir = { id -> if (nav.currentBackStackEntry?.arguments?.getString("id") != id) nav.navigate("ferramenta/$id") },
            voltar = { nav.popBackStack() },
            inicio = { nav.popBackStack("inicio", inclusive = false) },
        )
    }
    CompositionLocalProvider(LocalNavegacao provides navegacao) {
        // O padrão do Navigation é um fade de 700 ms, que deixa cada toque pesado. Aqui vale o tempo do Open Design (e
        // nada, com as animações desligadas).
        val duracao = OdTema.duracao(OdMovimento.duracao)
        NavHost(
            nav, startDestination = "inicio",
            enterTransition = { fadeIn(tween(duracao)) }, exitTransition = { fadeOut(tween(duracao)) },
        ) {
            composable("inicio") {
                TelaInicio(
                    aoAbrirGrupo = { g ->
                        val unica = Catalogo.doGrupo(g).singleOrNull()
                        if (g.abreDireto && unica != null) navegacao.abrir(unica.id) else nav.navigate("grupo/${g.id}")
                    },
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
