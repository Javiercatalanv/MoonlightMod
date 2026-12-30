# Aelyra.22: El último juramento

Versión privada **1.0.0-beta.15-aelyra.22**, rama `feat/aelyra-22`, que sale de la aelyra.21 (`86251b9`). **No se publicó nada y `main` no se tocó.** Las reglas están en `contrato.md`, sección 26.

Los dos parches entraron en orden y sin conflictos. El combate y el balance de la aelyra.21 no cambiaron.

## 1. Lo que corregí al integrar

| Venía así | Quedó así |
| --- | --- |
| El proyecto no compilaba: a un modo de abrir el libro le faltaba el dato nuevo | Compila |
| **El aura salía apagada,** casi café, y podía tapar partes de las alas | Tiene su dorado y su violeta, y no tapa nada |
| El juramento sonaba en un punto fijo: al correr se perdía | Va con quien lo oye |
| Podía montarse sobre una frase de Aelyra | Espera su turno, sin detener el combate |
| Podía tapar avisos de ataque | Baja al 40 % mientras suena un aviso |
| No se callaba al morir ni al cambiar de dimensión | Se calla |
| La marca se guardaba con el mundo, minutos después. Tras un corte se podía repetir | Se guarda en el momento |
| El comando de prueba no dejaba repetir el estreno | Lo deja como nuevo |
| La tinta de la firma corría durante el giro de la hoja, tapada | Corre cuando la hoja se asienta |
| «Reconocí ambas letras» tocaba el marco | Cabe |

## 2. El fallo de Órbitas

**Era de la prueba, no del mod.** La prueba pone gente hasta a 36 bloques, pero mantenía cargados solo 32 hacia un lado cuando el centro caía justo en el borde de un trozo del mundo. A quien quedaba más allá no le pasaba el tiempo, y la prueba esperaba para siempre.

El lugar se sortea en cada corrida: pasaba en **16 de 256** posiciones, una de cada dieciséis. La corrida que falló cayó en una de ellas. Ahora carga 48 bloques para cada lado.

En una partida esto no ocurre, porque cada persona carga el terreno que la rodea.

De paso apareció otra dependencia parecida: la prueba de la arena fallaba según el orden en que corrieran las demás. También quedó corregida.

## 3. Pruebas

@PRUEBAS@
