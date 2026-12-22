package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa

import androidx.compose.runtime.getValue
import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import io.github.andrexagris.assistentetabuleiro.logica.FiltroDeitado
import kotlin.math.sqrt

/** Avisos de fim de tempo: vibração e o som de notificação do sistema (sem arquivo de áudio próprio). */
object Aviso {
    fun vibrar(contexto: Context, ms: Long = 600) {
        val v = (contexto.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator ?: return
        if (v.hasVibrator()) v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, ms, 150, ms), -1))
    }

    fun tocar(contexto: Context) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return
            val r = RingtoneManager.getRingtone(contexto, uri) ?: return
            r.audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
            r.play()
        } catch (_: Exception) {
        }
    }

    fun fimDoTempo(contexto: Context) { vibrar(contexto); tocar(contexto) }
}

/** "1:05", "0:09" ou "1:02:03". Arredonda para cima, para o 0:00 aparecer só quando acabou mesmo. */
fun formatarTempo(ms: Long): String {
    val s = ((maxOf(0, ms) + 999) / 1000)
    val h = s / 3600; val m = (s % 3600) / 60; val ss = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, ss) else "%d:%02d".format(m, ss)
}

/**
 * Chama [aoVirar] quando o celular é virado de cabeça para baixo (a gravidade troca de sentido no eixo vertical).
 * O acelerômetro só fica ligado enquanto [ligado] e a tela estiver aberta.
 */
@Composable
fun AoVirarOCelular(ligado: Boolean, aoVirar: () -> Unit) {
    val contexto = LocalContext.current
    val acao by rememberUpdatedState(aoVirar)
    DisposableEffect(ligado) {
        if (!ligado) return@DisposableEffect onDispose { }
        val sm = contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return@DisposableEffect onDispose { }
        var sentido = 0
        val ouvinte = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val y = e.values[1]
                val agora = when { y > 7f -> 1; y < -7f -> -1; else -> 0 }
                if (agora != 0 && sentido != 0 && agora != sentido) acao()
                if (agora != 0) sentido = agora
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.registerListener(ouvinte, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(ouvinte) }
    }
}

/**
 * Informa o sentido do celular sempre que ele muda, pela gravidade. Em pé ([deitado] falso): 1 em pé, -1 de cabeça
 * para baixo (eixo vertical do aparelho); deitado na mesa não muda nada. Deitado: 1 com a tela para cima, -1 com a
 * tela para baixo, só depois de o celular ficar parado no lado novo (`FiltroDeitado`), para balançar não virar a
 * areia. Usa o sensor de gravidade (o acelerômetro, se o aparelho não tiver), só enquanto [ligado].
 */
@Composable
fun SentidoDoCelular(ligado: Boolean, deitado: Boolean, aoMudar: (Int) -> Unit) {
    val contexto = LocalContext.current
    val acao by rememberUpdatedState(aoMudar)
    DisposableEffect(ligado, deitado) {
        if (!ligado) return@DisposableEffect onDispose { }
        val sm = contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            ?: return@DisposableEffect onDispose { }
        var sentido = 0
        val filtro = FiltroDeitado()
        val ouvinte = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (deitado) {
                    val (x, y, z) = e.values
                    filtro.ler(z, sqrt(x * x + y * y + z * z), e.timestamp / 1_000_000)?.let(acao)
                } else {
                    val y = e.values[1]
                    val agora = when { y > 6f -> 1; y < -6f -> -1; else -> 0 }
                    if (agora != 0 && agora != sentido) { sentido = agora; acao(agora) }
                }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.registerListener(ouvinte, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(ouvinte) }
    }
}

/**
 * Trava a tela em retrato enquanto [ligado]: nas telas que usam o sensor de posição e nas que ficam deitadas na mesa
 * viradas para cada jogador, para a rotação automática não girar a tela quando alguém pega ou inclina o celular.
 */
@SuppressLint("SourceLockedOrientationActivity") // de propósito: o celular fica deitado, virado para cada jogador
@Composable
fun TravarRetrato(ligado: Boolean) {
    val atividade = androidx.activity.compose.LocalActivity.current ?: return
    DisposableEffect(ligado, atividade) {
        if (!ligado) return@DisposableEffect onDispose { }
        val antes = atividade.requestedOrientation
        atividade.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose { atividade.requestedOrientation = antes }
    }
}
