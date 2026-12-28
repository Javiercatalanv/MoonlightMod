"""Hace los sonidos del mod desde cero, sin muestras ajenas. Uso: python3 arte/sonidos.py (necesita ffmpeg)."""
import subprocess, tempfile, wave
from pathlib import Path
import numpy as np

S = Path(__file__).parent.parent / "src/main/resources/assets/moonlight_cielo/sounds"
S.mkdir(parents=True, exist_ok=True)
R = 44100
azar = np.random.default_rng(12)
def t(s): return np.arange(int(s * R)) / R
def nota(f, s, cae=4, armonicos=((1, 1), (2.76, .35), (5.4, .14))):
    x = t(s); return sum(a * np.sin(2 * np.pi * f * k * x) * np.exp(-x * cae * (1 + .5 * i)) for i, (k, a) in enumerate(armonicos))
def ruido(s, corte):
    """Ruido grave o agudo: un filtro simple en frecuencia. `corte` puede cambiar en el tiempo (desde, hasta)."""
    n = azar.standard_normal(int(s * R)); f = np.fft.rfft(n); w = np.fft.rfftfreq(len(n), 1 / R)
    def con(c): return np.fft.irfft(f / (1 + (w / c) ** 2), len(n))
    if np.isscalar(corte): y = con(corte)
    else:
        k = np.linspace(0, 1, len(n)); y = con(corte[0]) * (1 - k) + con(corte[1]) * k
    return y / np.abs(y).max()
def suma(*partes):
    largo = max(int(d * R) + len(p) for d, p in partes); y = np.zeros(largo)
    for d, p in partes: y[int(d * R):int(d * R) + len(p)] += p
    return y
