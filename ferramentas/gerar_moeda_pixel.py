"""Gera os dois lados da moeda em pixel art a partir do ícone de moeda de 7Soul1 (CC0).

Fonte: arte/moeda-pixel-7soul1.png, do conjunto "420 RPG icons" de 7Soul1, CC0:
https://commons.wikimedia.org/wiki/File:I_GoldCoin.png

O ícone só tem uma face. Aqui o miolo é limpo e recebe uma marca desenhada pixel a pixel: estrela (cara) e coroa
(coroa). Depois cada lado é ampliado sem suavizar (16x) e salvo em WebP sem perdas.

Uso (precisa do Pillow):  python ferramentas/gerar_moeda_pixel.py
"""
import pathlib

from PIL import Image

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "app/src/main/res/drawable-nodpi"
OURO = (255, 223, 74, 255)
MARCA = (214, 120, 0, 255)

ESTRELA = [
    "...X...",
    "...X...",
    "XXXXXXX",
    ".XXXXX.",
    "..XXX..",
    ".XX.XX.",
    ".X...X.",
]
COROA = [
    "X..X..X",
    "X.XXX.X",
    "XXXXXXX",
    "XXXXXXX",
    ".......",
    "XXXXXXX",
]


def lado(base: Image.Image, desenho: list[str]) -> Image.Image:
    im = base.copy()
    px = im.load()
    # Limpa o miolo (o anel de dentro do ícone tem um desenho xadrez).
    cx, cy = 16.0, 16.0
    for y in range(im.height):
        for x in range(im.width):
            if (x - cx) ** 2 + (y - cy) ** 2 <= 4.6 ** 2:
                px[x, y] = OURO
    x0 = 13
    y0 = 13 + (7 - len(desenho)) // 2
    for j, linha in enumerate(desenho):
        for i, ch in enumerate(linha):
            if ch == "X":
                px[x0 + i, y0 + j] = MARCA
    # Recorta as bordas vazias (o ícone tem 34 px com folga embaixo) e amplia sem suavizar.
    im = im.crop(im.getbbox())
    lado_q = max(im.size)
    quadro = Image.new("RGBA", (lado_q, lado_q), (0, 0, 0, 0))
    quadro.paste(im, ((lado_q - im.width) // 2, (lado_q - im.height) // 2))
    return quadro.resize((lado_q * 16, lado_q * 16), Image.NEAREST)


def main():
    base = Image.open(RAIZ / "arte/moeda-pixel-7soul1.png").convert("RGBA")
    lado(base, ESTRELA).save(SAIDA / "moeda_pixel_cara.webp", "WEBP", lossless=True)
    lado(base, COROA).save(SAIDA / "moeda_pixel_coroa.webp", "WEBP", lossless=True)
    print("ok")


if __name__ == "__main__":
    main()
