#!/bin/bash
# Crea un mundo con la beta 15 publicada, lo abre con este mod, pasa por todo el ciclo del santuario, cierra el servidor a
# media pelea y lo vuelve a abrir. También lo corta de golpe y prueba acciones al azar. El servidor de las pruebas de Minecraft no sirve para esto: no carga dimensiones de mods.
set -e
cd "$(dirname "$0")/.."
aqui=$PWD
juego=$aqui/build/santuario
rm -rf "$juego" /tmp/moonlight_viejo
mkdir -p "$juego"
echo 'eula=true' > "$juego/eula.txt"
printf 'online-mode=false\nmax-tick-time=-1\nlevel-type=minecraft\\:flat\nview-distance=6\nsimulation-distance=5\nspawn-protection=0\nserver-port=25599\nsync-chunk-writes=false\n' > "$juego/server.properties"

echo '== un mundo de la beta 15'
git fetch -q --depth 1 origin refs/tags/v1.0.0-beta.15:refs/tags/v1.0.0-beta.15 2>/dev/null || true
git worktree prune
git worktree add -f /tmp/moonlight_viejo v1.0.0-beta.15 > /dev/null
mkdir -p /tmp/moonlight_viejo/run
ln -s "$juego" /tmp/moonlight_viejo/run/servidor
(cd /tmp/moonlight_viejo && exec timeout 400 ./gradlew --console=plain runServer > /tmp/viejo.txt 2>&1) &
for n in $(seq 300); do sleep 1; grep -q 'Done (' "$juego/logs/latest.log" 2>/dev/null && break; done
sleep 3
# Gradle no le pasa lo que se escriba: se le pide cerrar así, y alcanza a guardar.
for p in $(pgrep java); do [ "$(readlink /proc/$p/cwd)" = "$juego" ] && kill -TERM $p; done
wait || true
grep -q 'All dimensions are saved' "$juego/logs/latest.log" || { echo 'SANTUARIO failed at el mundo viejo'; tail -60 /tmp/viejo.txt; exit 1; }
git worktree remove --force /tmp/moonlight_viejo

# 1 y 2: el ciclo completo y un cierre a media pelea. 3 y 4: un corte de golpe. 5: ocho personas haciendo cualquier cosa.
# 6 y 7: la fase IV entera, sus fallas, los premios, grupos de 1, 2, 3, 4 y 8, y un corte a media fase IV.
# 8: el cierre debilitado, un solo juicio por supernova y la cuenta de serafines.
servidor() { for p in $(pgrep java); do [ "$(readlink /proc/$p/cwd)" = "$juego" ] && echo $p; done; true; }
for vuelta in ${VUELTAS:-1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18}; do
    echo "== vuelta $vuelta"
    MOONLIGHT_VUELTA=$vuelta timeout 600 ./gradlew --console=plain runSantuario > /tmp/santuario.txt 2>&1 &
    corre=$!
    termino=0
    while kill -0 $corre 2>/dev/null; do
        sleep 1
        # Al terminar la vuelta tiene un minuto para cerrarse: si no, se mira dónde quedó detenido.
        grep -qE "SANTUARIO (vuelta $vuelta completa|failed at)" /tmp/santuario.txt && termino=$((termino + 1))
        if [ $termino -eq 60 ]; then
            for p in $(servidor); do jstack $p | grep -A45 '"Server thread"'; kill -9 $p; done
            echo "SANTUARIO failed at el cierre del servidor en la vuelta $vuelta"
            exit 1
        fi
    done
    grep -E 'SANTUARIO|CARGA|Santuario Celestial:' /tmp/santuario.txt || true
    grep -q "SANTUARIO vuelta $vuelta completa" /tmp/santuario.txt || { echo "SANTUARIO failed at la vuelta $vuelta"; tail -120 /tmp/santuario.txt; exit 1; }
done
