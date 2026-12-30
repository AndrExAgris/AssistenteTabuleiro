package io.github.andrexagris.assistentetabuleiro.ui.kit

import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import io.github.andrexagris.opendesign.OdCartaoAtalho
import io.github.andrexagris.opendesign.OdEstiloAtalho
import io.github.andrexagris.opendesign.OdGradeAtalhos
import io.github.andrexagris.opendesign.OdQuadroIcone

/*
 * Cartões das listas (Início e grupos). O visual vem do Open Design (OdCartaoAtalho no estilo Quadro e
 * OdQuadroIcone, do repositório OpenDesign); aqui ficam só os nomes que o app usa.
 */

/** Quadro do ícone de grupos e ferramentas. */
@Composable
fun AtQuadroIcone(icone: ImageVector, cor: Color, tamanho: Dp, modifier: Modifier = Modifier) =
    OdQuadroIcone(icone, cor, tamanho, modifier)

/** Cartão de grade: quadro do ícone em cima, nome e um texto curto embaixo. */
@Composable
fun AtCartaoGrade(icone: ImageVector, cor: Color, nome: String, texto: String, aoClicar: () -> Unit, modifier: Modifier = Modifier) =
    OdCartaoAtalho(icone, cor, nome, aoClicar, modifier, texto, OdEstiloAtalho.Quadro)

/** Grade de 2 colunas (4 com o celular deitado, para caber na altura) com cartões da mesma altura em cada linha. */
@Composable
fun <T> AtGrade2(itens: List<T>, cartao: @Composable (T, Modifier) -> Unit) = OdGradeAtalhos(itens, colunas = if (LocalWindowInfo.current.containerSize.let { it.width > it.height }) 4 else 2, cartao = cartao)
