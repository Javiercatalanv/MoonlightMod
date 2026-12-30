#!/usr/bin/env python3
"""Arma la pista de sonido de un video de `Vistas`, que se graba en cámara lenta y sin sonido.

    python3 herramientas/mezcla_video.py sonidos.txt video.mp4 salida.mp4

Lee lo que anotó el juego (qué sonó, cuándo, a qué distancia y de qué lado) y lo mezcla con las reglas de Minecraft: la fuerza cae en línea
recta hasta 16 bloques por punto de volumen, y mientras habla Aelyra se aparta lo mismo que en `Mezcla.java`. Es una reconstrucción: lo que
sale de verdad por el juego se guarda con [audio] en el mensaje. Necesita numpy, scipy y ffmpeg.
"""
import json, re, subprocess, sys
from pathlib import Path
import numpy as np

AQUI = Path(__file__).resolve().parent.parent
SONIDOS = AQUI / "src/main/resources/assets/moonlight_cielo"
JAVA = AQUI / "src/main/java/moonlight/cielo"
HZ = 44100


def leer(archivo):
    datos = subprocess.run(["ffmpeg", "-v", "error", "-i", str(archivo), "-f", "f32le", "-ac", "1", "-ar", str(HZ), "-"], capture_output=True, check=True).stdout
    return np.frombuffer(datos, np.float32)


def reglas():
    """Lo que dice el código, para que no haya dos listas."""
    voces = (JAVA / "celestial/Voces.java").read_text("utf8")
    frases = (JAVA / "celestial/Frase.java").read_text("utf8")
    mezcla = (JAVA / "cliente/celestial/Mezcla.java").read_text("utf8")
    avisa = {m[1]: m[2] == "true" for m in re.finditer(r'^    [A-Z_0-9]+\("(\w+)".*, (true|false)\)[,;]', voces, re.M)}
    habla = {"aelyra_voz_" + m[1].lower(): int(m[2]) for m in re.finditer(r"^    [A-Z]+\(Sonidos\.AELYRA_VOZ_(\w+), (\d+), \w+\)[,;]", frases, re.M)}
    n = {k: float(v) for k, v in re.findall(r"(FONDO|MUNDO|PELEA) = ([\d.]+)F", mezcla)}
    desde, hasta = (int(re.search(rf"{k} = (\d+)", mezcla)[1]) for k in ("DESCEND_DESDE", "DESCEND_HASTA"))
    assert len(avisa) == 63 and len(habla) == 9 and len(n) == 3
    return avisa, habla, n, desde, hasta


def queda(nombre, canal, avisa, habla, n):
    if nombre in habla or nombre in ("aelyra_aviso", "aelyra_caida", "rey_arise"): return 1
    if nombre in avisa: return 1 if avisa[nombre] else n["PELEA"]
    if nombre in ("aelyra_aparicion", "aelyra_fase", "aelyra_tajo"): return n["PELEA"]
    return {"MUSIC": n["FONDO"], "AMBIENT": n["FONDO"], "WEATHER": n["FONDO"], "RECORDS": n["MUNDO"], "BLOCKS": n["MUNDO"], "NEUTRAL": n["MUNDO"]}.get(canal, 1)


def mezclar(lineas, dura, apartar=True):
    avisa, habla, n, d_desde, d_hasta = reglas()
    suenan = []
    # Quien prepara la toma lanza el ataque un instante antes: ese sonido es de la toma que sigue.
    tomas = [linea[linea.index("TOMA|"):].strip().split("|") for linea in lineas if "TOMA|" in linea]
    tomas = [(int(ms), float(t)) for _, t, _, ms in tomas]
    for linea in lineas:
        if "SONIDO|" not in linea: continue
        _, t, tomando, cual, canal, volumen, tono, lejos, lado, ms = linea[linea.index("SONIDO|"):].strip().split("|")
        if tomando != "si":
            t = next((desde for cuando, desde in tomas if 0 <= cuando - int(ms) < 900), None)
            if t is None: continue
        if not cual.startswith("moonlight_cielo:"): continue
        suenan.append((float(t), cual.split(":")[1], canal, float(volumen), float(tono), float(lejos), float(lado)))
    largo = int(dura * HZ) + HZ
    # Cuánto está apartado lo demás en cada tick.
    quiere = np.zeros(int(dura * 20) + 40)
    for t, cual, *_ in suenan:
        a = int(t * 20)
        if cual in habla: quiere[a:a + habla[cual]] = 1
        elif cual == "aelyra_descend": quiere[a + d_desde:a + d_hasta] = 1
    k, v = np.zeros_like(quiere), 0
    for i, q in enumerate(quiere): k[i] = v = min(1, v + 0.5) if q else max(0, v - 1 / 12)
    apartado = np.repeat(k, HZ // 20)[:largo]
    apartado = np.pad(apartado, (0, max(0, largo - len(apartado))))
    # Los provisionales de la fase III suenan con el archivo de otro.
    archivos = {n: d["sounds"][0].split(":")[1] for n, d in json.load(open(SONIDOS / "sounds.json")).items()}
    pista, voces, guardados = np.zeros((largo, 2)), np.zeros((largo, 2)), {}
    for t, cual, canal, volumen, tono, lejos, lado in suenan:
        if cual not in guardados: guardados[cual] = leer(SONIDOS / f"sounds/{archivos[cual]}.ogg")
        x = guardados[cual]
        tono = min(2, max(0.5, tono))
        if tono != 1: x = np.interp(np.arange(0, len(x) - 1, tono), np.arange(len(x)), x)
        fuerza = min(1, volumen) * max(0, 1 - lejos / (16 * max(1, volumen)))
        a = int(t * HZ)
        x = x[:largo - a] * fuerza
        if apartar: x = x * (1 - (1 - queda(cual, canal, avisa, habla, n)) * apartado[a:a + len(x)])
        # Un parlante a cada lado, sin perder fuerza en el medio.
        g = (lado * 0.7 + 1) * np.pi / 4
        for c, parte in enumerate((np.cos(g), np.sin(g))):
            pista[a:a + len(x), c] += x * parte
            if cual in habla or cual == "aelyra_descend": voces[a:a + len(x), c] += x * parte
    return pista[:int(dura * HZ)], voces[:int(dura * HZ)], suenan


if __name__ == "__main__":
    from scipy.io import wavfile
    notas, video, salida = sys.argv[1:]
    dura = float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", video], capture_output=True, text=True).stdout)
    pista, _, suenan = mezclar(open(notas, errors="replace").read().splitlines(), dura)
    pico = np.abs(pista).max()
    print(f"{len(suenan)} sonidos en {dura:.1f} s, pico {20 * np.log10(pico + 1e-9):.1f} dB")
    # Solo para el video: si alguna vez pasara del máximo se baja entera, sin recortar.
    wavfile.write("/tmp/pista.wav", HZ, (pista / max(1, pico / 0.98) * 32767).astype(np.int16))
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", video, "-i", "/tmp/pista.wav", "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-shortest", "-movflags", "+faststart", salida], check=True)
