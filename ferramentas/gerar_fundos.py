"""Gera os mapas dos fundos do contador de vida do Magic (app/src/main/assets/fundos).

Os mapas não têm cor: o app pinta cada um com as cores do deck uma vez só (quando o jogador escolhe o estilo ou as
cores) e guarda o resultado como imagem parada. Assim nenhum ruído é calculado no celular.

Cada mapa é uma imagem em tons de cinza com os canais empilhados (LADO de largura, LADO por canal de altura). Os que
guardam índices (vitral e fluido) são WebP sem perda; mármore e atmosfera, que são campos suaves, WebP com perda.

- marmore_V, atmosfera_V: 1º canal = campo de cor (equalizado: cada faixa de valores ocupa a mesma área, então serve para
  qualquer número de cores), 2º canal = luminosidade (128 = neutro).
- vitral_V: 1º = valor da célula ((k + 0.5) / células, embaralhado: com N cores, cada cor fica com o mesmo número de
  células), 2º = tom do vidro, 3º = vidro (255) ou chumbo (0), com borda suave.
- fluido_nN_V (um conjunto por número de cores, N de 1 a 5): 1º = 10 * (5 * cor1 + cor2) (a cor da região e a da
  vizinha mais perto), 2º = ruído de tinta, 3º = distância até a divisa entre as regiões.

Os blocos do contador vão de quase quadrados a faixas 2,3:1 deitadas ou em pé, e o app corta o mapa quadrado pelo
centro. Por isso cada variação é escolhida (entre várias sementes) para que toda cor apareça também nas faixas do
meio.

Uso (precisa de numpy e Pillow):  python ferramentas/gerar_fundos.py [marmore|atmosfera|vitral|fluido]
"""
import pathlib

import numpy as np
from PIL import Image

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "app/src/main/assets/fundos"
LADO = 768
VARIACOES = 3


# ---------------------------------------------------------------- ruído
class Perlin:
    """Ruído de gradiente (Perlin) 2D, vetorizado."""

    def __init__(self, semente):
        r = np.random.default_rng(semente)
        self.p = np.tile(r.permutation(256), 2)
        a = r.uniform(0, 2 * np.pi, 256)
        self.g = np.stack([np.cos(a), np.sin(a)], axis=1)

    def __call__(self, x, y):
        xi = np.floor(x).astype(int)
        yi = np.floor(y).astype(int)
        xf = x - xi
        yf = y - yi
        xi &= 255
        yi &= 255
        u = xf * xf * xf * (xf * (xf * 6 - 15) + 10)
        v = yf * yf * yf * (yf * (yf * 6 - 15) + 10)
        p = self.p

        def grad(h, dx, dy):
            g = self.g[h]
            return g[..., 0] * dx + g[..., 1] * dy

        n00 = grad(p[p[xi] + yi], xf, yf)
        n10 = grad(p[p[xi + 1] + yi], xf - 1, yf)
        n01 = grad(p[p[xi] + yi + 1], xf, yf - 1)
        n11 = grad(p[p[xi + 1] + yi + 1], xf - 1, yf - 1)
        a = n00 + u * (n10 - n00)
        b = n01 + u * (n11 - n01)
        return (a + v * (b - a)) * 1.414  # mais ou menos -1..1


def fbm(ruido, x, y, oitavas=5, ganho=0.5, lac=2.03):
    s = np.zeros_like(x)
    amp = 0.5
    total = 0.0
    for k in range(oitavas):
        s += amp * ruido(x + 13.7 * k, y - 7.3 * k)
        total += amp
        x, y = x * lac, y * lac
        amp *= ganho
    return s / total


def equalizar(c):
    """Troca cada valor pela sua posição na distribuição: o resultado fica uniforme de 0 a 1."""
    ordem = np.argsort(c, axis=None)
    r = np.empty(c.size)
    r[ordem] = (np.arange(c.size) + 0.5) / c.size
    return r.reshape(c.shape)


def normalizar(c):
    return (c - c.min()) / (c.max() - c.min() + 1e-9)


def grade():
    t = (np.arange(LADO) + 0.5) / LADO
    return np.meshgrid(t, t)


