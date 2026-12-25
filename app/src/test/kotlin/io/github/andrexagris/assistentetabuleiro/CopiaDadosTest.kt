package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.dados.ArquivoDados
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.CopiaDados
import io.github.andrexagris.assistentetabuleiro.dados.CopiaInvalida
import io.github.andrexagris.assistentetabuleiro.dados.GrupoJogadores
import io.github.andrexagris.assistentetabuleiro.dados.GruposJogadores
import io.github.andrexagris.assistentetabuleiro.dados.ListaJogadores
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Exportar e importar os dados do app, e os grupos de jogadores. */
class CopiaDadosTest {
    @get:Rule val pasta = TemporaryFolder()

    private fun ler(b: ByteArray) = ArquivoDados.ler(ByteArrayInputStream(b), File(pasta.root, "importar"))
    private fun zip(vararg itens: Pair<String, ByteArray>) = ByteArrayOutputStream().also { s ->
        ZipOutputStream(s).use { z -> itens.forEach { (n, b) -> z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
    }.toByteArray()
    private fun recusa(trecho: String, b: ByteArray) {
        val e = assertThrows(CopiaInvalida::class.java) { ler(b) }
        assertTrue(e.message, trecho in e.message!!)
    }

    @Test fun exportaEImportaTudoIgual() {
        val foto = pasta.newFile("foto_1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val valores = mapOf("jogadores" to """{"jogadores":[{"id":1,"nome":"Zé \"da\" Mesa","cor":3}],"proximoId":2}""", "util.notas" to """{"texto":"linha 1\nlinha 2 ã"}""")
        val saida = ByteArrayOutputStream()
        ArquivoDados.exportar(saida, CopiaDados(valores, mapOf("familia" to "laranja"), "0.17.0", 1234, mapOf("fotos/foto_1.jpg" to foto)))
        val c = ler(saida.toByteArray())
        assertEquals(valores.mapValues { Armazem.json.parseToJsonElement(it.value) }, c.valores.mapValues { Armazem.json.parseToJsonElement(it.value) })
        assertEquals(mapOf("familia" to "laranja"), c.aparencia)
        assertEquals("0.17.0", c.versaoApp)
        assertEquals(1234, c.criadaEm)
        assertEquals(listOf<Byte>(1, 2, 3), c.imagens.getValue("fotos/foto_1.jpg").readBytes().toList())
    }

    @Test fun recusaOQueNaoEDesteApp() {
        recusa("exportado por este app", "isto não é um zip".encodeToByteArray())
        recusa("exportado por este app", ByteArray(0))
        recusa("exportado por este app", zip("outra.txt" to ByteArray(3)))
        recusa("exportado por este app", zip("dados.json" to "{ quebrado".encodeToByteArray()))
        recusa("exportado por este app", zip("dados.json" to """{"app":"outro","formato":1,"dados":{}}""".encodeToByteArray()))
        recusa("incompleto", zip("dados.json" to """{"app":"assistente-tabuleiro","formato":1}""".encodeToByteArray()))
        recusa("mais nova", zip("dados.json" to """{"app":"assistente-tabuleiro","formato":2,"dados":{}}""".encodeToByteArray()))
    }

    @Test fun arquivoCortadoNaoPassa() {
        val inteiro = zip("dados.json" to """{"app":"assistente-tabuleiro","formato":1,"dados":{"a":${List(5000) { it }}}}""".encodeToByteArray())
        recusa("Não consegui ler", inteiro.copyOf(inteiro.size / 2))
    }

    @Test fun caminhoForaDaPastaEIgnorado() {
        val c = ler(zip("dados.json" to """{"app":"assistente-tabuleiro","formato":1,"dados":{}}""".encodeToByteArray(), "../fora.jpg" to ByteArray(3), "fotos/../../fora.jpg" to ByteArray(3), "fotos/ok_1.jpg" to ByteArray(3)))
        assertEquals(setOf("fotos/ok_1.jpg"), c.imagens.keys)
        assertFalse(File(pasta.root.parentFile, "fora.jpg").exists())
    }

    @Test fun imagemDoMagicApontaParaAPastaDesteCelular() {
        val p = PartidaMagic().mudarImagem(1, "/data/user/0/antigo/files/fundos/fundo_9.jpg")
        val v = ArquivoDados.comCaminhos(mapOf("magic.partida" to Armazem.json.encodeToString(PartidaMagic.serializer(), p)), File("/novo/fundos"))
        val lida = Armazem.json.decodeFromString(PartidaMagic.serializer(), v.getValue("magic.partida"))
        assertEquals("/novo/fundos/fundo_9.jpg", lida.jogadores[1].imagem)
        assertEquals(null, lida.jogadores[0].imagem)
    }

    @Test fun substituirTrocaOQueEstaAbertoEVoltaOQueFaltaAoPadrao() {
        val a = Armazem.estado("teste.a") { listOf(0) }
        val b = Armazem.estado("teste.b") { "padrão" }
        a.value = listOf(1, 2); b.value = "mudado"
        val antes = Armazem.tudo()
        Armazem.substituir(mapOf("teste.a" to "[7]", "teste.c" to "\"nova\""))
        assertEquals(listOf(7), a.value)
        assertEquals("padrão", b.value)
        assertEquals("nova", Armazem.estado("teste.c") { "" }.value)
        Armazem.substituir(antes)
        assertEquals(listOf(1, 2), a.value)
        assertEquals("mudado", b.value)
        Armazem.substituir(antes + ("teste.a" to "{ilegível"))
        assertEquals(listOf(0), a.value)
    }

    @Test fun gruposGuardamETrocamALista() {
        val casa = ListaJogadores().com("Ana").com("Bia")
        val clube = ListaJogadores().com("Caio").com("Dani").com("Edu")
        var g = GruposJogadores().salvar(" Casa ", casa.jogadores).salvar("Clube", clube.jogadores)
        assertEquals(listOf("Casa", "Clube"), g.grupos.map { it.nome })
        assertTrue(g.guarda(casa.jogadores))
        assertFalse(g.guarda(casa.com("Fê").jogadores))
        // Salvar com o mesmo nome (sem ligar para maiúsculas) atualiza, não duplica.
        g = g.salvar("casa", casa.com("Fê").jogadores)
        assertEquals(listOf("Casa", "Clube"), g.grupos.map { it.nome })
        assertEquals(3, g.comNome("CASA")!!.jogadores.size)
        assertEquals(g, g.salvar("  ", casa.jogadores))
        // Quem entrar depois não repete o id de ninguém do grupo.
        val lista = ListaJogadores().comGrupo(g.comNome("Clube")!!).com("Gil")
        assertEquals(4, lista.jogadores.map { it.id }.toSet().size)
    }

    @Test fun listaSalvaAntesDasFotosAbre() {
        val l = Armazem.json.decodeFromString(ListaJogadores.serializer(), """{"jogadores":[{"id":4,"nome":"Ana","cor":2}],"proximoId":5}""")
        assertEquals(null, l.jogadores[0].foto)
        assertEquals(GrupoJogadores("x", l.jogadores), Armazem.json.decodeFromString(GrupoJogadores.serializer(), Armazem.json.encodeToString(GrupoJogadores.serializer(), GrupoJogadores("x", l.jogadores))))
    }
}
