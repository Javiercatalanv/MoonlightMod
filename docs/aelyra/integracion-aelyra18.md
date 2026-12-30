# Aelyra.18: informe de implementación

Versión privada **1.0.0-beta.15-aelyra.18**, rama `feat/aelyra-18`, que sale de aelyra.17 (`e502ef8`). **No se publicó nada y `main` no se tocó.**

## 1. Resultado por objetivo

| Objetivo | Resultado |
| --- | --- |
| 1 · Cierre audiovisual | Hecho. Parche adaptado, cuatro gestos, plumas, brillo y siete momentos de sonido |
| 2 · Oro divino | Hecho. Dos por persona y victoria, con las protecciones de los otros premios |
| 3 · Balance | Hecho para Lunaris y la Luz Eterna. Tabla y mediciones en `balance.md` |
| 4 · Alma y recetas | Hecho. Un alma, un arma. Veinte recetas nuevas y tres capítulos del libro. `recetas.md` |
| 5 · Alas y halo | Hecho, sin dependencias. Reglas en `contrato.md`, sección 22 |
| 6 · Correcciones | Hechas las de la tabla de abajo |

Los dos Juicios experimentales y las habilidades de las reliquias **no están en el JAR**.

## 2. Lo que adapté del parche del cierre

- **Se aplicó entero.** Agregué el paso suave del brillo entre momentos: al caer saltaba de 0,12 a 0,56.
- **La caída** parte de la pose agotada y se mezcla en 14 ticks, no en 5. Antes se enderezaba de golpe.
- **Los sonidos** los manda el servidor en vez de calcularlos en cada juego. Así no hay que recordar cuáles ya sonaron.
- **Las plumas** siguen cayendo aunque Aelyra ya no esté.

## 3. Problemas encontrados y corregidos

| Problema | Arreglo |
| --- | --- |
| **El «oro divino» ya se podía picar en las ruinas del Mar de la Luna.** Mi propuesta anterior decía lo contrario: estaba equivocada | El premio es un objeto nuevo. El bloque se llama ahora «Greca dorada» |
| **El borde claro del estanque.** La textura de brillo tenía color donde era transparente, y se sumaba como luz | Limpié esas dos texturas. El verificador ahora lo detecta en cualquier brillo |
| Se veía la manga por encima de las hombreras | Las placas suben y cubren |
| Al agacharse, los brazos asomaban por delante | Las hombreras los siguen |
| Un premio igual a otro que ya se tenía esperaba un lugar libre | Se apila |
| El subtítulo decía «Rey lunar» | Dice «Moon King» |

Aelyra, Lunar Goddess y Moon King quedan iguales en todos los textos. «Vaelkor» se usa solo en la historia y en la fase IV.

## 4. Pruebas

### Automáticas

- 39 pruebas dentro de Minecraft, cuatro de ellas nuevas: ranuras, muerte, recetas y balance.
- **Nueve vueltas completas** en un servidor dedicado, con 1, 2, 3, 4 y 8 personas simuladas.
- **Premios:** en la prueba al azar, 33 victorias dieron 33 almas y 66 de oro divino, y 8 personas, 8 coronas. Las 8 alas puestas siguieron siendo 8 tras muertes, desconexiones y cierres.
- **Ranuras:** 4.000 clics al azar sin repetir ni perder. Con y sin `keepInventory`, y al volver del End.
- **Cierre:** cada sonido una vez. Quien se reconecta en la pausa no oye lo anterior.

### Con juegos reales conectados y manejados por un programa

- 0 y 300 ms con una persona, y 100 ms con dos.
- Sol se desconectó en pleno segundo tajo y volvió a mitad de la última mirada, sin verla desde el principio.
- Las dos vieron las alas y el halo de Sol, también cada vez que volvió.
- Un alma, una corona y dos de oro divino para cada una.

### Mirado en capturas

Cierre, armadura, ranuras, estanque, y alas y halo de pie, agachado, nadando y planeando con élitros. Sin shaders y con MakeUp, BSL y Complementary. Las capturas con shaders son de antes de limpiar el estanque.

## 5. Sin comprobar

- Personas de verdad, Windows, tarjeta de video y FPS. No se repitió la medición de tiempos.
- Cómo suenan las respiraciones y las alas. Se usaron las fuerzas de ChatGPT, sin escucharlas.
- Las alas en movimiento, al caminar, correr y pasar de una postura a otra: se miraron en cada postura, quietas.
- Con mods que cambien los élitros o la capa.
