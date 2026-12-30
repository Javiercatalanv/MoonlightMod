# Progresión en supervivencia: de un mundo nuevo a Aelyra

Al día con la aelyra.20. Se revisó de tres maneras:

- **Con un programa** (`herramientas/progresion.py`) que lee las recetas y el botín de verdad y avanza etapa por etapa. Corre en cada compilación y falla si algo queda sin camino.
- **En un servidor dedicado,** con personas simuladas: santuario, pelea, premios, muertes y reinicios.
- **Leyendo el código** de lo que decide cada etapa.

**Nadie la jugó entera de principio a fin.** Las distancias y los tiempos de abajo salen de las reglas, no de una partida.

## Resultado

**Se puede llegar de un mundo nuevo a la derrota de Aelyra.** Los 96 objetos de supervivencia tienen camino. Había un error grave y tres menores, ya corregidos. Los ocho puntos de diseño ya están decididos y hechos: sección 3.

## 1. El camino

| Etapa | Qué hace falta | Qué deja |
| --- | --- | --- |
| Mundo nuevo | Nada. El libro llega solo | Flor lunar, zorros y sombras |
| Noche del Cometa | Esperar: una cada 8 noches | Fragmentos, cristal, equipo lunar, marcos |
| Mar de la Luna | 12 marcos y fragmentos de **tres cometas distintos** | Selenita, ruinas con cofres, hojas del libro |
| Eclipse | Un bloque lunar, en el altar junto a la isla de llegada | Corazón del Eclipse, su espada |
| Castillo y Moon King | Un mapa de las ruinas | Alma, armadura del rey, **mapa a las ruinas de mármol** |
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

## 3. Lo que decidió Javier, hecho en la aelyra.20

| N.º | Decisión | Cómo quedó |
| --- | --- | --- |
| 1 | Mapa a las ruinas de mármol | El Moon King lo deja con la primera victoria de cada persona. Quien ya lo venció lo recibe en la próxima. Es un mapa de Minecraft, marcado |
| 2 | Tres cometas | Se mantiene |
| 3 | Aviso al dormir en la Noche del Cometa | La primera vez no se acuesta y se le explica. Si insiste antes de medio minuto, duerme. Cuando el cometa ya cayó, no avisa |
| 4 | Los cristales del Eclipse se gastan solo al vencerlo | Si el Eclipse se va sin que lo venzan, los cuatro vuelven a su lugar. Si algo tapa uno, no vuelve ninguno y el altar recuerda la ofrenda |
| 5 | El mineral con toque de seda recuerda su cometa | También después de ponerlo. Moverlo a otro cráter no lo cambia de cometa |
| 6 | Lo que cae al vacío se pierde | Se mantiene |
| 7 | El corazón del Eclipse es personal | Uno para cada quien ayudó: hirió, encendió una estrella o estaba ahí. También si cayó, se fue o tiene el inventario lleno: le espera |
| 8 | Sin jefes en pacífico | Se mantiene |

**Me equivoqué en el informe de la aelyra.19.** Dije que perder contra el Eclipse invocado costaba otros cuatro cristales. En realidad el altar olvidaba que ya lo habían vencido, y el siguiente intento pedía solo un bloque lunar. Ahora no olvida: quien pierde recupera sus cristales y con ellos vuelve a intentarlo.

**Nada de esto se puede repetir para ganar de más.** Los cristales están en el suelo o los recuerda el altar, nunca las dos cosas. Mapas y corazones usan el registro de premios, que ya estaba probado con cortes y reinicios.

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
