#!/bin/bash
# Los vestigios del Mar de la Luna en un servidor: dos mundos con la misma semilla generados en órdenes opuestos, y uno que ya tenía terreno de la aelyra.24.
cd "$(dirname "$0")/.."
aqui=$PWD
juego=$aqui/build/santuario
mundo() {
    rm -rf "$juego"; mkdir -p "$juego"
    echo 'eula=true' > "$juego/eula.txt"
    printf 'online-mode=false\nmax-tick-time=-1\nlevel-type=minecraft\\:flat\nlevel-seed=20261231\nview-distance=4\nsimulation-distance=4\nserver-port=25599\nsync-chunk-writes=false\n' > "$juego/server.properties"
}
probar() {
    echo "== vestigios: $1"
    MOONLIGHT_VESTIGIOS=$1 timeout 900 ./gradlew --console=plain runSantuario > /tmp/vestigios_$1.txt 2>&1
    grep -a VESTIGIOS -A6 /tmp/vestigios_$1.txt | grep -aE 'VESTIGIOS|^ +[-0-9]+, ' | sed -E 's/^\[[^]]*\] \[[^]]*\] \[[^]]*\]: //'
    grep -qa "VESTIGIOS $1 completa" /tmp/vestigios_$1.txt || { echo "VESTIGIOS failed at $1"; tail -80 /tmp/vestigios_$1.txt; exit 1; }
}
mundo; probar medias
mundo; probar ida
mundo; probar vuelta
a=$(grep -aoE 'VESTIGIOS firma [0-9a-f]+' /tmp/vestigios_ida.txt); b=$(grep -aoE 'VESTIGIOS firma [0-9a-f]+' /tmp/vestigios_vuelta.txt)
[ -n "$a" ] && [ "$a" = "$b" ] && echo "bien: en los dos órdenes queda lo mismo, $a" || { echo "VESTIGIOS failed at el orden: $a y $b"; exit 1; }
f=$(grep -aoE 'VESTIGIOS frontera -?[0-9]+ -?[0-9]+ -?[0-9]+ -?[0-9]+' /tmp/vestigios_ida.txt | head -1 | cut -d' ' -f3-)
echo "== un mundo de la aelyra.24, con el trozo ${f% * *} ya generado"
mundo
d="$juego/world/datapacks/viejo/data"; mkdir -p "$d/minecraft/tags/function" "$d/viejo/function"
echo '{"pack":{"pack_format":48,"description":"viejo"}}' > "$juego/world/datapacks/viejo/pack.mcmeta"
echo '{"values":["viejo:genera"]}' > "$d/minecraft/tags/function/load.json"
read -r vx vz _ <<< "$f"
echo "execute in moonlight_cielo:mar_lunar run forceload add $((vx * 16)) $((vz * 16))" > "$d/viejo/function/genera.mcfunction"
git fetch -q --depth 1 origin c4e71bacc6bbeddcc6ad5d080ddbb300e3adafa0
rm -rf /tmp/moonlight_viejo; git worktree prune; git worktree add -f /tmp/moonlight_viejo c4e71bacc6bbeddcc6ad5d080ddbb300e3adafa0 > /dev/null
mkdir -p /tmp/moonlight_viejo/run; ln -s "$juego" /tmp/moonlight_viejo/run/servidor
(cd /tmp/moonlight_viejo && exec timeout 400 ./gradlew --console=plain runServer > /tmp/viejo.txt 2>&1) &
for n in $(seq 300); do sleep 1; grep -q 'Done (' "$juego/logs/latest.log" 2>/dev/null && break; done
sleep 20
for p in $(pgrep java); do [ "$(readlink /proc/$p/cwd)" = "$juego" ] && kill -TERM $p; done
wait
ls "$juego"/world/dimensions/moonlight_cielo/mar_lunar/region || { echo 'VESTIGIOS failed at el mundo viejo'; tail -40 /tmp/viejo.txt; exit 1; }
git worktree remove --force /tmp/moonlight_viejo
rm -rf "$juego/world/datapacks/viejo"
export MOONLIGHT_FRONTERA="$f"
probar viejo
