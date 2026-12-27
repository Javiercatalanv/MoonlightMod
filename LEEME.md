# MoonLight: la noche en que cayó el cielo

Mod para NeoForge, Minecraft 1.21.1. Un cometa se acerca noche a noche, se parte y sus fragmentos caen al
mundo. Lo instalan el servidor y todos los jugadores. El plan y el estado están en `PLAN.md`.

## Armar y probar

Hace falta Java 21.

    ./gradlew build        # el mod queda en build/libs
    ./gradlew runClient    # abre Minecraft con el mod
    ./gradlew runPrueba    # pruebas dentro de Minecraft, sin ventana

En GitHub se arma solo con cada cambio: pestaña Actions, "Armar", y al final `moonlight-cielo`.

Al empujar algo a la rama `vistas`, GitHub abre el juego, lo recorre y deja las capturas en la rama `capturas`.

Sin Minecraft:

    python3 arte/verificar.py --muestras    # revisa las texturas y arma arte/muestras/texturas.png
    javac -d /tmp/logica src/main/java/moonlight/cielo/logica/*.java herramientas/*.java
    java -cp /tmp/logica PruebaLogica       # ciclo, luna y constelaciones
    java -cp /tmp/logica Vista              # dibuja el cometa en arte/muestras

## Verlo en el juego

En un mundo creativo con trucos:

1. `/time set 14000` y `/moonlight noche 1`. Mira al sureste. Repite con 4 y con 8 para verlo crecer.
2. `/moonlight noche 8` y `/time set 14400`: a los pocos segundos se parte y empiezan a caer fragmentos.
3. `/moonlight caida`: cae uno ahora. Lejos del punto de aparición abre un cráter; cerca, queda como objeto.
4. Pon un telescopio bajo cielo abierto y úsalo de noche.
5. Compara la espada lunar con luna llena (día 0) y nueva (día 4): `/time set 14000` y `/time set 110000`.

## Comandos

- `/moonlight`: en qué noche va.
- `/moonlight hilo aceptar` y `cortar`.
- Para administradores: `/moonlight noche <n>` y `/moonlight caida`.

## Ajustes

En `serverconfig/moonlight_cielo-server.toml`: cada cuántas noches cae, cuántos fragmentos y si abren cráteres.
Lo que un cráter puede romper está en la etiqueta de bloques `crater_reemplazable`: solo terreno y plantas.

## Dónde está cada cosa

| Carpeta | Qué hay |
| --- | --- |
| `src/main/java/moonlight/cielo` | El mod |
| `.../logica` | Cuentas que no dependen de Minecraft |
| `.../cliente` | El cielo y la pantalla del observatorio |
| `src/prueba` | Pruebas dentro de Minecraft. No van en el mod |
| `herramientas/recursos.py` | Escribe modelos, recetas, botín, logros e idiomas |
| `arte` | Lista de texturas, verificador y muestras |
