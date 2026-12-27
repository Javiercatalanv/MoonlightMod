"""Pinta las texturas de las criaturas sobre el despliegue de sus modelos (cliente/Modelos.java).
Uso: python3 arte/criaturas.py. Pisa todas las que hace."""
from pathlib import Path
from PIL import Image

T = Path(__file__).parent.parent / "src/main/resources/assets/moonlight_cielo/textures/entity"
T.mkdir(parents=True, exist_ok=True)
P = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) for k, v in {
    "n": "0B1026", "m": "1B2450", "a": "2F3E7E", "b": "4F7FD9", "c": "7FC4F5", "h": "C9F0FF",
    "v": "4B2A7B", "V": "8A5BD1", "l": "C9A2F2", "r": "E76FB0", "s": "FFF6D8", "w": "FFFFFF",
    "k": "0A0C14", "K": "151926", "q": "252C40", "Q": "38425E", "g": "E3AC2E", "G": "A06A14", "y": "FFE27A"}.items()}

def caja(im, u, v, an, al, pr, color):
    """`color(cara, x, y, ancho, alto)` da letra y opacidad. Caras en el orden de Minecraft."""
    caras = {"arriba": (u + pr, v, an, pr), "abajo": (u + pr + an, v, an, pr), "derecha": (u, v + pr, pr, al),
        "frente": (u + pr, v + pr, an, al), "izquierda": (u + pr + an, v + pr, pr, al), "atras": (u + 2 * pr + an, v + pr, an, al)}
    for cara, (x0, y0, w, h) in caras.items():
        for y in range(h):
            for x in range(w):
                c, o = color(cara, x, y, w, h)
                im.putpixel((x0 + x, y0 + y), P[c] + (o,))

# Medusa: campana translúcida con estrellas adentro y borde claro
im = Image.new("RGBA", (64, 64))
def campana(cara, x, y, w, h):
    if cara == "abajo": return "V", 90
    if cara != "arriba" and y == h - 1: return ("h" if x % 3 else "w"), 235
    if (x * 7 + y * 11 + len(cara) * 3) % 23 == 0: return "s", 255
    if cara == "arriba": return ("c" if (x + y) % 3 else "h"), 170
    return ("l" if y < 1 else "c" if y < 3 else "b"), 160
