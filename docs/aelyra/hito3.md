# Propuesta del hito 3: fases I y II

**Nada de esto está programado.** Son las formas, los tiempos y el daño para que Javier los apruebe, como se hizo con el tajo, y lo que hay que construir por debajo.

![Fase I](hito3_fase1.svg)

![Fase II](hito3_fase2.svg)

## 1. Los ataques

| Ataque | Fase | N.º | Aviso | Qué hace | Daño |
| --- | --- | --- | --- | --- | --- |
| `TAJO_CRECIENTE` | I y II | 2 | 1,2 s | Como hoy. No cambia | 12 |
| `LLUVIA_LUNAR` | I | 5 | 1,3 s | Tensa el arco. Cuatro oleadas de círculos de 2,5 bloques, una cada 0,8 s: uno sobre cada persona y nueve sueltos | 8 |
| `GRAVEDAD` | I | 6 | 1,5 s | Atrae por 2 s a quien esté a menos de 18 bloques, y estalla en un radio de 6 | 14 |
| `DANZA` | II | 8 | 1,1 s | Dagas. Tres cortes de 3 bloques de ancho que la cruzan al otro lado de alguien, y un giro de radio 4 donde termina | 10 cada uno |
| `PLUMAS` | II | 7 | 1,1 s | Tres abanicos de 12 líneas. Cada uno cae en los huecos del anterior | 7 |
| `METEORITOS` | II | 9 | 2,5 s | Grita DESCEND. Cinco meteoritos de radio 5, uno sobre cada persona y el resto repartidos | 18 |
| `SERAFINES` | II | 10 | 2 s | Una vez, al llegar a la mitad de la fase. Dos serafines y uno más por persona extra, hasta 5 | Rayo: 6 |

El daño es antes de la armadura y en dificultad normal; en difícil Minecraft lo sube a la mitad más. Cada golpe pega una sola vez por persona, y un escudo lo para, igual que el tajo.

**Cómo se responden entre sí:** a las plumas se les escapa quedándose pegado a ella, y la gravedad castiga justo eso. La lluvia y los meteoritos obligan a moverse, y la danza castiga correr en línea recta.

### Los serafines

- Flotan a 1,5 bloques del piso, a 10 de ella, para que se les pueda pegar con espada. 40 de vida cada uno.
- Cada uno marca a alguien con un rayo recto cada 3 segundos, con 1,5 de aviso.
- Mientras quede uno, Aelyra recibe la mitad del daño y solo usa el tajo y la lluvia.
- Al caer el último, ella queda 3 segundos sin defenderse. Es el premio.
- Sin botín, sin experiencia, no se guardan con el mundo y desaparecen con la pelea.

## 2. ¿Se pueden esquivar?

`hito3.py` simula personas que **solo caminan**, con 0,3 s de reacción y 150 ms de conexión, desde muchos lugares, solas, cuatro juntas y ocho repartidas.

| Ataque | Le pega a quien camina | Le pega a quien se queda quieto | Con 0,55 s de reacción | Con 0,75 s |
| --- | --- | --- | --- | --- |
| Lluvia lunar | A nadie | A todos | A nadie | A todos |
| Gravedad | A nadie | A la mitad | A nadie | A nadie |
| Plumas | A nadie | A casi la mitad | A nadie | A nadie |
| Danza | A nadie | A todos | A nadie | A todos |
| Meteoritos | A nadie | A todos | A nadie | A nadie |
| Serafines, con y sin lluvia | A nadie | | A nadie | A nadie |

«Quieto» es una persona sola, partiendo desde un lugar al azar cerca de ella.

Es una cuenta, no una pelea: la simulación sabe exactamente hacia dónde ir. Sirve para saber que **siempre hay salida**, no si se siente bien. Eso lo decide Javier jugando.

## 3. El ritmo

- Descansa 1,2 s entre ataques, como hoy. No repite el mismo dos veces seguidas, salvo que solo quede uno posible.
- Elige según la distancia: tajo y danza si hay alguien cerca, lluvia y plumas si están lejos, gravedad si hay alguien a menos de 6 bloques.
- **El blanco rota.** Hoy siempre va contra el más cercano; en grupo el resto no tendría nada que esquivar.
- Un solo ataque de ella a la vez. Lo único que se cruza es el rayo de los serafines.

