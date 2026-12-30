package io.github.andrexagris.assistentetabuleiro.dados

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** O que vai num arquivo exportado, já conferido. [imagens]: caminho dentro do arquivo ("fotos/x.jpg") e conteúdo. */
class CopiaDados(
    val valores: Map<String, String>,
    val aparencia: Map<String, String>,
    val versaoApp: String,
    val criadaEm: Long,
    val imagens: Map<String, File> = emptyMap(),
)

class CopiaInvalida(mensagem: String) : Exception(mensagem)

/**
 * Exportar e importar os dados do app num arquivo só: um ZIP com `dados.json` (todas as chaves do armazém e a aparência)
 * e as imagens escolhidas pela pessoa (fundos do Magic e fotos dos jogadores).
 */
object ArquivoDados {
    private const val APP = "assistente-tabuleiro"
    const val FORMATO = 1
    private const val DADOS = "dados.json"
    private val PASTAS = listOf("fundos", FotosJogadores.PASTA)
    private val NOME_IMAGEM = Regex("(fundos|fotos)/[A-Za-z0-9_-]{1,80}\\.jpg")
    private const val MAX_DADOS = 32L * 1024 * 1024
    private const val MAX_IMAGEM = 16L * 1024 * 1024
    private const val MAX_IMAGENS = 300

    fun exportar(saida: OutputStream, copia: CopiaDados) {
        ZipOutputStream(saida.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(DADOS))
            zip.write(texto(copia).encodeToByteArray())
            zip.closeEntry()
            copia.imagens.forEach { (nome, arquivo) ->
                if (!arquivo.isFile) return@forEach
                zip.putNextEntry(ZipEntry(nome))
                arquivo.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** As imagens guardadas no app, com o nome que têm no arquivo exportado. */
    fun imagensDoApp(c: Context): Map<String, File> = PASTAS.flatMap { p ->
        File(c.filesDir, p).listFiles().orEmpty().filter { it.isFile }.map { "$p/${it.name}" to it }
    }.filter { NOME_IMAGEM.matches(it.first) }.toMap()

    internal fun texto(copia: CopiaDados): String = JsonObject(
        mapOf(
            "app" to JsonPrimitive(APP),
            "formato" to JsonPrimitive(FORMATO),
            "versao" to JsonPrimitive(copia.versaoApp),
            "criado" to JsonPrimitive(copia.criadaEm),
            "aparencia" to JsonObject(copia.aparencia.mapValues { JsonPrimitive(it.value) }),
            // Valor ilegível (nunca visto, mas possível) fica de fora em vez de impedir a cópia do resto.
            "dados" to JsonObject(copia.valores.mapNotNull { (k, v) -> runCatching { Armazem.json.parseToJsonElement(v) }.getOrNull()?.let { k to it } }.toMap()),
        ),
    ).toString()

    /**
     * Lê e confere o arquivo inteiro antes de qualquer mudança no app; as imagens ficam em [temporario]. Só aceita o que
     * este app escreve: nome de arquivo fora do padrão é ignorado e tamanhos têm limite.
     */
    fun ler(entrada: InputStream, temporario: File): CopiaDados {
        temporario.deleteRecursively()
        temporario.mkdirs()
        var dados: String? = null
        val imagens = LinkedHashMap<String, File>()
        try {
            ZipInputStream(entrada.buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    when {
                        e.name == DADOS -> dados = ByteArrayOutputStream().also { copiar(zip, it, MAX_DADOS) }.toByteArray().decodeToString()
                        NOME_IMAGEM.matches(e.name) -> {
                            if (imagens.size >= MAX_IMAGENS) throw CopiaInvalida("Este arquivo tem imagens demais.")
                            val f = File(temporario, e.name.replace('/', '_'))
                            f.outputStream().use { copiar(zip, it, MAX_IMAGEM) }
                            imagens[e.name] = f
                        }
                    }
                }
            }
        } catch (e: CopiaInvalida) {
            throw e
        } catch (_: Exception) {
            throw CopiaInvalida("Não consegui ler este arquivo. Escolha um arquivo exportado por este app.")
        }
        return interpretar(dados ?: throw CopiaInvalida("Este não é um arquivo exportado por este app."), imagens)
    }

    internal fun interpretar(texto: String, imagens: Map<String, File> = emptyMap()): CopiaDados {
        val raiz = runCatching { Armazem.json.parseToJsonElement(texto).jsonObject }.getOrNull()
        fun campo(nome: String) = (raiz?.get(nome) as? JsonPrimitive)
        if (raiz == null || campo("app")?.contentOrNull != APP) throw CopiaInvalida("Este não é um arquivo exportado por este app.")
        val formato = campo("formato")?.intOrNull ?: throw CopiaInvalida("O arquivo está incompleto.")
        if (formato > FORMATO) throw CopiaInvalida("Este arquivo é de uma versão mais nova do app. Atualize o app e tente de novo.")
        val dados = raiz["dados"] as? JsonObject ?: throw CopiaInvalida("O arquivo está incompleto.")
        return CopiaDados(
            valores = dados.mapValues { it.value.toString() },
            aparencia = (raiz["aparencia"] as? JsonObject)?.mapNotNull { (k, v) -> (v as? JsonPrimitive)?.contentOrNull?.let { k to it } }?.toMap().orEmpty(),
            versaoApp = campo("versao")?.contentOrNull.orEmpty(),
            criadaEm = campo("criado")?.longOrNull ?: 0,
            imagens = imagens,
        )
    }

    /** Põe as imagens no lugar e acerta o caminho das do Magic (que é salvo inteiro) para a pasta deste celular. */
    fun instalarImagens(c: Context, copia: CopiaDados): Map<String, String> {
        copia.imagens.forEach { (nome, arquivo) ->
            val destino = File(c.filesDir, nome)
            destino.parentFile?.mkdirs()
            // Mesmo nome é a mesma imagem (o nome é a hora em que foi escolhida): a que já está aqui fica.
            if (!destino.exists()) arquivo.copyTo(destino)
        }
        return comCaminhos(copia.valores, File(c.filesDir, "fundos"))
    }

    internal fun comCaminhos(valores: Map<String, String>, fundos: File): Map<String, String> = valores.mapValues { (chave, v) ->
        if (chave != "magic.partida" && chave != "magic.desfazer") v else runCatching { trocarImagens(Armazem.json.parseToJsonElement(v), fundos).toString() }.getOrDefault(v)
    }

    private fun trocarImagens(e: JsonElement, fundos: File): JsonElement = when (e) {
        is JsonObject -> JsonObject(
            e.mapValues { (k, v) ->
                val caminho = (v as? JsonPrimitive)?.takeIf { k == "imagem" && it.isString }?.jsonPrimitive?.content
                if (caminho != null) JsonPrimitive(File(fundos, File(caminho).name).path) else trocarImagens(v, fundos)
            },
        )
        is JsonArray -> JsonArray(e.map { trocarImagens(it, fundos) })
        else -> e
    }

    private fun copiar(de: InputStream, para: OutputStream, limite: Long) {
        val bloco = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = de.read(bloco)
            if (n < 0) return
            total += n
            if (total > limite) throw CopiaInvalida("Este arquivo é grande demais para ser deste app.")
            para.write(bloco, 0, n)
        }
    }
}
