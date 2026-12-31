# Aelyra.24: los tronos de los soberanos

Versión privada **1.0.0-beta.15-aelyra.24**, rama `feat/aelyra-24`, que sale de la aelyra.23 (`2c0beb7`). **No se publicó nada y `main` no se tocó.** Las reglas están en `contrato.md`, sección 28.

## 1. Qué se integró

| Parte | Resultado |
| --- | --- |
| «El farol apagado» y «Las cuentas del rey» | Dos pliegos más en «La novena noche», con su lámina |
| Textos de las 16 gemas | Los del paquete, en español e inglés |
| Logros secretos | `soberana`, `serafin` y `equilibrio` |
| Tronos de Vaelkor y de Aelyra | Los modelos aprobados, sin cambiar una medida, con sus texturas y sus máscaras de luz |
| Despertar | 60 ticks de servidor antes de que exista el jefe |
| Llamas de reconciliación | Celestial en el de Vaelkor, violeta en el de Aelyra |

El friso del juramento sigue igual. No cambiaron balance, premios, voces, Juicios ni exploración.

## 2. Decisiones y conflictos

| Conflicto | Solución |
| --- | --- |
| El último pliego era un sí o no, y ahora hay tres relatos | Va en un número. La versión de red pasó de 11 a 12 |
| Tras la guardia de Vaelkor ya había 50 ticks de espera | El despertar ocupa ese lugar: no se suman |
| Las ofrendas se cobraban antes de aparecer el rey | Se cobran en el mismo tick en que aparece. Si se cancela, siguen ahí |
| Palacios que ya existen, o con algo construido en el lugar | No se cambia ni un bloque. Con algo en medio se ve el trono anterior |
| La medialuna vieja del muro asomaba detrás | En el palacio se dibuja como el resto del arco. Su luz sigue |
| La silla y el motivo azul de Aelyra quedaban dentro del trono nuevo | El plano del santuario los reemplaza. Los siete pétalos calzan con `Loto.json` |
| El visor de ChatGPT muestra los modelos en espejo | Van como están en su `.bbmodel`. Solo se nota en la medialuna de Vaelkor |

## 3. Pruebas

**Automáticas:** 42 pruebas dentro de Minecraft, las de lógica y las catorce vueltas en un servidor dedicado, que incluyen un mundo hecho con la beta 15.

| Qué se comprobó | Resultado |
| --- | --- |
| Vaelkor: primera vez y tras la guardia, tocando dos veces | Ningún rey antes de tiempo, uno solo a los 60 ticks |
| Ofrendas | Siguen puestas durante el despertar. Se cobran una vez, al aparecer |
| Trono que desaparece a la mitad | Se cancela, y se puede empezar otra vez |
| Aelyra: tres llamadas seguidas | Ninguna Aelyra hasta el tick 60, y una sola |
| Cerrar el santuario a la mitad | No aparece nadie, y vuelve la llama |
| Quince mil ticks al azar con ocho personas | Sin peleas sueltas ni premios repetidos |
| Logros | Fase III y último serafín, sí. Serafines que se retiran solos, no. Eternal Eclipse, solo a quien lo activa |
| Catedrales en los cuatro giros | El lugar del trono está libre, mirando a la puerta y con sus dos cofres |
| Ocho combinaciones de relatos | Cada una agrega sus pliegos y ninguno más |

**Dos juegos conectados,** con 100 ms de atraso: las dos personas ven encenderse el trono. Una se fue a la mitad, volvió y lo vio en el tick en que iba.

**Dentro del juego:** reposo, despertar y llama de los dos tronos. Con algo construido en medio se ve el de antes, y uno puesto al lado no cambia.

**Sodium, Iris y shaders,** una pasada corta: con Sodium solo, MakeUp, BSL, Complementary y Photon se ven los dos tronos. Ahí apareció un error y se corrigió: **con Sodium, a veces el trono de Aelyra no se dibujaba al entrar.** El mismo arreglo cubre los acabados de la aelyra.23. MakeUp deja las gemas muy blancas también en reposo, y Complementary las enciende poco.

## 4. Lo que no se probó

- Ninguna tarjeta de video. **Nada de esto valida FPS reales.**
- Una partida entera en supervivencia: es lo que viene ahora.
- Mods que cambian cómo se arma el terreno, aparte de Sodium e Iris.

**Corrección, en la aelyra.25:** Photon no cargó en estas pruebas. Lo que este informe dice de Photon era, en realidad, sin shaders.
