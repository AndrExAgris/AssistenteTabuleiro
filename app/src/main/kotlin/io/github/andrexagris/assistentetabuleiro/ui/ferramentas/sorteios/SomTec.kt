package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.sorteios

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** O "tec" da roleta: um clique curto gerado na hora (sem arquivo de áudio), tocado pelo SoundPool. */
class SomTec(contexto: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(4)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private var id = 0
    @Volatile private var pronto = false

    init {
        val arquivo = File(contexto.cacheDir, "tec.wav")
        if (!arquivo.exists()) FileOutputStream(arquivo).use { it.write(wavTec()) }
        pool.setOnLoadCompleteListener { _, _, status -> pronto = status == 0 }
        id = pool.load(arquivo.path, 1)
    }

    fun tocar() { if (pronto) pool.play(id, 0.9f, 0.9f, 1, 0, 1f) }

    fun liberar() = pool.release()

    private fun wavTec(): ByteArray {
        val taxa = 44_100
        val n = taxa * 22 / 1000 // 22 ms
        val r = Random(42)
        val amostras = ShortArray(n) { i ->
            val t = i.toDouble() / taxa
            // Batida de madeira/plástico: ruído com decaimento rápido mais um tom agudo curto.
            val env = exp(-t * 260)
            val v = (r.nextDouble() * 2 - 1) * 0.55 * env + sin(2 * PI * 2300 * t) * 0.6 * exp(-t * 420)
            (v.coerceIn(-1.0, 1.0) * 30_000).toInt().toShort()
        }
        val dados = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN).apply { amostras.forEach { putShort(it) } }.array()
        return ByteBuffer.allocate(44 + dados.size).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + dados.size); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1); putInt(taxa); putInt(taxa * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(dados.size); put(dados)
        }.array()
    }
}

/** O som existe só com a tela aberta e o som ligado; é liberado ao sair. */
@Composable
internal fun rememberTec(ligado: Boolean): SomTec? {
    val contexto = LocalContext.current
    var som by remember { mutableStateOf<SomTec?>(null) }
    DisposableEffect(ligado) {
        if (!ligado) { som = null; return@DisposableEffect onDispose { } }
        val s = SomTec(contexto.applicationContext)
        som = s
        onDispose { s.liberar(); som = null }
    }
    return som
}
