package io.github.andrexagris.assistentetabuleiro.ui.telas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import io.github.andrexagris.assistentetabuleiro.BuildConfig
import io.github.andrexagris.assistentetabuleiro.dados.rememberAjustes
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.EditorJogadores
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdLinhaInterruptor
import io.github.andrexagris.opendesign.OdLinhaValor
import io.github.andrexagris.opendesign.OdPreferencias
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTelaConfiguracoes
import io.github.andrexagris.opendesign.rememberOdToasts

/** Configurações: Aparência primeiro (do Open Design), depois as opções do app e, no fim, Sobre. */
@Composable
fun TelaConfiguracoes(
    prefs: OdPreferencias,
    aoMudarPrefs: (OdPreferencias) -> Unit,
    aoAbrirJogadores: () -> Unit,
    aoAbrirLicencas: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val toasts = rememberOdToasts()
    var ajustes by rememberAjustes()
    val jogadores by rememberJogadores()
    OdTelaConfiguracoes(
        prefs, aoMudarPrefs, versao = BuildConfig.VERSION_NAME, toasts = toasts,
        aoVoltar = aoVoltar, aoAbrirLicencas = aoAbrirLicencas,
    ) {
        OdGrupoConfig("Partida") {
            val n = jogadores.jogadores.size
            OdLinhaValor(
                "Jogadores da partida", if (n == 0) "Nenhum" else if (n == 1) "1 jogador" else "$n jogadores",
                aoAbrirJogadores, "Nome e cor, usados pelas ferramentas", AtIcones.Users,
            )
        }
        OdGrupoConfig("Contador de vida") {
            OdLinhaInterruptor(
                "Degradê nos decks de várias cores", ajustes.degradeNoDeck, { ajustes = ajustes.copy(degradeNoDeck = it) },
                "Desligado, cada cor do deck vira uma faixa chapada", AtIcones.Palette,
            )
        }
    }
}

/** Lista de jogadores da partida, compartilhada entre as ferramentas. */
@Composable
fun TelaJogadores(aoVoltar: () -> Unit) {
    var lista by rememberJogadores()
    OdTelaApp("Jogadores da partida", aoVoltar = aoVoltar) { padding ->
        AtColuna(padding) {
            EditorJogadores(lista, { lista = it })
        }
    }
}
