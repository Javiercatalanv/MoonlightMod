# Aelyra.21: Eternal Eclipse

Versión privada **1.0.0-beta.15-aelyra.21**, rama `feat/aelyra-21`, que sale de la aelyra.20. **No se publicó nada y `main` no se tocó.** Las reglas están en `contrato.md`, sección 25, y el balance en `balance.md`, sección 6.

Los 80 archivos del paquete calzaban con la aelyra.20, así que no se pisó ningún avance. Los números, modelos, texturas y sonidos son los del paquete. Reescribí la parte del servidor y la de los efectos.

## 1. Lo que corregí

**Reglas y abusos**

| Antes | Ahora |
| --- | --- |
| Una defensa podía anular o devolver Órbitas, zonas, rayos de serafín, explosiones y magia | Solo golpes de cerca y proyectiles |
| El barrido de Lunaris podía cobrar la deuda en alguien a quien no se apuntó | Cobra solo el blanco principal |
| Los 4 puntos de la deuda valían 8 contra Aelyra, y más con más personas | Valen 4 siempre |
| Si el mundo volvía a una copia anterior, la espera podía quedar larguísima | Nunca pasa de una recarga |
| La defensa gastada contra lo que no era no se veía | El indicador se actualiza |

**Efectos**

| Pendiente de EMPEZAR.md | Cómo quedó |
| --- | --- |
| La deuda seguía al blanco y desaparecía si moría | Queda fija donde pegó el golpe |
| El paso de perla a oscuro era de todas a la vez | Va pluma por pluma, desde el hombro izquierdo |
| Motas y estelas de reserva | En uso: deuda, tregua, hoja de Lunaris y doble hilo de la flecha |
| Solapamiento | Las seis alas esconden las cosméticas, los élitros y la capa |
| Las alas propias no se veían con una cámara externa | Se ven |
| Quien llegaba a la mitad | Ve las alas en el momento en que van |
| Mezcla de sonido | Los siete sonidos nuevos están al nivel de los demás. Falta oírlos en una pelea |
| FPS | Sección 3 |

## 2. Pruebas

**En el servidor y automáticas:**

- 40 pruebas dentro de Minecraft y **trece vueltas** en un servidor dedicado. Las dos últimas son nuevas:
  - **12:** el secreto sin alma, quitándosela en el camino y con todo; las tres defensas; lo que no se detiene; la deuda con espada, arco y contra Aelyra; el barrido y las flechas de antes; la tregua; morir, reconectarse y cambiarse la corona para saltarse la espera; órdenes sin sentido.
  - **13:** cerrar el servidor y volver. El secreto, la corona y las esperas siguen.
- Las tres pruebas de reglas del paquete.

Una de las pruebas de antes, la de las Órbitas, falló una sola vez porque una persona de prueba no llegó a su lugar, y arrastró a otra. No es de Eternal Eclipse y no se repitió en las dos corridas siguientes. No encontré la causa: si vuelve a pasar, ahora dice cuál fue.

**Dentro del juego:**

- Las teclas Z, X y V abren las seis alas de verdad. Miré el reflejo del estanque, los espíritus, las alas, el indicador, la deuda, la flecha y la tregua.
- **Dos juegos conectados, con 100 ms de atraso:** las defensas llegan a tiempo, las dos personas ven las alas en el mismo momento, y quien se va a la mitad y vuelve las encuentra donde van. Al cobrar la deuda se cierran para las dos.
- Una persona a 0 y a 300 ms: la pelea contra Aelyra sigue igual.

## 3. Rendimiento

Sin tarjeta de video, con la misma cámara de cerca y el tiempo detenido:

| | Promedio por cuadro | 95 de cada 100 |
| --- | --- | --- |
| Alas cosméticas de siempre | 19,2 ms y 26,0 ms, en dos vueltas | 23,1 y 31,8 ms |
| **Seis alas** | 22,7 ms y 27,0 ms | 28,0 y 33,6 ms |

Son **entre 1 y 3,5 ms más**, según la vuelta, mientras están abiertas. Es un caso exigente: la persona de cerca y todo dibujado por el procesador. Con tarjeta de video hay que medirlo.
