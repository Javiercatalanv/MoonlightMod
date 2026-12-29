#!/usr/bin/env python3
"""Planos y video desde arriba de las tres propuestas de la fase III. Los números salen de Juicio.java, Prision.java y Orbitas.java, y las
personas de la simulación.

    java -cp /tmp/fase3 Simula traza > /tmp/traza.txt
    python3 docs/aelyra/fase3/dibuja.py /tmp/traza.txt [video.mp4]
"""
import math, re, subprocess, sys
from collections import defaultdict
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

AQUI = Path(__file__).resolve().parent


def numeros(clase):
    codigo, n = (AQUI / f"{clase}.java").read_text("utf8"), {}
    for tipo, lista in re.findall(r"static final (int|double|float|int\[\]|double\[\]) ([^;]+);", codigo):
        for nombre, valor in re.findall(r"(\w+) = (\{[^}]*\}|[^,{]+)", lista):
            valor = valor.replace("F", "") if re.fullmatch(r"[\d.]+F", valor) else valor
            n[nombre] = eval(valor.replace("{", "[").replace("}", "]"), {}, n)
    return n


J, P, O = numeros("Juicio"), numeros("Prision"), numeros("Orbitas")
pilares, obeliscos, gente = [], [], defaultdict(dict)
for linea in open(sys.argv[1]):
    q = linea.split()
    if q[0] == "pilar": pilares.append((int(q[1]), int(q[2])))
    elif q[0] == "obelisco": obeliscos.append((int(q[1]), int(q[2])))
    elif len(q) == 6: gente[q[0], int(q[1])][int(q[2])] = (float(q[3]), float(q[4]), q[5] == "true")

S = 2  # se dibuja al doble y se achica: bordes suaves
LADO, ESCALA = 720, 720 / 104
FONDO, PISO, ORO, LUZ, AZUL, ROJO, BLANCO, LILA = (10, 12, 32), (32, 40, 92), (222, 170, 80), (255, 226, 150), (90, 215, 255), (255, 92, 92), (240, 244, 255), (196, 160, 255)
F = lambda n: ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", n * S)
GENTE = [(120, 255, 160), (255, 190, 110), (120, 200, 255), (255, 140, 220), (255, 240, 120), (200, 200, 255)]


class Plano:
    """El norte arriba. Coordenadas en bloques desde el centro."""
    def __init__(self, escala=ESCALA, cx=0, cz=0):
        self.im, self.e, self.cx, self.cz = Image.new("RGBA", (LADO * S, LADO * S), FONDO), escala * S, cx, cz
        self.d = ImageDraw.Draw(self.im)

    def p(self, x, z): return LADO * S / 2 + (x - self.cx) * self.e, LADO * S / 2 + (z - self.cz) * self.e

    def disco(self, x, z, r, color=None, borde=None, ancho=1):
        a, b = self.p(x, z)
        r *= self.e
        self.d.ellipse((a - r, b - r, a + r, b + r), fill=color, outline=borde, width=ancho * S)

    def poli(self, puntos, color, alfa=255):
        capa = Image.new("RGBA", self.im.size)
        ImageDraw.Draw(capa).polygon([self.p(*q) for q in puntos], fill=(*color, alfa))
        self.im.alpha_composite(capa)
        self.d = ImageDraw.Draw(self.im)

    def velo(self, dibuja):
        capa = Image.new("RGBA", self.im.size)
        dibuja(ImageDraw.Draw(capa))
        self.im.alpha_composite(capa)
        self.d = ImageDraw.Draw(self.im)

    def texto(self, x, y, que, n=15, color=BLANCO): self.d.text((x * S, y * S), que, font=F(n), fill=color)

    def arena(self):
        self.disco(0, 0, 50, PISO)
        for r in (12, 31, 47): self.disco(0, 0, r, None, (104, 88, 74), 1)

    def piedra(self):
        for x, z in pilares:
            for a, c in ((3.5, (120, 120, 140)), (2.5, (214, 214, 226))): self.d.rectangle((*self.p(x - a, z - a), *self.p(x + a, z + a)), fill=c)
        for x, z in obeliscos: self.d.rectangle((*self.p(x - 1.5, z - 1.5), *self.p(x + 1.5, z + 1.5)), fill=ORO)

    def ella(self, x=0, z=0): self.disco(x, z, 1.5, LILA, BLANCO, 2)

    def listo(self): return self.im.convert("RGB").resize((LADO, LADO), Image.LANCZOS)


