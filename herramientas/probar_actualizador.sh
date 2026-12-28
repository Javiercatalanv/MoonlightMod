#!/bin/bash
# Abre Minecraft con un MoonLight viejo y el actualizador, aprieta el botón y mira que cargue el nuevo.  Necesita xvfb, xdotool e imagemagick.
set -e
version=$(grep -oP '^mod_version=\K.*' gradle.properties | tr -d '\r')
nuevo=build/libs/moonlight-cielo-neoforge-1.21.1-$version.jar
pub=build/publicado; juego=build/pelado
rm -rf $pub $juego /tmp/viejo && mkdir -p $pub/latest/download "$pub/download/v$version" $juego/mods /tmp/viejo build/fotos
python3 herramientas/ficha.py "$nuevo" $pub/latest/download
cp "$nuevo" "$pub/download/v$version/"
(cd /tmp/viejo && unzip -q "$OLDPWD/$nuevo" && sed -i "s/$version/1.0.0-beta.1/" META-INF/neoforge.mods.toml && zip -qr viejo.zip .)
cp /tmp/viejo/viejo.zip $juego/mods/moonlight-viejo.jar
cp build/libs/moonlight-actualizador.jar $juego/mods/
printf 'version:3955\nonboardAccessibility:false\npauseOnLostFocus:false\ntutorialStep:none\nsoundCategory_master:0.0\nlang:es_es\n' > $juego/options.txt
python3 -m http.server 8123 --bind 127.0.0.1 --directory $pub > /tmp/web.txt 2>&1 &
web=$!
curl -sSf --retry 10 --retry-connrefused --retry-delay 1 http://127.0.0.1:8123/latest/download/moonlight.properties || { cat /tmp/web.txt; exit 1; }
# setsid: para poder cerrar gradle y el juego juntos.
setsid ./gradlew --console=plain runPelado > /tmp/pelado.txt 2>&1 &
corre=$!
trap 'set +e; kill $web 2>/dev/null; kill -9 -- -$corre 2>/dev/null; pkill -9 -f build/pelado 2>/dev/null; true' EXIT
for n in $(seq 200); do ventana=$(xdotool search --name '^MoonLight$' 2>/dev/null | tail -1) && [ -n "$ventana" ] && break; sleep 2; done
[ -n "$ventana" ] || { cat /tmp/web.txt; grep -E 'Actualizador' /tmp/pelado.txt; echo 'La ventana no apareció'; exit 1; }
sleep 4
import -window root build/fotos/actualizador_1.png
eval "$(xdotool getwindowgeometry --shell "$ventana")"
xdotool mousemove $((X + 300)) $((Y + 357)) click 1
sleep 0.4
import -window root build/fotos/actualizador_2.png
for n in $(seq 90); do grep -q 'Sound engine started\|OpenAL initialized\|Created: .*atlas' /tmp/pelado.txt && break; sleep 2; done
sleep 25
import -window root build/fotos/actualizador_3.png
grep -E 'MoonLight Actualizador|moonlight' /tmp/pelado.txt | head -20
ls -la $juego/mods $juego/moonlight-anterior
grep -q "MoonLight quedó en $version" /tmp/pelado.txt
grep -q 'Created: .*atlas' /tmp/pelado.txt
[ -f "$juego/mods/$(basename "$nuevo")" ] && [ ! -f $juego/mods/moonlight-viejo.jar ] && [ -f $juego/moonlight-anterior/moonlight-viejo.jar ]
echo 'El actualizador funciona dentro del juego'