**La vida queda corta.** Con 1.200, cada una de estas fases dura unos 37 segundos si se le pega un tercio del tiempo: alcanzan siete ataques, y en la fase II hay cinco distintos más los serafines. Varios no se llegarían a ver. **Propongo 2.000, más 1.000 por persona extra:** cerca de un minuto por fase. Son dos números de configuración, no código.

## 4. Lo que hay que construir

| Pieza | Por qué |
| --- | --- |
| **Una clase por ataque** en `logica/celestial`, como `Tajo`, y `Aelyra` solo elige y avanza | Hoy hay un solo ataque escrito dentro de la criatura |
| **Segundo dato sincronizado, `ZONAS`:** hasta 24 zonas con forma, lugar, giro, tick de inicio y tick del golpe | En la lluvia y en la danza cada paso apunta a donde está la gente en ese momento, y el cliente no lo puede adivinar. Quien se reconecta las ve igual. Viaja solo cuando cambia: unas 5 veces por ataque |
| **Avisos en el piso para tres formas:** arco, círculo y pasillo | Hoy solo dibuja el arco. Mantienen el borde doble que se lee sobre el piso oscuro y el claro |
| **La atracción se calcula en el juego de cada persona** | El movimiento lo maneja el cliente; empujarlo desde el servidor cada tick se siente a tirones. El daño lo sigue decidiendo el servidor |
| **Meteoritos propios** | Los del cometa dejan botín y rompen el terreno. Se reutiliza solo el dibujo; el golpe es una zona más y no toca bloques |
| **`serafin_lunar`** como criatura | Necesita vida y que se le pueda pegar |
| **`pluma_lunar` no hace falta** | Las plumas salen de una cuenta. Serían 36 criaturas por ataque para dibujar líneas rectas |

**Los shaders obligan a algo:** con MakeUp los avisos se ven blancos, sea cual sea su color. Cada ataque tiene que reconocerse por la **forma y el sonido**, y el color es solo ayuda.

## 5. Lo que necesita ChatGPT

Las duraciones son en ticks, y cada animación dura exactamente el total.

| Animación | Aviso | Ejecuta | Recupera | Total | Qué se ve |
| --- | --- | --- | --- | --- | --- |
| `LLUVIA_LUNAR` | 26 | 48 | 20 | 94 | Tensa el arco y suelta cuatro veces, en 0, 16, 32 y 48 |
| `GRAVEDAD` | 30 | 40 | 24 | 94 | Junta las manos, atrae, y abre los brazos en el tick 70 |
| `DANZA` | 22 | 87 | 30 | 139 | Cortes en 22, 48 y 74; giro en 106 |
| `PLUMAS` | 22 | 59 | 19 | 100 | Abre las cuatro alas en 22, 40 y 58 |
| `METEORITOS` | 50 | 10 | 30 | 90 | Levanta un brazo y grita; lo baja en 50 |
| `SERAFINES` | 40 | 0 | 20 | 60 | Llama hacia arriba |

- Un sonido de aviso **distinto para cada ataque**, que se reconozca sin mirar.
- La voz «DESCEND», con el origen y la licencia de quien la haga.
- El arco, las dagas, el segundo par de alas y el serafín: cuerpo, textura y reposo.
- **No animar todavía** hasta que Javier apruebe los tiempos.

## 6. Orden y pruebas

1. La base: `ZONAS`, las tres formas del aviso y el que elige ataques. El tajo tiene que quedar idéntico.
2. Lluvia, y después gravedad. **Javier juega la fase I.**
3. Danza, plumas y meteoritos, de a uno.
4. Serafines. **Javier juega la fase II.**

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

1. Las seis formas, los tiempos y el daño.
2. Subir la vida a 2.000, más 1.000 por persona extra.
3. Que los serafines salgan una sola vez por pelea, y que ella reciba la mitad del daño mientras vivan.
4. Que el blanco rote entre las personas.