def tira(p, x, z, r=0.9, color=BLANCO, mal=False):
    p.disco(x, z, r, color, ROJO if mal else (20, 20, 40), 3 if mal else 1)


def pie(p, titulo, momento, t, partes):
    """La barra de tiempo: aviso, ejecuta y recupera."""
    total = sum(n for _, n, _ in partes)
    p.texto(18, 14, titulo, 20)
    p.texto(18, 42, momento, 14, LUZ)
    x = 18
    for nombre, n, color in partes:
        w = (LADO - 36) * n / total
        p.d.rectangle((x * S, (LADO - 26) * S, (x + w - 2) * S, (LADO - 18) * S), fill=color)
        p.texto(x, LADO - 46, f"{nombre} {n}", 11, color)
        x += w
    q = 18 + (LADO - 36) * min(t, total) / total
    p.d.rectangle(((q - 1.5) * S, (LADO - 32) * S, (q + 1.5) * S, (LADO - 12) * S), fill=BLANCO)


PARTES = lambda a, e, r: (("aviso", a, (240, 200, 90)), ("ejecuta", e, (255, 100, 100)), ("recupera", r, (110, 200, 140)))


def juicio(t, rumbo=120):
    p = Plano()
    p.arena()
    a = math.radians(rumbo)
    ux, uz = math.sin(a), math.cos(a)
    k = min(1, t / J["AVISO"])
    quema = J["AVISO"] <= t < J["AVISO"] + J["QUEMA"]
    if t < J["AVISO"] + J["QUEMA"]:
        capa = Image.new("RGBA", p.im.size)
        d = ImageDraw.Draw(capa)
        c = [LADO * S / 2 - 50 * p.e, LADO * S / 2 - 50 * p.e, LADO * S / 2 + 50 * p.e, LADO * S / 2 + 50 * p.e]
        d.ellipse(c, fill=(255, 240, 190, 225 if quema else int(20 + 75 * k)))
        for n, (x, z) in enumerate(pilares + obeliscos):
            m, l = (J["MEDIO"], J["LARGO"]) if n < len(pilares) else (J["MEDIO_OBELISCO"], J["LARGO_OBELISCO"])
            q = [(x + uz * m * s + ux * v, z - ux * m * s + uz * v) for s, v in ((-1, 0), (1, 0), (1, l), (-1, l))]
            d.polygon([p.p(*w) for w in q], fill=(18, 22, 70, 255), outline=(*AZUL, 255))
        # Fuera de la arena no hay piso que dibujar.
        mascara = Image.new("L", capa.size)
        ImageDraw.Draw(mascara).ellipse(c, fill=255)
        p.im.paste(Image.alpha_composite(p.im, capa), (0, 0), mascara)
        p.d = ImageDraw.Draw(p.im)
        for s in range(-3, 4):
            x, z = -ux * 50 + uz * s * 7, -uz * 50 - ux * s * 7
            p.d.line((*p.p(x - ux * 2, z - uz * 2), *p.p(x + ux * 5, z + uz * 5)), fill=LUZ, width=2 * S)
    p.piedra()
    p.ella()
    for (que, n), va in gente.items():
        if que == "juicio" and t in va: tira(p, va[t][0], va[t][1], color=GENTE[n], mal=quema and not va[t][2])
    pie(p, "JUICIO CELESTIAL", "La luz viene de un lado: protege la sombra" if t < J["AVISO"] else "Quema fuera de la sombra" if quema else "Descansa: hay que ir a pegarle", t, PARTES(J["AVISO"], J["QUEMA"], J["RECUPERA"]))
    return p.listo()


