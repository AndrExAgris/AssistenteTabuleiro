package io.github.andrexagris.assistentetabuleiro
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.ui.App
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Toque de verdade em cada botão visível de cada ferramenta: tem que mudar alguma coisa. O MacacoTest chama as ações
 * direto e não vê um toque engolido por quem está em volta.
 */
class BotoesRespondemTest : BaseTelas() {
    private val clicavel = SemanticsMatcher("c") { SemanticsActions.OnClick in it.config && SemanticsActions.SetText !in it.config && SemanticsProperties.Disabled !in it.config }
    private fun nome(n: SemanticsNode) = (n.config.getOrNull(SemanticsProperties.ContentDescription) ?: n.config.getOrNull(SemanticsProperties.Text)?.map { it.text }).toString().take(50)
    private fun retrato(): String {
        val c = Armazem::class.java.getDeclaredField("estados").apply { isAccessible = true }.get(Armazem) as Map<*, *>
        return c.entries.joinToString { "${it.key}=${(it.value as androidx.compose.runtime.State<*>).value}" } +
            tela.onAllNodes(SemanticsMatcher("t") { true }).fetchSemanticsNodes(false).joinToString("|") { nome(it) + it.config.getOrNull(SemanticsProperties.Selected) + it.config.getOrNull(SemanticsProperties.ToggleableState) + it.config.getOrNull(SemanticsProperties.StateDescription) }
    }
    private fun rodar(parte: Int, semEfeito: List<String>) {
        jogadores("Ana", "Bernardo", "Caio")
        val id = mutableStateOf("roleta"); val volta = mutableStateOf(0)

        abrir { key(id.value, volta.value) { App(PREFERENCIAS_PADRAO, {}, abrirFerramenta = id.value) } }
        val mortos = mutableListOf<String>()
        Catalogo.ferramentas.filterIndexed { i, _ -> i % 2 == parte }.forEach { f ->
            fun reabrir() { id.value = f.id; volta.value++; tela.waitForIdle() }
            reabrir()
            val quantos = tela.onAllNodes(clicavel).fetchSemanticsNodes(false).size.coerceAtMost(45)
            for (k in 0 until quantos) {
                reabrir()
                val nos = tela.onAllNodes(clicavel); val lista = nos.fetchSemanticsNodes(false)
                val n = lista.getOrNull(k) ?: break
                val b = n.boundsInRoot
                if (b.width < 8 || b.height < 8 || b.bottom > tela.activity.window.decorView.height - 170 && f.id != "magic.vida") continue
                if (n.config.getOrNull(SemanticsProperties.Selected) == true) continue
                val antes = retrato()
                nos[k].performClick(); tela.waitForIdle(); tela.waitForIdle()
                if (retrato() == antes) mortos += "${f.id}: ${nome(n)}"
            }
        }
        assertEquals(semEfeito.joinToString("\n"), mortos.joinToString("\n"))
    }
    // Os que já estão no estado que o botão pede (opção escolhida, conta vazia, cor branca) e o Copiar, que só mexe na área de transferência.
    @Test fun metadeDasFerramentas() = rodar(0, listOf("sorteio.generico: [Exemplo]", "rpg.ideias: [Taverna]", "rpg.ideias: [Copiar]", "util.quadro: null"))
    @Test fun outraMetade() = rodar(1, listOf("jogo.detetive: [Detetive (Estrela, 8 suspeitos)]", "sorteio.cartas: [Padrão (52)]", "rpg.nomes: [Reino]", "util.calculadora: [Limpar]"))
}
