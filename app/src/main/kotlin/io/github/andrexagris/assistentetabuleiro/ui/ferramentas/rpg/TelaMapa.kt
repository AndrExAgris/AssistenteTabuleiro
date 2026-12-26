package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.core.content.FileProvider
import io.github.andrexagris.assistentetabuleiro.dados.Armazem
import io.github.andrexagris.assistentetabuleiro.logica.rpg.OpcaoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.PedidoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TamanhoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.TipoMapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.gerarMapa
import io.github.andrexagris.assistentetabuleiro.ui.AtIcones
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtAjuda
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtBotaoPasso
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtCampoTexto
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtChip
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtColuna
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtDialogo
import io.github.andrexagris.assistentetabuleiro.ui.kit.AtPainel
import io.github.andrexagris.assistentetabuleiro.ui.kit.LocalNavegacao
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.io.OutputStream
import kotlin.random.Random

/** O que fica salvo de cada gerador de mapa: o código dá o mapa inteiro de volta. */
@Serializable
data class EstadoMapa(
    val tamanho: TamanhoMapa = TamanhoMapa.Medio,
    val opcoes: Set<OpcaoMapa> = setOf(OpcaoMapa.Rio, OpcaoMapa.Praca, OpcaoMapa.Muralha),
    /** -1 = ainda não sorteada. */
    val semente: Int = -1,
    val grade: Boolean = false,
    /** Códigos dos mapas de antes, para o Anterior. */
    val anteriores: List<String> = emptyList(),
) {
    fun pedido(t: TipoMapa) = PedidoMapa(t, tamanho, opcoes.filter { it in t.opcoes }.toSet(), Math.floorMod(semente, PedidoMapa.SEMENTES))
    private fun guardar(t: TipoMapa) = copy(anteriores = (anteriores + pedido(t).codigo).takeLast(20))
    fun outro(t: TipoMapa) = guardar(t).copy(semente = Random.nextInt(PedidoMapa.SEMENTES))
    /** Troca pelo mapa de um pedido, mantendo as opções dos outros tipos. */
    fun com(p: PedidoMapa) = if (p == pedido(p.tipo)) this else guardar(p.tipo).recebe(p)
    private fun recebe(p: PedidoMapa) = copy(tamanho = p.tamanho, opcoes = opcoes - p.tipo.opcoes.toSet() + p.opcoes, semente = p.semente)
    fun anterior(): EstadoMapa {
        val p = anteriores.lastOrNull() ?: return this
        return (PedidoMapa.ler(p)?.let(::recebe) ?: this).copy(anteriores = anteriores.dropLast(1))
    }
}

internal val TipoMapa.ferramenta get() = "rpg." + name.lowercase()
/** Sorteia (e salva) o primeiro mapa: fechar e abrir de novo mostra o mesmo. */
internal fun estadoMapa(t: TipoMapa) = Armazem.estado(t.ferramenta) { EstadoMapa() }.also { if (it.value.semente < 0) it.value = it.value.copy(semente = Random.nextInt(PedidoMapa.SEMENTES)) }

/** Onde os mapas são gerados (os testes trocam, para a tela ficar pronta na hora). */
internal var geracao: CoroutineDispatcher = Dispatchers.Default

@Composable
fun TelaMapa(tipo: TipoMapa, padding: PaddingValues) {
    var e by remember(tipo) { estadoMapa(tipo) }
    val pedido = e.pedido(tipo)
    // Fora da linha da interface; enquanto o novo não fica pronto, o de antes continua na tela.
    var desenho by remember(tipo) { mutableStateOf<DesenhoMapa?>(null) }
    LaunchedEffect(pedido) { desenho = withContext(geracao) { DesenhoMapa(gerarMapa(pedido)) } }
    var digitando by remember { mutableStateOf(false) }
    val c = OdTema.cores
    val area = LocalClipboard.current
    val escopo = rememberCoroutineScope()

    AtColuna(padding) {
        QuadroMapa(desenho, e.grade) { e = e.copy(grade = it) }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Anterior", { e = e.anterior() }, icone = AtIcones.ArrowBackUp, habilitado = e.anteriores.isNotEmpty())
            OdBotao("Gerar outro", { e = e.outro(tipo) }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = AtIcones.Refresh)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            TamanhoMapa.entries.forEach { t -> AtChip(t.nome, e.tamanho == t, { e = e.com(pedido.copy(tamanho = t)) }) }
        }
        if (tipo.opcoes.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            tipo.opcoes.forEach { o -> AtChip(o.nome, o in pedido.opcoes, { e = e.com(pedido.copy(opcoes = if (o in pedido.opcoes) pedido.opcoes - o else pedido.opcoes + o)) }) }
        }
        desenho?.let { d ->
            AtPainel(titulo = "Locais") {
                Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    d.mapa.locais.forEach { l ->
                        Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                            Text(l.numero.toString(), style = OdTema.tipografia.uiMedio, color = c.primaria.texto, textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 24.dp))
                            Text(l.nome, style = OdTema.tipografia.ui, color = c.texto)
                        }
                    }
                }
            }
        }
        AtPainel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text("Código do mapa", style = OdTema.tipografia.uiPequeno, color = c.texto2)
                    Text(pedido.codigo, style = OdTema.tipografia.uiSubtitulo, color = c.texto)
                }
                OdBotaoIcone(AtIcones.Copy, "Copiar código", { escopo.launch { area.setClipEntry(ClipEntry(ClipData.newPlainText("Código do mapa", pedido.codigo))) } })
                OdBotaoIcone(AtIcones.Pencil, "Digitar um código", { digitando = true })
            }
            AtAjuda("O mesmo código gera o mesmo mapa de novo, neste ou em outro celular.")
            BotoesImagem(desenho?.takeIf { it.mapa.pedido == pedido }, e.grade)
        }
    }
    if (digitando) DigitarCodigo(tipo) { digitando = false }
}

