"""Gera os mapas dos fundos do contador de vida do Magic (app/src/main/assets/fundos).

Os mapas não têm cor: o app pinta cada um com as cores do deck uma vez só (quando o jogador escolhe o estilo ou as
cores) e guarda o resultado como imagem parada. Assim nenhum ruído é calculado no celular.

Cada mapa é uma imagem em tons de cinza com os canais empilhados (LADO de largura, LADO por canal de altura). Os que
guardam índices são WebP sem perda (todos, hoje).

- marmore_nN_V (um conjunto por número de cores): 1º = 10 * (5 * cor1 + cor2) (a cor da região e a do outro lado da
  divisa mais perto), 2º = tom (camadas), 3º = distância até a divisa.
- atmosfera_nN_V: 1º = cores empacotadas como no mármore, 2º = luz da fumaça (0 = preto), 3º = mistura com a
  cor vizinha (255 = metade de cada).
- vitral_V: 1º = posição da peça no degradê de cores (com N cores, cada cor fica com a mesma quantidade de peças),
  2º = variação própria da peça (brilho e saturação), 3º = luz dentro da peça, 4º = vidro (255) ou chumbo (0).
- fluido_nN_V (um conjunto por número de cores, N de 1 a 5): 1º = 10 * (5 * cor1 + cor2) (a cor da região e a da
  vizinha mais perto), 2º = ruído de tinta, 3º = distância até a divisa entre as regiões.

Os blocos do contador vão de quase quadrados a faixas 2,3:1 deitadas ou em pé, e o app corta o mapa quadrado pelo
centro. Por isso cada variação é escolhida (entre várias sementes) para que toda cor apareça também nas faixas do
meio.

Uso (precisa de numpy, scipy e Pillow):  python ferramentas/gerar_fundos.py [marmore|atmosfera|vitral|fluido]
"""
import pathlib

import numpy as np
from PIL import Image

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SAIDA = RAIZ / "app/src/main/assets/fundos"
LADO = 768
VARIACOES = 3
VARIACOES_POR_COR = 2  # mármore e atmosfera têm um conjunto por número de cores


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
def billow(ruido, x, y, oitavas=8, ganho=0.52, lac=2.07):
    """Ruído fractal "billow" (soma de |ruído|): bolhas arredondadas em várias escalas, como fumaça ou couve-flor."""
    s = np.zeros_like(x)
    amp = 0.5
    total = 0.0
    for k in range(oitavas):
        s += amp * np.abs(ruido(x + 31.7 * k, y - 17.3 * k))
        total += amp
        x, y = x * lac, y * lac
        amp *= ganho
    return s / total


def empacotar(c1, c2):
    """As duas cores de um pixel num canal: 10 * (5 * cor1 + cor2)."""
    return (10 * (5 * c1 + c2)).astype(np.uint8)


def vizinha_pela_divisa(rotulo, cores_rot):
    """Distância (px) até a divisa mais perto entre rótulos diferentes e a cor do outro lado dela."""
    from scipy import ndimage
    pad = np.pad(rotulo, 1, mode="edge")
    divisa = np.zeros(rotulo.shape, bool)
    outro = rotulo.copy()
    for v in (pad[1:-1, 2:], pad[1:-1, :-2], pad[2:, 1:-1], pad[:-2, 1:-1]):
        dif = (v != rotulo) & ~divisa
        outro = np.where(dif, v, outro)
        divisa |= dif
    dist, (iy, ix) = ndimage.distance_transform_edt(~divisa, return_indices=True)
    rot_divisa = rotulo[iy, ix]
    # Do lado de cá, a vizinha é o rótulo do outro lado da divisa mais perto.
    viz = np.where(rot_divisa == rotulo, outro[iy, ix], rot_divisa)
    return dist, cores_rot(viz)


# ---------------------------------------------------------------- tinta marmorizada
def centros_por_cor(n, r, distancia):
    """Um centro por cor em volta do meio do quadrado (toda cor aparece também nas faixas cortadas pelo meio)."""
    giro = r.random() * 2 * np.pi
    return [(0.5 + distancia * np.cos(giro + k * 2 * np.pi / n + (r.random() - 0.5) * 0.4),
             0.5 + distancia * np.sin(giro + k * 2 * np.pi / n + (r.random() - 0.5) * 0.4)) for k in range(n)]


