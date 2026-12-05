"""Gera os símbolos de mana do app (res/drawable/mana_*.xml) a partir dos SVGs originais em arte/mana.

Fonte: Investigamer/mtg-vectors (https://github.com/Investigamer/mtg-vectors), versões otimizadas das marcas d'água
das terras básicas (svg/optimized/watermark): plains, island, swamp, mountain, forest e wastes (o incolor). Licença
MPL 2.0 (arte/mana/LICENSE-MPL-2.0.md). Os símbolos de mana são da Wizards of the Coast.

Os SVGs ficam intactos em arte/mana. Este script só confere que cada um é seguro e simples (um <svg> com viewBox e
um único <path>, sem transformações, scripts, imagens ou referências externas) e copia o mesmo caminho para um
VectorDrawable monocromático (preto, fundo transparente; o app pinta com a cor que quiser).

Uso (só a biblioteca padrão):  python ferramentas/gerar_simbolos_mana.py
"""
import pathlib
import re
import xml.etree.ElementTree as ET

RAIZ = pathlib.Path(__file__).resolve().parent.parent
ORIGEM = RAIZ / "arte/mana"
SAIDA = RAIZ / "app/src/main/res/drawable"
SVG = "{http://www.w3.org/2000/svg}"
SIMBOLOS = {"w": "plains", "u": "island", "b": "swamp", "r": "mountain", "g": "forest", "c": "wastes"}


def validar(arquivo: pathlib.Path):
    texto = arquivo.read_text(encoding="utf-8")
    proibido = re.search(r"<script|<image|<use|<foreignObject|xlink:href|href=|url\(|<!ENTITY|<!DOCTYPE", texto, re.I)
    if proibido:
        raise SystemExit(f"{arquivo.name}: contém {proibido.group(0)!r}")
    raiz = ET.fromstring(texto)
    if raiz.tag != SVG + "svg":
        raise SystemExit(f"{arquivo.name}: a raiz não é <svg>")
    elementos = list(raiz)
    if len(elementos) != 1 or elementos[0].tag != SVG + "path" or list(elementos[0]):
        raise SystemExit(f"{arquivo.name}: esperava um único <path>")
    caminho = elementos[0]
    if any("transform" in e.attrib for e in raiz.iter()):
        raise SystemExit(f"{arquivo.name}: tem transformação")
    estilo = (caminho.get("style") or "") + (raiz.get("style") or "")
    if "evenodd" in (caminho.get("style") or "") or caminho.get("fill-rule") == "evenodd":
        regra = "evenOdd"
    else:
        regra = "nonZero"  # o path declara fill-rule:nonzero, que vale sobre o evenodd do <svg>
    if re.search(r"stroke\s*:\s*(?!none)", estilo):
        raise SystemExit(f"{arquivo.name}: tem traço; esperava só preenchimento")
    x, y, w, h = (float(v) for v in raiz.get("viewBox").replace(",", " ").split())
    if x != 0 or y != 0:
        raise SystemExit(f"{arquivo.name}: viewBox não começa em 0 0")
    d = caminho.get("d")
    if not d or not re.fullmatch(r"[MmLlHhVvCcSsQqTtAaZz0-9eE.,+\-\s]+", d):
        raise SystemExit(f"{arquivo.name}: caminho com caracteres inesperados")
    return w, h, d, regra


def main():
    for letra, nome in SIMBOLOS.items():
        w, h, d, regra = validar(ORIGEM / f"{nome}.svg")
        lado = 24 * max(w, h) / min(w, h)
        largura, altura = (lado, 24) if w > h else (24, lado) if h > w else (24, 24)
        xml = (
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            f"<!-- Gerado por ferramentas/gerar_simbolos_mana.py a partir de arte/mana/{nome}.svg (mtg-vectors, MPL 2.0). -->\n"
            "<vector xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
            f"    android:width=\"{largura:.2f}dp\" android:height=\"{altura:.2f}dp\"\n"
            f"    android:viewportWidth=\"{w}\" android:viewportHeight=\"{h}\">\n"
            f"    <path android:fillColor=\"#FF000000\" android:fillType=\"{regra}\"\n"
            f"        android:pathData=\"{d}\" />\n"
            "</vector>\n"
        )
        (SAIDA / f"mana_{letra}.xml").write_text(xml, encoding="utf-8")
        print(f"mana_{letra}.xml  ({nome}.svg, {w:g} x {h:g})")


if __name__ == "__main__":
    main()
