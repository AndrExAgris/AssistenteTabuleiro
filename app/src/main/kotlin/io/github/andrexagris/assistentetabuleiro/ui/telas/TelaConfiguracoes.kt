package io.github.andrexagris.assistentetabuleiro.ui.telas

import io.github.andrexagris.opendesign.OdLinhaInterruptor
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.AjustesAviso
import io.github.andrexagris.assistentetabuleiro.ui.ferramentas.mesa.CHAVE_AVISO
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.dados.ArquivoDados
import io.github.andrexagris.assistentetabuleiro.dados.CopiaDados
import io.github.andrexagris.assistentetabuleiro.dados.CopiaInvalida
import io.github.andrexagris.opendesign.OdCor
import io.github.andrexagris.opendesign.OdDensidade
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdFundo
import io.github.andrexagris.opendesign.OdLinhaAcao
import io.github.andrexagris.opendesign.OdNivelMovimento
import io.github.andrexagris.opendesign.OdTipoToast
import io.github.andrexagris.opendesign.OdToasts
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import io.github.andrexagris.assistentetabuleiro.BuildConfig
import io.github.andrexagris.assistentetabuleiro.dados.rememberJogadores
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.EditorJogadores
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdLinhaValor
import io.github.andrexagris.opendesign.OdPreferencias
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTelaConfiguracoes
import io.github.andrexagris.opendesign.rememberOdToasts

/** Configurações: Aparência primeiro (do Open Design), depois as opções do app e, no fim, Sobre. */
@Composable
fun TelaConfiguracoes(
    prefs: OdPreferencias,
    aoMudarPrefs: (OdPreferencias) -> Unit,
    aoAbrirJogadores: () -> Unit,
    aoAbrirLicencas: () -> Unit,
    aoVoltar: () -> Unit,
) {
    val toasts = rememberOdToasts()
    val jogadores by rememberJogadores()
    OdTelaConfiguracoes(
        prefs, aoMudarPrefs, versao = BuildConfig.VERSION_NAME, toasts = toasts,
        aoVoltar = aoVoltar, aoAbrirLicencas = aoAbrirLicencas,
    ) {
        OdGrupoConfig("Partida") {
            val n = jogadores.jogadores.size
            OdLinhaValor(
                "Jogadores da partida", if (n == 0) "Nenhum" else if (n == 1) "1 jogador" else "$n jogadores",
                aoAbrirJogadores, "Nomes, cores, fotos e grupos", AtIcones.Users,
            )
        }
        OdGrupoConfig("Quando o tempo acaba") {
            var aviso by remember { Armazem.estado(CHAVE_AVISO) { AjustesAviso() } }
            OdLinhaInterruptor("Tocar um som", aviso.som, { aviso = aviso.copy(som = it) }, "Ampulheta, turnos e relógio de xadrez. Usa o volume do alarme", AtIcones.Bell)
            OdLinhaInterruptor("Vibrar", aviso.vibrar, { aviso = aviso.copy(vibrar = it) }, icone = AtIcones.DeviceMobile)
        }
        GrupoCopia(prefs, aoMudarPrefs, toasts)
    }
}

private fun OdPreferencias.paraMapa() = listOfNotNull(
    "familia" to familia.id, "secundaria" to familiaSecundaria.id, "superficie" to fundo.id, "toque" to if (profundidadeAoToque) "afunda" else "fixo",
    movimento?.let { "movimento" to it.id }, "densidade" to densidade.id,
).toMap()

/** Aparência vinda de um arquivo; o que faltar ou não existir mais fica como está em [atual]. */
private fun aparenciaDe(m: Map<String, String>, atual: OdPreferencias) = if (m.isEmpty()) atual else OdPreferencias(
    familia = OdCor.deId(m["familia"]) ?: atual.familia, familiaSecundaria = OdCor.deId(m["secundaria"]) ?: atual.familiaSecundaria,
    fundo = OdFundo.deId(m["superficie"]) ?: atual.fundo, profundidadeAoToque = m["toque"]?.let { it != "fixo" } ?: atual.profundidadeAoToque,
    movimento = OdNivelMovimento.deId(m["movimento"]), densidade = OdDensidade.deId(m["densidade"]) ?: atual.densidade,
)

