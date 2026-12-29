"""Escribe en los modelos los clips de ataque con los tiempos del contrato. Los tiempos se leen de Accion.java: aquí no se repiten.

Parte de los gestos del estudio v4.3 de ChatGPT (sus poses clave), cambia solo CUÁNDO ocurre cada una, y agrega lo que faltaba:
  · fase I: tensar el arco y las cuatro sueltas de la lluvia, y la gravedad con dos alas
  · fase II: ATURDIDA, y los clips de la fase I (tajo, cambio) a la altura del reposo nuevo
  · fase III: los mismos clips prestados, para que nada quede sin animar

    python3 arte/aelyra/fases/ataques.py        reescribe los clips dentro de los .bbmodel; después, node exportar.cjs

Pide numpy y scipy. No toca cubos, pivotes, texturas, reposos ni transiciones. La gravedad del ejecutable no depende de esto:
un clip nunca decide un golpe.
"""
import json, re, sys, uuid
from pathlib import Path
import numpy as np
from scipy.interpolate import PchipInterpolator
from scipy.optimize import least_squares
from scipy.spatial.transform import Rotation

AQUI = Path(__file__).resolve().parent
JAVA = AQUI.parents[2] / 'src/main/java/moonlight/cielo/logica/celestial'
TIEMPOS = {n: tuple(map(int, v.split(', '))) for n, v in re.findall(r'\b([A-Z_]+)\(\d+, (\d+, \d+, \d+)\)', (JAVA / 'Accion.java').read_text(encoding='utf-8'))}


def numero(clase, nombre):
    return float(re.search(r'\b' + nombre + r' = ([\d.]+)', (JAVA / f'{clase}.java').read_text(encoding='utf-8')).group(1))


def uid(k): return str(uuid.uuid5(uuid.NAMESPACE_URL, 'aelyra-fases/' + k))


class Modelo:
    def __init__(self, archivo):
        self.archivo = AQUI / archivo
        self.m = json.loads(self.archivo.read_text(encoding='utf-8'))
        self.huesos = {}

        def baja(g, padre):
            self.huesos[g['name']] = dict(g=g, padre=padre, o=np.array(g['origin'], float), r=np.array(g['rotation'], float))
            for c in g['children']:
                if isinstance(c, dict): baja(c, g['name'])
        baja(self.m['outliner'][0], None)

    def clip(self, nombre):
        return next(a for a in self.m['animations'] if a['name'] == nombre)

    def canales(self, nombre):
        """{(hueso, canal): [(tick, valor)]}, con los valores tal como los guarda Blockbench."""
        salen = {}
        for b in self.clip(nombre)['animators'].values():
            for k in b['keyframes']: salen.setdefault((b['name'], k['channel']), []).append((round(k['time'] * 20), [float(k['data_points'][0][c]) for c in 'xyz']))
        return {k: sorted(v) for k, v in salen.items()}

    def pone(self, nombre, ticks, canales):
        """`canales` como los de arriba. Quita las claves que no aportan."""
        a = dict(uuid=uid(self.archivo.stem + nombre), name=nombre, length=ticks / 20, loop='once', override=False, snapping=20, animators={})
        for (hueso, canal), filas in canales.items():
            neutro = [1, 1, 1] if canal == 'scale' else [0, 0, 0]
            filas = [(t, [round(float(x), 4) + 0 for x in v]) for t, v in filas]
            if all(v == neutro for _, v in filas): continue
            b = a['animators'].setdefault(self.huesos[hueso]['g']['uuid'], dict(name=hueso, type='bone', keyframes=[]))
            for j, (t, v) in enumerate(filas):
                if 0 < j < len(filas) - 1 and filas[j - 1][1] == v == filas[j + 1][1]: continue
                b['keyframes'].append(dict(uuid=uid(self.archivo.stem + nombre + hueso + canal + str(t)), channel=canal, time=t / 20, interpolation='linear', data_points=[dict(zip('xyz', v))]))
        self.m['animations'] = [x for x in self.m['animations'] if x['name'] != nombre] + [a]

    def guarda(self): self.archivo.write_text(json.dumps(self.m, separators=(',', ':'), ensure_ascii=False), encoding='utf-8')

    def lugar(self, hueso, giros, raiz=3.6):
        """(R, T) de ese hueso con `giros` {hueso: grados que se suman, en los ejes de autor}."""
        cadena = []
        h = hueso
        while h: cadena.append(h); h = self.huesos[h]['padre']
        R, T, antes = np.eye(3), np.array([0, raiz, 0.]), np.zeros(3)
        for h in reversed(cadena):
            q = self.huesos[h]
            T = T + R @ (q['o'] - antes)
            R = R @ Rotation.from_euler('xyz', q['r'] + np.array(giros.get(h, [0, 0, 0]), float), degrees=True).as_matrix()
            antes = q['o']
        return R, T


