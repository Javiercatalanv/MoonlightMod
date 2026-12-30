# Progresión en supervivencia: de un mundo nuevo a Aelyra

Aelyra.19. Se revisó de tres maneras:

- **Con un programa** (`herramientas/progresion.py`) que lee las recetas y el botín de verdad y avanza etapa por etapa. Corre en cada compilación y falla si algo queda sin camino.
- **En un servidor dedicado,** con personas simuladas: santuario, pelea, premios, muertes y reinicios.
- **Leyendo el código** de lo que decide cada etapa.

**Nadie la jugó entera de principio a fin.** Las distancias y los tiempos de abajo salen de las reglas, no de una partida.

## Resultado

**Se puede llegar de un mundo nuevo a la derrota de Aelyra.** Los 96 objetos de supervivencia tienen camino. Había un error grave y tres menores, ya corregidos. Quedan ocho puntos de diseño que necesitan tu decisión.

## 1. El camino

| Etapa | Qué hace falta | Qué deja |
| --- | --- | --- |
| Mundo nuevo | Nada. El libro llega solo | Flor lunar, zorros y sombras |
| Noche del Cometa | Esperar: una cada 8 noches | Fragmentos, cristal, equipo lunar, marcos |
| Mar de la Luna | 12 marcos y fragmentos de **tres cometas distintos** | Selenita, ruinas con cofres, hojas del libro |
| Eclipse | Un bloque lunar, en el altar junto a la isla de llegada | Corazón del Eclipse, su espada |
| Castillo y Moon King | Un mapa de las ruinas | Alma, armadura del rey |
| Ruinas de mármol | Corona dormida y un alma del rey | Corona del Eclipse Eterno |
| Santuario y Aelyra | La Corona, que no se gasta | Alma, dos de oro divino, Corona del Equilibrio, trofeo |
| Después | Volver a vencerla | Lunaris o arco, Luz Eterna, alas, halo, novena noche y gemas |

## 2. Errores corregidos

| Problema | Gravedad | Arreglo |
| --- | --- | --- |
| **El portal de vuelta del Mar se podía romper, y allá no se puede encender otro.** La única salida era morir | Bloqueaba | No se rompe a mano ni con explosiones. Si en un mundo ya estaba roto, se arregla solo cuando alguien está en el Mar |
| Si el servidor se cerraba durante la ofrenda del Eclipse, se perdían los cristales ya rotos | Pérdida | Vuelven a su lugar |
| **El libro no decía cómo llegar al santuario.** Ni la corona dormida ni el altar de mármol aparecían | Dejaba a la gente perdida | Un párrafo al final de «Despertar al rey otra vez» |
| Ninguna receta del mod aparecía en el libro de recetas de Minecraft | Confundía | Las 46 de la mesa de trabajo se anuncian al conseguir sus materiales |

Al cerrarse el servidor durante la guardia del Moon King, los caballeros quedaban sueltos para siempre. Ahora se van, y las ofrendas quedan en los pedestales.

## 3. Necesitan tu aprobación

No cambié nada de esto, porque toca la dificultad o los requisitos.

| N.º | Qué pasa | Propuesta |
| --- | --- | --- |
| 1 | **Las ruinas de mármol no tienen mapa ni pista.** Hay una por cada zona de 384 × 384 bloques, entre islas separadas por vacío. Los castillos sí tienen mapa | Que el Moon King deje un mapa a la más cercana la primera vez |
| 2 | **Tres cometas son 24 noches:** unas 4 horas de juego durmiendo siempre, 8 sin dormir | Dejarlo, o bajar a dos cometas. En un servidor basta con que lo haga una persona |
| 3 | **Dormir en la Noche del Cometa la pierde,** y nada lo avisa | Un aviso al acostarse esa noche |
| 4 | **Perder contra el Eclipse invocado cuesta los cuatro cristales.** Contra el rey, reintentar es gratis | Igualarlos: que los cristales queden hasta vencerlo |
| 5 | El mineral del cometa sacado con toque de seda pierde de qué cometa era | Que lo conserve |
| 6 | Lo que cae al vacío del Mar se pierde. A las personas las devuelve | Dejarlo así: todo se puede volver a conseguir |
| 7 | El corazón del Eclipse cae al suelo, uno por persona cercana, y cualquiera lo puede tomar | Que sea personal, como el alma del rey |
| 8 | En dificultad pacífica no hay jefes. El altar y el trono lo dicen al tocarlos | Dejarlo |

**Las que más importan son la 1 y la 3.** Son donde alguien sin ayuda se puede quedar detenido.

## 4. Objetos indispensables

| Objeto | Si se pierde |
| --- | --- |
| Libro | Se hace otro, o lo entrega un atril. Lo leído no se pierde |
| Corona dormida | Se hace otra: pide un corazón del Eclipse más |
| Alma del Moon King | Se vuelve a despertar al rey. En el altar no se gasta |
| Corona del Eclipse Eterno | Se hace otra: corona dormida y un alma. Al morir en el santuario queda en el altar de afuera |
| Premios de Aelyra | Se guardan hasta que quepan en el inventario, también tras un reinicio |
| Corona del Equilibrio y trofeo | **No vuelven.** Se entregan una sola vez por persona |

## 5. Una persona o varias

| | Una persona | Varias |
| --- | --- | --- |
| Portal | Lo enciende | Lo enciende una y sirve a todas |
| Primer Eclipse | Uno por mundo. Después, con cristales | Quien llega después lo invoca |
| Moon King | El primero, gratis en cada castillo. Después, con ofrendas | El alma es personal: una para cada quien peleó |
| Hojas del libro | Las busca todas | Una hoja sirve a todos los que estén junto al atril |
| Santuario | Uno por servidor | Entran juntos hasta que empieza la pelea. Otro grupo espera |
| Premios de Aelyra | Personales | Los mismos para cada participante. No se reparten |

## 6. Lo que no se consigue, a propósito

Altares, trono, atril, faroles y pedestal lunar son parte de estructuras que no se rompen. El mandoble es del rey. La roca celestial antigua, la piedra del firmamento, la incrustación astral, el glifo lunar y las caras de obelisco solo adornan el santuario.
