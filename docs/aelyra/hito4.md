# Hito 4: fase III, Eternal Light

**Propuesta. Nada de esto está programado en el mod.** Espera la aprobación de Javier. Los números salen de `fase3/Juicio.java`, `Prision.java` y `Orbitas.java`, y se midieron con `fase3/Simula.java` sobre el plano real del santuario. 20 ticks son un segundo.

## 1. Resumen

| | Juicio celestial | Prisión lunar | Órbita de destrucción |
| --- | --- | --- | --- |
| Acción, número reservado | `JUICIO`, 11 | `PRISION`, 12 | `ORBITAS`, 13 |
| **Total** | **190** | **160** | **270** |
| Preparación | 110 | 30 | 60 |
| Ejecución | 30 | 106 | 170 |
| Recuperación | 50 | 24 | 40 |
| Cuándo daña | Ticks 110 a 139 | Tick 136 | Ticks 60 a 229 |
| Daño | 22 | 12 | 10 por golpe |
| Golpes por persona | Uno | Uno | Uno cada 20 ticks |
| Qué pide | Encontrar refugio | Leer un giro, o ayudar a otro | Moverse entre los cuerpos |
| Enfriamiento | 500 desde que termina | 500 | 500 |

Las tres son **funciones exactas del tick**: el servidor, el aviso del piso y la simulación usan la misma clase, como en las fases I y II.

## 2. Juicio celestial

Una estrella se asoma baja en el horizonte. Su luz barre todo el santuario y solo protege la sombra de los pilares y los obeliscos.

![Juicio](fase3/juicio.png)

| Tema | Regla |
| --- | --- |
| Alcance | Toda la arena, a cualquier altura. Volar no lo evita |
| Zonas seguras | 8 sombras de pilar, de 6 × 55 bloques, y 4 de obelisco, de 3,5 × 29. La luz entra a unos 27° sobre el horizonte |
| Dirección | La luz viaja hacia 90°, 120°, 240° o 270° (0 es sur, 90 es oeste). Nunca viene del norte, donde está la Luna: el centro quedaría sin sombra |
| Desde cuándo se ven | **Desde el tick 0,** en su lugar definitivo. No se mueven ni cambian de tamaño |
| Qué cuenta | El centro de los pies, igual que en los demás ataques |
| Daño | 22, una vez, a quien esté fuera de la sombra en cualquier tick del 110 al 139. Entrar tarde no salva |
| Escudo | No lo para: el refugio es la sombra |
| Grupo | No cambia con la cantidad de personas. Caben todas en cualquier sombra de pilar |
| Se elige si | La pelea es en el santuario, donde existen los pilares. En la arena de pruebas no sale |
| Ella | No se mueve. Se le puede pegar todo el tiempo, también desde la sombra si llega |
| Red | Nada nuevo: bastan `inicio`, `rumbo` y `semilla` |

| Tick | Sincronización |
| --- | --- |
| 0 | Empieza la animación. Se dibujan las sombras y asoma la estrella |
| 0 a 90 | La luz crece. Brazos y alas suben |
| 90 | **Último aviso:** queda un segundo. Un sonido distinto y claro |
| 110 | Cae la luz |
| 110 a 139 | Quema. La luz se mantiene pareja, sin pulsos que parezcan pausas |
| 140 | Se apaga. Las sombras desaparecen |
| 140 a 190 | Queda agotada. Es el mejor momento para acercarse |

## 3. Prisión lunar

Una jaula de luz se cierra alrededor de una persona. Tiene **una abertura que da vueltas**: se sale caminando por ella. Quien está afuera puede romper el cerrojo.

![Prisión](fase3/prision.png)

