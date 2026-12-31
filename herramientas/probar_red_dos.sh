#!/bin/bash
# Un servidor y dos juegos: rescatarse, compartir jaula, y desconectarse a mitad de un ataque y volver.   bash herramientas/probar_red_dos.sh 100
cd "$(dirname "$0")/.."
ms=${1:-100}
srv=$PWD/build/red
rm -rf "$srv"; mkdir -p "$srv"
echo 'eula=true' > "$srv/eula.txt"
printf 'online-mode=false\nmax-tick-time=-1\nlevel-type=minecraft\\:flat\nview-distance=8\nsimulation-distance=6\nspawn-protection=0\nserver-port=25598\nserver-ip=127.0.0.1\n' > "$srv/server.properties"
sudo tc qdisc del dev lo root 2>/dev/null
if [ "$ms" -gt 0 ]; then
    sudo tc qdisc add dev lo root handle 1: prio && sudo tc qdisc add dev lo parent 1:3 handle 30: netem delay $((ms / 2))ms limit 20000
    for lado in dport sport; do sudo tc filter add dev lo protocol ip parent 1:0 prio 1 u32 match ip $lado 25598 0xffff flowid 1:3; done
fi
export MOONLIGHT_RED_MS=$ms MOONLIGHT_RED_DOS=true
./gradlew --console=plain --quiet pruebaClasses
timeout 1100 ./gradlew --no-daemon --console=plain runRed > /tmp/red_servidor.txt 2>&1 &
for n in $(seq 240); do sleep 1; grep -qa 'Done (' /tmp/red_servidor.txt && break; done
for quien in Sol Luna; do
    cli=$PWD/build/redcliente$quien; mkdir -p "$cli"
    printf 'version:3955\nonboardAccessibility:false\npauseOnLostFocus:false\ntutorialStep:none\nrenderDistance:5\nsimulationDistance:5\nmaxFps:15\ngraphicsMode:0\nparticles:2\nsoundCategory_master:0.0\njoinedFirstServer:true\nskipMultiplayerWarning:true\nlang:es_es\n' > "$cli/options.txt"
    MOONLIGHT_RED_QUIEN=$quien timeout 1000 xvfb-run -a -s "-screen 0 480x270x24" ./gradlew --no-daemon --console=plain --project-cache-dir /tmp/gradle_$quien runRedCliente > /tmp/red_$quien.txt 2>&1 &
    sleep 25
done
rm -f /tmp/red_bytes.txt
for n in $(seq 900); do
    sleep 1
    # Lo que el servidor lleva mandado por cada conexión, según el sistema.
    ss -tinH state established '( sport = :25598 )' 2>/dev/null | tr '\n' ' ' | sed "s/^/$(date +%s) /; s/$/\n/" >> /tmp/red_bytes.txt
    grep -qaE 'RED completo|AssertionError|Stopping server' /tmp/red_servidor.txt && break
done
sleep 3
for p in $(pgrep java); do case "$(readlink /proc/$p/cwd)" in "$srv"|"$PWD"/build/redcliente*) kill -9 $p;; esac; done
sudo tc qdisc del dev lo root 2>/dev/null
echo "== RED con dos personas y $ms ms"
for quien in servidor Sol Luna; do grep -ah 'RED ' /tmp/red_$quien.txt | sed -E "s/\[[^]]*(thread|INFO|STDOUT)[^]]*\]:? ?//g; s/^/$quien · /" | cut -c1-200; done
python3 - <<'P'
import re
s, sol, luna = (open(f'/tmp/red_{x}.txt', errors='replace').read() for x in ('servidor', 'Sol', 'Luna'))
r = {n: (q, a, b) for n, q, a, b in re.findall(r'RED dos (\w+)\|([^|]*)\|Sol (\[[^]]*\])\|Luna (\[[^]]*\])', s)}
def que(si, texto):
    print(('bien: ' if si else 'RED failed at: ') + texto)
    return bool(si)
