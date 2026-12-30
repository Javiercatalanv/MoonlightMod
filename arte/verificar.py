"""Revisa que las texturas calcen con arte/lista.json y arma las muestras ampliadas.
Uso: python3 arte/verificar.py [--muestras]"""
import json, sys
from pathlib import Path
from PIL import Image

aqui = Path(__file__).parent
base = aqui.parent / "src/main/resources/assets/moonlight_cielo/textures"
lista = json.loads((aqui / "lista.json").read_text(encoding="utf-8"))
def colores(cuales): return {tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) for c in cuales}
paleta, rojos = colores(lista["paleta"]), colores(lista["paleta_roja"])
fallas = []
for nombre, pide in lista["texturas"].items():
    archivo = base / f"{nombre}.png"
    if not archivo.exists():
        fallas.append(f"{nombre}: falta"); continue
    im = Image.open(archivo).convert("RGBA")
    if list(im.size) != pide["tamano"]:
        fallas.append(f"{nombre}: mide {im.size[0]}x{im.size[1]} y debe medir {pide['tamano'][0]}x{pide['tamano'][1]}"); continue
    puntos = [im.getpixel((x, y)) for y in range(im.height) for x in range(im.width)]
    if not any(p[3] for p in puntos): fallas.append(f"{nombre}: está vacía")
    if pide["tipo"] in ("opaca", "luz") and any(p[3] < 255 for p in puntos): fallas.append(f"{nombre}: no lleva transparencia")
    if pide["tipo"] == "recorte":
        if any(0 < p[3] < 255 for p in puntos): fallas.append(f"{nombre}: tiene semitransparencias")
        if all(p[3] for p in puntos): fallas.append(f"{nombre}: le falta el fondo transparente")
    if pide["tipo"] in ("opaca", "recorte", "libre"):
        fuera = {p[:3] for p in puntos if p[3]} - paleta - (rojos if pide.get("rojos") else set()) - colores(pide.get("mas", []))
        if fuera: fallas.append(f"{nombre}: {len(fuera)} colores fuera de la paleta, como #%02X%02X%02X" % sorted(fuera)[0])
    if pide["tipo"] == "luz" and any(max(im.getpixel((x, y))[:3]) > 40 for x in (0, im.width - 1) for y in (0, im.height - 1)):
        fallas.append(f"{nombre}: las esquinas deben ser casi negras")
# El brillo se suma a lo que hay detrás sin mirar la transparencia: un color escondido bajo alfa 0 se ve igual.
for p in base.rglob("*_brillo.png"):
    if any(q[3] == 0 and max(q[:3]) > 0 for q in Image.open(p).convert("RGBA").getdata()): fallas.append(f"{p.stem}: hay color donde es transparente, y se vería como luz")
sobran = {str(p.relative_to(base).with_suffix("")).replace("\\", "/") for p in base.rglob("*.png")} - set(lista["texturas"])
fallas += [f"{s}: no está en la lista" for s in sorted(sobran)]

if "--muestras" in sys.argv:
    chicas = [n for n, p in lista["texturas"].items() if p["tamano"] == [16, 16] and (base / f"{n}.png").exists()]
    columnas, lado = 6, 144
    hoja = Image.new("RGB", (columnas * lado, -(-len(chicas) // columnas) * lado), (70, 74, 92))
    for i, n in enumerate(chicas):
        im = Image.open(base / f"{n}.png").convert("RGBA")
        if lista["texturas"][n]["tipo"] == "opaca":
            junta = Image.new("RGBA", (48, 48))
            for a in range(9): junta.paste(im, (a % 3 * 16, a // 3 * 16))
            im = junta.crop((8, 8, 40, 40))
        im = im.resize((128, 128), Image.NEAREST)
        hoja.paste(im, (i % columnas * lado + 8, i // columnas * lado + 8), im)
    (aqui / "muestras").mkdir(exist_ok=True)
    hoja.save(aqui / "muestras/texturas.png")

print("\n".join(fallas) if fallas else f"Las {len(lista['texturas'])} texturas están bien.")
sys.exit(bool(fallas))
