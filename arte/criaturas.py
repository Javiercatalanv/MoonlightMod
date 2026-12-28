"""Pinta las texturas de las criaturas sobre el despliegue de sus modelos (cliente/Modelos.java).
Uso: python3 arte/criaturas.py. Pisa todas las que hace, menos las del Moon King y el Moon Knight."""
from pathlib import Path
from PIL import Image

T = Path(__file__).parent.parent / "src/main/resources/assets/moonlight_cielo/textures/entity"
T.mkdir(parents=True, exist_ok=True)
P = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) for k, v in {
    "n": "0B1026", "m": "1B2450", "a": "2F3E7E", "b": "4F7FD9", "c": "7FC4F5", "h": "C9F0FF",
    "v": "4B2A7B", "V": "8A5BD1", "l": "C9A2F2", "r": "E76FB0", "s": "FFF6D8", "w": "FFFFFF",
    "k": "0A0C14", "K": "151926", "q": "252C40", "Q": "38425E", "g": "E3AC2E", "G": "A06A14", "y": "FFE27A", "o": "F0892B", "O": "B4471A"}.items()}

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

# Eclipse: una bola con un ojo, y la corona de luz detrás. En la última fase es un sol y una luna.
import math
def astro(piel, ojo, corona, puntas):
    """`ojo`: pupila, brillo, iris y borde. `corona`: de adentro hacia afuera. `puntas`: base, y cuánto sobresalen."""
    im = Image.new("RGBA", (256, 128))
    caja(im, 0, 0, 20, 16, 16, piel); caja(im, 72, 0, 16, 20, 16, piel); caja(im, 136, 0, 16, 16, 20, piel)
    for y in range(16):   # el ojo, en el frente de la caja que más sobresale
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            if dx / 6.5 + (dy / 3.6) ** 1.4 < 1:
                c = ojo[0] if dx < 1 and dy < 3 else ojo[1] if dx < 2.6 else ojo[2] if dx < 4.6 else ojo[3]
                im.putpixel((136 + 20 + x, 20 + y), P[c] + (255,))
    base, larga, corta = puntas
    for lado in (0, 48):
        for y in range(48):
            for x in range(48):
                dx, dy = x - 23.5, y - 23.5; r = math.hypot(dx, dy); g = math.atan2(dy, dx)
                punta = base + larga * abs(math.cos(g * 4)) ** 3 + corta * abs(math.cos(g * 7 + 1)) ** 5
                if r > punta: continue
                k = (r - 9) / (punta - 9); c = corona[0] if k < .25 else corona[1] if k < .5 else corona[2] if k < .75 else corona[3]
                im.putpixel((lado + x, 40 + y), P[c] + (int(255 * min(1, 1.25 - k * .8)),))
    return im

def borde(x, y, w, h): return min(x, y, w - 1 - x, h - 1 - y)
def negro(cara, x, y, w, h):
    k = (x * 17 + y * 31 + len(cara) * 7) % 41
    return ("V" if k == 0 else "v" if k in (5, 19) or borde(x, y, w, h) == 0 else "m" if (x + 3 * y) % 7 == 0 else "n"), 255
def dorado(cara, x, y, w, h):
    # Manchas que se retuercen, más claras hacia el medio de cada cara.
    k = math.sin(x * .5 + 1.4 * math.sin(y * .35 + len(cara))) + math.cos(y * .45 + 1.2 * math.sin(x * .3)) + borde(x, y, w, h) * .22
    return ("O" if borde(x, y, w, h) == 0 and k < .2 else "o" if k < .3 else "g" if k < 1 else "y" if k < 2.6 else "s"), 255
CRATERES = ((4, 4, 2.6), (11, 5, 1.7), (13, 12, 2.4), (5, 12, 1.8), (17, 8, 1.6), (9, 17, 1.9))
def lunar(cara, x, y, w, h):
    for cx, cy, r in CRATERES:
        lejos = math.hypot(x - cx, y - cy)
        if lejos < r: return ("b" if y < cy and lejos > r - 1.1 else "c"), 255
    return ("b" if borde(x, y, w, h) == 0 else "w" if (x * 7 + y * 11 + len(cara)) % 13 == 0 else "h"), 255

astro(negro, "nsrV", "wsrV", (16, 4, 3)).save(T / "eclipse.png")
im = astro(dorado, "nyOn", "wyoO", (14, 8, 2))
def luz(cara, x, y, w, h): return ("w" if (x + y) % 5 == 0 else "s" if y % 3 else "y"), 255
caja(im, 100, 40, 3, 8, 3, luz); caja(im, 116, 40, 2, 14, 2, luz)
im.save(T / "eclipse_sol.png")
astro(lunar, "nwam", "whcb", (18, 1.5, 1)).save(T / "eclipse_luna.png")

# El Moon King y el Moon Knight (y sus capas de brillo) son arte definitivo, hecho a mano: este script no los toca.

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

# El Moon Knight de sombra: el mismo dibujo del Moon Knight, con los colores oscuros y los brillos del rey.
# Si alguna vez llega pintado a mano, se borra esta parte y se anota como arte definitivo.
A_SOMBRA = {"FCFAFF": "43637B", "E8E3FB": "2C445C", "C6BFE3": "1B2C42", "A69DD0": "14233A", "8379B6": "111D31", "60569A": "0C1222", "403575": "0C1222",
    "292262": "0A0F1C", "191549": "060914", "0A0825": "04060D", "51C9FF": "26BCCC", "A4F6FF": "C4FFFF", "417AD9": "19828B"}
for de, a in (("moon_knight", "moon_knight_sombra"), ("moon_knight_brillo", "moon_knight_sombra_brillo")):
    im = Image.open(T / f"{de}.png").convert("RGBA")
    for y in range(im.height):
        for x in range(im.width):
            p = im.getpixel((x, y)); c = A_SOMBRA.get("%02X%02X%02X" % p[:3])
            if p[3] and c: im.putpixel((x, y), tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (p[3],))
    im.save(T / f"{a}.png")
