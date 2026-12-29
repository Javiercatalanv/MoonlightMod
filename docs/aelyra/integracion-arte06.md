# Integración del Arte 06

Rama `feat/aelyra-arte06`, versión 1.0.0-beta.15-aelyra.12. Une `feat/aelyra-audio` (aelyra.11, `eb61442`) con `Aelyra-Arte-06-Acumulado.zip`. **La aelyra.11 queda intacta en su rama, como versión estable de referencia.** `main` no cambió y no se publicó nada.

El parche estaba hecho sobre aelyra.10 y entró limpio sobre la 11. Solo toca dibujo, modelos y animaciones: no cambia daño, tiempos, inteligencia, sonidos ni voces. La carpeta `Entrega` del ZIP es la antigua de aelyra.6 y no se aplicó.

## 1. Qué se unió

| De ChatGPT | En el juego |
| --- | --- |
| Serafín: cargar, disparar, caer y volver | Sí. Duran lo mismo que el juego: 30, 8, 20 y 44 ticks |
| Reflejo: torso, espada, carrera y gotas | Sí, con brazos clásicos y delgados. **La luna del pecho ya no parece una sonrisa** |
| Derrotas de las tres fases | Sí, 50 ticks cada una |
| Lluvia I y III, gravedad y aturdida | Sí. La cuerda del arco sigue junta con la flecha en todo el clip |
| Efectos de meteoritos, plumas, danza, gravedad y agua | Sí, clase `Filigranas` |
| Santuario según la fase | Sí, clase `AmbienteSantuario`. Solo cambia lo que se ve: ni bloques ni luces |

**De la aelyra.11 se conserva todo:** 28 sonidos, voces y su turno, la mezcla, el escudo fino, el regreso de la luz y la regla de los rayos.

## 2. Lo que se ajustó aquí

- **El rayo del serafín sale fino del núcleo** y se abre en el primer bloque y medio. Antes un destello redondo tapaba al serafín entero y no se veía su gesto de disparo. El ancho del rayo, el aviso del piso y el daño no cambian.
- **Pruebas nuevas en cada subida:** `PruebaFX` y `Vista06`, de ChatGPT, y que los cuatro gestos del serafín duren lo que dice el código.

No se modificó ningún modelo, esqueleto, textura ni animación de la entrega.

## 3. Qué se comprobó

| Punto que pedía ChatGPT | Resultado |
| --- | --- |
| Compilar con NeoForge | Bien |
| Las 26 pruebas dentro de Minecraft y las 5 rondas del santuario | Pasan |
| Volver a exportar los modelos | Da los mismos archivos, byte por byte |
| Derrota en cada fase, sobre el piso del santuario | Bien. No atraviesa el piso, y el cielo vuelve a la normalidad mientras cae |
| Serafín de cerca: carga, disparo y caída | Bien. El rayo sale del núcleo |
| Reflejo de frente, de lado y de espaldas | Bien. Se lee el emblema |
| Los avisos del piso con el cielo de cada fase | Se leen igual que antes |
| BSL 10.1.10, Complementary 5.10.1 y MakeUp 9.6 | Todo se dibuja. El color del cielo no cambia: sección 4 |

**Rendimiento,** en la máquina de pruebas, que no tiene tarjeta gráfica. Sirve para comparar, no para saber los FPS.

| Qué | Resultado |
| --- | --- |
| Dibujar el cielo | 1,06 ms en la fase I, 0,89 en la II y 0,89 en la III: el ambiente no lo encarece |
| Vértices de las plumas | 46.080. Antes 44.544 |
| Vértices de los meteoritos | 49.900. Antes 48.780 |
| Vértices de un reflejo | 640. Antes 492 |
| JAR | 5,3 MB, igual que antes |

## 4. Pendiente

- **El color del cielo por fase no se ve con shaders.** Los tres paquetes ponen su propio cielo. Sí se ven las gemas que se apagan, los hilos de los pilares y las luces de las coronas.
- Con MakeUp, los avisos del piso siguen saliendo blancos en todos los ataques.
- Con BSL, el reflejo brilla tanto que la skin apenas se distingue.
- En la derrota de la fase III las alas se cierran hacia adelante y tapan la cara. Es el diseño de la entrega; se anota por si no se buscaba.
- **Requiere probarse en un computador normal:** dos personas, FPS con cinco meteoritos o cuatro reflejos, y Windows. La lista del audio sigue en `integracion-audio.md`, sección 6.
- **No se publica** hasta aclarar los derechos de las voces y los efectos.

## 5. Para ChatGPT

| Qué | Detalle |
| --- | --- |
| Base nueva | Trabajar sobre `feat/aelyra-arte06`, no sobre aelyra.10 ni 11 |
| Entrada cinematográfica | La presentación dura 60 ticks y el primer ataque llega en el 110. En ese tiempo suenan dos voces: del tick 10 al 70 y del 72 al 102. Si necesita más, proponerlo antes de cambiar los tiempos |
| Cielo por fase con shaders | Decidir si vale la pena una versión dibujada como parte del mundo, como ya se hace con los anillos |
| Licencia de las voces y los efectos | Es lo único que impide publicar |
| Fase III | Diseño de los ataques. No se programó nada |

## 6. Lo que se corrigió después, en la aelyra.13

Rama `feat/aelyra-fase3-contrato`. La aelyra.12 queda intacta en la suya.

| Qué | Cómo quedó |
| --- | --- |
| Reflejo con BSL | Con shaders el agua ya no es emisiva y sus luces bajan a poco más de la mitad. **Se reconocen la cara, el pelo y la ropa** en BSL y MakeUp. Sin shaders no cambia |
| Avisos con MakeUp | Ya no salen blancos. El relleno dejó de ser emisivo, y con shaders lleva más cuerpo |
| Distinguirlos sin color | Lluvia, estrella de cuatro puntas. Corte de la danza, flechas que avanzan. Giro, aspas. Rayo, rombos. Meteorito, retícula. Gravedad, anillos. Tajo, tres arcos. Plumas, abanico |
| Gravedad con MakeUp | La cúpula se veía como una bola blanca que tapaba a Aelyra. Con shaders no se dibuja; el piso avisa igual |
| Derrota de la fase III | Sin cambios: es intencional |
| Cielo por fase con shaders | Sin cambios: lo estudia ChatGPT principal |

Ninguna corrección cambia daño, tiempos ni geometría. Las plumas en MakeUp siguen muy claras, y se distinguen por su forma.
