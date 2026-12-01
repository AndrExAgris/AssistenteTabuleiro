#!/usr/bin/env python3
"""Gera a coroa da moeda (imperador de perfil, coroado de louros) no estilo da moeda do dragão.

A moeda do dragão é a "olddragoncoin" do FreeSVG (OpenClipart, CC0), guardada em arte/moeda-dragao.svg.
O imperador não tinha arte livre pronta: este script desenha um no mesmo estilo (borda escura deslocada,
face em bronze e gravura em traço claro, com o anel de contas) e grava:
  - arte/moeda-imperador.svg (para ver e editar)
  - app/src/main/res/drawable/moeda_imperador.xml (VectorDrawable usado no app)
Desenho próprio do projeto, sob GPL-3.0 como o resto do app.

Uso: python3 ferramentas/gerar_moeda_imperador.py
"""
import math
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
L, A = 823.94, 820.48          # mesmo viewBox da moeda do dragão
CX, CY, R = 402.64, 402.63, 396.8
BORDA = "#634203"; BORDA_TRACO = "#513a06"
FACE = "#a08f6e"; FACE_TRACO = "#72654a"
GRAVURA = "#ddd0ab"


def f(v):
    return f"{v:.2f}".rstrip("0").rstrip(".")


def elipse(cx, cy, rx, ry):
    return f"M{f(cx - rx)},{f(cy)}a{f(rx)},{f(ry)} 0 1,0 {f(2 * rx)},0a{f(rx)},{f(ry)} 0 1,0 {f(-2 * rx)},0z"


def p(x, y):
    """Do desenho do busto (caixa 0..400) para a moeda."""
    return CX + (x - 200) * 1.55, CY + (y - 212) * 1.55


def caminho(cmds):
    """cmds: lista de ("M", x, y) / ("C", x1, y1, x2, y2, x, y) / ("L", x, y) / ("Z",) em coordenadas do busto."""
    out = []
    for c in cmds:
        if c[0] == "Z":
            out.append("Z"); continue
        pts = [p(c[i], c[i + 1]) for i in range(1, len(c), 2)]
        out.append(c[0] + " ".join(f"{f(x)},{f(y)}" for x, y in pts))
    return "".join(out)


# Perfil voltado para a direita.
PERFIL = caminho([
    ("M", 140, 332), ("C", 138, 292, 145, 262, 152, 248), ("C", 128, 214, 134, 150, 175, 122),
    ("C", 200, 104, 245, 100, 272, 118), ("C", 292, 132, 300, 152, 300, 170), ("C", 306, 184, 316, 196, 323, 206),
    ("C", 318, 212, 310, 214, 305, 215), ("C", 309, 220, 310, 224, 309, 229), ("C", 304, 232, 300, 234, 299, 236),
    ("C", 305, 239, 307, 242, 306, 246), ("C", 304, 256, 305, 266, 299, 272), ("C", 285, 282, 268, 286, 255, 286),
    ("C", 258, 300, 260, 316, 262, 332),
])
BUSTO = caminho([("M", 108, 362), ("C", 140, 336, 180, 330, 200, 332), ("C", 232, 330, 268, 336, 296, 362)])
DOBRAS = caminho([("M", 150, 350), ("C", 170, 342, 190, 341, 205, 345), ("M", 215, 340), ("C", 235, 340, 255, 346, 270, 356)])
OLHO = caminho([("M", 266, 166), ("C", 272, 161, 281, 162, 286, 166), ("C", 280, 171, 272, 171, 266, 166), ("Z",)])
SOBRANCELHA = caminho([("M", 260, 152), ("C", 270, 146, 284, 146, 293, 153)])
ORELHA = caminho([("M", 200, 192), ("C", 189, 177, 191, 160, 205, 158), ("C", 219, 157, 223, 176, 215, 191), ("C", 211, 199, 204, 201, 200, 192), ("Z",)])
QUEIXO = caminho([("M", 262, 262), ("C", 272, 268, 284, 268, 292, 262)])
FITAS = caminho([
    ("M", 158, 232), ("C", 140, 248, 132, 262, 118, 290), ("C", 114, 300, 122, 304, 128, 296),
    ("M", 162, 236), ("C", 150, 258, 150, 276, 140, 306), ("C", 138, 316, 146, 318, 150, 310),
])


def cachos():
    """Cachos do cabelo: pequenos arcos espalhados na cabeça, por baixo da coroa de louros."""
    out = []
    for (x, y) in [(190, 140), (215, 132), (240, 128), (178, 165), (205, 160), (232, 152), (258, 140), (176, 192), (228, 182), (252, 166), (186, 214), (240, 205)]:
        out.append(caminho([("M", x - 9, y + 4), ("C", x - 8, y - 6, x + 6, y - 7, x + 8, y + 2)]))
    return "".join(out)


