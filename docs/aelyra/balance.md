# Balance del equipo: antes y después

Medido dentro de Minecraft (`RecompensasPrueba`), en dificultad normal y con luna llena, con los atributos y efectos que de verdad se aplican.

## 1. Espadas

| | Lunar | Eclipse | Lunaris antes | **Lunaris ahora** |
| --- | --- | --- | --- | --- |
| Daño que muestra | 7,2 | 10 | 10 | **11,5** |
| Luna | Según la fase, hasta +20 % | Siempre +20 % | Nunca | **Siempre +20 %** |
| Golpe real | 7,2 a 8,64 | 12,0 | 10,0 | **13,8** |
| Daño por segundo, a 1,6 golpes | 11,5 a 13,8 | 19,2 | 16,0 | **22,1** |
| Golpe con Filo V | 12,24 | 15,6 | 13,0 | **17,4** |
| Aguante | 1.700 | 2.400 | 2.400 | **2.700** |

**Contra la del Eclipse: +15 % sin encantar y +11,5 % con Filo V.** Antes era un 17 % peor.

El bono de la luna no es una habilidad nueva: ya lo tienen todas las armas lunares. Lunaris era la única que no.

## 2. Armaduras completas

| | Selenita | Moon King | Luz Eterna antes | **Luz Eterna ahora** |
| --- | --- | --- | --- | --- |
| Defensa | 20 | 24 | 24 | **24** |
| Dureza | 14 | 16 | 16 | **18** |
| Vida extra | | | | **+4** (2 corazones) |
| Daño extra | | +3 (Fuerza I) | | **+2** |
| Velocidad | | +20 % | | |
| Recibe 10 % menos y planea agachado | Sí | Sí | No | **Sí** |
| Aguante, por unidad de cada pieza | 40 | 48 | 48 | **54** |

El 10 % y el planeo vienen de la selenita sobre la que se forja, igual que en la del rey. Tampoco es una habilidad nueva.

### Cuánta vida quita cada golpe

| Golpe | Selenita | Moon King | **Luz Eterna** | La Luz Eterna aguanta |
| --- | --- | --- | --- | --- |
| 4 | 0,81 | 0,72 | **0,72** | 1,20 veces lo del rey |
| 6, el tajo débil | 1,29 | 1,08 | **1,08** | 1,20 |
| 10 | 2,39 | 1,80 | **1,80** | 1,20 |
| 15 | 4,03 | 2,70 | **2,70** | 1,20 |
| 20 | 5,96 | 3,60 | **3,60** | 1,20 |
| 30, la Supernova | 10,70 | 5,94 | **5,57** | 1,28 |
| 40 | 16,63 | 10,08 | **9,42** | 1,29 |

### Las dos cosas juntas

Con la misma espada, la Luz Eterna pega 14,4 y la del rey 15,6: **un 8 % menos**. Aguanta entre 20 y 29 % más. Multiplicando daño y aguante, el promedio es **12,9 % mejor**, dentro del 10 a 15 % pedido.

## 3. Por qué así

- **Subir la defensa no serviría de nada.** Minecraft detiene como mucho el 80 % y la armadura del rey ya llega con golpes de hasta 20. Por eso sube la dureza, que cuenta en los golpes grandes, y la vida.
- **Nadie queda invencible.** El tope del 80 % sigue siendo el mismo, y una Supernova quita casi un cuarto de la vida. Con Protección IV en todo, los dos conjuntos bajan en la misma proporción.
- **Combinación más fuerte:** la Fuerza del rey no se suma a una poción de Fuerza, y el +2 de la Luz Eterna sí. Con Fuerza II la Luz Eterna pega 12,5 % más que la del rey.
- **Lo anterior sigue sirviendo:** la del Moon King mata más rápido y corre más. La selenita es la base de las dos. La espada del Eclipse no necesita vencer a Aelyra.

## 4. El Arco del Plenilunio, desde la aelyra.19

| | Arco común | **Plenilunio** |
| --- | --- | --- |
| Golpe de una flecha | 10 | **11,5** |
| Aguante | 384 | **768** |

**+15 %, siempre.** Se aplica al daño con que llega la flecha, después de los encantamientos, así que con Poder o a media tensión la diferencia es la misma. Vale para cualquier flecha disparada con él. Probado en `elPlenilunioHiereMas`.

## 5. Lo que ya no se hará

Creciente celestial, Marca lunar y Última esperanza quedan **descartadas**. La única ampliación importante de las mecánicas del equipo es Eternal Eclipse, en la sección 6.

## 6. Eternal Eclipse, desde la aelyra.21 (provisional)

Números del paquete, sin cambios. Lo que resulta al juntarlos con el equipo:

| Con | Qué pasa | ¿Problema? |
| --- | --- | --- |
| **Luz Eterna** | Minecraft detiene como mucho el 80 %. Con las alas abiertas sube a **84 %**, hasta 9 segundos cada 90. Un golpe de 20 baja de 3,6 a 2,9 | No |
| **Cualquier armadura muy buena** | La defensa evita 4 **después** de la armadura. Con Luz Eterna un golpe de 20 deja 3,6 y se anula entero, cada 3,5 segundos si se acierta la tecla | **A mirar jugando.** Es lo más fuerte de la habilidad |
| **La misma, contra criaturas débiles** | Si el golpe ya llega en menos de 1, no da marca | No, pero sorprende: cuesta más cargarla con criaturas débiles |
| **Lunaris** | Un golpe cada 90 segundos con +15 % y hasta +4 | No |
| **Plenilunio** | Su +15 % y el de las alas se multiplican en esa única flecha: 32 % más, y hasta +4 | No: es una sola |
| **Barrido y flechas de antes** | No cobran la deuda | Corregido |
| **Aelyra** | Su vida va en otra escala: los 4 puntos valían 8 con una sola persona, y más con más gente | **Corregido:** ahora valen 4 siempre |
| **Órbitas, zonas, rayos y Supernova** | Una defensa podía anularlos o devolverlos | **Corregido:** no se detienen |
| **Tótem, espinas, escudo** | El escudo va primero. Lo devuelto no vuelve a rebotar | No |

**Si resulta demasiado,** lo primero que bajaría es lo que evita cada defensa, de 4 a 3. Es un solo número y no cambia el diseño.
