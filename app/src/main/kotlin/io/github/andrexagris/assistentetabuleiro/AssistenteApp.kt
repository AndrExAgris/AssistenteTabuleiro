package io.github.andrexagris.assistentetabuleiro

import android.app.Application
import io.github.andrexagris.assistentetabuleiro.dados.Armazem

class AssistenteApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Armazem.iniciar(this)
    }
}