# ---------------------------------------------------------------- los gestos de cuatro y seis alas
# Altura, inclinación, giro, alabeo, hombro derecho e izquierdo, ala de arriba y de abajo, repliegue, codos, muñecas, mirada. De ChatGPT.
NADA = [0] * 12
GESTOS = {
    'LLUVIA_LUNAR': [[4, 6, -16, 6, -28, 10, 4, 9, 14, 8, 12, 9], [10, 14, -21, 8, 57, -32, 17, 11, 23, 8, -32, 18], [8, -5, 8, -4, 43, 32, -19, 17, -14, 21, -17, 4], [6, 3, 7, -3, 25, 23, -9, 8, 4, 14, -10, 9]],
    'GRAVEDAD': [[6, 13, 0, 0, -20, -34, 22, 12, 20, 7, -20, 9], [12, 18, 0, 0, 2, -15, 29, 17, 17, 3, -12, 12], [1, -22, 0, 0, -58, -67, -22, 21, -17, 16, 38, -13], [1, -14, 0, 0, -49, -62, -16, 14, -8, 8, 25, -7]],
    'PLUMAS': [[3, 5, 0, 0, -18, -34, 12, 1, 18, 13, 22, -3], [6, 10, 0, 0, -42, -57, 22, 15, 49, 22, 33, -6], [5, -12, 0, 0, 15, 0, -18, 14, -27, 5, -20, 6], [4, -7, 0, 0, 4, -17, -12, 8, -12, 4, -9, 5]],
    'DANZA': [[4, 3, 22, -7, 10, -35, 9, 4, 12, 9, 18, 0], [6, 6, 52, -10, 43, -49, 14, 9, 26, 19, -19, 2], [5, -9, -47, 9, -38, 35, -11, 14, 21, 12, 26, 0], [3, -12, -30, 7, -32, 23, -7, 13, 15, 7, 18, 1]],
    'METEORITOS': [[6, 8, 14, 5, 20, 3, 9, 10, 15, 10, -18, 12], [11, 14, 23, 7, 54, 46, 18, 6, 10, 2, -42, 20], [7, -18, -18, -7, -48, 36, -12, 19, -13, 14, 12, -8], [3, -14, 9, 4, -38, -55, -14, 11, -7, 9, 24, -6]],
    'SERAFINES': [[4, -9, 0, 0, -56, -71, 24, 8, 32, 16, 26, -14], [8, -13, 0, 0, -64, -78, 27, 9, 47, 17, 34, -18], [12, 10, 0, 0, 24, 8, 5, 7, -12, 0, -14, 13], [11, 9, 0, 0, 18, 1, 4, 3, -4, 0, -10, 8]],
}
SEGUNDO_METEORITO = [6, -9, -12, -5, -33, 44, -9, 9, 9, 8, 10, -3]
# Lo que no venía en el estudio: se deja caer, con las alas vencidas y los brazos sueltos.
VENCIDA = [-2, -24, 6, 5, -46, -52, -26, -16, 24, 20, 8, -22]