def marmore(n, semente):
    """
    Tinta marmorizada organizada como o vitral e o atmosférico: cada cor na sua região, com divisas onduladas e
    redemoinhos que deixam só uma leve invasão de uma cor na vizinha. Dentro de cada cor, camadas mais claras e mais
    escuras correndo junto do fluxo, como tinta acrílica. Sem veios.
    Canais: 1º cores (empacotadas), 2º tom, 3º distância à divisa (borda suave).
    """
    r = np.random.default_rng(semente)
    x, y = grade()
    rs = [Perlin(semente * 10 + k) for k in range(6)]
    # Duas camadas de distorção, mais fracas que as de antes: as regiões continuam inteiras.
    qx = fbm(rs[0], x * 1.6, y * 1.6, oitavas=4)
    qy = fbm(rs[1], x * 1.6 + 5.2, y * 1.6 + 1.3, oitavas=4)
    px = x + 0.14 * qx
    py = y + 0.14 * qy
    wx = fbm(rs[2], px * 3.0 + 1.7, py * 3.0 + 9.2, oitavas=4)
    wy = fbm(rs[3], px * 3.0 + 8.3, py * 3.0 + 2.8, oitavas=4)
    px = px + 0.07 * wx
    py = py + 0.07 * wy
    # Redemoinhos pequenos: puxam fios de uma cor para dentro da vizinha.
    for _ in range(4):
        cx, cy = 0.15 + 0.7 * r.random(), 0.15 + 0.7 * r.random()
        forca = (0.6 + 0.4 * r.random()) * r.choice([-1, 1]) * 3.0
        raio = 0.07 + 0.07 * r.random()
        dx, dy = px - cx, py - cy
        t = forca * np.exp(-(dx * dx + dy * dy) / raio ** 2)
        c, s_ = np.cos(t), np.sin(t)
        px, py = cx + dx * c - dy * s_, cy + dx * s_ + dy * c
    if n == 1:
        c1 = c2 = np.zeros(x.shape, int)
        dist = np.full(x.shape, 99.0)
    else:
        centros = centros_por_cor(n, r, 0.26)
        # Cada cor empurra a divisa com um ruído próprio: bordas onduladas, com dentes e fios entrando na vizinha.
        d = np.stack([np.hypot(px - cx, py - cy) + 0.16 * fbm(Perlin(semente * 10 + 30 + k), px * 1.3, py * 1.3, oitavas=3) + 0.07 * fbm(Perlin(semente * 10 + 20 + k), px * 3.6, py * 3.6, oitavas=5) for k, (cx, cy) in enumerate(centros)])
        c1 = np.argmin(d, axis=0)
        dist, c2 = vizinha_pela_divisa(c1, lambda rot: rot)
    # Camadas de tom: faixas finas que seguem o fluxo (uma direção por variação), mais um ruído fino.
    a = r.random() * np.pi
    f = px * np.cos(a) + py * np.sin(a)
    sub = f * 9.0 + 1.1 * fbm(rs[4], px * 2.5, py * 2.5, oitavas=4)
    camada = np.abs((sub % 1.0) - 0.5) * 2
    tom = 0.5 + 0.26 * (camada - 0.5) + 0.14 * fbm(rs[5], px * 7, py * 7, oitavas=4)
    return [empacotar(c1, c2), byte(np.clip(tom, 0, 1)), byte(np.clip(dist / 2.5, 0, 1))]


