package io.github.andrexagris.assistentetabuleiro

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.dados.ArquivoDados
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.Chaves
import io.github.andrexagris.assistentetabuleiro.dados.ListaJogadores
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.logica.rpg.CadeiaNomes
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Combatente
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Iniciativa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TipoMapa
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.CHAVE_MAGIC
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.AjustesEquipes
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.CHAVE_DEDOS
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.EstadoMapa
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.CHAVE_ROLETA
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios.EstadoRoleta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Dados de antes da v0.17.0, valores estranhos e arquivos mexidos: tudo abre, nada fecha o app. */
class ErrosTest : BaseTelas() {
    private fun abrirTodas() {
        val atual = mutableStateOf(Catalogo.ferramentas.first().id)
        abrir { key(atual.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = atual.value) } }
        Catalogo.ferramentas.forEach { atual.value = it.id; tela.waitForIdle() }
    }

    @Test fun dadosDaVersao016AbremEmTodasAsTelas() {
        Armazem.substituir(
            mapOf(
                Chaves.JOGADORES to """{"jogadores":[{"id":1,"nome":"Ana","cor":0},{"id":4,"nome":"Beto","cor":7}],"proximoId":5}""",
                CHAVE_MAGIC to """{"formato":"Commander","jogadores":[{"nome":"Ana","cores":["U","R"],"vida":33,"lancamentos":2,"dano":{"1":{"a":5,"b":0,"partner":false}},"contadores":{"Ascensao":1,"Veneno":3},"aparencia":"Chapada","mana":[0,1,0,0,0,0],"imagem":null,"textoPreto":false,"simbolo":null},{"nome":"Beto","cores":["C"],"vida":40}],"derrotaIgnorada":[]}""",
                CHAVE_ROLETA to """{"modo":"Numeros","de":1,"ate":10,"semRaras":false,"lista":0,"som":false,"angulo":123.5,"resultado":"7","historico":["7","2"]}""",
                CHAVE_DEDOS to """{"equipes":3}""",
                "recentes" to """{"ids":["roleta","mesa.equipes","mesa.dedo","magic.vida"]}""",
                "jogo.catan" to """{"versao":"Base","desertoNoCentro":true,"tabuleiro":{"versao":"Base","hexagonos":[{"linha":0,"x":2,"terreno":"Colina","numero":5}]}}""",
                "sorteio.generico" to """{"tipo":"Letra","ultimaLetra":"M"}""",
            ),
        )
        assertEquals(listOf("Ana", "Beto"), Armazem.estado(Chaves.JOGADORES) { ListaJogadores() }.value.jogadores.map { it.nome })
        val p = Armazem.estado(CHAVE_MAGIC) { PartidaMagic() }.value
        assertEquals(33, p.jogadores[0].vida); assertEquals(null, p.monarca); assertFalse(p.extras.relogio)
        Armazem.estado(CHAVE_ROLETA) { EstadoRoleta() }.value.let { assertEquals("7", it.resultado); assertFalse(it.som); assertTrue(it.balancar) }
        Armazem.estado(CHAVE_DEDOS) { AjustesEquipes() }.value.let { assertEquals(3, it.equipes); assertFalse(it.emEquipes) }
        abrirTodas()
    }

    @Test fun valoresEstranhosNaoFechamOApp() {
        val copia = ArquivoDados.interpretar(
            """{"app":"assistente-tabuleiro","formato":1,"dados":{"jogadores":[1,2],"magic.partida":{"jogadores":"x"},"rpg.iniciativa":{"combatentes":[{"id":1,"nome":"Lobo","valor":3}],"vez":77,"rodada":4},
              "rpg.masmorra":{"semente":-5,"tamanho":"Enorme","anteriores":["zzz"]},"rpg.nomes":{"propria":true,"lista":",,,\n\n"},"rpg.ideias":{"tipo":"Outra"},"roleta":{"indice":500,"resultado":"x"},"grupos-jogadores":null,"chave.nova":7}}""",
        )
        Armazem.substituir(copia.valores)
        abrirTodas()
        assertTrue(Armazem.estado("rpg.masmorra") { EstadoMapa() }.value.anterior().anteriores.isEmpty())
        assertTrue(Armazem.estado("rpg.masmorra") { EstadoMapa() }.value.pedido(TipoMapa.Masmorra).semente >= 0)
    }

    @Test fun vezDeQuemNaoEstaMaisLa() {
        val c = Iniciativa(listOf(Combatente(1, "Lobo", 3), Combatente(2, "Ana", 2)), vez = 77, rodada = 4)
        assertEquals(1L, c.proximo().vez)
        assertEquals(c, c.sem(99)); assertEquals(c, c.mover(99, 1)); assertEquals(c, c.mudarVida(99, 5))
    }

    @Test fun oPrimeiroMapaTambemFicaSalvo() {
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "rpg.vila") }
        tela.waitForIdle()
        assertTrue("rpg.vila" in Armazem.tudo() && Armazem.estado("rpg.vila") { EstadoMapa() }.value.semente >= 0)
    }

    @Test fun listasEnormesDeNomesNaoTravam() {
        val r = Random(1)
        val lista = CadeiaNomes.lista((1..20_000).joinToString("\n") { "nome" + r.nextInt() })
        assertEquals(2000, lista.size)
        val t0 = System.nanoTime()
        CadeiaNomes(lista).gerar(10)
        CadeiaNomes(List(50) { "a".repeat(it % 24 + 1) }).gerar(10)
        assertTrue((System.nanoTime() - t0) / 1_000_000 < 5_000)
    }

    @Test fun codigoColadoComLixoNaoFechaATela() {
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "rpg.cidade") }
        tela.onNodeWithText("Gerar outro").assertIsDisplayed()
        listOf("🎲🎲🎲", "٣٣٣-٣٣٣-٣٣٣", "ßßß-ßßß-ßßß", "\u0000".repeat(9)).forEach { assertEquals(it, null, io.github.andrexagris.assistentetabuleiro.logica.rpg.PedidoMapa.ler(it)) }
    }
}
