#!/usr/bin/env python3
"""Simulación de los ataques de la fase II de Aelyra, que todavía no están en el juego, y los dibujos de las dos fases.

La fase I ya está programada y la mide `herramientas/PruebaAtaques.java` con las mismas clases que usa el juego. Aquí la lluvia
y la gravedad se leen de esas clases, para que los dibujos y las combinaciones no queden con números viejos. Cada ataque de la
fase II pasa a esa prueba cuando se programe.

Cada persona reacciona 9 ticks después de que aparece el aviso (0,3 s de reacción y 150 ms de conexión) y CAMINA, sin correr,
saltar ni usar escudo. Se cuenta a cuántas les pega cada ataque, desde muchos lugares y con muchas semillas.

    python3 docs/aelyra/hito3.py            los números y los dibujos (unos 6 minutos)
    python3 docs/aelyra/hito3.py dibujo     solo hito3_fase1.svg y hito3_fase2.svg
"""
import math, os, random, re, sys

CAMINA, REACCION, ARENA = .2158, 9, 50

# ---------------------------------------------------------------- las propuestas, en ticks y bloques
AQUI = os.path.dirname(os.path.abspath(__file__))


def java(clase):
    """Los números de una clase de `logica/celestial`."""
    s = open(f'{AQUI}/../../src/main/java/moonlight/cielo/logica/celestial/{clase}.java', encoding='utf-8').read()
    return {n: float(v) for n, v in re.findall(r'\b([A-Z_]+) = ([\d.]+)[,;]', s)} | {n: [int(x) for x in v.split(', ')] for n, v in re.findall(r'\b([A-Z_]+)\(\d+, (\d+, \d+, \d+)\)', s)}


_a, _l, _g = java('Accion'), java('Lluvia'), java('Gravedad')
LLUVIA = dict(oleadas=int(_l['OLEADAS']), cada=int(_l['CADA']), aviso=_a['LLUVIA_LUNAR'][0], pega=int(_l['PEGA']), radio=_l['RADIO'], sueltas=int(_l['SUELTOS']), tope=int(_l['POR_OLEADA']), lejos=_l['LEJOS'], separa=_l['SEPARA'])
GRAVEDAD = dict(aviso=_a['GRAVEDAD'][0], tira=_a['GRAVEDAD'][1], pega=int(_g['PEGA']), fuerza=_g['FUERZA'], desde=_g['DESDE'], radio=_g['RADIO'])
PLUMAS = dict(oleadas=3, cada=18, aviso=22, lineas=12, medio=.5, desde=3, hasta=30, rapidez=1.2, dano=7)
DANZA = dict(cortes=3, aviso=22, pasa=4, medio=1.5, largo=14, sigue=3, giro_aviso=28, giro_radio=4, dano=10, dano_giro=10)
METEORITOS = dict(cuantos=5, aviso=50, radio=5, separa=12, lejos=20, dano=18)
RAYO = dict(aviso=30, dura=3, medio=.7, largo=40, dano=6)


class Zona:
    """Se ve desde `ve` y pega entre `de` y `a`. `dentro(x, z, t)` dice si pega ahí."""
    def __init__(self, ve, de, a, dentro, nombre=''):
        self.ve, self.de, self.a, self.dentro, self.nombre = ve, de, a, dentro, nombre


def circulo(cx, cz, r): return lambda x, z, t: math.hypot(x - cx, z - cz) <= r


def pasillo(x0, z0, g, medio, largo, desde=0):
    ux, uz = math.sin(g), math.cos(g)
    def f(x, z, t):
        a, b = (x - x0) * ux + (z - z0) * uz, (x - x0) * uz - (z - z0) * ux
        return desde <= a <= largo and abs(b) <= medio
    return f


BORDE = ((.4, 0), (-.4, 0), (0, .4), (0, -.4))
DIRECCIONES = [(0, 0)] + [(math.sin(k * math.pi / 12), math.cos(k * math.pi / 12)) for k in range(24)]