def orbitas(t, semilla=0.13):
    p = Plano(LADO / 86)
    p.arena()
    fin = O["AVISO"] + O["EJECUTA"]
    cambio, vuelta = O["AVISO"] + O["GIRA_AFUERA"], O["AVISO"] + O["GIRA_AFUERA"] + O["CAMBIA"] + O["GIRA_ADENTRO"]
    def baja(t):
        if t < cambio or t >= vuelta + O["CAMBIA"]: return 0
        k = min(1, (t - cambio) / O["CAMBIA"]) if t < vuelta else 1 - (t - vuelta) / O["CAMBIA"]
        return k * k * (3 - 2 * k)
    anuncia = cambio - O["ANUNCIA"] <= t < cambio + O["CAMBIA"] and "adentro" or vuelta - O["ANUNCIA"] <= t < vuelta + O["CAMBIA"] and "afuera"
    if t < fin:
        def banda(d):
            for R in O["ANILLOS"]:
                r = R - O["BAJA"] * baja(t)
                for q, c, w in ((r, (255, 110, 90, 70), 2 * O["CUERPO"]),):
                    a, b = p.p(0, 0)
                    g = (q + w / 2) * p.e
                    d.ellipse((a - g, b - g, a + g, b + g), outline=c, width=int(w * p.e))
        p.velo(banda)
        if anuncia:
            for R in O["ANILLOS"]:
                r = R - (O["BAJA"] if anuncia == "adentro" else 0)
                a, b = p.p(0, 0)
                for lado in (r - O["CUERPO"], r + O["CUERPO"]):
                    for g in range(0, 360, 12): p.d.arc((a - lado * p.e, b - lado * p.e, a + lado * p.e, b + lado * p.e), g, g + 6, fill=LUZ, width=2 * S)
    p.piedra()
    p.ella()
    if t < fin:
        for n, (R, cuantos) in enumerate(zip(O["ANILLOS"], O["CUERPOS"])):
            e = max(0, t - O["AVISO"])
            anda = e * e / (2 * O["ARRANCA"]) if e < O["ARRANCA"] else e - O["ARRANCA"] / 2
            r = R - O["BAJA"] * baja(t)
            for c in range(cuantos):
                a = 2 * math.pi * (semilla * (n + 1) + c / cuantos) + (1 if n % 2 == 0 else -1) * anda * O["RAPIDEZ"] / R
                p.disco(math.sin(a) * r, math.cos(a) * r, O["CUERPO"], LUZ if t >= O["AVISO"] else (120, 110, 100), ORO, 2)
    for (que, n), va in gente.items():
        if que == "orbita": tira(p, *va[min(t, max(va))][:2], r=0.8, color=GENTE[n], mal=O["AVISO"] <= t < fin and va[min(t, max(va))][2])
    dice = "Aparecen quietos en su órbita" if t < O["AVISO"] else "Anuncia: bajan a la órbita de adentro" if anuncia == "adentro" else "Anuncia: vuelven a la de afuera" if anuncia else "Se pasa entre un cuerpo y otro" if t < fin else "Descansa"
    pie(p, "ÓRBITA DE DESTRUCCIÓN", dice, t, PARTES(O["AVISO"], O["EJECUTA"], O["RECUPERA"]))
    return p.listo()


