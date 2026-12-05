"""Gera as imagens dos terrenos do gerador de tabuleiro de Catan (app/src/main/assets/catan/<terreno>.webp).

Arte própria, desenhada aqui com formas simples (sem nada da arte oficial do jogo): um fundo com textura de ruído na
cor do terreno e desenhos espalhados (árvores, tijolos, ovelhas, trigo, montanhas, dunas). Cada imagem é um quadrado;
o app recorta o hexágono. Desenha em 2× e reduz, para as bordas ficarem suaves.

Uso (numpy e Pillow):  python ferramentas/gerar_terrenos.py
"""
import pathlib

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "app/src/main/assets/catan"
LADO = 256
G = 2 * LADO  # desenho em 2×


def ruido(semente, escala=6, oitavas=4):
    r = np.random.default_rng(semente)
    total = np.zeros((G, G))
    amp = 1.0
    for o in range(oitavas):
        n = escala * 2 ** o
        base = r.random((n + 1, n + 1))
        img = Image.fromarray((base * 255).astype(np.uint8)).resize((G, G), Image.BICUBIC)
        total += amp * (np.asarray(img) / 255.0 - 0.5)
        amp *= 0.5
    return total


def fundo(cor, semente, forca=0.18, escala=5):
    n = ruido(semente, escala)
    c = np.array(cor, float)[None, None, :] / 255.0
    img = np.clip(c * (1 + forca * n[..., None] * 2), 0, 1)
    return Image.fromarray((img * 255).astype(np.uint8), "RGB")


def tom(cor, k):
    return tuple(int(max(0, min(255, v * k))) for v in cor)


def espalhar(r, n, margem=0.0, minimo=0.12):
    """Pontos espalhados (amostragem simples com distância mínima), em frações do lado."""
    pts = []
    tentativas = 0
    while len(pts) < n and tentativas < 5000:
        tentativas += 1
        p = (margem + (1 - 2 * margem) * r.random(), margem + (1 - 2 * margem) * r.random())
        if all((p[0] - q[0]) ** 2 + (p[1] - q[1]) ** 2 > minimo ** 2 for q in pts):
            pts.append(p)
    return sorted(pts, key=lambda p: p[1])  # de trás para a frente


def floresta():
    img = fundo((46, 96, 50), 1, 0.25)
    d = ImageDraw.Draw(img)
    r = np.random.default_rng(11)
    for x, y in espalhar(r, 26, -0.05, 0.13):
        cx, cy = x * G, y * G
        h = G * (0.16 + 0.05 * r.random())
        w = h * 0.62
        d.rectangle([cx - w * 0.07, cy + h * 0.35, cx + w * 0.07, cy + h * 0.55], fill=(92, 62, 36))
        for k, f in enumerate((1.0, 0.78, 0.56)):
            topo = cy - h * 0.55 + k * h * 0.22
            base = topo + h * 0.55
            ww = w * f / 2
            escuro = tom((34, 84, 44), 0.85 + 0.12 * k)
            d.polygon([(cx, topo), (cx + ww, base), (cx - ww, base)], fill=escuro)
            d.polygon([(cx, topo), (cx + ww * 0.15, base), (cx - ww, base)], fill=tom(escuro, 1.25))
    return img


def colina():
    img = fundo((176, 96, 58), 2, 0.22)
    d = ImageDraw.Draw(img)
    r = np.random.default_rng(12)
    # Morros arredondados ao fundo.
    for k in range(4):
        cx = G * (0.1 + 0.3 * k + 0.1 * r.random()); cy = G * (0.25 + 0.05 * r.random())
        d.ellipse([cx - G * 0.3, cy - G * 0.12, cx + G * 0.3, cy + G * 0.3], fill=tom((176, 96, 58), 0.82 + 0.06 * (k % 2)))
    # Pilhas de tijolos.
    for x, y in espalhar(r, 7, 0.08, 0.26):
        if y < 0.35:
            continue
        cx, cy = x * G, y * G
        tw, th = G * 0.075, G * 0.035
        for linha in range(3):
            n = 3 - linha
            for c in range(n):
                bx = cx - n * tw / 2 + c * tw + linha * 0
                by = cy - linha * th
                cor = tom((150, 58, 38), 0.9 + 0.2 * r.random())
                d.rectangle([bx, by, bx + tw - 3, by + th - 3], fill=cor, outline=tom(cor, 0.7), width=2)
    return img


