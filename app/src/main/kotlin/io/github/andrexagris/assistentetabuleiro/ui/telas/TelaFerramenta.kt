package io.github.andrexagris.assistentetabuleiro.ui.telas

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.Recentes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import io.github.andrexagris.assistentetabuleiro.catalogo.Catalogo
import io.github.andrexagris.assistentetabuleiro.catalogo.Ferramenta
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.Registro
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdFolhaInferior
import io.github.andrexagris.opendesign.OdItemFolha
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdToasts
import io.github.andrexagris.opendesign.rememberOdToasts

/** Toasts da tela atual, para as ferramentas avisarem "Partida reiniciada." e afins. */
val LocalToasts = staticCompositionLocalOf<OdToasts?> { null }

/**
 * Moldura de uma ferramenta: barra superior com voltar, o atalho para os utilitários (nas ferramentas de partida)
 * e as ações da própria ferramenta. Ferramentas de tela cheia desenham tudo sozinhas.
 */
@Composable
fun TelaFerramenta(f: Ferramenta) {
    val nav = LocalNavegacao.current
    val toasts = rememberOdToasts()
    val tela = Registro.tela(f.id)
    // Guarda nas usadas por último (o atalho da tela inicial).
    LaunchedEffect(f.id) {
        val recentes = Armazem.estado(Recentes.CHAVE) { Recentes() }
        recentes.value = recentes.value.atualizados(Catalogo::idAtual).com(f.id)
    }
    CompositionLocalProvider(LocalToasts provides toasts) {
        if (f.telaCheia) {
            Box(Modifier.fillMaxSize()) { tela.conteudo(PaddingValues()) }
        } else {
            OdTelaApp(
                f.nomeNaBarra, aoVoltar = nav.voltar, toasts = toasts,
                acoes = {
                    tela.acoes(this)
                    if (f.partida) AcaoUtilitarios()
                },
            ) { padding -> tela.conteudo(padding) }
        }
    }
}

/** Atalho rápido para os utilitários sem sair da partida (Voltar retorna para ela). */
@Composable
fun AcaoUtilitarios() {
    var aberto by remember { mutableStateOf(false) }
    OdBotaoIcone(AtIcones.Tool, "Utilitários", { aberto = true })
    if (aberto) FolhaUtilitarios { aberto = false }
}

@Composable
fun FolhaUtilitarios(aoFechar: () -> Unit) {
    val nav = LocalNavegacao.current
    OdFolhaInferior(aoFechar, titulo = "Utilitários", descricao = "Voltar traz você de volta para a partida.") {
        Catalogo.utilitarios.mapNotNull { Catalogo.ferramenta(it) }.forEach { u ->
            OdItemFolha(u.nome, u.icone, navega = true) { aoFechar(); nav.abrir(u.id) }
        }
    }
}
