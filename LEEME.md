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
    javac -d /tmp/logica src/main/java/moonlight/cielo/logica/*.java src/main/java/moonlight/cielo/logica/celestial/*.java src/actualizador/java/moonlight/actualizador/{Version,Publicada,Carpeta}.java herramientas/*.java
    java -cp /tmp/logica PruebaLogica       # ciclo, luna y constelaciones
    java -cp /tmp/logica moonlight.actualizador.PruebaActualizador
    java -cp /tmp/logica Vista              # dibuja el cometa en arte/muestras

## Que se actualice solo

Cada persona pone una sola vez `moonlight-actualizador.jar` en su carpeta `mods` (sirve con cualquier launcher que abra NeoForge 1.21.1) y nada más: si falta MoonLight, lo instala.
Se baja siempre de `https://github.com/Javiercatalanv/MoonlightMod/releases/latest/download/moonlight-actualizador.jar`.

Al abrir Minecraft, si hay una versión publicada más nueva, la baja y sigue cargando con ella, sin preguntar. El avance sale en la pantalla de carga. Un servidor se actualiza al reiniciar.
Sin internet, o si algo falla, el juego abre con la versión que haya. La anterior queda guardada en `moonlight-anterior`.

Para publicar una versión:

1. Subir `mod_version` en `gradle.properties` y contar qué trae en `NOVEDADES.md`, bajo `## <versión>`.
2. Empujar a la rama `publicar` (`git push origin main:publicar`), o en GitHub: Actions > Publicar > Run workflow.

Se compila, se prueba y recién ahí les aparece a todos. Lo que solo está en `main` no le llega a nadie.
Si cambia el actualizador mismo, se empuja a la rama `publicar-actualizador`: reemplaza el .jar del enlace. Quienes ya lo tienen siguen con el suyo.
El código está en `src/actualizador`.

## Verlo en el juego

En un mundo creativo con trucos:

1. `/time set 13300` y `/moonlight noche 1`. Mira al sureste: a los pocos segundos se rompe el cielo y entra el
   cometa. Con 4 y con 8 lo ves crecer.
2. `/moonlight noche 8` y `/time set 14400`: a los pocos segundos se parte y empiezan a caer fragmentos.
3. `/moonlight caida`: cae uno ahora. Lejos del punto de aparición abre un cráter; cerca, queda como objeto.
4. Pon un telescopio bajo cielo abierto y úsalo de noche.
5. Compara la espada lunar con luna llena (día 0) y nueva (día 4): `/time set 14000` y `/time set 110000`.

6. Criaturas: están los huevos en la pestaña MoonLight. El zorro se domestica con flores lunares.
7. `/moonlight mar` lleva al Mar de la Luna sin portal. Al sur de la llegada, cruzando el puente, está el altar.

## Las armaduras en relieve

El casco y la pechera de cada armadura se modelan en Blockbench, en `arte/armaduras`. Al cambiar uno se corre
`python3 herramientas/armaduras.py`, que saca la textura y las piezas. Los pantalones y las botas son los comunes de Minecraft.

## Cuidar la casa

El vigía estelar revienta en el aire los fragmentos que van a caer a menos de 64 bloques. Se carga con esquirlas
de cristal: cada disparo gasta una y caben 8. Agachado se ponen todas de una vez, y también las recibe de una tolva.

## El Mar de la Luna

1. Junta fragmentos de tres cometas distintos. El fragmento dice de cuál es.
2. Pon 12 marcos lunares en el suelo, alrededor de un hueco de 3 por 3, sin las esquinas.
3. Toca un marco con un fragmento en la mano y entra al portal.
4. Usa un bloque lunar en el altar para llamar al Eclipse. Mientras haya un farol apagado nada le hace daño:
   enciéndelos los cuatro con la mano y baja, débil, entre 13 y 10 segundos.
   Tiene tres fases y no se puede saltar ninguna. Desde la segunda, los faroles se vuelven a apagar si se demoran
   y sale una onda por el suelo que se esquiva saltando.
5. En una mesa de herrería: bloque lunar, espada lunar y corazón del Eclipse.

Solo ahí hay fruta estelar, que hace saltar alto, caer lento y domestica a un zorro a la primera, y selenita: en
una mesa de herrería, lingote lunar, pieza de armadura lunar y selenita.

### Que vuelva el Eclipse

La primera vez basta el bloque lunar. Después de vencerlo hay que poner **cuatro cristales del Eclipse** a cuatro bloques
del altar, uno por lado, y tocar el altar.

### Los castillos

Están separados por unos 400 bloques. Algunas ruinas guardan un mapa, y `/moonlight castillo` lleva al más cercano.
Adentro hay Moon Knights con espada y con arco, y al fondo el trono: tocarlo despierta al Moon King. Entrega un alma por
persona que le haya hecho daño. En la mesa de herrería, bloque lunar, pieza de selenita y alma dan la armadura del rey.

Entre sus golpes, el rey a veces se hunde en su sombra (`castillo/PasoSombra.java`). Ahí nada lo toca. Sale en otro lado, y el
azar decide mitad y mitad: lejos, con una luna sobre la cabeza que dispara un rayo (los pilares lo tapan), o detrás de alguien,
con un tajo hacia adelante.

Para que vuelva: los cuatro pedestales del crucero piden un corazón del Eclipse, un cristal del Eclipse, una insignia lunar
y una selenita. Llenos, se toca el trono y hay que vencer dos oleadas de su guardia.

El plano está en `logica/Catedral.java`: `en` dice qué bloque va, y `corte` lo cambia por una escalera donde un bloque entero
quedaría tosco. Los vidrios van como paneles en los muros derechos. Se mira sin Minecraft con `java -cp /tmp/logica VistaCastillo`.

### El libro MoonLight

Cada persona recibe uno al entrar por primera vez; si lo pierde, se hace con un libro y una esquirla de cristal. Trae 12
capítulos abiertos y 16 que se abren con hojas lunares. Las hojas salen en los cofres del Mar de la Luna y se agregan tocando
el atril que hay en cada castillo, en un brazo del crucero. Una hoja le sirve a todos los que estén a menos de 12 bloques.

Los capítulos y su orden están en `libro/Entrada.java`, y los textos en `herramientas/libro_textos.py`.

Caer al vacío no mata: devuelve a la isla de llegada con un poco de daño.

## Comandos

- `/moonlight`: en qué noche va.
- `/moonlight hilo aceptar` y `cortar`.
- Para administradores: `/moonlight noche <n>`, `/moonlight caida`, `/moonlight mar`, `/moonlight eclipse` y `/moonlight castillo`.

## Ajustes

En `serverconfig/moonlight_cielo-server.toml`: cada cuántas noches cae, cuántos fragmentos y si abren cráteres.
Lo que un cráter puede romper está en la etiqueta de bloques `crater_reemplazable`: solo terreno y plantas.

## Dónde está cada cosa

| Carpeta | Qué hay |
| --- | --- |
| `src/main/java/moonlight/cielo` | El mod |
| `.../logica` | Cuentas que no dependen de Minecraft |
| `.../criatura` | Medusa, zorro y sombra |
| `.../castillo` | Los castillos, los Moon Knights, el Moon King y los rituales |
| `.../libro` | El libro, las hojas y el atril |
| `.../mar` | La dimensión, el portal, las ruinas y el Eclipse |
| `.../cliente` | Los cielos, los modelos y la pantalla del observatorio |
| `src/prueba` | Pruebas dentro de Minecraft. No van en el mod |
| `herramientas/recursos.py` | Escribe modelos, recetas, botín, logros e idiomas |
| `arte` | Lista de texturas, verificador y muestras |