def espejo(p): return [p[0], p[1], -p[2], -p[3], p[5], p[4], *p[6:]]
def parte(p, k): return [x * k for x in p]


def momentos(nombre):
    """[(tick, pose)] con los golpes donde los pone el contrato."""
    a, b, c = TIEMPOS[nombre]
    fin = a + b + c
    if nombre == 'ATURDIDA': return [(0, NADA), (7, parte(VENCIDA, 1.12)), (13, VENCIDA), (30, parte(VENCIDA, .9)), (fin - 14, VENCIDA), (fin, NADA)]
    p, q, r, s = GESTOS[nombre]
    if nombre == 'LLUVIA_LUNAR':
        # Baja la hoja cada vez que llega una oleada, y la vuelve a subir.
        cada, n = int(numero('Lluvia', 'CADA')), int(numero('Lluvia', 'OLEADAS'))
        medio = [(x + y) / 2 for x, y in zip(q, r)]
        salen = [(0, NADA), (.44 * a, p), (.85 * a, q)]
        for k in range(n): salen += [(a + k * cada, r)] + ([(a + k * cada + cada * .55, medio)] if k < n - 1 else [])
        return salen + [(a + b + 5, s), (a + b + .6 * c, parte(s, .28)), (fin, NADA)]
    if nombre == 'PLUMAS':
        cada, n = int(numero('Plumas', 'CADA')), int(numero('Plumas', 'ABANICOS'))
        salen = [(0, NADA), (.44 * a, p), (.82 * a, q)]
        for k in range(n): salen += [(a + k * cada + 2, r)] + ([(a + k * cada + cada * .72, q)] if k < n - 1 else [])
        return salen + [(a + n * cada - 2, s), (a + b + .5 * c, parte(s, .28)), (fin, NADA)]
    if nombre == 'DANZA':
        # Un corte por lado, y el giro: la vuelta entera la da la raíz, aparte.
        pasa, cada = int(numero('Danza', 'PASA')), a + int(numero('Danza', 'PASA'))
        gira = a + 2 * cada + pasa + int(numero('Danza', 'GIRO_AVISO'))
        salen = [(0, NADA), (.44 * a, p), (.86 * a, q)]
        for k in range(3):
            f = espejo if k % 2 else (lambda x: x)
            salen += [(a + k * cada + pasa * .6, f(r)), (a + k * cada + pasa + 3, f(s))]
            if k < 2: salen += [(a + (k + 1) * cada - 5, espejo(f(q)))]
        return salen + [(gira - 8, q), (gira + 2, r), (gira + 6, s), (a + b + .5 * c, parte(s, .28)), (fin, NADA)]
    if nombre == 'METEORITOS': return [(0, NADA), (.40 * a, p), (.86 * a, q), (a, r), (a + .5 * b, SEGUNDO_METEORITO), (a + b, s), (a + b + .5 * c, parte(s, .28)), (fin, NADA)]
    if nombre == 'SERAFINES': return [(0, NADA), (.44 * a, p), (.85 * a, q), (a, r), (a + .3 * c, s), (a + .7 * c, parte(s, .3)), (fin, NADA)]
    # La gravedad sostiene la carga mientras atrae y baja las manos justo al estallar.
    return [(0, NADA), (.44 * a, p), (a, q), (a + .5 * b, parte(q, 1.06)), (a + b - 4, q), (a + b, r), (a + b + 8, s), (a + b + .62 * c, parte(s, .28)), (fin, NADA)]


