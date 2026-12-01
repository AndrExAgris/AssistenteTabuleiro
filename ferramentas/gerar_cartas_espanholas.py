"""Gera o baralho espanhol do app (40 cartas e o verso) a partir dos SVGs de gjenkins20/spanish-playing-cards-svg.

Fonte: https://github.com/gjenkins20/spanish-playing-cards-svg (vetorização das cartas de Basquetteur, Wikimedia
Commons), licença CC BY-SA 3.0: https://creativecommons.org/licenses/by-sa/3.0/

Mudanças feitas aqui (as cartas resultantes seguem a CC BY-SA 3.0):
- fundo branco por baixo de cada carta (no SVG, metade do fundo ficou transparente);
- as moedas de ouros desta edição trazem a cabeça do GNU; cada uma é trocada por uma moeda dourada simples, no
  estilo do baralho de truco, e o ás de ouros (o emblema do GNU) vira uma moeda grande;
- cantos arredondados transparentes e WebP, com os nomes que o app usa (oros_01.webp ... bastos_12.webp, verso.webp).

Uso (precisa de cairosvg, Pillow, numpy e scipy):  python ferramentas/gerar_cartas_espanholas.py
Os SVGs (cerca de 90 MB) ficam em build/arte/espanhol, fora do git.
"""
import io
import math
import pathlib
import time
import urllib.request

import cairosvg
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "app/src/main/assets/cartas/espanhol"
CACHE = RAIZ / "build/arte/espanhol"
COMMIT = "907391d14b2b2d2fe41ec61207186ed64a838886"
URL = f"https://raw.githubusercontent.com/gjenkins20/spanish-playing-cards-svg/{COMMIT}/"
NAIPES = [("coins", "oros"), ("cups", "copas"), ("swords", "espadas"), ("clubs", "bastos")]
VALORES = [1, 2, 3, 4, 5, 6, 7, 10, 11, 12]
LARGURA = 440
ESCALA = 2  # renderiza no dobro e reduz no fim

CONTORNO = (70, 40, 10)


def baixar(nome: str) -> pathlib.Path:
    destino = CACHE / nome
    if not destino.exists() or destino.stat().st_size == 0:
        for tentativa in range(5):
            try:
                req = urllib.request.Request(URL + nome, headers={"User-Agent": "AssistenteTabuleiro-build/1.0"})
                destino.write_bytes(urllib.request.urlopen(req, timeout=180).read())
                break
            except Exception:
                time.sleep(5 * (tentativa + 1))
        else:
            raise SystemExit("não consegui baixar " + nome)
    return destino


def renderizar(svg: pathlib.Path) -> Image.Image:
    im = Image.open(io.BytesIO(cairosvg.svg2png(url=str(svg), output_width=LARGURA * ESCALA))).convert("RGBA")
    fundo = Image.new("RGBA", im.size, (255, 255, 255, 255))
    fundo.alpha_composite(im)
    return fundo


def moeda(d: ImageDraw.ImageDraw, cx: float, cy: float, r: float, enfeitada: bool = False):
    """Moeda de ouros: disco dourado com anel e uma flor vermelha no meio."""
    def caixa(f):
        return (cx - r * f, cy - r * f, cx + r * f, cy + r * f)
    linha = max(1, int(r * 0.04))
    d.ellipse(caixa(1.0), fill=CONTORNO)
    d.ellipse(caixa(0.93), fill=(232, 170, 40))
    d.ellipse(caixa(0.80), fill=(196, 110, 30))
    d.ellipse(caixa(0.74), fill=(248, 204, 64))
    if enfeitada:  # ás: contas em volta, entre os dois anéis
        for i in range(24):
            a = i * math.pi / 12
            px, py = cx + math.cos(a) * r * 0.865, cy + math.sin(a) * r * 0.865
            d.ellipse((px - r * 0.035, py - r * 0.035, px + r * 0.035, py + r * 0.035), fill=(250, 226, 120))
    for i in range(8):
        a = i * math.pi / 4
        px, py = cx + math.cos(a) * r * 0.38, cy + math.sin(a) * r * 0.38
        d.ellipse((px - r * 0.17, py - r * 0.17, px + r * 0.17, py + r * 0.17), fill=(214, 60, 40), outline=CONTORNO, width=linha)
    d.ellipse(caixa(0.22), fill=(250, 226, 120), outline=CONTORNO, width=max(1, int(r * 0.05)))


