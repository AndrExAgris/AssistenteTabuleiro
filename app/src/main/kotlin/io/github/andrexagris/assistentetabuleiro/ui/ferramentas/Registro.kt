package io.github.andrexagris.assistentetabuleiro.ui.ferramentas

import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.AcaoDesfazerTruco
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.AcaoModoMesa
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
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaTurnos
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaVotacao
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.TelaXadrez
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.TelaContadoresLivres
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.TelaPlacarRodadas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.TelaPlacarTruco
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TipoMapa
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.TelaIdeias
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.TelaIniciativa
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.TelaMapa
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.TelaNomes
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.TelaCartas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.TelaMoeda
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
            "placar.rodadas" to TelaDeFerramenta(acoes = { AcaoModoMesa("placar.rodadas"); AcaoJogadores() }) { TelaPlacarRodadas(it) },
            "placar.truco" to TelaDeFerramenta(acoes = { AcaoDesfazerTruco(); AcaoModoMesa("placar.truco") }) { TelaPlacarTruco(it) },
            "placar.contadores" to TelaDeFerramenta(acoes = { AcaoModoMesa("placar.contadores"); AcaoJogadores() }) { TelaContadoresLivres(it) },
            "mesa.turnos" to TelaDeFerramenta(acoes = { AcaoJogadores() }) { TelaTurnos(it) },
            "mesa.ampulheta" to TelaDeFerramenta { TelaAmpulheta(it) },
            "mesa.xadrez" to TelaDeFerramenta { TelaXadrez() },
            "mesa.dedo" to TelaDeFerramenta { TelaDedo() },
            "mesa.votacao" to TelaDeFerramenta(acoes = { AcaoJogadores() }) { TelaVotacao(it) },
            "dados.comuns" to TelaDeFerramenta { TelaDados(it) },
            "dados.wod" to TelaDeFerramenta { TelaWorldOfDarkness(it) },
            "sorteio.moeda" to TelaDeFerramenta { TelaMoeda(it) },
            "sorteio.cartas" to TelaDeFerramenta { TelaCartas(it) },
            "sorteio.generico" to TelaDeFerramenta { TelaSorteiosGenericos(it) },
            "sorteio.stop" to TelaDeFerramenta { TelaStop(it) },
            "rpg.iniciativa" to TelaDeFerramenta { TelaIniciativa(it) },
            "rpg.nomes" to TelaDeFerramenta { TelaNomes(it) },
            "rpg.masmorra" to TelaDeFerramenta { TelaMapa(TipoMapa.Masmorra, it) },
            "rpg.caverna" to TelaDeFerramenta { TelaMapa(TipoMapa.Caverna, it) },
            "rpg.vila" to TelaDeFerramenta { TelaMapa(TipoMapa.Vila, it) },
            "rpg.cidade" to TelaDeFerramenta { TelaMapa(TipoMapa.Cidade, it) },
            "rpg.ideias" to TelaDeFerramenta { TelaIdeias(it) },
            "util.notas" to TelaDeFerramenta { TelaNotas(it) },
            "util.quadro" to TelaDeFerramenta { TelaQuadro() },
            "util.calculadora" to TelaDeFerramenta { TelaCalculadora(it) },
        )
    }

    val ids: Set<String> get() = telas.keys

    fun tela(id: String): TelaDeFerramenta = telas[id] ?: TelaDeFerramenta { }
}
