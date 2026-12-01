package io.github.andrexagris.assistentetabuleiro

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import io.github.andrexagris.assistentetabuleiro.ui.App
import io.github.andrexagris.opendesign.OdModo
import io.github.andrexagris.opendesign.OdPreferencias
import io.github.andrexagris.opendesign.OpenDesignTema
import io.github.andrexagris.opendesign.rememberOdPreferencias

/** Aparência padrão do app: tema escuro (a pessoa troca em Configurações > Aparência). */
val PREFERENCIAS_PADRAO = OdPreferencias(modo = OdModo.Escuro)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Tela sempre ligada enquanto o app está aberto e na frente (como num vídeo). É um modo da janela,
        // sem wakelock: some sozinho quando o app sai da frente. O brilho é sempre o do sistema.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val abrir = intent?.getStringExtra("ferramenta")
        setContent {
            var prefs by rememberOdPreferencias(padrao = PREFERENCIAS_PADRAO)
            OpenDesignTema(prefs) { App(prefs, { prefs = it }, abrirFerramenta = abrir) }
        }
    }
}
