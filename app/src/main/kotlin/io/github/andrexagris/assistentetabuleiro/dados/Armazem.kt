package io.github.andrexagris.assistentetabuleiro.dados

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

private val Context.dataStore by preferencesDataStore(name = "estado")

/**
 * Estado de todas as ferramentas, salvo no DataStore a cada mudança (JSON por chave).
 *
 * Na abertura do app o arquivo inteiro é lido uma vez (é pequeno); depois cada chave vira um [MutableState]
 * único, compartilhado por todas as telas que a usam. Mudar o valor atualiza a tela na hora e grava em segundo
 * plano, na ordem das mudanças. Se o Android fechar o app, tudo volta como estava.
 */
object Armazem {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

    private lateinit var arquivo: DataStore<Preferences>
    private var lido: Map<String, String> = emptyMap()
    private val estados = HashMap<String, EstadoSalvo<*>>()
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fila = Channel<Pair<String, String?>>(Channel.UNLIMITED)

    fun iniciar(c: Context) {
        arquivo = c.applicationContext.dataStore
        lido = runBlocking {
            arquivo.data.first().asMap().entries.associate { (k, v) -> k.name to v.toString() }
        }
        escopo.launch {
            for ((chave, valor) in fila) {
                val k = stringPreferencesKey(chave)
                arquivo.edit { p -> if (valor == null) p.remove(k) else p[k] = valor }
            }
        }
    }

    /** Estado salvo da [chave]. Na primeira vez (ou se o formato mudou e não dá para ler) usa [padrao]. */
    @Suppress("UNCHECKED_CAST")
    fun <T> estado(chave: String, serializador: KSerializer<T>, padrao: () -> T): MutableState<T> = synchronized(estados) {
        estados.getOrPut(chave) {
            val inicial = lido[chave]?.let { runCatching { json.decodeFromString(serializador, it) }.getOrNull() } ?: padrao()
            EstadoSalvo(chave, serializador, inicial)
        } as MutableState<T>
    }

    inline fun <reified T> estado(chave: String, noinline padrao: () -> T): MutableState<T> = estado(chave, serializer<T>(), padrao)

    internal fun gravar(chave: String, valor: String?) {
        fila.trySend(chave to valor)
    }

    private class EstadoSalvo<T>(val chave: String, val serializador: KSerializer<T>, inicial: T) : MutableState<T> {
        private val interno = mutableStateOf(inicial)
        override var value: T
            get() = interno.value
            set(v) {
                if (v == interno.value) return
                interno.value = v
                gravar(chave, json.encodeToString(serializador, v))
            }

        override fun component1(): T = value
        override fun component2(): (T) -> Unit = { value = it }
    }
}

/** Chaves do armazém, uma por ferramenta (e as compartilhadas). */
object Chaves {
    const val JOGADORES = "jogadores"
    const val AJUSTES = "ajustes"
    const val LISTAS_SALVAS = "listas-salvas"
}