# ---------------------------------------------------------------- estilos
def marmore(semente):
    """Tinta marmorizada: domain warping em duas camadas (q e r, cada uma com dois fbm independentes)."""
    x, y = grade()
    rs = [Perlin(semente * 10 + k) for k in range(6)]
    e = 1.0  # escala: poucos redemoinhos grandes por lado (o número da vida precisa ler bem por cima)
    px, py = x * e, y * e
    qx = fbm(rs[0], px, py, oitavas=4)
    qy = fbm(rs[1], px + 5.2, py + 1.3, oitavas=4)
    rx = fbm(rs[2], px + 2.6 * qx + 1.7, py + 2.6 * qy + 9.2, oitavas=4)
    ry = fbm(rs[3], px + 2.6 * qx + 8.3, py + 2.6 * qy + 2.8, oitavas=4)
    f = fbm(rs[4], px + 2.6 * rx, py + 2.6 * ry, oitavas=4)
    campo = equalizar(f)
    # Luz: veios finos (onde o campo dobra) e o tamanho da distorção, que escurece os miolos dos redemoinhos.
    veio = np.exp(-((normalizar(fbm(rs[5], px + 2.0 * rx, py + 2.0 * ry, oitavas=4)) - 0.5) / 0.03) ** 2)
    torcao = normalizar(np.hypot(rx, ry))
    luz = 0.5 + 0.30 * (torcao - 0.5) * 2 * 0.6 + 0.32 * veio
    return campo, np.clip(luz, 0, 1), None


def atmosfera(semente):
    """Névoa: ruído em várias frequências e amplitudes, de baixo contraste, sem bordas."""
    x, y = grade()
    rs = [Perlin(semente * 10 + k) for k in range(5)]
    e = 1.4
    wx = fbm(rs[0], x * e, y * e, oitavas=3)
    wy = fbm(rs[1], x * e + 3.1, y * e + 7.7, oitavas=3)
    base = (0.60 * fbm(rs[2], x * e + 0.8 * wx, y * e + 0.8 * wy, oitavas=3)
            + 0.30 * fbm(rs[3], x * e * 2.3 + 1.1 * wx, y * e * 2.3 + 1.1 * wy, oitavas=4)
            + 0.10 * fbm(rs[4], x * e * 6.0, y * e * 6.0, oitavas=3))
    campo = equalizar(base)
    luz = 0.5 + 0.5 * (normalizar(fbm(rs[4], x * 2.0 + 0.6 * wx, y * 2.0 + 0.6 * wy, oitavas=4)) - 0.5)
    return campo, luz, None


def vitral(semente):
    """Voronoi: células de vidro com contornos de chumbo, levemente tortos para parecer feitos à mão."""
    r = np.random.default_rng(semente)
    x, y = grade()
    # Pontos numa grade mexida (sem amontoar), uns 6 x 6 por lado.
    k = 6
    pts = np.array([((gx + 0.12 + 0.76 * r.random()) / k, (gy + 0.12 + 0.76 * r.random()) / k) for gy in range(k) for gx in range(k)])
    n = len(pts)
    valores = (r.permutation(n) + 0.5) / n
    tons = r.random(n)
    ruido = Perlin(semente)
    wx = x + 0.010 * fbm(ruido, x * 6, y * 6, oitavas=3)
    wy = y + 0.010 * fbm(ruido, x * 6 + 4.4, y * 6 + 1.9, oitavas=3)
    d = np.stack([np.hypot(wx - px, wy - py) for px, py in pts])
    ordem = np.argsort(d, axis=0)
    i1, i2 = ordem[0], ordem[1]
    d1 = np.take_along_axis(d, i1[None], 0)[0]
    d2 = np.take_along_axis(d, i2[None], 0)[0]
    # Distância até a divisa: (d2² - d1²) / (2 |p2 - p1|).
    dist = (d2 ** 2 - d1 ** 2) / (2 * np.hypot(*(pts[i2] - pts[i1]).T) + 1e-9)
    meia = 0.0062  # meia largura do chumbo, em frações do lado
    vidro = np.clip((dist - meia) / (1.6 / LADO), 0, 1)
    # Tom: um por célula, um pouco mais claro no meio dela (vidro iluminado por trás).
    centro = np.clip(1 - d1 / 0.16, 0, 1)
    tom = np.clip(0.30 + 0.40 * tons[i1] + 0.25 * centro, 0, 1)
    return valores[i1], tom, vidro