@Composable
private fun DigitarCodigo(tipo: TipoMapa, aoFechar: () -> Unit) {
    var texto by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf(false) }
    val nav = LocalNavegacao.current
    fun abrir() {
        val p = PedidoMapa.ler(texto)
        if (p == null) { erro = true; return }
        estadoMapa(p.tipo).let { it.value = it.value.com(p) }
        aoFechar()
        // O código diz de que tipo é o mapa: o de uma vila, digitado na masmorra, abre a vila.
        if (p.tipo != tipo) nav.abrir(p.tipo.ferramenta)
    }
    AtDialogo("Digitar um código", null, "Abrir mapa", ::abrir, aoFechar) {
        AtCampoTexto(texto, { texto = it.take(20); erro = false }, "Código (nove letras e números)", aoConcluir = ::abrir)
        if (erro) Text("Este código não vale. Confira as letras e os números.", style = OdTema.tipografia.uiPequeno, color = OdTema.cores.erro.texto)
    }
}

private const val ZOOM_MAXIMO = 8f

/** O mapa com pinça, arrasto e botões de zoom. Sem zoom, um dedo só rola a tela normalmente. */
@Composable
private fun QuadroMapa(desenho: DesenhoMapa?, grade: Boolean, aoMudarGrade: (Boolean) -> Unit) {
    val c = OdTema.cores
    val forma = RoundedCornerShape(OdRaios.painel)
    val densidade = LocalDensity.current
    val alturaTela = with(densidade) { LocalWindowInfo.current.containerSize.height.toDp() }
    var zoom by remember(desenho) { mutableFloatStateOf(1f) }
    var desvio by remember(desenho) { mutableStateOf(Offset.Zero) }
    var tamanho by remember { mutableStateOf(Size.Zero) }
    val mapa = desenho?.mapa
    // Uma cidade grande tem quase mil traços: com o dedo mexendo, o que se move é uma imagem pronta, e os traços voltam,
    // nítidos, quando ele para.
    var mexendo by remember(desenho) { mutableStateOf(false) }
    var rascunho by remember(desenho) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(desenho, tamanho) {
        if (mapa != null && tamanho.width > 0f) rascunho = withContext(geracao) { DesenhoMapa(mapa).rascunho((minOf(tamanho.width, tamanho.height * mapa.largura / mapa.altura) * 1.5f).toInt().coerceIn(1, 2400)) }
    }

    fun escalaBase() = if (mapa == null || tamanho.width <= 0f) 1f else minOf(tamanho.width / mapa.largura, tamanho.height / mapa.altura)
    fun prender(d: Offset, z: Float): Offset {
        if (mapa == null) return Offset.Zero
        val s = escalaBase() * z
        fun eixo(v: Float, lado: Float, quadro: Float) = if (lado <= quadro) (quadro - lado) / 2 else v.coerceIn(quadro - lado, 0f)
        return Offset(eixo(d.x, mapa.largura * s, tamanho.width), eixo(d.y, mapa.altura * s, tamanho.height))
    }
    fun aproximar(fator: Float, em: Offset, arrasto: Offset = Offset.Zero) {
        val de = prender(desvio, zoom)
        val z = (zoom * fator).coerceIn(1f, ZOOM_MAXIMO)
        desvio = prender(em + arrasto - (em - de) * (z / zoom), z)
        zoom = z
    }

    Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val proporcao = if (mapa == null) 1.25f else mapa.altura / mapa.largura.toFloat()
            val altura = minOf(maxWidth * proporcao, maxOf(alturaTela * 0.62f, 220.dp))
            Box(Modifier.fillMaxWidth().height(altura).clip(forma).background(c.superficieSutil).border(OdMedidas.bordaFina, c.borda, forma)) {
                Canvas(
                    Modifier.fillMaxSize()
                        .onSizeChanged { tamanho = it.toSize() }
                        .semantics {
                            if (mapa != null) { contentDescription = "Mapa: ${mapa.pedido.tipo.nome.lowercase()} com ${mapa.locais.size} locais numerados, na lista abaixo"; stateDescription = "Zoom ${(zoom * 100).toInt()}%" }
                        }
                        .pointerInput(desenho) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                try {
                                    do {
                                        val ev = awaitPointerEvent()
                                        val dedos = ev.changes.count { it.pressed }
                                        if (dedos >= 2 || (zoom > 1f && dedos == 1)) {
                                            val arrasto = ev.calculatePan()
                                            val fator = if (dedos >= 2) ev.calculateZoom() else 1f
                                            if (fator != 1f || arrasto != Offset.Zero) { mexendo = true; aproximar(fator, ev.calculateCentroid(useCurrent = false), arrasto) }
                                            ev.changes.forEach { if (it.positionChanged()) it.consume() }
                                        }
                                    } while (ev.changes.any { it.pressed })
                                } finally { mexendo = false }
                            }
                        },
                ) {
                    if (desenho != null && mapa != null) {
                        val s = minOf(size.width / mapa.largura, size.height / mapa.altura) * zoom
                        val o = prender(desvio, zoom)
                        drawIntoCanvas { desenho.desenhar(it.nativeCanvas, o.x, o.y, s, size.width, size.height, grade, minOf(9.dp.toPx(), mapa.largura * s / 36f), rascunho.takeIf { mexendo }) }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            AtChip("Grade", grade, { aoMudarGrade(!grade) })
            Box(Modifier.weight(1f))
            val meio = Offset(tamanho.width / 2, tamanho.height / 2)
            AtBotaoPasso(AtIcones.Minus, "Afastar o mapa", { aproximar(1 / 1.5f, meio) }, habilitado = zoom > 1f)
            Text("${(zoom * 100).toInt()}%", style = OdTema.tipografia.uiMedio, color = c.texto2, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 52.dp))
            AtBotaoPasso(AtIcones.Plus, "Aproximar o mapa", { aproximar(1.5f, meio) }, habilitado = zoom < ZOOM_MAXIMO)
        }
    }
}