| Tema | Regla |
| --- | --- |
| Aviso | Un círculo de radio 3 en los pies de la persona, **fijo desde el tick 0**. Si sale antes del 30, no queda encerrada |
| Abertura | 60° de ancho. Gira 4,2° por tick, siempre hacia el mismo lado: una vuelta son 86 ticks. Se ve desde el tick 0 |
| Encierro | Del tick 30 al 136. Adentro se camina hasta 2,6 bloques del centro |
| Salir | Por la abertura, caminando. Una perla o un fruto de coro también sirven |
| Rescate | El cerrojo está afuera, en el lado contrario a donde empezó la abertura, y no gira. **Tres golpes con lo que sea,** de una o varias personas; entre dos de la misma, 8 ticks. Desde adentro no cuentan |
| Daño | 12 en el tick 136, solo a quien siga adentro |
| Escudo | No lo para |
| Cuántas jaulas | Con 1 a 8 personas: 1, 1, 2, 3, 4, 4, 4, 4. **Siempre queda alguien libre,** salvo que se pelee solo |
| A quién | Por turno, a quien lleva más tiempo sin ser el blanco. Dos personas a menos de 6 bloques comparten jaula |
| Lugar | Si la jaula toca un pilar o un obelisco se corre hasta quedar libre. Si no hay dónde, no se usa |
| Ella | Queda concentrada los 160 ticks, aunque todos salgan antes. **No lanza nada más:** nadie encerrado recibe otro ataque |
| Se elige si | Hay al menos una persona en el piso a menos de 40 bloques |
| Red | Una criatura pequeña por jaula, `cerrojo_lunar`, con centro, giro inicial, sentido y tick. No se guarda con el mundo, no deja botín y se va al cambiar de fase o terminar |

**En qué se diferencia de Gravedad:** no arrastra, es pequeña, nace sobre la persona y no sobre Aelyra, y premia esperar y leer en vez de correr.

El encierro lo calcula el juego de cada persona, como el tirón de Gravedad, para que no se sienta a tirones. Quién salió y quién recibe el daño lo decide el servidor.

| Tick | Sincronización |
| --- | --- |
| 0 | Marca el círculo. Las barras y la abertura ya se ven, tenues. Levanta una mano |
| 22 | Último aviso |
| 30 | **Se cierra.** Cierra la mano |
| 30 a 136 | Sostiene la mano cerrada. El giro no se detiene |
| Variable | Alguien sale, golpean el cerrojo (1, 2 y 3) o la jaula se abre. Son sucesos aparte, no van en la animación |
| 116 | Queda un segundo. Las barras lo muestran |
| 136 | Estallan las jaulas con alguien adentro. Abre la mano |
| 136 a 160 | Se recupera |

## 4. Órbita de destrucción

Aelyra va al centro y 23 cuerpos celestes giran a su alrededor en cuatro anillos. A mitad del ataque todos cambian de órbita y después vuelven: el pasillo seguro deja de serlo.

![Órbitas](fase3/orbitas.png)

| Anillo | Radio | Radio cuando bajan | Cuerpos |
| --- | --- | --- | --- |
| 1 | 8 | 3,25 | 3 |
| 2 | 17,5 | 12,75 | 4 |
| 3 | 27 | 22,25 | 7 |
| 4 | 36,5 | 31,75 | 9 |

| Tema | Regla |
| --- | --- |
| Forma | Círculos exactos alrededor del centro de la arena. Un anillo gira hacia un lado y el siguiente hacia el otro |
| Cuerpo | Radio de golpe 2,4 bloques, hasta 3 de alto. El dibujo tiene que medir lo mismo |
| Rapidez | 0,40 bloques por tick en la órbita de afuera. Parten de a poco, en 10 ticks. Caminar son 0,22: se pasa entre dos, no se les gana corriendo |
| Aviso | Los cuerpos aparecen quietos en su lugar de partida, con su órbita dibujada, 60 ticks antes de moverse |
| Cambio de órbita | La siguiente se dibuja **30 ticks antes** |
| Daño | 10. Después de un golpe, esa persona no recibe otro por 20 ticks |
| Escudo | Lo para |
| Obstáculos | Son luz: pasan a través de los obeliscos |
| Zona tranquila | Más allá de 39 bloques del centro no llega ninguno. Ver la decisión 3 |
| Grupo | No cambia con la cantidad de personas |
| Ella | Se desliza al centro durante el aviso y se queda. Se le puede pegar todo el tiempo, pero los tres cuerpos de adentro obligan a soltarla cuando bajan |
| Se elige si | La arena mide 40 o más de radio |
| Red | Nada nuevo: `inicio`, `origen` en el centro y `semilla` |

