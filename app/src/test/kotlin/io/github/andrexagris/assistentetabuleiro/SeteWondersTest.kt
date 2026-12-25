package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.logica.ExpansaoSW
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EstadoSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.Categoria
import io.github.andrexagris.assistentetabuleiro.logica.FichaSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.JogadorSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.Lado
import io.github.andrexagris.assistentetabuleiro.logica.Maravilha
import io.github.andrexagris.assistentetabuleiro.logica.SeteWonders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SeteWondersTest {
    @Test fun cienciaSemCuringas() {
        assertEquals(0, SeteWonders.pontosCiencia(0, 0, 0))
        assertEquals(1, SeteWonders.pontosCiencia(1, 0, 0))
        assertEquals(10, SeteWonders.pontosCiencia(1, 1, 1)) // 1 + 1 + 1 + 7
        assertEquals(21, SeteWonders.pontosCiencia(3, 2, 1)) // exemplo do planejamento
        assertEquals(26, SeteWonders.pontosCiencia(2, 2, 2)) // 4 + 4 + 4 + 14
        assertEquals(16, SeteWonders.pontosCiencia(4, 0, 0))
    }

    @Test fun explicacaoDaCiencia() {
        assertEquals("3² + 2² + 1² + 7 × 1 = 21", SeteWonders.ciencia(3, 2, 1, 0).explicacao())
    }

    @Test fun curingaCompletaOTrio() {
        // 1, 1, 0 + 1 curinga: completar o trio (1,1,1 = 10) rende mais que 2,1,0 (5).
        val c = SeteWonders.ciencia(1, 1, 0, 1)
        assertEquals(10, c.pontos)
        assertEquals(Triple(1, 1, 1), Triple(c.t, c.c, c.e))
    }

    @Test fun curingaVaiParaOMaiorQuandoRendeMais() {
        // 4, 0, 0 + 1 curinga: 5² = 25 é melhor que 4² + 1 = 17.
        val c = SeteWonders.ciencia(4, 0, 0, 1)
        assertEquals(25, c.pontos)
        assertEquals(5, c.t)
    }

    @Test fun doisCuringasTestaTodasAsCombinacoes() {
        // 3, 3, 1 + 2: (3,3,3) = 27 + 21 = 48; (5,3,1) = 25 + 9 + 1 + 7 = 42; (4,4,1) = 16 + 16 + 1 + 7 = 40.
        assertEquals(48, SeteWonders.ciencia(3, 3, 1, 2).pontos)
        // 0, 0, 0 + 2: (2,0,0) = 4 é o melhor (1,1,0 = 2).
        assertEquals(4, SeteWonders.ciencia(0, 0, 0, 2).pontos)
        // Força bruta conferindo todas as distribuições de até 3 curingas.
        for (t in 0..4) for (c in 0..4) for (e in 0..4) for (k in 0..3) {
            var melhor = 0
            for (a in 0..k) for (b in 0..(k - a)) melhor = maxOf(melhor, SeteWonders.pontosCiencia(t + a, c + b, e + k - a - b))
            assertEquals("t=$t c=$c e=$e k=$k", melhor, SeteWonders.ciencia(t, c, e, k).pontos)
        }
    }

    @Test fun moedasArredondamParaBaixo() {
        assertEquals(0, SeteWonders.pontosMoedas(2))
        assertEquals(1, SeteWonders.pontosMoedas(3))
        assertEquals(2, SeteWonders.pontosMoedas(8))
        assertEquals(3, SeteWonders.pontosMoedas(9))
        assertEquals(0, SeteWonders.pontosMoedas(0))
    }

    @Test fun totalSomaTodasAsColunas() {
        val f = FichaSeteWonders(militar = -2, moedas = 10, maravilha = 10, civis = 15, comercio = 4, guildas = 6, tabuas = 3, compassos = 2, engrenagens = 1)
        val p = SeteWonders.pontuar(f)
        assertEquals(-2, p[Categoria.Militar])
        assertEquals(3, p[Categoria.Moedas])
        assertEquals(21, p[Categoria.Ciencia])
        assertEquals(-2 + 3 + 10 + 15 + 4 + 6 + 21, p.total)
    }

    @Test fun empateNoTotalVenceQuemTemMaisMoedas() {
        val a = FichaSeteWonders(civis = 20, moedas = 3)   // 21
        val b = FichaSeteWonders(civis = 19, moedas = 6)   // 21, mais moedas
        val c = FichaSeteWonders(civis = 10)               // 10
        val r = SeteWonders.ranking(listOf(a, b, c))
        assertEquals(listOf(1, 0, 2), r.map { it.indice })
        assertEquals(listOf(1, 2, 3), r.map { it.posicao })
        assertEquals(listOf(true, false, false), r.map { it.vencedor })
    }

    @Test fun empateNoTotalENasMoedasDivideAVitoria() {
        val a = FichaSeteWonders(civis = 20, moedas = 5)
        val b = FichaSeteWonders(guildas = 20, moedas = 5)
        val c = FichaSeteWonders(civis = 30, moedas = 0)
        val r = SeteWonders.ranking(listOf(a, b, c))
        assertEquals(2, r[0].indice)
        assertEquals(listOf(1, 2, 2), r.map { it.posicao })
        val dividida = SeteWonders.ranking(listOf(a, b))
        assertTrue(dividida.all { it.vencedor && it.posicao == 1 })
    }

    @Test fun vencedoresPorCategoria() {
        val a = FichaSeteWonders(militar = 5, civis = 10)
        val b = FichaSeteWonders(militar = 5, civis = 3, tabuas = 1)
        val v = SeteWonders.vencedoresPorCategoria(listOf(a, b))
        assertEquals(setOf(0, 1), v[Categoria.Militar])
        assertEquals(setOf(0), v[Categoria.Civis])
        assertEquals(setOf(1), v[Categoria.Ciencia])
        assertEquals(emptySet<Int>(), v[Categoria.Guildas]) // ninguém pontuou
    }

    @Test fun sorteioDeMaravilhasNaoRepete() {
        repeat(50) { semente ->
            val jogadores = List(7) { JogadorSeteWonders("J$it") }.toMutableList()
            jogadores[2] = jogadores[2].copy(maravilha = Maravilha.Rodes, lado = Lado.B)
            val r = SeteWonders.sortearMaravilhas(jogadores, null, Random(semente))
            assertEquals(7, r.mapNotNull { it.maravilha }.toSet().size)
            assertEquals(Maravilha.Rodes, r[2].maravilha)
            assertEquals(Lado.B, r[2].lado)
            assertTrue(r.all { it.lado != null })
        }
    }

    @Test fun sorteioComLadoFixo() {
        val r = SeteWonders.sortearMaravilhas(List(3) { JogadorSeteWonders("J$it") }, Lado.A, Random(1))
        assertTrue(r.all { it.lado == Lado.A })
        assertFalse(r.any { it.maravilha == null })
    }

    private val cheia = FichaSeteWonders(militar = 3, moedas = 10, civis = 5, lideres = 7, cidades = 11, dividas = 6, naval = -4, ilhas = 9, frotaAzul = 8, edificio = -5)

    @Test fun semExpansaoNadaMuda() {
        val p = SeteWonders.pontuar(cheia)
        assertEquals(3 + 3 + 5, p.total)
        assertEquals(7, p.pontos.size)
        assertEquals(7, Maravilha.da(emptySet()).size)
    }

    @Test fun cadaExpansaoSoAcrescentaAsSuasLinhas() {
        val base = 11
        fun total(vararg e: ExpansaoSW) = SeteWonders.pontuar(cheia, e.toSet()).total
        assertEquals(base + 7, total(ExpansaoSW.Leaders))
        assertEquals(base + 11 - 6, total(ExpansaoSW.Cities)) // cartas pretas menos as dívidas
        assertEquals(base - 4 + 9 + 8, total(ExpansaoSW.Armada)) // naval, ilhas e frota azul
        assertEquals(base - 5, total(ExpansaoSW.Edifice))
        assertEquals(base + 7 + 5 + 13 - 5, total(*ExpansaoSW.entries.toTypedArray()))
        // As dívidas saem da linha das moedas e a frota azul entra na das cartas azuis, como na folha oficial.
        val p = SeteWonders.pontuar(cheia, setOf(ExpansaoSW.Cities, ExpansaoSW.Armada))
        assertEquals(-3, p[Categoria.Moedas])
        assertEquals(13, p[Categoria.Civis])
        assertTrue(SeteWonders.explicacao(Categoria.Moedas, cheia, setOf(ExpansaoSW.Cities)).endsWith("= −3"))
    }

    @Test fun maravilhasDeCadaExpansao() {
        fun novas(e: ExpansaoSW) = (Maravilha.da(setOf(e)) - Maravilha.da(emptySet()).toSet()).map { it.nome }
        assertEquals(listOf("Roma", "Abu Simbel"), novas(ExpansaoSW.Leaders))
        assertEquals(listOf("Bizâncio", "Petra"), novas(ExpansaoSW.Cities))
        assertEquals(listOf("Siracusa"), novas(ExpansaoSW.Armada))
        assertEquals(listOf("Ur", "Cartago"), novas(ExpansaoSW.Edifice))
        repeat(30) { s ->
            val r = SeteWonders.sortearMaravilhas(List(7) { JogadorSeteWonders("J$it") }, null, Random(s))
            assertTrue(r.all { it.maravilha!!.expansao == null })
        }
        val vistas = (0..200).flatMap { s -> SeteWonders.sortearMaravilhas(List(7) { JogadorSeteWonders("J$it") }, null, Random(s), setOf(ExpansaoSW.Edifice)).map { it.maravilha } }.toSet()
        assertEquals(Maravilha.da(setOf(ExpansaoSW.Edifice)).toSet(), vistas)
    }

    @Test fun desligarAExpansaoDevolveAMaravilhaEGuardaOsPontos() {
        val e = EstadoSeteWonders(listOf(JogadorSeteWonders("Ana", Maravilha.Petra, Lado.A, cheia), JogadorSeteWonders("Bia", Maravilha.Gize))).alternar(ExpansaoSW.Cities)
        assertEquals(Maravilha.Petra, e.jogadores[0].maravilha)
        val semCities = e.alternar(ExpansaoSW.Cities)
        assertEquals(null, semCities.jogadores[0].maravilha)
        assertEquals(cheia, semCities.jogadores[0].ficha)
        assertEquals(Maravilha.Gize, semCities.jogadores[1].maravilha)
    }

    @Test fun partidaSalvaAntesDasExpansoesAbreSemNenhuma() {
        val antiga = """{"jogadores":[{"nome":"Ana","maravilha":"Rodes","lado":"A","ficha":{"militar":5,"moedas":7}}],"etapa":"Tabela","pagina":2}"""
        val e = io.github.andrexagris.assistentetabuleiro.dados.Armazem.json.decodeFromString(EstadoSeteWonders.serializer(), antiga)
        assertTrue(e.expansoes.isEmpty())
        assertEquals(7, SeteWonders.pontuar(e.jogadores[0].ficha, e.expansoes).total)
    }
}
