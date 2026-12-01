"""Gera as cartas francesas do app a partir da folha CC0 do Wikimedia Commons.

Fonte: "English pattern playing cards deck PLUS CC0.svg" (Dmitry Fomin, com coringas e versos de Linux_dr), CC0.
https://commons.wikimedia.org/wiki/File:English_pattern_playing_cards_deck_PLUS_CC0.svg

A folha tem 4 linhas de naipes (espadas, copas, ouros, paus; Ás a Rei) e uma linha de extras (coringa preto e branco,
coringa colorido, versos). Cada carta é recortada pelo fundo verde, ganha cantos transparentes e vira WebP.

Uso (precisa de cairosvg e Pillow):  python ferramentas/gerar_cartas_francesas.py [folha.svg]
Sem o arquivo, baixa a folha do Commons (7,7 MB) para build/arte/, fora do git.
"""
import io
import pathlib
import sys
import urllib.request

import cairosvg
from PIL import Image, ImageDraw

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "app/src/main/assets/cartas/frances"
FOLHA = RAIZ / "build/arte/cartas-francesas-fomin-cc0.svg"
URL = "https://upload.wikimedia.org/wikipedia/commons/b/b0/English_pattern_playing_cards_deck_PLUS_CC0.svg"
NAIPES = ["espadas", "copas", "ouros", "paus"]
LARGURA = 480


def faixas(cheio, minimo):
    """Intervalos contínuos de True com pelo menos [minimo] de comprimento."""
    r, ini = [], None
    for i, v in enumerate(cheio + [False]):
        if v and ini is None:
            ini = i
        elif not v and ini is not None:
            if i - ini >= minimo:
                r.append((ini, i))
            ini = None
    return r


def verde(p):
    r, g, b = p[:3]
    return g > 140 and r < 120 and b < 120


def main():
    origem = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else FOLHA
    if not origem.exists():
        origem.parent.mkdir(parents=True, exist_ok=True)
        req = urllib.request.Request(URL, headers={"User-Agent": "AssistenteTabuleiro-build/1.0"})
        origem.write_bytes(urllib.request.urlopen(req, timeout=120).read())
    png = cairosvg.svg2png(url=str(origem), output_width=13 * 640)
    folha = Image.open(io.BytesIO(png)).convert("RGBA")
    w, h = folha.size
    px = folha.load()
    # Linhas e colunas com carta: onde menos da metade dos pixels é o verde do fundo.
    pequena = folha.resize((w // 8, h // 8))
    sp = pequena.load()
    linhas = faixas([sum(not verde(sp[x, y]) for x in range(pequena.width)) > pequena.width * 0.3 for y in range(pequena.height)], 20)
    assert len(linhas) == 5, linhas
    SAIDA.mkdir(parents=True, exist_ok=True)
    for f in SAIDA.glob("*.webp"):
        f.unlink()
    for li, (y0, y1) in enumerate(linhas):
        cols = faixas([any(not verde(sp[x, y]) for y in range(y0, y1)) for x in range(pequena.width)], 20)
        for ci, (x0, x1) in enumerate(cols):
            if li < 4:
                nome = f"{NAIPES[li]}_{ci + 1:02d}"
            else:
                nome = {1: "coringa_preto", 2: "coringa_colorido", 4: "verso"}.get(ci)
                if nome is None:
                    continue
            # Recorte com margem e ajuste fino pelo verde na resolução cheia.
            X0, X1, Y0, Y1 = x0 * 8 - 8, x1 * 8 + 8, y0 * 8 - 8, y1 * 8 + 8
            carta = folha.crop((X0, Y0, X1, Y1))
            cp = carta.load()
            xs = [x for x in range(carta.width) if not verde(cp[x, carta.height // 2])]
            ys = [y for y in range(carta.height) if not verde(cp[carta.width // 2, y])]
            carta = carta.crop((xs[0] + 3, ys[0] + 3, xs[-1] - 2, ys[-1] - 2))
            # Cantos arredondados transparentes (o verde da folha some).
            raio = int(carta.width * 0.055)
            mascara = Image.new("L", carta.size, 0)
            ImageDraw.Draw(mascara).rounded_rectangle((0, 0, carta.width - 1, carta.height - 1), raio, fill=255)
            carta.putalpha(mascara)
            carta = carta.resize((LARGURA, round(carta.height * LARGURA / carta.width)), Image.LANCZOS)
            carta.save(SAIDA / f"{nome}.webp", "WEBP", quality=88, method=6)
    print(len(list(SAIDA.glob("*.webp"))), "cartas em", SAIDA)


if __name__ == "__main__":
    main()