def gesto(modelo, nombre, factor=1):
    """Reparte la pose por el cuerpo, con las alas, el pelo y la ropa algo atrasados. Es el reparto del estudio."""
    fin = sum(TIEMPOS[nombre])
    curva = PchipInterpolator(*zip(*momentos(nombre)))
    poses = curva(range(fin + 1)) * factor
    canales = {}
    for k in modelo.huesos:
        for t, (h, x, y, z, R, L, u, v, fold, e, w, mira) in enumerate(poses):
            signo = 1 if 'der' in k else -1
            brazo = R if signo == 1 else L
            giro = [0, 0, 0]
            tarde = lambda j: poses[max(0, t - j)] * min(1, (fin - t) / 6)
            if k == 'raiz':
                canales.setdefault((k, 'position'), []).append((t, [0, 3.6 + h, 0]))
                if nombre == 'DANZA':
                    gira = fin - TIEMPOS[nombre][2] - 5
                    f = np.clip((t - gira) / 7, 0, 1)
                    # Se queda en 360, que es lo mismo que 0: volver sería otra vuelta.
                    giro = [0, 360 * f * f * (3 - 2 * f), 0]
            if k == 'torso': giro = [x, y, z]
            if k == 'cabeza': giro = [mira - x * .68, -y * .72, -z * .76]
            if k.startswith('brazo_'): giro = [e * .45, signo * (-e - abs(y) * .38), signo * brazo]
            if k.startswith('codo_'): giro = [e, 0, 0]
            if k.startswith('muneca_'): giro = [-e * .4, 0, signo * w * .65]
            if k.startswith('mano_'): giro = [0, 0, -signo * brazo * .28]
            if re.match('ala_[123]', k):
                arriba = k[4] == '1'
                giro = [-.34 * x, -signo * fold * (1 if arriba else .75), signo * (u if arriba else v) - z * .7]
            if k.startswith('carpo_'): giro = [0, -signo * tarde(2)[8] * .26, signo * tarde(2)[6] * .28]
            if k.startswith('fila_'): giro = [0, 0, signo * tarde(2 + int(k[-1]))[6] * .15]
            if k.startswith('melena_'): giro = [tarde(2 + int(k[-1]))[1] * .25, 0, tarde(3)[2] * .09]
            if k.startswith('lazo_'): giro = [-tarde(3)[0] * .6, 0, tarde(4)[2] * .15]
            if k == 'faldones': giro = [0, tarde(3)[2] * .38, tarde(2)[3] * .4]
            if k.startswith('pierna_'): giro = [signo * h * .7, 0, signo * h * .43]
            if k.startswith('rodilla_'): giro = [-h * .7, 0, 0]
            canales.setdefault((k, 'rotation'), []).append((t, np.array(giro) * [-1, -1, 1]))
    return canales


# ---------------------------------------------------------------- el arco
CUERDA, DESCANSA, TIRA = 17.55, 7.1, 9.0


