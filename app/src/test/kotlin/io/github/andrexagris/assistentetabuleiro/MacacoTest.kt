package io.github.andrexagris.assistentetabuleiro

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.AnnotatedString
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.ui.App
import org.junit.Test
import kotlin.random.Random

/** Toques, "segurar" e textos ao acaso em todas as ferramentas: nada pode fechar o app. A semente é fixa, para repetir. */
class MacacoTest : BaseTelas() {
    private val textos = listOf("", "-", "0", "-1", "99999999999", "1,5", "d0", "3d6+", "Zé 🎲", "31/02/2026", "25:99", " ")
    private val agir = SemanticsMatcher("dá para agir") {
        val c = it.config
        SemanticsProperties.Disabled !in c && (SemanticsActions.OnClick in c || SemanticsActions.SetText in c)
    }

    private fun solto(semente: Int, passos: Int) {
        val r = Random(semente)
        jogadores("Ana", "Bernardo", "Caio")
        val atual = mutableStateOf(Catalogo.ferramentas.first().id)
        val volta = mutableStateOf(0)
        tela.mainClock.autoAdvance = false // há telas que nunca param (relógios)
        abrir { key(atual.value, volta.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = atual.value) } }
        Catalogo.ferramentas.forEach { f ->
            val feitos = ArrayDeque<String>()
            try {
                atual.value = f.id; volta.value++
                tela.mainClock.advanceTimeBy(500)
                repeat(passos) {
                    val nos = tela.onAllNodes(agir).fetchSemanticsNodes(atLeastOneRootRequired = false)
                    if (nos.isEmpty()) { volta.value++; tela.mainClock.advanceTimeBy(500); return@repeat }
                    val no = nos[r.nextInt(nos.size)].config
                    val nome = (no.getOrNull(SemanticsProperties.ContentDescription) ?: no.getOrNull(SemanticsProperties.Text)?.map { it.text }).toString()
                    val texto = no.getOrNull(SemanticsActions.SetText)
                    tela.runOnUiThread {
                        if (texto != null && r.nextInt(3) > 0) {
                            val t = textos[r.nextInt(textos.size)]
                            feitos += "escrever \"$t\" em $nome"; texto.action?.invoke(AnnotatedString(t))
                        } else if (SemanticsActions.OnLongClick in no && r.nextInt(3) == 0) {
                            feitos += "segurar $nome"; no[SemanticsActions.OnLongClick].action?.invoke()
                        } else {
                            feitos += "tocar $nome"; no.getOrNull(SemanticsActions.OnClick)?.action?.invoke()
                        }
                    }
                    tela.mainClock.advanceTimeBy(if (r.nextInt(6) == 0) 1_500 else 200)
                }
            } catch (e: Throwable) {
                throw AssertionError("${f.id} (semente $semente): ${e}\nÚltimos passos:\n" + feitos.takeLast(12).joinToString("\n"), e)
            }
        }
    }

    @Test fun soltoNoApp() = solto(semente = 7, passos = 25)
    @Test fun soltoNoAppDeNovo() = solto(semente = 21, passos = 25)
}
