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

PRUEBAS

## 4. Lo que no se probó

- Ninguna tarjeta de video. **Nada de esto valida FPS reales.**
- Una partida entera en supervivencia: es lo que viene ahora.
- Mods que cambian cómo se arma el terreno, aparte de Sodium e Iris.