bien = que({'rescate_1', 'rescate_2', 'juntas', 'vuelve_prision', 'vuelve_orbitas'} <= set(r), f'se jugó todo: {sorted(r)}')
if bien:
    tronos = {n: re.findall(rf'cliente {n}: el trono se enciende, en el tick (\d+)(, al volver)?', t) for n, t in (('Sol', sol), ('Luna', luna))}
    bien &= que('RED trono|true|true' in s and len(tronos['Luna']) == 1 and int(tronos['Luna'][0][0]) <= 6 and len(tronos['Sol']) == 2 and int(tronos['Sol'][0][0]) <= 6 and tronos['Sol'][1][1] and 0 < int(tronos['Sol'][1][0]) < 60 and 'se adelantó' not in sol + luna and all('terminó de encenderse' in t for t in (sol, luna)), f'el trono se enciende para las dos, Sol se fue y al volver lo vio donde iba, y Aelyra no apareció antes: {tronos}')
    una, otra = (r[f'rescate_{n}'][0].split() for n in (1, 2))
    bien &= que({una[0], otra[0]} == {'Sol', 'Luna'}, f'les tocó una vez a cada una: {una[0]} y {otra[0]}')
    for n, (quien, t) in enumerate((una, otra), 1):
        bien &= que(30 < int(t) < 136 and r[f'rescate_{n}'][1:] == ('[]', '[]'), f'la otra abrió la jaula de {quien} en el tick {t}, y nadie recibió daño')
    bien &= que(r['juntas'][0] == '2' and r['juntas'][1] == '[]' and len(eval(r['juntas'][2])) == 1, f"las dos en la misma jaula: Sol salió sin daño y Luna, que se quedó, recibió uno: {r['juntas'][2]}")
    bien &= que('sin ella la jaula se abrió' in s, 'al desconectarse Sol la jaula se abrió sola')
    vuelve = re.findall(r'RED Sol volvió: ve (\w+) en el tick (\d+), presa: (\w+)', sol)
    bien &= que(len(vuelve) == 2 and all(p == 'false' for *_, p in vuelve), f'volvió dos veces y no quedó presa: {vuelve}')
    bien &= que(r['vuelve_prision'][0] == 'true', 'al volver sigue siendo parte de la pelea')
    ve = re.findall(r'cliente Sol: en su pantalla la tocaron en (\[[^]]*\])', sol)
    # Quien recién entra a un servidor no recibe daño por 60 ticks: eso es de Minecraft.
    listo = int(vuelve[-1][1]) + 62 if vuelve else 90
    van = [x for x in eval(r['vuelve_orbitas'][1]) if listo < x < 228]
    bien &= que(vuelve and vuelve[-1][0] == 'ORBITAS', 'al volver ve las órbitas en el tick en que van')
    if ve: bien &= que(len(van) == len([x for x in eval(ve[-1]) if listo < x < 228]), f'después de volver, en su pantalla la tocaron en {ve[-1]} y le pegaron en {van}, sin contar los 60 ticks de gracia al entrar')
    regresa = re.findall(r'RED Sol regresó: ve (\w+) en el tick (\d+), quieta: (\w+)', sol)
    bien &= que([x[0] for x in regresa] in (['ECLIPSE', 'AGOTADA', 'PROMESA'], ['ECLIPSE', 'AGOTADA', 'DESPEDIDA']), f'se fue y volvió en el eclipse, en el cierre y en el desenlace: {regresa}')
    gestos = {n: re.findall(rf'cliente {n}: gesto (\w+) en el tick (\d+)', t) for n, t in (('Sol', sol), ('Luna', luna))}
    bien &= que([g for g, _ in gestos['Luna']] == ['RESISTENCIA_I', 'RESPIRO', 'RESISTENCIA_II', 'ULTIMA_MIRADA'], f"Luna vio los cuatro gestos en orden: {gestos['Luna']}")
    bien &= que([g for g, _ in gestos['Sol']][:2] == ['RESISTENCIA_I', 'RESPIRO'] and [g for g, _ in gestos['Sol']].count('ULTIMA_MIRADA') == 1 and gestos['Sol'][-1][0] == 'ULTIMA_MIRADA' and int(gestos['Sol'][-1][1]) > 4, f"Sol se fue en el segundo tajo y volvió a mitad de la última mirada, sin verla desde el principio: {gestos['Sol']}")
    ven = {n: t.count(f'cliente {n}: ve a Sol con alas+halo') for n, t in (('Sol', sol), ('Luna', luna))}
    bien &= que(ven['Sol'] >= 3 and ven['Luna'] >= 3, f'las dos ven las alas y el halo de Sol, también cada vez que vuelve: {ven}')
    defensas = re.findall(r'RED defensa (\d)\|([\d.]+)', s)
    bien &= que([round(float(x)) for _, x in defensas] == [6, 6, 6, 2], f'las teclas de Luna llegaron a tiempo y cada defensa evitó lo suyo: {defensas}')
    alas = {n: re.findall(rf'cliente {n}: ve las seis alas de Luna en el tick (\d+)', t) for n, t in (('Sol', sol), ('Luna', luna))}
    bien &= que(len(alas['Luna']) == 1 and int(alas['Luna'][0]) <= 16 and len(alas['Sol']) == 2 and int(alas['Sol'][0]) <= 16 and int(alas['Sol'][1]) > 60, f'las dos ven las seis alas, y Sol, que volvió a la mitad, en el momento en que van: {alas}')
    bien &= que('ya no ve las seis alas de Luna' in sol and 'ya no ve las seis alas de Luna' in luna, 'al cobrar la deuda se cierran para las dos')
    bien &= que(luna.count('oye el juramento por VOICE') == 1 and 'oye el juramento' not in sol, 'el juramento lo oye Luna, una sola vez, y Sol no')
    bien &= que('RED pliego Luna|true' in s and 'RED pliego Sol|false' in s and 'Luna: abre el libro, último pliego: true' in luna and 'Sol: abre el libro, último pliego: false' in sol, 'el último pliego está en el libro de Luna y no en el de Sol')
    vistos = {n: re.findall(rf'cliente {n}: acabados (\d+) en (\w+)', t) for n, t in (('Sol', sol), ('Luna', luna))}
    mar = {n: [int(c) for c, d in v if d == 'mar_lunar' and int(c)] for n, v in vistos.items()}
    bien &= que(all(('392', 'santuario_lunar') in v for v in vistos.values()) and len(mar['Sol']) >= 2 and mar['Luna'] and all(c >= 22 for v in mar.values() for c in v), f'las dos ven los acabados del santuario y de la catedral, y Sol también al volver a entrar: {vistos}')
    fuera = {n: [int(c) for c in re.findall(rf'cliente {n}: construidos (\d+)', t) if int(c)] for n, t in (('Sol', sol), ('Luna', luna))}
    bien &= que(fuera['Luna'] == [1, 2, 3, 2] and fuera['Sol'] == [1, 2, 3, 3, 2], f'los acabados que Sol pone afuera los ven las dos, Sol también al volver, y al romper uno se apaga para las dos: {fuera}')
    bien &= que('RED dos_sello|2' in s, 'las dos tocaron el mismo sello y contó una vez')
    premios = dict(re.findall(r'RED premio (\w+)\|(\d+\|\d+\|\d+\|\d+)', s))
    bien &= que(premios == {'Sol': '1|1|2|1', 'Luna': '1|1|2|1'}, f'un alma, una corona y dos de oro divino cada una: {premios}')
# Cuánto baja por persona, con todo: posiciones, terreno, sonidos y avisos.
van, pasos = {}, []
for linea in open('/tmp/red_bytes.txt', errors='replace'):
    hora = int(linea.split()[0])
    for puerto, bytes_ in re.findall(r':25598\s+\S+?:(\d+)\s.*?bytes_sent:(\d+)', linea):
        antes = van.get(puerto)
        if antes and hora > antes[0]: pasos.append((int(bytes_) - antes[1]) / (hora - antes[0]) / 1024)
        van[puerto] = (hora, int(bytes_))
if pasos:
    pasos.sort()
    print(f'RED por persona: {pasos[len(pasos) // 2]:.1f} KB por segundo en el medio, {pasos[len(pasos) * 95 // 100]:.1f} en el 95 %, {pasos[-1]:.0f} al entrar, en {len(pasos)} segundos')
raise SystemExit(0 if bien else 1)
P
