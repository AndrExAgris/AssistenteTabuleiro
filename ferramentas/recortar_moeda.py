#!/usr/bin/env python3
"""Recorta os dois lados das moedas em círculo, com fundo transparente (precisa do Pillow).

Moeda padrão: arte/moeda-hongxian-1916.png, a moeda comemorativa da posse do imperador Hongxian (Yuan Shikai), 1916,
cunhada em Tianjin. Digitalização em domínio público na Wikimedia Commons:
https://commons.wikimedia.org/wiki/File:國帝華中-元統憲洪_YüanShikai_Tianjin_1916_39mm.tif
O lado esquerdo é o imperador (coroa) e o direito, o dragão (cara).

Moeda clássica: arte/moeda-pedro-ii-1889.png, 2000 réis de D. Pedro II (1889): a efígie (cara) e o brasão com a
coroa imperial (coroa). Foto de Windrain, CC BY-SA 4.0:
https://commons.wikimedia.org/wiki/File:2000_reis_Pedro_II_-_1889.png

Moeda de R$ 1: arte/moeda-1-real-1998.png, frente e verso da moeda de 1 real de 1998 (Banco Central do Brasil),
em domínio público: https://commons.wikimedia.org/wiki/File:Moeda_de_1_Real_de_1998.png
O lado esquerdo é o valor (coroa) e o direito, a efígie da República (cara).

Uso: python3 ferramentas/recortar_moeda.py
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

RAIZ = Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "app/src/main/res/drawable-nodpi"


def circulo_da_moeda(im: Image.Image):
    """Centro e raio da moeda: centroide dos pixels que não são fundo e raio pela área (ignora sujeira na borda)."""
    cinza = im.convert("L")
    w, h = cinza.size
    px = cinza.load()
    sx = sy = n = 0
    for y in range(h):
        for x in range(w):
            if px[x, y] < 245:
                sx += x; sy += y; n += 1
    return sx / n, sy / n, (n / 3.14159265) ** 0.5


def recortar(metade: Image.Image, destino: Path, lado: int = 460):
    cx, cy, r = circulo_da_moeda(metade)
    d = 2 * r * 0.985  # um pouco para dentro, para não pegar o fundo branco
    quadro = metade.crop((round(cx - d / 2), round(cy - d / 2), round(cx + d / 2), round(cy + d / 2))).resize((lado, lado), Image.LANCZOS)
    # Máscara circular com borda suave (desenhada maior e reduzida, para não serrilhar).
    m = Image.new("L", (lado * 4, lado * 4), 0)
    ImageDraw.Draw(m).ellipse((6, 6, lado * 4 - 6, lado * 4 - 6), fill=255)
    m = m.resize((lado, lado), Image.LANCZOS).filter(ImageFilter.GaussianBlur(0.6))
    quadro = quadro.convert("RGBA"); quadro.putalpha(m)
    quadro.save(destino, "WEBP", quality=88, method=6)


def main():
    # (arquivo, nome do lado esquerdo, nome do lado direito)
    for arquivo, esquerda, direita in [
        ("moeda-hongxian-1916.png", "moeda_coroa", "moeda_cara"),
        ("moeda-pedro-ii-1889.png", "moeda_classica_cara", "moeda_classica_coroa"),
        ("moeda-1-real-1998.png", "moeda_real_coroa", "moeda_real_cara"),
    ]:
        original = Image.open(RAIZ / "arte" / arquivo).convert("RGBA")
        im = Image.new("RGBA", original.size, (255, 255, 255, 255))
        im.alpha_composite(original)  # fundo transparente vira branco, como nas outras
        im = im.convert("RGB")
        w, h = im.size
        recortar(im.crop((0, 0, w // 2, h)), SAIDA / f"{esquerda}.webp")
        recortar(im.crop((w // 2, 0, w, h)), SAIDA / f"{direita}.webp")
    print("ok")


if __name__ == "__main__":
    main()