def arco(modelo):
    """La lluvia de la fase I: apunta al cielo, tensa y suelta cuatro veces. Las manos se resuelven con el encaje real de la cuerda."""
    a, b, c = TIEMPOS['LLUVIA_LUNAR']
    fin, cada, n = a + b + c, int(numero('Lluvia', 'CADA')), int(numero('Lluvia', 'OLEADAS'))
    suelta = [int(numero('Lluvia', 'SUELTA')) + k * cada for k in range(n)]

    def tension(t):
        """De 0 a 1, y si la flecha está puesta. Después de soltar la mano vuelve a buscar la cuerda."""
        for k, s in enumerate(suelta):
            de = s - (7 if k == 0 else 9)
            if de <= t <= s: x = (t - de) / (s - de - 1); x = min(1, x); return x * x * (3 - 2 * x), True
        return 0, False

    def mano(t):
        """Cuánto está atrás la mano: sigue a la cuerda, y tras soltar avanza hasta ella."""
        for k, s in enumerate(suelta):
            if s < t <= s + 6: x = (t - s) / 6; return 1 - x * x * (3 - 2 * x)
        return tension(t)[0]

    torso = np.array([11, 14, 0.])
    # El arco apunta arriba y adelante; la cuerda queda en el plano vertical, a un lado de la cara.
    apunta = np.array([.06, .84, -.54]); apunta /= np.linalg.norm(apunta)
    lado = np.array([1, 0, 0.]); alto = np.cross(lado, apunta) * -1; alto /= np.linalg.norm(alto)
    agarre = np.array([6.5, 67.5, -17.])
    palma = np.array([0, -3.2, -.6])

    def giros(v):
        return {'torso': torso, 'brazo_der': v[0:3], 'codo_der': [v[3], 0, 0], 'muneca_der': v[4:7], 'mano_der': v[7:10],
                'brazo_izq': v[10:13], 'codo_izq': [v[13], 0, 0], 'muneca_izq': v[14:17]}

    def falta(v, x):
        g = giros(v)
        R, T = modelo.lugar('arma', g)
        Q, U = modelo.lugar('mano_izq', g)
        muesca = T + R @ np.array([-DESCANSA - TIRA * x, 0, 1.2])
        codos = [min(0, v[3] + 40) * .5, min(0, v[13] + 10) * .5, max(0, v[3] - 90) * .5, max(0, v[13] - 118) * .5]
        return np.r_[(T - agarre) * .5, (R[:, 0] - apunta) * 26, (R[:, 1] - alto) * 13, (U + Q @ palma - muesca) * 2.2, np.array(v) * .012, codos]

    pasos, v = 13, np.array([60, 0, 60, 20, 0, 0, 0, 0, 0, 0, 60, 0, -30, 60, 0, 0, 0.])
    solucion = []
    for j in range(pasos):
        x = j / (pasos - 1)
        mejor = None
        for semilla in ([v] if j else [v] + [v + np.random.default_rng(s).uniform(-50, 50, 17) for s in range(40)]):
            r = least_squares(falta, semilla, args=(x,))
            if mejor is None or r.cost < mejor.cost: mejor = r
        v = mejor.x
        g = giros(v); R, T = modelo.lugar('arma', g); Q, U = modelo.lugar('mano_izq', g)
        solucion.append(v.copy())
        if j in (0, pasos - 1): print(f'  arco, tensión {x:.0f}: la palma queda a {np.linalg.norm(U + Q @ palma - T - R @ np.array([-DESCANSA - TIRA * x, 0, 1.2])):.2f} de la muesca y el arco a {np.degrees(np.arccos(min(1, R[:, 0] @ apunta))):.1f}° de donde apunta')
    pose = PchipInterpolator(np.linspace(0, 1, pasos), np.array(solucion))
    entra = lambda t: (lambda x: x * x * (3 - 2 * x))(np.clip(t / 5, 0, 1)) * (lambda x: 1 - x * x * (3 - 2 * x))(np.clip((t - suelta[-1] - 5) / (fin - suelta[-1] - 5), 0, 1))
    canales = gesto(modelo, 'LLUVIA_LUNAR', .55)
    for k in [k for k in canales if re.match('(torso|cabeza|brazo|codo|muneca|mano)', k[0])]: del canales[k]
    for t in range(fin + 1):
        x, puesta = tension(t)
        e, g = entra(t), giros(pose(mano(t)))
        # Un respingo al soltar, solo del cuerpo: las dos manos cuelgan de él.
        golpe = sum(np.exp(-(t - s - 1.2) ** 2 / 3) for s in suelta) * 2.2
        g['torso'] = np.array(g['torso']) + [-golpe, 0, 0]
        g['cabeza'] = np.array([24, -10, 0.])
        for h, q in g.items(): canales.setdefault((h, 'rotation'), []).append((t, np.array(q) * e * [-1, -1, 1]))
        d = TIRA * x
        for s, h in ((1, 'cuerda_alta'), (-1, 'cuerda_baja')):
            canales.setdefault((h, 'scale'), []).append((t, [1, np.hypot(CUERDA, d) / CUERDA, 1]))
            canales.setdefault((h, 'rotation'), []).append((t, [0, 0, -s * np.degrees(np.arctan2(d, CUERDA))]))
        canales.setdefault(('flecha', 'position'), []).append((t, [d, 0, 0]))
        canales.setdefault(('flecha', 'scale'), []).append((t, [1, 1, 1] if puesta else [0, 0, 0]))
    return canales


