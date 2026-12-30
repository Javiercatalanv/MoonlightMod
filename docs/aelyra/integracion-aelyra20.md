# Aelyra.20: integración del arte y consolidación

Versión privada **1.0.0-beta.15-aelyra.20**, rama `feat/aelyra-20`, que sale de aelyra.19 (`9250e48`). **No se publicó nada y `main` no se tocó.**

## 1. Resultado por etapa

| Etapa | Resultado |
| --- | --- |
| Decisiones de progresión | Hechas las cinco que cambiaban algo. `Informe-de-progresion.md`, sección 3 |
| 1 · Compatibilidad | Los 178 archivos revisados uno por uno. Lista completa en `Arte17-20.csv` |
| 2 · Iconos y arquitectura | Integrados |
| 3 · Reliquias | Los siete modelos de bloque, integrados. Los relieves quedan fuera, como opcionales |
| 4 · Equipamiento cosmético | Panel de tres ranuras, botón, natación y hombreras |
| 5 · Grimorio | **Completo,** también el giro de las páginas en volumen |
| 6 · Validación | Secciones 4 y 5 |

## 2. Los 178 archivos

Ningún archivo había cambiado entre la aelyra.18 y la .19, así que nada se pisó. Las sumas del paquete también calzan.

| Clase | Cuántos | Qué son |
| --- | --- | --- |
| Compatible directamente | 120 | Iconos, texturas de bloques y de reliquias |
| Requiere adaptación | 50 | Modelos de bloque, pechera, alas, botón, grimorio y sus láminas |
| Opcional | 7 | Láminas de criaturas. Están instaladas de reserva: el libro muestra la criatura en vivo |
| Conflicto, resuelto | 1 | `fondo.png` |
| Ya integrado | 0 | |

177 quedaron idénticos al paquete.

## 3. Conflictos resueltos

| Conflicto | Cómo se resolvió |
| --- | --- |
| **El fondo del panel tenía dos ranuras** | Se usó la maqueta de tres. La corona ocupa la tercera. «Solo se lucen» ahora se lee al pasar por encima |
| La guía decía que la corona va en el casco | No se siguió: conserva su ranura y sus alturas sobre cada casco |
| **`recursos.py` volvía a escribir los modelos de bloque** | Ya no toca los siete que son de arte |
| Las hombreras se habrían estirado dos veces | El modelo nuevo y el retiro del estiramiento entraron juntos. El ajuste al agacharse no cambió |
| El libro nuevo no trae láminas para «La novena noche» y «Ocho noches» | La primera muestra la Corona del Equilibrio, y la segunda sus gemas |
| Las láminas se achicaban a saltos | Se suavizan al dibujarse. El archivo no cambia |
| En la mano izquierda se veía el canto del libro | Usa las mismas medidas que la derecha, en espejo |
| Dos verificadores suponían texturas de 16 píxeles | Ahora comprueban lo mismo a 32 |

**Luminosidad:** comparé el brillo de cada textura de bloque con la anterior. El mármol del santuario queda casi igual y no se tocó el estanque. El suelo oscuro tiene menos puntos claros, así que los caminos y avisos se distinguen más.

## 4. Pruebas

**Automáticas:**

- 40 pruebas dentro de Minecraft y **once vueltas** en un servidor dedicado. La once es nueva y cubre lo de progresión.
- 200.000 órdenes al azar al paso de páginas: nunca se sale del libro.
- Dentro del juego: 300 órdenes seguidas, cinco cambios de escala con la hoja en el aire, y cierre a la mitad. El juego vuelve enseguida.
- Los dos capítulos secretos no se nombran ni se pueden abrir sin haber vencido.
- Una persona a 0 y 300 ms, y dos a 100 ms. Todo bien.
- La progresión completa se comprueba en cada compilación.

**Mirado en capturas:** el libro en cada momento, en las dos manos y desde afuera; los bloques de cada ritual en sus estados; el farol del Eclipse prendido y apagado; Juicio, Órbitas y sellos; alas al nadar; hombreras de pie y agachado; el castillo por dentro y por fuera con sus vitrales, y la arena del Eclipse. El libro también con MakeUp, BSL, Complementary y Photon.

## 5. Falta comprobar

- Personas de verdad, Windows y tarjeta de video.
- Cómo se siente pasar las hojas con el mouse.
- El cierre del libro con shaders lentos: esas capturas salieron antes de que terminara de abrirse. Corregí el reloj que lo causaba, y no las repetí.
