package io.github.andrexagris.assistentetabuleiro

import android.graphics.BitmapFactory
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Iniciativa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.OpcaoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.PedidoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TamanhoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TipoIdeia
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TipoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.gerarMapa
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.CHAVE_INICIATIVA
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.DesenhoMapa
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.EstadoIdeias
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.EstadoMapa
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.estadoMapa
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.gravarPng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

/** O grupo RPG, no meio do uso. */
class RpgTelaTest : BaseTelas() {
    private fun app(id: String) = abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id) }
    override fun foto(nome: String) { super.foto(nome); assertEquals(nome, "", problemasDeLayout().joinToString("\n")) }

    /** As imagens salvas, de cada tipo e tamanho: não ficam em branco e têm a legenda. */
    @Test fun imagensDosMapas() = TipoMapa.entries.forEach { t ->
        TamanhoMapa.entries.forEach { m ->
            val saida = ByteArrayOutputStream()
            gravarPng(DesenhoMapa(gerarMapa(PedidoMapa(t, m, t.opcoes.toSet(), 77 + m.ordinal))), grade = m == TamanhoMapa.Pequeno, saida)
            val b = BitmapFactory.decodeByteArray(saida.toByteArray(), 0, saida.size())
            assertEquals(DesenhoMapa.LARGURA_IMAGEM, b.width)
            assertTrue((0 until 400).map { b.getPixel((it * 37) % b.width, (it * 91) % b.height) }.toSet().size > 4)
            System.getProperty("fotos").orEmpty().let { if (it.isNotEmpty()) File(it, "mapa-${t.name}-${m.name}.png").writeBytes(saida.toByteArray()) }
        }
    }

    /** Só mede (os números vão para o relatório do teste): montar, desenhar na tela e gerar a imagem do maior mapa. */
    @Test fun tempoDoMaiorMapa() {
        val p = PedidoMapa(TipoMapa.Cidade, TamanhoMapa.Grande, TipoMapa.Cidade.opcoes.toSet(), 5)
        repeat(3) {
            val t0 = System.nanoTime(); val d = DesenhoMapa(gerarMapa(p)); val t1 = System.nanoTime()
            val b = android.graphics.Bitmap.createBitmap(1080, 1270, android.graphics.Bitmap.Config.ARGB_8888)
            d.desenhar(android.graphics.Canvas(b), 0f, 0f, 1080f / d.mapa.largura, 1080f, 1270f, true, 27f); val t2 = System.nanoTime()
            gravarPng(d, true, ByteArrayOutputStream()); val t3 = System.nanoTime()
            println("TEMPO cidade grande: montar ${(t1 - t0) / 1_000_000} ms, desenhar ${(t2 - t1) / 1_000_000} ms, PNG ${(t3 - t2) / 1_000_000} ms")
        }
    }

    @Test fun telaDeCadaMapa() {
        val atual = mutableStateOf(TipoMapa.Masmorra)
        TipoMapa.entries.forEach { t -> estadoMapa(t).value = EstadoMapa(semente = 4321, grade = t == TipoMapa.Masmorra) }
        abrir { key(atual.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = "rpg." + atual.value.name.lowercase()) } }
        TipoMapa.entries.forEach { t -> atual.value = t; foto("rpg-${t.name}") }
        tela.onNodeWithText("Compartilhar").performScrollTo()
        foto("rpg-mapa-fim")
    }

    @Test fun gerarAnteriorECodigo() {
        val e = estadoMapa(TipoMapa.Vila).also { it.value = EstadoMapa(semente = 5) }
        app("rpg.vila")
        val primeiro = e.value.pedido(TipoMapa.Vila)
        tela.onNodeWithText("Anterior").assertIsNotEnabled()
        tela.onNodeWithText("Gerar outro").performScrollTo().performClick()
        assertNotEquals(primeiro, e.value.pedido(TipoMapa.Vila))
        tela.onNodeWithText("Floresta").performScrollTo().performClick()
        assertTrue(OpcaoMapa.Floresta in e.value.pedido(TipoMapa.Vila).opcoes)
        repeat(2) { tela.onNodeWithText("Anterior").performScrollTo().performClick() }
        assertEquals(primeiro, e.value.pedido(TipoMapa.Vila))
        // Código errado avisa; o de outro tipo abre a ferramenta certa.
        tela.onNodeWithContentDescription("Digitar um código").performScrollTo().performClick()
        tela.onNode(hasSetTextAction()).performTextInput("abc")
        tela.onNodeWithText("Abrir mapa").performClick()
        tela.onNodeWithText("Este código não vale", substring = true).assertIsDisplayed()
        foto("rpg-codigo-errado")
        tela.onNodeWithText("Cancelar").performClick()
        val outro = PedidoMapa(TipoMapa.Cidade, TamanhoMapa.Pequeno, setOf(OpcaoMapa.Porto), 99)
        tela.onNodeWithContentDescription("Digitar um código").performScrollTo().performClick()
        tela.onNode(hasSetTextAction()).performTextInput(outro.codigo.lowercase().replace("-", ""))
        tela.onNodeWithText("Abrir mapa").performClick()
        tela.onNodeWithText(outro.codigo).performScrollTo().assertIsDisplayed()
        assertEquals(outro, estadoMapa(TipoMapa.Cidade).value.pedido(TipoMapa.Cidade))
    }

    @Test fun zoomPorBotaoEPinca() {
        estadoMapa(TipoMapa.Cidade).value = EstadoMapa(semente = 8)
        app("rpg.cidade")
        tela.onNodeWithText("100%").assertIsDisplayed()
        tela.onNodeWithContentDescription("Aproximar o mapa").performClick()
        tela.onNodeWithText("150%").assertIsDisplayed()
        tela.onNode(hasContentDescription("Mapa: cidade", substring = true)).performTouchInput {
            down(0, center - Offset(40f, 0f)); down(1, center + Offset(40f, 0f))
            repeat(8) { moveBy(0, Offset(-12f, 0f)); moveBy(1, Offset(12f, 0f)) }
        }
        foto("rpg-zoom-mexendo")
        tela.onNode(hasContentDescription("Mapa: cidade", substring = true)).performTouchInput { up(0); up(1) }
        tela.onAllNodesWithText("150%").assertCountEquals(0)
        tela.onNodeWithContentDescription("Afastar o mapa").assertIsEnabled()
        foto("rpg-zoom")
    }

    private fun combate() = Iniciativa().com("Tareja", 18, 24).com("Bandido", 12, 9).com("Bandido", 12, 9).com("Capitão dos bandidos da estrada", 15, 32).com("Duarte", 7)
        .let { c -> val b = c.combatentes.first { it.nome == "Bandido" }.id; c.proximo().proximo().let { x -> x.editar(x.combatentes.first { it.id == b }.copy(condicoes = listOf("Caído", "Envenenado"))) }.mudarVida(c.combatentes.last { it.nome.startsWith("Bandido") }.id, -9) }

    @Test fun iniciativaNoMeio() {
        val e = Armazem.estado(CHAVE_INICIATIVA) { combate() }
        app("rpg.iniciativa")
        foto("rpg-iniciativa")
        // O leitor de tela diz o nome e que é a vez.
        tela.onNode(hasStateDescription("É a vez") and hasText("Capitão dos bandidos da estrada")).assertIsDisplayed()
        tela.onNodeWithText("Vez de Capitão dos bandidos da estrada").assertIsDisplayed()
        tela.onNodeWithText("Próximo turno").performClick()
        tela.onNodeWithText("Vez de Bandido").assertIsDisplayed()
        tela.onNodeWithContentDescription("Desfazer").performClick()
        tela.onNodeWithText("Vez de Capitão dos bandidos da estrada").assertIsDisplayed()
        tela.onNodeWithContentDescription("Tirar vida de Tareja").performClick()
        assertEquals(23, e.value.combatentes[0].vida)
        tela.onNodeWithText("Duarte").performClick()
        foto("rpg-iniciativa-editar")
        tela.onNodeWithText("Cego").performScrollTo().performClick()
        // Condição escrita e não confirmada entra no Salvar.
        tela.onNode(hasSetTextAction() and hasText("Outra condição")).performScrollTo().performTextInput("Coberto de lama")
        tela.onNodeWithText("Salvar").performClick()
        assertEquals(listOf("Cego", "Coberto de lama"), e.value.combatentes.last().condicoes)
        tela.onNodeWithText("Reordenar").performScrollTo().performClick()
        foto("rpg-iniciativa-mover")
        tela.onNodeWithContentDescription("Subir Duarte").performClick()
        assertEquals("Duarte", e.value.combatentes[3].nome)
    }

    @Test fun iniciativaDoComeco() {
        val e = Armazem.estado(CHAVE_INICIATIVA) { Iniciativa() }
        app("rpg.iniciativa")
        tela.onNode(hasSetTextAction() and hasText("Nome")).performScrollTo().performTextInput("Lobo")
        tela.onNode(hasSetTextAction() and hasText("Iniciativa")).performTextInput("14")
        tela.onNodeWithText("Adicionar").let { tela.onAllNodesWithText("Adicionar").onLast().performScrollTo().performClick() }
        assertEquals(14, e.value.combatentes.single().valor)
        tela.onNodeWithText("Começar o combate").performClick()
        tela.onNodeWithText("Rodada 1").assertExists()
    }

    @Test fun nomesEIdeias() {
        val id = mutableStateOf("rpg.nomes")
        abrir { key(id.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id.value) } }
        tela.onNodeWithText("Gerar nomes").performClick()
        foto("rpg-nomes")
        tela.onNodeWithText("Minha lista").performClick()
        tela.onNodeWithText("Gerar nomes").assertIsNotEnabled()
        tela.onNode(hasSetTextAction()).performTextInput("Marina, Mariana, Carina, Karina, Catarina, Martina")
        tela.onNodeWithText("Gerar nomes").performClick()
        foto("rpg-nomes-lista")
        id.value = "rpg.ideias"
        tela.onNodeWithText("Gerar ideia").performClick()
        TipoIdeia.entries.forEach { t -> tela.onNodeWithText(t.nome).performClick(); foto("rpg-ideia-${t.name}") }
        assertEquals(5, Armazem.estado("rpg.ideias") { EstadoIdeias() }.value.ideias.size)
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun pequenaComLetraGrande() {
        Armazem.estado(CHAVE_INICIATIVA) { combate() }
        val id = mutableStateOf("rpg.iniciativa")
        abrir { CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) { key(id.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id.value) } } }
        foto("rpg-pequena-iniciativa")
        id.value = "rpg.ideias"; tela.onNodeWithText("Gerar ideia").performClick(); foto("rpg-pequena-ideia")
        estadoMapa(TipoMapa.Cidade).value = EstadoMapa(semente = 3)
        id.value = "rpg.cidade"; foto("rpg-pequena-cidade")
    }

    @Config(qualifiers = "w832dp-h384dp-land-xhdpi")
    @Test fun deitada() {
        estadoMapa(TipoMapa.Vila).value = EstadoMapa(semente = 3)
        app("rpg.vila"); foto("rpg-deitada-vila")
    }

    @Config(qualifiers = "w832dp-h384dp-land-xhdpi")
    @Test fun combateDeitado() {
        Armazem.estado(CHAVE_INICIATIVA) { combate() }
        app("rpg.iniciativa"); foto("rpg-deitada-iniciativa")
        tela.onNodeWithText("Próximo turno").assertIsDisplayed()
    }
}
