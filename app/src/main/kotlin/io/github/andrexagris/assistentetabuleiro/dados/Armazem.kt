package io.github.andrexagris.assistentetabuleiro.dados

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

/**
 * Estado de todas as ferramentas, salvo no DataStore a cada mudança (JSON por chave).
 *
 * Na abertura do app o arquivo inteiro é lido uma vez (é pequeno); depois cada chave vira um [MutableState]
 * único, compartilhado por todas as telas que a usam. Mudar o valor atualiza a tela na hora e grava em segundo
 * plano: o JSON é montado fora da linha da interface e, se a mesma chave mudar várias vezes antes de gravar, só o
 * último valor é gravado. Se o Android fechar o app, tudo volta como estava.
 *
 * Arquivo estragado (raro): uma cópia dele fica guardada ao lado ("estado.corrompido-<hora>") e o app abre do
 * zero, em vez de fechar toda vez que abre.
 */
object Armazem {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

    private lateinit var arquivo: DataStore<Preferences>
    private var lido: Map<String, String> = emptyMap()
    private val estados = HashMap<String, EstadoSalvo<*>>()
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fila = Channel<Pendente>(Channel.UNLIMITED)

    /** Mudança à espera de gravar: o JSON só é montado na hora de gravar. */
    private class Pendente(val chave: String, val json: () -> String?)

    /** Quantas vezes os dados foram trocados por um arquivo importado: quem guarda algo só na memória recomeça. */
    var importacoes = 0
        private set

    fun iniciar(c: Context) {
        val app = c.applicationContext
        val caminho = app.preferencesDataStoreFile("estado")
        arquivo = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler {
                try {
                    caminho.copyTo(File(caminho.parentFile, "estado.corrompido-${System.currentTimeMillis()}"))
                } catch (_: Exception) {
                }
                emptyPreferences()
            },
            produceFile = { caminho },
        )
        lido = runBlocking {
            arquivo.data.first().asMap().entries.associate { (k, v) -> k.name to v.toString() }
        }
        escopo.launch {
            gravarFila(fila, { it.chave }) { pendentes ->
                val valores = pendentes.map { it.chave to it.json() }
                arquivo.edit { p -> valores.forEach { (chave, valor) -> stringPreferencesKey(chave).let { if (valor == null) p.remove(it) else p[it] = valor } } }
            }
        }
    }

    /** Estado salvo da [chave]. Na primeira vez (ou se o formato mudou e não dá para ler) usa [padrao]. */
    @Suppress("UNCHECKED_CAST")
    fun <T> estado(chave: String, serializador: KSerializer<T>, padrao: () -> T): MutableState<T> = synchronized(estados) {
        estados.getOrPut(chave) {
            val inicial = lido[chave]?.let { runCatching { json.decodeFromString(serializador, it) }.getOrNull() } ?: padrao()
            EstadoSalvo(chave, serializador, inicial, padrao)
        } as MutableState<T>
    }

    inline fun <reified T> estado(chave: String, noinline padrao: () -> T): MutableState<T> = estado(chave, serializer<T>(), padrao)

    /** Tudo o que está salvo, com o valor mais novo de cada chave (chave → JSON). */
    fun tudo(): Map<String, String> = synchronized(estados) { lido + estados.mapValues { it.value.emJson() } }

    /**
     * Troca tudo pelos [valores] de um arquivo importado. O que está aberto muda na hora; chave que não veio volta ao
     * padrão, e valor que não dá para ler também (um valor estranho não derruba os outros).
     */
    fun substituir(valores: Map<String, String>) = synchronized(estados) {
        val sairam = lido.keys - valores.keys
        lido = valores
        importacoes++
        estados.values.forEach { it.receber(valores[it.chave]) }
        (sairam - estados.keys).forEach { fila.trySend(Pendente(it) { null }) }
        (valores - estados.keys).forEach { (chave, v) -> fila.trySend(Pendente(chave) { v }) }
    }

    private class EstadoSalvo<T>(val chave: String, val serializador: KSerializer<T>, inicial: T, val padrao: () -> T) : MutableState<T> {
        private val interno = mutableStateOf(inicial)
        override var value: T
            get() = interno.value
            set(v) {
                if (v == interno.value) return
                interno.value = v
                fila.trySend(Pendente(chave) { json.encodeToString(serializador, v) })
            }

        fun emJson() = json.encodeToString(serializador, interno.value)
        fun receber(valor: String?) {
            value = valor?.let { runCatching { json.decodeFromString(serializador, it) }.getOrNull() } ?: padrao()
        }

        override fun component1(): T = value
        override fun component2(): (T) -> Unit = { value = it }
    }
}

/**
 * Grava o que chega na [fila], só o último valor de cada chave. Se não der (memória do celular cheia, por exemplo), o
 * que faltou fica guardado e é tentado de novo, junto com o que mudar nesse meio-tempo: o app não fecha nem perde nada.
 */
internal suspend fun <P> gravarFila(fila: ReceiveChannel<P>, chave: (P) -> String, espera: Long = 2_000, gravar: suspend (List<P>) -> Unit) {
    val faltam = LinkedHashMap<String, P>()
    while (true) {
        if (faltam.isEmpty()) fila.receiveCatching().getOrNull()?.let { faltam[chave(it)] = it } ?: return
        while (true) {
            val p = fila.tryReceive().getOrNull() ?: break
            faltam[chave(p)] = p
        }
        try {
            gravar(faltam.values.toList())
            faltam.clear()
        } catch (_: IOException) {
            delay(espera)
        }
    }
}

/** Chaves do armazém, uma por ferramenta (e as compartilhadas). */
object Chaves {
    const val JOGADORES = "jogadores"
    const val GRUPOS = "grupos-jogadores"
    const val LISTAS_SALVAS = "listas-salvas"
}
