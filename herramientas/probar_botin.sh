#!/bin/bash
# El botín de cada persona en los cofres de los vestigios, con Lootr, que es el mod que se usa para eso en NeoForge. No va en el mod: se baja solo para la prueba.
cd "$(dirname "$0")/.."
juego=$PWD/build/santuario
rm -rf "$juego"; mkdir -p "$juego/mods"
echo 'eula=true' > "$juego/eula.txt"
printf 'online-mode=false\nmax-tick-time=-1\nlevel-type=minecraft\\:flat\nlevel-seed=20261231\nview-distance=4\nsimulation-distance=4\nserver-port=25599\nsync-chunk-writes=false\n' > "$juego/server.properties"
python3 - "$juego/mods" <<'P' || { echo 'VESTIGIOS failed at bajar Lootr'; exit 1; }
import hashlib, json, sys, urllib.parse, urllib.request
def abrir(u): return urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": "Javiercatalanv/MoonlightMod (prueba de compatibilidad)"}), timeout=60).read()
def baja(proyecto):
    lista = json.loads(abrir(f"https://api.modrinth.com/v2/project/{proyecto}/version?" + urllib.parse.urlencode({"loaders": '["neoforge"]', "game_versions": '["1.21.1"]'})))
    lista.sort(key=lambda v: (v["version_type"] == "release", v["date_published"]), reverse=True)
    v = lista[0]
    f = next((f for f in v["files"] if f["primary"]), v["files"][0])
    datos = abrir(f["url"])
    assert hashlib.sha512(datos).hexdigest() == f["hashes"]["sha512"]
    open(f"{sys.argv[1]}/{f['filename']}", "wb").write(datos)
    print("baja", f["filename"])
    for d in v["dependencies"]:
        if d["dependency_type"] == "required" and d["project_id"]: baja(d["project_id"])
baja("lootr")
P
for vez in botin botin2; do
    echo "== $vez"
    MOONLIGHT_VESTIGIOS=$vez timeout 900 ./gradlew --console=plain runSantuario > /tmp/$vez.txt 2>&1
    grep -a VESTIGIOS /tmp/$vez.txt | cut -c1-600
    grep -qa "VESTIGIOS $vez completa" /tmp/$vez.txt || { echo "VESTIGIOS failed at $vez"; tail -80 /tmp/$vez.txt; exit 1; }
done
