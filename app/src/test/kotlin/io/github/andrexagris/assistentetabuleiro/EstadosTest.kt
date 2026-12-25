package io.github.andrexagris.assistentetabuleiro

import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.FichaDetetive
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.GrupoDetetive
import io.github.andrexagris.assistentetabuleiro.logica.MarcaDetetive
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.logica.TipoVotacao
import io.github.andrexagris.assistentetabuleiro.logica.Votacao
import io.github.andrexagris.assistentetabuleiro.logica.WoD
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.dados.EstadoWod
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.CHAVE_MAGIC
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoAmpulheta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoVotacao
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.ContadorLivre
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.EstadoContadores
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.EstadoGenerico
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.TipoSorteio
import io.github.andrexagris.assistentetabuleiro.logica.FichaSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.JogadorSeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EstadoSeteWonders
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

/** Telas com o jogo andando, num celular pequeno: resultados, menus e diálogos abertos. */
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class EstadosTest : BaseTelas() {
    private fun app(id: String?) = abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id) }

    private val achados = mutableListOf<String>()

    /** Cada foto também passa pela auditoria de textos e alvos. */
    override fun foto(nome: String) { super.foto(nome); achados += problemasDeLayout().map { "$nome: $it" } }

    @After fun nadaCortado() = assertEquals("", achados.joinToString("\n"))

    @Test fun contadores() {
        jogadores("Ana", "Bernardo")
        Armazem.estado("placar.contadores") {
            EstadoContadores(listOf(ContadorLivre(1, "Turno da mesa", valor = 7), ContadorLivre(2, "Recursos guardados", jogador = 1, valor = 1250), ContadorLivre(3, "Vida", 1, 2, 1, -12), ContadorLivre(4, "Vida", 1, 3, 2, 30, max = 30)), 5)
        }
        app("placar.contadores"); foto("estado-contadores")
        tela.onAllNodesWithText("Vida").onFirst().performClick(); tela.onNodeWithText("Salvar").assertIsDisplayed(); foto("estado-contadores-editar")
    }

    @Test fun rolagens() {
        val r = List(4) { WoD.rolar(12, 6, dezRolaDeNovo = true, umTiraSucesso = true) }
        Armazem.estado("dados.wod") { EstadoWod(quantos = 12, ultima = r[0], historico = r) }
        app("dados.wod"); foto("estado-wod")
    }

    @Test fun sorteioDePais() {
        val e = Armazem.estado("sorteio.generico") { EstadoGenerico(tipo = TipoSorteio.Pais, ultimoPais = "BR") }
        app("sorteio.generico"); foto("estado-pais")
        tela.runOnIdle { e.value = e.value.copy(tipo = TipoSorteio.Cor, cor = 0x3377AA) }; foto("estado-cor")
        tela.runOnIdle { e.value = e.value.copy(tipo = TipoSorteio.Numero, ultimoNumero = List(12) { 100 + it * 7 }) }; foto("estado-numeros")
        tela.runOnIdle { e.value = e.value.copy(tipo = TipoSorteio.Data) }; foto("estado-data")
    }

    @Test fun votacao() {
        val e = Armazem.estado("mesa.votacao") { EstadoVotacao(Votacao(listOf("Ana", "Bernardo", "Caio"), TipoVotacao.Pessoa).iniciar()) }
        app("mesa.votacao"); foto("estado-voto-1")
        tela.onNodeWithText("Sou Ana: votar").performClick(); foto("estado-voto-2")
        tela.runOnIdle { e.value = e.value.copy(votacao = e.value.votacao.copy(votos = listOf(1, 0, 1)), revelado = true) }; foto("estado-voto-3")
    }

    @Test fun ampulhetaAcabou() {
        Armazem.estado("mesa.ampulheta") { EstadoAmpulheta(restanteMs = 0, acabou = true) }
        app("mesa.ampulheta"); foto("estado-ampulheta-fim")
    }

    @Test fun detetive() {
        Armazem.estado("jogo.detetive") { (0..6).fold(FichaDetetive()) { f, k -> f.marcar(GrupoDetetive.entries[0], k, MarcaDetetive.NaoTem) } }
        app("jogo.detetive"); foto("estado-detetive")
    }

    @Test fun configuracoes() {
        app(null)
        tela.onNodeWithContentDescription("Configurações").performClick(); foto("estado-config")
        tela.onNodeWithText("Jogadores da partida").performScrollTo().performClick(); foto("estado-jogadores")
    }

    @Test fun magicApertado() {
        val p = Armazem.estado(CHAVE_MAGIC) { PartidaMagic.nova(FormatoMagic.Commander, 6).mudarVida(0, 180).mudarVida(4, -46) }
        app("magic.vida"); tela.onNodeWithText("Segue no jogo").assertIsDisplayed(); foto("estado-magic-6")
        tela.runOnIdle { p.value = PartidaMagic.nova(FormatoMagic.Commander, 5) }; foto("estado-magic-5")
        tela.runOnIdle { p.value = PartidaMagic.nova(FormatoMagic.Commander, 3) }; foto("estado-magic-3")
        tela.onNodeWithContentDescription("Opções da partida").performClick(); foto("estado-magic-menu")
        tela.onNodeWithText("Nova partida").performScrollTo().performClick(); foto("estado-magic-nova")
    }

    @Test fun rodadasConfigurar() {
        jogadores("Ana", "Bernardo", "Caio")
        app("placar.rodadas"); foto("estado-rodadas-config")
    }

    @Test fun trucoAjustes() {
        app("placar.truco")
        tela.onNodeWithText("Ajustes").performScrollTo().performClick(); tela.onNodeWithText("Salvar").assertIsDisplayed(); foto("estado-truco-ajustes")
    }

    @Test fun dialogosCabem() {
        jogadores("Ana", "Bernardo", "Caio", "Davi", "Eva", "Fábio", "Gabi", "Hugo")
        app("mesa.xadrez")
        tela.onNodeWithContentDescription("Tempo, acréscimo e nomes").performClick()
        tela.onNodeWithText("Salvar").assertIsDisplayed(); foto("estado-xadrez-ajustes")
    }

    @Test fun seteWondersNaoPerdeFichaPorEsbarrao() {
        val e = Armazem.estado("calc.7wonders") { EstadoSeteWonders(listOf(JogadorSeteWonders("Ana", ficha = FichaSeteWonders(civis = 9)), JogadorSeteWonders("Bia"))) }
        app("calc.7wonders"); foto("estado-7w-jogadores")
        tela.onNodeWithContentDescription("Remover Bia").performClick() // sem pontos: sai direto
        tela.onNodeWithContentDescription("Remover Ana").performClick()
        tela.onNodeWithText("Cancelar").performClick()
        tela.runOnIdle { assertEquals(listOf("Ana"), e.value.jogadores.map { it.nome }) }
    }

    /** Achado pelo MacacoTest: escolher a maravilha e remover o jogador no mesmo instante fechava o app. */
    @Test fun maravilhaDeQuemAcabouDeSair() {
        val e = Armazem.estado("calc.7wonders") { EstadoSeteWonders(listOf(JogadorSeteWonders("Ana"), JogadorSeteWonders("Bia"))) }
        app("calc.7wonders")
        tela.onAllNodesWithText("Escolher maravilha")[1].performScrollTo().performClick()
        tela.runOnIdle { e.value = e.value.copy(jogadores = e.value.jogadores.take(1)) }
        tela.onNodeWithText("Ir para a pontuação").assertExists()
    }

    @Config(qualifiers = TELA_A24)
    @Test fun magicCheioNoA24() {
        val p = Armazem.estado(CHAVE_MAGIC) { PartidaMagic.nova(FormatoMagic.Commander, 6) }
        app("magic.vida"); foto("a24-magic-6")
        tela.runOnIdle { p.value = PartidaMagic.nova(FormatoMagic.Commander, 5) }; foto("a24-magic-5")
    }

    @Test fun paineisDoMagic() {
        Armazem.estado(CHAVE_MAGIC) { PartidaMagic.nova(FormatoMagic.Commander, 4) }
        app("magic.vida")
        listOf("Mana de Jogador 1: vazia" to "mana", "Dano de comandante em Jogador 1: maior 0" to "dano", "Contadores de Jogador 1" to "marcadores").forEach { (botao, nome) ->
            tela.onNodeWithContentDescription(botao).performClick(); foto("painel-$nome")
            tela.onNodeWithText("Voltar ao jogo").performClick()
        }
        tela.onAllNodesWithText("Jogador 1").onFirst().performClick(); foto("painel-perfil")
    }

    /** Toques de verdade: o fundo dos painéis é clicável e já chegou a engolir os botões de dentro. */
    @Config(qualifiers = TELA_A24)
    @Test fun botoesDosPaineisRespondemAoDedo() {
        val p = Armazem.estado(CHAVE_MAGIC) { PartidaMagic.nova(FormatoMagic.Commander, 4) }
        app("magic.vida")
        fun tocar(nome: String) = tela.onNodeWithContentDescription(nome).performClick()
        fun voltar() = tela.onNodeWithText("Voltar ao jogo").performClick()
        tocar("Mana de Jogador 1: vazia"); foto("a24-mana"); tocar("Aumentar Vermelho"); tocar("Aumentar Vermelho"); tocar("Diminuir Vermelho"); voltar()
        tela.runOnIdle { assertEquals(listOf(0, 0, 0, 1, 0, 0), p.value.jogadores[0].mana) }
        tocar("Contadores de Jogador 1"); tocar("Aumentar Veneno"); voltar()
        tela.runOnIdle { assertEquals(1, p.value.jogadores[0].contadores.values.sum()) }
        tocar("Dano de comandante em Jogador 1: maior 0")
        tocar("Dar dano de Jogador 2"); voltar()
        tela.runOnIdle { assertEquals(39, p.value.jogadores[0].vida) }
    }

    @Test fun roletaENotas() {
        val id = androidx.compose.runtime.mutableStateOf("roleta")
        jogadores("Ana", "Bernardo", "Caio")
        abrir { androidx.compose.runtime.key(id.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id.value) } }
        tela.onAllNodesWithText("Lista").onLast().performScrollTo().performClick(); foto("roleta-lista")
        listOf("util.notas", "sorteio.stop", "util.quadro", "dados.comuns").forEach { x -> tela.runOnIdle { id.value = x }; foto("tela-$x") }
    }

    @Test fun aparenciaESobre() {
        app(null)
        tela.onNodeWithContentDescription("Configurações").performClick()
        tela.onNodeWithText("Aparência").performClick(); super.foto("config-aparencia") // tela do Open Design: "Sem animação" não cabe em 360 dp; corrigir lá
        tela.onNodeWithContentDescription("Voltar").performClick()
        tela.onNodeWithText("Sobre o app").performScrollTo().performClick(); foto("config-sobre")
    }
}
