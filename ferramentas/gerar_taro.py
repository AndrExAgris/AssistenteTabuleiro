"""Gera as cartas de tarô do app a partir do Rider-Waite-Smith restaurado do repositório mixvlad/TarotCards.

Fonte: https://github.com/mixvlad/TarotCards/tree/main/tarot/rider-waite (versões de 720 px).
Arte de Pamela Colman Smith (1909), em domínio público; digitalização de um baralho "Pam-A" de 1909 restaurada por
Steve P. (https://steve-p.org/cards/RWSa.html).

Baixa as 78 cartas (guardadas em build/arte/taro, fora do git), põe cantos arredondados transparentes e salva em
WebP com os nomes que o app usa (00_fool.webp, wands_01.webp...).

Uso (precisa do Pillow):  python ferramentas/gerar_taro.py
"""
import io
import pathlib
import time
import urllib.request

from PIL import Image, ImageDraw

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "app/src/main/assets/cartas/tarot"
CACHE = RAIZ / "build/arte/taro"
COMMIT = "840b84d012c6b74dc1634fa2d00d1b21f5b28093"
URL = f"https://raw.githubusercontent.com/mixvlad/TarotCards/{COMMIT}/tarot/rider-waite/720px/"
LARGURA = 440

# (nome na fonte, nome no app). A ordem dos arcanos maiores é a do app (logica/Baralhos.kt).
MAIORES = [
    ("Fool", "fool"), ("Magician", "magician"), ("High_Priestess", "high_priestess"), ("Empress", "empress"),
    ("Emperor", "emperor"), ("Hierophant", "hierophant"), ("Lovers", "lovers"), ("Chariot", "chariot"),
    ("Strength", "strength"), ("Hermit", "hermit"), ("Wheel_of_Fortune", "wheel_of_fortune"), ("Justice", "justice"),
    ("Hanged_Man", "hanged_man"), ("Death", "death"), ("Temperance", "temperance"), ("Devil", "devil"),
    ("Tower", "tower"), ("Star", "star"), ("Moon", "moon"), ("Sun", "sun"),
    ("Judgement", "judgement"), ("World", "world"),
]
NAIPES = [("Wands", "wands"), ("Cups", "cups"), ("Swords", "swords"), ("Pents", "pentacles")]


def cartas():
    for i, (fonte, app) in enumerate(MAIORES):
        yield f"{i:02d}_{fonte}.jpg", f"{i:02d}_{app}"
    for fonte, app in NAIPES:
        for v in range(1, 15):
            yield f"{fonte}{v:02d}.jpg", f"{app}_{v:02d}"


def baixar(arquivo: str) -> pathlib.Path:
    destino = CACHE / arquivo
    if destino.exists() and destino.stat().st_size > 0:
        return destino
    for tentativa in range(5):
        try:
            req = urllib.request.Request(URL + arquivo, headers={"User-Agent": "AssistenteTabuleiro-build/1.0"})
            destino.write_bytes(urllib.request.urlopen(req, timeout=120).read())
            return destino
        except Exception:
            time.sleep(5 * (tentativa + 1))
    raise SystemExit("não consegui baixar " + arquivo)


def main():
    CACHE.mkdir(parents=True, exist_ok=True)
    SAIDA.mkdir(parents=True, exist_ok=True)
    n = 0
    for arquivo, nome in cartas():
        carta = Image.open(io.BytesIO(baixar(arquivo).read_bytes())).convert("RGBA")
        carta = carta.resize((LARGURA, round(carta.height * LARGURA / carta.width)), Image.LANCZOS)
        mascara = Image.new("L", carta.size, 0)
        ImageDraw.Draw(mascara).rounded_rectangle((0, 0, carta.width - 1, carta.height - 1), int(LARGURA * 0.045), fill=255)
        carta.putalpha(mascara)
        carta.save(SAIDA / f"{nome}.webp", "WEBP", quality=84, method=6)
        n += 1
    print(n, "cartas em", SAIDA)


if __name__ == "__main__":
    main()
