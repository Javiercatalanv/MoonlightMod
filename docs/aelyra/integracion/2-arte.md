# Integración: arquitectura, reliquias, ritual y sonido

Las cuatro entregas de `Aelyra-Entrega-Arte-Hito2.zip`, en el orden pedido. Rama `feat/aelyra-santuario`, versión de prueba `1.0.0-beta.15-aelyra.6`.

| Orden | Entrega | Resultado |
| --- | --- | --- |
| 1 | Aelyra4-Santuario | Aplicó limpia: 12 bloques, 52 texturas, trono de loto, pilares, obeliscos y piso |
| 2 | Aelyra-Reliquias | Aplicó limpia: dos coronas y el altar |
| 3 | Aelyra-Ritual | Aplicó limpia. El modelo abierto queda solo con el pedestal: la luna y la gema las dibuja el juego |
| 4 | Aelyra-Sonido | Aplicó limpia: cinco sonidos OGG mono de 44,1 kHz |

`Reliquias.patch` venía en tres de los paquetes y `Ritual.patch` en dos. Son idénticos: se aplicó uno de cada uno. Cada entrega es un commit aparte.

Se conservan el cielo, las 16 gemas, el libro, las reglas del encuentro y el combate.

## Lo que se ajustó

| Qué | Por qué |
| --- | --- |
| **Color del aviso del tajo** | El morado oscuro se perdía sobre el piso azul noche. Ahora es violeta claro, con un borde claro y otro oscuro. La forma, los tiempos y el daño son los mismos |
| **El haz del altar** | Mide casi 5 bloques, y el juego dejaba de dibujarlo al salir el altar de la vista. Se le dijo su tamaño real |
| **Los anillos con shaders** | Desaparecían o salían negros. Ver `../revision-tecnica.md` |
| **Altares de versiones anteriores** | Se comprobó que también muestran el ritual |

## Comprobado

| Qué | Resultado |
| --- | --- |
| Compilación, texturas y lógica | Bien: 189 texturas, 1986 comprobaciones |
| Pruebas propias de ChatGPT | Bien: uniones, medidas, plano, 4800 muestras del ritual y 9600 de los anillos. Corren ahora en cada subida |
| Pruebas dentro de Minecraft | 18 de 18 |
| Servidor con un mundo de la beta 15 | Las cinco vueltas, con cierre normal, corte de golpe y ocho personas al azar |
| Cliente de Minecraft | Las ruinas, el ritual completo, la llegada, el trono, los obeliscos apagados y encendidos, la pelea y la vuelta |
| Espacio para pelear | Los pilares nuevos y los diamantes no estorban donde se mueve Aelyra |

## Queda para ChatGPT

- **Gradas y losas:** siguen siendo de cuarzo de Minecraft y se ven más amarillas que el mármol nuevo.
- **Desde el trono** el loto tapa la parte baja de los anillos. Es parte del diseño; solo para tenerlo en cuenta.
- **El modelo de Aelyra,** con sus cinco animaciones.

## Sin comprobar

- Los sonidos dentro del juego: donde corren las pruebas no hay audio. El formato, la duración y el volumen de cada archivo están bien.
- Dos personas reales, y Windows.
