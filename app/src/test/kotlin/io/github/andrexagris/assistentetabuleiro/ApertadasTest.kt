package io.github.andrexagris.assistentetabuleiro

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.PlacarRodadas
import io.github.andrexagris.assistentetabuleiro.logica.PlacarTruco
import io.github.andrexagris.assistentetabuleiro.logica.Turnos
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.EstadoTurnos
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.placares.EstadoRodadas
import org.junit.Test
import org.robolectric.annotation.Config

/** O pior caso: celular pequeno com a letra do Android aumentada, e o celular deitado. */
class ApertadasTest : BaseTelas() {
    private fun todas(sufixo: String, letra: Float) {
        jogadores("Ana", "Bernardo", "Caio", "Davi")
        Armazem.estado("placar.rodadas") { EstadoRodadas(PlacarRodadas(listOf("Ana", "Bernardo", "Caio", "Davi")).lancar(listOf(120, -50, 300, 1040)), configurando = false) }
        Armazem.estado("placar.truco") { PlacarTruco().marcar(0, 11).marcar(1, 11) }
        Armazem.estado("mesa.turnos") { EstadoTurnos(Turnos(n = 4), ids = listOf(1L, 2L, 3L, 4L)) }
        val atual = mutableStateOf(Catalogo.ferramentas.first().id)
        abrir {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, letra)) {
                key(atual.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = atual.value) }
            }
        }
        Catalogo.ferramentas.forEach { f -> atual.value = f.id; foto("$sufixo-${f.id}") }
    }

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun pequenaComLetraGrande() = todas("pequena", 1.3f)

    @Config(qualifiers = "w832dp-h384dp-land-xhdpi")
    @Test fun deitada() = todas("deitada", 1f)
}