@Composable
private fun BotoesImagem(desenho: DesenhoMapa?, grade: Boolean) {
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var trabalhando by remember { mutableStateOf(false) }
    var aviso by remember(desenho) { mutableStateOf<String?>(null) }
    fun fazer(trabalho: () -> Unit, deu: String?, falhou: String) {
        if (trabalhando) return
        trabalhando = true; aviso = null
        escopo.launch {
            val certo = withContext(Dispatchers.IO) { runCatching(trabalho).isSuccess }
            trabalhando = false
            aviso = if (certo) deu else falhou
        }
    }
    val salvar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null && desenho != null) fazer({ contexto.contentResolver.openOutputStream(uri, "wt")!!.use { gravarPng(desenho, grade, it) } }, "Imagem salva.", "Não consegui gravar a imagem. Tente outra pasta.")
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        OdBotao("Salvar imagem", { desenho?.let { salvar.launch(nomeImagem(it)) } }, icone = AtIcones.Photo, habilitado = desenho != null && !trabalhando)
        OdBotao(
            "Compartilhar", { desenho?.let { d -> fazer({ compartilhar(contexto, d, grade) }, null, "Não consegui preparar a imagem.") } },
            icone = AtIcones.Share, habilitado = desenho != null && !trabalhando,
        )
    }
    aviso?.let { AtAjuda(it) }
}

private fun nomeImagem(d: DesenhoMapa) = "${d.mapa.pedido.tipo.name.lowercase()}-${d.mapa.pedido.codigo}.png"

internal fun gravarPng(d: DesenhoMapa, grade: Boolean, saida: OutputStream) {
    // Desenho próprio: os pincéis do que está na tela não podem ser usados por duas linhas ao mesmo tempo.
    val b = DesenhoMapa(d.mapa).imagem(grade)
    try { check(b.compress(Bitmap.CompressFormat.PNG, 100, saida)) } finally { b.recycle() }
}

/** A imagem vai para uma pasta temporária do app, e só o app escolhido pela pessoa recebe a licença de ler. */
private fun compartilhar(contexto: Context, d: DesenhoMapa, grade: Boolean) {
    val pasta = File(contexto.cacheDir, "compartilhar").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
    val arquivo = File(pasta, nomeImagem(d))
    arquivo.outputStream().use { gravarPng(d, grade, it) }
    val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.arquivos", arquivo)
    val envio = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    envio.clipData = ClipData.newRawUri(null, uri)
    contexto.startActivity(Intent.createChooser(envio, null))
}