# ---------------------------------------------------------------- atmosférico
def atmosfera(n, semente):
    """
    Bombas de fumaça: cada cor é uma nuvem vinda de uma região, sobre fundo preto, com volume de couve-flor (billow
    com muitas oitavas) iluminado de cima à esquerda; nas divisas, uma faixa estreita de mistura.
    Canais: 1º cores (empacotadas), 2º luz da fumaça (0 = preto), 3º mistura com a vizinha (255 = metade).
    """
    from scipy import ndimage
    r = np.random.default_rng(semente)
    x, y = grade()
    rs = [Perlin(semente * 10 + k) for k in range(4 + n)]
    if n == 1:
        centros = [(0.5 + 0.18 * np.cos(t), 0.5 + 0.18 * np.sin(t)) for t in r.random() * 6.28 + np.arange(3) * 2.09]
        cores = [0, 0, 0]
        raio = 0.62
    else:
        giro = r.random() * 2 * np.pi
        dist_c = 0.24 if n <= 3 else 0.27
        centros = [(0.5 + dist_c * np.cos(giro + k * 2 * np.pi / n + (r.random() - 0.5) * 0.4),
                    0.5 + dist_c * np.sin(giro + k * 2 * np.pi / n + (r.random() - 0.5) * 0.4)) for k in range(n)]
        cores = list(range(n))
        raio = 0.62 if n <= 3 else 0.56
    wx = fbm(rs[0], x * 2.2, y * 2.2, oitavas=4) * 0.10
    wy = fbm(rs[1], x * 2.2 + 4.1, y * 2.2 + 7.7, oitavas=4) * 0.10
    infl = np.stack([np.exp(-((x + wx - cx) ** 2 + (y + wy - cy) ** 2) / raio ** 2) for cx, cy in centros])
    uniao = 1 - np.prod(1 - infl, axis=0)
    # Couve-flor: billow em muitas escalas, levemente distorcido.
    # Bolhas grandes (o volume de cada nuvem) e bolhas pequenas por cima delas (o detalhe de couve-flor).
    grande = normalizar(billow(rs[2], (x + 0.6 * wx) * 1.5, (y + 0.6 * wy) * 1.5, oitavas=4, ganho=0.45))
    fino = normalizar(billow(rs[3], (x + 0.3 * wx) * 5.0, (y + 0.3 * wy) * 5.0, oitavas=6))
    b = 0.68 * grande + 0.32 * fino
    altura = uniao * 1.15 + (b - 0.5) * 0.95
    # A fumaça cobre a área toda: o preto só aparece no fundo dos vincos mais fundos.
    dens = np.clip((altura - 0.05) / 0.55, 0, 1)
    dens = dens * dens * (3 - 2 * dens)
    # Luz: normais do relevo (densidade + bolhas), luz de cima à esquerda, e oclusão nas reentrâncias.
    h = dens * 0.45 + (0.75 * grande + 0.25 * fino) * dens
    h = ndimage.gaussian_filter(h, 1.0)
    gy, gx = np.gradient(h * LADO * 0.014)
    nz = 1 / np.sqrt(gx * gx + gy * gy + 1)
    luzdir = np.array([-0.55, -0.60, 0.58])
    luzdir /= np.linalg.norm(luzdir)
    difusa = np.clip((-gx * luzdir[0] - gy * luzdir[1] + luzdir[2]) * nz, 0, 1)
    media = ndimage.gaussian_filter(h, LADO * 0.02)
    oclusao = np.clip(1 - (media - h) * 3.2, 0.2, 1)
    # Topos das bolhas claros, vincos escuros (o billow tem vales finos e morros redondos), mais a luz direcional.
    relevo = (0.62 * grande + 0.38 * fino) ** 1.35
    luz = dens * (0.14 + 0.86 * relevo) * (0.45 + 0.55 * difusa) * oclusao
    luz = np.clip(luz / np.percentile(luz, 99.5), 0, 1)
    # Cor: a nuvem mais forte no pixel, com divisa ondulada pelo próprio relevo da fumaça.
    pesos = infl * np.exp(1.2 * np.stack([fbm(rs[4 + (k % n)], x * 2 + k * 5.1, y * 3 - k * 2.3, oitavas=4) for k in range(len(centros))]))
    if n == 1:
        c1 = c2 = np.zeros(x.shape, int)
        mistura = np.zeros(x.shape)
    else:
        ordem = np.argsort(-pesos, axis=0)
        p1 = np.take_along_axis(pesos, ordem[0][None], 0)[0]
        p2 = np.take_along_axis(pesos, ordem[1][None], 0)[0]
        cores_a = np.array(cores)
        c1, c2 = cores_a[ordem[0]], cores_a[ordem[1]]
        razao = p2 / (p1 + 1e-9)
        mistura = np.clip((razao - 0.80) / 0.20, 0, 1) ** 1.5
    return [empacotar(c1, c2), byte(luz), byte(mistura)]


