package io.github.andrexagris.assistentetabuleiro.dados

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Guarda o erro que fechou o app, para a pessoa copiar e mandar na próxima vez que abrir (a tela inicial mostra o
 * aviso). Só no aparelho: nada sai do celular sem a pessoa copiar o texto.
 */
object RegistroErros {
    private const val ARQUIVO = "ultimo-erro.txt"

    fun instalar(c: Context) {
        val contexto = c.applicationContext
        val anterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { linha, erro ->
            try {
                File(contexto.filesDir, ARQUIVO).writeText(relatorio(contexto, linha, erro))
            } catch (_: Exception) {
            }
            anterior?.uncaughtException(linha, erro)
        }
    }

    fun ultimo(c: Context): String? = File(c.filesDir, ARQUIVO).takeIf { it.isFile }?.let { runCatching { it.readText() }.getOrNull() }

    fun apagar(c: Context) {
        File(c.filesDir, ARQUIVO).delete()
    }

    private fun relatorio(c: Context, linha: Thread, erro: Throwable): String {
        val versao = runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull() ?: "?"
        val pilha = StringWriter().also { erro.printStackTrace(PrintWriter(it)) }.toString()
        val quando = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date())
        return "Assistente de Tabuleiro $versao\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}\n" +
            "$quando, linha ${linha.name}\n\n$pilha"
    }
}