def simular(ataque, personas, azar, fuerza=None, dura=200):
    """Devuelve cuántos golpes recibió cada persona. `ataque(t, personas, azar)` da las zonas nuevas de ese tick."""
    zonas, golpes, ya = [], [0] * len(personas), set()
    va = [(0, 0)] * len(personas)
    for t in range(dura):
        zonas += ataque(t, personas, azar) or []
        zonas = [z for z in zonas if z.a >= t]
        for n, (x, y) in enumerate(personas):
            sabe = [z for z in zonas if z.ve + REACCION <= t]
            mejor = None
            for d in ([va[n]] + DIRECCIONES if sabe else [(0, 0)]):
                # Mira lo que viene: cuándo le pegaría si sigue así, y qué tan justo pasa.
                pena, px, py = 0 if d == (0, 0) else .01, x, y
                # Con el tirón hay que mirar más lejos y seguir caminando hasta el final.
                for k in range(1, 76 if fuerza else 46):
                    if k <= (75 if fuerza else 26): px, py = px + d[0] * CAMINA, py + d[1] * CAMINA
                    if fuerza: px, py = fuerza(px, py, t + k)
                    if math.hypot(px, py) > ARENA - 1: pena += 3
                    for z in sabe:
                        if z.de - 1 <= t + k <= z.a:
                            # Nadie calcula al milímetro: busca salir con un poco de espacio.
                            pena += 100 / k if z.dentro(px, py, t + k) else sum(z.dentro(px + a, py + b, t + k) for a, b in BORDE) * 20 / k
                    if pena > 400: break
                if mejor is None or pena < mejor[0]: mejor = (pena, d)
            va[n] = mejor[1]
            x, y = x + va[n][0] * CAMINA, y + va[n][1] * CAMINA
            if fuerza: x, y = fuerza(x, y, t)
            personas[n] = (x, y)
            for z in zonas:
                if z.de <= t <= z.a and (id(z), n) not in ya and z.dentro(x, y, t):
                    ya.add((id(z), n)); golpes[n] += 1
    return golpes


def repartir(puntos, cuantos, centro, lejos, separa, azar):
    for _ in range(200):
        if len(puntos) >= cuantos: break
        a, r = azar.random() * 2 * math.pi, lejos * math.sqrt(azar.random())
        p = (centro[0] + r * math.sin(a), centro[1] + r * math.cos(a))
        if math.hypot(*p) < ARENA - 3 and all(math.dist(p, q) >= separa for q in puntos): puntos.append(p)
    return puntos


def lluvia(t, personas, azar, p=LLUVIA):
    if t % p['cada'] or t >= p['oleadas'] * p['cada']: return
    puntos = []
    for q in personas:                                   # una por persona, salvo que ya le toque la de al lado
        if all(math.dist(q, o) >= p['separa'] for o in puntos): puntos.append(q)
    repartir(puntos, min(p['tope'], len(puntos) + p['sueltas']), personas[0], p['lejos'], p['separa'], azar)
    return [Zona(t, t + p['aviso'], t + p['aviso'] + p['pega'] - 1, circulo(x, z, p['radio'])) for x, z in puntos]


def gravedad(t, personas, azar, p=GRAVEDAD):
    fin = p['aviso'] + p['tira']
    if t == 0: return [Zona(0, fin, fin + p['pega'] - 1, circulo(0, 0, p['radio']))]


def tiron(x, z, t, p=GRAVEDAD):
    r = math.hypot(x, z)
    if not p['aviso'] < t <= p['aviso'] + p['tira'] or r > p['desde'] or r < .5: return x, z
    k = 1 - p['fuerza'] / r
    return x * k, z * k