# ---------------------------------------------------------------- vitral
def vitral(semente):
    """
    Vitral iluminado por trás: peças irregulares de tamanhos variados (Voronoi de pontos espalhados com densidade
    variável e bordas tortas), chumbo de largura uniforme, e em cada peça brilho próprio, mancha de luz e estrias.
    As cores fazem zonas grandes em degradê pelo plano (valor da peça = posição num campo suave).
    Canais: 1º posição da peça no degradê, 2º variação própria da peça, 3º luz dentro da peça, 4º vidro (0 = chumbo).
    """
    from scipy.spatial import cKDTree
    r = np.random.default_rng(semente)
    x, y = grade()
    rs = [Perlin(semente * 10 + k) for k in range(6)]
    # Pontos com espaçamento variável (peças grandes e pequenas).
    dens = Perlin(semente * 10 + 9)
    pts = []
    for _ in range(6000):
        p = r.random(2) * 1.1 - 0.05
        d = np.clip(0.5 + 0.9 * fbm(dens, np.array([p[0] * 1.6]), np.array([p[1] * 1.6]), oitavas=3)[0], 0, 1)
        minimo = 0.045 + 0.085 * d ** 1.3
        if all((p[0] - q[0]) ** 2 + (p[1] - q[1]) ** 2 > minimo ** 2 for q in pts):
            pts.append(p)
    pts = np.array(pts)
    m = len(pts)
    # Bordas imperfeitas: o Voronoi é medido num plano levemente torto.
    wx = x + 0.010 * fbm(rs[0], x * 6, y * 6, oitavas=3)
    wy = y + 0.010 * fbm(rs[1], x * 6 + 3.3, y * 6 + 8.1, oitavas=3)
    arvore = cKDTree(pts)
    (d1, d2), (i1, i2) = (lambda dd, ii: ((dd[..., 0], dd[..., 1]), (ii[..., 0], ii[..., 1])))(*arvore.query(np.stack([wx, wy], -1), k=2))
    borda = (d2 ** 2 - d1 ** 2) / (2 * np.hypot(*(pts[i2] - pts[i1]).T) + 1e-9)
    meia = 0.0050
    vidro = np.clip((borda - meia) / (1.4 / LADO), 0, 1)
    # Degradê de zonas: projeção numa direção diagonal mais um ondulado grande, equalizado entre as peças.
    a = np.pi / 4 + (r.random() - 0.5) * 0.6 + (np.pi / 2) * r.integers(4)
    campo_p = pts[:, 0] * np.cos(a) + pts[:, 1] * np.sin(a) + 0.18 * fbm(rs[2], pts[:, 0] * 1.5, pts[:, 1] * 1.5, oitavas=3)
    valor = (np.argsort(np.argsort(campo_p)) + 0.5) / m
    propria = r.random(m)
    # Luz: fundo de luz desigual, uma mancha de brilho por peça, estrias de refração numa direção própria.
    fundo = normalizar(fbm(rs[3], x * 1.6, y * 1.6, oitavas=4))
    gx = pts[:, 0] + (r.random(m) - 0.5) * 0.05
    gy = pts[:, 1] + (r.random(m) - 0.5) * 0.05
    graio = 0.03 + 0.05 * r.random(m)
    gforca = 0.3 + 0.7 * r.random(m) ** 2
    mancha = gforca[i1] * np.exp(-((x - gx[i1]) ** 2 + (y - gy[i1]) ** 2) / graio[i1] ** 2)
    ang = r.random(m) * np.pi
    ca, sa = np.cos(ang)[i1], np.sin(ang)[i1]
    u = x * ca + y * sa
    v = -x * sa + y * ca
    estria = fbm(rs[4], u * 70 + i1 * 3.7, v * 7, oitavas=3)
    ondula = fbm(rs[5], x * 18, y * 18, oitavas=3)
    sombra_borda = np.clip(borda / 0.02, 0, 1) ** 0.5
    luz = (0.28 + 0.30 * fundo + 0.45 * mancha + 0.10 * estria + 0.07 * ondula + 0.15 * (propria[i1] - 0.5)) * (0.8 + 0.2 * sombra_borda)
    return [byte(valor[i1]), byte(propria[i1]), byte(np.clip(luz, 0, 1)), byte(vidro)]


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
    if so in (None, "vitral"):
        print("vitral")
        for v, canais in enumerate(melhores(vitral, lambda m: nota_campo(m[0] / 255.0), range(1, 7), VARIACOES)):
            salvar(f"vitral_{v}", canais, sem_perda=True)
    for nome, gerar in (("marmore", marmore), ("atmosfera", atmosfera)):
        if so and so != nome:
            continue
        for n in range(1, 6):
            print(f"{nome} n{n}")
            sementes = range(1000 * n + (0 if nome == "marmore" else 500), 1000 * n + (0 if nome == "marmore" else 500) + 5)
            for v, canais in enumerate(melhores(lambda s: gerar(n, s), lambda m: nota_fluido(n, m[0].astype(int)), sementes, VARIACOES_POR_COR)):
                salvar(f"{nome}_n{n}_{v}", canais, sem_perda=True)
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
