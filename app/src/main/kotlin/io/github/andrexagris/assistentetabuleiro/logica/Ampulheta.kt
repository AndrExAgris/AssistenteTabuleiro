package io.github.andrexagris.assistentetabuleiro.logica

import kotlinx.serialization.Serializable

/**
 * Ampulheta "de verdade": a areia escorre sempre para baixo, então virar o celular inverte o sentido.
 *
 * [emCimaMs] é a areia (em milissegundos de escoamento) no bulbo do lado do topo da tela, medida em [marco].
 * [sentido] é 1 com o celular em pé (a areia desce do topo da tela para a base) e -1 de cabeça para baixo (sobe, na
 * tela, de volta para o topo). Sem [marco], está parada. Guardar só isso basta para saber a areia em qualquer hora,
 * mesmo com o app fechado no meio.
 */
@Serializable
data class AreiaAmpulheta(
    val duracaoMs: Long = 60_000,
    val emCimaMs: Long = 60_000,
    val sentido: Int = 1,
    val marco: Long? = null,
) {
    val escorrendo get() = marco != null

    /** Areia no bulbo do lado do topo da tela. */
    fun emCima(agora: Long): Long = marco?.let { (emCimaMs - sentido * (agora - it)).coerceIn(0, duracaoMs) } ?: emCimaMs

    /** O que falta escorrer: a areia que está no bulbo de cima de verdade (o que fica para cima agora). */
    fun restante(agora: Long): Long = if (sentido == 1) emCima(agora) else duracaoMs - emCima(agora)

    fun acabou(agora: Long) = restante(agora) == 0L

    /** Começa cheia em cima, no sentido em que o celular está. */
    fun iniciar(agora: Long, sentidoAtual: Int = sentido) =
        AreiaAmpulheta(duracaoMs, if (sentidoAtual == 1) duracaoMs else 0, sentidoAtual, agora)

    /** O celular virou: a areia continua onde está e passa a escorrer para o outro lado. */
    fun virar(novoSentido: Int, agora: Long): AreiaAmpulheta =
        if (novoSentido == sentido || novoSentido == 0) this else copy(emCimaMs = emCima(agora), sentido = novoSentido, marco = marco?.let { agora })

    fun pausar(agora: Long) = copy(emCimaMs = emCima(agora), marco = null)

    fun retomar(agora: Long) = copy(marco = agora)
}

/**
 * Sentido do celular deitado na mesa, a partir da gravidade no eixo que sai da tela ([z], em m/s²): 1 com a tela
 * para cima, -1 com a tela para baixo. Para não virar quando o celular só balança ou está sendo pego, o sentido
 * novo só vale depois de ficar [firmeMs] seguidos bem definido (o eixo da tela com quase toda a gravidade) e com
 * o celular parado (a aceleração total perto de 1 g).
 */
class FiltroDeitado(private val firmeMs: Long = 600) {
    var sentido = 0
        private set
    private var candidato = 0
    private var desde = 0L

    /** Recebe uma leitura; devolve o sentido novo quando ele muda de fato, senão null. */
    fun ler(z: Float, total: Float, agoraMs: Long): Int? {
        val parado = total in 7.5f..12f
        val lido = when {
            !parado -> 0
            z > 7f -> 1
            z < -7f -> -1
            else -> 0
        }
        if (lido == 0 || lido != candidato) {
            candidato = lido
            desde = agoraMs
            return null
        }
        if (lido == sentido || agoraMs - desde < firmeMs) return null
        sentido = lido
        return lido
    }
}
