# MoonlightMod · Modelos y ataques celestiales (v2)

Este paquete es acumulativo: incluye los tres modelos 3D anteriores y el rediseño
visual de sus ataques. Está preparado para el ZIP original de MoonlightMod-main
del 28/12/2026 o para la versión que ya tiene el rediseño de los modelos.

## Instalación en la raíz del repositorio
1. Conserva tus cambios actuales en una rama o commit de respaldo.
2. Extrae este ZIP en la raíz del repositorio y conserva las rutas; reemplaza los
   archivos con el mismo nombre. Si Modelos.java, Eclipse.java, AtaqueAstro.java
   u otros archivos cambiaron por tu cuenta desde el ZIP original, fusiona esos
   cambios manualmente antes de sobrescribirlos.
3. Requiere Java 21 y Gradle/NeoForge (la configuración del mod no se modifica).
   Ejecuta `./gradlew compileJava`, `./gradlew runPrueba` y `./gradlew runClient`.
   Si el wrapper no tiene permisos, usa `bash gradlew ...`.
4. Prueba en el Mar de la Luna con el comando administrativo del mod
   `/moonlight eclipse` y sus opciones de fase. Comprueba el comportamiento con
   dos clientes conectados al mismo servidor, especialmente al entrar durante
   una carga o al cambiar de fase. Ambos lados deben usar la misma versión del
   mod porque se agregó un campo sincronizado a la entidad.

## Cambios por forma
* Eclipse: círculo de impacto con runas violetas, órbitas que se abren al cargar
  y se contraen en el impacto, placas del ojo articuladas, descarga violeta y
  onda anular de grosor constante en la arena.
* Sol: runa de advertencia dorada y descarga propia para los rayos comunes.
  La estrella se abre durante el ataque exclusivo; seis esquirlas con nueva
  geometría de seis cajas, formación escalonada por filas, tensión antes del
  lanzamiento y estela de fuego texturada. Conserva los tres pares y las
  posiciones originales de lanzamiento. Las partículas de impacto son brasas
  y destellos nativos del juego.
* Luna: runa celeste y descarga propia para los rayos comunes. El creciente
  y sus cristales se concentran hacia el foco, la carga muestra una línea fina,
  el bloqueo emite una señal luminosa y el disparo usa un haz de varios planos
  entrecruzados con UV repetidas y un núcleo blanco-azul. El foco pulsa y se
  reduce al finalizar la descarga.

## Qué cambia técnicamente
* `EfectosEclipse.java`: renderer de marcas, impactos, estelas, foco y onda.
  Las 11 texturas nuevas son emisivas, pixel art, RGBA y con paleta compatible.
* `Modelos.java`: animación del cuerpo para carga/impacto, nueva malla de
  esquirla y llamadas al nuevo renderer. Las formas base mantienen su geometría.
* `Eclipse.java`: un campo STRING sincroniza los avisos activos, impactos
  puramente visuales (9 ticks) y la onda cada dos ticks, con cambios inmediatos
  cuando se crean/impactan marcas. Las posiciones se codifican a centésimas de
  bloque. No se adelanta visualmente un impacto antes de recibir confirmación.
  Se conservan partículas de respaldo; su densidad se reduce para equilibrar los
  efectos texturados. No hay entidades de daño nuevas.
* `AtaqueAstro.java` y `EsquirlaLuz.java`: cambios de partículas y exposición
  de constantes para la animación. Las trayectorias, daño, impactos de colisión,
  bloqueos, intervalos y estados de combate son los originales.
* `arte/eclipse_efectos.py` y `arte/eclipse_modelos.py`: generadores deterministas.
  `arte/criaturas.py` invoca ambos para no restaurar las texturas originales.
  `arte/lista.json` registra las 11 nuevas texturas y su paleta.
* Tres modelos estáticos .bbmodel editables en Blockbench con texturas
  integradas. No incluyen los clips de animación ni los billboards de ataque:
  estos se calculan en Java.

## Límites mecánicos conservados
- Aviso común: AVISO=26 ticks declarado; radio GOLPE=2.3, daño=9.
- Onda: 0.42 bloques/tick, alcance 17 bloques, daño 8; exige estar en suelo.
- Sol: formación 28 ticks; 13 ticks entre pares; 120 ticks de descanso;
  velocidad .95, daño 7.
- Luna: 28 ticks de carga (8 de puntería fija), 10 ticks de disparo,
  alcance 44 bloques, daño 10, 120 ticks de descanso. El clip original a
  bloques sigue determinando el extremo del haz.

## Verificaciones realizadas
- Las 120 texturas del proyecto pasan `python3 arte/verificar.py`.
- Ejecutar `python3 arte/criaturas.py` reproduce exactamente los PNG del rediseño.
- Las UV de los tres modelos y las esquirlas están en los límites del atlas.
- Se verificó la sintaxis de los seis archivos Java con el parser de Java 21.
- Se comprobó que las expresiones de daño, velocidad, trayectoria, cadencia y
  cambio de vida del código original siguen presentes.
- Los cambios solo se validaron fuera de Minecraft. No se pudo realizar
  compilación completa con NeoForge: el entorno no tiene Gradle y el acceso a
  la distribución/dependencias está restringido. Las pruebas de render real y
  multijugador siguen pendientes; hazlas antes de publicar.

## Regeneración del arte
```bash
python3 arte/eclipse_modelos.py --todo
python3 arte/eclipse_efectos.py
python3 arte/verificar.py --muestras
```
Requiere Pillow. Las vistas PNG/GIF son demostraciones técnicas realizadas
con la geometría y los atlas del paquete, no capturas de Minecraft ni
simulaciones de la cadencia completa de una pelea.
