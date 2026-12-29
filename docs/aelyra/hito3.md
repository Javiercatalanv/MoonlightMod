# Hito 3: fases I y II

| Parte | Estado |
| --- | --- |
| Formas, tiempos y daño | **Aprobados por Javier** para las pruebas iniciales |
| La base: zonas, avisos, elección y turnos | **Programada** |
| Fase I: tajo, lluvia lunar y gravedad | **Programada.** Falta que Javier la juegue |
| Fase II | Aprobada, sin programar |
| `REFLEJO_LUNAR` | Pedido por Javier. Sus tiempos están propuestos en la sección 1 y **faltan de aprobar** |

![Fase I](hito3_fase1.svg)

![Fase II](hito3_fase2.svg)

## 1. Los ataques

| Ataque | Fase | N.º | Aviso | Qué hace | Daño |
| --- | --- | --- | --- | --- | --- |
| `TAJO_CRECIENTE` | I y II | 2 | 1,2 s | Como hoy. No cambia | 12 |
| `LLUVIA_LUNAR` | I y II | 5 | 1,3 s | Tensa el arco. Cuatro oleadas de círculos de 2,5 bloques, una cada 0,8 s: uno sobre cada persona y nueve sueltos, con un máximo de 12 por oleada | 8 |
| `GRAVEDAD` | I | 6 | 1,5 s | Atrae por 2 s a quien esté a menos de 18 bloques, y estalla en un radio de 6 | 14 |
| `DANZA` | II | 8 | 1,1 s | Dagas. Tres cortes de 3 bloques de ancho que la cruzan al otro lado de alguien, y un giro de radio 4 donde termina | 10 cada uno |
| `PLUMAS` | II | 7 | 1,1 s | Tres abanicos de 12 líneas. Cada uno cae en los huecos del anterior. Empiezan a 3 bloques de ella: más cerca nunca pegan | 7 |
| `METEORITOS` | II | 9 | 2,5 s | Grita DESCEND. Siempre cinco meteoritos de radio 5: sobre las personas a las que les toca, y el resto repartidos | 18 |
| `REFLEJO_LUNAR` | II | 17 | 2 s | Copias de agua de hasta cuatro personas, que pelean cuerpo a cuerpo | 6 |
| `SERAFINES` | II | 10 | 2 s | Una vez, al llegar a la mitad de la fase. Dos serafines y uno más por persona extra, hasta 5 | Rayo: 6 |

El daño es antes de la armadura y en dificultad normal; en difícil Minecraft lo sube a la mitad más. Cada golpe pega una sola vez por persona, y un escudo lo para, igual que el tajo.

**Cómo se responden entre sí:** a las plumas se les escapa quedándose pegado a ella, y la gravedad castiga justo eso. La lluvia y los meteoritos obligan a moverse, y la danza castiga correr en línea recta.

### Cuántos puede haber

| Ataque | Regla |
| --- | --- |
| Lluvia lunar | Con ocho personas separadas daban 17 por oleada y 34 a la vez. Ahora son **12 por oleada como máximo**, y nunca hay más de dos oleadas: **24**. Primero van los de las personas, hasta ocho; los sueltos llenan lo que queda. Con tres personas o menos no cambia nada |
| Meteoritos | **Siempre cinco.** Con cinco personas o menos, uno sobre cada una y el resto repartidos. Con más, les toca a las cinco que llevan más tiempo sin ser el blanco |
| Plumas | El centro de 3 bloques es **seguro siempre**. Antes la línea alcanzaba a pegar desde 1,4. Cada abanico es una sola zona con sus 12 líneas: si fueran 12, tres abanicos pasarían de 24 |
| Rayo de los serafines | Es un dato de cada serafín y no ocupa lugar entre las 24 |

Dos personas a menos de 6,5 bloques comparten el círculo de la lluvia, y a menos de 12 el meteorito. Así siempre se puede pasar entre dos.

### Los serafines

- Flotan a 1,5 bloques del piso, a 10 de ella, para que se les pueda pegar con espada. 40 de vida cada uno.
- Cada uno marca a alguien con un rayo recto cada 3 segundos, con 1,5 de aviso.
- Mientras quede uno, Aelyra recibe la mitad del daño y solo usa el tajo y la lluvia.
- Al caer el último, ella queda **3 segundos vulnerable**: no se mueve, no ataca y recibe el daño completo.
- Aparecen una sola vez por combate.
- Sin botín, sin experiencia, no se guardan con el mundo y desaparecen con la pelea.

### El reflejo lunar (propuesta)

Aelyra levanta el brazo y lo baja, como el Moon King cuando llama a sus sombras, y del piso salen copias de agua de quienes pelean.

| Momento | Ticks | Qué pasa |
| --- | --- | --- |
| Aviso | 0 a 40 | El gesto. Se forma un charco a 4 bloques de cada persona copiada. Es solo dibujo. Los 40 ticks son los mismos del llamado del Moon King |
| Salen | 40 a 60 | Se levantan del charco. Todavía no pegan ni se les puede pegar |
| Se recupera | 60 a 80 | Ella vuelve a moverse. En total son **4 segundos** |
| Pelean | hasta 500 | **25 segundos** desde que terminan de salir. Después se deshacen en medio segundo |
| Descanso | 900 | 45 segundos desde que se fue la última, antes de poder repetirlo |

