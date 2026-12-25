package io.github.andrexagris.assistentetabuleiro

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.Chaves
import io.github.andrexagris.assistentetabuleiro.dados.GruposJogadores
import io.github.andrexagris.assistentetabuleiro.dados.ListaJogadores
import io.github.andrexagris.assistentetabuleiro.logica.ApostaTruco
import io.github.andrexagris.assistentetabuleiro.logica.ContadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.ExtrasMagic
import io.github.andrexagris.assistentetabuleiro.logica.ExpansaoSW
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.JogadorSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.logica.PlacarRodadas
import io.github.andrexagris.assistentetabuleiro.logica.PlacarTruco
import io.github.andrexagris.assistentetabuleiro.logica.RelogioMagic
import io.github.andrexagris.assistentetabuleiro.logica.VersaoCatan
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EstadoCatan
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EstadoSeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EtapaSeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.CHAVE_MAGIC
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.CHAVE_RELOGIO_MAGIC
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.ContadorLivre
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.EstadoContadores
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.EstadoRodadas
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.contadoresDaMetade
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.GiroRoleta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.ItemRoleta
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.JanelaRoleta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** As telas novas da v0.17.0, no meio do uso. */
class NovidadesTelaTest : BaseTelas() {
    private fun app(id: String) = abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id) }
    override fun foto(nome: String) {
        super.foto(nome)
        assertEquals(nome, "", problemasDeLayout().joinToString("\n"))
    }

    private val nomes = listOf("Ana", "Bernardo", "Caio", "Davi", "Eva", "Fábio", "Gabriela", "Heitor", "Iris", "João", "Karina", "Leandro")

    @Test fun roletaComVariosTamanhos() {
        val n = mutableStateOf(2); val g = mutableStateOf<GiroRoleta?>(null)
        abrir {
            key(n.value, g.value) {
                val itens = if (n.value <= 12) nomes.take(n.value).mapIndexed { i, x -> ItemRoleta(x, i, jogador = true) } else List(n.value) { ItemRoleta("${it + 1}", it) }
                JanelaRoleta(itens, g.value, som = false, balancar = true, aoSortear = {}, aoFechar = {}, aoComecar = {})
            }
        }
        listOf(2, 4, 8, 12, 20).forEach { k ->
            tela.runOnIdle { n.value = k; g.value = null }; foto("roleta-$k")
            val alvo = k / 3
            tela.runOnIdle { g.value = GiroRoleta(alvo * 360f / k, alvo) }; foto("roleta-$k-resultado")
        }
    }

    @Config(qualifiers = "w832dp-h384dp-land-xhdpi")
    @Test fun roletaDeitada() {
        abrir { JanelaRoleta(nomes.take(6).mapIndexed { i, x -> ItemRoleta(x, i, jogador = true) }, GiroRoleta(60f, 1), som = false, balancar = true, aoSortear = {}, aoFechar = {}) }
        foto("roleta-deitada")
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun roletaPequenaComLetraGrande() {
        abrir { CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { JanelaRoleta(nomes.take(8).mapIndexed { i, x -> ItemRoleta(x, i, jogador = true) }, GiroRoleta(45f, 1), som = false, balancar = true, aoSortear = {}, aoFechar = {}, aoComecar = {}) } }
        foto("roleta-pequena")
    }

    @Test fun roletaPeloTurnoDefineQuemComeca() {
        jogadores("Ana", "Bia", "Caio")
        app("mesa.turnos")
        tela.onNodeWithText("Começar com a lista").performClick()
        tela.onNodeWithText("Opções").performClick(); tela.onNodeWithText("Sortear quem começa").performClick()
        tela.onNodeWithText("Começa jogando").assertIsNotEnabled()
        tela.onNodeWithText("Sortear").performClick()
        tela.mainClock.advanceTimeBy(6_000); tela.waitForIdle()
        foto("roleta-turno")
        tela.onNodeWithText("Começa jogando").performClick()
        val turnos = Armazem.estado("mesa.turnos") { io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoTurnos() }.value.turnos
        tela.onNodeWithText("${listOf("Ana", "Bia", "Caio")[turnos.vez]} começa.").assertIsDisplayed()
    }

    @Test fun catanComPortos() {
        val e = Armazem.estado("jogo.catan") { EstadoCatan() }
        app("jogo.catan"); tela.waitUntil(10_000) { e.value.tabuleiro != null }
        tela.onNodeWithContentDescription("Portos").performScrollTo().performClick(); foto("catan-portos")
        tela.runOnIdle { e.value = e.value.copy(versao = VersaoCatan.CincoSeis) }
        tela.onAllNodesWithText("Gerar", substring = true).onFirst().performClick()
        tela.waitUntil(10_000) { e.value.tabuleiro?.versao == VersaoCatan.CincoSeis }
        tela.runOnIdle { assertEquals(11, e.value.tabuleiro!!.portos.size) }
        foto("catan-portos-56")
    }

    @Test fun seteWondersComExpansoes() {
        val e = Armazem.estado("calc.7wonders") { EstadoSeteWonders(jogadores = listOf("Ana", "Bernardo", "Caio").map { JogadorSeteWonders(it) }) }
        app("calc.7wonders")
        ExpansaoSW.entries.forEach { tela.onNodeWithText(it.nome).performScrollTo().performClick() }
        foto("7w-expansoes")
        tela.runOnIdle { assertEquals(ExpansaoSW.entries.toSet(), e.value.expansoes); e.value = e.value.copy(etapa = EtapaSeteWonders.Tabela, pagina = 1) }
        foto("7w-moedas")
        (7..11).forEach { p -> tela.runOnIdle { e.value = e.value.copy(etapa = EtapaSeteWonders.Jogadores) }; tela.waitForIdle(); tela.runOnIdle { e.value = e.value.copy(etapa = EtapaSeteWonders.Tabela, pagina = p) }; foto("7w-pagina-$p") }
        tela.runOnIdle { e.value = e.value.copy(etapa = EtapaSeteWonders.Resultado) }; foto("7w-resultado")
    }

    @Test fun magicComRelogioMonarcaEIniciativa() {
        val extras = ExtrasMagic(tempoTurno = true, tempoPartida = true, monarca = true, iniciativa = true)
        val estado = Armazem.estado(CHAVE_MAGIC) { PartidaMagic() }
        Armazem.estado(CHAVE_RELOGIO_MAGIC) { RelogioMagic() }.value = RelogioMagic(partidaMs = 3_725_000, turnoMs = 65_000)
        val n = mutableStateOf(2)
        abrir { key(n.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "magic.vida") } }
        (2..6).forEach { k ->
            tela.runOnIdle { estado.value = PartidaMagic.nova(FormatoMagic.Commander, k, extras = extras).passarMonarca(0).passarIniciativa(1).mudarContador(0, ContadorMagic.Veneno, 2); n.value = k }
            super.foto("magic-extras-$k")
        }
        tela.onNodeWithContentDescription("Contadores de Jogador 2").performClick()
        super.foto("magic-extras-painel")
        tela.onAllNodesWithText("Monarca").onLast().performClick()
        tela.runOnIdle { assertEquals(1, estado.value.monarca) }
    }

    @Test fun magicNovaPartidaLembraOsExtras() {
        jogadores("Ana", "Bia", "Caio")
        Armazem.estado(Chaves.GRUPOS) { GruposJogadores() }.value = GruposJogadores().salvar("Sexta", ListaJogadores().com("Ana").com("Bia").com("Caio").jogadores)
        val estado = Armazem.estado(CHAVE_MAGIC) { PartidaMagic() }
        app("magic.vida")
        tela.onNodeWithContentDescription("Opções da partida").performClick()
        tela.onNodeWithText("Nova partida").performScrollTo().performClick()
        tela.onNodeWithText("Usar os nomes da lista").performScrollTo().performClick()
        listOf("Monarca", "Energia").forEach { tela.onNodeWithText(it).performScrollTo().performClick() }
        foto("magic-nova-partida")
        tela.onNodeWithText("Começar").performScrollTo().performClick()
        tela.runOnIdle {
            assertEquals(listOf("Ana", "Bia", "Caio"), estado.value.jogadores.map { it.nome })
            assertTrue(estado.value.extras.monarca && ContadorMagic.Energia !in estado.value.extras.marcadores && !estado.value.extras.relogio)
        }
    }

    @Test fun placaresEmModoMesa() {
        val truco = Armazem.estado("placar.truco") { PlacarTruco().marcar(0, 11).marcar(1, 3) }
        app("placar.truco")
        tela.onNodeWithContentDescription("Modo mesa").performClick(); foto("mesa-truco")
        tela.onNodeWithContentDescription("Mais 3 para Eles (truco)").performClick()
        tela.runOnIdle { assertEquals(listOf(11, 6), truco.value.pontos) }
    }

    @Test fun rodadasEmModoMesa() {
        val e = Armazem.estado("placar.rodadas") { EstadoRodadas(PlacarRodadas(nomes.take(5), meta = 3000).lancar(listOf(120, -50, 300, 0, 45)).lancar(listOf(1200, 85, 40, 610, 5)), configurando = false) }
        app("placar.rodadas")
        tela.onNodeWithContentDescription("Modo mesa").performClick(); foto("mesa-rodadas")
        tela.onNodeWithText("Lançar rodada").performClick(); foto("mesa-rodadas-lancar")
        tela.runOnIdle { assertEquals(2, e.value.placar.rodadas.size) }
    }

    @Test fun contadoresEmModoMesa() {
        jogadores("Ana", "Bia")
        Armazem.estado("placar.contadores") { EstadoContadores(listOf(ContadorLivre(1, "Vida", 1, 0, 1, 20), ContadorLivre(2, "Vida", 1, 1, 2, 17), ContadorLivre(3, "Rodada", 0, 3, null, 4), ContadorLivre(4, "Ouro", 2, 1, 2, 3)), 5) }
        app("placar.contadores")
        tela.onNodeWithContentDescription("Modo mesa").performClick(); foto("mesa-contadores")
    }

    @Test fun metadesDosContadores() {
        val a = ContadorLivre(1, "a", jogador = 10); val b = ContadorLivre(2, "b", jogador = 20); val m = ContadorLivre(3, "m"); val c = ContadorLivre(4, "c", jogador = 30)
        assertEquals(listOf(m, a), contadoresDaMetade(listOf(a, b, m), listOf(10, 20), 0))
        assertEquals(listOf(m, b), contadoresDaMetade(listOf(a, b, m), listOf(10, 20), 1))
        assertEquals(listOf(m, a, b, c), contadoresDaMetade(listOf(a, b, m, c), listOf(10, 20, 30), 1))
        // Contador de quem saiu da lista não some.
        assertEquals(listOf(m, a, b, c), contadoresDaMetade(listOf(a, b, m, c), listOf(10, 20), 0))
    }

    @Test fun gruposDeJogadores() {
        jogadores("Ana", "Bernardo", "Caio")
        abrir { App(PREFERENCIAS_PADRAO, {}) }
        tela.onNodeWithContentDescription("Configurações").performClick(); foto("config")
        tela.onNodeWithText("Jogadores da partida").performClick()
        tela.onNodeWithText("Salvar como grupo").performScrollTo().performClick(); foto("grupo-salvar")
        Armazem.estado(Chaves.GRUPOS) { GruposJogadores() }.let { g -> tela.runOnIdle { g.value = g.value.salvar("Sexta", ListaJogadores().com("Davi").com("Eva").jogadores).salvar("Família", ListaJogadores().com("Fábio").com("Gil").jogadores) } }
        tela.onNodeWithText("Cancelar").performClick(); foto("grupos")
        // A lista atual não está salva: pergunta antes de trocar.
        tela.onNodeWithText("Sexta").performClick(); tela.onNodeWithText("Trocar").performClick()
        val lista = Armazem.estado(Chaves.JOGADORES) { ListaJogadores() }
        tela.runOnIdle { assertEquals(listOf("Davi", "Eva"), lista.value.jogadores.map { it.nome }) }
        // Agora está salva: troca direto.
        tela.onNodeWithText("Família").performClick()
        tela.runOnIdle { assertEquals(listOf("Fábio", "Gil"), lista.value.jogadores.map { it.nome }) }
        tela.onNodeWithText("Editar grupos").performScrollTo().performClick(); foto("grupos-editar")
    }

    @Test fun idsAntigosAbremNoModoCerto() {
        val id = mutableStateOf("roleta")
        abrir { key(id.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id.value) } }
        tela.onNodeWithText("Abrir a roleta").assertIsDisplayed()
        tela.runOnIdle { id.value = "mesa.equipes" }
        tela.onNodeWithText("2 equipes").assertIsDisplayed(); foto("dedo-equipes")
    }
}
