#!/bin/bash
# Abre el juego con Sodium e Iris, sin paquete y con varios paquetes de shaders, y deja capturas en build/vistas/screenshots.
# Los baja de Modrinth solo para esta prueba: nada de eso va en el mod.  Necesita xvfb. Lo corre la rama "vistas" con [shaders] en el mensaje.
cd "$(dirname "$0")/.."
juego=build/vistas
mkdir -p $juego/mods $juego/shaderpacks $juego/config /tmp/baja
baja() { # proyecto, cargador, carpeta
    python3 - "$1" "$2" "$3" <<'P'
import hashlib, json, sys, urllib.parse, urllib.request
proyecto, cargador, carpeta = sys.argv[1:]
def abrir(u): return urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": "Javiercatalanv/MoonlightMod (prueba de compatibilidad)"}), timeout=60).read()
lista = json.loads(abrir(f"https://api.modrinth.com/v2/project/{proyecto}/version?" + urllib.parse.urlencode({"loaders": json.dumps([cargador]), "game_versions": '["1.21.1"]'})))
lista.sort(key=lambda v: (v["version_type"] == "release", v["date_published"]), reverse=True)
archivo = next((f for f in lista[0]["files"] if f["primary"]), lista[0]["files"][0])
datos = abrir(archivo["url"])
assert hashlib.sha512(datos).hexdigest() == archivo["hashes"]["sha512"], "el archivo no es el que dice Modrinth"
open(f"{carpeta}/{archivo['filename']}", "wb").write(datos)
print(archivo["filename"])
P
}
sodium=$(baja sodium neoforge $juego/mods) && iris=$(baja iris neoforge $juego/mods) || { echo 'SHADERS: no se pudo bajar'; exit 1; }
# Los de ahora piden un NeoForge más nuevo que el del mod: se prueba con el último de la 21.1.
neo=$(curl -sf https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml | grep -oP '(?<=<version>)21\.1\.[0-9]+(?=</version>)' | sort -V | tail -1)
echo "SHADERS con $sodium, $iris y NeoForge $neo"
./gradlew --console=plain --quiet "-Pneo_version=$neo" pruebaClasses downloadAssets > /tmp/prepara.txt 2>&1 || { tail -30 /tmp/prepara.txt; echo 'SHADERS: no compila con ese NeoForge'; exit 1; }
probar() { # nombre corto, archivo del paquete o nada
    rm -rf $juego/saves
    printf 'enableShaders=%s\nshaderPack=%s\ndisableUpdateMessage=true\n' "$([ -n "$2" ] && echo true || echo false)" "$2" > $juego/config/iris.properties
    echo "SHADERS empieza $1 ($2)"
    MOONLIGHT_SOLO=${ESCENAS:-shaders} MOONLIGHT_PREFIJO="$1_" timeout ${LIMITE:-1000} xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew --console=plain "-Pneo_version=$neo" runVistas > /tmp/shaders_$1.txt 2>&1
    grep -aE "VISTA|TAJO|CIELO|Using shaderpack|shader|Shader|OpenGL error|GL_INVALID|Exception|Crash|moonlight.*(ERROR|WARN)" /tmp/shaders_$1.txt | grep -av "ALSA\|punycode" | cut -c1-220 | sort | uniq -c | sort -rn | head -45
    # Si no hubo ninguna foto, algo impidió abrir el juego.
    grep -qa "VISTA $1_\|VISTA entrada" /tmp/shaders_$1.txt || { echo "SHADERS sin fotos con $1:"; grep -av "ALSA\|snd_\|Ambiguity" /tmp/shaders_$1.txt | cut -c1-240 | tail -60; }
    grep -qa "Failed to create shader rendering pipeline" /tmp/shaders_$1.txt && echo "SHADERS OJO: $1 no cargó aquí; sus capturas son sin shaders. $(grep -am1 "ShaderCompileException" /tmp/shaders_$1.txt | cut -c1-160)"
    echo "SHADERS termina $1"
}
probar sin ""
# ESCENAS=escudo hace solo el escudo y el regreso de la luz; Photon ahí se ve como sin shaders.
for p in makeup-ultra-fast-shaders bsl-shaders complementary-reimagined $([[ "$ESCENAS" = escudo || "$ESCENAS" = aelyra25fotos || "$ESCENAS" = avisos || "$ESCENAS" = eternafotos || "$ESCENAS" = hitofotos || "$ESCENAS" = desenlacefotos || "$ESCENAS" = mejorasfotos ]] || echo photon-shader); do
    a=$(baja $p iris $juego/shaderpacks) || { echo "SHADERS: no se pudo bajar $p"; continue; }
    probar "${p%%-*}" "$a"
done
exit 0
