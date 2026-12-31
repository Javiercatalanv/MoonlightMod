# Aelyra.25: vestigios, recolección y acabados

Versión privada **1.0.0-beta.15-aelyra.25**, rama `feat/aelyra-25`, que sale de la aelyra.24 (`c4e71ba`). **No se publicó nada y `main` no se tocó.** Las reglas están en `contrato.md`, sección 29.

## 1. Qué se integró

| Parte | Resultado |
| --- | --- |
| Vestigios y huellas | Las 33 plantillas de V5, en los cuatro giros, solo en terreno nuevo del Mar de la Luna |
| Telescopio | El modelo de 40 piezas con sus 7 texturas. Receta, choque y función, los de antes |
| Santuario | Tres minutos para llevarse materiales tras cada victoria legítima, y restauración completa antes de otra pelea |
| Acabados y glifos | Los siete acabados y los 16 glifos se conservan al sacarlos y construir con ellos en cualquier parte |
| Gemas con MakeUp | Ya no quedan blancas. Con los demás, igual que en la aelyra.24 |

No cambiaron balance, premios, voces, Juicios, relatos, logros, el Cristal del Eclipse ni los tronos. Las imágenes de referencia no van en el JAR.

## 2. Decisiones y conflictos

| Conflicto | Solución |
| --- | --- |
| Sumar vestigios a las ruinas que ya había subía el botín | Comparten presupuesto: la ruina pequeña bajó de una en 26 a una en 56. En total hay casi los mismos cofres por zona |
| Junto a terreno viejo un vestigio quedaría cortado | Solo sale si todos sus trozos son nuevos |
| Un solo sorteo del templo casi nunca calza | Se respetó el peso del paquete. Queda muy raro: está en `pendientes-aelyra25.md` |
| Guardar el mundo por cada bloque recogido es carísimo | Una bitácora de un renglón por bloque, escrita antes de entregarlo |
| Los acabados eran solo dibujo del santuario | Una marca en la pila y otra en el trozo. **No hizo falta ningún bloque nuevo** |
| Las gemas con MakeUp | Otro modo de dibujo solo para ese paquete. Probarlo con todos apagaba las de BSL y Complementary |
| Quien vence con comandos de prueba | No recibe recolección |

## 3. Pruebas

**Automáticas, todas bien en la misma corrida:** 44 pruebas dentro de Minecraft, las de lógica, 18 vueltas del santuario en un servidor dedicado (cuatro nuevas) y cuatro mundos de vestigios.

### Vestigios y huellas

| Qué se comprobó | Resultado |
| --- | --- |
| Las 33 plantillas en los cuatro giros, puestas a mano | 132 colocadas, 42 100 bloques iguales a la plantilla. Ningún bloque o propiedad desconocida, nada sin sostén y ningún objeto suelto |
| Las mismas, generadas solas | Una de cada familia en cada giro, enteras y con sus cofres sin abrir |
| Relieve calculado contra el real | 616 columnas iguales |
| Mundo recorrido en órdenes opuestos | El mismo resultado |
| Terreno guardado a medio generar, descargado y terminado después | 72 de 72 vestigios enteros |
| Mundo hecho con la aelyra.24 | Nada cambió en lo viejo, nada quedó a medias en el borde, y lejos sí salen |
| Costo | 1 ms por candidato. Entre 4 y 7 ms por trozo en total |

**Un error grave que apareció aquí y quedó corregido.** Al explorar, Minecraft guarda terreno a medio hacer. Al terminarlo más tarde, el vestigio se perdía: de 72 salían 23. Las primeras pruebas no lo vieron porque generaban todo de una vez. Se notó en una captura donde faltaba un puesto. Ahora hay una prueba para eso.

**Densidad,** en 490 000 trozos con una semilla. De 10 000 cuadros quedan 7 533 candidatos: el resto está cerca de catedrales o Ruinas Celestiales.

| Familia | Sorteados | Puestos | Sin terreno | Cerca de una ruina pequeña o de la llegada |
| --- | --- | --- | --- | --- |
| Campamento | 2 441 | 782 | 1 564 | 95 |
| Jardín | 2 254 | 627 | 1 549 | 78 |
| Observatorio | 1 448 | 275 | 1 123 | 50 |
| Puesto | 1 024 | 150 | 846 | 28 |
| Templo | 366 | 25 | 323 | 18 |
| **Total** | **7 533** | **1 859** | **5 405** | **269** |

