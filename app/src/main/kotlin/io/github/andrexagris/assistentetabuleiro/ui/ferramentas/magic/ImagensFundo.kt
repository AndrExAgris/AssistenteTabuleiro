package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.magic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File

/** Imagens de fundo dos jogadores do Magic, guardadas (reduzidas) na pasta interna do app. */
object ImagensFundo {
    private const val MAXIMO = 1600

    private fun pasta(contexto: Context) = File(contexto.filesDir, "fundos").apply { mkdirs() }

    /** Copia a imagem escolhida, reduzida a no máximo [MAXIMO] px no lado maior, em JPEG. Devolve o caminho. */
    fun salvar(contexto: Context, uri: Uri): String? = runCatching {
        val fonte = ImageDecoder.createSource(contexto.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(fonte) { decodificador, info, _ ->
            val lado = maxOf(info.size.width, info.size.height)
            if (lado > MAXIMO) {
                val f = MAXIMO.toFloat() / lado
                decodificador.setTargetSize((info.size.width * f).toInt(), (info.size.height * f).toInt())
            }
            decodificador.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val arquivo = File(pasta(contexto), "fundo_${System.currentTimeMillis()}.jpg")
        arquivo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        arquivo.path
    }.getOrNull()

    /**
     * Apaga as imagens que nenhum jogador usa mais (de quem saiu numa nova partida com menos jogadores). Só roda ao
     * abrir o contador, quando ainda não há desfazer que possa voltar a uma imagem antiga.
     */
    fun limparSemUso(contexto: Context, emUso: Set<String>) {
        val usados = emUso.mapNotNull { runCatching { File(it).canonicalPath }.getOrNull() }.toSet()
        pasta(contexto).listFiles()?.forEach { f -> if (f.isFile && f.canonicalPath !in usados) f.delete() }
    }

    /** Apaga uma imagem antiga, só se for da pasta de fundos do app. */
    fun apagar(contexto: Context, caminho: String) {
        val f = File(caminho)
        if (f.parentFile?.canonicalPath == pasta(contexto).canonicalPath) f.delete()
    }
}