def sementes_fluido(n, r):
    """Mesma ideia de ferramentas/gerar_fundos.py: 2 cores lado a lado, 3 em volta do centro, 4 e 5 espalhadas."""
    if n == 1:
        return [(0.5, 0.5, 0)]
    if n == 2:
        return [(0.25, 0.5, 0), (0.75, 0.5, 1)]
    if n == 3:
        giro = r.random() * 2 * np.pi
        out = []
        for k in range(3):
            a = giro + k * 2 * np.pi / 3 + (r.random() - 0.5) * 0.5
            raio = 0.28 + r.random() * 0.12
            out.append((0.5 + np.cos(a) * raio, 0.5 + np.sin(a) * raio, k))
        return out
    # Grade 4 x 4 com cada ponto mexido dentro da sua célula. As cores são postas por lugar, para toda cor aparecer
    # na faixa deitada (linhas 1 e 2) e na faixa em pé (colunas 1 e 2): o miolo 2 x 2 fica com quatro cores
    # diferentes, e cada braço da cruz tem a quinta (se houver).
    rotulos = r.permutation(n)
    miolo = [(1, 1), (2, 1), (1, 2), (2, 2)]
    lados = [(0, 1), (0, 2), (3, 1), (3, 2)]
    pontas = [(1, 0), (2, 0), (1, 3), (2, 3)]
    cor = {}
    for (gx, gy), c in zip(miolo, r.permutation(4)):
        cor[(gx, gy)] = rotulos[c % n]
    for grupo in (lados, pontas):
        extras = [rotulos[k] for k in range(4, n)] + [rotulos[int(r.integers(n))] for _ in range(4 - (n - 4))]
        for lugar, c in zip(grupo, r.permutation(extras)):
            cor[lugar] = c
    out = []
    for gy in range(4):
        for gx in range(4):
            c = cor.get((gx, gy), rotulos[int(r.integers(n))])
            out.append(((gx + 0.15 + r.random() * 0.7) / 4, (gy + 0.15 + r.random() * 0.7) / 4, int(c)))
    return out


def fluido(n, semente):
    """Tinta não misturada (o shader da v0.6.0, agora calculado aqui): regiões de cor com divisas onduladas."""
    r = np.random.default_rng(semente)
    x, y = grade()
    rs = [Perlin(semente * 10 + k) for k in range(5)]
    s = sementes_fluido(n, r)
    qwx = x + (fbm(rs[0], x * 1.7, y * 1.7) * 0.5) * 0.28
    qwy = y + (fbm(rs[1], x * 1.7 + 5.2, y * 1.7 + 1.3) * 0.5) * 0.28
    d = np.stack([np.hypot(qwx - sx, qwy - sy) for sx, sy, _ in s])
    cores = np.array([c for _, _, c in s])
    if len(s) == 1:
        c1 = c2 = np.zeros(x.shape, int)
        dz = np.ones(x.shape)
    else:
        ordem = np.argsort(d, axis=0)
        d1 = np.take_along_axis(d, ordem[0][None], 0)[0]
        # A vizinha é a semente mais perto que tenha outra cor (duas manchas da mesma cor não fazem divisa).
        c1 = cores[ordem[0]]
        d2 = np.full(x.shape, 9.0)
        c2 = c1.copy()
        for k in range(1, len(s)):
            dk = np.take_along_axis(d, ordem[k][None], 0)[0]
            ck = cores[ordem[k]]
            novo = (ck != c1) & (d2 > 8)
            d2 = np.where(novo, dk, d2)
            c2 = np.where(novo, ck, c2)
        dz = d2 - d1
    wx = fbm(rs[2], x * 1.5, y * 1.5) * 0.5 + 0.5
    wy = fbm(rs[3], x * 1.5 + 5.2, y * 1.5 + 1.3) * 0.5 + 0.5
    f = fbm(rs[4], x * 2.4 + 3.2 * wx, y * 2.4 + 3.2 * wy) * 0.5 + 0.5
    f = normalizar(f) * 0.9 + 0.05
    return 10 * (5 * c1 + c2), f, np.clip(dz / 0.10, 0, 1)


