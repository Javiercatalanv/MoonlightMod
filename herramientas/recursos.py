"""Escribe modelos, recetas, botín, etiquetas, logros e idiomas. Al agregar un bloque u objeto se cambia
aquí y se corre de nuevo: python3 herramientas/recursos.py"""
import json, re, sys
from pathlib import Path

R = Path(__file__).parent.parent / "src/main/resources"
ID = "moonlight_cielo"
A, D = R / "assets" / ID, R / "data" / ID
# Los modelos que entregó arte (Arte 19). Este programa no los escribe: antes los hacía él, y los volvería a dejar como estaban.
DE_ARTE = {f"models/block/{n}.json" for n in ("altar_celestial", "altar_celestial_abierto", "altar_eclipse", "cristal_eclipse", "pedestal_lunar", "pedestal_lunar_lleno", "trono_lunar", "telescopio")}
def pon(donde, dato):
    if donde.is_relative_to(A) and donde.relative_to(A).as_posix() in DE_ARTE:
        assert donde.exists(), f"falta el modelo de arte {donde.name}"
        return
    donde.parent.mkdir(parents=True, exist_ok=True)
    donde.write_text(json.dumps(dato, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
def m(n): return f"{ID}:{n}"
def mc(n): return f"minecraft:{n}"

# Bloques y objetos
for b in ("roca_cometa", "mineral_cometa", "bloque_lunar"):
    pon(A / f"blockstates/{b}.json", {"variants": {"": {"model": m(f"block/{b}")}}})
    pon(A / f"models/block/{b}.json", {"parent": mc("block/cube_all"), "textures": {"all": m(f"block/{b}")}})
    pon(A / f"models/item/{b}.json", {"parent": m(f"block/{b}")})
def cruz(n): pon(A / f"models/block/{n}.json", {"parent": mc("block/cross"), "render_type": mc("cutout"), "textures": {"cross": m(f"block/{n}")}})
for e in range(3): cruz(f"cristal_cometa_{e}")
cruz("flor_lunar")
pon(A / "blockstates/cristal_cometa.json", {"variants": {f"edad={e}": {"model": m(f"block/cristal_cometa_{e}")} for e in range(3)}})
pon(A / "blockstates/flor_lunar.json", {"variants": {"": {"model": m("block/flor_lunar")}}})
for n, t in (("cristal_cometa", "cristal_cometa_2"), ("flor_lunar", "flor_lunar")):
    pon(A / f"models/item/{n}.json", {"parent": mc("item/generated"), "textures": {"layer0": m(f"block/{t}")}})
def caja(desde, hasta, textura, giro=None):
    c = {"from": desde, "to": hasta, "faces": {l: {"texture": textura, "uv": [0, 0, 16, 16] if textura == "#tubo" or hasta[0] - desde[0] > 4 else [1, 1, 5, 9]}
        for l in ("north", "south", "east", "west", "up", "down")}}
    if giro: c["rotation"] = giro
    return c
sube = {"origin": [8, 11, 8], "axis": "x", "angle": 22.5}
pon(A / "models/block/telescopio.json", {"parent": mc("block/block"),
    "textures": {"tubo": m("block/telescopio_tubo"), "base": m("block/telescopio_base"), "particle": m("block/telescopio_base")},
    "elements": [caja([3, 0, 3], [13, 2, 13], "#base"), caja([7, 2, 7], [9, 10, 9], "#base"), caja([6, 9, 6], [10, 11, 10], "#base"),
        caja([6, 10, 1], [10, 14, 13], "#tubo", sube), caja([5, 9, -1], [11, 15, 2], "#tubo", sube), caja([7, 11, 13], [9, 13, 16], "#base", sube)]})
pon(A / "blockstates/telescopio.json", {"variants": {f"facing={l}": {"model": m("block/telescopio"), **({"y": y} if y else {})}
    for l, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
pon(A / "models/item/telescopio.json", {"parent": m("block/telescopio")})
PLANOS = ["fragmento_cometa", "esquirla_cristal", "lingote_lunar", "hilo_rojo", "casco_lunar", "pechera_lunar", "pantalones_lunares", "botas_lunares"]
MANO = ["espada_lunar", "pico_lunar", "hacha_lunar", "pala_lunar", "azada_lunar"]
for n in PLANOS + MANO:
    pon(A / f"models/item/{n}.json", {"parent": mc("item/handheld" if n in MANO else "item/generated"), "textures": {"layer0": m(f"item/{n}")}})

# Mar de la Luna
for b in ("piedra_lunar", "polvo_lunar", "ladrillo_lunar"):
    pon(A / f"blockstates/{b}.json", {"variants": {"": {"model": m(f"block/{b}")}}})
    pon(A / f"models/block/{b}.json", {"parent": mc("block/cube_all"), "textures": {"all": m(f"block/{b}")}})
for b in ("marco_lunar", "altar_eclipse"):
    pon(A / f"blockstates/{b}.json", {"variants": {"": {"model": m(f"block/{b}")}}})
    pon(A / f"models/block/{b}.json", {"parent": mc("block/cube_column"), "textures": {"side": m(f"block/{b}"), "end": m(f"block/{b}_arriba")}})
for n in ("", "_apagado"): pon(A / f"models/block/farol_estelar{n}.json", {"parent": mc("block/cube_all"), "textures": {"all": m(f"block/farol_estelar{n}")}})
pon(A / "blockstates/farol_estelar.json", {"variants": {"lit=true": {"model": m("block/farol_estelar")}, "lit=false": {"model": m("block/farol_estelar_apagado")}}})
pon(A / "blockstates/portal_lunar.json", {"variants": {"": {"model": m("block/portal_lunar")}}})
pon(A / "models/block/portal_lunar.json", {"textures": {"particle": m("block/portal_lunar"), "t": m("block/portal_lunar")},
    "elements": [{"from": [0, 6, 0], "to": [16, 12, 16], "shade": False, "faces": {"up": {"texture": "#t"}, "down": {"texture": "#t"}}}]})
for b in ("piedra_lunar", "polvo_lunar", "ladrillo_lunar", "marco_lunar", "altar_eclipse", "farol_estelar"): pon(A / f"models/item/{b}.json", {"parent": m(f"block/{b}")})
for n, padre in (("corazon_eclipse", "item/generated"), ("espada_eclipse", "item/handheld")):
    pon(A / f"models/item/{n}.json", {"parent": mc(padre), "textures": {"layer0": m(f"item/{n}")}})

pon(A / "blockstates/mineral_selenita.json", {"variants": {"": {"model": m("block/mineral_selenita")}}})
pon(A / "models/block/mineral_selenita.json", {"parent": mc("block/cube_all"), "textures": {"all": m("block/mineral_selenita")}})
pon(A / "models/item/mineral_selenita.json", {"parent": m("block/mineral_selenita")})
for e in range(3): cruz(f"arbusto_estelar_{e}")
pon(A / "blockstates/arbusto_estelar.json", {"variants": {f"edad={e}": {"model": m(f"block/arbusto_estelar_{e}")} for e in range(3)}})
pon(A / "models/item/arbusto_estelar.json", {"parent": mc("item/generated"), "textures": {"layer0": m("block/arbusto_estelar_2")}})
SELENITA = ["casco_selenita", "pechera_selenita", "pantalones_selenita", "botas_selenita"]
for n in ["selenita", "fruta_estelar"] + SELENITA: pon(A / f"models/item/{n}.json", {"parent": mc("item/generated"), "textures": {"layer0": m(f"item/{n}")}})
def bulto(desde, hasta, lado, arriba): return {"from": desde, "to": hasta, "faces": {c: {"texture": arriba if c in ("up", "down") else lado} for c in ("north", "south", "east", "west", "up", "down")}}
pon(A / "models/block/vigia_estelar.json", {"parent": mc("block/block"), "textures": {"lado": m("block/vigia_estelar"), "arriba": m("block/vigia_estelar_arriba"),
    "particle": m("block/vigia_estelar")}, "elements": [bulto([1, 0, 1], [15, 5, 15], "#lado", "#lado"), bulto([5, 5, 5], [11, 16, 11], "#lado", "#arriba"),
    bulto([4, 9, 4], [12, 12, 12], "#lado", "#lado")]})
pon(A / "blockstates/vigia_estelar.json", {"variants": {"": {"model": m("block/vigia_estelar")}}})
pon(A / "models/item/vigia_estelar.json", {"parent": m("block/vigia_estelar")})

PALACIO = {'marmol_selenita': ('Mármol de selenita', 'Selenite Marble'), 'lunar_cincelado': ('Ladrillo lunar cincelado', 'Chiseled Moon Brick'), 'obsidiana_real': ('Obsidiana real', 'Royal Obsidian'), 'hierro_lunar': ('Hierro lunar', 'Moon Iron'), 'cristal_celestial': ('Cristal celestial', 'Celestial Glass'), 'baldosa_ceremonial': ('Baldosa ceremonial', 'Ceremonial Tile'), 'candelabro_lunar': ('Candelabro lunar', 'Lunar Candelabrum'), 'nocturno_envejecido': ('Ladrillos nocturnos envejecidos', 'Weathered Nocturne Bricks')}
GRADAS = ("nocturno_envejecido", "marmol_selenita")
pon(A / "blockstates/ladrillo_nocturno.json", {"variants": {"": [
    {"model": m("block/" + nombre), "weight": peso} for nombre, peso in
    (("ladrillo_nocturno",75), ("nocturno_envejecido",20), ("nocturno_agrietado",5))]}})
for n in [*PALACIO, "nocturno_agrietado"]:
    modelo = {"parent": mc("block/cube_all"), "textures": {"all": m("block/"+n)}}
    if n == "cristal_celestial": modelo["render_type"] = mc("translucent")
    if n == "candelabro_lunar":
        modelo = {"parent":mc("block/block"), "textures":{"particle":m("block/hierro_lunar"),"metal":m("block/hierro_lunar"),"fuego":m("block/"+n)},
            "elements":[caja([4,0,4],[12,2,12],"#metal"), caja([7,2,7],[9,12,9],"#metal"), caja([2,6,7],[14,8,9],"#metal")]}
        for x,h in [(3,10),(8,13),(13,10)]:
            modelo["elements"].extend([caja([x-1,8,7],[x+1,h,9],"#metal"),caja([x-1,h,7],[x+1,h+3,9],"#fuego")])
    pon(A / f"models/block/{n}.json",modelo)
    if n in PALACIO:
        pon(A / f"blockstates/{n}.json", {"variants":{"":{"model":m("block/"+n)}}})
        pon(A / f"models/item/{n}.json",{"parent":m("block/"+n)})
pon(A / "models/block/ladrillo_nocturno.json", {"parent": mc("block/cube_all"), "textures": {"all": m("block/ladrillo_nocturno")}})
pon(A / "models/item/ladrillo_nocturno.json", {"parent": m("block/ladrillo_nocturno")})
VITRALES = {"azul": ("blue", "Vitral azul", "Blue Stained Moonglass"), "celeste": ("light_blue", "Vitral celeste", "Light Blue Stained Moonglass"),
    "morado": ("purple", "Vitral morado", "Purple Stained Moonglass"), "rosado": ("magenta", "Vitral rosado", "Pink Stained Moonglass"), "claro": ("white", "Vitral claro", "Pale Stained Moonglass")}
for n in VITRALES:
    pon(A / f"blockstates/vitral_{n}.json", {"variants": {"": {"model": m(f"block/vitral_{n}")}}})
    pon(A / f"models/block/vitral_{n}.json", {"parent": mc("block/cube_all"), "render_type": mc("translucent"), "textures": {"all": m(f"block/vitral_{n}")}})
    pon(A / f"models/item/vitral_{n}.json", {"parent": m(f"block/vitral_{n}")})
    panel, t = f"panel_vitral_{n}", {"pane": m(f"block/vitral_{n}"), "edge": m(f"block/vitral_{n}_canto")}
    for parte in ("post", "side", "side_alt", "noside", "noside_alt"):
        pon(A / f"models/block/{panel}_{parte}.json", {"parent": mc(f"block/template_glass_pane_{parte}"), "render_type": mc("translucent"), "textures": t})
    def pieza(parte, giro=0): return {"model": m(f"block/{panel}_{parte}"), **({"y": giro} if giro else {})}
    pon(A / f"blockstates/{panel}.json", {"multipart": [{"apply": pieza("post")}] + [{"apply": pieza(*que), "when": {lado: va}} for lado, va, que in (
        ("north", "true", ("side",)), ("east", "true", ("side", 90)), ("south", "true", ("side_alt",)), ("west", "true", ("side_alt", 90)),
        ("north", "false", ("noside",)), ("east", "false", ("noside_alt",)), ("south", "false", ("noside_alt", 90)), ("west", "false", ("noside", 270)))]})
    pon(A / f"models/item/{panel}.json", {"parent": mc("item/generated"), "render_type": mc("translucent"), "textures": {"layer0": m(f"block/vitral_{n}")}})
# Escaleras, losas y muros de los dos ladrillos
LADRILLOS = ("ladrillo_lunar", "ladrillo_nocturno")
MARMOL = ("marmol_pulido",)
for b in LADRILLOS + GRADAS + MARMOL:
    t = {k: m(f"block/{b}") for k in ("bottom", "top", "side")}
    for sufijo, padre in (("", "stairs"), ("_adentro", "inner_stairs"), ("_afuera", "outer_stairs")):
        pon(A / f"models/block/{b}_escalera{sufijo}.json", {"parent": mc(f"block/{padre}"), "textures": t})
    casos = {}
    for lado, giro in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for mitad in ("bottom", "top"):
            for forma_ in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                y = giro
                if forma_ != "straight": y += (-90 if "left" in forma_ else 0) + (90 if mitad == "top" else 0)
                modelo = f"block/{b}_escalera" + {"s": "", "i": "_adentro", "o": "_afuera"}[forma_[0]]
                x, y = 180 if mitad == "top" else 0, y % 360
                casos[f"facing={lado},half={mitad},shape={forma_}"] = {"model": m(modelo), **({"x": x} if x else {}), **({"y": y} if y else {}), **({"uvlock": True} if x or y else {})}
    pon(A / f"blockstates/{b}_escalera.json", {"variants": casos})
    if b in GRADAS:
        pon(A / f"models/item/{b}_escalera.json", {"parent": m(f"block/{b}_escalera")})
        continue
    pon(A / f"models/block/{b}_losa.json", {"parent": mc("block/slab"), "textures": t})
    pon(A / f"models/block/{b}_losa_arriba.json", {"parent": mc("block/slab_top"), "textures": t})
    pon(A / f"blockstates/{b}_losa.json", {"variants": {"type=bottom": {"model": m(f"block/{b}_losa")}, "type=top": {"model": m(f"block/{b}_losa_arriba")},
        "type=double": {"model": m(f"block/{b}")}}})
    if b in MARMOL:
        for f in ("escalera", "losa"):
            pon(A / f"models/item/{b}_{f}.json", {"parent": m(f"block/{b}_{f}")})
        continue
    for parte, padre in (("poste", "template_wall_post"), ("lado", "template_wall_side"), ("alto", "template_wall_side_tall"), ("mano", "wall_inventory")):
        pon(A / f"models/block/{b}_muro_{parte}.json", {"parent": mc(f"block/{padre}"), "textures": {"wall": m(f"block/{b}")}})
    pon(A / f"blockstates/{b}_muro.json", {"multipart": [{"apply": {"model": m(f"block/{b}_muro_poste")}, "when": {"up": "true"}}] + [
        {"apply": {"model": m(f"block/{b}_muro_{parte}"), **({"y": giro} if giro else {}), "uvlock": True}, "when": {lado: valor}}
        for parte, valor in (("lado", "low"), ("alto", "tall")) for lado, giro in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]})
    for f, modelo in (("escalera", "escalera"), ("losa", "losa"), ("muro", "muro_mano")): pon(A / f"models/item/{b}_{f}.json", {"parent": m(f"block/{b}_{modelo}")})
for n in ("", "_lleno"):
    pon(A / f"models/block/pedestal_lunar{n}.json", {"parent": mc("block/block"), "textures": {"lado": m("block/pedestal_lunar_lado"), "arriba": m(f"block/pedestal_lunar{n}"),
        "particle": m("block/pedestal_lunar_lado")}, "elements": [bulto([2, 0, 2], [14, 3, 14], "#lado", "#lado"), bulto([4, 3, 4], [12, 11, 12], "#lado", "#lado"),
        bulto([2, 11, 2], [14, 14, 14], "#lado", "#arriba")]})
pon(A / "blockstates/pedestal_lunar.json", {"variants": {f"lleno={l}": {"model": m("block/pedestal_lunar" + ("_lleno" if l == "true" else ""))} for l in ("true", "false")}})
pon(A / "models/item/pedestal_lunar.json", {"parent": m("block/pedestal_lunar")})
pon(A / "models/block/trono_lunar.json", {"parent": mc("block/block"), "textures": {"t": m("block/trono_lunar"), "b": m("block/pedestal_lunar_lado"), "particle": m("block/trono_lunar")},
    "elements": [bulto([1, 0, 1], [15, 8, 15], "#b", "#b"), bulto([1, 8, 12], [15, 16, 15], "#t", "#b")]})
pon(A / "blockstates/trono_lunar.json", {"variants": {f"facing={l}": {"model": m("block/trono_lunar"), **({"y": y} if y else {})}
    for l, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
pon(A / "models/item/trono_lunar.json", {"parent": m("block/trono_lunar")})
pon(A / "models/block/cristal_eclipse.json", {"parent": mc("block/block"), "textures": {"t": m("block/cristal_eclipse"), "b": m("block/altar_eclipse"), "particle": m("block/cristal_eclipse")},
    "elements": [bulto([3, 0, 3], [13, 3, 13], "#b", "#b"), {**bulto([5, 4, 5], [11, 16, 11], "#t", "#t"), "rotation": {"origin": [8, 10, 8], "axis": "y", "angle": 45}}]})
pon(A / "blockstates/cristal_eclipse.json", {"variants": {"": {"model": m("block/cristal_eclipse")}}})
pon(A / "models/item/cristal_eclipse.json", {"parent": m("block/cristal_eclipse")})
REY = ["casco_rey", "pechera_rey", "pantalones_rey", "botas_rey"]
ETERNA = ["casco_luz_eterna", "pechera_luz_eterna", "pantalones_luz_eterna", "botas_luz_eterna"]
for n in ["insignia_lunar", "alma_rey", "lingote_divino"] + REY: pon(A / f"models/item/{n}.json", {"parent": mc("item/generated"), "textures": {"layer0": m(f"item/{n}")}})
pon(A / "models/item/mandoble_rey.json", {"parent": mc("item/handheld"), "textures": {"layer0": m("item/mandoble_rey")}, "display": {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 8, 1.5], "scale": [1.7, 1.7, .9]}}})
pon(A / "models/item/huevo_moon_knight.json", {"parent": mc("item/template_spawn_egg")})

# El libro, sus hojas y el atril
# El libro es un dibujo plano en el inventario, en el suelo y en un marco, y el grimorio en volumen en las manos. Medidas de Arte 17-20
plano = {"parent": mc("item/generated"), "textures": {"layer0": m("item/libro_moonlight")}}
def mano(giro, corre, porte): return {"rotation": giro, "translation": corre, "scale": [porte] * 3}
pon(A / "models/item/libro_moonlight.json", {"parent": "neoforge:item/default", "loader": "neoforge:separate_transforms", "gui_light": "front", "base": {"parent": mc("builtin/entity"), "gui_light": "front",
    "textures": {"particle": m("item/libro_moonlight")}, "display": {
        # Minecraft ya da vuelta las de la mano izquierda: con otras, ahí se veía el canto y no la tapa.
        "firstperson_righthand": mano([12, 149, -12], [1.4, 1, -2], .53), "thirdperson_righthand": mano([12, 178, 0], [0, 3, 0], .49)}},
    "perspectives": {n: plano for n in ("gui", "ground", "fixed", "head")}})
# Las láminas del grimorio son más grandes que donde se ven: sin esto se achican a saltos
for p in sorted((A / "textures/gui/grimorio").glob("*.png")):
    if p.stem != "receta": pon(p.with_name(p.name + ".mcmeta"), {"texture": {"blur": True}})
for n in ("hoja_lunar",): pon(A / f"models/item/{n}.json", {"parent": mc("item/generated"), "textures": {"layer0": m(f"item/{n}")}})
tabla_atril = bulto([0, 11, 1], [16, 13, 15], "#b", "#p"); tabla_atril["rotation"] = {"origin": [8, 12, 8], "axis": "x", "angle": -22.5}
tabla_atril["faces"]["up"]["rotation"] = 180; tabla_atril["faces"]["down"]["texture"] = "#b"
pon(A / "models/block/atril_lunar.json", {"parent": mc("block/block"), "textures": {"b": m("block/pedestal_lunar_lado"), "p": m("block/atril_lunar_paginas"), "particle": m("block/pedestal_lunar_lado")},
    "elements": [bulto([2, 0, 2], [14, 2, 14], "#b", "#b"), bulto([5, 2, 5], [11, 11, 11], "#b", "#b"), tabla_atril]})
pon(A / "blockstates/atril_lunar.json", {"variants": {f"facing={l}": {"model": m("block/atril_lunar"), **({"y": y} if y else {})}
    for l, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
pon(A / "models/item/atril_lunar.json", {"parent": m("block/atril_lunar")})

# Los castillos: separados por unos 400 bloques
pon(D / "worldgen/structure/castillo.json", {"type": m("castillo"), "biomes": m("mar_lunar"), "step": "surface_structures", "spawn_overrides": {}})
pon(D / "worldgen/structure_set/castillos.json", {"structures": [{"structure": m("castillo"), "weight": 1}],
    "placement": {"type": mc("random_spread"), "spacing": 26, "separation": 12, "salt": 20261108}})
# Las ruinas del Altar Celestial, nunca pegadas a un castillo
pon(D / "worldgen/structure/ruinas_celestiales.json", {"type": m("ruinas_celestiales"), "biomes": m("mar_lunar"), "step": "surface_structures", "spawn_overrides": {}})
pon(D / "worldgen/structure_set/ruinas_celestiales.json", {"structures": [{"structure": m("ruinas_celestiales"), "weight": 1}],
    "placement": {"type": mc("random_spread"), "spacing": 24, "separation": 10, "salt": 20270103, "exclusion_zone": {"other_set": m("castillos"), "chunk_count": 5}}})
# Los vestigios: la cuadrícula y las distancias están también en `logica/mar/Reparto`. Van al final, para que ni los minerales ni las flores les caigan encima
pon(D / "worldgen/structure/vestigio.json", {"type": m("vestigio"), "biomes": m("mar_lunar"), "step": "top_layer_modification", "spawn_overrides": {}})
pon(D / "worldgen/structure_set/vestigios.json", {"structures": [{"structure": m("vestigio"), "weight": 1}],
    "placement": {"type": m("vestigios"), "spacing": 7, "separation": 3, "salt": 20270225, "lejos_de": [
        {"other_set": m("castillos"), "chunk_count": 5}, {"other_set": m("ruinas_celestiales"), "chunk_count": 3}]}})
pon(D / "tags/worldgen/structure/en_mapas.json", {"values": [m("castillo")]})
pon(D / "tags/worldgen/structure/ruinas_en_mapa.json", {"values": [m("ruinas_celestiales")]})

# La dimensión: islas flotantes, partiendo de las cuentas de Minecraft para las suyas
def suma(a, b): return {"type": mc("add"), "argument1": a, "argument2": b}
def por(a, b): return {"type": mc("mul"), "argument1": a, "argument2": b}
def rampa(y0, y1, v0, v1): return {"type": mc("y_clamped_gradient"), "from_y": y0, "to_y": y1, "from_value": v0, "to_value": v1}
VACIO = .16  # más alto, islas más chicas y separadas
islas = suma(-.234375, por(rampa(4, 32, 0, 1), suma(.234375, suma(-23.4375, por(rampa(96, 352, 1, 0),
    suma(23.4375, suma(-VACIO, "minecraft:end/base_3d_noise")))))))
ceros = {k: 0.0 for k in ("barrier", "continents", "depth", "erosion", "fluid_level_floodedness", "fluid_level_spread",
    "initial_density_without_jaggedness", "lava", "ridges", "temperature", "vegetation", "vein_gap", "vein_ridged", "vein_toggle")}
pon(D / "worldgen/noise_settings/mar_lunar.json", {"aquifers_enabled": False, "ore_veins_enabled": False, "disable_mob_generation": False,
    "legacy_random_source": True, "sea_level": -64, "default_block": {"Name": m("piedra_lunar")}, "default_fluid": {"Name": mc("air")},
    "noise": {"min_y": 0, "height": 256, "size_horizontal": 2, "size_vertical": 1}, "spawn_target": [],
    "noise_router": {**ceros, "final_density": {"type": mc("squeeze"), "argument": por(.64, {"type": mc("interpolated"),
        "argument": {"type": mc("blend_density"), "argument": islas}})}},
    "surface_rule": {"type": mc("condition"), "if_true": {"type": mc("stone_depth"), "offset": 1, "add_surface_depth": False,
        "secondary_depth_range": 0, "surface_type": "floor"}, "then_run": {"type": mc("block"), "result_state": {"Name": m("polvo_lunar")}}}})
pon(D / "dimension_type/mar_lunar.json", {"ambient_light": .22, "bed_works": False, "coordinate_scale": 1.0, "effects": m("mar_lunar"), "fixed_time": 18000,
    "has_ceiling": False, "has_raids": False, "has_skylight": True, "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "logical_height": 256,
    "min_y": 0, "monster_spawn_block_light_limit": 0, "monster_spawn_light_level": 7, "natural": False, "piglin_safe": False,
    "respawn_anchor_works": False, "ultrawarm": False})
pon(D / "dimension/mar_lunar.json", {"type": m("mar_lunar"), "generator": {"type": mc("noise"), "settings": m("mar_lunar"),
    "biome_source": {"type": mc("fixed"), "biome": m("mar_lunar")}}})
def grupo(n, peso, a, b): return {"type": m(n), "weight": peso, "minCount": a, "maxCount": b}
pon(D / "worldgen/biome/mar_lunar.json", {"has_precipitation": False, "temperature": .5, "downfall": 0.0, "carvers": {}, "spawn_costs": {},
    "effects": {"fog_color": 0x2A2058, "sky_color": 0x0B1026, "water_color": 0x4F7FD9, "water_fog_color": 0x1B2450,
        "particle": {"options": {"type": mc("end_rod")}, "probability": .0004}},
    "spawners": {"ambient": [grupo("medusa_estelar", 10, 1, 3)], "axolotls": [], "creature": [], "misc": [], "monster": [grupo("sombra", 10, 1, 2)],
        "underground_water_creature": [], "water_ambient": [], "water_creature": []},
    "features": [[], [], [m("mar_ruina")], [], [], [], [m("mar_mineral"), m("mar_selenita")], [], [], [m("mar_flores"), m("mar_cristales"), m("mar_arbustos")], [m("mar_huella")]]})
def rasgo(n, tipo, config, *lugar):
    pon(D / f"worldgen/configured_feature/{n}.json", {"type": tipo, "config": config})
    pon(D / f"worldgen/placed_feature/{n}.json", {"feature": m(n), "placement": list(lugar) + [{"type": mc("biome")}]})
en_suelo = [{"type": mc("in_square")}, {"type": mc("heightmap"), "heightmap": "WORLD_SURFACE_WG"}]
def cada(n): return {"type": mc("rarity_filter"), "chance": n}
def manchon(bloque, veces, props=None):
    estado = {"Name": m(bloque), **({"Properties": props} if props else {})}
    return {"tries": veces, "xz_spread": 6, "y_spread": 3, "feature": {"feature": {"type": mc("simple_block"), "config": {"to_place":
        {"type": mc("simple_state_provider"), "state": estado}}}, "placement": [{"type": mc("block_predicate_filter"), "predicate":
        {"type": mc("all_of"), "predicates": [{"type": mc("matching_blocks"), "blocks": mc("air")}, {"type": mc("would_survive"), "state": estado}]}}]}}
rasgo("mar_flores", mc("flower"), manchon("flor_lunar", 40), cada(2), *en_suelo)
rasgo("mar_cristales", mc("random_patch"), manchon("cristal_cometa", 26, {"edad": "2"}), cada(3), *en_suelo)
rasgo("mar_mineral", mc("ore"), {"size": 6, "discard_chance_on_air_exposure": 0.0, "targets": [{"target": {"predicate_type": mc("block_match"),
    "block": m("piedra_lunar")}, "state": {"Name": m("mineral_cometa")}}]}, {"type": mc("count"), "count": 5}, {"type": mc("in_square")},
    {"type": mc("height_range"), "height": {"type": mc("uniform"), "min_inclusive": {"absolute": 8}, "max_inclusive": {"absolute": 110}}})
rasgo("mar_arbustos", mc("random_patch"), manchon("arbusto_estelar", 20, {"edad": "2"}), cada(1), *en_suelo)
rasgo("mar_selenita", mc("ore"), {"size": 4, "discard_chance_on_air_exposure": 0.0, "targets": [{"target": {"predicate_type": mc("block_match"),
    "block": m("piedra_lunar")}, "state": {"Name": m("mineral_selenita")}}]}, {"type": mc("count"), "count": 14}, {"type": mc("in_square")},
    {"type": mc("height_range"), "height": {"type": mc("uniform"), "min_inclusive": {"absolute": 8}, "max_inclusive": {"absolute": 80}}})
# La oportunidad de antes, una en 26, la comparte con los vestigios: ver `logica/mar/Reparto`
rasgo("mar_ruina", m("ruina"), {}, {"type": m("ruina")}, en_suelo[1])
rasgo("mar_huella", m("huella"), {})

# Reliquias del santuario
from reliquias import generar as generar_reliquias
generar_reliquias(A,m,pon)
pon(A / "blockstates/altar_celestial.json", {"variants": {f"abierto={si}": {"model": m("block/altar_celestial" + ("_abierto" if si == "true" else ""))} for si in ("true", "false")}})
pon(A / "models/item/altar_celestial.json", {"parent": m("block/altar_celestial")})
# Su dimensión parte vacía: todo lo que hay lo pone `celestial.Santuario`
pon(D / "dimension_type/santuario_lunar.json", {"ambient_light": .3, "bed_works": False, "coordinate_scale": 1.0, "effects": m("santuario_lunar"), "fixed_time": 18000,
    "has_ceiling": False, "has_raids": False, "has_skylight": True, "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "logical_height": 256,
    "min_y": 0, "monster_spawn_block_light_limit": 0, "monster_spawn_light_level": 0, "natural": False, "piglin_safe": False,
    "respawn_anchor_works": False, "ultrawarm": False})
pon(D / "dimension/santuario_lunar.json", {"type": m("santuario_lunar"), "generator": {"type": mc("flat"), "settings": {
    "biome": m("santuario_lunar"), "features": False, "lakes": False, "layers": [], "structure_overrides": []}}})
pon(D / "worldgen/biome/santuario_lunar.json", {"has_precipitation": False, "temperature": .5, "downfall": 0.0, "carvers": {}, "spawn_costs": {},
    "effects": {"fog_color": 0x5A5C92, "sky_color": 0x0B1026, "water_color": 0x4F7FD9, "water_fog_color": 0x1B2450},
    "spawners": {k: [] for k in ("ambient", "axolotls", "creature", "misc", "monster", "underground_water_creature", "water_ambient", "water_creature")},
    "features": []})

# Botín
def bolsa(entrada, *condiciones):
    p = {"rolls": 1, "entries": [entrada]}
    if condiciones: p["conditions"] = list(condiciones)
    return p
def tabla(n, *bolsas): pon(D / f"loot_table/blocks/{n}.json", {"type": mc("block"), "pools": list(bolsas), "random_sequence": m(f"blocks/{n}")})
sobrevive = {"condition": mc("survives_explosion")}
def cosa(n, *funciones): return {"type": mc("item"), "name": m(n), **({"functions": list(funciones)} if funciones else {})}
def cuantos(a, b): return {"function": mc("set_count"), "count": {"type": mc("uniform"), "min": a, "max": b}}
fortuna = {"function": mc("apply_bonus"), "enchantment": mc("fortune"), "formula": mc("ore_drops")}
seda = {"condition": mc("match_tool"), "predicate": {"predicates": {mc("enchantments"): [{"enchantments": mc("silk_touch"), "levels": {"min": 1}}]}}}
for n in ("roca_cometa", "bloque_lunar", "flor_lunar", "telescopio", "piedra_lunar", "polvo_lunar", "ladrillo_lunar", "marco_lunar", "vigia_estelar", "ladrillo_nocturno", "cristal_eclipse"): tabla(n, bolsa(cosa(n), sobrevive))
PIEZAS_PALACIO = [*PALACIO, *(b+"_escalera" for b in GRADAS)]
for n in PIEZAS_PALACIO: tabla(n, bolsa(cosa(n), sobrevive))
tabla("mineral_cometa", bolsa({"type": mc("alternatives"), "children": [{**cosa("mineral_cometa"), "conditions": [seda]},
    cosa("fragmento_cometa", cuantos(1, 3), fortuna, {"function": mc("explosion_decay")})]}))
tabla("mineral_selenita", bolsa({"type": mc("alternatives"), "children": [{**cosa("mineral_selenita"), "conditions": [seda]},
    cosa("selenita", fortuna, {"function": mc("explosion_decay")})]}))
tabla("arbusto_estelar", bolsa(cosa("arbusto_estelar"), sobrevive), {**bolsa(cosa("fruta_estelar", cuantos(1, 2))), "conditions": [{"condition": mc("block_state_property"),
    "block": m("arbusto_estelar"), "properties": {"edad": "2"}}]})
for n in VITRALES:
    for v in (f"vitral_{n}", f"panel_vitral_{n}"): tabla(v, bolsa(cosa(v), sobrevive))
for b in LADRILLOS + MARMOL:
    for f in (("escalera",) if b in MARMOL else ("escalera", "muro")): tabla(f"{b}_{f}", bolsa(cosa(f"{b}_{f}"), sobrevive))
    tabla(f"{b}_losa", bolsa(cosa(f"{b}_losa", {"function": mc("set_count"), "count": 2, "add": False, "conditions": [{"condition": mc("block_state_property"),
        "block": m(f"{b}_losa"), "properties": {"type": "double"}}]}, {"function": mc("explosion_decay")})))
def edad(e): return {"condition": mc("block_state_property"), "block": m("cristal_cometa"), "properties": {"edad": str(e)}}
tabla("cristal_cometa", bolsa({"type": mc("alternatives"), "children": [
    {**cosa("cristal_cometa"), "conditions": [seda]},
    {**cosa("esquirla_cristal", cuantos(3, 5), fortuna), "conditions": [edad(2)]},
    {**cosa("esquirla_cristal", cuantos(1, 2)), "conditions": [edad(1)]},
    cosa("esquirla_cristal")]}))

def premio(n, peso, a=1, b=1, *funciones): return {"type": mc("item"), "name": n if ":" in n else m(n), "weight": peso, "functions": [cuantos(a, b), *funciones]}
pon(D / "loot_table/chests/ruina.json", {"type": mc("chest"), "random_sequence": m("chests/ruina"), "pools": [
    {"rolls": {"type": mc("uniform"), "min": 3, "max": 6}, "entries": [premio("esquirla_cristal", 20, 2, 7), premio("fragmento_cometa", 14, 1, 4),
        premio("flor_lunar", 10, 1, 4), premio(mc("ender_pearl"), 8, 1, 3), premio(mc("golden_carrot"), 10, 2, 6), premio(mc("experience_bottle"), 8, 2, 6)]},
    {"rolls": 1, "entries": [premio("lingote_lunar", 14, 1, 3), premio(mc("diamond"), 8, 1, 3), premio(mc("golden_apple"), 6), premio("bloque_lunar", 3), premio("selenita", 6),
        {"type": mc("item"), "name": mc("book"), "weight": 8, "functions": [{"function": mc("enchant_with_levels"), "levels": {"type": mc("uniform"), "min": 20, "max": 34}}]},
        premio(mc("enchanted_golden_apple"), 1)]},
    {"rolls": 1, "entries": [premio("hoja_lunar", 1, 1, 2)]},
    {"rolls": 1, "conditions": [{"condition": mc("random_chance"), "chance": .6}], "entries": [{"type": mc("item"), "name": mc("map"), "functions": [
        {"function": mc("exploration_map"), "destination": m("en_mapas"), "decoration": mc("mansion"), "zoom": 2, "search_radius": 50, "skip_existing_chunks": False},
        {"function": mc("set_name"), "name": {"translate": f"item.{ID}.mapa_castillo"}, "target": "item_name"}]}]}]})
libro = {"type": mc("item"), "name": mc("book"), "weight": 9, "functions": [{"function": mc("enchant_with_levels"), "levels": {"type": mc("uniform"), "min": 25, "max": 39}}]}
pon(D / "loot_table/chests/castillo.json", {"type": mc("chest"), "random_sequence": m("chests/castillo"), "pools": [{"rolls": 1, "entries": [premio("hoja_lunar", 1)]},
    {"rolls": {"type": mc("uniform"), "min": 4, "max": 7}, "entries": [premio("esquirla_cristal", 16, 4, 10), premio("fragmento_cometa", 12, 2, 5), premio("insignia_lunar", 8),
        premio(mc("golden_carrot"), 12, 3, 8), premio(mc("experience_bottle"), 10, 3, 9), premio("fruta_estelar", 10, 2, 5), premio(mc("arrow"), 10, 8, 24)]},
    {"rolls": 2, "entries": [premio("lingote_lunar", 14, 2, 5), premio("selenita", 10, 1, 3), premio(mc("diamond"), 9, 2, 4), premio(mc("golden_apple"), 8, 1, 2), libro]}]})
pon(D / "loot_table/chests/castillo_rey.json", {"type": mc("chest"), "random_sequence": m("chests/castillo_rey"), "pools": [{"rolls": 1, "entries": [premio("hoja_lunar", 1, 2, 2)]},
    {"rolls": 3, "entries": [premio("bloque_lunar", 10, 1, 3), premio("selenita", 12, 2, 5), premio(mc("diamond"), 10, 3, 6), premio(mc("netherite_scrap"), 6, 1, 2), libro]},
    {"rolls": 1, "entries": [premio("cristal_eclipse", 8, 1, 2), premio(mc("enchanted_golden_apple"), 3), premio("insignia_lunar", 8, 1, 2)]}]})

# Criaturas: botín, huevos y dónde aparecen
def suelta(n, *bolsas): pon(D / f"loot_table/entities/{n}.json", {"type": mc("entity"), "pools": list(bolsas), "random_sequence": m(f"entities/{n}")})
saqueo = {"function": mc("enchanted_count_increase"), "enchantment": mc("looting"), "count": {"type": mc("uniform"), "min": 0, "max": 1}}
suelta("medusa_estelar", bolsa(cosa("esquirla_cristal", cuantos(0, 2), saqueo)))
suelta("sombra", bolsa(cosa("fragmento_cometa", cuantos(0, 2), saqueo)))
suelta("zorro_lunar")
suelta("moon_knight", {**bolsa(cosa("insignia_lunar")), "conditions": [{"condition": mc("killed_by_player")}, {"condition": mc("random_chance_with_enchanted_bonus"),
    "enchantment": mc("looting"), "unenchanted_chance": .35, "enchanted_chance": {"type": mc("linear"), "base": .45, "per_level_above_first": .1}}]},
    {**bolsa(cosa("lingote_lunar")), "conditions": [{"condition": mc("killed_by_player")}, {"condition": mc("random_chance"), "chance": .1}]}, bolsa(cosa("esquirla_cristal", cuantos(0, 2), saqueo)))
suelta("moon_king", bolsa(cosa("bloque_lunar", cuantos(2, 4))), bolsa(cosa("selenita", cuantos(2, 5))))
for n in ("medusa_estelar", "zorro_lunar", "sombra"): pon(A / f"models/item/huevo_{n}.json", {"parent": mc("item/template_spawn_egg")})
# Lo que se lleva del santuario conserva su acabado: ver `Marcas`
pon(R / "data/neoforge/loot_modifiers/global_loot_modifiers.json", {"replace": False, "entries": [m("acabado")]})
pon(D / "loot_modifiers/acabado.json", {"type": m("acabado"), "conditions": []})
def aparece(n, biomas, peso, menos, mas): pon(D / f"neoforge/biome_modifier/{n}.json", {"type": "neoforge:add_spawns", "biomes": biomas,
    "spawners": {"type": m(n), "weight": peso, "minCount": menos, "maxCount": mas}})
aparece("zorro_lunar", "#minecraft:is_forest", 5, 1, 2)
aparece("sombra", "#minecraft:is_overworld", 60, 1, 2)

# Recetas
def item(n): return {"item": n if ":" in n else m(n)}
def forma(n, dibujo, clave, categoria="misc", cuantas=1):
    pon(D / f"recipe/{n}.json", {"type": mc("crafting_shaped"), "category": categoria, "pattern": dibujo,
        "key": {k: item(v) for k, v in clave.items()}, "result": {"id": m(n), "count": cuantas}})
L, PALO = {"#": "lingote_lunar"}, {"#": "lingote_lunar", "/": mc("stick")}
pon(D / "recipe/lingote_lunar.json", {"type": mc("crafting_shapeless"), "category": "misc",
    "ingredients": [item("fragmento_cometa")] * 2 + [item("esquirla_cristal")] * 2 + [item(mc("iron_ingot"))], "result": {"id": m("lingote_lunar"), "count": 1}})
pon(D / "recipe/lingote_lunar_de_bloque.json", {"type": mc("crafting_shapeless"), "category": "misc",
    "ingredients": [item("bloque_lunar")], "result": {"id": m("lingote_lunar"), "count": 9}})
pon(D / "recipe/libro_moonlight.json", {"type": mc("crafting_shapeless"), "category": "misc", "ingredients": [item(mc("book")), item("esquirla_cristal")], "result": {"id": m("libro_moonlight"), "count": 1}})
forma("bloque_lunar", ["###"] * 3, L, "building")
forma("espada_lunar", ["#", "#", "/"], PALO, "equipment")
forma("pico_lunar", ["###", " / ", " / "], PALO, "equipment")
forma("hacha_lunar", ["##", "#/", " /"], PALO, "equipment")
forma("pala_lunar", ["#", "/", "/"], PALO, "equipment")
forma("azada_lunar", ["##", " /", " /"], PALO, "equipment")
forma("casco_lunar", ["###", "# #"], L, "equipment")
forma("pechera_lunar", ["# #", "###", "###"], L, "equipment")
forma("pantalones_lunares", ["###", "# #", "# #"], L, "equipment")
forma("botas_lunares", ["# #", "# #"], L, "equipment")
forma("telescopio", ["ec ", " c ", "ppp"], {"e": "esquirla_cristal", "c": mc("copper_ingot"), "p": mc("amethyst_shard")})
forma("hilo_rojo", [" s ", "sfs", " s "], {"s": mc("red_dye"), "f": "fragmento_cometa"})

forma("vigia_estelar", ["ele", "rdr", "rrr"], {"e": "esquirla_cristal", "l": "lingote_lunar", "r": "roca_cometa", "d": mc("dispenser")})
for n, de in zip(SELENITA, PLANOS[4:]): pon(D / f"recipe/{n}.json", {"type": mc("smithing_transform"), "template": item("lingote_lunar"), "base": item(de),
    "addition": item("selenita"), "result": {"id": m(n), "count": 1}})
for n, (color, _, _) in VITRALES.items(): forma(f"vitral_{n}", ["ggg", "geg", "ggg"], {"g": mc(f"{color}_stained_glass"), "e": "esquirla_cristal"}, "building", 8)
for n in VITRALES: forma(f"panel_vitral_{n}", ["###", "###"], {"#": f"vitral_{n}"}, "building", 16)
for b in LADRILLOS:
    forma(f"{b}_escalera", ["#  ", "## ", "###"], {"#": b}, "building", 4)
    forma(f"{b}_losa", ["###"], {"#": b}, "building", 6)
    forma(f"{b}_muro", ["###", "###"], {"#": b}, "building", 6)
    for f, cuantas in (("escalera", 1), ("losa", 2), ("muro", 1)):
        pon(D / f"recipe/{b}_{f}_cortado.json", {"type": mc("stonecutting"), "ingredient": item(b), "result": {"id": m(f"{b}_{f}"), "count": cuantas}})
# El corazón del Eclipse se gasta en la corona. El alma del rey, que la despierta, no
forma("corona_dormida", ["s s", "lcl", "bbb"], {"s": "selenita", "l": "lingote_lunar", "c": "corazon_eclipse", "b": "bloque_lunar"})
forma("cristal_eclipse", ["ese", "efe", "rrr"], {"e": "esquirla_cristal", "s": "selenita", "f": "fragmento_cometa", "r": "roca_cometa"})
forma("ladrillo_nocturno", ["lll", "lrl", "lll"], {"l": "ladrillo_lunar", "r": "roca_cometa"}, "building", 8)
for n, de in zip(REY, SELENITA): pon(D / f"recipe/{n}.json", {"type": mc("smithing_transform"), "template": item("bloque_lunar"), "base": item(de),
    "addition": item("alma_rey"), "result": {"id": m(n), "count": 1}})
forma("ladrillo_lunar", ["##", "##"], {"#": "piedra_lunar"}, "building", 4)
forma("marco_lunar", ["rlr", "rcr", "rlr"], {"r": "roca_cometa", "l": "lingote_lunar", "c": "esquirla_cristal"}, "building", 4)
pon(D / "recipe/espada_eclipse.json", {"type": mc("smithing_transform"), "template": item("bloque_lunar"), "base": item("espada_lunar"),
    "addition": item("corazon_eclipse"), "result": {"id": m("espada_eclipse"), "count": 1}})

# Lo de Aelyra. Un alma, un arma. El oro divino solo lo entrega ella: por eso no tiene receta, y todo lo de su luz lo pide.
def herreria(n, plantilla, base, suma): pon(D / f"recipe/{n}.json", {"type": mc("smithing_transform"), "template": item(plantilla), "base": item(base), "addition": item(suma), "result": {"id": m(n), "count": 1}})
herreria("lunaris", "bloque_lunar", "espada_lunar", "alma_aelyra")
herreria("arco_plenilunio", "bloque_lunar", mc("bow"), "alma_aelyra")
for n, de in zip(ETERNA, SELENITA): herreria(n, "lingote_divino", de, "cristal_celestial")
forma("alas_aelyra", ["pcp", "opo", "p p"], {"p": mc("feather"), "c": "cristal_celestial", "o": "lingote_divino"}, "equipment")
forma("halo_luz_eterna", ["ele", "l l", "eoe"], {"e": "esquirla_cristal", "l": "lingote_lunar", "o": "lingote_divino"}, "equipment")
forma("pedestal_luz_eterna", [" o ", " c ", "ppp"], {"o": "lingote_divino", "c": "marmol_cincelado", "p": "marmol_pulido"}, "building")
forma("pedestal_sombras", [" e ", " o ", "nnn"], {"e": "cristal_eclipse", "o": "obsidiana_real", "n": "ladrillo_nocturno"}, "building")
forma("flecha_celestial", ["fff", "fsf", "fff"], {"f": mc("arrow"), "s": "selenita"}, "equipment", 8)
forma("marmol_celestial", ["ppp", "psp", "ppp"], {"p": "piedra_lunar", "s": "selenita"}, "building", 8)
forma("marmol_pulido", ["##", "##"], {"#": "marmol_celestial"}, "building", 4)
forma("marmol_pulido_escalera", ["#  ", "## ", "###"], {"#": "marmol_pulido"}, "building", 4)
forma("marmol_pulido_losa", ["###"], {"#": "marmol_pulido"}, "building", 6)
def cortada(n, de, cuantas=1): pon(D / f"recipe/{n}_cortado.json", {"type": mc("stonecutting"), "ingredient": item(de), "result": {"id": m(n), "count": cuantas}})
for n in ("marmol_cincelado", "columna_celestial", "ladrillos_celestiales"): cortada(n, "marmol_pulido")
cortada("marmol_pulido_escalera", "marmol_pulido"); cortada("marmol_pulido_losa", "marmol_pulido", 2)

# Las reliquias. Sus íconos y modelos vienen de ChatGPT; aquí va solo lo que los une al juego
DE_CERCA = {"thirdperson_righthand": ([75, 45, 0], [0, 2.5, 0], 0.375), "firstperson_righthand": ([0, 45, 0], [0, 0, 0], 0.4), "gui": ([20, 215, 0], [0, 0, 0], 0.6), "ground": ([0, 0, 0], [0, 3, 0], 0.4), "fixed": ([0, 180, 0], [0, 0, 0], 0.6)}
def dibujada(n, escala=1): pon(A / f"models/item/{n}.json", {"parent": mc("builtin/entity"), "gui_light": "front" if escala != 1 else "side", "textures": {"particle": m("block/marmol_celestial")},
    "display": {k: {"rotation": r, "translation": t, "scale": [round(e * escala, 4)] * 3} for k, (r, t, e) in DE_CERCA.items()}})
dibujada("corona_equilibrio", 1.5)
# En el inventario va el ícono de ChatGPT, y en todo lo demás su modelo
corona = json.loads((A / "models/item/corona_equilibrio.json").read_text(encoding="utf-8"))
pon(A / "models/item/corona_equilibrio.json", {"parent": "neoforge:item/default", "loader": "neoforge:separate_transforms", "base": corona,
    "perspectives": {"gui": {"parent": mc("item/generated"), "textures": {"layer0": m("item/corona_equilibrio")}}}})
for n in ("pedestal_luz_eterna", "pedestal_sombras"):
    dibujada(n)
    pon(A / f"models/block/{n}.json", {"textures": {"particle": m("block/marmol_celestial")}})
    pon(A / f"blockstates/{n}.json", {"variants": {"": {"model": m(f"block/{n}")}}})
    tabla(n, bolsa(cosa(n), sobrevive))
# Lunaris es plana en el inventario y con volumen en la mano
plana = {"parent": mc("item/handheld"), "textures": {"layer0": m("item/lunaris")}}
pon(A / "models/item/lunaris.json", {"parent": "neoforge:item/default", "loader": "neoforge:separate_transforms", "base": {"parent": m("item/lunaris_3d")},
    "perspectives": {k: plana for k in ("gui", "ground", "fixed")}})

# El arco también: en la mano lo dibuja `DibujoReliquias`, según cuánto esté tensado, y en el inventario va su ícono
pon(A / "models/item/arco_plenilunio_3d.json", {"parent": mc("builtin/entity"), "display": {
    "thirdperson_righthand": {"rotation": [-80, 260, -40], "translation": [-1, -2, 2.5], "scale": [0.9] * 3}, "thirdperson_lefthand": {"rotation": [-80, -280, 40], "translation": [-1, -2, 2.5], "scale": [0.9] * 3},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68] * 3}, "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68] * 3}}})
def arco(n, **mas):
    plano = {"parent": mc("item/generated"), "textures": {"layer0": m(f"item/{n}")}}
    pon(A / f"models/item/{n}.json", {"parent": "neoforge:item/default", "loader": "neoforge:separate_transforms", "base": {"parent": m("item/arco_plenilunio_3d")},
        "perspectives": {k: plano for k in ("gui", "ground", "fixed", "head")}, **mas})
arco("arco_plenilunio", overrides=[{"predicate": {"pulling": 1, **({"pull": p} if p else {})}, "model": m(f"item/arco_plenilunio_pulling_{n}")} for n, p in enumerate((0, 0.65, 0.9))])
for n in range(3): arco(f"arco_plenilunio_pulling_{n}")

# El de Lunaris usa la misma textura que dibujaría una entidad: hay que sumarla a las que Minecraft junta para los bloques y objetos.
pon(R / "assets/minecraft/atlases/blocks.json", {"sources": [{"type": "single", "resource": m("entity/lunaris")}]})

# Etiquetas
from materiales_santuario import nombres as MATERIALES_SANTUARIO, generar as generar_materiales
def etiqueta(donde, valores): pon(R / "data" / donde, {"values": valores})
etiqueta("minecraft/tags/block/mineable/pickaxe.json", [m("trofeo_aelyra"), m("pedestal_luz_eterna"), m("pedestal_sombras")] + [m(n) for n in PIEZAS_PALACIO] + [m(n) for n in MATERIALES_SANTUARIO] + [m(f"{b}_{f}") for b in MARMOL for f in ("escalera","losa")] + [m(n) for n in ("roca_cometa", "mineral_cometa", "bloque_lunar", "cristal_cometa", "telescopio", "piedra_lunar", "ladrillo_lunar", "marco_lunar", "vigia_estelar", "mineral_selenita", "ladrillo_nocturno", "cristal_eclipse")] + [m(f"{b}_{f}") for b in LADRILLOS for f in ("escalera", "losa", "muro")])
for t, f in (("stairs", "escalera"), ("slabs", "losa"), ("walls", "muro")):
    for de in ("block", "item"): etiqueta(f"minecraft/tags/{de}/{t}.json", [m(f"{b}_{f}") for b in LADRILLOS + (MARMOL if f != "muro" else ())])
etiqueta("minecraft/tags/block/impermeable.json", [m(f"vitral_{n}") for n in VITRALES])
etiqueta(f"{ID}/tags/item/armadura_rey.json", [m(n) for n in REY])
etiqueta("minecraft/tags/block/needs_diamond_tool.json", [m("mineral_selenita")])
etiqueta(f"{ID}/tags/item/armadura_selenita.json", [m(n) for n in SELENITA + REY + ETERNA])
etiqueta("minecraft/tags/block/mineable/shovel.json", [m("polvo_lunar")])
etiqueta("minecraft/tags/block/dirt.json", [m("polvo_lunar")])
etiqueta(f"{ID}/tags/item/siempre_luna_llena.json", [m("espada_eclipse"), m("lunaris")])
etiqueta("minecraft/tags/block/needs_iron_tool.json", [m("mineral_cometa"), m("bloque_lunar")])
etiqueta("minecraft/tags/block/small_flowers.json", [m("flor_lunar")])
etiqueta("minecraft/tags/item/small_flowers.json", [m("flor_lunar")])
etiqueta("minecraft/tags/item/swords.json", [m("espada_lunar"), m("espada_eclipse"), m("lunaris")])
etiqueta("minecraft/tags/item/arrows.json", [m("flecha_celestial")])
for t in ("bow", "durability"): etiqueta(f"minecraft/tags/item/enchantable/{t}.json", [m("arco_plenilunio")])
LUZ = {"casco_lunar": "casco_luz_eterna", "pechera_lunar": "pechera_luz_eterna", "pantalones_lunares": "pantalones_luz_eterna", "botas_lunares": "botas_luz_eterna"}
for t, n in (("pickaxes", "pico_lunar"), ("axes", "hacha_lunar"), ("shovels", "pala_lunar"), ("hoes", "azada_lunar"),
    ("head_armor", "casco_lunar"), ("chest_armor", "pechera_lunar"), ("leg_armor", "pantalones_lunares"), ("foot_armor", "botas_lunares")):
    otra, real = dict(zip(PLANOS[4:], SELENITA)).get(n), dict(zip(PLANOS[4:], REY)).get(n)
    etiqueta(f"minecraft/tags/item/{t}.json", [m(n)] + ([m(otra), m(real), m(LUZ[n])] if otra else []))
etiqueta(f"{ID}/tags/item/herramientas_lunares.json", [m(n) for n in MANO + ["espada_eclipse", "lunaris"]])
etiqueta(f"{ID}/tags/item/armadura_lunar.json", [m(n) for n in PLANOS[4:]])
etiqueta(f"{ID}/tags/block/crater_reemplazable.json", ["#minecraft:dirt", "#minecraft:sand", "#minecraft:base_stone_overworld", "#minecraft:small_flowers",
    "#minecraft:tall_flowers"] + [mc(n) for n in ("gravel", "clay", "short_grass", "tall_grass", "fern", "large_fern", "dead_bush", "snow", "snow_block", "terracotta")])

# Idiomas: (español, inglés)
T = {
    "itemGroup.moonlight_cielo": ("MoonLight", "MoonLight"),
    "block.moonlight_cielo.roca_cometa": ("Roca de cometa", "Comet Rock"),
    "block.moonlight_cielo.mineral_cometa": ("Mineral de cometa", "Comet Ore"),
    "block.moonlight_cielo.bloque_lunar": ("Bloque lunar", "Lunar Block"),
    "block.moonlight_cielo.cristal_cometa": ("Cristal de cometa", "Comet Crystal"),
    "block.moonlight_cielo.flor_lunar": ("Flor lunar", "Moon Flower"),
    "block.moonlight_cielo.telescopio": ("Telescopio", "Telescope"),
    "item.moonlight_cielo.fragmento_cometa": ("Fragmento de cometa", "Comet Fragment"),
    "item.moonlight_cielo.esquirla_cristal": ("Esquirla de cristal", "Crystal Shard"),
    "item.moonlight_cielo.lingote_lunar": ("Lingote lunar", "Lunar Ingot"),
    "item.moonlight_cielo.hilo_rojo": ("Hilo rojo", "Red Thread"),
    "item.moonlight_cielo.espada_lunar": ("Espada lunar", "Lunar Sword"),
    "item.moonlight_cielo.pico_lunar": ("Pico lunar", "Lunar Pickaxe"),
    "item.moonlight_cielo.hacha_lunar": ("Hacha lunar", "Lunar Axe"),
    "item.moonlight_cielo.pala_lunar": ("Pala lunar", "Lunar Shovel"),
    "item.moonlight_cielo.azada_lunar": ("Azada lunar", "Lunar Hoe"),
    "item.moonlight_cielo.casco_lunar": ("Casco lunar", "Lunar Helmet"),
    "item.moonlight_cielo.pechera_lunar": ("Pechera lunar", "Lunar Chestplate"),
    "item.moonlight_cielo.pantalones_lunares": ("Pantalones lunares", "Lunar Leggings"),
    "item.moonlight_cielo.botas_lunares": ("Botas lunares", "Lunar Boots"),
    "block.moonlight_cielo.piedra_lunar": ("Piedra lunar", "Moon Stone"),
    "block.moonlight_cielo.polvo_lunar": ("Polvo lunar", "Moon Dust"),
    "block.moonlight_cielo.ladrillo_lunar": ("Ladrillos lunares", "Moon Bricks"),
    "block.moonlight_cielo.marco_lunar": ("Marco lunar", "Lunar Frame"),
    "block.moonlight_cielo.portal_lunar": ("Portal lunar", "Lunar Portal"),
    "block.moonlight_cielo.altar_eclipse": ("Altar del Eclipse", "Eclipse Altar"),
    "block.moonlight_cielo.farol_estelar": ("Farol estelar", "Star Lantern"),
    "item.moonlight_cielo.corazon_eclipse": ("Corazón del Eclipse", "Heart of the Eclipse"),
    "item.moonlight_cielo.espada_eclipse": ("Espada del Eclipse", "Eclipse Sword"),
    "block.moonlight_cielo.vigia_estelar": ("Vigía estelar", "Star Sentinel"),
    "block.moonlight_cielo.mineral_selenita": ("Mineral de selenita", "Selenite Ore"),
    "block.moonlight_cielo.arbusto_estelar": ("Arbusto estelar", "Star Bush"),
    "item.moonlight_cielo.selenita": ("Selenita", "Selenite"),
    "item.moonlight_cielo.fruta_estelar": ("Fruta estelar", "Star Fruit"),
    "item.moonlight_cielo.casco_selenita": ("Casco de selenita", "Selenite Helmet"),
    "item.moonlight_cielo.pechera_selenita": ("Pechera de selenita", "Selenite Chestplate"),
    "item.moonlight_cielo.pantalones_selenita": ("Pantalones de selenita", "Selenite Leggings"),
    "item.moonlight_cielo.botas_selenita": ("Botas de selenita", "Selenite Boots"),
    "detalle.moonlight_cielo.selenita": ("Completa, siempre quita %s%% del daño", "Full set: always removes %s%% of damage"),
    "detalle.moonlight_cielo.planear": ("Completa, agáchate en el aire para planear", "Full set: sneak in the air to glide"),
    "mensaje.moonlight_cielo.vigia": ("Carga %s de %s. Cuida %s bloques a la redonda", "Charge %s of %s. Guards %s blocks around"),
    "mensaje.moonlight_cielo.grieta": ("El cielo se rompió. Algo viene entrando.", "The sky has shattered. Something is coming through."),
    "block.moonlight_cielo.ladrillo_nocturno": ("Ladrillos nocturnos", "Nocturne Bricks"),
    **{f"block.moonlight_cielo.vitral_{n}": (es, en) for n, (_, es, en) in VITRALES.items()},
    **{f"block.moonlight_cielo.panel_vitral_{n}": (es.replace("Vitral", "Panel de vitral"), en + " Pane") for n, (_, es, en) in VITRALES.items()},
    **{f"block.moonlight_cielo.{b}_{f}": (f"{es} {de}", f"{en} {en2}") for b, de, en in (("ladrillo_lunar", "de ladrillos lunares", "Moon Brick"), ("ladrillo_nocturno", "de ladrillos nocturnos", "Night Brick"))
        for f, es, en2 in (("escalera", "Escaleras", "Stairs"), ("losa", "Losa", "Slab"), ("muro", "Muro", "Wall"))},
    "block.moonlight_cielo.pedestal_lunar": ("Pedestal lunar", "Lunar Pedestal"),
    "block.moonlight_cielo.trono_lunar": ("Trono lunar", "Lunar Throne"),
    "block.moonlight_cielo.cristal_eclipse": ("Cristal del Eclipse", "Eclipse Crystal"),
    "item.moonlight_cielo.insignia_lunar": ("Insignia lunar", "Lunar Insignia"),
    "item.moonlight_cielo.alma_rey": ("Alma del Moon King", "Soul of the Moon King"),
    "item.moonlight_cielo.mandoble_rey": ("Mandoble del Moon King", "Moon King's Greatsword"),
    "item.moonlight_cielo.casco_rey": ("Casco del Moon King", "Moon King's Helmet"),
    "item.moonlight_cielo.pechera_rey": ("Pechera del Moon King", "Moon King's Chestplate"),
    "item.moonlight_cielo.pantalones_rey": ("Pantalones del Moon King", "Moon King's Leggings"),
    "item.moonlight_cielo.botas_rey": ("Botas del Moon King", "Moon King's Boots"),
    "item.moonlight_cielo.mapa_castillo": ("Mapa a un castillo de la luna", "Moon Castle Map"),
    "item.moonlight_cielo.huevo_moon_knight": ("Huevo de Moon Knight", "Moon Knight Spawn Egg"),
    "entity.moonlight_cielo.moon_knight": ("Moon Knight", "Moon Knight"),
    "entity.moonlight_cielo.moon_knight.sombra": ("Moon Knight de sombra", "Shadow Moon Knight"),
    "entity.moonlight_cielo.moon_king": ("Moon King", "Moon King"),
    "detalle.moonlight_cielo.reinar": ("Completa, da velocidad y fuerza", "Full set: speed and strength"),
    "mensaje.moonlight_cielo.altar_cristales": ("Van %s de 4 cristales del Eclipse. Ponlos a %s bloques del altar, uno por lado", "%s of 4 Eclipse Crystals. Place one on each side, %s blocks from the altar"),
    "mensaje.moonlight_cielo.pedestal_pide": ("Este pedestal pide: %s", "This pedestal asks for: %s"),
    "mensaje.moonlight_cielo.pedestal_acepta": ("El pedestal acepta la ofrenda", "The pedestal accepts the offering"),
    "mensaje.moonlight_cielo.pedestal_lleno": ("Ya tiene su ofrenda", "It already holds its offering"),
    "mensaje.moonlight_cielo.trono_ocupado": ("El castillo ya despertó", "The castle is already awake"),
    "mensaje.moonlight_cielo.trono_despierta": ("El Moon King se levanta", "The Moon King rises"),
    "mensaje.moonlight_cielo.trono_ofrendas": ("Faltan ofrendas en los pedestales del crucero: %s de %s", "Offerings on the crossing pedestals: %s of %s"),
    "mensaje.moonlight_cielo.trono_guardia": ("La guardia viene por ustedes", "The guard is coming for you"),
    "mensaje.moonlight_cielo.guardia_quedan": ("Guardia, oleada %s de %s: quedan %s", "Guard, wave %s of %s: %s left"),
    "mensaje.moonlight_cielo.guardia_perdida": ("La guardia se retiró. Las ofrendas siguen en su lugar", "The guard withdrew. The offerings remain"),
    "mensaje.moonlight_cielo.rey_fase1": ("El Moon King llama a sus sombras", "The Moon King calls his shadows"),
    "mensaje.moonlight_cielo.rey_fase2": ("El Moon King pelea sin guardarse nada", "The Moon King holds nothing back"),
    "mensaje.moonlight_cielo.rey_vencido": ("El Moon King cayó. Su alma quedó atrás.", "The Moon King has fallen. His soul remains."),
    "entity.moonlight_cielo.aelyra": ("Aelyra", "Aelyra"),
    "entity.moonlight_cielo.serafin_lunar": ("Serafín Lunar", "Lunar Seraph"),
    "entity.moonlight_cielo.cerrojo_lunar": ("Cerrojo Lunar", "Lunar Lock"),
    "entity.moonlight_cielo.reflejo_lunar": ("Reflejo Lunar", "Lunar Reflection"),
    "block.moonlight_cielo.altar_celestial": ("Altar Celestial", "Celestial Altar"),
    "item.moonlight_cielo.corona_dormida": ("Corona Dormida", "Dormant Crown"),
    "item.moonlight_cielo.corona_eclipse_eterno": ("Corona del Eclipse Eterno", "Crown of the Eternal Eclipse"),
    "detalle.moonlight_cielo.corona_dormida": ("Llévala al altar de unas ruinas de mármol, en el Mar de la Luna, junto con el alma del Moon King", "Bring it to the altar in the marble ruins of the Lunar Sea, along with the Moon King's soul"),
    "detalle.moonlight_cielo.corona_eclipse_eterno": ("Abre el Santuario Celestial. No se gasta", "Opens the Celestial Sanctuary. It is never consumed"),
    "titulo.moonlight_cielo.santuario": ("Santuario Celestial", "Celestial Sanctuary"),
    "titulo.moonlight_cielo.aelyra": ("Aelyra", "Aelyra"),
    "titulo.moonlight_cielo.victoria": ("La luz se inclina", "The Light Yields"),
    "mensaje.moonlight_cielo.altar_celestial_aqui_no": ("Este altar solo responde en el Mar de la Luna", "This altar only answers in the Lunar Sea"),
    "mensaje.moonlight_cielo.altar_celestial_pide": ("El altar espera una corona", "The altar awaits a crown"),
    "mensaje.moonlight_cielo.corona_pide_alma": ("La corona sigue dormida: trae contigo el alma del Moon King", "The crown still sleeps: bring the Moon King's soul with you"),
    "mensaje.moonlight_cielo.corona_despierta": ("La corona despertó, y el alma sigue contigo", "The crown has awakened, and the soul stays with you"),
    "mensaje.moonlight_cielo.santuario_abriendo": ("El paso se está abriendo…", "The passage is opening…"),
    "mensaje.moonlight_cielo.santuario_abierto": ("El paso está abierto: toca el altar para entrar", "The passage is open: touch the altar to enter"),
    "mensaje.moonlight_cielo.santuario_entra": ("Usa la corona en el altar, frente al trono, para llamar a Aelyra. Tócalo sin ella para volver", "Use the crown on the altar before the throne to call Aelyra. Touch it without the crown to return"),
    "mensaje.moonlight_cielo.santuario_no_entra": ("Ahora no puedes entrar", "You cannot enter right now"),
    "mensaje.moonlight_cielo.santuario_peleando": ("La pelea ya empezó: nadie más puede entrar", "The fight has begun: no one else may enter"),
    "mensaje.moonlight_cielo.santuario_caido": ("Caíste en esta pelea. Espera a que termine", "You fell in this fight. Wait for it to end"),
    "mensaje.moonlight_cielo.santuario_vencida": ("Aelyra ya cayó. El santuario se cerrará pronto", "Aelyra has already fallen. The sanctuary will close soon"),
    "mensaje.moonlight_cielo.santuario_ocupado": ("El santuario ya está abierto desde otro lugar", "The sanctuary is already open from elsewhere"),
    "mensaje.moonlight_cielo.santuario_no_abierto": ("El santuario no está abierto", "The sanctuary is not open"),
    "mensaje.moonlight_cielo.santuario_no_existe": ("Falta la dimensión del santuario", "The sanctuary dimension is missing"),
    "mensaje.moonlight_cielo.santuario_vacio": ("No hay nadie adentro que pueda pelear", "There is no one inside who can fight"),
    "mensaje.moonlight_cielo.santuario_no_hay_salida": ("No hay salida hasta que esto termine", "There is no way out until this ends"),
    "mensaje.moonlight_cielo.santuario_escena": ("Puedes volver cuando quieras: toca el altar", "You may return whenever you like: touch the altar"),
    "mensaje.moonlight_cielo.recoleccion_empieza": ("El santuario te deja llevarte sus materiales por 3 minutos. Toca el altar para volver", "The sanctuary lets you take its materials for 3 minutes. Touch the altar to return"),
    "mensaje.moonlight_cielo.recoleccion_queda": ("Recolección · %s", "Gathering · %s"),
    "acabado.moonlight_cielo.perla_lisa": ("Acabado: perla lisa", "Finish: smooth pearl"),
    "acabado.moonlight_cielo.perla": ("Acabado: perla", "Finish: pearl"),
    "acabado.moonlight_cielo.oro_liso": ("Acabado: oro liso", "Finish: smooth gold"),
    "acabado.moonlight_cielo.nacar": ("Acabado: nácar", "Finish: nacre"),
    "acabado.moonlight_cielo.luminaria": ("Acabado: luminaria engastada", "Finish: set lamp"),
    "acabado.moonlight_cielo.cristal": ("Acabado: cristal celestial", "Finish: celestial crystal"),
    "acabado.moonlight_cielo.cadena": ("Acabado: cadena celestial", "Finish: celestial chain"),
    "mensaje.moonlight_cielo.santuario_vuelve": ("Toca el altar para volver. El santuario se cierra en 3 minutos", "Touch the altar to return. The sanctuary closes in 3 minutes"),
    "libro.moonlight_cielo.por_descubrir": ("Un lugar por descubrir", "A place yet to be found"),
    "mensaje.moonlight_cielo.libro_capitulo": ("Se abrió un capítulo en tu libro: %s", "A chapter opened in your book: %s"),
    "mensaje.moonlight_cielo.santuario_empezaron": ("La pelea empezó sin ti. Espera a que termine", "The fight began without you. Wait for it to end"),
    "mensaje.moonlight_cielo.santuario_abandono": ("Estuviste afuera más de un minuto en total: esta pelea ya no cuenta para ti", "You were away for over a minute in total: this fight no longer counts for you"),
    "mensaje.moonlight_cielo.santuario_margen": ("Volviste a la pelea. Te quedan %s segundos de reconexión hasta que termine", "You are back in the fight. You have %s seconds of reconnection time left until it ends"),
    "mensaje.moonlight_cielo.santuario_a_tiempo": ("Volviste a tiempo: Aelyra cayó, y la victoria también es tuya", "You returned in time: Aelyra has fallen, and the victory is yours too"),
    "mensaje.moonlight_cielo.santuario_sin_ruinas": ("No hay ruinas cerca", "There are no ruins nearby"),
    "mensaje.moonlight_cielo.santuario_cayo": ("%s cayó", "%s has fallen"),
    "mensaje.moonlight_cielo.santuario_estado": ("Santuario: %s. Participantes: %s, caídos: %s, objetos por devolver: %s", "Sanctuary: %s. Participants: %s, fallen: %s, items to return: %s"),
    "mensaje.moonlight_cielo.santuario_cerrado": ("El santuario quedó cerrado", "The sanctuary is closed"),
    "mensaje.moonlight_cielo.santuario_construido": ("Listo: se pusieron o repararon %s bloques", "Done: %s blocks placed or repaired"),
    "mensaje.moonlight_cielo.santuario_ver_creativo": ("Para mirarlo sin abrirlo hay que estar en creativo o de espectador", "To look around without opening it, switch to Creative or Spectator"),
    "mensaje.moonlight_cielo.santuario_protegido": ("El santuario está protegido", "The sanctuary is protected"),
    "mensaje.moonlight_cielo.santuario_desprotegido": ("El santuario se puede modificar hasta que se reinicie el servidor. Al abrirse se repara", "The sanctuary can be modified until the server restarts. Opening it repairs it"),
    "mensaje.moonlight_cielo.aelyra_fase1": ("Aelyra despliega más luz", "Aelyra unfolds more light"),
    "mensaje.moonlight_cielo.aelyra_fase2": ("Aelyra se alza en todo su esplendor", "Aelyra rises in full splendor"),
    "mensaje.moonlight_cielo.aelyra_fase3": ("La luz de Aelyra empieza a quebrarse", "Aelyra's light begins to break"),
    # La visita de quien ya venció. Los textos son de ChatGPT
    "mensaje.moonlight_cielo.visita": ("El santuario te recuerda. Hay grabados que antes no estaban", "The sanctuary remembers you. There are engravings that were not here before"),
    "mensaje.moonlight_cielo.visita_si": ("Visita de prueba, desde cero", "Test visit, from scratch"),
    "mensaje.moonlight_cielo.juramento_si": ("Juramento de prueba, sin esperas", "Test oath, with no cooldowns"),
    "mensaje.moonlight_cielo.visita_no": ("Hay que haber entrado al santuario, y que Aelyra no esté", "You must have entered the sanctuary, with Aelyra absent"),
    "mensaje.moonlight_cielo.grabado_oeste": ("«Apagué mi lámpara para que las luciérnagas pudieran mostrarte el camino»", "“I put out my lamp so the fireflies could show you the way”"),
    "mensaje.moonlight_cielo.grabado_este": ("«Dejé la mano detrás de la llama. Así podías ver, en el muro, que te estaba saludando»", "“I held my hand behind the flame. That way you could see, on the wall, that I was waving at you”"),
    "mensaje.moonlight_cielo.grabado_norte": ("Dos hileras de muescas en el oro. Siete en el lado del rey. Ocho en el de Aelyra", "Two rows of notches in the gold. Seven on the king’s side. Eight on Aelyra’s"),
    "mensaje.moonlight_cielo.estanque_aparece": ("Al sur, el mármol refleja el cielo", "To the south, the marble mirrors the sky"),
    "mensaje.moonlight_cielo.estanque": ("Un guijarro del estanque, con una veta blanca y otra negra. Toca el agua otra vez para lanzarlo", "A pebble from the pool, with one white vein and one black. Touch the water again to skip it"),
    # La barra de Aelyra
    "panel.moonlight_cielo.titulo": ("Aelyra · %s   %s,%s %%", "Aelyra · %s   %s.%s%%"),
    "panel.moonlight_cielo.normal": ("Lunar Goddess", "Lunar Goddess"),
    "panel.moonlight_cielo.invulnerable": ("%s · Invulnerable", "%s · Invulnerable"),
    "panel.moonlight_cielo.invocacion": ("Llama a sus serafines", "Calling her seraphim"),
    "panel.moonlight_cielo.amparo": ("Amparo", "Aegis"),
    "panel.moonlight_cielo.serafines": ("%s/%s serafines · Daño −%s %%", "%s/%s seraphim · Damage −%s%%"),
    "panel.moonlight_cielo.cambio": ("Cambia de fase", "Changing phase"),
    "panel.moonlight_cielo.juicio": ("Juicio Celestial", "Celestial Judgment"),
    "panel.moonlight_cielo.prision": ("Prisión Lunar", "Lunar Prison"),
    "panel.moonlight_cielo.orbitas": ("Órbita de Destrucción", "Orbit of Destruction"),
    "panel.moonlight_cielo.eclipse": ("Eclipse", "Eclipse"),
    "panel.moonlight_cielo.sellos": ("Sellos", "Seals"),
    "panel.moonlight_cielo.cargando": ("Supernova · %s,%s s", "Supernova · %s.%s s"),
    "panel.moonlight_cielo.descarga": ("Supernova · La luz avanza", "Supernova · The light spreads"),
    "panel.moonlight_cielo.indefensa": ("Sin defensas", "Defenseless"),
    "panel.moonlight_cielo.agotada": ("Agotada", "Exhausted"),
    # Fase IV
    "titulo.moonlight_cielo.arise": ("Regreso", "Return"),
    "titulo.moonlight_cielo.sellos": ("Rompe los cuatro sellos", "Break the Four Seals"),
    "titulo.moonlight_cielo.barrera": ("¡A la barrera!", "To the Barrier!"),
    "titulo.moonlight_cielo.sin_barrera": ("No hay barrera", "No Barrier"),
    "titulo.moonlight_cielo.agotada": ("Termina el duelo", "End the Duel"),
    "titulo.moonlight_cielo.descansen": ("«Descansen»", "“Rest”"),
    "mensaje.moonlight_cielo.aelyra_eclipse": ("Las gemas del cielo se apagan. Nada hiere a Aelyra", "The gems in the sky go dark. Nothing can hurt Aelyra"),
    "mensaje.moonlight_cielo.aelyra_sellos": ("Toca los cuatro obeliscos encendidos, en cualquier orden. Con ellos se teje la barrera", "Touch the four lit obelisks, in any order. They weave the barrier"),
    "mensaje.moonlight_cielo.aelyra_sellos_otra": ("Rompe los sellos que faltan: viene otra supernova", "Break the remaining seals: another supernova is coming"),
    "mensaje.moonlight_cielo.aelyra_sellos_apura": ("Quedan diez segundos para romper los sellos", "Ten seconds left to break the seals"),
    "mensaje.moonlight_cielo.aelyra_sello_roto": ("Sello roto: %s de %s", "Seal broken: %s of %s"),
    "mensaje.moonlight_cielo.aelyra_barrera": ("Vuelve al círculo de Vaelkor, en el medio de la arena. Afuera, la supernova hiere", "Get back to Vaelkor’s circle, at the center of the arena. Outside it, the supernova burns"),
    "mensaje.moonlight_cielo.aelyra_barrera_cierra": ("La supernova empieza en tres segundos", "The supernova begins in three seconds"),
    "mensaje.moonlight_cielo.aelyra_sin_barrera": ("Quedaron sellos en pie: la luz alcanzará a todos", "Seals still stand: the light will reach everyone"),
    "mensaje.moonlight_cielo.aelyra_resistieron": ("La barrera resistió. Aelyra apenas se sostiene", "The barrier held. Aelyra can barely stand"),
    "mensaje.moonlight_cielo.aelyra_agotada": ("Aelyra baja los brazos", "Aelyra lowers her arms"),
    "mensaje.moonlight_cielo.objetivo_sellos": ("Sellos rotos: %s de %s · %s s", "Seals broken: %s of %s · %s s"),
    "mensaje.moonlight_cielo.objetivo_barrera": ("Vuelve a la barrera · %s s", "Return to the barrier · %s s"),
    "mensaje.moonlight_cielo.ultima_orden": ("%s: «Descansen»", "%s: “Rest”"),
    "mensaje.moonlight_cielo.aelyra_no_fase4": ("Primero lleva a Aelyra a la fase IV dentro del santuario: /moonlight aelyra fase 4", "First bring Aelyra to phase IV inside the sanctuary: /moonlight aelyra fase 4"),
    "mensaje.moonlight_cielo.aelyra_no_santuario": ("Solo se puede ver dentro del santuario", "It can only be seen inside the sanctuary"),
    "mensaje.moonlight_cielo.dormir_cometa": ("Esta noche cae el cometa, y si duermes te lo pierdes hasta el próximo. Acuéstate otra vez para dormir igual", "The comet falls tonight, and if you sleep you will miss it until the next one. Lie down again to sleep anyway"),
    "mensaje.moonlight_cielo.altar_ofrenda": ("El altar recuerda tu ofrenda. El Eclipse vuelve", "The altar remembers your offering. The Eclipse returns"),
    "item.moonlight_cielo.mapa_ruinas": ("Mapa a las ruinas de mármol", "Map to the Marble Ruins"),
    "mensaje.moonlight_cielo.premio": ("Recibes: %s", "You receive: %s"),
    "mensaje.moonlight_cielo.premio_no_cabe": ("Hay un premio esperándote: deja un espacio libre en el inventario", "A reward is waiting for you: free up an inventory slot"),
    "entity.moonlight_cielo.rey_espectral": ("Vaelkor", "Vaelkor"),
    "entity.moonlight_cielo.flecha_celestial": ("Flecha celestial", "Celestial Arrow"),
    "item.moonlight_cielo.alma_aelyra": ("Alma de Aelyra", "Soul of Aelyra"),
    "item.moonlight_cielo.corona_equilibrio": ("Corona del Equilibrio", "Crown of Balance"),
    "item.moonlight_cielo.lunaris": ("Lunaris", "Lunaris"),
    "item.moonlight_cielo.arco_plenilunio": ("Arco del Plenilunio", "Full Moon Bow"),
    "item.moonlight_cielo.flecha_celestial": ("Flecha celestial", "Celestial Arrow"),
    "item.moonlight_cielo.casco_luz_eterna": ("Casco de la Luz Eterna", "Eternal Light Helmet"),
    "item.moonlight_cielo.pechera_luz_eterna": ("Pechera de la Luz Eterna", "Eternal Light Chestplate"),
    "item.moonlight_cielo.pantalones_luz_eterna": ("Pantalones de la Luz Eterna", "Eternal Light Leggings"),
    "item.moonlight_cielo.botas_luz_eterna": ("Botas de la Luz Eterna", "Eternal Light Boots"),
    "item.moonlight_cielo.alas_aelyra": ("Alas de Aelyra", "Wings of Aelyra"),
    "item.moonlight_cielo.halo_luz_eterna": ("Halo de la Luz Eterna", "Eternal Light Halo"),
    "block.moonlight_cielo.pedestal_luz_eterna": ("Pedestal de la Luz Eterna", "Eternal Light Pedestal"),
    "block.moonlight_cielo.pedestal_sombras": ("Pedestal de las Sombras", "Pedestal of Shadows"),
    "detalle.moonlight_cielo.alma_aelyra": ('En la herrería, elige entre Lunaris y el Arco del Plenilunio.', 'At a smithing table, choose Lunaris or the Full Moon Bow.'),
    "detalle.moonlight_cielo.corona_equilibrio": ('La luz de Aelyra y la sombra de Vaelkor. El agua guarda un secreto.', 'Aelyra’s light and Vaelkor’s shadow. The water holds a secret.'),
    "block.moonlight_cielo.trofeo_aelyra": ("Trofeo de Aelyra", "Aelyra Trophy"),
    "detalle.moonlight_cielo.plenilunio": ('Las flechas de este arco infligen un %s%% más de daño.', 'Arrows fired from this bow deal %s%% more damage.'),
    "menu.moonlight_cielo.ranura_corona": ("Corona", "Crown"),
    "libro.moonlight_cielo.noche": ("Noche %s", "Night %s"),
    "libro.moonlight_cielo.gema_callada": ("Todavía no la escuchas", "You have yet to hear it"),
    "detalle.moonlight_cielo.alas_aelyra": ('Alas ceremoniales. El vuelo depende de tus élitros.', 'Ceremonial wings. You still need elytra to glide.'),
    "detalle.moonlight_cielo.cosmetico": ('Usa el objeto o pulsa K para equiparlo junto a tu armadura.', 'Use this item or press K to wear it alongside your armor.'),
    "item.moonlight_cielo.lingote_divino": ("Oro divino", "Divine Gold"),
    "detalle.moonlight_cielo.lingote_divino": ('Recibes dos por cada victoria sobre Aelyra.', 'Earn two for each victory over Aelyra.'),
    "menu.moonlight_cielo.cosmeticos": ("Alas, halo y corona", "Wings, Halo and Crown"),
    "menu.moonlight_cielo.ranura_alas": ("Alas", "Wings"),
    "menu.moonlight_cielo.ranura_halo": ("Halo", "Halo"),
    "menu.moonlight_cielo.solo_lucen": ('Ranuras de alas, halo y corona', 'Wing, halo and crown slots'),
    "menu.moonlight_cielo.vacia": ("Ranura vacía", "Empty slot"),
    "key.moonlight_cielo.cosmeticos": ("MoonLight: alas, halo y corona", "MoonLight: Wings, Halo and Crown"),
    "detalle.moonlight_cielo.halo_luz_eterna": ('Un aro de luz sobre la frente. Solo ornamental.', 'A ring of light above your brow. Cosmetic only.'),
    "mensaje.moonlight_cielo.aelyra_amparo": ("Una luz ampara a Aelyra: nada la hiere hasta que lleguen sus serafines", "A light shields Aelyra: nothing can hurt her until her seraphs arrive"),
    "mensaje.moonlight_cielo.aelyra_serafines_vuelven": ("Los serafines le devuelven su luz a Aelyra", "The seraphs return their light to Aelyra"),
    "mensaje.moonlight_cielo.aelyra_vencida": ("Aelyra cayó", "Aelyra has fallen"),
    "mensaje.moonlight_cielo.aelyra_se_va": ("Aelyra se desvanece", "Aelyra fades away"),
    "mensaje.moonlight_cielo.aelyra_ya_esta": ("Ya hay una pelea con Aelyra. Termínala con /moonlight aelyra fin", "There is already a fight with Aelyra. End it with /moonlight aelyra fin"),
    "mensaje.moonlight_cielo.aelyra_no_esta": ("No hay ninguna pelea con Aelyra. Empieza con /moonlight aelyra probar", "There is no fight with Aelyra. Start one with /moonlight aelyra probar"),
    "mensaje.moonlight_cielo.aelyra_arena_ocupada": ("No se pudo armar la arena: hay algo construido en ese lugar, o el mundo está en pacífico", "Could not build the arena: something is already there, or the world is on Peaceful"),
    "mensaje.moonlight_cielo.aelyra_no_cabe": ("Aquí no puede aparecer: busca un lugar abierto y parejo, y que no esté en pacífico", "She cannot appear here: find open, level ground, and not on Peaceful"),
    "entity.moonlight_cielo.eclipse": ("El Eclipse", "The Eclipse"),
    "entity.moonlight_cielo.eclipse_sol": ("El Sol del Eclipse", "The Eclipse's Sun"),
    "entity.moonlight_cielo.eclipse_luna": ("La Luna del Eclipse", "The Eclipse's Moon"),
    "entity.moonlight_cielo.esquirla_luz": ("Esquirla de luz", "Shard of Light"),
    "mensaje.moonlight_cielo.portal_aqui_no": ("El portal solo se abre en el mundo normal", "The portal only opens in the Overworld"),
    "mensaje.moonlight_cielo.portal_incompleto": ("Faltan piezas: van 12 marcos alrededor de un hueco de 3 por 3", "Incomplete: 12 frames around a 3 by 3 gap"),
    "mensaje.moonlight_cielo.portal_faltan": ("Lleva fragmentos de 3 cometas distintos. Tienes de %s", "Carry fragments from 3 different comets. You have %s"),
    "mensaje.moonlight_cielo.altar_pide": ("El altar pide un bloque lunar", "The altar asks for a lunar block"),
    "mensaje.moonlight_cielo.altar_aqui_no": ("Aquí no responde", "It does not answer here"),
    "mensaje.moonlight_cielo.altar_pacifico": ("En dificultad pacífica no viene", "It will not come on Peaceful"),
    "mensaje.moonlight_cielo.altar_enciende": ("Las estrellas se apagan", "The stars go out"),
    "mensaje.moonlight_cielo.altar_ya_esta": ("El Eclipse ya está aquí", "The Eclipse is already here"),
    "mensaje.moonlight_cielo.eclipse_escudo": ("Nada lo toca. Enciende los faroles: %s de 4", "Nothing touches it. Light the lanterns: %s of 4"),
    "mensaje.moonlight_cielo.eclipse_fase1": ("El Eclipse se parte en dos: salta la onda", "The Eclipse splits in two: jump the wave"),
    "mensaje.moonlight_cielo.eclipse_fase2": ("Un sol y una luna: es la última fase", "A sun and a moon: final phase"),
    "mensaje.moonlight_cielo.eclipse_agotado": ("Este ya no aguanta más. Pégale al otro", "This one is spent. Strike the other"),
    "mensaje.moonlight_cielo.eclipse_queda1": ("Queda la otra mitad", "The other half remains"),
    "mensaje.moonlight_cielo.eclipse_queda2": ("La Luna se apagó. Queda el Sol", "The Moon went dark. The Sun remains"),
    "mensaje.moonlight_cielo.eclipse_queda3": ("El Sol se apagó. Queda la Luna", "The Sun went dark. The Moon remains"),
    "mensaje.moonlight_cielo.eclipse_vencido": ("El Eclipse cayó. Las estrellas vuelven a encenderse.", "The Eclipse has fallen. The stars shine again."),
    "entity.moonlight_cielo.medusa_estelar": ("Medusa estelar", "Star Jellyfish"),
    "entity.moonlight_cielo.zorro_lunar": ("Zorro lunar", "Moon Fox"),
    "entity.moonlight_cielo.sombra": ("Sombra", "Shade"),
    "item.moonlight_cielo.huevo_medusa_estelar": ("Huevo de medusa estelar", "Star Jellyfish Spawn Egg"),
    "item.moonlight_cielo.huevo_zorro_lunar": ("Huevo de zorro lunar", "Moon Fox Spawn Egg"),
    "item.moonlight_cielo.huevo_sombra": ("Huevo de sombra", "Shade Spawn Egg"),
    "detalle.moonlight_cielo.luna": ('Bonificación lunar al daño y la velocidad de minado: %s%%', 'Lunar bonus to damage and mining speed: %s%%'),
    "detalle.moonlight_cielo.armadura": ("Completa, la luna quita %s%% del daño", "Full set: the moon removes %s%% of damage"),
    "detalle.moonlight_cielo.cometa": ("Del cometa n.º %s", "From comet #%s"),
    "mensaje.moonlight_cielo.dejar_de_mirar": ("Agáchate para dejar de mirar", "Sneak to stop looking"),
    "mensaje.moonlight_cielo.noche": ("Noche %s de %s del cometa", "Comet night %s of %s"),
    "mensaje.moonlight_cielo.esta_noche": ("Esta noche el cometa se parte. Mira al cielo.", "Tonight the comet breaks apart. Look up."),
    "mensaje.moonlight_cielo.sin_cielo": ("El telescopio necesita cielo abierto", "The telescope needs open sky"),
    "mensaje.moonlight_cielo.de_dia": ("Espera a que anochezca", "Wait for nightfall"),
    "mensaje.moonlight_cielo.nublado": ("Está nublado", "It is cloudy"),
    "mensaje.moonlight_cielo.hilo_propuesto": ("Le ofreciste tu hilo a %s", "You offered your thread to %s"),
    "mensaje.moonlight_cielo.hilo_te_proponen": ("%s quiere unirse a ti con el hilo rojo.", "%s wants to tie the red thread with you."),
    "mensaje.moonlight_cielo.hilo_aceptar": ("[Aceptar]", "[Accept]"),
    "mensaje.moonlight_cielo.hilo_sin_propuesta": ("Nadie te ha ofrecido un hilo", "No one has offered you a thread"),
    "mensaje.moonlight_cielo.hilo_unido": ("El hilo te une con %s", "The thread ties you to %s"),
    "mensaje.moonlight_cielo.hilo_cortado": ("El hilo se cortó", "The thread was cut"),
    "mensaje.moonlight_cielo.hilo_suelto": ("El hilo no lleva a nadie. Úsalo sobre otra persona.", "The thread leads to no one. Use it on someone."),
    "mensaje.moonlight_cielo.hilo_ausente": ("El hilo está quieto: no está en el mundo", "The thread is still: they are not here"),
    "mensaje.moonlight_cielo.hilo_otro_mundo": ("%s está en otra dimensión", "%s is in another dimension"),
    "mensaje.moonlight_cielo.hilo_rumbo": ("%s está a %s bloques, hacia el %s", "%s is %s blocks away, to the %s"),
    "mensaje.moonlight_cielo.hilo_de_dia": ("El hilo solo lleva de noche", "The thread only pulls at night"),
    "mensaje.moonlight_cielo.hilo_ya_viajo": ("El hilo ya te llevó esta noche", "The thread already took you tonight"),
    "mensaje.moonlight_cielo.hilo_ahora_no": ("Ahora no se puede", "Not right now"),
    "pantalla.moonlight_cielo.titulo": ("Observatorio", "Observatory"),
    "pantalla.moonlight_cielo.mia": ("Mi constelación", "My constellation"),
    "pantalla.moonlight_cielo.acercar": ("Mirar de cerca", "Look closer"),
    "pantalla.moonlight_cielo.borrar": ("Borrar", "Clear"),
    "pantalla.moonlight_cielo.guardar": ("Guardar", "Save"),
    "pantalla.moonlight_cielo.por_descubrir": ("Se descubre una por noche", "One is discovered each night"),
    "pantalla.moonlight_cielo.descubriste": ("¡Descubriste una! Tócala para activarla", "New one found! Click it to activate"),
    "pantalla.moonlight_cielo.activar": ("Tócala otra vez para activarla o soltarla", "Click again to toggle it"),
    "pantalla.moonlight_cielo.dibuja": ("%s de %s estrellas. Clic derecho quita una", "%s of %s stars. Right click removes one"),
    "constelacion.moonlight_cielo.liebre": ("La Liebre", "The Hare"),
    "constelacion.moonlight_cielo.liebre.poder": ("De noche saltas más alto", "Jump higher at night"),
    "constelacion.moonlight_cielo.buho": ("El Búho", "The Owl"),
    "constelacion.moonlight_cielo.buho.poder": ("Ves en la oscuridad", "See in the dark at night"),
    "constelacion.moonlight_cielo.ciervo": ("El Ciervo", "The Stag"),
    "constelacion.moonlight_cielo.ciervo.poder": ("De noche corres más rápido", "Run faster at night"),
    **{f"rumbo.moonlight_cielo.{e}": (e, i) for e, i in (("norte", "north"), ("noreste", "northeast"), ("este", "east"), ("sureste", "southeast"),
        ("sur", "south"), ("suroeste", "southwest"), ("oeste", "west"), ("noroeste", "northwest"))},
}

# El libro: los textos van aparte, y tienen que calzar con los capítulos de Entrada.java
sys.path.insert(0, str(Path(__file__).parent))
from libro_textos import ENTRADAS, SECCIONES
codigo = (R.parent / "java/moonlight/cielo/libro/Entrada.java").read_text(encoding="utf-8")
en_codigo = {n.lower() for n in re.findall(r"^    ([A-Z_0-9]+)\(Seccion", codigo, re.M)}
assert en_codigo == set(ENTRADAS), f"el libro no calza: {en_codigo ^ set(ENTRADAS)}"
for n, (es, sobre, en, about) in SECCIONES.items(): T[f"libro.{ID}.seccion.{n}"], T[f"libro.{ID}.seccion.{n}.sobre"] = (es, en), (sobre, about)
for n, (es, texto, en, text) in ENTRADAS.items(): T[f"libro.{ID}.{n}"], T[f"libro.{ID}.{n}.texto"] = (es, en), (texto, text)
T.update({f"libro.{ID}.indice": ("Índice", "Contents"), f"libro.{ID}.volver": ("Volver", "Back"), f"libro.{ID}.perdida": ("Hoja perdida", "Lost page"),
    f"libro.{ID}.hojas": ("%s de %s hojas", "%s of %s pages"),
    f"item.{ID}.libro_moonlight": ("Libro MoonLight", "MoonLight Book"), f"item.{ID}.hoja_lunar": ("Hoja lunar", "Moon Page"),
    f"block.{ID}.atril_lunar": ("Atril lunar", "Moon Lectern"),
    f"detalle.{ID}.libro": ("Úsalo para leer", "Use to read"), f"detalle.{ID}.hoja": ("Agrégala en el atril de un castillo de la luna", "Add it at the lectern of a moon castle"),
    f"mensaje.{ID}.atril_devuelve": ("El atril te entrega un libro", "The lectern hands you a book"),
    f"mensaje.{ID}.atril_completo": ("El libro está completo", "The book is complete"),
    f"mensaje.{ID}.atril_faltan": ("Trae hojas lunares: están en los cofres de esta dimensión. Llevas %s de %s", "Bring moon pages: they are in this dimension's chests. You have %s of %s"),
    f"mensaje.{ID}.atril_nueva": ("Capítulo nuevo: %s (%s de %s)", "New chapter: %s (%s of %s)")})

# Sonidos
SONIDOS = {"rey": ("Suena el cuerno del rey", "The king's horn sounds"), "tajo": ("Un tajo corta el aire", "A slash cuts the air"), "grieta": ("El cielo se rompe", "The sky shatters"), "vigia": ("Dispara el vigía", "Sentinel fires"), "caida": ("Cae un fragmento", "Fragment falls"), "descubrir": ("Se descubre una constelación", "Constellation found"),
    "hilo": ("El hilo vibra", "Thread hums"), "farol": ("Se enciende una estrella", "A star is lit"), "medusa": ("La medusa canta", "Jellyfish sings"),
    "zorro": ("El zorro lunar ladra", "Moon fox yips"), "sombra": ("La sombra susurra", "Shade whispers"), "portal": ("El portal resuena", "Portal resonates"),
    "eclipse": ("El Eclipse gruñe", "Eclipse rumbles"), "rayo": ("Cae un rayo de luna", "Moonbeam strikes"), "eclipse_cae": ("El Eclipse cae", "Eclipse falls")}
T["guardia.moonlight_cielo.capitan"] = ("Capitán de la Luna", "Moon Captain")
SONIDOS.update({'desenvainar': ('El rey desenvaina', 'King draws sword'), 'carga': ('El rey prepara su embestida', 'King prepares to charge'), 'fractura': ('La corona se agrieta', 'Crown cracks'), 'corona': ('Cae la corona', 'Crown falls'), 'boveda': ('Resuena la bóveda', 'Vault echoes'), 'vigilia': ('Doblan las campanas', 'Bells toll'), 'paso': ('Pisa la guardia lunar', 'Moon guard steps'), 'coro': ('Susurra el trono', 'Throne whispers')})
for n,(es,en) in PALACIO.items():
    T[f"block.{ID}.{n}"] = (es,en)
    if n in GRADAS: T[f"block.{ID}.{n}_escalera"] = ("Escaleras de "+es.lower(),en+" Stairs")
SONIDOS.update({
    "eclipse_debil": ('Eclipse queda vulnerable', 'Eclipse becomes vulnerable'),
    "eclipse_onda": ('Eclipse libera una onda', 'Eclipse releases a shock wave'),
    "sol_carga": ('El Sol forma esquirlas', 'Sun forms shards'),
    "sol_disparo": ('El Sol lanza esquirlas', 'Sun launches shards'),
    "luna_carga": ('La Luna carga su rayo', 'Moon charges its beam'),
    "luna_fija": ('La Luna fija el objetivo', 'Moon locks on'),
    "luna_haz": ('La Luna dispara el rayo', 'Moon fires its beam'),
    "medusa": ('Burbujea la medusa', 'Jellyfish bubbles'),
    "rayo": ('Estalla una descarga', 'Energy crackles'),
    "caida": ('Impacta un meteorito', 'Meteorite impacts'),
    "meteorito_lejos": ('Ruido de un meteorito lejano', 'Meteorite roars in the distance'),
    "meteorito_cerca": ('Se aproxima un meteorito', 'Meteorite approaches'),
    "meteorito_intercepto": ('Se desintegra un meteorito en el aire', 'Meteorite shatters in the air'),
})
SONIDOS["rey_arise"] = 'Moon King: ¡Surjan!', 'Moon King: ARISE!'
SONIDOS.update({
    "altar_despertar": ('La corona despierta', 'Crown awakens'),
    "altar_carga": ('El altar reúne energía', 'Altar gathers energy'),
    "altar_apertura": ('Se abre el paso al santuario', 'Passage to the sanctuary opens'),
    "altar_entrada": ('Cruzas el umbral lunar', 'You cross the lunar threshold'),
    "altar_cierre": ('Se sella el altar', 'Altar seals shut'),
})
SONIDOS.update({
    "aelyra_aparicion": ('Aelyra despliega las alas', 'Aelyra unfurls her wings'),
    "aelyra_aviso": ('Aelyra prepara el tajo', 'Aelyra prepares a slash'),
    "aelyra_tajo": ('Aelyra lanza el tajo creciente', 'Aelyra unleashes a crescent slash'),
    "aelyra_fase": ('Aelyra cambia de fase', 'Aelyra changes phase'),
    "aelyra_caida": ('Aelyra cae', 'Aelyra falls'),
})
SONIDOS.update({
    "aelyra_lluvia_tensa": ('Aelyra tensa el arco', 'Aelyra draws her bow'),
    "aelyra_lluvia": ('Aelyra suelta la cuerda', 'Aelyra releases the bowstring'),
    "aelyra_lluvia_golpe": ('Cae una lluvia de flechas', 'Arrows rain down'),
    "aelyra_gravedad": ('Aelyra concentra la gravedad', 'Aelyra gathers gravity'),
    "aelyra_gravedad_tira": ('La gravedad atrae', 'Gravity pulls inward'),
    "aelyra_gravedad_golpe": ('Estalla la gravedad', 'Gravity erupts'),
    "aelyra_plumas": ('Aelyra agita las alas', 'Aelyra beats her wings'),
    "aelyra_plumas_salen": ('Ráfaga de plumas', 'Feathers rush past'),
    "aelyra_danza": ('Aelyra desenvaina las dagas', 'Aelyra draws her daggers'),
    "aelyra_danza_corte": ('Las dagas cortan el aire', 'Daggers slice through the air'),
    "aelyra_danza_giro": ('Aelyra gira con las dagas', 'Aelyra spins with her daggers'),
    "aelyra_descend": ('Aelyra ordena «¡Desciendan!» · Meteoritos', 'Aelyra commands “Descend!” · Meteors'),
    "aelyra_meteorito_golpe": ('Chocan los meteoritos', 'Meteors crash'),
    "aelyra_serafines": ('Aelyra invoca serafines', 'Aelyra summons seraphs'),
    "aelyra_serafines_llegan": ('Aparece un serafín', 'A seraph appears'),
    "aelyra_amparo": ('Se cierra el amparo de Aelyra', 'Aelyra’s shield closes'),
    "aelyra_amparo_golpe": ('El amparo bloquea un golpe', 'Shield blocks a hit'),
    "serafines_vuelven": ('Los serafines se vuelven luz', 'Seraphim turn to light'),
    "aelyra_energia": ('Aelyra absorbe la luz', 'Aelyra absorbs the light'),
    "serafin_carga": ('Un serafín carga su rayo', 'A seraph charges its beam'),
    "serafin_rayo": ('El serafín dispara un rayo', 'Seraph fires a beam'),
    "serafin_cae": ('Se desvanece un serafín', 'A seraph fades away'),
    "aelyra_vulnerable": ('¡Aelyra es vulnerable!', 'Aelyra is vulnerable!'),
    "aelyra_reflejo": ('Un reflejo surge del agua', 'A reflection rises from the water'),
    "reflejo_surge": ('Surge un doble de agua', 'A water double emerges'),
    "reflejo_levanta": ('El reflejo levanta su arma', 'Reflection raises its weapon'),
    "reflejo_golpe": ('Golpe de agua', 'Water strikes'),
    "reflejo_deshace": ('El reflejo vuelve al agua', 'Reflection dissolves into water'),
})
# Lo que dice Aelyra
SONIDOS.update({
    "aelyra_voz_alma": ('Aelyra · Llevas el alma de Vaelkor.', "Aelyra · You carry Vaelkor's soul."),
    "aelyra_voz_desafio": ('Aelyra · Entonces, enfréntate a mí.', 'Aelyra · Then face me.'),
    "aelyra_voz_serafines": ('Aelyra · ¡Serafines, a mi lado!', 'Aelyra · Seraphim, to my side!'),
    "aelyra_voz_reflejo": ('Aelyra · Que las aguas recuerden.', 'Aelyra · Let the waters remember.'),
    "aelyra_voz_juicio": ('Aelyra · Soy la última luz que verás.', 'Aelyra · I am the last light you will see.'),
    "aelyra_voz_regreso": ('Aelyra · Una estrella aún brilla.', 'Aelyra · One star still burns.'),
    "aelyra_voz_vaelkor": ('Aelyra · ¿Vaelkor?', 'Aelyra · Vaelkor?'),
    "aelyra_voz_promesa": ('Aelyra · Cumpliste tu promesa.', 'Aelyra · You kept your promise.'),
    "aelyra_voz_esperanza": ('Aelyra · Nunca perdí la esperanza.', 'Aelyra · I never lost hope.'),
})
# Fase III. Los quince eventos tienen audio propio.
SONIDOS.update({
    "aelyra_juicio_aviso": ('Una estrella se asoma: busca la sombra de un pilar', 'A star rises: find a pillar’s shade'),
    "aelyra_juicio_ultimo": ('La luz está por caer', 'The light is about to fall'),
    "aelyra_juicio_luz": ('La luz del juicio barre el santuario', 'The light of judgment sweeps the sanctuary'),
    "aelyra_prision_aviso": ('Se dibuja una jaula en el piso', 'A cage is drawn on the floor'),
    "aelyra_prision_cierra": ('Se cierra una Prisión Lunar', 'A Lunar Prison closes'),
    "aelyra_prision_gira": ('Las barras de la jaula giran', 'The cage’s bars turn'),
    "aelyra_prision_golpe": ('Golpe al cerrojo lunar', 'The lunar lock is struck'),
    "aelyra_prision_abre": ('Alguien sale de la Prisión Lunar', 'Someone escapes the Lunar Prison'),
    "aelyra_prision_estalla": ('Estalla la Prisión Lunar', 'The Lunar Prison bursts'),
    "aelyra_orbitas_aviso": ('Aparecen cuerpos celestes alrededor de Aelyra', 'Celestial bodies appear around Aelyra'),
    "aelyra_orbitas_parte": ('Los cuerpos celestes empiezan a girar', 'The celestial bodies start to orbit'),
    "aelyra_orbitas_gira": ('Giran los cuerpos celestes', 'Celestial bodies orbit'),
    "aelyra_orbitas_cambia": ('Las órbitas están por cambiar', 'The orbits are about to shift'),
    "aelyra_orbitas_golpe": ('Golpea un cuerpo celeste', 'A celestial body strikes'),
    "aelyra_orbitas_termina": ('Los cuerpos celestes se apagan', 'The celestial bodies fade'),
})
# Fase IV y desenlace
SONIDOS.update({
    "aelyra_barrera_resiste": ('La barrera resiste', 'Barrier holds'),
    "aelyra_barrera_teje": ('Se teje la barrera', 'Barrier forms'),
    "aelyra_eclipse_aspira": ('El eclipse absorbe la luz', 'Eclipse draws in light'),
    "aelyra_escudo_ancla": ('Escudos se clavan en el suelo', 'Shields plant into the ground'),
    "aelyra_gema_apaga_1": ('Una gema se apaga', 'A gem fades'),
    "aelyra_gema_apaga_2": ('Una gema se apaga', 'A gem fades'),
    "aelyra_gema_apaga_3": ('Una gema se apaga', 'A gem fades'),
    "aelyra_guardia_emerge": ('Surge la guardia', 'The guard rises'),
    "aelyra_luz_contra_escudos": ('La luz golpea los escudos', 'Light strikes the shields'),
    "aelyra_onda_soberano": ('Se expande la sombra del soberano', "The sovereign's shadow spreads"),
    "aelyra_regreso_desciende": ('Desciende Regreso', 'Return descends'),
    "aelyra_rodillas_marmol": ('Aelyra cae de rodillas', 'Aelyra falls to her knees'),
    "aelyra_sello_fractura_1": ('Se rompe el primer sello', 'First seal breaks'),
    "aelyra_sello_fractura_2": ('Se rompe el segundo sello', 'Second seal breaks'),
    "aelyra_sello_fractura_3": ('Se rompe el tercer sello', 'Third seal breaks'),
    "aelyra_sello_fractura_4": ('Se rompe el cuarto sello', 'Fourth seal breaks'),
    "aelyra_sombra_extiende": ('Una sombra se extiende', 'A shadow stretches'),
    "aelyra_sombra_marmol": ('La sombra recorre el mármol', 'Shadow crosses the marble'),
    "aelyra_supernova_concentra": ('Se concentra la supernova', 'Supernova charges'),
    "aelyra_supernova_pulso": ('Estalla la supernova', 'Supernova erupts'),
    "aelyra_aliento": ('Aelyra recupera el aliento', 'Aelyra catches her breath'),
    "aelyra_suspiro": ('Aelyra exhala', 'Aelyra exhales'),
    "aelyra_repliegue": ('Las alas de Aelyra se repliegan', "Aelyra's wings fold"),
    "aelyra_desvanecer": ('Se desvanece la luz de las plumas', 'Feather light fades'),
    "aelyra_gema_verdad": ('Resuena Verdad', 'Truth resonates'),
    "aelyra_gema_justicia": ('Resuena Justicia', 'Justice resonates'),
    "aelyra_gema_guia": ('Resuena Guía', 'Guidance resonates'),
    "aelyra_gema_valor": ('Resuena Valor', 'Courage resonates'),
    "aelyra_gema_vida": ('Resuena Vida', 'Life resonates'),
    "aelyra_gema_amor": ('Resuena Amor', 'Love resonates'),
    "aelyra_gema_memoria": ('Resuena Memoria', 'Memory resonates'),
    "aelyra_gema_esperanza": ('Resuena Esperanza', 'Hope resonates'),
    "aelyra_gema_secreto": ('Resuena Secreto', 'Secrecy resonates'),
    "aelyra_gema_perdon": ('Resuena Perdón', 'Forgiveness resonates'),
    "aelyra_gema_libertad": ('Resuena Libertad', 'Freedom resonates'),
    "aelyra_gema_refugio": ('Resuena Refugio', 'Shelter resonates'),
    "aelyra_gema_descanso": ('Resuena Descanso', 'Rest resonates'),
    "aelyra_gema_duelo": ('Resuena Duelo', 'Grief resonates'),
    "aelyra_gema_olvido": ('Resuena Olvido', 'Forgetting resonates'),
    "aelyra_gema_regreso": ('Resuena Regreso', 'Return resonates'),
    "aelyra_patio_sereno": ('Brisa sobre el agua', 'Breeze over water'),
    "aelyra_inscripcion": ('Se ilumina el grabado', 'The engraving lights up'),
    "aelyra_espejo": ('El agua cubre el mármol', 'Water spreads over marble'),
    "aelyra_nueve_rebotes": ('Una piedra rebota nueve veces', 'A stone skips nine times'),
    "aelyra_union_gemas": ('Resuenan las dos gemas', 'Two gems resonate'),
    "aelyra_corona_encaja": ('La corona encaja', 'Crown settles into place'),
    "aelyra_corona_portador": ('La corona reconoce al portador', 'The crown recognizes its bearer'),
    "aelyra_guardia_disuelve": ('Los caballeros se desvanecen', 'The knights fade away'),
})
T.update({'libro.moonlight_cielo.juramento.titulo': ('El último juramento', 'The Last Oath'), 'libro.moonlight_cielo.juramento.izq': ('Vaelkor contó siete.\nAelyra contó ocho.\n\nAl noveno rebote,\nlos dos perdieron\nla cuenta.\n\nSe estaban riendo.', 'Vaelkor counted 7.\nAelyra counted 8.\n\nOn the ninth skip,\nthey both lost count.\n\nThey were laughing.'), 'libro.moonlight_cielo.juramento.sombra': ('«Mi sombra…»', '“My shadow…”'), 'libro.moonlight_cielo.juramento.luz': ('«Y mi luz…»', '“And my light…”'), 'libro.moonlight_cielo.juramento.ambos': ('«Son tuyas».', '“Are yours.”'), 'libro.moonlight_cielo.juramento.der': ('Te dejé un espacio\nen el margen.\n\nAl abrir el libro,\nvi que ya habían\nescrito tu nombre.', 'I left you room\nin the margin.\n\nWhen I opened the\nbook, they had\nalready written\nyour name.'), 'libro.moonlight_cielo.juramento.fin': ('Reconocí ambas letras.', 'In two different hands.')})
T.update({'libro.moonlight_cielo.farol_apagado': ('El farol apagado', 'The Unlit Lantern'), 'libro.moonlight_cielo.farol_apagado.izq': ('La primera vez que\nvi una mano en el\nmuro, llamé a la\nguardia.\n\nEl rey bajó el\nfarol. La mano\ndesapareció.', 'The first time I\nsaw a hand on the\nwall, I called the\nguards.\n\nThe king lowered\nhis lantern. The\nhand was gone.'), 'libro.moonlight_cielo.farol_apagado.der': ('«¿Llegó?», me dijo.\n\nAl otro lado del\nagua se apagó una\nlámpara. Una a una,\nlas luciérnagas\ndibujaron la orilla.\n\n«Sí, majestad».\n\nDesde entonces,\nantes de llamar a\nla guardia, yo\ntambién saludaba.', '“Is she here?”\n\nAcross the water,\na lamp went out.\nOne by one, the\nfireflies traced\nthe shore.\n\n“Yes, Your Majesty.”\n\nAfter that, before\nI called the guards,\nI always waved\nback.'), 'libro.moonlight_cielo.cuentas_del_rey': ('Las cuentas del rey', 'The King’s Tally'), 'libro.moonlight_cielo.cuentas_del_rey.izq': ('Siete muescas de\nun lado. Ocho del\notro.\n\nEn la lista de\ngastos del rey\nfiguraban dieciséis\nmuescas de oro.', 'Seven notches on\none side. Eight on\nthe other.\n\nThe king had paid\nthe goldsmith for\nsixteen.'), 'libro.moonlight_cielo.cuentas_del_rey.der': ('Le llevé las cuentas\nal orfebre.\n\n«Me debes una».\n\nAbrió el cajón y\nme dio un cincel\nenvuelto en un\npaño. Dentro había\nuna nota del rey.\n\n«La última le toca\na quien consiga\nnueve».', 'I took the bill to\nthe goldsmith.\n\n“You owe me one.”\n\nHe opened a drawer\nand handed me a\nchisel wrapped in\ncloth. Inside was a\nnote from the king.\n\n“Leave the last one\nfor whoever gets\nto nine.”')})
SONIDOS["ee_juramento"] = ("Vaelkor y Aelyra · Mi sombra y mi luz son tuyas", "Vaelkor and Aelyra · My shadow and my light are yours")
SONIDOS.update({'ee_reflejo': ('El agua revela el juramento', 'Water reveals the oath'), 'ee_velo': ('El velo detiene una flecha', 'The veil deflects a projectile'), 'ee_guardia': ('La guardia responde', 'The guard strikes back'), 'ee_union': ('Se unen los soberanos', 'The sovereigns unite'), 'ee_amparo': ('Se despliegan seis alas', 'Six wings unfurl'), 'ee_deuda': ('La sombra devuelve el golpe', 'Shadow strikes back'), 'ee_tregua': ('La luz cierra la herida', 'Light heals the wound')})
T.update({'key.moonlight_cielo.ee_luz': ('Velo del alba', 'Dawn Veil'), 'key.moonlight_cielo.ee_sombra': ('Guardia del ocaso', 'Dusk Guard'), 'key.moonlight_cielo.ee_union': ('Unión', 'Union'), 'ee.moonlight_cielo.secreto': ('La corona despierta. Alterna el Velo del alba [%s], contra lo que vuela, y la Guardia del ocaso [%s], contra lo que golpea. Con tres marcas, detén un golpe con la Unión [%s] y Lunaris o el Arco del Plenilunio en la mano.', 'The crown awakens. Alternate the Dawn Veil [%s], against what flies, and the Dusk Guard [%s], against what strikes. At three marks, stop a blow with Union [%s] while holding Lunaris or the Full Moon Bow.'),
    'ee.moonlight_cielo.elige': ('Golpea y la sombra cobra la deuda. Espera y la luz cierra la herida', 'Strike and shadow collects the debt. Wait and light closes the wound')})
VARIANTES = {"paso": 3, "tajo": 2, "zorro": 2}
pon(A / "sounds.json", {n: {"subtitle": f"subtitulo.{ID}.{n}",
    "sounds": [m(n)] + [m(f"{n}_{i}") for i in range(2, VARIANTES.get(n, 1)+1)]} for n in SONIDOS})
for n, texto in SONIDOS.items(): T[f"subtitulo.{ID}.{n}"] = texto

# El daño de la fase III que ningún escudo para
pon(D / "damage_type/resplandor.json", {"message_id": f"{ID}.resplandor", "scaling": "when_caused_by_living_non_player", "exhaustion": 0.1})
pon(D.parent / "minecraft/tags/damage_type/bypasses_shield.json", {"values": [m("resplandor")]})
T[f"death.attack.{ID}.resplandor"] = ("La luz de %2$s alcanzó a %1$s", "%1$s was judged by the light of %2$s")

# Lo que se dijeron en las ocho noches: ocho promesas de Aelyra y ocho respuestas de Vaelkor. El español es de ChatGPT
T.update({
    "gema.moonlight_cielo.verdad": ('Verdad', 'Truth'),
    "gema.moonlight_cielo.verdad.texto": ('Te diré la verdad, aunque nos sorprenda el alba.', 'I’ll tell you the truth, even if it takes until dawn.'),
    "gema.moonlight_cielo.justicia": ('Justicia', 'Justice'),
    "gema.moonlight_cielo.justicia.texto": ('Antes de juzgar, escucharé a quien nadie escucha.', 'Before I judge, I’ll hear those no one listens to.'),
    "gema.moonlight_cielo.guia": ('Guía', 'Guidance'),
    "gema.moonlight_cielo.guia.texto": ('Dejaré una lámpara al final del camino.', 'I’ll leave a lamp burning at the end of the road.'),
    "gema.moonlight_cielo.valor": ('Valor', 'Courage'),
    "gema.moonlight_cielo.valor.texto": ('Saldré a buscarte aunque el cielo arda.', 'I’ll come for you even if the sky is on fire.'),
    "gema.moonlight_cielo.vida": ('Vida', 'Life'),
    "gema.moonlight_cielo.vida.texto": ('Donde hoy hay lanzas, plantaré un jardín.', 'I’ll plant a garden where the spears stand today.'),
    "gema.moonlight_cielo.amor": ('Amor', 'Love'),
    "gema.moonlight_cielo.amor.texto": ('Me aprenderé tu risa de memoria.', 'I’ll learn your laugh by heart.'),
    "gema.moonlight_cielo.memoria": ('Memoria', 'Memory'),
    "gema.moonlight_cielo.memoria.texto": ('Escribiré nuestros nombres donde los lean las mareas.', 'I’ll write our names where the tides can read them.'),
    "gema.moonlight_cielo.esperanza": ('Esperanza', 'Hope'),
    "gema.moonlight_cielo.esperanza.texto": ('Si nos separa la guerra, me quedará la esperanza.', 'If war parts us, I’ll still have hope.'),
    "gema.moonlight_cielo.secreto": ('Secreto', 'Secrecy'),
    "gema.moonlight_cielo.secreto.texto": ('Lo que me confíes, solo tú podrás contarlo.', 'What you tell me will be yours alone to share.'),
    "gema.moonlight_cielo.perdon": ('Perdón', 'Forgiveness'),
    "gema.moonlight_cielo.perdon.texto": ('Cuando pague su deuda, guárdale un sitio en la mesa.', 'Once their debt is paid, save them a seat at our table.'),
    "gema.moonlight_cielo.libertad": ('Libertad', 'Freedom'),
    "gema.moonlight_cielo.libertad.texto": ('Dejaré la puerta abierta para que elijas tu camino.', 'I’ll leave the door open. You choose which way to go.'),
    "gema.moonlight_cielo.refugio": ('Refugio', 'Shelter'),
    "gema.moonlight_cielo.refugio.texto": ('Cuando te canses de ser valiente, ven a descansar aquí.', 'When you tire of being brave, come rest here.'),
    "gema.moonlight_cielo.descanso": ('Descanso', 'Rest'),
    "gema.moonlight_cielo.descanso.texto": ('Y en invierno dejaré dormir las raíces.', 'And in winter, I’ll let the roots sleep.'),
    "gema.moonlight_cielo.duelo": ('Duelo', 'Grief'),
    "gema.moonlight_cielo.duelo.texto": ('Si olvidas mi risa, lloraremos hasta que vuelva.', 'If you forget my laugh, we’ll weep until it returns.'),
    "gema.moonlight_cielo.olvido": ('Olvido', 'Forgetting'),
    "gema.moonlight_cielo.olvido.texto": ('Que el agua se lleve lo que dijimos con rabia.', 'Let the water wash away the words we spoke in anger.'),
    "gema.moonlight_cielo.regreso": ('Regreso', 'Return'),
    "gema.moonlight_cielo.regreso.texto": ('Entonces yo prometo volver.', 'Then I promise to return.'),
})

# Logros
def logro(n, icono, titulo, texto, padre=None, pide=None, marco="task"):
    pide = pide or [icono]
    T[f"logro.{ID}.{n}"], T[f"logro.{ID}.{n}.texto"] = titulo, texto
    vista = {"icon": {"id": m(icono)}, "title": {"translate": f"logro.{ID}.{n}"}, "description": {"translate": f"logro.{ID}.{n}.texto"}, "frame": marco}
    if not padre: vista["background"] = m("textures/block/roca_cometa.png")
    pon(D / f"advancement/{n}.json", {**({"parent": m(padre)} if padre else {}), "display": vista,
        "criteria": {"tiene": {"trigger": mc("inventory_changed"), "conditions": {"items": [{"items": m(p)} for p in pide]}}}})
logro("raiz", "fragmento_cometa", ("La noche en que cayó el cielo", "The Night the Sky Fell"), ("Recoge un fragmento de cometa", "Pick up a comet fragment"))
logro("lingote", "lingote_lunar", ("Luz sólida", "Solid Light"), ("Fabrica un lingote lunar", "Craft a lunar ingot"), "raiz")
logro("armadura", "pechera_lunar", ("Vestido de luna", "Dressed in Moonlight"), ("Consigue la armadura lunar completa", "Get the full lunar armor"), "lingote", PLANOS[4:], "challenge")
logro("telescopio", "telescopio", ("Mira hacia arriba", "Look Up"), ("Fabrica un telescopio", "Craft a telescope"), "raiz")
logro("hilo", "hilo_rojo", ("Lo que nos une", "What Ties Us"), ("Fabrica un hilo rojo", "Craft a red thread"), "raiz")

def disparo(n, icono, titulo, texto, padre, criterio, marco="task"):
    logro(n, icono, titulo, texto, padre, marco=marco); donde = D / f"advancement/{n}.json"; dato = json.loads(donde.read_text(encoding="utf-8"))
    dato["criteria"] = {"logra": criterio}; pon(donde, dato)
logro("vigia", "vigia_estelar", ("Esta casa se respeta", "Not This House"), ("Fabrica un vigía estelar", "Craft a star sentinel"), "raiz")
disparo("mar", "marco_lunar", ("El Mar de la Luna", "The Sea of the Moon"), ("Cruza el portal con fragmentos de tres cometas", "Cross the portal with fragments of three comets"),
    "raiz", {"trigger": mc("changed_dimension"), "conditions": {"to": m("mar_lunar")}}, "goal")
logro("selenita", "pechera_selenita", ("Nacidos del mar", "Born of the Sea"), ("Consigue la armadura de selenita completa", "Get the full selenite armor"), "mar", SELENITA, "challenge")
logro("eclipse", "corazon_eclipse", ("Que vuelvan las estrellas", "Bring Back the Stars"), ("Vence al Eclipse", "Defeat the Eclipse"), "mar", marco="challenge")

disparo("castillo", "ladrillo_nocturno", ("Donde vive la noche", "Where Night Lives"), ("Encuentra un castillo de la luna", "Find a moon castle"), "mar",
    {"trigger": mc("location"), "conditions": {"player": [{"condition": mc("entity_properties"), "entity": "this", "predicate": {"location": {"structures": m("castillo")}}}]}})
logro("rey", "alma_rey", ("El rey ha caído", "The King Is Dead"), ("Vence al Moon King y toma su alma", "Defeat the Moon King and take his soul"), "castillo", marco="challenge")
logro("armadura_rey", "pechera_rey", ("Larga vida al rey", "Long Live the King"), ("Viste la armadura completa del Moon King", "Get the Moon King's full armor"), "rey", REY, "challenge")

disparo("libro", "libro_moonlight", ("Queda espacio en el margen", "Room in the Margin"), ("Completa el libro MoonLight", "Complete the MoonLight Book"), "castillo", {"trigger": mc("impossible")}, "challenge")
donde = D / "advancement/libro.json"; dato = json.loads(donde.read_text(encoding="utf-8")); dato["criteria"] = {"completo": dato["criteria"]["logra"]}; pon(donde, dato)

# La historia de Aelyra. Son secretos, no dan nada y los anota el servidor. Los íconos son de ChatGPT: no son objetos, así que los presta la hoja lunar
ICONOS = ["gema_15_regreso", "ultima_orden", "novena_noche", "farol_apagado", "cuentas_del_rey", "dieciseis", "soberana", "serafin", "equilibrio"]
hoja = json.loads((A / "models/item/hoja_lunar.json").read_text(encoding="utf-8"))
hoja["overrides"] = [{"predicate": {"custom_model_data": n + 1}, "model": m(f"item/logros/{i}")} for n, i in enumerate(ICONOS)]
pon(A / "models/item/hoja_lunar.json", hoja)
for i in ICONOS: pon(A / f"models/item/logros/{i}.json", {"parent": mc("item/generated"), "textures": {"layer0": m(f"item/logros/{i}")}})
def secreto(n, icono, titulo, texto, padre, marco="task"):
    disparo(n, "hoja_lunar", titulo, texto, padre, {"trigger": mc("impossible")}, marco)
    donde = D / f"advancement/{n}.json"; dato = json.loads(donde.read_text(encoding="utf-8"))
    dato["display"]["hidden"] = True
    dato["display"]["icon"]["components"] = {"minecraft:custom_model_data": ICONOS.index(icono) + 1}
    pon(donde, dato)
secreto("una_luz", "gema_15_regreso", ("Una luz sigue encendida", "One Light Remains"), ("Mira el cielo cuando solo queda Regreso", "Watch the sky when only Return is left"), "rey")
secreto("ultima_orden", "ultima_orden", ("La última orden", "The Last Order"), ("Vence a Aelyra", "Defeat Aelyra"), "una_luz", "challenge")
secreto("novena_noche", "novena_noche", ("La novena noche", "The Ninth Night"), ("Vuelve al santuario después de vencer", "Return to the sanctuary after your victory"), "ultima_orden")
secreto("farol_apagado", "farol_apagado", ("El farol apagado", "The Unlit Lantern"), ("Encuentra los tres grabados del santuario", "Find the sanctuary's three engravings"), "novena_noche")
secreto("cuentas_del_rey", "cuentas_del_rey", ("Las cuentas del rey", "The King's Tally"), ("Lanza la piedra en el estanque", "Skip the stone across the pool"), "farol_apagado")
secreto("cielo_compartido", "dieciseis", ("Un cielo compartido", "A Shared Sky"), ("Lee en el libro las dieciséis promesas y respuestas", "Read all sixteen promises and answers in the book"), "ultima_orden")

secreto("soberana", "soberana", ("La otra cara de la Luna", "The Other Face of the Moon"), ("Llega a la tercera fase de Aelyra en el santuario", "Reach Aelyra's third phase in the sanctuary"), "rey")
secreto("serafin", "serafin", ("Cuando callan las alas", "When Wings Fall Silent"), ("Derriba al último serafín antes de que vuelva a Aelyra", "Defeat the last seraph before it returns to Aelyra"), "rey")
secreto("equilibrio", "equilibrio", ("Dos voces, seis alas", "Two Voices, Six Wings"), ("Activa Eternal Eclipse con la Corona del Equilibrio", "Awaken Eternal Eclipse with the Crown of Balance"), "cuentas_del_rey", "challenge")

# El trofeo
pon(A / "models/item/trofeo_aelyra.json", {"parent": mc("item/generated"), "textures": {"layer0": m("item/trofeo_aelyra")}})
pon(A / "models/block/trofeo_aelyra.json", {"textures": {"particle": m("block/oro_divino")}})
pon(A / "blockstates/trofeo_aelyra.json", {"variants": {"": {"model": m("block/trofeo_aelyra")}}})
tabla("trofeo_aelyra", bolsa(cosa("trofeo_aelyra"), sobrevive))

generar_materiales(A,T,m,pon,tabla,bolsa,cosa,sobrevive)
T[f"block.{ID}.marmol_pulido_losa"] = ("Losa de mármol pulido", "Polished Marble Slab")
T[f"block.{ID}.marmol_pulido_escalera"] = ("Escaleras de mármol pulido", "Polished Marble Stairs")
for idioma in ("es_es", "es_cl", "es_mx", "es_ar"): pon(A / f"lang/{idioma}.json", {k: v[0] for k, v in T.items()})
pon(A / "lang/en_us.json", {k: v[1] for k, v in T.items()})

# El libro de recetas de Minecraft muestra una cuando se consigue algo de lo que lleva. Antes ninguna de estas se anunciaba
for f in sorted((D / "recipe").glob("*.json")):
    dato = json.loads(f.read_text(encoding="utf-8"))
    if not dato["type"].startswith("minecraft:crafting"): continue
    pide = dato["key"].values() if "key" in dato else dato["ingredients"]
    suyos = sorted({p["item"] for p in pide if p["item"].startswith(ID)}) or sorted({p["item"] for p in pide})
    pon(D / f"advancement/recipes/{f.stem}.json", {"parent": mc("recipes/root"), "criteria": {
        "ya_la_tiene": {"trigger": mc("recipe_unlocked"), "conditions": {"recipe": m(f.stem)}},
        **{f"tiene_{n}": {"trigger": mc("inventory_changed"), "conditions": {"items": [{"items": q}]}} for n, q in enumerate(suyos)}},
        "requirements": [["ya_la_tiene", *(f"tiene_{n}" for n in range(len(suyos)))]], "rewards": {"recipes": [m(f.stem)]}})
