#!/bin/bash
# La fase III con un servidor y un juego separados, y una conexión tan lenta como se pida. Necesita xvfb y tc.   bash herramientas/probar_red.sh 300
# En una conexión de 300 ms lo que ve la persona llega 150 ms tarde y lo que hace llega otros 150 ms tarde.
cd "$(dirname "$0")/.."
ms=${1:-300}
srv=$PWD/build/red cli=$PWD/build/redcliente
rm -rf "$srv" "$cli/saves"; mkdir -p "$srv" "$cli"
echo 'eula=true' > "$srv/eula.txt"
printf 'online-mode=false\nmax-tick-time=-1\nlevel-type=minecraft\\:flat\nview-distance=8\nsimulation-distance=6\nspawn-protection=0\nserver-port=25598\nserver-ip=127.0.0.1\n' > "$srv/server.properties"
printf 'version:3955\nonboardAccessibility:false\npauseOnLostFocus:false\ntutorialStep:none\nrenderDistance:5\nsimulationDistance:5\nmaxFps:20\ngraphicsMode:0\nparticles:2\nsoundCategory_master:0.0\njoinedFirstServer:true\nskipMultiplayerWarning:true\nlang:es_es\n' > "$cli/options.txt"
sudo tc qdisc del dev lo root 2>/dev/null
if [ "$ms" -gt 0 ]; then
    sudo tc qdisc add dev lo root handle 1: prio && sudo tc qdisc add dev lo parent 1:3 handle 30: netem delay $((ms / 2))ms limit 20000
    for lado in dport sport; do sudo tc filter add dev lo protocol ip parent 1:0 prio 1 u32 match ip $lado 25598 0xffff flowid 1:3; done
fi
MOONLIGHT_RED_MS=$ms timeout 900 ./gradlew --console=plain runRed > /tmp/red_servidor.txt 2>&1 &
for n in $(seq 240); do sleep 1; grep -qa 'Done (' /tmp/red_servidor.txt && break; done
timeout 840 xvfb-run -a -s "-screen 0 640x360x24" ./gradlew --console=plain runRedCliente > /tmp/red_cliente.txt 2>&1 &
for n in $(seq 800); do sleep 1; grep -qaE 'RED completo|AssertionError|Stopping server' /tmp/red_servidor.txt && break; done
sleep 3
for p in $(pgrep java); do case "$(readlink /proc/$p/cwd)" in "$cli"|"$srv") kill -9 $p;; esac; done
sudo tc qdisc del dev lo root 2>/dev/null
echo "== RED con $ms ms"
{ grep -ah 'RED ' /tmp/red_servidor.txt | sed 's/^/S /'; grep -ah 'RED ' /tmp/red_cliente.txt | sed 's/^/C /'; } | sed -E 's/\[[^]]*(thread|INFO|STDOUT)[^]]*\]:? ?//g' | cut -c1-200
python3 - <<'P'
import ast, re
s, c = (open(f'/tmp/red_{x}.txt', errors='replace').read() for x in ('servidor', 'cliente'))
r = {n: (ast.literal_eval(g), p == 'true') for n, g, p in re.findall(r'RED resultado (\w+)\|(\[[^]]*\])\|(\w+)', s)}
sombra = [int(x) for x in re.findall(r'pisó la sombra en el tick (\d+)', c)]
tocan = [ast.literal_eval(x) for x in re.findall(r'la tocaron en (\[[^]]*\])', c)]
barras = [float(x.replace(',', '.')) for x in re.findall(r'detuvieron a ([\d.,]+)', c)]
def que(si, texto):
    print(('bien: ' if si else 'RED failed at: ') + texto)
    return si
bien = que(len(r) == 11 and len(sombra) == 2 and len(tocan) == 2 and len(barras) >= 2, 'se jugó todo')
if bien:
    bien &= que(sombra[0] < 110 and r['juicio_a_tiempo'][0] == [], f'llegó a la sombra en su tick {sombra[0]} y la luz no la tocó')
    bien &= que(sombra[1] > 110 and len(r['juicio_tarde'][0]) == 1, f"llegó tarde, en su tick {sombra[1]}, y la luz la tocó en el {r['juicio_tarde'][0]}")
    bien &= que(r['prision_sale_antes'] == ([], False), 'salió del círculo antes de que se cerrara y no quedó presa')
    bien &= que(r['prision_por_la_abertura'] == ([], True), 'quedó presa, salió por la abertura y no recibió daño')
    bien &= que(r['prision_se_queda'][1] and len(r['prision_se_queda'][0]) == 1, 'se quedó y recibió un golpe')
    bien &= que(barras[1] < 2.62, f'empujó las barras y la detuvieron a {barras[1]} del centro')
    for n, ve in zip(('orbitas_quieta', 'orbitas_quieta_2'), tocan):
        # El último instante puede no alcanzar a dibujarse: el reloj de cada juego se corrige cada segundo.
        van, ve = [x for x in r[n][0] if x < 228], [x for x in ve if x < 228]
        bien &= que(len(van) == len(ve) and all(abs(a - b) <= 2 for a, b in zip(van, ve)), f'{n}: en su pantalla la tocaron en {ve} y le pegaron en {van}')
    entra = [int(x) for x in re.findall(r'entró a la barrera en el tick (\d+)', c)]
    luz = [ast.literal_eval(x) for x in re.findall(r'la luz la alcanzó en (\[[^]]*\])', c)]
    bien &= que('RED sello|2' in s, 'tocó tres veces el mismo sello y se rompió uno')
    bien &= que(entra and entra[0] < 88 and r['supernova_a_tiempo'][0] == [], f'entró a la barrera en su tick {entra[:1]} y la luz no la hirió')
    bien &= que(len(entra) > 1 and entra[1] > 90 and len(r['supernova_tarde'][0]) == 1, f"entró tarde, en su tick {entra[1:2]}, y la hirió una vez, en el {r['supernova_tarde'][0]}")
    bien &= que(r['supernova_adentro'][0] == [], 'adentro no la hirió')
    bien &= que(len(luz) == 4 and len(luz[3]) == 1 and len(r['supernova_lejos'][0]) == 1 and abs(luz[3][0] - r['supernova_lejos'][0][0]) <= 2, f"lejos: en su pantalla la alcanzó en {luz[3:]} y la hirió en {r['supernova_lejos'][0]}")
raise SystemExit(0 if bien else 1)
P
