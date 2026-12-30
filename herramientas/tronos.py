"""Pasa los dos tronos aprobados (arte/tronos/*.bbmodel) a la tabla de caras que lee el juego, y deja sus texturas en su lugar.
No cambia ninguna medida: solo saca las caras que otro cubo tapa por completo."""
import json, shutil
from pathlib import Path
from PIL import Image

raiz = Path(__file__).parent.parent
arte, recursos = raiz / "arte/tronos", raiz / "src/main/resources/assets/moonlight_cielo"
CARAS = {"down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1), "west": (0, 0), "east": (0, 1)}
despertar = json.loads((arte / "Despertar.json").read_text(encoding="utf-8"))
registro = raiz / "arte/lista.json"
MIN = 1e-6


def corto(v):
    return f"{v:.4f}".rstrip("0").rstrip(".")


def tapada(cubos, este, eje, lado):
    a, b = este["from"], este["to"]
    plano = b[eje] if lado else a[eje]
    otros = [n for n in range(3) if n != eje]
    for c in cubos:
        if c is este or any(c["from"][n] > a[n] + MIN or c["to"][n] < b[n] - MIN for n in otros): continue
        if (c["from"][eje] <= plano + MIN and c["to"][eje] > plano + MIN) if lado else (c["to"][eje] >= plano - MIN and c["from"][eje] < plano - MIN): return True
    return False


for nombre in ("Vaelkor", "Aelyra"):
    datos, cual = json.loads((arte / f"{nombre}.bbmodel").read_text(encoding="utf-8")), nombre.lower()
    cubos, enciende = datos["elements"], despertar[nombre]["inicio_por_cubo"]
    brillo = Image.open(arte / f"{nombre}_emissive.png").convert("RGBA")
    sobran = set(enciende) - {c["name"] for c in cubos}
    assert not sobran and not any(c.get("rotation") and any(c["rotation"]) for c in cubos), (nombre, sobran)
    lineas = ["# x0 y0 z0 x1 y1 z1 cara u0 v0 u1 v1 enciende · la escribe herramientas/tronos.py",
        "llama " + " ".join(map(corto, despertar[nombre]["llama"])) + " " + despertar[nombre]["color_llama"]]
    for c in cubos:
        for n, (cara, (eje, lado)) in enumerate(CARAS.items()):
            if cara not in c["faces"] or tapada(cubos, c, eje, lado): continue
            uv = [v / datos["resolution"]["width"] for v in c["faces"][cara]["uv"]]
            # Las baldosas se comparten con zonas sin luz: se enciende el cubo de la lista, y solo donde la máscara tiene algo.
            x0, y0, x1, y1 = c["faces"][cara]["uv"]
            luce = brillo.crop((int(min(x0, x1)), int(min(y0, y1)), -int(-max(x0, x1) // 1), -int(-max(y0, y1) // 1))).getchannel("A").getextrema()[1] > 0
            lineas.append(" ".join([*map(corto, c["from"] + c["to"]), str(n), *map(corto, uv), str(enciende[c["name"]] if luce and c["name"] in enciende else -1)]))
    (recursos / f"tronos/{cual}.txt").write_text("\n".join(lineas) + "\n", encoding="utf-8")
    for desde, hasta in (("", f"block/trono_{cual}"), ("_emissive", f"entity/trono_{cual}_brillo")):
        shutil.copyfile(arte / f"{nombre}{desde}.png", recursos / f"textures/{hasta}.png")
        texto = registro.read_text(encoding="utf-8")
        if f'"{hasta}"' not in texto:
            registro.write_text(texto.replace('"texturas": {\n', f'"texturas": {{\n    "{hasta}": {{"tamano": [64, 64], "tipo": "definitiva"}},\n', 1), encoding="utf-8")
    print(cual, len(cubos), "cubos,", len(lineas) - 2, "caras a la vista,", sum(not l.endswith(" -1") for l in lineas[2:]), "se encienden")
