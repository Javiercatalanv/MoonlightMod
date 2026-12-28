#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
mkdir -p build/ritual
java -m jdk.compiler/com.sun.tools.javac.Main -d build/ritual arte/reliquias/Muestra.java arte/ritual/*.java src/main/java/moonlight/cielo/cliente/celestial/Ritual.java
java -cp build/ritual Prueba
python3 arte/reliquias/Comprobar.py > build/ritual/modelos.txt
if [[ ${1:-} == video ]]; then
    java -cp build/ritual Ensayo < build/ritual/modelos.txt | ffmpeg -loglevel error -y -f rawvideo -pix_fmt bgr24 -s 960x900 -r 30 -i - -c:v libx264 -crf 16 -pix_fmt yuv420p -movflags +faststart build/ritual/Ritual-Aelyra.mp4
fi
