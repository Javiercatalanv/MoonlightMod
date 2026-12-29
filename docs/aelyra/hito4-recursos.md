# Fase III: qué se necesita de cada agente

Acompaña a `hito4.md`. **Los tiempos están aprobados.** No se cambian sin avisar a los tres. Los nombres, los ticks y dónde se conecta cada cosa, ya programado, están en `puntos-de-integracion.md`: si algo difiere, vale ese.

- **Base:** rama `feat/aelyra-fase3`, versión aelyra.14.
- 20 ticks son un segundo. El tick 0 es el comienzo de la acción.

## 1. Segundo ChatGPT: modelos y animaciones

Tres clips para el esqueleto de la fase III. **La duración tiene que ser exacta:** si no, el juego no abre.

| Clip | Ticks | Segundos | Momentos que tienen que calzar |
| --- | --- | --- | --- |
| `JUICIO` | 190 | 9,5 | 0 levanta brazos y alas · 90 tensión máxima · **110 descarga** · 110 a 139 sostiene · 140 se apaga · 140 a 190 agotada |
| `PRISION` | 160 | 8 | 0 levanta una mano · 22 tensión · **30 cierra la mano** · 30 a 136 sostiene, con vida pero sin gestos que parezcan otro ataque · **136 abre la mano** · 136 a 160 vuelve |
| `ORBITAS` | 270 | 13,5 | 0 a 60 se desliza al centro y abre las seis alas · **60 suelta los cuerpos** · **120 a 140 gesto hacia adentro** · **190 a 210 gesto hacia afuera** · 230 se detienen · 230 a 270 vuelve |

- Pies en el origen: el desplazamiento lo hace el juego. La caja de daño no cambia, 1,2 × 4,5.
- Cada clip empieza y termina en la pose de `REPOSO` de la fase III.
- Envergadura máxima de 12 bloques. En `PRISION` y `ORBITAS` hay gente pegada a ella: que las alas no tapen el piso cercano.
- Si cambia algún hueso o punto del que salga un efecto, decir su nombre y en qué tick se usa.
- En `JUICIO` hay que reconocerla a 40 bloques, por la silueta.
- **No tocar** `CAIDA` de la fase III, `APARICION` ni las fases I y II.

**Modelos:** el cerrojo de la prisión, de 0,8 × 1,6 bloques, que muestre tres daños y se vea desde 25 bloques. Los cuerpos celestes, dos o tres variantes que entren en una esfera de radio 2,4. Decidan entre los dos ChatGPT quién hace cada uno.

## 2. ChatGPT principal

### Efectos

| Ataque | Qué | Medida |
| --- | --- | --- |
| Juicio | Estrella baja en el horizonte | A unos 27° de altura. **Dibujada en el mundo, como los anillos:** los tres shaders reemplazan el cielo |
| Juicio | Borde y trama de las sombras | Fajas de 6 × 55 y 3,5 × 29. Tienen que decir «aquí se está a salvo» sin color ni sonido |
| Juicio | La luz que barre | Ticks 110 a 139. Que no tape las sombras |
| Prisión | Barras, abertura, cierre, salida y estallido | Radio 3; abertura de 60°. **La abertura es lo que más se tiene que ver** |
| Prisión | Avance de los tres golpes y último segundo | Desde el tick 116 |
| Órbitas | Órbita actual y órbita siguiente | Que se distingan por la forma del trazo, no solo por el color |
| Órbitas | Estela y llegada al centro | La estela no puede parecer que daña |

**Lo que aprendimos con los shaders:**

- Lo emisivo sobre el piso sale **blanco** en MakeUp. Para los avisos usar `Trazos.AVISO`, con `Trazos.cuerpo` para el relleno.
- El dibujo oscuro sobre fondo claro se lee en los cuatro casos. Cada ataque necesita su propia figura. Ya se usan estrella, flechas, aspas, rombos, retícula y anillos.
- No usar cúpulas de luz que rodeen a Aelyra: en MakeUp la tapan.

### Sonidos

Mono, OGG, sin voces encima. Largo máximo contando la cola.

| Identificador propuesto | Tick | Largo máximo |
| --- | --- | --- |
| `aelyra_juicio_aviso` | 0 | 90 ticks |
| `aelyra_juicio_ultimo` | 90 | 20 |
| `aelyra_juicio_luz` | 110 | 60 |
| `aelyra_prision_aviso` | 0 | 30 |
| `aelyra_prision_cierra` | 30 | 30 |
| `aelyra_prision_gira`, en bucle | 30 a 136 | Bucle de 40 |
| `aelyra_prision_golpe`, tres tonos o uno que suba | Al golpear | 12 |
| `aelyra_prision_abre` | Al salir o romperla | 30 |
| `aelyra_prision_estalla` | 136 | 40 |
| `aelyra_orbitas_aviso` | 0 | 60 |
| `aelyra_orbitas_parte` | 60 | 30 |
| `aelyra_orbitas_gira`, en bucle | 60 a 230 | Bucle de 40 |
| `aelyra_orbitas_cambia` | 90 y 160 | 30 |
| `aelyra_orbitas_golpe` | Al pegar | 20 |
| `aelyra_orbitas_termina` | 230 | 40 |

**Voces:** no hace falta ninguna nueva. «I am the last light you will see» ya se dice al entrar a la fase III.

### Lo demás

- **Entrada cinematográfica:** llegó en aelyra.15. La presentación sigue en 60 ticks y el primer ataque en el 110.
- **Ambiente compatible con shaders:** llegó en aelyra.15, como una banda baja en el horizonte.
- **Derechos de distribución:** por cada voz y efecto, de dónde sale, con qué plan o licencia se hizo, si permite redistribuirlo dentro de un mod gratis y si pide crédito. **Sin eso no se publica.**

## 3. Claude

Programa las reglas, el daño, la red, las zonas seguras, la elección y las pruebas, y une lo de los dos. No hace animaciones ni arte definitivo: hasta que lleguen, cada ataque se prueba con dibujos provisionales.

## 4. Cómo entregar

- Un ZIP con el parche sobre aelyra.14 y una nota corta de qué archivos toca.
- El arte viejo de las fases I y II no se incluye de nuevo.
- Nada en `main` ni en `publicar`.
