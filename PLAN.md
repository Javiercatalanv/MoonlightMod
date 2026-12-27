# MoonLight: la noche en que cayó el cielo

Mod de Minecraft con temática de cielo nocturno. Un cometa se acerca noche a noche, se parte y sus
fragmentos caen al mundo. No tiene conexión con Aurora.

| | |
| --- | --- |
| Plataforma | NeoForge 21.1.x, Minecraft 1.21.1, Java 21 |
| Identificador | `moonlight_cielo` (no usar `moonlight`: ya lo ocupa la librería Moonlight Lib) |
| Repositorio | Uno nuevo, separado del de Aurora |
| Instalación | Servidor y todos los jugadores |

## Estado

**Todas las etapas están escritas y juntas en `main`** (versión 1.0.0-beta.7). Compilan, pasan las pruebas dentro de
un servidor y se revisaron en capturas de un Minecraft real (rama `capturas`).

**Falta jugarlas entre varias personas:** el hilo rojo entre dos, la pelea con el Eclipse, el equilibrio, el
rendimiento en el servidor y cómo se ve con shaders. Con eso se decide qué cambia antes de la 1.0.

**Cambios respecto al plan:**

- El fragmento usa las partículas del juego. No hay `particle/chispa_cometa`.
- El cristal tiene tres texturas, una por edad, y suelta `esquirla_cristal`, que no estaba en el plan.
- La distancia a camas de 96 bloques vale para quienes están conectados. Las demás camas cuentan como los
  cofres: 48 bloques.
- El portal es horizontal: 12 marcos alrededor de un hueco de 3 por 3. Se usa un fragmento sobre un marco,
  llevando de tres cometas distintos.
- Las estrellas del Eclipse son cuatro faroles de la arena, no las constelaciones de cada jugador.
- La recompensa es el corazón del Eclipse, uno por persona, que convierte la espada lunar en la del Eclipse.
- Se sumaron por pedido del grupo: la grieta por la que entra el cometa, el vigía estelar, la fruta estelar y la
  selenita con su armadura.
- También por pedido del grupo: castillos con Moon Knights y el Moon King, su armadura, y rituales para que vuelvan los jefes.
- La prueba con shaders (1.4) sigue pendiente.

La lista exacta de texturas es `arte/lista.json`, y manda sobre las tablas de más abajo.

## Reglas para los dos agentes

1. Se trabaja **un paso a la vez**. No se empieza el siguiente hasta que Javier lo pruebe en el juego.
2. Cada paso va en su propia rama y termina con el mod compilando.
3. Un identificador publicado **no se cambia nunca**: los bloques desaparecerían de los mundos.
4. Identificadores en minúsculas, sin tildes, sin ñ y con guion bajo.
5. Diseños originales. No se copian texturas de otros mods, juegos ni películas.
6. Si algo de este plan no calza con la realidad, se avisa y se corrige el plan antes de seguir.

### Quién toca qué

| Claude Code | Gemini |
| --- | --- |
| Código Java | `src/main/resources/assets/moonlight_cielo/textures/` |
| Modelos JSON, recetas, botín, traducciones | `arte/` (guiones, fuentes y muestras) |
| Pruebas y verificador de texturas | |

Claude Code deja una textura provisoria de un color para cada objeto. Gemini la reemplaza **con el mismo
nombre y ruta**. Así ninguno espera al otro.

## Guía de arte (Gemini)

- PNG con transparencia, tamaño exacto, sin suavizado de bordes ni semitransparencias, salvo donde se indique.
- Objetos y bloques: 16×16. Luz desde arriba a la izquierda.
- Entre 4 y 7 colores por textura, solo de la paleta.
- Los bloques de cubo completo son opacos y se repiten sin que se note el borde.
- Entregar además `arte/muestras/<paso>.png`: todas las texturas ampliadas ×16 sin suavizar y, para cada
  bloque, un mosaico de 3×3.

### Paleta

| Uso | Colores |
| --- | --- |
| Noche | `#0B1026` `#1B2450` `#2F3E7E` |
| Celeste | `#4F7FD9` `#7FC4F5` `#C9F0FF` |
| Violeta | `#4B2A7B` `#8A5BD1` `#C9A2F2` |
| Rosado | `#E76FB0` |
| Luz lunar | `#FFF6D8` `#FFFFFF` |

## Etapa 0. Base

| Paso | Claude Code | Gemini | Listo cuando |
| --- | --- | --- | --- |
| 0.1 | Proyecto NeoForge, pestaña creativa y compilación automática en GitHub | Icono del mod, 128×128 | El mod aparece en la lista de mods |
| 0.2 | Fragmento de cometa como primer objeto. Verificador que revisa tamaño, paleta y transparencia | `item/fragmento_cometa` | Se ve en la mano y el verificador pasa |

## Etapa 1. El cometa

| Paso | Claude Code | Gemini | Listo cuando |
| --- | --- | --- | --- |
| 1.1 | Ciclo de 8 noches guardado en el servidor. `/moonlight noche <n>` para probar | | Sigue igual tras reiniciar |
| 1.2 | El servidor avisa a cada jugador en qué noche va, también al entrar | | Dos jugadores ven lo mismo |
| 1.3 | Núcleo y estela dibujados en el cielo, más grandes cada noche | `environment/cometa_nucleo` 64×64 y `environment/cometa_estela` 256×64, con semitransparencia | Impresiona al mirarlo |
| 1.4 | Prueba con shaders. Si tapan el cometa, versión alternativa con partículas o un aviso | | Se sabe qué pasa con y sin shaders |