def eco(y, veces=((.09, .35), (.17, .25), (.29, .16), (.43, .09))): return suma((0, y), *[(d, y * a) for d, a in veces])
def baja(desde, hasta, s): x = t(s); return np.sin(2 * np.pi * np.cumsum(np.geomspace(desde, hasta, len(x))) / R)
def guarda(n, y, fuerza=.8):
    y = y / np.abs(y).max() * fuerza; b = min(400, len(y) // 8)
    y[:60] *= np.linspace(0, 1, 60); y[-b:] *= np.linspace(1, 0, b)
    with tempfile.NamedTemporaryFile(suffix=".wav") as f:
        w = wave.open(f.name, "wb"); w.setnchannels(1); w.setsampwidth(2); w.setframerate(R); w.writeframes((y * 32767).astype("<i2").tobytes()); w.close()
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", f.name, "-c:a", "libvorbis", "-q:a", "4", "-map_metadata", "-1", str(S / f"{n}.ogg")], check=True)

x = t(2.6)
golpe = ruido(2.6, (900, 90)) * np.exp(-x * 2.2) + .9 * baja(95, 28, 2.6) * np.exp(-x * 2.6)
brillo = suma(*[(.12 + i * .07, nota(f, 1.6, 3) * .22) for i, f in enumerate((1318, 988, 1661, 1975, 1480))])
guarda("caida", eco(suma((0, golpe), (0, brillo))), .95)
guarda("descubrir", eco(suma(*[(i * .13, nota(f, 1.5, 3) * .5) for i, f in enumerate((587, 880, 1109, 1318, 1760))])))
guarda("hilo", eco(suma((0, nota(440, 1.2, 4, ((1, 1), (2, .5), (3, .25)))), (.16, nota(659, 1.4, 4, ((1, 1), (2, .5), (3, .25)))))))
guarda("farol", eco(suma((0, nota(784, 1.2, 4)), (.05, nota(1175, 1.2, 4) * .6))))
x = t(1.8); guarda("medusa", eco(np.sin(2 * np.pi * (420 + 70 * np.sin(x * 5)) * x / 1) * 0 + np.sin(2 * np.pi * np.cumsum(420 + 90 * np.sin(x * 6)) / R) * np.sin(np.pi * x / 1.8) ** 2 + .3 * nota(1260, 1.8, 3)), .5)
def ladrido(f, s): return baja(f, f * .62, s) * np.sin(np.pi * t(s) / s) + .35 * baja(f * 2, f * 1.3, s) * np.sin(np.pi * t(s) / s)
guarda("zorro", eco(suma((0, ladrido(880, .13)), (.2, ladrido(980, .16)))), .6)
x = t(2.0); guarda("sombra", eco(ruido(2.0, (300, 1400)) * np.sin(np.pi * x / 2) ** 2 * (.6 + .4 * np.sin(x * 38)) + .5 * baja(120, 70, 2.0) * np.sin(np.pi * x / 2)), .7)
x = t(3.0); acorde = sum(np.sin(2 * np.pi * f * x * (1 + .0008 * np.sin(x * 4))) for f in (196, 293.7, 440, 587.3))
guarda("portal", eco(acorde * np.sin(np.pi * x / 3) ** 1.5 * .3 + ruido(3.0, (200, 2600)) * np.sin(np.pi * x / 3) ** 2 * .35))
x = t(3.4); guarda("eclipse", eco(sum(np.sin(2 * np.pi * f * x + 2 * np.sin(x * 1.7)) for f in (55, 58.3, 82.4, 110.5)) * np.sin(np.pi * x / 3.4) * .3 + ruido(3.4, 160) * .4 * np.sin(np.pi * x / 3.4)), .9)
x = t(1.3); guarda("rayo", eco(baja(1900, 90, 1.3) * np.exp(-x * 4) + ruido(1.3, (4000, 200)) * np.exp(-x * 5)), .85)
x = t(4.5); fin = baja(220, 30, 4.5) * np.exp(-x * .8) * .7 + ruido(4.5, (1200, 80)) * np.exp(-x * 1.1) * .6
guarda("eclipse_cae", eco(suma((0, fin), *[(1.4 + i * .22, nota(f, 2.4, 1.8) * .3) for i, f in enumerate((392, 587, 784, 988, 1175, 1568))])), .77)

# La grieta: tensión que sube, vidrio que estalla con un golpe hondo, y un acorde que queda en el aire
def vidrio(cuando, cuantos, dura):
    return suma(*[(cuando + dura * azar.random() ** 2, nota(1800 + 5200 * azar.random(), .5, 9, ((1, 1), (1.47, .5), (2.09, .3))) * (.04 + .13 * azar.random())) for _ in range(cuantos)])
x = t(2.4); sube = (ruido(2.4, (150, 3000)) * .5 + baja(60, 210, 2.4) * .5) * (x / 2.4) ** 2.2
trizas = suma(*[(k, ruido(.09, 7000) * np.exp(-t(.09) * 60) * (.35 + .1 * i)) for i, k in enumerate((.05, .55, .98, 1.42, 1.8, 2.05, 2.22))])
x = t(5.5); golpe = ruido(5.5, (2600, 60)) * np.exp(-x * 1.5) * 1.2 + baja(130, 24, 5.5) * np.exp(-x * 1.1) * 1.3
x = t(7); coro = sum(np.sin(2 * np.pi * f * x + 1.5 * np.sin(x * (2 + i * .3))) for i, f in enumerate((146.8, 220, 293.7, 440, 554.4, 880))) * np.clip(x / 1.2, 0, 1) * np.exp(-np.clip(x - 2.2, 0, None) * .75) * .17
todo = eco(suma((0, sube * 1.3), (0, trizas * 2), (2.4, golpe), (2.4, vidrio(0, 90, 1.6) * 1.5), (2.7, coro * 2)))
guarda("grieta", np.tanh(todo / np.abs(todo).max() * 2.2), .54)  # margen para la rotura y para la mezcla con otros efectos
x = t(1.1); guarda("vigia", eco(baja(260, 1500, 1.1) * np.exp(-x * 2.6) * .7 + ruido(1.1, (5000, 700)) * np.exp(-x * 4)), .85)

# El rey: un cuerno hondo con campana. El tajo: aire cortado
x = t(3.2); cuerno = sum(a * np.sin(2 * np.pi * 73.4 * k * x + .6 * np.sin(x * 5)) for k, a in ((1, 1), (2, .7), (3, .5), (4, .28), (5, .16))) * np.clip(x / .25, 0, 1) * np.exp(-np.clip(x - 1.2, 0, None) * 1.8)
guarda("rey", eco(suma((0, cuerno), (.1, nota(293.7, 2.6, 1.6, ((1, .5), (2.76, .35), (5.4, .2), (8.9, .1)))))), .76)
x = t(.7); guarda("tajo", eco(ruido(.7, (6000, 900)) * np.sin(np.pi * x / .7) ** 2 + .4 * baja(1400, 240, .7) * np.exp(-x * 5)), .85)

# Catedral. Efectos no musicales en mono para que se localicen dentro del juego.
azar = np.random.default_rng(1121)
def impacto(f, s, d):
    return (nota(f,s,d,((1,1),(2.39,.45),(4.18,.26),(6.3,.13))) + .45*ruido(s,4100)*np.exp(-t(s)*44))
x=t(.41)
guarda("desenvainar",eco(suma((0,ruido(.41,(1700,8500))*np.sin(np.pi*x/.41)),(.18,.48*impacto(1142,.7,7)))),.76)
x=t(.72)
guarda("carga",eco((ruido(.72,(115,1500))+.38*baja(51,159,.72))*np.sin(np.pi*x/.72)**.65),.85)
guarda("fractura",eco(suma(*[(azar.uniform(0,.23),impacto(azar.uniform(730,2670),.92,6)*azar.uniform(.2,.7)) for _ in range(14)])),.86)
guarda("corona",eco(suma((0,impacto(219,3,1.9)),(.27,.67*impacto(537,2,2.3)),(.44,.32*impacto(797,2,3)),(.51,.17*impacto(541,2,3)))),.88)
x=t(.21)
guarda("paso",suma((0,(ruido(.21,340)+.45*baja(156,68,.21))*np.exp(-19*x)),(.035,.21*impacto(932,.17,28))),.64)
x=t(5.7)
guarda("vigilia",eco(suma((0,ruido(5.7,(460,115))*np.sin(np.pi*x/5.7)**2),(.82,.46*impacto(187,4,.93)))),.51)
guarda("boveda",eco(ruido(5.7,(265,960))*np.sin(np.pi*x/5.7)**2*(.6+.4*np.sin(x*5)),((.31,.58),(.62,.36),(.97,.22))),.37)
guarda("coro",eco((ruido(5.7,520)*.26+sum(np.sin(2*np.pi*f*x+.42*np.sin(4*x+f)) for f in (96,96.6,191.8,288.3))*.12)*np.sin(np.pi*x/5.7)**2),.39)

# Sobrescribe la caída antigua y añade el sonido de aproximación y de intercepción.
import runpy
runpy.run_path(str(Path(__file__).with_name("meteorito_sonidos.py")))

runpy.run_path(str(Path(__file__).with_name("diseno_sonoro.py")))