def pasto():
    img = fundo((118, 170, 72), 3, 0.2, 7)
    d = ImageDraw.Draw(img)
    r = np.random.default_rng(13)
    for _ in range(900):
        x, y = r.random() * G, r.random() * G
        h = G * 0.025 * (0.6 + r.random())
        d.line([(x, y), (x + (r.random() - 0.5) * h * 0.6, y - h)], fill=tom((80, 140, 52), 0.9 + 0.3 * r.random()), width=2)
    for x, y in espalhar(r, 9, 0.08, 0.2):
        cx, cy = x * G, y * G
        s = G * 0.05
        d.ellipse([cx - s * 1.3, cy - s * 0.8, cx + s * 1.3, cy + s * 0.8], fill=(240, 238, 228), outline=(200, 198, 188), width=2)
        for k in (-0.8, -0.2, 0.4, 0.9):
            d.line([(cx + k * s, cy + s * 0.6), (cx + k * s, cy + s * 1.15)], fill=(60, 50, 44), width=4)
        lado = 1 if r.random() < 0.5 else -1
        d.ellipse([cx + lado * s * 1.05 - s * 0.45, cy - s * 0.75, cx + lado * s * 1.05 + s * 0.45, cy + s * 0.1], fill=(54, 46, 42))
    return img


def campo():
    img = fundo((220, 178, 72), 4, 0.16, 6)
    d = ImageDraw.Draw(img)
    r = np.random.default_rng(14)
    # Fileiras diagonais de espigas.
    for linha in range(-6, 16):
        for k in range(14):
            x = (k * 0.09 + linha * 0.05) * G
            y = (linha * 0.075 + k * 0.012) * G
            if not (-20 < x < G + 20 and -20 < y < G + 20):
                continue
            h = G * 0.07
            d.line([(x, y), (x, y - h)], fill=(168, 128, 42), width=3)
            for j in range(4):
                yy = y - h + j * h * 0.18
                d.ellipse([x - 7, yy - 5, x - 1, yy + 6], fill=(236, 200, 96))
                d.ellipse([x + 1, yy - 5, x + 7, yy + 6], fill=(214, 172, 66))
    return img


def montanha():
    img = fundo((118, 124, 136), 5, 0.22)
    d = ImageDraw.Draw(img)
    r = np.random.default_rng(15)
    for x, y in espalhar(r, 8, -0.05, 0.24):
        cx, cy = x * G, (0.2 + 0.8 * y) * G
        w = G * (0.26 + 0.1 * r.random()); h = w * (0.85 + 0.3 * r.random())
        topo = (cx, cy - h)
        d.polygon([topo, (cx + w / 2, cy), (cx - w / 2, cy)], fill=(92, 98, 110))
        d.polygon([topo, (cx + w / 2, cy), (cx + w * 0.05, cy)], fill=(72, 78, 90))
        neve = 0.32
        d.polygon([topo, (cx + w / 2 * neve, cy - h * (1 - neve)), (cx + w * 0.02, cy - h * (1 - neve) + 10),
                   (cx - w * 0.12, cy - h * (1 - neve) - 4), (cx - w / 2 * neve, cy - h * (1 - neve))], fill=(236, 240, 246))
    return img


def deserto():
    img = fundo((226, 198, 140), 6, 0.14, 4)
    d = ImageDraw.Draw(img)
    r = np.random.default_rng(16)
    # Dunas: faixas curvas de sombra.
    for k in range(7):
        y0 = G * (0.08 + 0.14 * k)
        pts = [(x, y0 + G * 0.03 * np.sin(x / G * 6 + k)) for x in range(0, G + 8, 8)]
        d.line(pts, fill=(196, 164, 104), width=6)
        d.line([(x, y + 6) for x, y in pts], fill=(238, 214, 162), width=3)
    # Um cacto e algumas pedras.
    cx, cy = G * 0.62, G * 0.6
    verde = (86, 130, 70)
    d.rounded_rectangle([cx - 14, cy - 90, cx + 14, cy + 40], 14, fill=verde)
    d.rounded_rectangle([cx - 52, cy - 40, cx - 30, cy + 4], 11, fill=verde)
    d.rectangle([cx - 44, cy - 6, cx - 10, cy + 8], fill=verde)
    d.rounded_rectangle([cx + 30, cy - 62, cx + 52, cy - 14], 11, fill=verde)
    d.rectangle([cx + 10, cy - 24, cx + 44, cy - 10], fill=verde)
    for x, y in espalhar(r, 5, 0.1, 0.25):
        d.ellipse([x * G - 14, y * G - 9, x * G + 14, y * G + 9], fill=(170, 150, 120))
    return img


def main():
    SAIDA.mkdir(parents=True, exist_ok=True)
    for nome, f in [("floresta", floresta), ("colina", colina), ("pasto", pasto), ("campo", campo), ("montanha", montanha), ("deserto", deserto)]:
        img = f().filter(ImageFilter.GaussianBlur(0.6)).resize((LADO, LADO), Image.LANCZOS)
        caminho = SAIDA / f"{nome}.webp"
        img.save(caminho, "WEBP", quality=86, method=6)
        print(f"{caminho.relative_to(RAIZ)}  {caminho.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
