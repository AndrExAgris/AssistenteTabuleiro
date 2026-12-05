package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.EdicaoDetetive
import io.github.andrexagris.assistentetabuleiro.logica.FichaDetetive
import io.github.andrexagris.assistentetabuleiro.logica.GrupoDetetive
import io.github.andrexagris.assistentetabuleiro.logica.MarcaDetetive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetetiveTest {
    @Test fun tamanhosDasEdicoes() {
        val atual = EdicaoDetetive.DetetiveAtual.listas
        assertEquals(listOf(8, 8, 11), GrupoDetetive.entries.map { atual.getValue(it).size })
        listOf(EdicaoDetetive.DetetiveClassico, EdicaoDetetive.Clue).forEach { e ->
            assertEquals(listOf(6, 6, 9), GrupoDetetive.entries.map { e.listas.getValue(it).size })
        }
    }

    @Test fun marcasEEnvelope() {
        assertEquals(MarcaDetetive.NaoTem, MarcaDetetive.Vazia.proxima())
        assertEquals(MarcaDetetive.Vazia, MarcaDetetive.Talvez.proxima())
        var f = FichaDetetive(colunas = 3)
        f = f.marcar(GrupoDetetive.Armas, 2, 1, MarcaDetetive.Tem)
        assertTrue(f.descartada(GrupoDetetive.Armas, 2))
        (0 until 3).forEach { f = f.marcar(GrupoDetetive.Locais, 4, it, MarcaDetetive.NaoTem) }
        assertTrue(f.noEnvelope(GrupoDetetive.Locais, 4))
        assertFalse(f.noEnvelope(GrupoDetetive.Locais, 3))
        // Voltar a "vazia" tira a chave; limpar apaga as marcas e mantém os nomes.
        f = f.marcar(GrupoDetetive.Armas, 2, 1, MarcaDetetive.Vazia).renomear(GrupoDetetive.Suspeitos, 0, "Cabo Bigode")
        assertFalse(f.descartada(GrupoDetetive.Armas, 2))
        val limpa = f.limpa()
        assertTrue(limpa.marcas.isEmpty())
        assertEquals("Cabo Bigode", limpa.nome(GrupoDetetive.Suspeitos, 0))
        assertEquals("Sargento Bigode", limpa.renomear(GrupoDetetive.Suspeitos, 0, "").nome(GrupoDetetive.Suspeitos, 0))
        // Salva e lê de volta.
        val texto = Armazem.json.encodeToString(FichaDetetive.serializer(), f)
        assertEquals(f, Armazem.json.decodeFromString(FichaDetetive.serializer(), texto))
    }
}
