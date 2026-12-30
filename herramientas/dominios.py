"""Pasa el mapa de P5 (arte/dominios/ubicaciones.json) a la tabla que lee el juego: una línea por cara."""
import json
from pathlib import Path
raiz = Path(__file__).parent.parent
entradas = json.loads((raiz / "arte/dominios/ubicaciones.json").read_text(encoding="utf-8"))["entradas"]
lineas = ["# zona x y z cara etiqueta bloque estado modelo · la escribe herramientas/dominios.py"]
for e in entradas:
    estado = ",".join(f"{k}={str(v).lower()}" for k, v in sorted(e["estado"].items())) or "-"
    lineas.append(" ".join(map(str, [e["zona"], *e["xyz"], e["cara"], e["etiqueta"], e["bloque"], estado, e["modelo"].rsplit("/", 1)[1]])))
(raiz / "src/main/resources/assets/moonlight_cielo/dominios.txt").write_text("\n".join(lineas) + "\n", encoding="utf-8")
print(len(entradas), "caras")
