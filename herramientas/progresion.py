"""Recorre la progresión de supervivencia desde un mundo nuevo: qué se puede conseguir con lo que ya se tiene, etapa por etapa.
Lo de Minecraft se da por conseguido. Lee las recetas y el botín de verdad; lo que decide el código está escrito en ETAPAS, con el archivo
que lo hace. Falla si algo destinado a supervivencia queda sin camino.  Uso: python3 herramientas/progresion.py"""
import json, re, sys
from pathlib import Path

raiz = Path(__file__).resolve().parents[1]
D = raiz / "src/main/resources/data/moonlight_cielo"
J = raiz / "src/main/java/moonlight/cielo"
ID = "moonlight_cielo:"

# nombre, lo que hay que tener antes, lo que hay para romper, el botín que da, lo que entrega el código, y dónde se comprueba en el código
ETAPAS = [
    ("Mundo nuevo", [], ["flor_lunar"], ["zorro_lunar", "sombra"], ["libro_moonlight"], [("libro/Libro.java", "dar(jugador)")]),
    ("Noche del Cometa", [], ["mineral_cometa", "roca_cometa", "cristal_cometa"], ["medusa_estelar"], [], [("Crater.java", "MINERAL_COMETA")]),
    ("Mar de la Luna", ["marco_lunar", "fragmento_cometa"], ["piedra_lunar", "polvo_lunar", "mineral_selenita", "arbusto_estelar", "ladrillo_lunar", "bloque_lunar"], ["chests/ruina"], [], [("mar/Mar.java", "cometas.size() < 3")]),
    ("Eclipse", ["bloque_lunar"], [], [], ["corazon_eclipse"], [("mar/Eclipse.java", "Mar.CORAZON.get()")]),
    ("Castillos", [], None, ["chests/castillo", "chests/castillo_rey", "moon_knight"], [], [("castillo/CastilloPieza.java", "Castillos.")]),
    ("Moon King", [], [], ["moon_king"], ["alma_rey"], [("castillo/MoonKing.java", "Castillos.ALMA.get()")]),
    ("Ruinas de mármol", ["corona_dormida", "alma_rey"], ["marmol_celestial", "marmol_pulido", "marmol_cincelado", "ladrillos_celestiales", "columna_celestial", "oro_divino", "luminaria_celestial",
        "marmol_pulido_losa", "marmol_pulido_escalera"], [], ["corona_eclipse_eterno"], [("celestial/Acceso.java", "Celestial.CORONA.get().getDefaultInstance()")]),
    ("Aelyra", ["corona_eclipse_eterno"], [], [], ["alma_aelyra", "lingote_divino", "corona_equilibrio", "trofeo_aelyra"],
        [("celestial/Acceso.java", t) for t in ("Reliquias.ALMA.get()", "Reliquias.ORO.get()", "Reliquias.CORONA.get()", "Reliquias.TROFEO_OBJETO.get()")]),
]
CASTILLO = ["marmol_selenita", "lunar_cincelado", "obsidiana_real", "hierro_lunar", "cristal_celestial", "baldosa_ceremonial", "nocturno_envejecido", "candelabro_lunar", "marmol_selenita_escalera",
    "nocturno_envejecido_escalera", "ladrillo_nocturno"]
# Ni se fabrican ni se encuentran, a propósito: son de una estructura que no se rompe, del modo creativo, o adornan solo el santuario
APARTE = {"altar_celestial", "altar_eclipse", "atril_lunar", "farol_estelar", "portal_lunar", "pedestal_lunar", "trono_lunar", "mandoble_rey", "mapa_castillo", "mapa_ruinas", "cara_obelisco", "glifo_lunar",
    "incrustacion_astral", "piedra_firmamento", "roca_celestial_antigua"}

def nombres(archivo): return set(re.findall(r'"name": "' + ID + r'(\w+)"', archivo.read_text(encoding="utf-8")))
recetas = [json.loads(f.read_text(encoding="utf-8")) for f in sorted((D / "recipe").glob("*.json"))]
def pide(r):
    partes = r["key"].values() if "key" in r else r.get("ingredients") or [r[k] for k in ("template", "base", "addition", "ingredient") if k in r]
    return {p["item"][len(ID):] for p in partes if p.get("item", "").startswith(ID)}
lengua = json.loads((raiz / "src/main/resources/assets/moonlight_cielo/lang/es_es.json").read_text(encoding="utf-8"))
todos = {k.split(".")[2] for k in lengua if re.fullmatch(r"(item|block)\.moonlight_cielo\.\w+", k) and not k.split(".")[2].startswith("huevo_")}

tiene, fallas = set(), []
def fabrica():
    nuevos = set()
    while True:
        van = {r["result"]["id"][len(ID):] for r in recetas if pide(r) <= tiene} - tiene
        if not van: return nuevos
        tiene.update(van); nuevos |= van

for nombre, antes, bloques, botines, entrega, codigo in ETAPAS:
    faltan = [a for a in antes if a not in tiene]
    if faltan: fallas.append(f"{nombre}: no se puede llegar sin {faltan}")
    for archivo, texto in codigo:
        if texto not in (J / archivo).read_text(encoding="utf-8"): fallas.append(f"{nombre}: {archivo} ya no dice «{texto}»")
    habia = set(tiene)
    for b in CASTILLO if bloques is None else bloques: tiene |= nombres(D / f"loot_table/blocks/{b}.json") if (D / f"loot_table/blocks/{b}.json").exists() else set()
    for b in botines: tiene |= nombres(D / f"loot_table/{b if '/' in b else 'entities/' + b}.json")
    tiene |= set(entrega)
    encontrados, hechos = tiene - habia, fabrica()
    print(f"{nombre}\n   se consigue: {', '.join(sorted(encontrados)) or 'nada nuevo'}\n   se puede hacer: {', '.join(sorted(hechos)) or 'nada nuevo'}")
sobran = sorted(todos - tiene - APARTE)
if sobran: fallas.append(f"sin camino en supervivencia: {sobran}")
for a in sorted(APARTE & tiene): fallas.append(f"{a} se consigue, y está anotado como que no")
for r in recetas:
    if r["result"]["id"][len(ID):] in ("lingote_divino", "alma_aelyra", "alma_rey", "corazon_eclipse"): fallas.append(f"una receta entrega {r['result']['id']}")
print("\n".join(["", *fallas]) if fallas else f"\nCon {len(tiene)} objetos del mod, todo lo de supervivencia tiene camino.")
sys.exit(bool(fallas))