# ---------------------------------------------------------------- conferência das faixas do meio
def recortes():
    """As áreas do quadrado que aparecem nos blocos: o quadrado, faixa deitada e faixa em pé (2,3:1)."""
    m = int(LADO / 2.3)
    a = (LADO - m) // 2
    return [np.s_[:, :], np.s_[a:a + m, :], np.s_[:, a:a + m]]


def nota_campo(campo):
    """Pior fração de área de uma cor, com 2 a 5 cores, em todos os recortes (quanto maior, melhor)."""
    pior = 1.0
    for rec in recortes():
        c = campo[rec]
        for n in range(2, 6):
            idx = np.minimum((c * n).astype(int), n - 1)
            pior = min(pior, np.bincount(idx.ravel(), minlength=n).min() / idx.size * n)
    return pior


def nota_fluido(n, r_canal):
    if n == 1:
        return 1.0
    c1 = r_canal // 50
    pior = 1.0
    for rec in recortes():
        idx = c1[rec]
        pior = min(pior, np.bincount(idx.ravel(), minlength=n).min() / idx.size * n)
    return pior


def byte(c):
    return np.clip(np.round(c * 255), 0, 255).astype(np.uint8)


def salvar(nome, canais, sem_perda):
    """Canais empilhados de cima para baixo, numa imagem em tons de cinza (LADO x LADO * canais)."""
    img = np.concatenate(canais, axis=0)
    if sem_perda:
        Image.fromarray(img, "L").save(SAIDA / f"{nome}.webp", lossless=True, quality=100, method=6)
    else:
        Image.fromarray(img, "L").save(SAIDA / f"{nome}.webp", quality=90, method=6)
    print(f"{nome}.webp  {(SAIDA / f'{nome}.webp').stat().st_size // 1024} KB")


def melhores(gerar, nota, candidatos, quantos):
    """Gera [candidatos] sementes e fica com as [quantos] de melhor nota."""
    resultados = []
    for s in candidatos:
        m = gerar(s)
        resultados.append((nota(m), s, m))
    resultados.sort(key=lambda t: -t[0])
    for nt, s, _ in resultados[:quantos]:
        print(f"  semente {s}: nota {nt:.2f}")
    return [m for _, _, m in resultados[:quantos]]


def main(so=None):
    """[so]: gera só um estilo (marmore, atmosfera, vitral ou fluido)."""
    SAIDA.mkdir(parents=True, exist_ok=True)
    for f in SAIDA.glob(f"{so or ''}*.webp"):
        f.unlink()
    for nome, gerar in (("marmore", marmore), ("atmosfera", atmosfera), ("vitral", vitral)):
        if so and so != nome:
            continue
        print(nome)
        for v, (campo, luz, extra) in enumerate(melhores(gerar, lambda m: nota_campo(m[0]), range(1, 8), VARIACOES)):
            canais = [byte(campo), byte(luz)] + ([] if extra is None else [byte(extra)])
            salvar(f"{nome}_{v}", canais, sem_perda=nome == "vitral")
    for n in range(1, 6):
        if so and so != "fluido":
            continue
        print(f"fluido n{n}")
        escolhidos = melhores(lambda s: fluido(n, s), lambda m: nota_fluido(n, m[0]), range(100 * n, 100 * n + (1 if n == 1 else 6)), 1 if n == 1 else VARIACOES)
        for v, (cores, f, dz) in enumerate(escolhidos):
            salvar(f"fluido_n{n}_{v}", [cores.astype(np.uint8), byte(f), byte(dz)], sem_perda=True)


if __name__ == "__main__":
    import sys

    main(sys.argv[1] if len(sys.argv) > 1 else None)