Es un vestigio cada 264 trozos. En 1 600 trozos salieron 32 huellas, una cada 50. **El templo sale uno cada 19 600 trozos.**

**Botín:** en esos 1 600 trozos se pusieron 9 de las 34 ruinas pequeñas sorteadas. Con eso, antes había alrededor de un cofre cada 98 trozos y ahora uno cada 105. Es una estimación, porque 9 son pocas.

### Botín individual

Con **Lootr 1.11.38.128** en un servidor dedicado: 11 cofres de vestigios, dos personas, y en los 11 cada una vio lo suyo. Después de alejarse, reconectarse y reiniciar el servidor siguió igual, sin repetirse. Uno de los cofres está justo en el borde de su trozo.

### Recolección

| Qué se comprobó | Resultado |
| --- | --- |
| Sacar todo lo permitido | 9 830 bloques. Desde los 7 656 lugares donde se puede estar de pie se sigue saliendo a pie |
| Llegar a los acabados altos con un pico | 392 de 392 |
| Antes de que termine la escena, y después de los 3 600 ticks | No se saca nada |
| Altar, trono, obeliscos, sellos, camino y ventanas de roca fuera de orden | No se dejan |
| Explosiones, herramientas que rompen a la redonda, picar de lejos, creativo y poner bloques | No se puede |
| Irse, morir, desconectarse y volver | Solo vuelve quien se desconectó |
| Corte de golpe y cierre normal | Sigue donde iba, sin repetir lo entregado |
| Segunda victoria | Santuario entero otra vez, y otros tres minutos |
| Victoria con comandos | Sin recolección |
| En el juego, con la mano | La persona sacó sus bloques y vio el aviso con el tiempo |

### Acabados y glifos

- Poner, sacar, empujar con pistón, cambiar por otro bloque, volar y reiniciar: el acabado sigue o se borra como corresponde. Una linterna común nunca se contagia.
- Recargar recursos, ir al Mar y volver: siguen los mismos.
- **Con dos juegos conectados,** 100 ms de atraso y un borde de trozo en medio: las dos personas ven los tres que puso una. Quien se va y vuelve los ve, y al romper uno se apaga para las dos.

### Shaders, tronos y lo de antes

- **MakeUp:** las gemas en reposo pasaron de blanco puro (251 de 255, sin color) a su violeta, y ahora se nota el despertar. En BSL, Complementary y sin shaders miden lo mismo que en la aelyra.24.
- Los acabados, los glifos, el telescopio, un jardín y un templo se miraron con MakeUp, BSL y Complementary.
- **Photon no cargó** y no cuenta como probado. **El informe de la aelyra.24 decía que sí, y estaba mal.** Está en `pendientes-aelyra25.md`.
- La fase III, la fase IV, Eternal Eclipse, el juramento, los premios y el despertar de los tronos se repitieron con conexión lenta: 0, 100 y 300 ms.

**Un fallo que no se repitió:** en una de las dos corridas con dos juegos, la cuarta tecla de Eternal Eclipse llegó tarde al servidor y el golpe entró. El código de la corona no cambió desde la aelyra.24. La prueba esperaba un tiempo fijo; ahora espera la tecla, y pasó entera. La causa más probable es que el computador iba lento.

## 4. Cómo repetirlas

| Qué | Con qué |
| --- | --- |
| Todo lo automático | Subir la rama: corre `armar.yml` |
| Solo una parte | Rama `suelto`, con `[prueba]`, `[vestigios]`, `[botin]` o `[vuelta 15 16 17 18]` en el mensaje |
| Dentro del juego | Rama `vistas`, con `[aelyra25]`, `[tronos]`, `[dominios]` o `[red]`. Con `[shaders]` además, en cada paquete |
| Sin Minecraft | `PruebaVestigios` y `PruebaCosecha`, en `herramientas` |

## 5. Lo que no se probó

- Ninguna tarjeta de video. **Nada de esto valida FPS reales.**
- Photon.
- El mod de botín de tu servidor, si no es Lootr.
- Mods de protección o de construcción junto con la recolección y los acabados.
- Una partida entera en supervivencia.
