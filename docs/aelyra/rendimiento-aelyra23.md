# Rendimiento de la aelyra.23, y comparación con la .22

**Medido** quiere decir con el juego o el servidor andando. **Calculado** sale de los archivos. Aquí no hay tarjeta de video: **estos números sirven para comparar una versión con otra, no para saber cuántos FPS dará.**

## 1. En corto

- **Los acabados no cuestan nada que se note:** 0,1 % por cuadro.
- **El servidor sigue igual:** 0,9 ms por tick en las peleas, de los 50 que tiene.
- **La memoria no cambió.**
- **El libro en la mano ocupa 16 veces menos** memoria de video.

## 2. Cuánto cuestan los acabados (medido)

En la misma partida, prendiéndolos y apagándolos doce veces en cada lugar. Es la medición más confiable, porque la máquina es la misma.

| Lugar | Sin acabados | Con acabados | |
| --- | --- | --- | --- |
| Catedral, desde la nave | 56,8 ms | 56,9 ms | +0,1 % |
| Santuario, con los pilares a la vista | 26,4 ms | 26,4 ms | +0,1 % |

## 3. La .22 contra la .23 (medido)

Cuatro corridas de cada una, alternando cuál va primero. Milisegundos por cuadro.

| Escena | .22 | .23 | |
| --- | --- | --- | --- |
| Catedral, nave | 42,2 | 43,3 | +2,6 % |
| Catedral, coro | 26,2 | 26,5 | +1,4 % |
| Ruinas | 23,8 | 23,1 | −2,8 % |
| Veinticuatro criaturas | 94,4 | 92,5 | −2,1 % |
| Grimorio en las dos manos | 97,3 | 94,0 | −3,4 % |
| Aelyra quieta, desde arriba | 29,4 | 29,3 | −0,2 % |
| Órbitas, desde arriba | 36,0 | 38,0 | +5,7 % |
| Juicio | 32,7 | 34,0 | +4,0 % |
| Prisión | 23,0 | 24,0 | +4,1 % |
| Eclipse | 23,2 | 24,4 | +5,1 % |
| Sellos | 30,3 | 31,2 | +3,1 % |
| Supernova, desde el suelo | 25,8 | 25,3 | −1,8 % |
| Promesa | 26,4 | 27,0 | +2,1 % |
| Equilibrio | 27,9 | 28,8 | +3,5 % |

**Cómo leerlo:** entre dos corridas de la misma versión ya hay diferencias de hasta un 20 %, así que ninguna de éstas es concluyente. Varias escenas de Aelyra (Órbitas, Juicio, Prisión, Eclipse) salieron entre un 3 y un 6 % más lentas en promedio, y otras no. **No son los acabados,** que se midieron aparte, y el dibujo de Aelyra no cambió. No encontré otra causa y lo más probable es que sea la máquina, pero vale la pena mirarlo con una tarjeta de video.

## 4. Servidor, trozos y memoria

| Qué | .22 | .23 | De dónde sale |
| --- | --- | --- | --- |
| Tick en las peleas, promedio | 0,97 ms | 0,87 ms | Medido. Las peleas son al azar: es el mismo tiempo |
| Mirar si un trozo tiene un dominio | — | 0,00013 ms | Medido, una vez por trozo enviado |
| Rehacer todo lo que se ve en la catedral, 407 secciones | 3,54 s | 3,65 s | Medido, +3 %. Entre corridas de la misma versión varía un 10 % |
| Memoria del juego en la catedral | 462 a 469 MB | 460 a 469 MB | Medido |
| Grimorio ligero en memoria de video | 8 MB | 0,5 MB | Calculado |
| Texturas de los 22 acabados | — | 0,1 MB | Calculado |
| Friso, solo al leer esa página | — | 1,3 MB | Calculado |

## 5. Las criaturas

| | Vértices, .22 | Vértices, .23 |
| --- | --- | --- |
| Sombra | 168 | 336, por la segunda pasada del brillo |
| Medusa Estelar | 264 | 456, por los tentáculos en dos tramos |
| Zorro Lunar | 240 | 264 |

Cada una le toma al procesador menos de 0,02 ms por cuadro. Con gráficos rápidos la Sombra no lleva la segunda pasada.

## 6. Falta

- FPS reales con tarjeta de video, con y sin shaders.
- Una sesión larga y un servidor con muchos otros mods.