def plumas(t, personas, azar, p=PLUMAS):
    if t % p['cada'] or t >= p['oleadas'] * p['cada']: return
    paso = 2 * math.pi / p['lineas']
    giro = plumas.rumbo + (t // p['cada'] % 2) * paso / 2
    sale = t + p['aviso']
    def f(x, z, tt):
        r = math.hypot(x, z)
        va = p['desde'] + (tt - sale) * p['rapidez']
        # Nunca más adentro de donde empieza la línea: ese centro es el lugar seguro, y se dibuja.
        if r < p['desde'] or not va - p['rapidez'] - .4 <= r <= va: return False
        d = (math.atan2(x, z) - giro + paso / 2) % paso - paso / 2
        return abs(math.sin(d) * r) <= p['medio']
    return [Zona(t, sale, sale + int((p['hasta'] - p['desde']) / p['rapidez']), f)]


class Danza:
    """Tres cortes que la cruzan de lado a lado de su presa, y un giro donde termina."""
    def __init__(self, x, z): self.x, self.z, self.n = x, z, 0
    def __call__(self, t, personas, azar, p=DANZA):
        cada = p['aviso'] + p['pasa']
        if t % cada or self.n > p['cortes']: return
        self.n += 1
        if self.n > p['cortes']:
            de = t + p['giro_aviso']
            return [Zona(t, de, de + 3, circulo(self.x, self.z, p['giro_radio']))]
        q = personas[azar.randrange(len(personas))]
        g, lejos = math.atan2(q[0] - self.x, q[1] - self.z), math.dist(q, (self.x, self.z))
        largo = min(p['largo'], lejos + p['sigue'])
        z = Zona(t, t + p['aviso'], t + p['aviso'] + p['pasa'], pasillo(self.x, self.z, g, p['medio'], largo))
        self.x, self.z = self.x + math.sin(g) * largo, self.z + math.cos(g) * largo
        return [z]


def meteoritos(t, personas, azar, p=METEORITOS):
    if t: return
    puntos = []
    for q in personas:
        # Siempre cinco: con más personas les toca a las que llevan más tiempo sin ser el blanco.
        if len(puntos) < p['cuantos'] and all(math.dist(q, o) >= p['separa'] for o in puntos): puntos.append(q)
    repartir(puntos, p['cuantos'], personas[0], p['lejos'], p['separa'], azar)
    return [Zona(0, p['aviso'], p['aviso'] + 1, circulo(x, z, p['radio'])) for x, z in puntos]


class Serafines:
    """Cada uno marca a alguien con un rayo recto. Van desfasados."""
    def __init__(self, cuantos, azar):
        self.s = [(azar.random() * 6.3, 60 * k // cuantos) for k in range(cuantos)]
    def __call__(self, t, personas, azar, p=RAYO):
        salen = []
        for g, fase in self.s:
            if (t - fase) % 60 or t < fase: continue
            x, z = 10 * math.sin(g + t * .02), 10 * math.cos(g + t * .02)
            q = personas[azar.randrange(len(personas))]
            salen.append(Zona(t, t + p['aviso'], t + p['aviso'] + p['dura'], pasillo(x, z, math.atan2(q[0] - x, q[1] - z), p['medio'], p['largo'])))
        return salen


def juntos(*ataques): return lambda t, p, a: [z for q in ataques for z in (q(t, p, a) or [])]


def lugares(azar, cuantos, desde=1.5, hasta=20, apretados=False):
    a0 = azar.random() * 6.3
    salen = []
    for _ in range(cuantos):
        a, r = (a0 + azar.uniform(-.35, .35) if apretados else azar.random() * 6.3), azar.uniform(desde, hasta)
        salen.append((r * math.sin(a), r * math.cos(a)))
    return salen


def medir(nombre, hacer, veces=150, dura=130, fuerza=None, hasta=20):
    fila = []
    for cuantos, apretados in ((1, False), (4, True), (8, False)):
        golpes = personas = 0
        for semilla in range(veces // cuantos + 8):
            azar = random.Random(semilla * 101 + cuantos)
            gente = lugares(azar, cuantos, hasta=hasta, apretados=apretados)
            plumas.rumbo = azar.random() * 6.3
            g = simular(hacer(azar), gente, azar, fuerza, dura)
            golpes += sum(1 for q in g if q); personas += cuantos
        fila.append(100 * golpes / personas)
    print(f'{nombre:34s} solo {fila[0]:5.1f} %   cuatro juntos {fila[1]:5.1f} %   ocho {fila[2]:5.1f} %')
    return fila


def main():
    print('Personas a las que les pega al menos un golpe, caminando:')
    medir('LLUVIA_LUNAR', lambda a: lluvia, dura=95)
    medir('GRAVEDAD', lambda a: gravedad, dura=75, fuerza=tiron)
    medir('PLUMAS', lambda a: plumas, dura=90, hasta=26)
    medir('DANZA', lambda a: Danza(0, 0), dura=110, hasta=13)
    medir('METEORITOS', lambda a: meteoritos, dura=55)
    medir('SERAFINES (3)', lambda a: Serafines(3, a), dura=130)
    medir('SERAFINES (3) + LLUVIA', lambda a: juntos(Serafines(3, a), lluvia), dura=130)
    medir('LLUVIA + METEORITOS', lambda a: juntos(lluvia, meteoritos), dura=95)
    print('\nQuedarse quieto, para comparar:')
    global REACCION
    antes, REACCION = REACCION, 10 ** 6
    for n, h, d, f, r in (('LLUVIA_LUNAR', lambda a: lluvia, 95, None, 20), ('GRAVEDAD', lambda a: gravedad, 75, tiron, 20), ('PLUMAS', lambda a: plumas, 90, None, 26),
                          ('DANZA', lambda a: Danza(0, 0), 110, None, 13), ('METEORITOS', lambda a: meteoritos, 55, None, 20)): medir(n, h, dura=d, fuerza=f, hasta=r)
    REACCION = antes


# ---------------------------------------------------------------- el dibujo
def dibujo():
    E, MITAD = 9.0, 19                                      # píxeles por bloque; medio cuadro en bloques
    LADO = int(E * MITAD * 2)

    def cuadro(titulo, cuando, consejo, formas, columna, fila):
        ox, oy = 24 + columna * (LADO + 24), 78 + fila * (LADO + 118)
        c = lambda x, z: (ox + LADO / 2 + x * E, oy + LADO / 2 + z * E)
        id_ = f'c{columna}{fila}'
        b = [f'<clipPath id="{id_}"><rect x="{ox}" y="{oy}" width="{LADO}" height="{LADO}" rx="8"/></clipPath>',
             f'<text x="{ox}" y="{oy - 12}" class="t">{titulo}</text>', f'<g clip-path="url(#{id_})"><rect x="{ox}" y="{oy}" width="{LADO}" height="{LADO}" fill="#121a3a"/>']
        for k in range(-MITAD, MITAD + 1, 5):
            (x0, y0), (x1, y1) = c(k, -MITAD), c(-MITAD, k)
            b.append(f'<path d="M{x0} {oy}V{oy + LADO}M{ox} {y1}H{ox + LADO}" stroke="#26315f" stroke-width="1"/>')
        for f in formas:
            tipo, color, fuerza, n = f[0], f[1], f[2], f[-1]
            estilo = f'fill="{color}" fill-opacity="{fuerza}" stroke="{color}" stroke-width="2.5"'
            if tipo == 'c':
                x, y = c(f[3], f[4]); b.append(f'<circle cx="{x}" cy="{y}" r="{f[5] * E}" {estilo}/>'); tx, ty = x, y
            elif tipo == 'l':
                _, _, _, x0, z0, g, medio, desde, largo, _ = f
                ux, uz = math.sin(g), math.cos(g); q = []
                for a, l in ((desde, -medio), (largo, -medio), (largo, medio), (desde, medio)): q.append('%.1f,%.1f' % c(x0 + ux * a + uz * l, z0 + uz * a - ux * l))
                b.append(f'<polygon points="{" ".join(q)}" {estilo}/>'); tx, ty = c(x0 + ux * (desde + largo) / 2, z0 + uz * (desde + largo) / 2)
            elif tipo == 'f':
                (x0, y0), (x1, y1) = c(f[3], f[4]), c(f[5], f[6])
                b.append(f'<path d="M{x0:.1f} {y0:.1f}L{x1:.1f} {y1:.1f}" stroke="{color}" stroke-width="3" marker-end="url(#punta)"/>'); continue
            elif tipo == 'a':
                x, y = c(f[3], f[4]); b.append(f'<circle cx="{x}" cy="{y}" r="{f[5] * E}" fill="none" stroke="{color}" stroke-width="2" stroke-dasharray="6 6"/>'); continue
            elif tipo == 's':
                x, y = c(f[3], f[4]); b.append(f'<path d="M{x} {y - 9}l8 9l-8 9l-8 -9z" fill="{color}" stroke="#fff" stroke-width="1.5"/>'); continue
            elif tipo == 'p':
                x, y = c(f[3], f[4]); b.append(f'<circle cx="{x}" cy="{y}" r="5.5" fill="#fff" stroke="#121a3a" stroke-width="2"/>'); continue
            if n: b.append(f'<text x="{tx}" y="{ty + (-9 if tipo == 'c' else 5)}" class="n">{n}</text>')
        x, y = c(0, 0)
        b.append(f'<circle cx="{x}" cy="{y}" r="8" fill="#ffd36b" stroke="#fff" stroke-width="2"/></g>')
        b.append(f'<text x="{ox}" y="{oy + LADO + 22}" class="d">{cuando}</text><text x="{ox}" y="{oy + LADO + 42}" class="d">{consejo}</text>')
        return ''.join(b)

    def hoja(nombre, titulo, cuadros, columnas):
        filas = -(-len(cuadros) // columnas)
        ancho, alto = 24 + columnas * (LADO + 24), 60 + filas * (LADO + 118)
        cuerpo = ''.join(cuadro(*q, n % columnas, n // columnas) for n, q in enumerate(cuadros))
        open(nombre, 'w', encoding='utf-8').write(f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {ancho} {alto}" width="{ancho}" height="{alto}">
<style>text{{font-family:Arial,Helvetica,sans-serif}}.h{{font-size:22px;font-weight:bold;fill:#1b2140}}.t{{font-size:18px;font-weight:bold;fill:#1b2140}}.d{{font-size:14px;fill:#3a4166}}.n{{font-size:15px;font-weight:bold;fill:#fff;text-anchor:middle}}</style>
<defs><marker id="punta" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="5" markerHeight="5" orient="auto"><path d="M0 0L10 5L0 10z" fill="#cfe3ff"/></marker></defs>
<rect width="100%" height="100%" fill="#f6f5fb"/><text x="24" y="34" class="h">{titulo}</text><circle cx="{ancho - 268}" cy="28" r="8" fill="#ffd36b" stroke="#1b2140"/><text x="{ancho - 254}" y="33" class="d">Aelyra</text><circle cx="{ancho - 190}" cy="28" r="6" fill="#fff" stroke="#1b2140" stroke-width="2"/><text x="{ancho - 178}" y="33" class="d">Personas · cuadro: 5 bloques</text>{cuerpo}</svg>\n''')

    azar = random.Random(12)
    yo, vecino = (3.5, 9.5), (-9, 6)
    primera = repartir([yo, vecino], 11, (0, 3), LLUVIA['lejos'], LLUVIA['separa'], azar)
    segunda = repartir([(yo[0] + 3.4, yo[1] - 1), (vecino[0] - 3, vecino[1] + 2)], 8, (0, 3), LLUVIA['lejos'], LLUVIA['separa'], azar)
    r = LLUVIA['radio']
    f1 = [('Lluvia lunar', '4 oleadas, una cada 0,8 s. Aviso de 1,3 s cada una', 'Una cae donde estás. Muévete y no vuelvas atrás.',
           [('c', '#6fd6ff', .10, x, z, r, '2') for x, z in segunda] + [('c', '#6fd6ff', .45, x, z, r, '1') for x, z in primera] + [('p', '', 0, *yo, ''), ('p', '', 0, *vecino, '')]),
          ('Gravedad', 'Aviso de 1,5 s, te atrae 2 s y estalla', 'Camina hacia afuera. Quedarse pegado a ella es lo peor.',
           [('a', '#9fb4ff', 0, 0, 0, GRAVEDAD['desde'], ''), ('c', '#3f5bff', .5, 0, 0, GRAVEDAD['radio'], '')]
           + [('f', '#cfe3ff', 0, 15 * math.sin(g), 15 * math.cos(g), 9.5 * math.sin(g), 9.5 * math.cos(g), '') for g in (k * math.pi / 4 + .3 for k in range(8))] + [('p', '', 0, 2.5, 7.4, '')])]
    paso = 2 * math.pi / PLUMAS['lineas']
    pl = lambda giro, fuerza, n: [('l', '#fff0b0', fuerza, 0, 0, giro + k * paso, PLUMAS['medio'], PLUMAS['desde'], 30, n if k in (0, 4, 8) else '') for k in range(PLUMAS['lineas'])]
    x = z = 0; cortes = []; presas = [(4, 9), (-8, 7), (-3, -7)]
    for n, q in enumerate(presas):
        g = math.atan2(q[0] - x, q[1] - z); l = min(DANZA['largo'], math.dist(q, (x, z)) + DANZA['sigue'])
        cortes.append(('l', '#ff6fae', .42, x, z, g, DANZA['medio'], 0, l, str(n + 1))); x, z = x + math.sin(g) * l, z + math.cos(g) * l
    cortes.append(('c', '#ff6fae', .30, x, z, DANZA['giro_radio'], '4'))
    met = repartir([yo, vecino], 5, (0, 0), 17, METEORITOS['separa'], random.Random(5))
    ser = [(10 * math.sin(g), 10 * math.cos(g)) for g in (1.3, 3.4, 5.5)]
    f2 = [('Danza de dagas', 'Tres cortes, uno cada 1,3 s, y un giro al final', 'Cada corte va recto hacia alguien. Sal hacia un lado.', cortes + [('p', '', 0, *q, '') for q in presas]),
          ('Plumas', '3 abanicos, uno cada 0,9 s. Aviso de 1,1 s', 'Ponte entre dos líneas. El siguiente cae en los huecos.', pl(paso / 2, .10, '2') + pl(0, .5, '1') + [('p', '', 0, 4.2, 15.2, '')]),
          ('Meteoritos', '5 a la vez. Aviso de 2,5 s', 'Uno cae sobre ti. Sal del círculo grande.', [('c', '#ff9a3d', .42, a, b, METEORITOS['radio'], '') for a, b in met] + [('p', '', 0, *yo, ''), ('p', '', 0, *vecino, '')]),
          ('Serafines', '2 y uno más por persona, hasta 5. Un rayo cada 3 s', 'Mientras quede uno, ella recibe la mitad del daño.',
           [('a', '#e9d8ff', 0, 0, 0, 10, '')] + [('l', '#e9d8ff', .4, sx, sz, math.atan2(q[0] - sx, q[1] - sz), RAYO['medio'], 0, 34, '') for (sx, sz), q in zip(ser[:2], (yo, vecino))]
           + [('s', '#c79bff', 0, *q, '') for q in ser] + [('p', '', 0, *yo, ''), ('p', '', 0, *vecino, '')])]
    hoja(AQUI + '/hito3_fase1.svg', 'Fase I: ataques nuevos', f1, 2)
    hoja(AQUI + '/hito3_fase2.svg', 'Fase II: ataques nuevos (propuesta)', f2, 2)


if __name__ == '__main__':
    dibujo()
    if 'dibujo' not in sys.argv: main()