/** Exportar tudo para um arquivo e trazer de volta (outro celular, reinstalação), pelos seletores do Android. */
@Composable
private fun GrupoCopia(prefs: OdPreferencias, aoMudarPrefs: (OdPreferencias) -> Unit, toasts: OdToasts) {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val prefsAgora by rememberUpdatedState(prefs)
    val mudarPrefs by rememberUpdatedState(aoMudarPrefs)
    var lida by remember { mutableStateOf<CopiaDados?>(null) }
    var trabalhando by remember { mutableStateOf(false) }
    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val copia = CopiaDados(Armazem.tudo(), prefsAgora.paraMapa(), BuildConfig.VERSION_NAME, System.currentTimeMillis(), ArquivoDados.imagensDoApp(contexto))
        trabalhando = true
        escopo.launch {
            val deu = withContext(Dispatchers.IO) { runCatching { ArquivoDados.exportar(contexto.contentResolver.openOutputStream(uri, "wt")!!, copia) }.isSuccess }
            trabalhando = false
            if (deu) toasts.mostrar("Dados exportados.") else toasts.mostrar("Não consegui gravar o arquivo. Tente outra pasta.", OdTipoToast.Erro)
        }
    }
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        trabalhando = true
        escopo.launch {
            val r = withContext(Dispatchers.IO) { runCatching { ArquivoDados.ler(contexto.contentResolver.openInputStream(uri)!!, File(contexto.cacheDir, "importar")) } }
            trabalhando = false
            r.onSuccess { lida = it }
                .onFailure { toasts.mostrar((it as? CopiaInvalida)?.message ?: "Não consegui abrir este arquivo.", OdTipoToast.Erro) }
        }
    }
    OdGrupoConfig("Dados do app") {
        OdLinhaAcao(
            "Exportar os dados", { if (!trabalhando) exportar.launch("assistente-tabuleiro-${LocalDate.now()}.zip") }, AtIcones.FileExport,
            descricao = "Partidas, jogadores, grupos, listas, notas, imagens e aparência num arquivo",
        )
        OdLinhaAcao("Importar os dados", { if (!trabalhando) importar.launch(arrayOf("*/*")) }, AtIcones.FileImport, descricao = "Abre um arquivo exportado e troca o que está no app")
    }
    lida?.let { copia ->
        val quando = if (copia.criadaEm > 0) DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm").format(Instant.ofEpochMilli(copia.criadaEm).atZone(ZoneId.systemDefault())) else null
        OdDialogo(
            "Trocar os dados do app?", "Tudo o que está no app agora é trocado pelo que está no arquivo" + (quando?.let { ", exportado em $it" } ?: "") + ". Dá para desfazer logo em seguida.",
            "Importar", {
                lida = null
                val antes = Armazem.tudo()
                val prefsAntes = prefsAgora
                escopo.launch {
                    val valores = withContext(Dispatchers.IO) { runCatching { ArquivoDados.instalarImagens(contexto, copia) }.also { File(contexto.cacheDir, "importar").deleteRecursively() } }.getOrNull()
                    if (valores == null) { toasts.mostrar("Não consegui gravar as imagens. Nada foi trocado.", OdTipoToast.Erro); return@launch }
                    Armazem.substituir(valores)
                    mudarPrefs(aparenciaDe(copia.aparencia, prefsAntes))
                    toasts.mostrar("Dados importados.", acao = "Desfazer", aoAgir = { Armazem.substituir(antes); mudarPrefs(prefsAntes) })
                }
            }, { lida = null },
        )
    }
}

/** Lista de jogadores da partida, compartilhada entre as ferramentas. */
@Composable
fun TelaJogadores(aoVoltar: () -> Unit) {
    var lista by rememberJogadores()
    OdTelaApp("Jogadores da partida", aoVoltar = aoVoltar) { padding ->
        AtColuna(padding) {
            EditorJogadores(lista, { lista = it })
        }
    }
}