def trocar_moedas(im: Image.Image) -> int:
    """Acha as moedas (discos amarelos cheios) e desenha a moeda simples por cima. Devolve quantas trocou."""
    a = np.asarray(im).astype(int)
    amarelo = (a[..., 0] > 190) & (a[..., 1] > 150) & (a[..., 2] < 110)
    amarelo = ndimage.binary_closing(amarelo, iterations=3)
    rotulos, _ = ndimage.label(amarelo)
    candidatas = []
    for k, fatia in enumerate(ndimage.find_objects(rotulos), start=1):
        h = fatia[0].stop - fatia[0].start
        w = fatia[1].stop - fatia[1].start
        if h < 20 * ESCALA or w < 20 * ESCALA or not 0.85 < h / w < 1.18:
            continue
        # Disco cheio (os buracos do desenho de dentro contam como cheios); roupa e rosto amarelos não passam.
        if ndimage.binary_fill_holes(rotulos[fatia] == k).sum() / (math.pi * h * w / 4) < 0.88:
            continue
        candidatas.append(((fatia[1].start + fatia[1].stop) / 2, (fatia[0].start + fatia[0].stop) / 2, max(h, w) / 2))
    # Só as de fora: o anel de dentro de uma moeda também é um disco amarelo.
    moedas = [c for c in candidatas if not any(o[2] > c[2] and math.hypot(o[0] - c[0], o[1] - c[1]) < o[2] for o in candidatas)]
    d = ImageDraw.Draw(im)
    for cx, cy, r in moedas:
        moeda(d, cx, cy, r * 1.08)
    return len(moedas)


def as_de_ouros() -> Image.Image:
    """
    O ás de ouros desta edição é o emblema do GNU. Parte do ás de copas, que tem a mesma moldura e o mesmo "1" nos
    cantos: apaga a taça, por dentro da moldura, e desenha uma moeda grande.
    """
    im = renderizar(baixar("card_cups_01.svg"))
    w, h = im.size
    d = ImageDraw.Draw(im)
    d.rectangle((w * 0.13, h * 0.072, w * 0.87, h * 0.928), fill=(255, 255, 255, 255))
    moeda(d, w / 2, h / 2, w * 0.34, enfeitada=True)
    return im


def main():
    CACHE.mkdir(parents=True, exist_ok=True)
    SAIDA.mkdir(parents=True, exist_ok=True)
    trabalhos = [(f"card_{en}_{v:02d}.svg", f"{pt}_{v:02d}", en == "coins", v) for en, pt in NAIPES for v in VALORES]
    trabalhos.append(("card_back.svg", "verso", False, 0))
    for svg, nome, ouros, valor in trabalhos:
        if ouros and valor == 1:
            im = as_de_ouros()
        else:
            im = renderizar(baixar(svg))
        if ouros and valor != 1:
            n = trocar_moedas(im)
            esperado = valor if valor <= 7 else 1
            if n != esperado:
                raise SystemExit(f"{svg}: achei {n} moedas, esperava {esperado}")
        im = im.resize((LARGURA, round(im.height * LARGURA / im.width)), Image.LANCZOS)
        mascara = Image.new("L", im.size, 0)
        ImageDraw.Draw(mascara).rounded_rectangle((0, 0, im.width - 1, im.height - 1), int(LARGURA * 0.05), fill=255)
        im.putalpha(mascara)
        im.save(SAIDA / f"{nome}.webp", "WEBP", quality=86, method=6)
    print(len(trabalhos), "cartas em", SAIDA)


if __name__ == "__main__":
    main()
