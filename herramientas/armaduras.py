"""Pasa los modelos de Blockbench de `arte/armaduras` al mod: python3 herramientas/armaduras.py
De cada uno saca la textura (models/armor/<nombre>_layer_1.png) y las piezas (armadura/<nombre>.json).
Las partes se llaman head, body, right_arm y left_arm, y cada una gira en su origen, igual que en Minecraft."""
import base64, json
from pathlib import Path

RAIZ = Path(__file__).parent.parent
A = RAIZ / "src/main/resources/assets/moonlight_cielo"
CARAS = ("north", "south", "east", "west", "up", "down")
PARTES = {"head": [0, 24, 0], "body": [0, 24, 0], "right_arm": [-5, 22, 0], "left_arm": [5, 22, 0]}

for archivo in sorted((RAIZ / "arte/armaduras").glob("*.bbmodel")):
    dato = json.loads(archivo.read_text(encoding="utf-8"))
    ancho, alto = dato["resolution"]["width"], dato["resolution"]["height"]
    cubos = {e["uuid"]: e for e in dato["elements"]}
    partes = {}
    for grupo in dato["outliner"]:
        nombre, eje = grupo["name"], grupo["origin"]
        assert nombre in PARTES and eje == PARTES[nombre], f"{archivo.name}: la parte {nombre} no calza con el cuerpo"
        lista = partes[nombre] = []
        for hijo in grupo["children"]:
            c = cubos[hijo]
            assert not any(c.get("rotation") or [0]) and not c.get("inflate"), f"{archivo.name}: {c['name']} está girado o inflado"
            (x0, y0, z0), (x1, y1, z1) = c["from"], c["to"]
            # En Blockbench y sube; en el cuerpo de Minecraft, y baja.
            caja = [x0 - eje[0], eje[1] - y1, z0 - eje[2], x1 - eje[0], eje[1] - y0, z1 - eje[2]]
            uv = [c["faces"][cara]["uv"] for cara in CARAS]
            lista.append([round(v, 3) for v in caja] + [round(v / (ancho if n % 2 == 0 else alto), 5) for cara in uv for n, v in enumerate(cara)])
    destino = A / f"armadura/{archivo.stem}.json"
    destino.parent.mkdir(parents=True, exist_ok=True)
    destino.write_text(json.dumps(partes, separators=(",", ":")) + "\n", encoding="utf-8")
    (A / f"textures/models/armor/{archivo.stem}_layer_1.png").write_bytes(base64.b64decode(dato["textures"][0]["source"].split(",", 1)[1]))
    print(archivo.stem, {k: len(v) for k, v in partes.items()})
