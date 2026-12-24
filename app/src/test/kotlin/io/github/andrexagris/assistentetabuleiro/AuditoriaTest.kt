package io.github.andrexagris.assistentetabuleiro

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.ui.App
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

/** Em todas as ferramentas: nenhum texto cortado e nenhum alvo de toque menor que 48 dp. */
class AuditoriaTest : BaseTelas() {
    private fun problemas(letra: Float, fotos: String? = null): List<String> {
        jogadores("Ana", "Bernardo", "Caio", "Davi")
        val atual = mutableStateOf(Catalogo.ferramentas.first().id)
        abrir { CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, letra)) { key(atual.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = atual.value) } } }
        return Catalogo.ferramentas.flatMap { f ->
            atual.value = f.id; tela.waitForIdle()
            if (fotos != null) foto(fotos + f.id)
            problemasDeLayout().map { "${f.id}: $it" }
        }
    }

    @Test fun tamanhoNormal() = assertEquals("", problemas(1f).joinToString("\n"))

    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    @Test fun pequenaComLetraGrande() = assertEquals("", problemas(1.3f).joinToString("\n"))

    @Config(qualifiers = "w832dp-h384dp-land-xhdpi")
    @Test fun deitado() = assertEquals("", problemas(1f, "deitado-").joinToString("\n"))
}
