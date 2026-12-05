"""Gera o índice dos símbolos de fundo do contador de vida (app/src/main/assets/simbolos.json).

Fonte: Investigamer/mtg-vectors (https://github.com/Investigamer/mtg-vectors, commit a20afba), versões otimizadas das
marcas d'água (svg/optimized/watermark). Licença MPL 2.0 (arte/simbolos/LICENSE-MPL-2.0.md). Os símbolos são da
Wizards of the Coast. Os SVGs ficam sem modificação em arte/simbolos.

Este script confere que cada SVG é seguro e simples (um <svg> com viewBox começando em 0 0 e um único <path>, além
de um <title> opcional; sem transformações, traços, scripts, imagens ou referências externas) e copia o caminho, como
está, para o índice. O app desenha cada símbolo a partir dele, numa cor só, com fundo transparente.

Os grupos de quatro cores (Yore-Tiller, Glint-Eye, Dune-Brood, Ink-Treader e Witch-Maw) não têm símbolo oficial em
nenhuma das fontes (nem no mtg-vectors nem na fonte Mana, de Andrew Gioia): no índice eles são "compostos", e o app
desenha os quatro símbolos de mana em grade 2 x 2.

Uso (só a biblioteca padrão):  python ferramentas/gerar_simbolos.py
"""
import json
import pathlib
import re
import xml.etree.ElementTree as ET

RAIZ = pathlib.Path(__file__).resolve().parent.parent
ORIGEM = RAIZ / "arte/simbolos"
SAIDA = RAIZ / "app/src/main/assets/simbolos.json"
SVG = "{http://www.w3.org/2000/svg}"

GRUPOS = [
    ("mana", "Mana", [("w", "Branco", "plains"), ("u", "Azul", "island"), ("b", "Preto", "swamp"),
                      ("r", "Vermelho", "mountain"), ("g", "Verde", "forest"), ("c", "Incolor", "wastes")]),
    ("guildas", "Guildas de Ravnica", [(n, n.capitalize(), n) for n in
                                       ("azorius", "dimir", "rakdos", "gruul", "selesnya", "orzhov", "izzet", "golgari", "boros", "simic")]),
    ("escolas", "Escolas de Strixhaven", [(n, n.capitalize(), n) for n in ("lorehold", "prismari", "quandrix", "silverquill", "witherbloom")]),
    ("familias", "Famílias de New Capenna", [(n, n.capitalize(), n) for n in ("brokers", "cabaretti", "maestros", "obscura", "riveteers")]),
    ("clas", "Clãs de Tarkir", [(n, n.capitalize(), n) for n in ("abzan", "jeskai", "sultai", "mardu", "temur")]),
]
QUATRO = [("yore", "Yore-Tiller (sem o verde)", "wubr"), ("glint", "Glint-Eye (sem o branco)", "ubrg"),
          ("dune", "Dune-Brood (sem o azul)", "brgw"), ("ink", "Ink-Treader (sem o preto)", "rgwu"),
          ("witch", "Witch-Maw (sem o vermelho)", "gwub")]
CINCO = [("wubrg", "Cinco cores", "colorpie")]


def validar(arquivo: pathlib.Path):
    texto = arquivo.read_text(encoding="utf-8")
    proibido = re.search(r"<script|<image|<use|<foreignObject|xlink:href|href=|url\(|<!ENTITY|<!DOCTYPE|<style", texto, re.I)
    if proibido:
        raise SystemExit(f"{arquivo.name}: contém {proibido.group(0)!r}")
    raiz = ET.fromstring(texto)
    if raiz.tag != SVG + "svg":
        raise SystemExit(f"{arquivo.name}: a raiz não é <svg>")
    caminhos = [e for e in raiz if e.tag == SVG + "path"]
    outros = [e for e in raiz if e.tag not in (SVG + "path", SVG + "title")]
    if len(caminhos) != 1 or outros or list(caminhos[0]):
        raise SystemExit(f"{arquivo.name}: esperava um único <path> (e no máximo um <title>)")
    caminho = caminhos[0]
    if any("transform" in e.attrib for e in raiz.iter()):
        raise SystemExit(f"{arquivo.name}: tem transformação")
    estilo = (caminho.get("style") or "") + " " + (caminho.get("fill-rule") or "")
    if re.search(r"stroke\s*:\s*(?!none)", estilo) or caminho.get("stroke") not in (None, "none"):
        raise SystemExit(f"{arquivo.name}: tem traço; esperava só preenchimento")
    # A regra de preenchimento do <path> vale sobre a do <svg>; sem nenhuma, o padrão do SVG é nonzero.
    regra_path = re.search(r"fill-rule\s*:\s*(\w+)", caminho.get("style") or "") or (caminho.get("fill-rule") and re.match(r"(\w+)", caminho.get("fill-rule")))
    regra_svg = re.search(r"fill-rule\s*:\s*(\w+)", raiz.get("style") or "")
    regra = (regra_path or regra_svg)
    par_impar = bool(regra) and regra.group(1).lower() == "evenodd"
    x, y, w, h = (float(v) for v in raiz.get("viewBox").replace(",", " ").split())
    if x != 0 or y != 0:
        raise SystemExit(f"{arquivo.name}: viewBox não começa em 0 0")
    d = caminho.get("d")
    if not d or not re.fullmatch(r"[MmLlHhVvCcSsQqTtAaZz0-9eE.,+\-\s]+", d):
        raise SystemExit(f"{arquivo.name}: caminho com caracteres inesperados")
    return w, h, d, par_impar


def main():
    grupos = []
    simbolos = []
    for gid, gnome, itens in GRUPOS + [("quatro", "Quatro cores", None), ("cinco", "Cinco cores", None)]:
        grupos.append({"id": gid, "nome": gnome})
        if itens is None:
            continue
        for sid, nome, arq in itens:
            w, h, d, par = validar(ORIGEM / f"{arq}.svg")
            simbolos.append({"id": sid, "nome": nome, "grupo": gid, "arquivo": f"{arq}.svg", "largura": w, "altura": h, "caminho": d, "parImpar": par})
    for sid, nome, letras in QUATRO:
        simbolos.append({"id": sid, "nome": nome, "grupo": "quatro", "composto": list(letras)})
    for sid, nome, arq in CINCO:
        w, h, d, par = validar(ORIGEM / f"{arq}.svg")
        simbolos.append({"id": sid, "nome": nome, "grupo": "cinco", "arquivo": f"{arq}.svg", "largura": w, "altura": h, "caminho": d, "parImpar": par})
    indice = {
        "fonte": "Investigamer/mtg-vectors, commit a20afba (svg/optimized/watermark)",
        "licenca": "MPL-2.0; símbolos da Wizards of the Coast",
        "grupos": grupos,
        "simbolos": simbolos,
    }
    SAIDA.write_text(json.dumps(indice, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"{len(simbolos)} símbolos em {len(grupos)} grupos → {SAIDA.relative_to(RAIZ)} ({SAIDA.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