| Tick | Sincronización |
| --- | --- |
| 0 | Aparecen los cuerpos y las órbitas. Ella va al centro |
| 40 | Último aviso |
| 60 | **Empiezan a girar** y ya dañan |
| 90 | Se dibuja la órbita de adentro |
| 120 a 140 | Bajan. Gesto hacia adentro |
| 160 | Se dibuja la órbita de afuera |
| 190 a 210 | Vuelven. Gesto hacia afuera |
| 230 | Se detienen y se apagan. Ya no dañan |
| 230 a 270 | Se recupera |

## 5. Cómo se reparten en la pelea

- **Uno o dos ataques básicos** entre dos especiales: el tajo o la lluvia, que ya existen y no cambian.
- **Salen los tres antes de repetir uno,** en orden al azar. El mismo no vuelve antes de 25 segundos.
- **Un solo ataque a la vez.** Un especial empieza solo si no queda ninguna zona viva de la lluvia o el tajo, y nada empieza hasta que termina.
- Sin serafines ni reflejos: son de la fase II y se van al entrar.
- El primero llega después de al menos un básico, y nunca durante el cambio de fase.
- Al cambiar de fase, morir ella o terminar la pelea se borra todo: sombras, jaulas y cuerpos.
- **Reconexión:** quien vuelve ve el ataque en el tick en que va. No queda encerrado en una jaula que se cerró sin él.

| ¿Pueden coincidir? | Tajo | Lluvia | Juicio | Prisión | Órbitas |
| --- | --- | --- | --- | --- | --- |
| Juicio | No | No | — | No | No |
| Prisión | No | No | No | — | No |
| Órbitas | No | No | No | No | — |

## 6. Daño según la armadura

Lo que llega a la vida, de 20 puntos, en normal y en difícil.

| | Sin armadura | Hierro | Diamante | Netherite, Protección IV |
| --- | --- | --- | --- | --- |
| Juicio, 22 | 22 / 33 | 18,5 / 29 | 9,2 / 17,5 | 3 / 5,5 |
| Prisión, 12 | 12 / 18 | 7,7 / 13,7 | 3,8 / 6,8 | 1,3 / 2,2 |
| Órbita, 10 | 10 / 15 | 6 / 10,5 | 3 / 5,2 | 1 / 1,7 |
| Meteorito, 18, para comparar | 18 / 27 | 13,7 / 23,8 | 6,8 / 12,7 | 2,2 / 4 |

**Juicio mata de un golpe sin armadura,** y en difícil también con hierro. Ver la decisión 1.

## 7. Resultados de la simulación

Personas que **solo caminan:** sin correr, saltar ni usar escudo. Tiempo de reacción de 0,45, 0,70 y 0,90 segundos. En la prisión y las órbitas se agrega el retraso de la conexión. La tabla completa está en `fase3/resultados.txt`.

| Juicio | Resultado |
| --- | --- |
| Llega a una sombra a tiempo | El 100 %, desde todos los lugares, con las cuatro direcciones y los tres tiempos de reacción |
| Distancia a la sombra | La mitad a unos 4 bloques; 9 de 10 a menos de 12; el peor lugar, a 19,5 |
| Lo más justo | 100 de los 110 ticks, desde el peor lugar y con 0,45 s de reacción. Con 0,90 s llega con un tick de sobra |
| Piso protegido | 17 a 19 % |

| Prisión | 0,45 s | 0,70 s | 0,90 s |
| --- | --- | --- | --- |
| Sale antes de que se cierre | Sí | Sí | No |
| Adentro, espera en el borde a que pase la abertura | 100 % | 99,8 % | 98,7 % |
| Adentro, calcula por dónde salir antes | 94 %, pero en la mitad del tiempo | 88 % | 85 % |
| Adentro, corre detrás de la abertura | 51 % | 51 % | 51 % |
| Adentro, no hace nada | 0 % | 0 % | 0 % |