| | |
| --- | --- |
| Cuántas | Una por persona, cuatro como máximo. Con más, por turno |
| Vida y daño | 20 y 6. Sin armadura |
| Golpe | Levanta el brazo 14 ticks y pega a 2,5 bloques, solo si la persona sigue ahí. Un golpe cada 2 segundos. En 14 ticks se alcanza a salir caminando |
| Velocidad | Un poco menos que caminar: alcanza a quien se detiene a pelear, no a quien se va |
| A quién busca | A la persona que copia. Si murió o se fue, a la más cercana. Cualquiera puede pegarle |
| Aspecto | La skin de esa persona, en agua translúcida. Sin armadura, objetos ni encantamientos |
| Qué deja | Nada: ni botín ni experiencia, y no pone agua. No se guarda con el mundo |
| Mientras viven | Aelyra solo usa el tajo y la lluvia, y recibe el daño normal |
| Con los serafines | Nunca a la vez. Si llega el momento de los serafines y quedan reflejos, **se deshacen en el aviso de los serafines**. Si esperaran, un grupo fuerte podría terminar la fase sin verlos |
| Cuándo se van todos | Al cambiar de fase, al terminar el combate, y si se cierra el servidor |

## 2. ¿Se pueden esquivar?

`herramientas/PruebaAtaques.java` mide la fase I y `hito3.py` la fase II. Las dos simulan personas que **solo caminan**, con 0,3 s de reacción y 150 ms de conexión, desde muchos lugares, solas, cuatro juntas y ocho repartidas.

| Ataque | Le pega a quien camina | Le pega a quien se queda quieto | Con 0,55 s de reacción | Con 0,75 s |
| --- | --- | --- | --- | --- |
| Lluvia lunar | A nadie | A todos | A nadie | A todos |
| Gravedad | A nadie | A la mitad | A nadie | A nadie |
| Plumas | A nadie | A casi la mitad | A nadie | A nadie |
| Danza | A nadie | A todos | A nadie | A todos |
| Meteoritos | A nadie | A todos | A nadie | A nadie |
| Serafines, con y sin lluvia | A nadie | | A nadie | A nadie |

**La simulación y el juego usan exactamente las mismas ventanas,** porque son la misma clase: `Zona` dice cuándo pega y dónde, `Lluvia` y `Gravedad` cuándo nace cada una. La prueba no tiene números propios y corre en cada compilación. Además, dentro de Minecraft se comprueba que a quien se queda quieto le peguen en los ticks 26, 42, 58 y 74 de la lluvia y en el 70 de la gravedad, y en ninguno más. Cada ataque de la fase II pasa a esa misma prueba al programarse.

«Quieto» es una persona sola, partiendo desde un lugar al azar cerca de ella.

Es una cuenta, no una pelea: la simulación sabe exactamente hacia dónde ir. Sirve para saber que **siempre hay salida**, no si se siente bien. Eso lo decide Javier jugando.

## 3. El ritmo

- Descansa 1,2 s entre ataques. No repite el mismo dos veces seguidas. Si es el único posible, primero se acerca por 2 segundos más.
- Elige según la distancia: tajo y danza si hay alguien cerca, lluvia y plumas si están lejos, gravedad si hay alguien a menos de 6 bloques.
- **El blanco rota:** le toca a quien lleva más tiempo sin serlo. Sigue a esa persona hasta atacarla.
- Un solo ataque de ella a la vez. Lo único que se cruza es el rayo de los serafines.

**La vida** es 2.000, más 1.000 por cada persona después de la primera. Pegándole un tercio del tiempo, cerca de un minuto por cada una de estas fases.

**Mientras no esté la fase II,** desde el 75 % de vida Aelyra usa el tajo y la lluvia.

## 4. Cómo está construido

| Pieza | Por qué |
| --- | --- |
| **Una clase por ataque** en `logica/celestial`, como `Tajo`, y `Aelyra` solo elige y avanza | Hecho para la fase I |
| **Segundo dato sincronizado, `ZONAS`:** hasta 24 zonas con forma, lugar, giro, tick de inicio y tick del golpe | En la lluvia y en la danza cada paso apunta a donde está la gente en ese momento, y el cliente no lo puede adivinar. Quien se reconecta las ve igual. Viaja solo cuando nace o se borra alguna |
| **Avisos en el piso para tres formas:** arco, círculo y pasillo | Hecho, en `ZonasPiso`. El pasillo espera a la danza y a los serafines. Mantienen el borde doble que se lee sobre el piso oscuro y el claro |
| **La atracción se calcula en el juego de cada persona** | El movimiento lo maneja el cliente; empujarlo desde el servidor cada tick se siente a tirones. El daño lo sigue decidiendo el servidor |
| **Meteoritos propios** | Los del cometa dejan botín y rompen el terreno. Se reutiliza solo el dibujo; el golpe es una zona más y no toca bloques |
| **`serafin_lunar`** como criatura | Necesita vida y que se le pueda pegar |
| **`pluma_lunar` no hace falta** | Las plumas salen de una cuenta. Serían 36 criaturas por ataque para dibujar líneas rectas |

