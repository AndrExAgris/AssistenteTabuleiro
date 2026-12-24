package io.github.andrexagris.assistentetabuleiro

import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.Recentes
import io.github.andrexagris.assistentetabuleiro.logica.ContadorMagic
import io.github.andrexagris.assistentetabuleiro.logica.CorMagic
import io.github.andrexagris.assistentetabuleiro.logica.FormatoMagic
import io.github.andrexagris.assistentetabuleiro.logica.PartidaMagic
import io.github.andrexagris.assistentetabuleiro.logica.PlacarRodadas
import io.github.andrexagris.assistentetabuleiro.logica.PlacarTruco
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic.CHAVE_MAGIC
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.EstadoRodadas
import io.github.andrexagris.assistentetabuleiro.logica.FichaSeteWonders
import io.github.andrexagris.assistentetabuleiro.logica.JogadorSeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EstadoSeteWonders
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.calculadoras.EtapaSeteWonders
import org.junit.Test

/** Abre cada ferramenta de verdade, no tamanho do A24, no estado em que ela aparece na primeira vez e no meio do uso. */
class FotosTest : BaseTelas() {
    private fun ferramenta(id: String, sufixo: String = "") {
        abrir { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id) }
        foto(id + sufixo)
    }

    @Test fun inicio() {
        Armazem.estado(Recentes.CHAVE) { Recentes() }.value = Recentes(listOf("magic.vida", "placar.truco", "calc.7wonders", "mesa.ampulheta"))
        abrir { App(PREFERENCIAS_PADRAO, {}) }
        foto("inicio")
    }

    @Test fun todasAsFerramentasVazias() {
        // Uma tela por vez no mesmo teste: a atividade é a mesma, só o conteúdo troca.
        val atual = androidx.compose.runtime.mutableStateOf(Catalogo.ferramentas.first().id)
        abrir { androidx.compose.runtime.key(atual.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = atual.value) } }
        Catalogo.ferramentas.forEach { f ->
            atual.value = f.id
            foto("vazia-${f.id}")
        }
    }

    @Test fun magicQuatroNoMeio() {
        val p = PartidaMagic.nova(FormatoMagic.Commander, 4)
            .perfil(0, "Ana", setOf(CorMagic.U, CorMagic.R)).perfil(1, "Bia", setOf(CorMagic.G)).perfil(2, "Caio", setOf(CorMagic.W, CorMagic.B)).perfil(3, "Davi", setOf(CorMagic.B, CorMagic.R, CorMagic.G))
            .mudarVida(0, -7).mudarVida(1, 63).mudarDano(2, 0, 9).mudarLancamentos(3, 2)
            .mudarContador(0, ContadorMagic.Veneno, 3).mudarContador(0, ContadorMagic.Energia, 12).mudarMana(1, 4, 5).mudarVida(3, -45)
        Armazem.estado(CHAVE_MAGIC) { p }
        ferramenta("magic.vida", "-4")
    }

    @Test fun rodadasNoMeio() {
        Armazem.estado("placar.rodadas") {
            EstadoRodadas(PlacarRodadas(listOf("Ana", "Bia", "Caio", "Davi"), meta = 3000).lancar(listOf(120, -50, 300, 0)).lancar(listOf(1200, 85, 40, 610)), configurando = false)
        }
        ferramenta("placar.rodadas", "-meio")
    }

    @Test fun trucoNoMeio() {
        Armazem.estado("placar.truco") { PlacarTruco().marcar(0, 12).marcar(1, 3).marcar(0, 6).marcar(0, 3).marcar(1, 6) }
        ferramenta("placar.truco", "-meio")
    }

    @Test fun trucoMaoDeOnze() {
        Armazem.estado("placar.truco") { PlacarTruco().marcar(0, 11).marcar(1, 3) }
        ferramenta("placar.truco", "-onze")
    }

    @Test fun rodadasMuitas() {
        val nomes = listOf("Ana", "Bernardo", "Caio", "Davi", "Eva", "Fábio")
        Armazem.estado("placar.rodadas") {
            EstadoRodadas((1..14).fold(PlacarRodadas(nomes, vidas = 40)) { p, k -> p.lancar(listOf(k % 3, 1, 2, 0, 3, 1)) }, configurando = false)
        }
        ferramenta("placar.rodadas", "-muitas")
    }

    @Test fun seteWondersMilitar() {
        val fichas = listOf(FichaSeteWonders(militar = 18, moedas = 7, maravilha = 10, civis = 14, tabuas = 3, curingas = 1), FichaSeteWonders(militar = -6, moedas = 22, guildas = 9, compassos = 2), FichaSeteWonders(militar = 1, comercio = 5))
        val base = EstadoSeteWonders(jogadores = listOf("Ana", "Bernardo", "Caio").mapIndexed { i, n -> JogadorSeteWonders(n, ficha = fichas[i]) }, etapa = EtapaSeteWonders.Tabela)
        val estado = Armazem.estado("calc.7wonders") { base }
        ferramenta("calc.7wonders", "-militar")
        tela.runOnIdle { estado.value = base.copy(etapa = EtapaSeteWonders.Resultado) }
        foto("calc.7wonders-resultado")
        tela.runOnIdle { estado.value = base.copy(etapa = EtapaSeteWonders.Tabela, pagina = 6) }
        foto("calc.7wonders-ciencia")
    }
}