caja(im, 0, 0, 12, 6, 12, campana)
caja(im, 0, 18, 8, 2, 8, lambda cara, x, y, w, h: (("w" if (x * 5 + y * 3) % 17 == 0 else "l"), 190))
caja(im, 32, 18, 6, 6, 6, lambda cara, x, y, w, h: ("r" if 1 < x < 4 and 1 < y < 4 else "l" if 0 < x < 5 and 0 < y < 5 else "V", 235))
for n in range(8):
    for y in range(10):
        for cara in (0, 2):
            for x in range(2):
                if x == 1 and (y + n) % 3 == 0 and y > 3: continue
                im.putpixel((n * 8 + cara + x, 32 + y), P["lcVb"[(n + y // 3) % 4]] + (230 - y * 17,))
im.save(T / "medusa_estelar.png")

# Zorro: blanco azulado, puntas oscuras, una luna en la frente
im = Image.new("RGBA", (64, 64))
def pelo(oscuro=0):
    def f(cara, x, y, w, h):
        if cara == "abajo": return "w", 255
        if cara == "arriba": return ("b" if x in (w // 2 - 1, w // 2) else "c" if (x + y) % 4 == 0 else "h"), 255
        return ("a" if y >= h - oscuro else "h" if y < h // 2 else "w") if (x * 3 + y * 5) % 11 else "c", 255
    return f
caja(im, 0, 0, 8, 6, 6, pelo())
caja(im, 28, 0, 4, 3, 3, lambda cara, x, y, w, h: ("n" if cara == "frente" and y == 0 and x in (1, 2) else "w", 255))
for u in (42, 50): caja(im, u, 0, 3, 4, 1, lambda cara, x, y, w, h: (("m" if y < 2 else "l" if cara == "frente" and x == 1 else "b"), 255))
for x, y, c in ((7, 9, "n"), (12, 9, "n"), (7, 8, "b"), (12, 8, "b"), (9, 7, "s"), (10, 7, "s"), (9, 6, "s")): im.putpixel((x, y), P[c] + (255,))
caja(im, 0, 12, 6, 6, 12, pelo())
def cola(cara, x, y, w, h):
    if cara == "atras": return "w", 255
    if cara == "frente": return "c", 255
    lejos = {"arriba": h - 1 - y, "abajo": h - 1 - y, "derecha": w - 1 - x, "izquierda": x}[cara]
    lejos = 9 - lejos if cara in ("arriba", "abajo") else lejos
    return ("h" if lejos < 4 else "c" if lejos < 6 else "b" if lejos < 8 else "V"), 255
caja(im, 0, 30, 5, 5, 10, cola)
caja(im, 36, 12, 2, 6, 2, lambda cara, x, y, w, h: ("h" if y < 2 else "b" if y < 4 else "m", 255))
im.save(T / "zorro_lunar.png")

# Sombra: noche con forma de persona; solo se le ven los ojos y unas estrellas
im = Image.new("RGBA", (64, 64))
def noche(cara, x, y, w, h):
    k = (x * 13 + y * 7 + len(cara) * 5) % 29
    return ("c" if k == 0 else "V" if k == 7 else "v" if y >= h - 2 and (x + y) % 2 else "m" if (x + 2 * y) % 5 == 0 else "n"), 255
caja(im, 0, 0, 8, 8, 8, noche)
for x in (9, 10, 13, 14): im.putpixel((x, 12), P["r"] + (255,)); im.putpixel((x, 11), P["n"] + (255,))
for x in (10, 13): im.putpixel((x, 12), P["w"] + (255,))
caja(im, 16, 16, 8, 12, 4, noche); caja(im, 40, 16, 4, 12, 4, noche); caja(im, 0, 16, 4, 12, 4, noche)
im.save(T / "sombra.png")

# Eclipse: una bola negra con un ojo, y la corona de luz detrás
import math
im = Image.new("RGBA", (256, 128))
def negro(cara, x, y, w, h):
    k = (x * 17 + y * 31 + len(cara) * 7) % 41
    return ("V" if k == 0 else "v" if k in (5, 19) or min(x, y, w - 1 - x, h - 1 - y) == 0 else "m" if (x + 3 * y) % 7 == 0 else "n"), 255
caja(im, 0, 0, 20, 16, 16, negro); caja(im, 72, 0, 16, 20, 16, negro); caja(im, 136, 0, 16, 16, 20, negro)
for y in range(16):   # el ojo, en el frente de la caja que más sobresale
    for x in range(16):
        dx, dy = abs(x - 7.5), abs(y - 7.5)
        if dx / 6.5 + (dy / 3.6) ** 1.4 < 1:
            c = "n" if dx < 1 and dy < 3 else "s" if dx < 2.6 else "r" if dx < 4.6 else "V"
            im.putpixel((136 + 20 + x, 20 + y), P[c] + (255,))
for lado in (0, 48):
    for y in range(48):
        for x in range(48):
            dx, dy = x - 23.5, y - 23.5; r = math.hypot(dx, dy); g = math.atan2(dy, dx)
            punta = 16 + 4 * abs(math.cos(g * 4)) ** 3 + 3 * abs(math.cos(g * 7 + 1)) ** 5
            if r > punta: continue
            k = (r - 9) / (punta - 9); c = "w" if k < .25 else "s" if k < .5 else "r" if k < .75 else "V"
            im.putpixel((lado + x, 40 + y), P[c] + (int(255 * min(1, 1.25 - k * .8)),))
im.save(T / "eclipse.png")

# Los del castillo. Cada uno lleva aparte lo que brilla.
def sobre(im, dato):
    for (x, y), c in dato.items(): im.putpixel((x, y), P[c] + (255,))
def placa(claro, medio, hondo, borde):
    def f(cara, x, y, w, h):
        o = min(x, y, w - 1 - x, h - 1 - y)
        if o == 0: return borde if (x + y) % 9 else claro, 255
        return (claro if y < h * .3 else medio if y < h * .7 else hondo) if (x * 5 + y * 3) % 13 else medio, 255
    return f
def persona(nombre, base, peto, tela, detalle, ancho):
    im, luz = Image.new("RGBA", (128, 128)), Image.new("RGBA", (128, 128))
    caja(im, 0, 0, 8, 8, 8, lambda *a: ("n", 255))
    caja(im, 16, 16, 8, 12, 4, base); caja(im, 40, 16, 4, 12, 4, base); caja(im, 0, 16, 4, 12, 4, base)
    caja(im, 64, 0, 9, 9, 9, peto); caja(im, 64, 18, 9, 8, 5, peto); caja(im, 64, 32, 6 + ancho, 5, 6, peto)
    for v in (18, 26):
        for lado in (0, 8):
            for y in range(8):
                for x in range(8):
                    if y < 8 - abs(x - 3.5) * .9 + 1.5: im.putpixel((92 + lado + x, v + y), P[tela if x not in (0, 7) else detalle] + (255,))
    return im, luz
# Caballero: placas celestes, visor en ranura y un emblema de luna en el pecho
im, luz = persona("moon_knight", placa("b", "a", "m", "n"), placa("h", "c", "b", "a"), "v", "V", 0)
for v in (0, 3, 6):
    for y in range(v, min(v + 8, 8)):
        for x in range(100, 118): im.putpixel((x, y), P["s"] + (255,))
for x in range(75, 80):   # frente del yelmo: x 73..81, y 9..17
    for y in (12, 13): im.putpixel((x, y), P["n"] + (255,))
for y in range(14, 18): im.putpixel((77, y), P["n"] + (255,))
sobre(luz, {(75, 12): "h", (76, 12): "w", (78, 12): "w", (79, 12): "h"})
luna = {(72, 24), (71, 25), (71, 26), (71, 27), (72, 28), (73, 29), (74, 29), (73, 23), (74, 23)}
for q in luna: im.putpixel(q, P["s"] + (255,)); luz.putpixel(q, P["s"] + (255,))
im.save(T / "moon_knight.png"); luz.save(T / "moon_knight_brillo.png")
# Rey: placas casi negras con filos y vetas azules que brillan, corona dorada, capa con estrellas y un disco de luna detrás
im, luz = persona("moon_king", placa("q", "K", "k", "k"), placa("Q", "q", "K", "b"), "K", "b", 2)
def veta(puntos):
    for q in puntos: im.putpixel(q, P["c"] + (255,)); luz.putpixel(q, P["b"] + (255,))
# En el peto (frente: x 69..77, y 23..30), una luna creciente y dos vetas que bajan de los hombros; y en brazos, piernas y hombreras
veta([(72, 24), (71, 25), (71, 26), (71, 27), (72, 28), (73, 29), (74, 29), (73, 24), (70, 23), (76, 24), (76, 25), (75, 26)])
veta([(x, y) for x0, y0 in ((44, 20), (4, 20)) for x, y in ((x0 + 1, y0 + 3), (x0 + 1, y0 + 4), (x0 + 2, y0 + 5), (x0 + 2, y0 + 6), (x0 + 1, y0 + 7), (x0 + 1, y0 + 8))])
veta([(x, 40) for x in range(71, 77)])
for y in range(0, 10):
    for x in range(100, 122): im.putpixel((x, y), P["y" if y % 5 < 2 or (x + 2 * y) % 7 == 0 else "G" if y == 9 else "g"] + (255,)); luz.putpixel((x, y), (96, 66, 14, 255))
for y in range(11, 16):
    for x in range(74, 81): im.putpixel((x, y), P["n"] + (255,))
for q in ((75, 12), (76, 13), (79, 12), (78, 13)): im.putpixel(q, P["h"] + (255,)); luz.putpixel(q, P["c"] + (255,))
for lado in (0, 24):
    for y in range(24):
        for x in range(24):
            r = math.hypot(x - 11.5, y - 11.5); g = math.atan2(y - 11.5, x - 11.5)
            if 7.6 < r < 9.4 or 9.4 <= r < 11.6 and math.cos(g * 8) > .55:
                c = "h" if r < 8.6 else "c"
                im.putpixel((lado + x, 64 + y), P[c] + (255,)); luz.putpixel((lado + x, 64 + y), P["b" if r > 8.6 else "c"] + (255,))
for lado in (0, 14):
    for y in range(22):
        for x in range(14):
            if y > 18 and (x * 3 + y) % 5 < y - 18: continue
            estrella = (x * 11 + y * 7) % 37 == 0
            im.putpixel((48 + lado + x, 64 + y), P["h" if estrella else "b" if x in (0, 13) else "a" if y > 14 and (x + y) % 3 == 0 else "K" if y < 5 else "n"] + (255,))
            if estrella: luz.putpixel((48 + lado + x, 64 + y), P["h"] + (255,))
im.save(T / "moon_king.png"); luz.save(T / "moon_king_brillo.png")

# Lo que acompaña al rey cuando pasa por la sombra: el charco, la luna que carga y el rayo
def mezcla(a, b, k): return tuple(round(p + (q - p) * k) for p, q in zip(P[a], P[b]))
im = Image.new("RGBA", (32, 32))
for y in range(32):
    for x in range(32):
        dx, dy = x - 15.5, y - 15.5; g = math.atan2(dy, dx); r = math.hypot(dx, dy) / (12.6 + 1.6 * math.sin(g * 5) + 1.2 * math.sin(g * 3 + 1))
        if r < 1: im.putpixel((x, y), (P["b"] if r > .9 else P["m"] if r > .74 else P["k"]) + (235 if r < .9 else 200,))
im.save(T / "moon_king_charco.png")
im = Image.new("RGBA", (32, 32))
for y in range(32):
    for x in range(32):
        dx, dy = x - 15.5, y - 15.5; r = math.hypot(dx, dy); g = math.atan2(dy, dx)
        creciente = r < 9.2 and math.hypot(dx - 3.6, dy + 1.6) > 7.4
        if creciente: im.putpixel((x, y), (P["w"] if r < 8.2 else P["h"]) + (255,))
        elif 11.6 < r < 12.8: im.putpixel((x, y), P["c"] + (230,))
        elif 12.8 <= r < 15.6 and math.cos(g * 8) > .93: im.putpixel((x, y), P["h"] + (220,))
        elif r < 15.5: im.putpixel((x, y), P["b"] + (int(95 * (1 - r / 15.5) + 12),))
im.save(T / "moon_king_luna.png")
im = Image.new("RGBA", (16, 16))
for y in range(16):
    r = abs(y - 7.5) / 8
    c, o = (P["w"], 255) if r < .25 else (P["h"], 235) if r < .45 else (P["c"], 170) if r < .7 else (P["b"], 80)
    for x in range(16): im.putpixel((x, y), c + (o,))
im.save(T / "moon_king_rayo.png")