def prision(t):
    p = Plano(LADO / 18)
    p.d.rectangle((0, 0, LADO * S, LADO * S), fill=PISO)
    fin = P["AVISO"] + P["ENCIERRA"]
    # Dos jaulas: de una se sale por la abertura; la otra la abren desde afuera.
    for cx, cz, ini, sentido, abre in ((-3.9, -1.2, 200, 1, None), (4.0, 1.6, 20, -1, 96)):
        cerrada = P["AVISO"] <= t < (abre or fin)
        if t < P["AVISO"]:
            p.disco(cx, cz, P["RADIO"], None, AZUL, 3)
            p.disco(cx, cz, P["RADIO"] * t / P["AVISO"], (60, 110, 170))
        if t < (abre or fin):
            g = ini + sentido * P["GIRA"] * max(0, t - P["AVISO"])
            for b in range(0, 360, 10):
                if abs((b - g + 540) % 360 - 180) <= P["MEDIA_ABERTURA"]: continue
                x, z = cx + math.sin(math.radians(b)) * P["RADIO"], cz + math.cos(math.radians(b)) * P["RADIO"]
                p.disco(x, z, 0.17, BLANCO if cerrada else (90, 130, 180), AZUL, 1)
            if cerrada: p.disco(cx + math.sin(math.radians(ini + 180)) * 3.35, cz + math.cos(math.radians(ini + 180)) * 3.35, 0.32, ORO, BLANCO, 2)
        elif t >= fin: pass
    # Quien elige por dónde salir, quien espera ayuda, y quien la rescata.
    A = P["AVISO"]
    h = math.radians(200 + P["GIRA"] * 26)
    if t < A + 9: q = (-4.6, -0.6)
    elif t < A + 26:
        k = (t - A - 9) / 17
        q = (-4.6 + (-3.9 + math.sin(h) * 2.58 + 4.6) * k, -0.6 + (-1.2 + math.cos(h) * 2.58 + 0.6) * k)
    else:
        k = min(1, (t - A - 26) / 16)
        q = (-3.9 + math.sin(h) * (2.58 + 3.2 * k), -1.2 + math.cos(h) * (2.58 + 3.2 * k))
    tira(p, *q, r=0.32, color=GENTE[0])
    tira(p, 4.0, 1.6, r=0.32, color=GENTE[1])
    g = math.radians(200)
    lx, lz = 4.0 + math.sin(g) * 4.2, 1.6 + math.cos(g) * 4.2
    k = min(1, max(0, t - 40) / 30)
    tira(p, 8.2 + (lx - 8.2) * k, -8 + (lz + 8) * k, r=0.32, color=GENTE[2])
    dice = "Todavía se puede salir del círculo" if t < A else "Se sale por la abertura, que da vueltas; o rompen el cerrojo desde afuera" if t < fin else "Las que queden estallan. Descansa"
    pie(p, "PRISIÓN LUNAR", dice, t, PARTES(P["AVISO"], P["ENCIERRA"], P["RECUPERA"]))
    return p.listo()


if __name__ == "__main__":
    fotos = {"juicio": (juicio, (30, 120)), "prision": (prision, (18, 62)), "orbitas": (orbitas, (95, 150))}
    for nombre, (hace, cuando) in fotos.items():
        hoja = Image.new("RGB", (LADO * 2 + 12, LADO), FONDO)
        for n, t in enumerate(cuando): hoja.paste(hace(t), (n * (LADO + 12), 0))
        hoja.save(AQUI / f"{nombre}.png", optimize=True)
    if len(sys.argv) > 2:
        v = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{LADO}x{LADO}", "-r", "20", "-i", "-", "-c:v", "libx264", "-crf", "20", "-pix_fmt", "yuv420p", "-movflags", "+faststart", sys.argv[2]], stdin=subprocess.PIPE)
        for hace, dura in ((juicio, J["AVISO"] + J["QUEMA"] + J["RECUPERA"]), (prision, P["AVISO"] + P["ENCIERRA"] + P["RECUPERA"]), (orbitas, O["AVISO"] + O["EJECUTA"] + O["RECUPERA"])):
            for t in range(dura): v.stdin.write(hace(t).tobytes())
        v.stdin.close()
        v.wait()