**Los shaders obligan a algo:** con MakeUp los avisos se ven blancos, sea cual sea su color. Cada ataque tiene que reconocerse por la **forma y el sonido**, y el color es solo ayuda.

## 5. Lo que necesita ChatGPT

Javier ya aprobó los tiempos, salvo los de `REFLEJO_LUNAR`. Las duraciones son en ticks, y cada animación dura exactamente el total. `LLUVIA_LUNAR` y `GRAVEDAD` ya existen en el juego: al agregar su clip con ese nombre a `aelyra.json` se usan solos. Mientras tanto Aelyra queda en reposo.

| Animación | Aviso | Ejecuta | Recupera | Total | Qué se ve |
| --- | --- | --- | --- | --- | --- |
| `LLUVIA_LUNAR` | 26 | 48 | 20 | 94 | Tensa el arco y suelta cuatro veces, en 0, 16, 32 y 48 |
| `GRAVEDAD` | 30 | 40 | 24 | 94 | Junta las manos, atrae, y abre los brazos en el tick 70 |
| `DANZA` | 22 | 87 | 30 | 139 | Cortes en 22, 48 y 74; giro en 106 |
| `PLUMAS` | 22 | 59 | 19 | 100 | Abre las cuatro alas en 22, 40 y 58 |
| `METEORITOS` | 50 | 10 | 30 | 90 | Levanta un brazo y grita; lo baja en 50 |
| `SERAFINES` | 40 | 0 | 20 | 60 | Llama hacia arriba |
| `REFLEJO_LUNAR`, sin aprobar | 40 | 20 | 20 | 80 | Levanta el brazo, lo baja en 40 y las copias salen |

- Un sonido de aviso **distinto para cada ataque**, que se reconozca sin mirar. Los de la lluvia y la gravedad son provisorios, de Minecraft, y están juntos en `Escena`: `lluviaSuelta`, `gravedadAvisa`, `gravedadTira` y `golpeZona`.
- La voz «DESCEND», con el origen y la licencia de quien la haga.
- El arco, las dagas, el segundo par de alas y el serafín: cuerpo, textura y reposo.
- **El cuerpo queda oscuro con BSL y Complementary,** sobre todo la cara y el vestido: de noche esos paquetes iluminan poco a las criaturas. Se arregla subiendo el brillo propio en `aelyra_brillo`. Con MakeUp y sin shaders se ve bien.
- **Al empezar un ataque la pose salta** desde donde vaya el reposo al primer cuadro del clip. Convendría mezclarlas por unos 4 ticks en `ModeloAelyra`.
- El reflejo: cómo se ve el agua sobre la skin, el charco, cómo sale y cómo se deshace.

## 6. Orden y pruebas

1. La base: `ZONAS`, las tres formas del aviso y el que elige ataques. El tajo tiene que quedar idéntico.
2. Lluvia, y después gravedad. **Javier juega la fase I. Aquí estamos.**
3. Danza, plumas y meteoritos, de a uno.
4. Reflejo lunar.
5. Serafines. **Javier juega la fase II.**

Cada ataque llega con sus pruebas: los bordes exactos, un golpe por persona, que servidor y cliente den la misma zona, y que haya salida desde todos los lugares. Además: los meteoritos no cambian ni un bloque ni dejan botín, y los serafines no quedan después de una derrota, una victoria o un cierre del servidor.

## 7. Riesgos

| Riesgo | Qué haría |
| --- | --- |
| Los obeliscos están a 35 bloques del centro y la danza la mueve hasta 14 por corte | Acortar el corte si hay algo en el camino |
| En grupos grandes, ocho círculos apuntados más los sueltos llenan el piso | Si dos personas están juntas comparten uno. La simulación con ocho no encontró encierros |
| Alguien con mala conexión en la gravedad | El tirón ocurre en su propio juego, sin saltos. Lo que se atrasa es solo el golpe |
| Alguien vuelve a conectarse en pleno ataque | Ve el aviso completo. Además Minecraft lo protege unos segundos al entrar |
| Demasiadas cosas que aprender de golpe | La fase I solo agrega dos ataques |

## 8. Decisiones de Javier

| Decisión | Estado |
| --- | --- |
| Formas, tiempos y daño | **Aprobados** para las pruebas iniciales |
| Vida de 2.000, más 1.000 por persona extra | **Aprobada** |
| Serafines una vez por combate, mitad del daño mientras vivan y 3 segundos vulnerable después | **Aprobado** |
| El blanco rota | **Aprobado** |
| Tiempos del reflejo lunar, y que los reflejos se deshagan al llegar los serafines | Pendiente: sección 1 |