**Decisión:** si el cometa no se ve espectacular, se mejora aquí. Todo lo demás depende de él.

## Etapa 2. La caída

| Paso | Claude Code | Gemini | Listo cuando |
| --- | --- | --- | --- |
| 2.1 | Noche 8: el cometa se parte y caen fragmentos, solo como efecto visual | `particle/chispa_cometa` 8×8 | Se ve bien y no baja los FPS |
| 2.2 | Cráter pequeño en un lugar seguro | `block/roca_cometa`, `block/mineral_cometa` | Nunca cae cerca de una base (ver abajo) |
| 2.3 | Cristales que crecen y plantas luminosas | `block/cristal_cometa`, `block/flor_lunar` | El cráter se ve vivo a la noche siguiente |
| 2.4 | Opciones: largo del ciclo, cantidad de fragmentos y si rompen terreno | | Los cambios se respetan |

**Lugar seguro:** a más de 96 bloques del punto de aparición y de cualquier cama usada, y a más de 48 de
cofres, hornos u otros bloques con contenido. Solo en zonas ya cargadas. Si no hay lugar tras 20 intentos,
el fragmento cae como objeto y no rompe nada.

## Etapa 3. Equipo lunar, versión 0.1

| Paso | Claude Code | Gemini | Listo cuando |
| --- | --- | --- | --- |
| 3.1 | Lingote lunar, bloque y recetas | `item/lingote_lunar`, `block/bloque_lunar` | Se fabrica en supervivencia |
| 3.2 | Espada, pico, hacha, pala y azada. Mejoran con la luna: +0 % en luna nueva, +20 % en luna llena | `item/espada_lunar` y las otras cuatro | La mejora se lee al pasar el mouse |
| 3.3 | Armadura | Cuatro iconos y `models/armor/lunar_layer_1` y `_2`, de 64×32 | Se ve bien puesta |
| 3.4 | Logros, sonidos y revisión de equilibrio | Lo que falte pulir | **Se juega con amigos una semana** |

Con lo que digan tus amigos se ajusta antes de seguir.

## Etapa 4. Observatorio, versión 0.2

| Paso | Claude Code | Gemini | Listo cuando |
| --- | --- | --- | --- |
| 4.1 | Telescopio: se usa de noche y a cielo abierto | `block/telescopio` | Acerca la vista del cielo |
| 4.2 | Tres constelaciones con poder: salto, visión nocturna y rapidez. Una activa a la vez | `gui/observatorio` 256×256 | Se descubren y se activan |
| 4.3 | Constelación propia: cada jugador dibuja hasta 12 estrellas y todos la ven en el cielo | `gui/estrella` 8×8 | Se conserva al reiniciar |
| 4.4 | Hilo rojo: une a dos jugadores que aceptan. Muestra la dirección y permite un viaje por noche | `item/hilo_rojo` | Ambos pueden cortarlo |

## Etapa 5. Criaturas, versión 0.3

Una por paso, cada una terminada antes de empezar la siguiente.

| Paso | Claude Code | Gemini | Listo cuando |
| --- | --- | --- | --- |
| 5.1 | Medusa estelar: pacífica, flota sobre los cráteres | `entity/medusa_estelar` | Aparece sin llenar el mundo |
| 5.2 | Zorro lunar: se domestica con flores lunares | `entity/zorro_lunar` | Sigue a su dueño y no se pierde |
| 5.3 | Sombra: hostil, solo con luna nueva | `entity/sombra` | Es difícil, pero justa |

Primero se hace el modelo, en código o en Blockbench. Gemini recibe la plantilla de la textura ya
desplegada y pinta encima. Sin plantilla, las piezas no calzan.

## Etapa 6. Mar de la Luna, versión 1.0

| Paso | Claude Code | Gemini | Listo cuando |
| --- | --- | --- | --- |
| 6.1 | Portal que se enciende con fragmentos de tres cometas distintos | `block/marco_lunar`, `block/portal_lunar` | Se va y se vuelve sin quedar atrapado |
| 6.2 | Dimensión de islas flotantes, con cielo propio | `block/piedra_lunar`, `block/polvo_lunar` | Se explora sin lag |
| 6.3 | Ruinas y botín | `block/ladrillo_lunar` | Vale la pena recorrerla |
| 6.4 | El Eclipse: apaga las estrellas, y los jugadores las encienden para dañarlo | `entity/eclipse` | Se vence solo o en grupo |
| 6.5 | Recompensa final y pruebas en el servidor | Portada del mod | **1.0** |

## Revisión de cada paso

- [ ] Compila y abre en un mundo nuevo y en uno de la versión anterior.
- [ ] Funciona en un servidor dedicado, no solo en un jugador.
- [ ] El verificador de texturas pasa.
- [ ] Todo tiene nombre en español e inglés.
- [ ] Hay respaldo del mundo antes de actualizar el servidor de los amigos.
