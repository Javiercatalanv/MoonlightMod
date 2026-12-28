#!/bin/bash
# Instala un servidor de NeoForge de verdad, le pone solo el actualizador y mira que parta con la versión publicada.
#   probar_servidor.sh <actualizador.jar> <versión esperada> [opciones de java]
set -e
actualizador=$(realpath "$1"); espera=$2; opciones=$3
neo=$(grep -oP '^neo_version=\K.*' gradle.properties | tr -d '\r')
rm -rf build/servidor && mkdir -p build/servidor/mods && cd build/servidor
curl -sSfL -o instalador.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$neo/neoforge-$neo-installer.jar"
java -jar instalador.jar --installServer > instalador.txt 2>&1 || { tail -30 instalador.txt; exit 1; }
cp "$actualizador" mods/
echo eula=true > eula.txt
# El archivo que trae NeoForge no termina en salto de línea.
printf '\n%s\n' "$opciones" >> user_jvm_args.txt
(for n in $(seq 100); do sleep 3; grep -q 'Done (' salida.txt && break; done; echo stop) | timeout 400 bash run.sh nogui > salida.txt 2>&1 || true
grep -E 'MoonLight Actualizador|Done \(|moonlight_cielo' salida.txt | head -20
ls -la mods
grep -q "MoonLight quedó en $espera" salida.txt && grep -q 'Done (' salida.txt && ls mods | grep -q -- "$espera.jar" || { tail -60 salida.txt; exit 1; }
