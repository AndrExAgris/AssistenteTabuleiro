package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.AparenciaMagic
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import io.github.andrexagris.assistentetabuleiro.logica.SEM_SIMBOLO
import io.github.andrexagris.assistentetabuleiro.logica.simboloEfetivo
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.JogadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.logica.PinturaFundo
import io.github.andrexagris.assistentetabuleiro.logica.PinturaFundo.Estilo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class FundosMagicTest {
    private val verde = 0x00733E
    private val azul = 0x0E68AB
    private val vermelho = 0xD3202A
    private val apoios = listOf(0xC4D3CA, 0xB3CEEA, 0xEB9F82)

    private fun cores(px: IntArray) = px.map { it and 0xFFFFFF }

    /** Mesma cor, a menos de arredondamento (o tom e o veio "neutros", 128, mexem um pouquinho). */
    private fun perto(esperada: Int, c: Int) =
        listOf(16, 8, 0).all { s -> kotlin.math.abs(((esperada shr s) and 255) - ((c shr s) and 255)) <= 2 }

    @Test fun rampaDistribuiAsCoresPorIgual() {
        val cores = List(3) { floatArrayOf(0f, 0f, 0f) }
        assertEquals(0 to 0f, PinturaFundo.rampa(0.1f, cores, 0.3f))
        // No centro da faixa do meio, só a cor do meio.
        val (k, w) = PinturaFundo.rampa(0.5f, cores, 0.3f)
        assertEquals(1f, k + w, 1e-6f)
        assertEquals(1 to 1f, PinturaFundo.rampa(0.95f, cores, 0.3f))
    }

    /** 1º canal empacotado: 10 * (5 * cor1 + cor2). */
    private fun empacotado(c1: Int, c2: Int) = 10 * (5 * c1 + c2)

    @Test fun marmoreTemCadaCorNaSuaRegiao() {
        // Longe da divisa (distância 255), com tom neutro: a cor pura de cada região; em cima da divisa, metade de cada.
        val px = PinturaFundo.pintar(
            Estilo.Marmore,
            listOf(intArrayOf(empacotado(0, 1), empacotado(2, 1), empacotado(0, 1)), IntArray(3) { 128 }, intArrayOf(255, 255, 0)),
            listOf(verde, azul, vermelho), apoios,
        )
        val c = cores(px)
        assertTrue(perto(verde, c[0]))
        assertTrue(perto(vermelho, c[1]))
        assertTrue(!perto(verde, c[2]) && !perto(azul, c[2]))
    }

    @Test fun atmosferaTemFundoPretoETopoClaro() {
        val px = PinturaFundo.pintar(Estilo.Atmosfera, listOf(intArrayOf(0, 0), intArrayOf(0, 255), intArrayOf(0, 0)), listOf(azul), listOf(0xB3CEEA))
        assertEquals(0x000000, px[0] and 0xFFFFFF)
        assertTrue(PinturaFundo.luminancia(px[1]) > PinturaFundo.luminancia(azul))
    }

    @Test fun vitralUsaTodasAsCoresEmZonasEOChumboEscuro() {
        val n = 300
        val posicao = IntArray(n) { it * 255 / (n - 1) }
        val propria = IntArray(n) { 128 }
        val luz = IntArray(n) { 160 }
        val vidro = IntArray(n) { if (it % 10 == 0) 0 else 255 }
        val px = PinturaFundo.pintar(Estilo.Vitral, listOf(posicao, propria, luz, vidro), listOf(verde, azul, vermelho), apoios)
        // Começo verde, meio azul, fim vermelho (o canal mais forte de cada ponta).
        fun dominante(c: Int) = listOf((c shr 16) and 255, (c shr 8) and 255, c and 255).let { l -> l.indexOf(l.max()) }
        assertEquals(1, dominante(px[5]))
        assertEquals(2, dominante(px[150 + 5]))
        assertEquals(0, dominante(px[n - 5]))
        px.filterIndexed { i, _ -> i % 10 == 0 }.forEach { assertTrue(PinturaFundo.luminancia(it) < 0.02f) }
    }

    @Test fun vitralDeUmaCorTemVariosTons() {
        val n = 256
        val px = PinturaFundo.pintar(Estilo.Vitral, listOf(IntArray(n) { it }, IntArray(n) { it }, IntArray(n) { 150 }, IntArray(n) { 255 }), listOf(verde), listOf(0xC4D3CA))
        assertTrue(px.toSet().size > 40)
    }

    @Test fun todoEstiloTemMapa() {
        val pasta = File("src/main/assets/fundos")
        for (e in Estilo.entries) for (n in 1..5) {
            assertTrue("Falta ${PinturaFundo.arquivo(e, n, 0)}", File(pasta, PinturaFundo.arquivo(e, n, 0) + ".webp").isFile)
        }
    }

    @Test fun indiceDeSimbolosEstaCompleto() {
        val indice = Armazem.json.parseToJsonElement(File("src/main/assets/simbolos.json").readText()).jsonObject
        val simbolos = indice.getValue("simbolos").jsonArray.map { it.jsonObject }
        val ids = simbolos.map { it.getValue("id").jsonPrimitive.content }
        val esperados = listOf("w", "u", "b", "r", "g", "c") +
            listOf("azorius", "dimir", "rakdos", "gruul", "selesnya", "orzhov", "izzet", "golgari", "boros", "simic") +
            listOf("lorehold", "prismari", "quandrix", "silverquill", "witherbloom") +
            listOf("brokers", "cabaretti", "maestros", "obscura", "riveteers") +
            listOf("abzan", "jeskai", "sultai", "mardu", "temur") +
            listOf("yore", "glint", "dune", "ink", "witch", "wubrg")
        assertEquals(esperados, ids)
        simbolos.forEach { s ->
            val composto = s["composto"]?.jsonArray?.map { it.jsonPrimitive.content }
            if (composto != null) assertTrue(composto.all { it in ids })
            else assertTrue("Falta o original de ${s["id"]}", File("../arte/simbolos/" + s.getValue("arquivo").jsonPrimitive.content).isFile)
        }
    }

    @Test fun simboloAutomaticoSoNoLisoDeUmaCor() {
        val j = JogadorMagic("A", setOf(CorMagic.G), vida = 40, aparencia = AparenciaMagic.Liso)
        assertEquals("g", simboloEfetivo(j))
        assertEquals("c", simboloEfetivo(j.copy(cores = setOf(CorMagic.C))))
        assertEquals(null, simboloEfetivo(j.copy(cores = setOf(CorMagic.G, CorMagic.U))))
        assertEquals(null, simboloEfetivo(j.copy(aparencia = AparenciaMagic.Vitral)))
        // Escolhido: vale em qualquer estilo e cor; "nenhum" tira até o automático.
        assertEquals("izzet", simboloEfetivo(j.copy(aparencia = AparenciaMagic.Vitral, simbolo = "izzet")))
        assertEquals(null, simboloEfetivo(j.copy(simbolo = SEM_SIMBOLO)))
        val p = PartidaMagic.nova(FormatoMagic.Commander, 4).mudarSimbolo(1, "boros")
        assertEquals("boros", p.reiniciada().jogadores[1].simbolo)
    }

    @Test fun corDoTextoEhDoJogadorEFicaNaPartidaNova() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 4)
        assertFalse(p.jogadores[2].textoPreto)
        val q = p.mudarTexto(2, true)
        assertTrue(q.jogadores[2].textoPreto)
        assertFalse(q.jogadores[1].textoPreto)
        assertTrue(q.reiniciada().jogadores[2].textoPreto)
    }

    @Test fun aparenciasAntigasContinuamLendo() {
        fun ler(a: String) = Armazem.json.decodeFromString(JogadorMagic.serializer(), """{"nome":"A","vida":40,"aparencia":"$a"}""")
        assertEquals(AparenciaMagic.Liso, ler("Chapada").aparencia)
        assertEquals(AparenciaMagic.Fluida, ler("Neon").aparencia)
        assertEquals(AparenciaMagic.Fluida, ler("Texturizada").aparencia)
        assertEquals(AparenciaMagic.Vitral, ler("Vitral").aparencia)
        assertFalse(ler("Vitral").textoPreto)
    }
}
