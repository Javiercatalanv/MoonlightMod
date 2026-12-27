"""Texturas provisorias, para que el mod se vea entero mientras llega el arte definitivo.
Solo crea las que faltan: nunca pisa una que ya existe. Uso: python3 arte/provisorias.py"""
import math, random
from pathlib import Path
import numpy as np
from PIL import Image

T = Path(__file__).parent.parent / "src/main/resources/assets/moonlight_cielo/textures"
P = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for k, v in {
    "n": "0B1026", "m": "1B2450", "a": "2F3E7E", "b": "4F7FD9", "c": "7FC4F5", "h": "C9F0FF",
    "v": "4B2A7B", "V": "8A5BD1", "l": "C9A2F2", "r": "E76FB0", "s": "FFF6D8", "w": "FFFFFF"}.items()}

def guardar(nombre, im):
    donde = T / f"{nombre}.png"
    if donde.exists():
        return
    donde.parent.mkdir(parents=True, exist_ok=True)
    im.save(donde)

def mapa(nombre, filas):
    im = Image.new("RGBA", (16, 16))
    for y, fila in enumerate(filas):
        for x, c in enumerate(fila):
            if c in P: im.putpixel((x, y), P[c])
    guardar(nombre, im)

def dibujo(*filas):
    alto = (16 - len(filas)) // 2
    return [""] * alto + [" " * ((16 - max(map(len, filas))) // 2) + f for f in filas]

mapa("item/fragmento_cometa", dibujo("      nn", "    nnchn", "   nbchwcn", "  nbbchhcn", " nVbbcccbn", " nVVbbcbbn", "nvVVlbbbn", "nvvVVlbn", " nvvVVnn", "  nnnnn"))
mapa("item/esquirla_cristal", dibujo("       nn", "      nwn", "     nhwn", "    nhhcn", "   nchcbn", "   nccbn", "  nlcbn", "  nlVn", " nVVn", " nvn", " nn"))
mapa("item/lingote_lunar", dibujo("       nnnnn", "    nnnwwshn", " nnnwwsshhcn", "nwwsshhhccbn", "nshhhhcccban", "nchcccbbaan", "nccbbaann", " nnnnnn"))
mapa("item/hilo_rojo", dibujo("    nnnn", "   nrrlrn", "  nrlrrlrn", "  nrrlrrrn", "  nlrrlrrn", "  nrlrrlrn", "  nrrlrrnrn", "   nrrrn nrn", "    nnn   nrn", "         nrn", "        nrn", "         n"))
mango = {(3 + i, 12 - i) for i in range(6)}
def herramienta(nombre, cabeza):
    im = Image.new("RGBA", (16, 16))
    for x, y in mango:
        im.putpixel((x, y), P["V"]); im.putpixel((x - 1, y), P["v"]); im.putpixel((x, y + 1), P["n"])
    for y, fila in enumerate(cabeza):
        for x, c in enumerate(fila):
            if c in P: im.putpixel((x, y), P[c])
    guardar(nombre, im)
herramienta("item/pico_lunar", ["", "", "     nnnnnn", "    nhwshhcnn", "     nnnnhccbn", "         nccbn", "         nVcbn", "          ncbn", "           cbn", "           cbn", "           nan", "            n"])
herramienta("item/hacha_lunar", ["", "       nnn", "      nwhcnn", "     nwshccbn", "     nshcccVn", "     nhccbVn", "      nnbbcn", "        nnbn", "          n"])
herramienta("item/pala_lunar", ["", "           nnn", "          nwscn", "         nwshcn", "        nshhcbn", "         nccbn", "          nnn"])
herramienta("item/azada_lunar", ["", "", "      nnnnn", "     nwshccnn", "      nnnncVn", "          nVn", "          n"])
im = Image.new("RGBA", (16, 16))
for i in range(9):
    for d, c in ((-1, "w"), (0, "h"), (1, "b")):
        im.putpixel((5 + i + (d > 0), 10 - i + (d >= 0)), P[c])
for x, y, c in ((3, 9, "l"), (4, 10, "V"), (5, 11, "V"), (6, 12, "v"), (3, 12, "V"), (2, 13, "v"), (4, 11, "l"), (1, 14, "r"), (14, 1, "s")):
    im.putpixel((x, y), P[c])
guardar("item/espada_lunar", im)
mapa("item/casco_lunar", dibujo("  nnnnnn", " nwshhccn", "nwshssccbn", "nshhrrccbn", "nhccnnbban", "nhcn  nban", " nn    nn"))
mapa("item/pechera_lunar", dibujo("nnn    nnn", "nwhnnnnccbn", "nshhcchcban", "nnshcccbann", " nshssccbn", " nhhsrccbn", " nhcccbbbn", " nccccbban", " nccbbbaan", "  nnnnnnn"))
mapa("item/pantalones_lunares", dibujo("nnnnnnnnn", "nwshssccbn", "nshccccban", "nshcnnbban", "nhcn  nban", "nhcn  nban", "nccn  nban", "ncbn  naan", " nn    nn"))
mapa("item/botas_lunares", dibujo("nnn   nnn", "nwcn  nhbn", "nscn  ncbn", "nhcnn ncbnn", "nhccbnnccban", "nvvvvnnvvvvn", " nnnn  nnnn"))

def ruido(semilla, colores, pesos):
    azar = random.Random(semilla)
    base = [[azar.random() for _ in range(16)] for _ in range(16)]
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = sum(base[(y + j) % 16][(x + i) % 16] for i in (0, 1) for j in (0, 1)) / 4 * .7 + base[y][x] * .3
            k = min(len(colores) - 1, sum(v > p for p in pesos))
            im.putpixel((x, y), P[colores[k]])
    return im
roca = ruido(7, "nmav", (.34, .56, .70))
guardar("block/roca_cometa", roca)
mineral = roca.copy()
for x, y in ((3, 3), (10, 2), (6, 8), (12, 10), (3, 12)):
    for i, j, c in ((0, 0, "w"), (1, 0, "h"), (0, 1, "c"), (1, 1, "b"), (2, 1, "V"), (1, 2, "V")):
        mineral.putpixel((x + i, y + j), P[c])
guardar("block/mineral_cometa", mineral)
lunar = ruido(3, "chs", (.40, .66))
for i in range(16):
    for x, y, c in ((i, 0, "w"), (0, i, "w"), (i, 15, "b"), (15, i, "b")): lunar.putpixel((x, y), P[c])
guardar("block/bloque_lunar", lunar)
for edad, puntas in enumerate(([(6, 5), (9, 4)], [(4, 6), (7, 10), (11, 7)], [(3, 8), (7, 15), (10, 11), (13, 6)])):
    im = Image.new("RGBA", (16, 16))
    for x, alto in puntas:
        for y in range(alto):
            fila = 15 - y
            im.putpixel((x, fila), P["w" if y == alto - 1 else "h" if y > alto * .5 else "c"])
            if y < alto - 1: im.putpixel((x + 1, fila), P["c" if y > alto * .6 else "V"])
            if y < alto - 2: im.putpixel((x - 1, fila), P["l" if y > alto * .4 else "v"])
    guardar(f"block/cristal_cometa_{edad}", im)
flor = Image.new("RGBA", (16, 16))
for y in range(9, 16): flor.putpixel((7, y), P["b"]); flor.putpixel((8, y), P["a"])
for x, y, c in ((5, 12, "b"), (6, 13, "b"), (10, 11, "c"), (9, 12, "b")): flor.putpixel((x, y), P[c])
for y, f in enumerate(("   ll", " l hh l", "llhwwhll", " hwssrh", " lwsswl", "llhwwhll", " l hh l", "   VV")):
    for x, c in enumerate(f):
        if c in P: flor.putpixel((4 + x, 1 + y), P[c])
guardar("block/flor_lunar", flor)
tubo = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16): tubo.putpixel((x, y), P["s" if x in (2, 13) else "hcccbbbbbbbaaaam"[y]])
guardar("block/telescopio_tubo", tubo)
base = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16): base.putpixel((x, y), P["VVvvVvvv"[(x + (y // 5) * 3) % 8]] if y % 5 else P["n"])
guardar("block/telescopio_base", base)

def armadura(nombre, cajas):
    im = Image.new("RGBA", (64, 32))
    for u, v, an, al, pr, desde, hasta in cajas:
        for y in range(v, v + pr + al):
            for x in range(u, u + 2 * (an + pr)):
                if y < v + pr and not u + pr <= x < u + pr + 2 * an: continue
                if y >= v + pr and not desde <= y - v - pr < hasta: continue
                borde = y in (v + pr + hasta - 1, v + pr + desde) or x % 8 == 0
                im.putpixel((x, y), P["a" if borde else "s" if (x * 5 + y * 3) % 23 == 0 else "h" if (x + y) % 5 < 2 else "c"])
    guardar(nombre, im)
# Cabeza, cuerpo, brazos y botas; el casco deja ver la cara.
armadura("models/armor/lunar_layer_1", [(0, 0, 8, 8, 8, 0, 5), (16, 16, 8, 12, 4, 0, 11), (40, 16, 4, 12, 4, 0, 6), (0, 16, 4, 12, 4, 7, 12)])
armadura("models/armor/lunar_layer_2", [(16, 16, 8, 12, 4, 7, 12), (0, 16, 4, 12, 4, 0, 9)])

def luz(nombre, alto, ancho, alfa):
    y, x = np.mgrid[0:alto, 0:ancho]
    a = np.clip(alfa((x + .5) / ancho, (y + .5) / alto), 0, 1)
    im = np.full((alto, ancho, 4), 255, np.uint8); im[..., :3] = (a * 255).astype(np.uint8)[..., None]
    guardar(nombre, Image.fromarray(im, "RGBA"))
def nucleo(u, v):
    x, y = u * 2 - 1, v * 2 - 1; r = np.hypot(x, y)
    halo = np.clip(1 - r, 0, 1) ** 2.6 * .8
    centro = np.exp(-(r / .11) ** 2) * 1.2
    rayos = (np.exp(-np.abs(x) / .022) * np.exp(-(y / .38) ** 2) + np.exp(-np.abs(y) / .022) * np.exp(-(x / .38) ** 2)) * .45
    return (halo + centro + rayos) * np.clip((1 - r) * 5, 0, 1)
luz("environment/cometa_nucleo", 64, 64, nucleo)
fibras = random.Random(11); F = [(fibras.uniform(.08, .92), fibras.uniform(.01, .035), fibras.uniform(.15, .5), fibras.uniform(0, 6)) for _ in range(16)]
def estela(u, v):
    suave = np.clip(1 - np.abs(v * 2 - 1), 0, 1) ** 1.3
    hilos = sum(f * np.exp(-((v - c - .012 * np.sin(u * 7 + p)) / g) ** 2) for c, g, f, p in F)
    return suave * (.62 + hilos * .9)
luz("environment/cometa_estela", 64, 256, estela)
def estrella(u, v):
    x, y = u * 2 - 1, v * 2 - 1; r = np.hypot(x, y)
    return np.exp(-(r / .24) ** 2) * 1.4 + (np.exp(-np.abs(x) / .05) + np.exp(-np.abs(y) / .05)) * np.clip(1 - r, 0, 1) ** 2 * .6
luz("environment/estrella", 32, 32, estrella)

# Mar de la Luna
guardar("block/piedra_lunar", ruido(21, "abchc", (.40, .56, .66, .74)))
guardar("block/polvo_lunar", ruido(22, "chhws", (.30, .48, .62, .76)))
ladrillo = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        fila, corrido = y // 4, (x + (y // 4 % 2) * 4) % 8
        ladrillo.putpixel((x, y), P["a" if y % 4 == 3 or corrido == 7 else "h" if y % 4 == 0 else "b" if corrido > 4 and y % 4 == 2 else "c"])
guardar("block/ladrillo_lunar", ladrillo)
def marco(arriba):
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            o = min(x, y, 15 - x, 15 - y)
            c = "n" if o == 0 else "v" if o == 1 else "V" if o == 2 and (x + y) % 2 else "m"
            r = math.hypot(x - 7.5, y - 7.5)
            if arriba and 3 < r < 4.6: c = "c"
            if arriba and r < 2.2: c = "h" if r < 1.2 else "b"
            if not arriba and 6 <= y <= 9 and 3 <= x <= 12: c = "c" if y in (7, 8) and x % 3 else "b"
            im.putpixel((x, y), P[c])
    return im
guardar("block/marco_lunar", marco(False)); guardar("block/marco_lunar_arriba", marco(True))
portal = ruido(31, "mbchw", (.38, .55, .68, .80)); guardar("block/portal_lunar", portal)
def altar(arriba):
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5); o = min(x, y, 15 - x, 15 - y)
            c = "n" if o == 0 else "v" if o == 1 else "m" if (x * 5 + y * 3) % 7 else "a"
            if arriba and 4.2 < r < 5.8: c = "s" if (x + y) % 3 else "w"
            if arriba and r <= 4.2: c = "n"
            if not arriba and y in (3, 12) and 2 <= x <= 13: c = "V"
            if not arriba and 5 <= y <= 10 and abs(x - 7.5) < 3 - abs(y - 7.5) * .6: c = "r" if abs(x - 7.5) < 1 else "V"
            im.putpixel((x, y), P[c])
    return im
guardar("block/altar_eclipse", altar(False)); guardar("block/altar_eclipse_arriba", altar(True))
def farol(luz):
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5); o = min(x, y, 15 - x, 15 - y); estrella = dx * dy < 3.2 and max(dx, dy) < 6
            if o == 0: c = "n"
            elif estrella: c = ("w" if dx + dy < 4 else "s") if luz else "a"
            else: c = ("c" if dx + dy < 8 else "b") if luz else "m" if (x + y) % 2 else "n"
            im.putpixel((x, y), P[c])
    return im
guardar("block/farol_estelar", farol(True)); guardar("block/farol_estelar_apagado", farol(False))
corazon = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        r = math.hypot(x - 7.5, y - 7.5); g = math.atan2(y - 7.5, x - 7.5)
        c = "n" if r < 4 else "w" if r < 5 else "s" if r < 5.8 else ("r" if math.cos(g * 8) > .2 else None) if r < 7.4 else None
        if math.hypot(x - 6, y - 6) < 1.2: c = "v"
        if c: corazon.putpixel((x, y), P[c])
guardar("item/corazon_eclipse", corazon)
ee = Image.open(T / "item/espada_lunar.png").convert("RGBA")
cambio = {P["w"]: P["s"], P["h"]: P["r"], P["c"]: P["V"], P["b"]: P["v"], P["a"]: P["m"]}
for y in range(16):
    for x in range(16): ee.putpixel((x, y), cambio.get(ee.getpixel((x, y)), ee.getpixel((x, y))))
guardar("item/espada_eclipse", ee)
# Vigía, fruta y selenita
def panel(tapa):
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            o = min(x, y, 15 - x, 15 - y); r = math.hypot(x - 7.5, y - 7.5)
            c = "n" if o == 0 else "c" if o == 1 and y < 8 else "b" if o == 1 else "a" if (x + y) % 5 else "m"
            if (x in (3, 12)) and (y in (3, 12)): c = "s"
            if tapa: c = "n" if r < 2.6 else "h" if r < 3.6 else "V" if r < 4.6 else c
            elif 4 < x < 11 and 6 < y < 9: c = "r" if x % 2 else "V"
            im.putpixel((x, y), P[c])
    return im
guardar("block/vigia_estelar", panel(False)); guardar("block/vigia_estelar_arriba", panel(True))
sel = Image.open(T / "block/piedra_lunar.png").convert("RGBA")
for x, y in ((2, 3), (9, 1), (6, 7), (12, 9), (3, 12)):
    for i, j, c in ((1, 0, "w"), (0, 1, "s"), (1, 1, "w"), (2, 1, "l"), (1, 2, "r"), (2, 2, "V"), (0, 2, "l")): sel.putpixel((x + i, y + j), P[c])
guardar("block/mineral_selenita", sel)
mapa("item/selenita", dibujo("     nn", "    nwsn", "   nwsswn", "  nwsslln", " nwssllrn", " nssllrVn", "  nllrVn", "   nrVn", "    nn"))
mapa("item/fruta_estelar", dibujo("     nn", "    nbbn nn", "     nbnbbn", "    nnnnbn", "  nnllrrnn", " nllwlrrrVn", " nlwslrrsVn", " nlllrsrrVn", " nrlrrrrVVn", " nrrsrrVVvn", "  nVrrVVvn", "   nnVvnn", "     nn"))
for edad in range(3):
    im = Image.new("RGBA", (16, 16)); az = random.Random(4)
    alto = (6, 10, 13)[edad]
    for y in range(alto):
        ancho = int((3 + edad * 1.5) * math.sin(math.pi * min(1, (y + 2) / (alto + 1))) + 1.5)
        for x in range(8 - ancho, 8 + ancho):
            if az.random() < .84: im.putpixel((x, 15 - y), P[az.choice("vvVVab") if y < alto - 2 else az.choice("Vlc")])
    if edad == 1: brotes = ((5, 9), (10, 11))
    elif edad == 2: brotes = ((4, 8), (10, 6), (7, 11), (11, 11))
    else: brotes = ()
    for x, y in brotes:
        im.putpixel((x, y), P["s" if edad == 2 else "l"])
        if edad == 2:
            for i, j, c in ((1, 0, "r"), (0, 1, "r"), (1, 1, "r"), (2, 1, "V"), (1, 2, "V")): im.putpixel((x + i, y + j), P[c])
    guardar(f"block/arbusto_estelar_{edad}", im)
tonos = {P["w"]: P["w"], P["h"]: P["s"], P["c"]: P["l"], P["b"]: P["r"], P["a"]: P["V"], P["m"]: P["v"]}
def tenir(de, a):
    im = Image.open(T / f"{de}.png").convert("RGBA")
    for y in range(im.height):
        for x in range(im.width): im.putpixel((x, y), tonos.get(im.getpixel((x, y)), im.getpixel((x, y))))
    guardar(a, im)
for de, a in (("casco_lunar", "casco"), ("pechera_lunar", "pechera"), ("pantalones_lunares", "pantalones"), ("botas_lunares", "botas")): tenir(f"item/{de}", f"item/{a}_selenita")
for n in (1, 2): tenir(f"models/armor/lunar_layer_{n}", f"models/armor/selenita_layer_{n}")

# Castillo
nocturno = Image.new("RGBA", (16, 16)); az = random.Random(9)
for y in range(16):
    for x in range(16):
        fila, corrido = y // 4, (x + (y // 4 % 2) * 4) % 8
        nocturno.putpixel((x, y), P["n" if y % 4 == 3 or corrido == 7 else "a" if y % 4 == 0 and corrido < 6 else "v" if az.random() < .09 else "m"])
guardar("block/ladrillo_nocturno", nocturno)
# Vidrio tintado: cuerpo parejo y muy transparente, marco más denso y unos reflejos en diagonal
REFLEJOS = {(3, 5), (4, 4), (5, 3), (3, 8), (4, 7), (5, 6), (6, 5), (7, 4), (8, 3), (11, 12), (12, 11)}
for n, (cuerpo, marco, brillo) in {"azul": ((52, 88, 214), (38, 62, 168), (128, 164, 255)), "celeste": ((112, 190, 246), (74, 146, 214), (206, 238, 255)),
        "morado": ((128, 78, 208), (92, 50, 164), (196, 158, 250)), "rosado": ((226, 104, 178), (178, 66, 138), (255, 186, 224)),
        "claro": ((236, 242, 255), (176, 198, 236), (255, 255, 255))}.items():
    im, canto = Image.new("RGBA", (16, 16), cuerpo + (146,)), Image.new("RGBA", (16, 16), marco + (0,))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15): im.putpixel((x, y), marco + (205 if (x in (0, 15)) != (y in (0, 15)) else 235,))
            elif (x, y) in REFLEJOS: im.putpixel((x, y), tuple((a + b) // 2 for a, b in zip(cuerpo, brillo)) + (160,))
            if x in (7, 8): canto.putpixel((x, y), marco + (225,))
    guardar(f"block/vitral_{n}", im); guardar(f"block/vitral_{n}_canto", canto)
def losa(centro, borde):
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            o = min(x, y, 15 - x, 15 - y); r = math.hypot(x - 7.5, y - 7.5)
            im.putpixel((x, y), P["a" if o == 0 else borde if o < 3 else "b" if o == 3 else centro if r < 3.6 else "c" if (x + y) % 6 else "h"])
    return im
guardar("block/pedestal_lunar", losa("m", "h")); guardar("block/pedestal_lunar_lleno", losa("w", "s")); guardar("block/pedestal_lunar_lado", losa("a", "c"))
trono = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        grande, chica = math.hypot(x - 7.5, y - 7.5), math.hypot(x - 10, y - 6)
        trono.putpixel((x, y), P["n" if min(x, y, 15 - x, 15 - y) == 0 else "s" if grande < 5.4 and chica > 4.2 else "a" if (x * 3 + y) % 7 == 0 else "m"])
guardar("block/trono_lunar", trono)
mapa("block/cristal_eclipse", ["nnnnnnnnnnnnnnnn"] + ["n" + "".join("rVlrvVrs"[(x * 2 + y * 3 + (x * y) % 3) % 8] for x in range(14)) + "n" for y in range(14)] + ["nnnnnnnnnnnnnnnn"])
mapa("item/insignia_lunar", dibujo("  nnnnnnnn", " nbccccccbn", " ncmmmmmmcn", " ncmmssmmcn", " ncmsnmmmcn", " ncmsnmmmcn", " ncmmssmmcn", " nbcmmmmcbn", "  nbcmmcbn", "   nbccbn", "    nbbn", "     nn"))
alma = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        r = math.hypot(x - 7.5, (y - 9) * 1.0); cola = abs(x - 7.5 - 1.6 * math.sin(y * .8)) < max(0, (y - 0) * .42) and y < 8
        c = "w" if r < 2 else "s" if r < 3.2 else "h" if r < 4.4 else "c" if r < 5.4 else "n" if r < 6.4 else None
        if cola and r >= 4.4: c = "h" if (x + y) % 3 == 0 else "c"
        if c: alma.putpixel((x, y), P[c])
guardar("item/alma_rey", alma)
mandoble = Image.new("RGBA", (32, 32))
for i in range(23):
    for d in range(-3, 4):
        x, y = 8 + i + (d + 1) // 2, 23 - i + d // 2
        ancho = 3 if i < 18 else 21 - i
        if abs(d) <= ancho and 0 <= x < 32 and 0 <= y < 32: mandoble.putpixel((x, y), P["n" if abs(d) == ancho else "w" if d < 0 else "s" if d == 0 else "c"])
for i in range(8):
    for d, c in ((0, "V"), (1, "v")):
        if 0 <= 8 - i and 24 + i + d < 32: mandoble.putpixel((8 - i, 23 + i + d), P[c])
for a in range(-7, 8):   # la guarda, una luna abierta hacia la hoja
    x, y = 8 + a + abs(a) // 3, 23 + a - abs(a) // 3
    for k in (0, 1):
        if 0 <= x + k < 32 and 0 <= y < 32: mandoble.putpixel((x + k, y), P["s" if k == 0 else "b"])
guardar("item/mandoble_rey", mandoble)
tonos = {P["w"]: P["w"], P["h"]: P["s"], P["c"]: P["b"], P["b"]: P["a"], P["a"]: P["m"], P["m"]: P["n"]}
for de, a in (("casco_lunar", "casco"), ("pechera_lunar", "pechera"), ("pantalones_lunares", "pantalones"), ("botas_lunares", "botas")): tenir(f"item/{de}", f"item/{a}_rey")
for n in (1, 2): tenir(f"models/armor/lunar_layer_{n}", f"models/armor/rey_layer_{n}")

def luna(u, v):
    x, y = u * 2 - 1, v * 2 - 1; r = np.hypot(x, y); R = .62
    crateres = [(-.2, -.22, .17), (.18, .1, .22), (-.1, .32, .12), (.3, -.28, .1), (-.38, .08, .09), (.02, -.42, .08), (.36, .34, .08), (-.32, .34, .07)]
    cara = np.full_like(r, .82)
    for cx, cy, cr in crateres:
        d = np.hypot(x - cx, y - cy) / cr; cara -= .20 * np.clip(1.15 - d, 0, 1) ** .5 * (d < 1.15); cara += .10 * np.exp(-((d - 1.1) / .14) ** 2)
    cara *= .72 + .28 * np.sqrt(np.clip(1 - (r / R) ** 2, 0, 1))
    disco = np.clip((R - r) * 70, 0, 1)
    halo = np.clip((1 - r) / (1 - R), 0, 1) ** 2.4 * .42
    return cara * disco + halo * (1 - disco)
luz("environment/luna_grande", 128, 128, luna)

gui = Image.new("RGBA", (256, 256))
azar = random.Random(5)
for y in range(184):
    for x in range(248):
        orilla = min(x, y, 247 - x, 183 - y)
        gui.putpixel((x, y), P["n"] if orilla == 0 else P["b"] if orilla == 1 else P["a"] if orilla < 4 else P["m"])
for y in range(24, 156):
    for x in range(10, 142):
        orilla = min(x - 10, y - 24, 141 - x, 155 - y)
        gui.putpixel((x, y), P["b"] if orilla < 2 else P["n"])
for _ in range(70): gui.putpixel((azar.randrange(13, 139), azar.randrange(27, 153)), P[azar.choice("aaab")])
guardar("gui/observatorio", gui)

# El libro MoonLight: la tapa con la luna, las páginas, el objeto, la hoja y el atril
ORO, ORO_CLARO, ORO_HONDO = (227, 172, 46, 255), (255, 226, 122, 255), (160, 106, 20, 255)
PAPEL, PAPEL_HONDO, PAPEL_ORILLA = (243, 236, 221, 255), (226, 216, 200, 255), (201, 188, 176, 255)
def cuero(im, x0, y0, x1, y1, azar):
    for y in range(y0, y1):
        for x in range(x0, x1):
            if (x in (x0, x1 - 1)) and (y in (y0, y1 - 1)): continue
            o = min(x - x0, y - y0, x1 - 1 - x, y1 - 1 - y)
            im.putpixel((x, y), P["n"] if o == 0 else P["a"] if o == 1 else (32, 41, 92, 255) if azar.random() < .06 else P["m"])
BAYER = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))
def luna_llena(im, cx, cy, radio):
    crateres = [(-.35, -.3, .24), (.3, -.45, .15), (.38, .12, .26), (-.12, .42, .2), (-.6, .2, .12), (.05, -.05, .1), (.62, -.2, .09), (.2, .68, .12), (-.3, .05, .08)]
    tonos = [(150, 164, 214, 255), (184, 198, 236, 255), (214, 224, 248, 255), (238, 242, 255, 255), (255, 252, 240, 255)]
    for y in range(int(cy - radio * 1.7), int(cy + radio * 1.7) + 1):
        for x in range(int(cx - radio * 1.7), int(cx + radio * 1.7) + 1):
            if not (0 <= x < im.width and 0 <= y < im.height): continue
            dx, dy = (x - cx) / radio, (y - cy) / radio; r = math.hypot(dx, dy)
            if r > 1:
                k = (1.42 - r) / .42   # halo punteado
                if k > 0 and k > (BAYER[y % 4][x % 4] + .5) / 16: im.putpixel((x, y), P["a"] if k < .55 else P["b"])
                continue
            luz_ = 3.7 - 1.5 * r ** 3 - .9 * (dx * .7 + dy * .7)
            for a, b, c in crateres:
                d = math.hypot(dx - a, dy - b) / c
                if d < .82: luz_ -= 1.25
                elif d < 1.05: luz_ += .7 if (dx - a) + (dy - b) > 0 else -.5
            im.putpixel((x, y), tonos[max(0, min(4, round(luz_)))])
azar = random.Random(28)
tapa = Image.new("RGBA", (148, 192)); cuero(tapa, 0, 0, 148, 192, azar)
for y in range(1, 191):   # el lomo
    for x in range(1, 11): tapa.putpixel((x, y), P["n"] if x in (9, 10) else (20, 27, 62, 255))
    if y % 38 in (18, 19, 20): [tapa.putpixel((x, y), ORO if y % 38 == 19 else ORO_HONDO) for x in range(1, 9)]
for y in range(6, 186):   # el marco dorado
    for x in range(15, 143):
        o = min(x - 15, y - 6, 142 - x, 185 - y)
        if o == 0: tapa.putpixel((x, y), ORO)
        elif o == 3 and (x + y) % 3: tapa.putpixel((x, y), ORO_HONDO)
for ex, ey, sx, sy in ((15, 6, 1, 1), (142, 6, -1, 1), (15, 185, 1, -1), (142, 185, -1, -1)):
    for a in range(18):
        for b in range(18 - a):
            if a + b < 14 or a + b == 17: tapa.putpixel((ex + sx * a, ey + sy * b), ORO_CLARO if a + b == 17 or a == 0 or b == 0 else ORO if (a - b) % 4 else ORO_HONDO)
for _ in range(60):
    x, y = azar.randrange(22, 136), azar.randrange(14, 178); tapa.putpixel((x, y), P[azar.choice("bchs")])
luna_llena(tapa, 77, 75, 37)
for n, fase in enumerate((-.75, -.35, 0, .35, .75)):   # las fases, bajo el título
    cx, r = 45 + n * 16, 5
    for y in range(-r, r + 1):
        for x in range(-r, r + 1):
            if x * x + y * y > r * r + 2: continue
            ancho = math.sqrt(max(0, r * r + 2 - y * y)); llena = fase == 0 or (x > ancho * (1 - 2 * (1 - abs(fase))) if fase < 0 else x < -ancho * (1 - 2 * (1 - abs(fase))))
            tapa.putpixel((cx + x, 172 + y - 2), P["s"] if llena else P["a"])
guardar("gui/libro_tapa", tapa)

azar = random.Random(4)
hojas = Image.new("RGBA", (296, 192)); cuero(hojas, 0, 0, 296, 192, azar)
for lado in (0, 1):
    x0, x1 = (6, 148) if lado == 0 else (148, 290)
    for y in range(6, 186):
        for x in range(x0, x1):
            orilla = min(y - 6, 185 - y, x - x0 if lado == 0 else x1 - 1 - x); lomo = x1 - 1 - x if lado == 0 else x - x0
            c = PAPEL_ORILLA if orilla in (0, 2) else PAPEL_HONDO if orilla in (1, 3) else PAPEL
            if lomo < 9: c = tuple(int(v * (.8 + .022 * lomo)) for v in PAPEL[:3]) + (255,)
            elif orilla > 3 and azar.random() < .015: c = (236, 228, 212, 255)
            hojas.putpixel((x, y), c)
for ex, ey, sx, sy in ((0, 0, 1, 1), (295, 0, -1, 1), (0, 191, 1, -1), (295, 191, -1, -1)):
    for a in range(12):
        for b in range(12 - a): hojas.putpixel((ex + sx * a, ey + sy * b), ORO_CLARO if a + b == 11 or a == 0 or b == 0 else ORO)
guardar("gui/libro_paginas", hojas)

libro = Image.new("RGBA", (16, 16))
for y in range(1, 15):
    for x in range(2, 14):
        libro.putpixel((x, y), P["n"] if x in (2, 13) or y in (1, 14) else ORO_HONDO if x == 3 and y in (4, 11) else (20, 27, 62, 255) if x == 3 else P["m"])
for x in range(4, 13): libro.putpixel((x, 13), P["s"] if x % 2 else PAPEL_HONDO)
for x, y in ((12, 2), (11, 2), (12, 3), (12, 12), (11, 12), (12, 11), (4, 2), (4, 12)): libro.putpixel((x, y), ORO)
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 8, y - 7)
        if d < 3.7: libro.putpixel((x, y), P["h"] if (x, y) in ((7, 6), (9, 8), (8, 9), (10, 6)) else P["s"] if d < 3 else P["w"])
guardar("item/libro_moonlight", libro)

hoja = Image.new("RGBA", (16, 16))
for y in range(1, 15):
    corrido = (y * 5) % 3 == 0
    for x in range(3 + corrido, 13 - ((y * 7) % 4 == 0)): hoja.putpixel((x, y), PAPEL if min(x - 3, y - 1, 12 - x, 14 - y) > 0 else PAPEL_ORILLA)
for x, y in ((8, 3), (7, 3), (6, 4), (6, 5), (6, 6), (7, 7), (8, 7), (9, 6)): hoja.putpixel((x, y), P["b"])
for y in (9, 11, 13):
    for x in range(5, 11 if y < 13 else 8): hoja.putpixel((x, y), P["V"] if (x + y) % 3 else P["l"])
guardar("item/hoja_lunar", hoja)

paginas = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        c = ORO_HONDO if x in (0, 15) or y in (0, 15) else ORO if x in (1, 14) or y in (1, 14) else PAPEL_ORILLA if x in (7, 8) else PAPEL
        if 3 <= y <= 12 and y % 2 and (3 <= x <= 5 or 10 <= x <= 12): c = P["b"] if (x + y) % 4 else P["V"]
        paginas.putpixel((x, y), c)
guardar("block/atril_lunar_paginas", paginas)
