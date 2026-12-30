// Gerado por ferramentas/gerar_icones.py (do app, sobre o gerador do Open Design) a partir dos SVG da Tabler Icons (licença MIT). Não edite à mão.
package io.github.andrexagris.assistentetabuleiro.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import io.github.andrexagris.opendesign.OdMedidas

private fun tabler(nome: String, cheio: Boolean, vararg caminhos: String): ImageVector {
    val b = ImageVector.Builder(name = nome, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    for (d in caminhos) {
        if (cheio) b.addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black))
        else b.addPath(
            pathData = addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = OdMedidas.espessuraIcone,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
    }
    return b.build()
}

/** Ícones Tabler do app (os dos componentes estão em OdIcones). Use com Icon(AtIcones.Dice, contentDescription = null): a cor vem do LocalContentColor. */
object AtIcones {
    val Abc: ImageVector by lazy { tabler("abc", false, "M3 16v-6a2 2 0 1 1 4 0v6", "M3 13h4", "M10 8v6a2 2 0 1 0 4 0v-1a2 2 0 1 0 -4 0v1", "M20.732 12a2 2 0 0 0 -3.732 1v1a2 2 0 0 0 3.726 1.01") }
    val AlphabetLatin: ImageVector by lazy { tabler("alphabet-latin", false, "M6 10h2a2 2 0 0 1 2 2v5h-3a2 2 0 1 1 0 -4h3", "M14 7v10", "M14 12a2 2 0 0 1 2 -2h1a2 2 0 0 1 2 2v3a2 2 0 0 1 -2 2h-1a2 2 0 0 1 -2 -2l0 -3") }
    val Anchor: ImageVector by lazy { tabler("anchor", false, "M12 9v12m-8 -8a8 8 0 0 0 16 0m1 0h-2m-14 0h-2", "M9 6a3 3 0 1 0 6 0a3 3 0 1 0 -6 0") }
    val ArrowBackUp: ImageVector by lazy { tabler("arrow-back-up", false, "M9 14l-4 -4l4 -4", "M5 10h11a4 4 0 1 1 0 8h-1") }
    val ArrowsDownUp: ImageVector by lazy { tabler("arrows-down-up", false, "M17 3l0 18", "M10 18l-3 3l-3 -3", "M7 21l0 -18", "M20 6l-3 -3l-3 3") }
    val ArrowsExchange: ImageVector by lazy { tabler("arrows-exchange", false, "M7 10h14l-4 -4", "M17 14h-14l4 4") }
    val ArrowsShuffle: ImageVector by lazy { tabler("arrows-shuffle", false, "M18 4l3 3l-3 3", "M18 20l3 -3l-3 -3", "M3 7h3a5 5 0 0 1 5 5a5 5 0 0 0 5 5h5", "M21 7h-5a4.978 4.978 0 0 0 -3 1m-4 8a4.984 4.984 0 0 1 -3 1h-3") }
    val Beach: ImageVector by lazy { tabler("beach", false, "M17.553 16.75a7.5 7.5 0 0 0 -10.606 0", "M18 3.804a6 6 0 0 0 -8.196 2.196l10.392 6a6 6 0 0 0 -2.196 -8.196", "M16.732 10c1.658 -2.87 2.225 -5.644 1.268 -6.196c-.957 -.552 -3.075 1.326 -4.732 4.196", "M15 9l-3 5.196", "M3 19.25a2.4 2.4 0 0 1 1 -.25a2.4 2.4 0 0 1 2 1a2.4 2.4 0 0 0 2 1a2.4 2.4 0 0 0 2 -1a2.4 2.4 0 0 1 2 -1a2.4 2.4 0 0 1 2 1a2.4 2.4 0 0 0 2 1a2.4 2.4 0 0 0 2 -1a2.4 2.4 0 0 1 2 -1a2.4 2.4 0 0 1 1 .25") }
    val Bell: ImageVector by lazy { tabler("bell", false, "M10 5a2 2 0 1 1 4 0a7 7 0 0 1 4 6v3a4 4 0 0 0 2 3h-16a4 4 0 0 0 2 -3v-3a7 7 0 0 1 4 -6", "M9 17v1a3 3 0 0 0 6 0v-1") }
    val Bolt: ImageVector by lazy { tabler("bolt", false, "M13 3l0 7l6 0l-8 11l0 -7l-6 0l8 -11") }
    val Brush: ImageVector by lazy { tabler("brush", false, "M3 21v-4a4 4 0 1 1 4 4h-4", "M21 3a16 16 0 0 0 -12.8 10.2", "M21 3a16 16 0 0 1 -10.2 12.8", "M10.6 9a9 9 0 0 1 4.4 4.4") }
    val BuildingArch: ImageVector by lazy { tabler("building-arch", false, "M3 21l18 0", "M4 21v-15a2 2 0 0 1 2 -2h12a2 2 0 0 1 2 2v15", "M9 21v-8a3 3 0 0 1 6 0v8") }
    val BuildingBank: ImageVector by lazy { tabler("building-bank", false, "M3 21l18 0", "M3 10l18 0", "M5 6l7 -3l7 3", "M4 10l0 11", "M20 10l0 11", "M8 14l0 3", "M12 14l0 3", "M16 14l0 3") }
    val BuildingCastle: ImageVector by lazy { tabler("building-castle", false, "M15 19v-2a3 3 0 0 0 -6 0v2a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1v-14h4v3h3v-3h4v3h3v-3h4v14a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1", "M3 11l18 0") }
    val BuildingCottage: ImageVector by lazy { tabler("building-cottage", false, "M3 21l18 0", "M4 21v-11l2.5 -4.5l5.5 -2.5l5.5 2.5l2.5 4.5v11", "M10 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M9 21v-5a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v5") }
    val BuildingMonument: ImageVector by lazy { tabler("building-monument", false, "M8 18l2 -13l2 -2l2 2l2 13", "M5 21v-3h14v3", "M3 21l18 0") }
    val BuildingSkyscraper: ImageVector by lazy { tabler("building-skyscraper", false, "M3 21l18 0", "M5 21v-14l8 -4v18", "M19 21v-10l-6 -4", "M9 9l0 .01", "M9 12l0 .01", "M9 15l0 .01", "M9 18l0 .01") }
    val BuildingStore: ImageVector by lazy { tabler("building-store", false, "M3 21l18 0", "M3 7v1a3 3 0 0 0 6 0v-1m0 1a3 3 0 0 0 6 0v-1m0 1a3 3 0 0 0 6 0v-1h-18l2 -4h14l2 4", "M5 21l0 -10.15", "M19 21l0 -10.15", "M9 21v-4a2 2 0 0 1 2 -2h2a2 2 0 0 1 2 2v4") }
    val Calculator: ImageVector by lazy { tabler("calculator", false, "M4 5a2 2 0 0 1 2 -2h12a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2l0 -14", "M8 8a1 1 0 0 1 1 -1h6a1 1 0 0 1 1 1v1a1 1 0 0 1 -1 1h-6a1 1 0 0 1 -1 -1l0 -1", "M8 14l0 .01", "M12 14l0 .01", "M16 14l0 .01", "M8 17l0 .01", "M12 17l0 .01", "M16 17l0 .01") }
    val Calendar: ImageVector by lazy { tabler("calendar", false, "M4 7a2 2 0 0 1 2 -2h12a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-12", "M16 3v4", "M8 3v4", "M4 11h16", "M11 15h1", "M12 15v3") }
    val Cards: ImageVector by lazy { tabler("cards", false, "M3.604 7.197l7.138 -3.109a.96 .96 0 0 1 1.27 .527l4.924 11.902a1 1 0 0 1 -.514 1.304l-7.137 3.109a.96 .96 0 0 1 -1.271 -.527l-4.924 -11.903a1 1 0 0 1 .514 -1.304l0 .001", "M15 4h1a1 1 0 0 1 1 1v3.5", "M20 6c.264 .112 .52 .217 .768 .315a1 1 0 0 1 .53 1.311l-2.298 5.374") }
    val ChartPie: ImageVector by lazy { tabler("chart-pie", false, "M10 3.2a9 9 0 1 0 10.8 10.8a1 1 0 0 0 -1 -1h-6.8a2 2 0 0 1 -2 -2v-7a.9 .9 0 0 0 -1 -.8", "M15 3.5a9 9 0 0 1 5.5 5.5h-4.5a1 1 0 0 1 -1 -1v-4.5") }
    val Checkbox: ImageVector by lazy { tabler("checkbox", false, "M9 11l3 3l8 -8", "M20 12v6a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2h9") }
    val ChevronDown: ImageVector by lazy { tabler("chevron-down", false, "M6 9l6 6l6 -6") }
    val ChevronUp: ImageVector by lazy { tabler("chevron-up", false, "M6 15l6 -6l6 6") }
    val CircleDot: ImageVector by lazy { tabler("circle-dot", false, "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0") }
    val Clock: ImageVector by lazy { tabler("clock", false, "M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0", "M12 7v5l3 3") }
    val CloudStorm: ImageVector by lazy { tabler("cloud-storm", false, "M7 18a4.6 4.4 0 0 1 0 -9a5 4.5 0 0 1 11 2h1a3.5 3.5 0 0 1 0 7h-1", "M13 14l-2 4l3 0l-2 4") }
    val Coin: ImageVector by lazy { tabler("coin", false, "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", "M14.8 9a2 2 0 0 0 -1.8 -1h-2a2 2 0 1 0 0 4h2a2 2 0 1 1 0 4h-2a2 2 0 0 1 -1.8 -1", "M12 7v10") }
    val Compass: ImageVector by lazy { tabler("compass", false, "M8 16l2 -6l6 -2l-2 6l-6 2", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", "M12 3l0 2", "M12 19l0 2", "M3 12l2 0", "M19 12l2 0") }
    val Copy: ImageVector by lazy { tabler("copy", false, "M7 9.667a2.667 2.667 0 0 1 2.667 -2.667h8.666a2.667 2.667 0 0 1 2.667 2.667v8.666a2.667 2.667 0 0 1 -2.667 2.667h-8.666a2.667 2.667 0 0 1 -2.667 -2.667l0 -8.666", "M4.012 16.737a2.005 2.005 0 0 1 -1.012 -1.737v-10c0 -1.1 .9 -2 2 -2h10c.75 0 1.158 .385 1.5 1") }
    val Crown: ImageVector by lazy { tabler("crown", false, "M12 6l4 6l5 -4l-2 10h-14l-2 -10l5 4l4 -6") }
    val DeviceMobile: ImageVector by lazy { tabler("device-mobile", false, "M6 5a2 2 0 0 1 2 -2h8a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-14", "M11 4h2", "M12 17v.01") }
    val Diamond: ImageVector by lazy { tabler("diamond", false, "M6 5h12l3 5l-8.5 9.5a.7 .7 0 0 1 -1 0l-8.5 -9.5l3 -5", "M10 12l-2 -2.2l.6 -1") }
    val Dice5: ImageVector by lazy { tabler("dice-5", false, "M3 5a2 2 0 0 1 2 -2h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14", "M8 8.5a.5 .5 0 1 0 1 0a.5 .5 0 1 0 -1 0", "M15 8.5a.5 .5 0 1 0 1 0a.5 .5 0 1 0 -1 0", "M15 15.5a.5 .5 0 1 0 1 0a.5 .5 0 1 0 -1 0", "M8 15.5a.5 .5 0 1 0 1 0a.5 .5 0 1 0 -1 0", "M11.5 12a.5 .5 0 1 0 1 0a.5 .5 0 1 0 -1 0") }
    val Droplet: ImageVector by lazy { tabler("droplet", false, "M7.502 19.423c2.602 2.105 6.395 2.105 8.996 0c2.602 -2.105 3.262 -5.708 1.566 -8.546l-4.89 -7.26c-.42 -.625 -1.287 -.803 -1.936 -.397a1.376 1.376 0 0 0 -.41 .397l-4.893 7.26c-1.695 2.838 -1.035 6.441 1.567 8.546") }
    val Eraser: ImageVector by lazy { tabler("eraser", false, "M19 20h-10.5l-4.21 -4.3a1 1 0 0 1 0 -1.41l10 -10a1 1 0 0 1 1.41 0l5 5a1 1 0 0 1 0 1.41l-9.2 9.3", "M18 13.3l-6.3 -6.3") }
    val FileExport: ImageVector by lazy { tabler("file-export", false, "M14 3v4a1 1 0 0 0 1 1h4", "M11.5 21h-4.5a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2h7l5 5v5m-5 6h7m-3 -3l3 3l-3 3") }
    val FileImport: ImageVector by lazy { tabler("file-import", false, "M14 3v4a1 1 0 0 0 1 1h4", "M5 13v-8a2 2 0 0 1 2 -2h7l5 5v11a2 2 0 0 1 -2 2h-5.5m-9.5 -2h7m-3 -3l3 3l-3 3") }
    val Fingerprint: ImageVector by lazy { tabler("fingerprint", false, "M18.9 7a8 8 0 0 1 1.1 5v1a6 6 0 0 0 .8 3", "M8 11a4 4 0 0 1 8 0v1a10 10 0 0 0 2 6", "M12 11v2a14 14 0 0 0 2.5 8", "M8 15a18 18 0 0 0 1.8 6", "M4.9 19a22 22 0 0 1 -.9 -7v-1a8 8 0 0 1 12 -6.95") }
    val Flag: ImageVector by lazy { tabler("flag", false, "M5 5a5 5 0 0 1 7 0a5 5 0 0 0 7 0v9a5 5 0 0 1 -7 0a5 5 0 0 0 -7 0v-9", "M5 21v-7") }
    val Flask: ImageVector by lazy { tabler("flask", false, "M9 3l6 0", "M10 9l4 0", "M10 3v6l-4 11a.7 .7 0 0 0 .5 1h11a.7 .7 0 0 0 .5 -1l-4 -11v-6") }
    val Geometry: ImageVector by lazy { tabler("geometry", false, "M7 21l4 -12m2 0l1.48 4.439m.949 2.847l1.571 4.714", "M10 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M4 12c1.526 2.955 4.588 5 8 5c3.41 0 6.473 -2.048 8 -5", "M12 5v-2") }
    val HandFinger: ImageVector by lazy { tabler("hand-finger", false, "M8 13v-8.5a1.5 1.5 0 0 1 3 0v7.5", "M11 11.5v-2a1.5 1.5 0 1 1 3 0v2.5", "M14 10.5a1.5 1.5 0 0 1 3 0v1.5", "M17 11.5a1.5 1.5 0 0 1 3 0v4.5a6 6 0 0 1 -6 6h-2h.208a6 6 0 0 1 -5.012 -2.7a69.74 69.74 0 0 1 -.196 -.3c-.312 -.479 -1.407 -2.388 -3.286 -5.728a1.5 1.5 0 0 1 .536 -2.022a1.867 1.867 0 0 1 2.28 .28l1.47 1.47") }
    val Heart: ImageVector by lazy { tabler("heart", false, "M19.5 12.572l-7.5 7.428l-7.5 -7.428a5 5 0 1 1 7.5 -6.566a5 5 0 1 1 7.5 6.572") }
    val Hexagon: ImageVector by lazy { tabler("hexagon", false, "M19.875 6.27a2.225 2.225 0 0 1 1.125 1.948v7.284c0 .809 -.443 1.555 -1.158 1.948l-6.75 4.27a2.269 2.269 0 0 1 -2.184 0l-6.75 -4.27a2.225 2.225 0 0 1 -1.158 -1.948v-7.285c0 -.809 .443 -1.554 1.158 -1.947l6.75 -3.98a2.33 2.33 0 0 1 2.25 0l6.75 3.98h-.033") }
    val Hourglass: ImageVector by lazy { tabler("hourglass", false, "M6.5 7h11", "M6.5 17h11", "M6 20v-2a6 6 0 1 1 12 0v2a1 1 0 0 1 -1 1h-10a1 1 0 0 1 -1 -1", "M6 4v2a6 6 0 1 0 12 0v-2a1 1 0 0 0 -1 -1h-10a1 1 0 0 0 -1 1") }
    val Leaf: ImageVector by lazy { tabler("leaf", false, "M5 21c.5 -4.5 2.5 -8 7 -10", "M9 18c6.218 0 10.5 -3.288 11 -12v-2h-4.014c-9 0 -11.986 4 -12 9c0 1 0 3 2 5h3l.014 0") }
    val List: ImageVector by lazy { tabler("list", false, "M9 6l11 0", "M9 12l11 0", "M9 18l11 0", "M5 6l0 .01", "M5 12l0 .01", "M5 18l0 .01") }
    val Menu2: ImageVector by lazy { tabler("menu-2", false, "M4 6l16 0", "M4 12l16 0", "M4 18l16 0") }
    val Minus: ImageVector by lazy { tabler("minus", false, "M5 12l14 0") }
    val Moon: ImageVector by lazy { tabler("moon", false, "M12 3c.132 0 .263 0 .393 0a7.5 7.5 0 0 0 7.92 12.446a9 9 0 1 1 -8.313 -12.454l0 .008") }
    val Mountain: ImageVector by lazy { tabler("mountain", false, "M3 20h18l-6.921 -14.612a2.3 2.3 0 0 0 -4.158 0l-6.921 14.612", "M7.5 11l2 2.5l2.5 -2.5l2 3l2.5 -2") }
    val Notes: ImageVector by lazy { tabler("notes", false, "M5 5a2 2 0 0 1 2 -2h10a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2l0 -14", "M9 7l6 0", "M9 11l6 0", "M9 15l4 0") }
    val Numbers: ImageVector by lazy { tabler("numbers", false, "M8 10v-7l-2 2", "M6 16a2 2 0 1 1 4 0c0 .591 -.601 1.46 -1 2l-3 3h4", "M15 14a2 2 0 1 0 2 -2a2 2 0 1 0 -2 -2", "M6.5 10h3") }
    val Palette: ImageVector by lazy { tabler("palette", false, "M12 21a9 9 0 0 1 0 -18c4.97 0 9 3.582 9 8c0 1.06 -.474 2.078 -1.318 2.828c-.844 .75 -1.989 1.172 -3.182 1.172h-2.5a2 2 0 0 0 -1 3.75a1.3 1.3 0 0 1 -1 2.25", "M7.5 10.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M11.5 7.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M15.5 10.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0") }
    val Pencil: ImageVector by lazy { tabler("pencil", false, "M4 20h4l10.5 -10.5a2.828 2.828 0 1 0 -4 -4l-10.5 10.5v4", "M13.5 6.5l4 4") }
    val Photo: ImageVector by lazy { tabler("photo", false, "M15 8h.01", "M3 6a3 3 0 0 1 3 -3h12a3 3 0 0 1 3 3v12a3 3 0 0 1 -3 3h-12a3 3 0 0 1 -3 -3v-12", "M3 16l5 -5c.928 -.893 2.072 -.893 3 0l5 5", "M14 14l1 -1c.928 -.893 2.072 -.893 3 0l3 3") }
    val PlayCard: ImageVector by lazy { tabler("play-card", false, "M19 5v14a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2h10a2 2 0 0 1 2 2", "M8 6h.01", "M16 18h.01", "M12 16l-3 -4l3 -4l3 4l-3 4") }
    val Plus: ImageVector by lazy { tabler("plus", false, "M12 5l0 14", "M5 12l14 0") }
    val ReceiptTax: ImageVector by lazy { tabler("receipt-tax", false, "M9 14l6 -6", "M9 8.5a.5 .5 0 1 0 1 0a.5 .5 0 1 0 -1 0", "M14 13.5a.5 .5 0 1 0 1 0a.5 .5 0 1 0 -1 0", "M5 21v-16a2 2 0 0 1 2 -2h10a2 2 0 0 1 2 2v16l-3 -2l-2 2l-2 -2l-2 2l-2 -2l-3 2") }
    val Refresh: ImageVector by lazy { tabler("refresh", false, "M20 11a8.1 8.1 0 0 0 -15.5 -2m-.5 -4v4h4", "M4 13a8.1 8.1 0 0 0 15.5 2m.5 4v-4h-4") }
    val Scoreboard: ImageVector by lazy { tabler("scoreboard", false, "M3 7a2 2 0 0 1 2 -2h14a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-10", "M12 5v2", "M12 10v1", "M12 14v1", "M12 18v1", "M7 3v2", "M17 3v2", "M15 10.5v3a1.5 1.5 0 0 0 3 0v-3a1.5 1.5 0 0 0 -3 0", "M6 9h1.5a1.5 1.5 0 0 1 0 3h-.5h.5a1.5 1.5 0 0 1 0 3h-1.5") }
    val Script: ImageVector by lazy { tabler("script", false, "M17 20h-11a3 3 0 0 1 0 -6h11a3 3 0 0 0 0 6h1a3 3 0 0 0 3 -3v-11a2 2 0 0 0 -2 -2h-10a2 2 0 0 0 -2 2v8") }
    val Search: ImageVector by lazy { tabler("search", false, "M3 10a7 7 0 1 0 14 0a7 7 0 1 0 -14 0", "M21 21l-6 -6") }
    val Settings: ImageVector by lazy { tabler("settings", false, "M10.325 4.317c.426 -1.756 2.924 -1.756 3.35 0a1.724 1.724 0 0 0 2.573 1.066c1.543 -.94 3.31 .826 2.37 2.37a1.724 1.724 0 0 0 1.065 2.572c1.756 .426 1.756 2.924 0 3.35a1.724 1.724 0 0 0 -1.066 2.573c.94 1.543 -.826 3.31 -2.37 2.37a1.724 1.724 0 0 0 -2.572 1.065c-.426 1.756 -2.924 1.756 -3.35 0a1.724 1.724 0 0 0 -2.573 -1.066c-1.543 .94 -3.31 -.826 -2.37 -2.37a1.724 1.724 0 0 0 -1.065 -2.572c-1.756 -.426 -1.756 -2.924 0 -3.35a1.724 1.724 0 0 0 1.066 -2.573c-.94 -1.543 .826 -3.31 2.37 -2.37c1 .608 2.296 .07 2.572 -1.065", "M9 12a3 3 0 1 0 6 0a3 3 0 0 0 -6 0") }
    val Share: ImageVector by lazy { tabler("share", false, "M3 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M15 6a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M15 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M8.7 10.7l6.6 -3.4", "M8.7 13.3l6.6 3.4") }
    val Shield: ImageVector by lazy { tabler("shield", false, "M12 3a12 12 0 0 0 8.5 3a12 12 0 0 1 -8.5 15a12 12 0 0 1 -8.5 -15a12 12 0 0 0 8.5 -3") }
    val Ship: ImageVector by lazy { tabler("ship", false, "M2 20a2.4 2.4 0 0 0 2 1a2.4 2.4 0 0 0 2 -1a2.4 2.4 0 0 1 2 -1a2.4 2.4 0 0 1 2 1a2.4 2.4 0 0 0 2 1a2.4 2.4 0 0 0 2 -1a2.4 2.4 0 0 1 2 -1a2.4 2.4 0 0 1 2 1a2.4 2.4 0 0 0 2 1a2.4 2.4 0 0 0 2 -1", "M4 18l-1 -5h18l-2 4", "M5 13v-6h8l4 6", "M7 7v-4h-1") }
    val Skull: ImageVector by lazy { tabler("skull", false, "M12 4c4.418 0 8 3.358 8 7.5c0 1.901 -.755 3.637 -2 4.96l0 2.54a1 1 0 0 1 -1 1h-10a1 1 0 0 1 -1 -1v-2.54c-1.245 -1.322 -2 -3.058 -2 -4.96c0 -4.142 3.582 -7.5 8 -7.5", "M10 17v3", "M14 17v3", "M8 11a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M14 11a1 1 0 1 0 2 0a1 1 0 1 0 -2 0") }
    val Sparkles: ImageVector by lazy { tabler("sparkles", false, "M16 18a2 2 0 0 1 2 2a2 2 0 0 1 2 -2a2 2 0 0 1 -2 -2a2 2 0 0 1 -2 2m0 -12a2 2 0 0 1 2 2a2 2 0 0 1 2 -2a2 2 0 0 1 -2 -2a2 2 0 0 1 -2 2m-7 12a6 6 0 0 1 6 -6a6 6 0 0 1 -6 -6a6 6 0 0 1 -6 6a6 6 0 0 1 6 6") }
    val Star: ImageVector by lazy { tabler("star", false, "M12 17.75l-6.172 3.245l1.179 -6.873l-5 -4.867l6.9 -1l3.086 -6.253l3.086 6.253l6.9 1l-5 4.867l1.179 6.873l-6.158 -3.245") }
    val StarFilled: ImageVector by lazy { tabler("star-filled", true, "M8.243 7.34l-6.38 .925l-.113 .023a1 1 0 0 0 -.44 1.684l4.622 4.499l-1.09 6.355l-.013 .11a1 1 0 0 0 1.464 .944l5.706 -3l5.693 3l.1 .046a1 1 0 0 0 1.352 -1.1l-1.091 -6.355l4.624 -4.5l.078 -.085a1 1 0 0 0 -.633 -1.62l-6.38 -.926l-2.852 -5.78a1 1 0 0 0 -1.794 0l-2.853 5.78z") }
    val Sun: ImageVector by lazy { tabler("sun", false, "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0", "M3 12h1m8 -9v1m8 8h1m-9 8v1m-6.4 -15.4l.7 .7m12.1 -.7l-.7 .7m0 11.4l.7 .7m-12.1 -.7l-.7 .7") }
    val Sword: ImageVector by lazy { tabler("sword", false, "M20 4v5l-9 7l-4 4l-3 -3l4 -4l7 -9l5 0", "M6.5 11.5l6 6") }
    val Table: ImageVector by lazy { tabler("table", false, "M3 5a2 2 0 0 1 2 -2h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14", "M3 10h18", "M10 3v18") }
    val Tool: ImageVector by lazy { tabler("tool", false, "M7 10h3v-3l-3.5 -3.5a6 6 0 0 1 8 8l6 6a2 2 0 0 1 -3 3l-6 -6a6 6 0 0 1 -8 -8l3.5 3.5") }
    val Trophy: ImageVector by lazy { tabler("trophy", false, "M8 21l8 0", "M12 17l0 4", "M7 4l10 0", "M17 4v8a5 5 0 0 1 -10 0v-8", "M3 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M17 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0") }
    val User: ImageVector by lazy { tabler("user", false, "M8 7a4 4 0 1 0 8 0a4 4 0 0 0 -8 0", "M6 21v-2a4 4 0 0 1 4 -4h4a4 4 0 0 1 4 4v2") }
    val Users: ImageVector by lazy { tabler("users", false, "M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0", "M3 21v-2a4 4 0 0 1 4 -4h4a4 4 0 0 1 4 4v2", "M16 3.13a4 4 0 0 1 0 7.75", "M21 21v-2a4 4 0 0 0 -3 -3.85") }
    val UsersGroup: ImageVector by lazy { tabler("users-group", false, "M10 13a2 2 0 1 0 4 0a2 2 0 0 0 -4 0", "M8 21v-1a2 2 0 0 1 2 -2h4a2 2 0 0 1 2 2v1", "M15 5a2 2 0 1 0 4 0a2 2 0 0 0 -4 0", "M17 10h2a2 2 0 0 1 2 2v1", "M5 5a2 2 0 1 0 4 0a2 2 0 0 0 -4 0", "M3 13v-1a2 2 0 0 1 2 -2h2") }
    val Wall: ImageVector by lazy { tabler("wall", false, "M4 6a2 2 0 0 1 2 -2h12a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2l0 -12", "M4 8h16", "M20 12h-16", "M4 16h16", "M9 4v4", "M14 8v4", "M8 12v4", "M16 12v4", "M11 16v4") }
    val World: ImageVector by lazy { tabler("world", false, "M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0", "M3.6 9h16.8", "M3.6 15h16.8", "M11.5 3a17 17 0 0 0 0 18", "M12.5 3a17 17 0 0 1 0 18") }
}
