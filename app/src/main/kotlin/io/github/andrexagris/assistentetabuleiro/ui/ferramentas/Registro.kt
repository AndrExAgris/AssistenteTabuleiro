package io.github.andrexagris.assistentetabuleiro.ui.ferramentas

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.TelaSeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.TelaCatan
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.TelaDetetive
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.dados.TelaDados
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.dados.TelaWorldOfDarkness
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.TelaContadorVida
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaAmpulheta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaDedo
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaEquipes
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaTurnos
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaVotacao
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaXadrez
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.TelaContadoresLivres
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.TelaPlacarRodadas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.TelaPlacarTruco
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.TelaCartas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.TelaMoeda
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.TelaRoleta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.TelaSorteiosGenericos
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.TelaStop
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.utilitarios.TelaCalculadora
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.utilitarios.TelaNotas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.utilitarios.TelaQuadro
import io.github.andrexagris.assistentetabuleiro.ui.kit.AcaoJogadores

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
            "calc.7wonders" to TelaDeFerramenta(acoes = { AcaoJogadores() }) { TelaSeteWonders(it) },
            "jogo.catan" to TelaDeFerramenta { TelaCatan(it) },
            "jogo.detetive" to TelaDeFerramenta { TelaDetetive(it) },
            "placar.rodadas" to TelaDeFerramenta(acoes = { AcaoJogadores() }) { TelaPlacarRodadas(it) },
            "placar.truco" to TelaDeFerramenta { TelaPlacarTruco(it) },
            "placar.contadores" to TelaDeFerramenta(acoes = { AcaoJogadores() }) { TelaContadoresLivres(it) },
            "mesa.turnos" to TelaDeFerramenta(acoes = { AcaoJogadores() }) { TelaTurnos(it) },
            "mesa.ampulheta" to TelaDeFerramenta { TelaAmpulheta(it) },
            "mesa.xadrez" to TelaDeFerramenta { TelaXadrez() },
            "mesa.dedo" to TelaDeFerramenta { TelaDedo() },
            "mesa.equipes" to TelaDeFerramenta { TelaEquipes() },
            "mesa.votacao" to TelaDeFerramenta { TelaVotacao(it) },
            "dados.comuns" to TelaDeFerramenta { TelaDados(it) },
            "dados.wod" to TelaDeFerramenta { TelaWorldOfDarkness(it) },
            "sorteio.moeda" to TelaDeFerramenta { TelaMoeda(it) },
            "sorteio.cartas" to TelaDeFerramenta { TelaCartas(it) },
            "sorteio.generico" to TelaDeFerramenta { TelaSorteiosGenericos(it) },
            "roleta" to TelaDeFerramenta { TelaRoleta(it) },
            "sorteio.stop" to TelaDeFerramenta { TelaStop(it) },
            "util.notas" to TelaDeFerramenta { TelaNotas(it) },
            "util.quadro" to TelaDeFerramenta { TelaQuadro() },
            "util.calculadora" to TelaDeFerramenta { TelaCalculadora(it) },
        )
    }

    val ids: Set<String> get() = telas.keys

    fun tela(id: String): TelaDeFerramenta = telas[id] ?: TelaDeFerramenta { }
}
