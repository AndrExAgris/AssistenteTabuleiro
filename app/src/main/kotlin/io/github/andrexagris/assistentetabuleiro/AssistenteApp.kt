package io.github.andrexagris.assistentetabuleiro

import android.app.Application
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.FotosJogadores
import io.github.andrexagris.assistentetabuleiro.dados.RegistroErros

class AssistenteApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RegistroErros.instalar(this)
        Armazem.iniciar(this)
        FotosJogadores.limparSemUso(this)
    }
}
