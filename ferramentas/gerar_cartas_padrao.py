"""Gera o baralho padrão do app (52 cartas, 2 coringas e o verso) a partir de AustinGabriel/Public-Domain-and-CC0-Playing-Cards.

Fonte: https://github.com/AustinGabriel/Public-Domain-and-CC0-Playing-Cards (SVG), CC0 1.0 (domínio público),
conforme o LICENSE do repositório.

Renderiza cada SVG, mantém os cantos transparentes do original e salva em WebP com os nomes que o app usa
(espadas_01.webp ... paus_13.webp, coringa_preto.webp, coringa_vermelho.webp, verso.webp).

Uso (precisa de cairosvg e Pillow):  python ferramentas/gerar_cartas_padrao.py
Os SVGs ficam em build/arte/padrao, fora do git.
"""
import io
import pathlib
import time
import urllib.parse
import urllib.request

import cairosvg
from PIL import Image

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "app/src/main/assets/cartas/padrao"
CACHE = RAIZ / "build/arte/padrao"
COMMIT = "3765067c32fcef42a30e87022332db729658e7cd"
URL = f"https://raw.githubusercontent.com/AustinGabriel/Public-Domain-and-CC0-Playing-Cards/{COMMIT}/svg cards/"
NAIPES = [("spades", "espadas"), ("hearts", "copas"), ("diamonds", "ouros"), ("clubs", "paus")]
VALORES = ["ace", "2", "3", "4", "5", "6", "7", "8", "9", "10", "jack", "queen", "king"]
LARGURA = 440


def cartas():
    for en, pt in NAIPES:
        for k, v in enumerate(VALORES, start=1):
            yield f"card fronts/{en}/{v} of {en}.svg", f"{pt}_{k:02d}"
    yield "card fronts/jokers/black joker.svg", "coringa_preto"
    yield "card fronts/jokers/red joker.svg", "coringa_vermelho"
    yield "card backs/card back blue.svg", "verso"


def baixar(caminho: str) -> pathlib.Path:
    destino = CACHE / caminho.replace("/", "_").replace(" ", "_")
    if destino.exists() and destino.stat().st_size > 0:
        return destino
    for tentativa in range(5):
        try:
            req = urllib.request.Request(urllib.parse.quote(URL + caminho, safe=":/"), headers={"User-Agent": "AssistenteTabuleiro-build/1.0"})
            destino.write_bytes(urllib.request.urlopen(req, timeout=120).read())
            return destino
        except Exception:
            time.sleep(5 * (tentativa + 1))
    raise SystemExit("não consegui baixar " + caminho)


def main():
    CACHE.mkdir(parents=True, exist_ok=True)
    SAIDA.mkdir(parents=True, exist_ok=True)
    n = 0
    for caminho, nome in cartas():
        png = cairosvg.svg2png(url=str(baixar(caminho)), output_width=LARGURA * 2)
        carta = Image.open(io.BytesIO(png)).convert("RGBA")
        carta = carta.resize((LARGURA, round(carta.height * LARGURA / carta.width)), Image.LANCZOS)
        carta.save(SAIDA / f"{nome}.webp", "WEBP", quality=88, method=6)
        n += 1
    print(n, "cartas em", SAIDA)


if __name__ == "__main__":
    main()
