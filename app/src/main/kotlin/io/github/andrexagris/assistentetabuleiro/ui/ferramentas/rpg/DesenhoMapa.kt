package io.github.andrexagris.assistentetabuleiro.ui.ferramentas.rpg

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Area
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Disco
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Linha
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Mapa
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Ponto
import io.github.andrexagris.assistentetabuleiro.logica.rpg.Tinta

/** O mapa é um papel claro, igual na tela e na imagem salva, para dar para imprimir. */
private fun tom(t: Tinta): Int = when (t) {
    Tinta.Rocha -> 0xFFB9AC97
    Tinta.Chao -> 0xFFF7F1E3
    Tinta.Parede -> 0xFF3A322B
    Tinta.Agua -> 0xFF9CC4D3
    Tinta.Margem -> 0xFF5D8799
    Tinta.Mato -> 0xFFE3E6C9
    Tinta.Copa -> 0xFFA3B981
    Tinta.Tronco -> 0xFFB08B62
    Tinta.Caminho -> 0xFFF3E7CB
    Tinta.Telhado -> 0xFFD3B08C
    Tinta.TelhadoEspecial -> 0xFFC4694A
    Tinta.Contorno -> 0xFF5A4A3C
    Tinta.Praca -> 0xFFE4D3B0
    Tinta.Muralha -> 0xFFA9A39A
}.toInt()

/** Desenha um [mapa]: na tela, com zoom, e no PNG. Os caminhos são montados uma vez só. */
internal class DesenhoMapa(val mapa: Mapa) {
    private class Peca(val caminho: Path, val limites: RectF, val tinta: Tinta?, val contorno: Tinta?, val espessura: Float)

    private val pecas = mapa.tracos.map { t ->
        val c = Path()
        fun linha(p: List<Ponto>) = p.forEachIndexed { i, q -> if (i == 0) c.moveTo(q.x.toFloat(), q.y.toFloat()) else c.lineTo(q.x.toFloat(), q.y.toFloat()) }
        val p = when (t) {
            is Area -> { t.aneis.forEach { linha(it); c.close() }; c.fillType = Path.FillType.EVEN_ODD; Triple(t.tinta, t.contorno, t.espessura) }
            is Linha -> { linha(t.pontos); Triple(null, t.tinta, t.espessura) }
            is Disco -> { c.addCircle(t.centro.x.toFloat(), t.centro.y.toFloat(), t.raio.toFloat(), Path.Direction.CW); Triple(t.tinta, t.contorno, t.espessura) }
        }
        val l = RectF().also { c.computeBounds(it, true) }.apply { inset(-p.third.toFloat(), -p.third.toFloat()) }
        Peca(c, l, p.first, p.second, p.third.toFloat())
    }
    private val cheio = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val traco = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val esticar = Paint(Paint.FILTER_BITMAP_FLAG)
    private val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }

    /**
     * [escala]: pixels por unidade do mapa; [x] e [y]: onde fica o canto dele; [raio]: dos círculos numerados, em pixels.
     * [pronto]: o mapa já desenhado ([rascunho]), usado no lugar das centenas de traços enquanto o dedo mexe.
     */
    fun desenhar(c: Canvas, x: Float, y: Float, escala: Float, largura: Float, altura: Float, grade: Boolean, raio: Float, pronto: Bitmap? = null) {
        c.withTranslation(x, y) {
            c.scale(escala, escala)
            c.clipRect(0f, 0f, mapa.largura.toFloat(), mapa.altura.toFloat())
            val visto = RectF(-x / escala, -y / escala, (largura - x) / escala, (altura - y) / escala)
            if (pronto != null) c.drawBitmap(pronto, null, RectF(0f, 0f, mapa.largura.toFloat(), mapa.altura.toFloat()), esticar)
            else pecas.forEach { p ->
                if (!RectF.intersects(p.limites, visto)) return@forEach
                pintar(c, p)
            }
            if (grade) {
                traco.color = 0x55402F20; traco.strokeWidth = 1.2f / escala
                for (i in 0..mapa.largura step mapa.grade) c.drawLine(i.toFloat(), 0f, i.toFloat(), mapa.altura.toFloat(), traco)
                for (j in 0..mapa.altura step mapa.grade) c.drawLine(0f, j.toFloat(), mapa.largura.toFloat(), j.toFloat(), traco)
            }
        }
        mapa.locais.forEach { l -> numero(c, l.numero, x + l.em.x.toFloat() * escala, y + l.em.y.toFloat() * escala, raio) }
    }

    fun numero(c: Canvas, n: Int, x: Float, y: Float, raio: Float) {
        cheio.color = 0xFF2B241E.toInt(); c.drawCircle(x, y, raio, cheio)
        traco.color = 0xFFF7F1E3.toInt(); traco.strokeWidth = raio * 0.16f; c.drawCircle(x, y, raio * 0.92f, traco)
        texto.color = 0xFFFFFFFF.toInt(); texto.textAlign = Paint.Align.CENTER; texto.textSize = raio * (if (n > 9) 1.05f else 1.25f)
        c.drawText(n.toString(), x, y - (texto.ascent() + texto.descent()) / 2, texto)
    }

    /** Só os traços, com [largura] pixels. */
    fun rascunho(largura: Int): Bitmap {
        val escala = largura.toFloat() / mapa.largura
        val b = createBitmap(largura, (mapa.altura * escala).toInt())
        val c = Canvas(b); c.scale(escala, escala)
        pecas.forEach { p -> pintar(c, p) }
        return b
    }

    private fun pintar(c: Canvas, p: Peca) {
        if (p.tinta != null) { cheio.color = tom(p.tinta); c.drawPath(p.caminho, cheio) }
        if (p.contorno != null) { traco.color = tom(p.contorno); traco.strokeWidth = p.espessura; c.drawPath(p.caminho, traco) }
    }

    /** A imagem para guardar ou mandar: o mapa e, embaixo, o título, o código e a legenda. */
    fun imagem(grade: Boolean): Bitmap {
        val largura = LARGURA_IMAGEM
        val escala = largura.toFloat() / mapa.largura
        val corpo = mapa.altura * escala
        val letra = largura / 46f; val margem = largura / 30f; val linha = letra * 2f
        val colunas = 2
        val linhas = (mapa.locais.size + colunas - 1) / colunas
        val b = createBitmap(largura, (corpo + margem * 2 + letra * 2.4f + linhas * linha).toInt())
        val c = Canvas(b)
        c.drawColor(tom(Tinta.Chao))
        desenhar(c, 0f, 0f, escala, largura.toFloat(), corpo, grade, largura / 62f)
        texto.color = tom(Tinta.Parede); texto.textAlign = Paint.Align.LEFT; texto.textSize = letra * 1.2f
        var y = corpo + margem + letra
        c.drawText(mapa.pedido.tipo.nome, margem, y, texto)
        texto.textAlign = Paint.Align.RIGHT; texto.textSize = letra
        c.drawText("Código ${mapa.pedido.codigo}", largura - margem, y, texto)
        y += letra * 1.9f
        mapa.locais.forEachIndexed { i, l ->
            val cx = margem + (i / linhas) * (largura - margem) / colunas; val cy = y + (i % linhas) * linha
            numero(c, l.numero, cx + letra * 0.8f, cy, letra * 0.8f)
            texto.color = tom(Tinta.Parede); texto.textAlign = Paint.Align.LEFT; texto.textSize = letra
            c.drawText(l.nome, cx + letra * 2.2f, cy - (texto.ascent() + texto.descent()) / 2, texto)
        }
        return b
    }

    companion object { const val LARGURA_IMAGEM = 1800 }
}
