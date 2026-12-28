# Integración: el cielo de las dieciséis gemas

Entrega de ChatGPT sobre el commit `6612376`, integrada en `feat/aelyra-santuario`. Versión de prueba `1.0.0-beta.15-aelyra.4`.

## Qué se integró

| Pieza | Resultado |
| --- | --- |
| `CieloSantuario.java` | Integrado, con un arreglo (abajo). La clase no había cambiado desde la base |
| `Orbitas.java` | Integrado tal cual |
| `luna_santuario.png` | Integrada tal cual. `Luna.java` la vuelve a generar idéntica |
| `2.json` | La textura se sumó a `arte/lista.json`. Los textos coinciden en los cinco idiomas |
| `Libro.patch` | Aplicó limpio. El capítulo va al final y no pide hoja, así que no mueve el progreso de nadie |
| `arte/cielo/` | Se conservan las herramientas y el relato. `PruebaOrbitas` corre ahora en cada subida |

Los colores, el orden, el significado, las velocidades y la inclinación de los anillos son los entregados.

## Incompatibilidad encontrada

**El halo de la Luna terminaba en un borde duro.** El shader con que se dibujaba (`PositionTexColor`) descarta todo lo que tenga menos de 10 % de opacidad, y justo ahí el halo se desvanece.
En la simulación no se nota porque Java2D no descarta nada. Se cambió por `PositionTex`, que solo descarta lo invisible. La textura no se tocó.

**Para próximas entregas:** cualquier brillo suave que se dibuje con transparencia tiene este mismo problema con `PositionTexColor`.

## Diferencias con el video de referencia

- El cielo del juego es más rosa en el horizonte que el del video. Es el degradado que trae el código entregado.
- Desde el centro de la arena, dos pilares y el trono tapan parte de los anillos. Desde la llegada se ven casi enteros.
- Las nubes del juego se ven gris azulado contra el rosa. Su color lo pone Minecraft según la noche. Se puede cambiar si ChatGPT propone un tono.

## Comprobado

| Qué | Resultado |
| --- | --- |
| Compilación | Bien |
| Pruebas dentro de Minecraft | 18 de 18 |
| Servidor con un mundo de la beta 15 | Las dos vueltas completas |
| Texturas y lógica | 130 y 1986, bien |
| Anillos | 9600 instantes, bien |
| Cliente de Minecraft | Capturas desde la entrada, el centro y el trono, y un video de 24 segundos |
| El aviso del tajo | Se lee bien contra el cielo nuevo |
| Gemas detrás de la Luna | Se ocultan como corresponde |
| Vuelta al Mar de la Luna | Su cielo no cambió |

## Sin comprobar

- **Shaders.** Un paquete que reemplace el cielo puede no mostrar la Luna ni los anillos.
- **FPS en un computador real.** Las capturas se hacen sin tarjeta gráfica, y ahí la cifra no dice nada. El cielo suma unos 3.800 vértices por cuadro, que es poco.
- **Windows.**

## También en esta versión

Las dos decisiones de Javier: el altar está en unas ruinas del Mar de la Luna, y hay 60 segundos para volver a la pelea. Están en las secciones 5, 12 y 14 de `contrato.md`. La idea de apagar las gemas en el hito 5 quedó escrita en la sección 19, sin programar.
