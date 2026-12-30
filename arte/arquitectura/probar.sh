#!/usr/bin/env bash
cd "$(dirname "$0")/../.." || exit 1
mkdir -p build/arquitectura
set -e
java -m jdk.compiler/com.sun.tools.javac.Main -d build/arquitectura $(find src/main/java/moonlight/cielo/logica -name '*.java') src/main/java/moonlight/cielo/celestial/UnionesSantuario.java herramientas/PruebaLogica.java arte/materiales/PruebaMateriales.java arte/arquitectura/*.java src/main/java/moonlight/cielo/cliente/celestial/Orbitas.java src/main/java/moonlight/cielo/cliente/celestial/EclipseRegreso.java arte/cielo/PruebaOrbitas.java
java -cp build/arquitectura PruebaLogica
java -cp build/arquitectura moonlight.cielo.celestial.PruebaMateriales
java -cp build/arquitectura moonlight.cielo.celestial.Medidas
java -cp build/arquitectura PruebaOrbitas
java -cp build/arquitectura Visibilidad plano.tsv
