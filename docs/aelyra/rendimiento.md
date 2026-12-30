# Rendimiento de la aelyra.19

Cada dato dice de dónde sale:

- **Medido:** un programa lo midió con el juego o el servidor andando.
- **Leído:** sale del código y no se midió.
- **Falta:** necesita una tarjeta de video o personas.

## 1. En corto

- **El servidor trabaja muy poco:** cerca de 0,3 a 0,6 ms por tick en la pelea, de los 50 que tiene. Ocho personas cuestan casi lo mismo que una.
- **La memoria no crece** y no queda ninguna criatura después de 16 peleas seguidas.
- **Los cuadros por segundo no cambiaron** respecto a la aelyra.18. Lo que optimicé no se nota con todo en pantalla.
- **No sé cuántos FPS dará en un computador de verdad.** Aquí no hay tarjeta de video.

## 2. Servidor (medido)

Un servidor dedicado, con el tiempo acelerado y personas simuladas. No incluye mover ni mostrar criaturas a personas reales.

| Momento | 1 persona, promedio | 1 persona, 99 % | 8 personas, promedio | 8 personas, 99 % |
| --- | --- | --- | --- | --- |
| Fase I | 0,57 ms | 1,84 | 0,47 ms | 0,92 |
| Fase II | 0,56 | 1,80 | 0,43 | 0,76 |
| Fase III | 0,52 | 0,92 | 0,36 | 0,63 |
| Eclipse | 0,32 | 0,60 | 0,30 | 0,52 |
| Sellos | 0,31 | 0,58 | 0,30 | 0,53 |
| Supernova | 0,39 | 0,87 | 0,35 | 0,61 |
| Cierre | 1,07 | 1,48 | 0,33 | 0,56 |
| Desenlace | 0,33 | 0,85 | 0,29 | 0,48 |

La persona sola se midió primero, con el servidor recién abierto. Por eso ocho parecen más baratas que una.

### Los tirones

Hay algunos ticks largos, y busqué la causa de cada uno de más de 20 ms:

| Cuánto | Causa |
| --- | --- |
| 201 ms, durante el cierre | **Minecraft guardando el mundo solo.** Pasa con o sin el mod |
| 62 ms, en la fase III | Una vez, con la primera persona. No se repitió con ocho. Lo más probable es que Java estuviera cargando algo por primera vez; no lo confirmé |
| 37 ms, en la fase I | Java limpiando memoria |
| 22 ms, al abrir | Al entrar ocho personas juntas |

## 3. Memoria y limpieza (medido)

| | Resultado |
| --- | --- |
| Memoria tras 4 peleas | 222 MB |
| Tras 16 | 221 MB |
| Criaturas en el santuario después de cada pelea | Ninguna |
| Criaturas durante la pelea | 5 como máximo |
| Listas internas al cerrar el servidor | Se vacían todas (leído) |

## 4. Red

| | Por persona | |
| --- | --- | --- |
| Lo que manda la pelea, de 1 a 8 personas | 0,1 a 0,6 KB por segundo | Medido. Sonidos, partículas, barras y avisos |
| Total con dos juegos conectados | 4,5 KB por segundo o menos, el 95 % del tiempo | Medido. Incluye todo |
| Al entrar | 117 KB en un segundo | Medido. Es el terreno |

**Las animaciones no viajan:** el servidor manda qué ataque es y cuándo empezó, y cada juego las calcula. Los mensajes que más se repiten son los de la barra en los sellos, 20 por segundo. Pesan 0,5 KB por segundo, así que no los toqué.

## 5. Cuadros, contra la aelyra.18 (medido, sin tarjeta de video)

Tres vueltas de cada versión, en la misma máquina, a 1280 × 720. Milisegundos por cuadro, en el medio. **Sirve para comparar versiones, no para saber los FPS.**

| Escena | aelyra.18 | aelyra.19 | |
| --- | --- | --- | --- |
| Quieta, desde arriba | 26,5 | 26,3 | −0,6 % |
| Quieta, desde el suelo | 21,6 | 21,5 | −0,4 % |
| Órbitas, aviso | 33,4 | 32,9 | −1,6 % |
| Órbitas, desde arriba | 32,4 | 33,6 | +3,5 % |
| Órbitas, desde el suelo | 29,5 | 28,6 | −3,2 % |
| Juicio | 28,7 | 29,2 | +1,6 % |
| Prisión | 21,8 | 21,6 | −1,2 % |
| Eclipse | 21,3 | 21,4 | +0,4 % |
| Regreso de Vaelkor | 22,4 | 22,1 | −1,2 % |
| Sellos | 27,3 | 27,0 | −1,0 % |
| Supernova, desde el suelo | 22,7 | 23,0 | +1,6 % |
| Supernova, desde arriba | 27,5 | 26,9 | −2,3 % |
| Promesa | 23,4 | 23,0 | −1,9 % |
| Equilibrio | 23,5 | 23,1 | −1,6 % |

**Son iguales.** Entre una vuelta y otra de la misma versión ya hay diferencias de ese tamaño.

## 6. Qué optimicé

| Cambio | Qué ahorra | |
| --- | --- | --- |
| La pasada de luz recorre solo las caras que brillan | Tiempo del procesador en cada cuerpo | Sin diferencia que se pueda medir |
| El rey, Aelyra y los caballeros de la escena no se dibujan si quedan fuera de la pantalla | Todo su costo, al mirar a otro lado | Leído. Las escenas de arriba los tienen a la vista |
| Lo mismo con Aelyra y Vaelkor en las visitas | Igual | Leído |
| Las hombreras ya no arman textos en cada cuadro | Basura en la memoria | Leído |

No bajé la calidad de nada ni cambié tiempos. En capturas, el rey se ve completo también en el borde de la pantalla.

**Lo más caro sigue siendo la fase III en las órbitas:** hasta 128.000 vértices, unos 2,3 ms del procesador. Bajarlo más pide simplificar los modelos, y eso cambiaría el arte.

## 7. Falta probar con tarjeta de video o con personas

- FPS reales, con y sin shaders, y en un computador modesto.
- Cuatro o más personas de verdad, con sus alas y efectos en pantalla.
- Una sesión larga, de una hora o más, mirando la memoria del juego de cada persona.
- Servidores con muchos otros mods.
