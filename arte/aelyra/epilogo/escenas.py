"""Pasa las escenas de la visita, de ChatGPT (`Escenas.json`), a lo que lee el juego. Sin la cámara ni los títulos del visor."""
import json
from pathlib import Path
aqui = Path(__file__).resolve().parent
sale = aqui.parents[2] / "src/main/resources/assets/moonlight_cielo/celestial/escenas"
NOMBRES = {"La orilla compartida": "orilla", "La novena noche": "novena_noche", "El farol apagado": "farol_aelyra", "El saludo de Vaelkor": "farol_vaelkor", "Las cuentas del rey": "cuentas"}
def corto(v): return [corto(x) for x in v] if isinstance(v, list) else round(v, 5) if isinstance(v, float) else v
sale.mkdir(parents=True, exist_ok=True)
for e in json.loads((aqui / "Escenas.json").read_text(encoding="utf-8")):
    if e["title"] not in NOMBRES: continue
    # El estanque va aparte: está siempre que se lo haya descubierto.
    actores = [{k: corto(a[k]) for k in ("id", "n", "start", "L", "org", "s", "yaw", "keys")} for a in e["actors"] if not a["id"].startswith("estanque")]
    (sale / (NOMBRES[e["title"]] + ".json")).write_text(json.dumps({"L": e["L"], "actors": actores}, separators=(",", ":")) + "\n", encoding="utf-8")
