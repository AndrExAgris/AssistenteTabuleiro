package io.github.andrexagris.assistentetabuleiro

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.ListaJogadores
import io.github.andrexagris.assistentetabuleiro.dados.Chaves
import io.github.andrexagris.opendesign.OpenDesignTema
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tamanho do Galaxy A24 (o menor dos aparelhos-alvo), com densidade menor para as imagens ficarem leves. */
const val TELA_A24 = "w384dp-h832dp-xhdpi"

/**
 * Base dos testes de tela: abre a interface de verdade sem emulador. O armazém fica só na memória (sem
 * `Armazem.iniciar`, nada é gravado) e começa vazio em cada teste.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = TELA_A24, application = Application::class)
abstract class BaseTelas {
    @get:Rule val tela = createAndroidComposeRule<ComponentActivity>()

    @Before fun armazemVazio() {
        val campo = Armazem::class.java.getDeclaredField("estados").apply { isAccessible = true }
        (campo.get(Armazem) as MutableMap<*, *>).clear()
    }

    fun jogadores(vararg nomes: String) {
        Armazem.estado(Chaves.JOGADORES) { ListaJogadores() }.value = nomes.fold(ListaJogadores()) { l, n -> l.com(n) }
    }

    fun abrir(conteudo: @Composable () -> Unit) {
        tela.setContent { OpenDesignTema(PREFERENCIAS_PADRAO) { conteudo() } }
    }

    /** Grava a tela em -Pfotos=<pasta>; sem a opção, só confere que a tela desenha. */
    fun foto(nome: String) {
        if (tela.mainClock.autoAdvance) tela.waitForIdle()
        fotoSemEsperar(nome)
    }

    /** Para telas que nunca ficam paradas (um tempo correndo). */
    @OptIn(ExperimentalRoborazziApi::class)
    fun fotoSemEsperar(nome: String) {
        val pasta = System.getProperty("fotos").orEmpty()
        if (pasta.isNotEmpty()) captureScreenRoboImage(File(pasta, "$nome.png").path)
    }
}
