#!/usr/bin/env python3
"""Converte as artes baixadas para WebP comprimido (precisa do Pillow).

Uso: python3 ferramentas/converter_artes.py <pasta-tarot> <pasta-espanhol> <dragao.png>
- tarot: 78 JPG do RWS 1909 (Wikimedia Commons, domínio público), nomes como "00_Fool.jpg", "Cups_01.jpg"
- espanhol: 40 PNG do Fournier 1878 (Wikimedia Commons, domínio público), nomes como "oros_01.png" e "verso.png"
- dragao.png: a moeda "olddragoncoin" do FreeSVG (CC0), renderizada do SVG guardado em arte/moeda-dragao.svg
"""
import sys
from pathlib import Path
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
CARTAS = RAIZ / "app/src/main/assets/cartas"


def webp(origem: Path, destino: Path, largura: int, qualidade: int = 72):
    im = Image.open(origem)
    im = im.convert("RGBA" if im.mode in ("RGBA", "LA", "P") else "RGB")
    if im.width > largura:
        im = im.resize((largura, round(im.height * largura / im.width)), Image.LANCZOS)
    destino.parent.mkdir(parents=True, exist_ok=True)
    im.save(destino, "WEBP", quality=qualidade, method=6)


def main():
    tarot, espanhol, dragao = map(Path, sys.argv[1:4])
    for f in sorted(tarot.glob("*.jpg")):
        webp(f, CARTAS / "tarot" / (f.stem.lower() + ".webp"), 300)
    for f in sorted(espanhol.glob("*.png")):
        webp(f, CARTAS / "espanhol" / (f.stem.lower() + ".webp"), 260)
    webp(dragao, RAIZ / "app/src/main/res/drawable-nodpi/moeda_dragao.webp", 512, 82)
    print("ok")


if __name__ == "__main__":
    main()
