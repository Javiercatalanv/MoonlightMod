"""El primer tajo de Aelyra, visto desde arriba. Comprueba que se pueda esquivar y dibuja tajo_creciente.svg.

    python3 docs/aelyra/tajo_creciente.py

Los números son la propuesta del contrato. Cuando se apruebe pasan a una sola clase de `logica/`, que usan
el servidor para el daño y el cliente para el aviso, y este guion queda solo como referencia.
"""
import math, pathlib

AVISO, EJECUTA, RECUPERA = 24, 8, 28
CENTROS, MEDIO = (-48, 0, 48), 16      # grados desde el rumbo; cada arco abarca MEDIO a cada lado
DESDE, HASTA = 1.5, 16.0               # bloques desde sus pies
CAMINA, REACCION, PING = 4.317 / 20, 6, 3   # bloques por tick; ticks en reaccionar (0,3 s) y de ida y vuelta (150 ms)
ANCHO_PERSONA = 0.6

def golpea(r, grados):
    return DESDE <= r <= HASTA and any(abs(grados - c) <= MEDIO for c in CENTROS)

def llega(r):
    """En qué tick, contado desde el aviso, el filo pasa por ese radio."""
    return AVISO + (r - DESDE) / (HASTA - DESDE) * EJECUTA

peor, malos, vistos = 99, 0, 0
for n in range(int(DESDE * 10), int(HASTA * 10) + 1):
    r = n / 10
    for g in range(-90, 91):
        if not golpea(r, g):
            continue
        vistos += 1
        # Lo más corto es salir de lado, en línea recta hasta el borde del arco.
        falta = min(MEDIO - abs(g - c) for c in CENTROS if abs(g - c) <= MEDIO)
        sobra = llega(r) - REACCION - PING - r * math.sin(math.radians(falta)) / CAMINA
        peor, malos = min(peor, sobra), malos + (sobra < 0)
assert malos == 0, f'{malos} lugares sin escape'
hueco = (CENTROS[1] - CENTROS[0]) - 2 * MEDIO
print(f'{vistos} lugares revisados: se sale caminando de todos, y en el peor sobran {peor:.1f} ticks')
for r in (3, 5, 8, 12, 16):
    print(f'a {r:>2} bloques: arco de {2 * r * math.sin(math.radians(MEDIO)):.1f}, hueco de {2 * r * math.sin(math.radians(hueco / 2)):.1f}, llega en el tick {llega(r):.0f}')
print(f'una persona cabe en el hueco desde {ANCHO_PERSONA / 2 / math.sin(math.radians(hueco / 2)):.1f} bloques')

E = 22
CX, CY = 420, 440
def p(r, g):
    a = math.radians(g - 90)
    return CX + r * E * math.cos(a), CY + r * E * math.sin(a)
def sector(a, b, r0, r1):
    (x0, y0), (x1, y1), (x2, y2), (x3, y3) = p(r0, a), p(r1, a), p(r1, b), p(r0, b)
    return f'M{x0:.1f} {y0:.1f}L{x1:.1f} {y1:.1f}A{r1*E:.1f} {r1*E:.1f} 0 0 1 {x2:.1f} {y2:.1f}L{x3:.1f} {y3:.1f}A{r0*E:.1f} {r0*E:.1f} 0 0 0 {x0:.1f} {y0:.1f}Z'
s = ['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 840 640" font-family="sans-serif" font-size="14">',
     '<rect width="840" height="640" fill="#F4F6FF"/>']
for r in (4, 8, 12, 16):
    s.append(f'<circle cx="{CX}" cy="{CY}" r="{r*E}" fill="none" stroke="#C3CBE8" stroke-dasharray="3 4"/>')
    x, y = p(r, 180 if r < 9 else 97)
    s.append(f'<text x="{x+4:.0f}" y="{y-4:.0f}" fill="#5A6590">{r}</text>')
for c in CENTROS:
    s.append(f'<path d="{sector(c-MEDIO, c+MEDIO, DESDE, HASTA)}" fill="#4F7FD9" fill-opacity=".35" stroke="#2F3E7E" stroke-width="2"/>')
    x, y = p(11, c)
    s.append(f'<text x="{x:.0f}" y="{y:.0f}" text-anchor="middle" fill="#0B1026">daño</text>')
for c in (-24, 24):
    x, y = p(13, c)
    s.append(f'<text x="{x:.0f}" y="{y:.0f}" text-anchor="middle" fill="#1C6B3A" font-weight="bold">hueco</text>')
x, y = p(17.4, 0)
s += [f'<path d="M{CX} {CY}L{x:.0f} {y:.0f}" stroke="#B0353B" stroke-width="2"/><path d="M{x-6:.0f} {y+10:.0f}L{x:.0f} {y:.0f}L{x+6:.0f} {y+10:.0f}" fill="none" stroke="#B0353B" stroke-width="2"/>',
      f'<text x="{x+10:.0f}" y="{y+8:.0f}" fill="#B0353B">rumbo, fijo desde el tick 0</text>',
      f'<circle cx="{CX}" cy="{CY}" r="{0.6*E}" fill="#8A5BD1"/><text x="{CX}" y="{CY+34}" text-anchor="middle" fill="#0B1026">Aelyra</text>',
      f'<circle cx="{p(8,24)[0]:.1f}" cy="{p(8,24)[1]:.1f}" r="{0.3*E:.1f}" fill="#1C6B3A"/>',
      f'<text x="{CX}" y="600" text-anchor="middle" fill="#0B1026">Aviso {AVISO} ticks, golpe {EJECUTA}, recuperación {RECUPERA}. Arcos de {2*MEDIO}° en {CENTROS[0]}°, 0° y {CENTROS[2]}°; huecos de {hueco}°. De {str(DESDE).replace(".",",")} a {HASTA:.0f} bloques.</text>',
      f'<text x="{CX}" y="622" text-anchor="middle" fill="#5A6590">Cada círculo son 4 bloques. El punto verde es una persona a escala, dentro de un hueco.</text>', '</svg>']
pathlib.Path(__file__).with_name('tajo_creciente.svg').write_text('\n'.join(s), 'utf-8')