def flecha(modelo):
    """Cuelga la flecha del arco, como en Arco-Tension.bbmodel. Su dibujo ya está en el atlas de esa prueba, que solo agrega píxeles al del arco."""
    if 'flecha' in modelo.huesos: return
    f = json.loads((AQUI / 'Arco-Tension.bbmodel').read_text(encoding='utf-8'))
    g = next(c for c in f['outliner'][0]['children'] if isinstance(c, dict) and c['name'] == 'flecha')
    mueve = modelo.huesos['arma']['o']
    cubos = {c['uuid']: c for c in f['elements']}
    for u in g['children']:
        c = cubos[u]
        for k in ('origin', 'from', 'to'): c[k] = [x + y for x, y in zip(c[k], mueve)]
        modelo.m['elements'].append(c)
    g['origin'] = [x + y for x, y in zip(g['origin'], mueve)]
    modelo.huesos['arma']['g']['children'].append(g)
    modelo.huesos['flecha'] = dict(g=g, padre='arma', o=np.array(g['origin'], float), r=np.zeros(3))
    modelo.m['textures'][0]['source'] = f['textures'][0]['source']


def prestar(de, a, nombre):
    """Un clip de otra fase, a la altura de esta. Lo que en esta fase no existe se salta."""
    canales = {k: v for k, v in de.canales(nombre).items() if k[0] in a.huesos and k[0] != 'flecha' and not k[0].startswith('cuerda')}
    a.pone(nombre, round(de.clip(nombre)['length'] * 20), canales)


if __name__ == '__main__':
    uno, dos, tres = Modelo('Aelyra-I.bbmodel'), Modelo('Aelyra-II.bbmodel'), Modelo('Aelyra-III.bbmodel')
    flecha(uno)
    for nombre in ('REPOSO', 'APARICION', 'TAJO_CRECIENTE', 'CAMBIO_FASE', 'CAIDA', 'SALIDA_I'):
        # Fuera de la lluvia no hay flecha.
        clip, u = uno.clip(nombre), uno.huesos['flecha']['g']['uuid']
        clip['animators'][u] = dict(name='flecha', type='bone', keyframes=[dict(uuid=uid(nombre + 'sin' + str(t)), channel='scale', time=t, interpolation='linear', data_points=[dict(x=0, y=0, z=0)]) for t in (0, clip['length'])])
    uno.pone('LLUVIA_LUNAR', sum(TIEMPOS['LLUVIA_LUNAR']), arco(uno))
    pesa = gesto(uno, 'GRAVEDAD', .8)
    pesa[('flecha', 'scale')] = [(0, [0, 0, 0]), (sum(TIEMPOS['GRAVEDAD']), [0, 0, 0])]
    uno.pone('GRAVEDAD', sum(TIEMPOS['GRAVEDAD']), pesa)
    for nombre in ('LLUVIA_LUNAR', 'GRAVEDAD', 'PLUMAS', 'DANZA', 'METEORITOS', 'SERAFINES', 'ATURDIDA'): dos.pone(nombre, sum(TIEMPOS[nombre]), gesto(dos, nombre))
    tres.pone('LLUVIA_LUNAR', sum(TIEMPOS['LLUVIA_LUNAR']), gesto(tres, 'LLUVIA_LUNAR', .8))
    # Las caídas propias de cada fase se conservan en sus modelos.
    for nombre in ('TAJO_CRECIENTE', 'CAMBIO_FASE'):
        prestar(uno, dos, nombre)
        prestar(uno, tres, nombre)
    reflejo = round(dos.clip('REFLEJO_LUNAR')['length'] * 20)
    assert reflejo == sum(TIEMPOS['REFLEJO_LUNAR']), f'el reflejo del estudio dura {reflejo}'
    from gestos import aplicar
    aplicar(uno, dos, tres, TIEMPOS, numero)
    for m in (uno, dos, tres):
        m.guarda()
        print(m.archivo.stem, {a['name']: round(a['length'] * 20) for a in m.m['animations']})
