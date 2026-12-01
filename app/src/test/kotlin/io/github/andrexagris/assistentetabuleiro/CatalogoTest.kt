package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.catalogo.Grupo
import io.github.andrexagris.assistentetabuleiro.logica.Baralho
import io.github.andrexagris.assistentetabuleiro.logica.Continente
import io.github.andrexagris.assistentetabuleiro.logica.NomesCores
import io.github.andrexagris.assistentetabuleiro.logica.Paises
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.Registro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogoTest {
    @Test fun todaFerramentaTemTela() {
        assertEquals(Catalogo.ferramentas.map { it.id }.toSet(), Registro.ids)
        assertEquals(Catalogo.ferramentas.size, Catalogo.ferramentas.map { it.id }.toSet().size)
    }

    @Test fun contagemPorGrupoDoPlanejamento() {
        val esperado = mapOf(Grupo.Magic to 1, Grupo.Calculadoras to 1, Grupo.Placares to 3, Grupo.Mesa to 5, Grupo.Sorteios to 3, Grupo.Roleta to 1, Grupo.Dados to 2, Grupo.Utilitarios to 3)
        assertEquals(esperado, Grupo.entries.associateWith { Catalogo.doGrupo(it).size })
        assertTrue(Catalogo.utilitarios.all { Catalogo.ferramenta(it)?.grupo == Grupo.Utilitarios })
    }

    @Test fun baralhosTemOTamanhoCertoEArteParaCadaCarta() {
        assertEquals(52, Baralho.Frances.cartas.size)
        assertEquals(54, Baralho.FrancesCoringas.cartas.size)
        assertEquals(40, Baralho.Espanhol.cartas.size)
        assertEquals(78, Baralho.Taro.cartas.size)
        // Os testes rodam na pasta do módulo app.
        val assets = File("src/main/assets")
        Baralho.entries.flatMap { it.cartas }.forEach { c ->
            assertTrue("Falta a arte de ${c.nome}: ${c.arquivo}", File(assets, c.arquivo!!).isFile)
        }
        assertEquals(78, Baralho.Taro.cartas.map { it.nome }.toSet().size)
    }

    @Test fun paises() {
        assertEquals(195, Paises.todos.size)
        assertEquals(195, Paises.todos.map { it.codigo }.toSet().size)
        assertTrue(Continente.entries.all { c -> Paises.todos.any { it.continente == c } })
        assertEquals("🇧🇷", Paises.todos.first { it.codigo == "BR" }.bandeira)
    }

    @Test fun nomesDeCores() {
        assertEquals("Preto", NomesCores.nome(0x050505))
        assertEquals("Vermelho", NomesCores.nome(0xE01818))
        assertEquals("#00FF7F", NomesCores.hex(0x00FF7F))
    }
}