Esperar es seguro; anticiparse es más rápido y arriesgado. El rescate alcanza desde 28 bloques caminando, o 35 corriendo.

| Órbitas | Recibe algún golpe | Promedio de golpes |
| --- | --- | --- |
| Esquiva | Hasta 0,1 % | 0 |
| Esquiva sin separarse de ella | 9 % | 0,1. Le puede pegar cerca del 70 % del tiempo |
| Camina sin mirar | 75 % | 1,3 |
| Se queda quieta | 99 % | 1,6 |

| Ritmo | Cada especial sale | Salen los tres |
| --- | --- | --- |
| Fase de 45 s | 0,8 veces | En la mitad de las peleas |
| Fase de 72 s, lo estimado con la vida actual | 1,3 veces | Siempre |
| Fase de 120 s | 2,1 veces | Siempre |

**Lo que no dice:** quien esquiva en la simulación mira todo el piso y no se equivoca al elegir. Confirma que siempre hay salida, no que se sienta justo. Eso lo decide Javier jugando.

## 8. Lo que falta probar cuando se programe

| Ataque | Sin Minecraft, en cada subida | Dentro de Minecraft | Personas |
| --- | --- | --- | --- |
| Todos | Las mismas cuentas de aquí, con la clase definitiva. La animación dura lo mismo que la acción | Un golpe por persona, en el tick exacto. Nada queda al cambiar de fase, perder, ganar o cerrar el servidor. Reconectarse a mitad | Se entiende sin explicación y sin sonido. Se lee sin shaders y con Complementary, BSL y MakeUp |
| Juicio | Ningún lugar a más de 110 ticks de una sombra. La sombra coincide con el pilar que se ve | Protegido adentro y dañado afuera, a 0,1 bloques del borde. Volando también daña | Con ocho personas repartidas |
| Prisión | Siempre pasa la abertura por delante de cada lugar | Salir solo, rescatar con 3 golpes, perla, muerte o desconexión adentro, dos jaulas juntas, jaula junto a un pilar | **Con mala conexión,** que es su mayor riesgo |
| Órbitas | Ningún instante sin salida | Los 20 ticks entre golpes. El cuerpo dibujado y el que pega están en el mismo lugar | FPS con los 23 cuerpos |

## 9. Riesgos

| Riesgo | Qué haría |
| --- | --- |
| Encerrar a alguien desde su propio juego se siente mal con mucho retraso | Primero programar solo eso y probarlo entre dos personas antes de seguir |
| Las sombras no se distinguen con shaders, que tienen las suyas | Se dibujan en el piso como los avisos, con borde y trama propios. No dependen de la luz del juego |
| 23 cuerpos bajan los FPS | Se dibujan como los meteoritos: son dibujo, no criaturas |
| La clase `Orbitas` ya existe: es la del cielo | La nueva se llamará `Astros`. La acción sigue siendo `ORBITAS` |

## 10. Decisiones para Javier

| N.º | Pregunta | Lo que propongo |
| --- | --- | --- |
| 1 | ¿Juicio puede matar de un golpe a quien no tiene armadura? | Sí, 22. Avisa cinco segundos y medio. Si no, 18, como el meteorito |
| 2 | ¿El escudo sirve? | Solo contra las órbitas |
| 3 | En las órbitas, ¿queda una zona tranquila junto al borde? | Sí. Ahí nadie alcanza a Aelyra con la espada, y sirve para curarse. La otra opción es un quinto anillo entre los pilares, que habría que simular |
| 4 | ¿Los obeliscos también dan sombra? | Sí. Son los refugios más cercanos al centro |
| 5 | ¿Rescate con 3 golpes de cualquier cosa? | Sí, para que ayude también quien no tiene buena espada |

## 11. Orden para programarlos

1. Reparto de los ataques de la fase III, sin ninguno nuevo.
2. **Juicio:** es el más simple y no agrega datos a la red.
3. **Órbitas.**
4. **Prisión,** al final, con prueba entre dos personas antes de darla por buena.

Lo que se necesita de los otros dos agentes está en `hito4-recursos.md`.
