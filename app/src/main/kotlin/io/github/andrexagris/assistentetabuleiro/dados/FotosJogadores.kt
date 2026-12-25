package io.github.andrexagris.assistentetabuleiro.dados

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fotos dos jogadores: quadradas, pequenas, na pasta interna do app. Na lista fica só o nome do arquivo. */
object FotosJogadores {
    const val PASTA = "fotos"
    private const val LADO = 256
    private val memoria = LruCache<String, ImageBitmap>(24)

    fun pasta(c: Context) = File(c.filesDir, PASTA).apply { mkdirs() }

    /** Copia o meio quadrado da imagem escolhida, reduzido. Devolve o nome do arquivo, ou null se não der para abrir. */
    fun salvar(c: Context, uri: Uri): String? = runCatching {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.contentResolver, uri)) { d, info, _ ->
            // Reduz já na leitura: uma foto de 50 megapixels não chega a ocupar a memória.
            val f = LADO.toFloat() / minOf(info.size.width, info.size.height)
            val w = maxOf(LADO, (info.size.width * f).roundToInt())
            val h = maxOf(LADO, (info.size.height * f).roundToInt())
            d.setTargetSize(w, h)
            d.crop = Rect((w - LADO) / 2, (h - LADO) / 2, (w - LADO) / 2 + LADO, (h - LADO) / 2 + LADO)
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val arquivo = File(pasta(c), "foto_${System.currentTimeMillis()}.jpg")
        arquivo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        arquivo.name
    }.getOrNull()

    fun abrir(c: Context, nome: String): ImageBitmap? = memoria.get(nome)
        ?: runCatching { BitmapFactory.decodeFile(File(pasta(c), File(nome).name).path)?.asImageBitmap() }.getOrNull()?.also { memoria.put(nome, it) }

    /** Apaga as fotos que ninguém usa mais. Roda na abertura do app, antes de qualquer tela. */
    fun limparSemUso(c: Context) {
        val usadas = (Armazem.estado(Chaves.JOGADORES) { ListaJogadores() }.value.jogadores +
            Armazem.estado(Chaves.GRUPOS) { GruposJogadores() }.value.grupos.flatMap { it.jogadores }).mapNotNull { it.foto }.toSet()
        if (usadas.isEmpty()) return // nenhuma em uso ou lista ilegível: na dúvida, não apaga
        pasta(c).listFiles()?.forEach { if (it.isFile && it.name !in usadas) it.delete() }
    }
}

/** A foto do jogador, lida fora da linha da interface; null sem foto (ou enquanto carrega). */
@Composable
fun rememberFoto(nome: String?): ImageBitmap? {
    val c = LocalContext.current
    val foto by produceState<ImageBitmap?>(null, nome) { value = if (nome == null) null else withContext(Dispatchers.IO) { FotosJogadores.abrir(c, nome) } }
    return foto
}