def louros():
    """Coroa de louros: folhas em pares ao longo de uma curva da nuca até a testa."""
    folhas = []
    p0, p1, p2 = (160, 232), (150, 120), (282, 126)  # curva quadrática da nuca à testa
    n = 11
    for i in range(n):
        t = (i + 0.5) / n
        x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t ** 2 * p2[0]
        y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t ** 2 * p2[1]
        dx = 2 * (1 - t) * (p1[0] - p0[0]) + 2 * t * (p2[0] - p1[0])
        dy = 2 * (1 - t) * (p1[1] - p0[1]) + 2 * t * (p2[1] - p1[1])
        ang = math.atan2(dy, dx)
        for lado in (-1, 1):
            a = ang + lado * math.radians(42)
            comp, larg = 22, 7
            ex, ey = x + comp * math.cos(a), y + comp * math.sin(a)
            nx, ny = -math.sin(a) * larg, math.cos(a) * larg
            mx, my = (x + ex) / 2, (y + ey) / 2
            folhas.append(caminho([("M", x, y), ("C", mx + nx, my + ny, mx + nx, my + ny, ex, ey), ("C", mx - nx, my - ny, mx - nx, my - ny, x, y), ("Z",)]))
    haste = caminho([("M", 160, 232), ("C", 156, 196, 150, 150, 172, 132), ("C", 200, 116, 250, 112, 282, 126)])
    return "".join(folhas), haste


def contas():
    """Anel de contas perto da borda, como na moeda do dragão."""
    out = []
    n = 72
    rc = R - 34
    for i in range(n):
        a = 2 * math.pi * i / n
        out.append(elipse(CX + rc * math.cos(a), CY + rc * math.sin(a), 6.5, 6.5))
    return "".join(out)


def estrelas():
    """Duas estrelinhas de cinco pontas na frente e atrás do busto, no lugar da legenda."""
    out = []
    for (x, y) in [(330, 300), (70, 200)]:
        cx, cy = p(x, y)
        pts = []
        for k in range(10):
            rr = 16 if k % 2 == 0 else 7
            a = -math.pi / 2 + k * math.pi / 5
            pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
        out.append("M" + "L".join(f"{f(a)},{f(b)}" for a, b in pts) + "Z")
    return "".join(out)


def main():
    folhas, haste = louros()
    traco = 7.5
    camadas = [
        # (dados, preenchimento, traço, largura do traço)
        (elipse(421.98, 408.22, 396.1, 402.34), BORDA, BORDA_TRACO, 11),
        (elipse(CX, CY, R, R), FACE, FACE_TRACO, 11),
        (contas(), GRAVURA, None, 0),
        (estrelas(), GRAVURA, None, 0),
        (PERFIL, None, GRAVURA, traco + 2),
        (BUSTO + DOBRAS, None, GRAVURA, traco),
        (OLHO, GRAVURA, None, 0),
        (SOBRANCELHA + QUEIXO, None, GRAVURA, traco - 2),
        (ORELHA, None, GRAVURA, traco - 1.5),
        (cachos(), None, GRAVURA, traco - 2.5),
        (FITAS, None, GRAVURA, traco - 1),
        (haste, None, GRAVURA, traco - 2),
        (folhas, GRAVURA, FACE_TRACO, 2),
    ]

    svg = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {L} {A}">',
           "  <!-- Coroa da moeda do Assistente Tabuleiro: desenho próprio (GPL-3.0), no estilo da olddragoncoin (CC0). -->"]
    xml = ['<?xml version="1.0" encoding="utf-8"?>',
           "<!-- Gerado por ferramentas/gerar_moeda_imperador.py. Não edite à mão. -->",
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
           '    android:width="200dp" android:height="200dp"',
           f'    android:viewportWidth="{L}" android:viewportHeight="{A}">']
    for d, cheio, traco_cor, larg in camadas:
        atr_svg = f' fill="{cheio or "none"}"' + (f' stroke="{traco_cor}" stroke-width="{larg}" stroke-linecap="round" stroke-linejoin="round"' if traco_cor else "")
        svg.append(f'  <path d="{d}"{atr_svg}/>')
        atr = (f' android:fillColor="{cheio}"' if cheio else "") + (
            f' android:strokeColor="{traco_cor}" android:strokeWidth="{larg}" android:strokeLineCap="round" android:strokeLineJoin="round"' if traco_cor else "")
        xml.append(f'    <path{atr}\n        android:pathData="{d}" />')
    svg.append("</svg>")
    xml.append("</vector>")
    (RAIZ / "arte").mkdir(exist_ok=True)
    (RAIZ / "arte/moeda-imperador.svg").write_text("\n".join(svg) + "\n")
    destino = RAIZ / "app/src/main/res/drawable/moeda_imperador.xml"
    destino.write_text("\n".join(xml) + "\n")
    print("ok:", destino.relative_to(RAIZ))


if __name__ == "__main__":
    main()
