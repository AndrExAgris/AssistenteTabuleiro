package io.github.andrexagris.assistentetabuleiro

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.TextLayoutResult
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
        // Um teste que importa dados troca também o que foi lido na abertura.
        Armazem::class.java.getDeclaredField("lido").apply { isAccessible = true }.set(Armazem, emptyMap<String, String>())
        io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg.geracao = kotlinx.coroutines.Dispatchers.Unconfined
    }

    fun jogadores(vararg nomes: String) {
        Armazem.estado(Chaves.JOGADORES) { ListaJogadores() }.value = nomes.fold(ListaJogadores()) { l, n -> l.com(n) }
    }

    fun abrir(conteudo: @Composable () -> Unit) {
        tela.setContent { OpenDesignTema(PREFERENCIAS_PADRAO) { conteudo() } }
    }

    private fun nome(n: SemanticsNode) = (n.config.getOrNull(SemanticsProperties.ContentDescription) ?: n.config.getOrNull(SemanticsProperties.Text)?.map { it.text }).toString().take(50)

    /** `hasVisualOverflow` acusa diferenças de arredondamento; aqui, só o que falta de verdade. */
    private fun cortado(t: TextLayoutResult): Boolean {
        val p = t.multiParagraph
        return p.didExceedMaxLines || p.height > t.size.height + 2 || (0 until p.lineCount).any { t.isLineEllipsized(it) || p.getLineRight(it) - p.getLineLeft(it) > t.size.width + 2 }
    }

    /** Textos cortados e alvos de toque menores que 48 dp na tela como está agora. */
    fun problemasDeLayout(): List<String> {
        val r = mutableListOf<String>()
        val d = tela.density.density
        val textos = tela.onAllNodes(SemanticsMatcher("texto") { SemanticsActions.GetTextLayoutResult in it.config }, useUnmergedTree = true).fetchSemanticsNodes(false)
        val alvos = tela.onAllNodes(SemanticsMatcher("toque") { SemanticsActions.OnClick in it.config && SemanticsActions.SetText !in it.config }).fetchSemanticsNodes(false)
        tela.runOnUiThread {
            textos.forEach { n ->
                val l = mutableListOf<TextLayoutResult>(); n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(l)
                l.firstOrNull()?.let { if (cortado(it)) r += "texto cortado ${nome(n)}" }
            }
            alvos.forEach { n ->
                val b = n.touchBoundsInRoot
                // Só o que está inteiro na tela: item de lista pela metade mede menos.
                val inteiro = b.top > 0 && b.left > 0 && b.right < tela.activity.window.decorView.width && b.bottom < tela.activity.window.decorView.height - 80 * d
                if (inteiro && (b.width / d < 47f || b.height / d < 47f)) r += "alvo ${(b.width / d).toInt()}x${(b.height / d).toInt()} ${nome(n)}"
            }
        }
        return r.distinct()
    }

    /** Grava a tela em -Pfotos=<pasta>; sem a opção, só confere que a tela desenha. */
    open fun foto(nome: String) {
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
