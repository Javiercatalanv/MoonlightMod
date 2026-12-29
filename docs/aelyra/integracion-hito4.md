# Integración del Hito 4: el arte definitivo de la fase III

Versión de prueba **1.0.0-beta.15-aelyra.15**, rama `feat/aelyra-hito4-integracion`, que sale de `feat/aelyra-fase3` (aelyra.14). **No se publicó nada y `main` no se tocó.**

## 1. Resultado

El parche se aplicó una vez, limpio, sobre aelyra.14. El Hito 4 completo compila, abre en cliente y en servidor dedicado, y los tres ataques calzan en su tick. No cambiaron el daño, las ventanas de golpe, la red, las voces ni los subtítulos.

Quedan sin comprobar: FPS en un computador normal, cómo suena de verdad para una persona, y los derechos de voces y sonidos.

## 2. Qué corregí

| Problema | Arreglo | Dónde |
| --- | --- | --- |
| Ocho texturas nuevas no estaban en la lista del arte y la revisión fallaba | Agregadas | `arte/lista.json` |
| En el Juicio, desde el suelo no se notaba cuándo caía la luz: solo había haces | El piso sin sombra se cubre con un velo de oro del 110 al 139 | `FaseTres` |
| Las barras de la jaula se veían negras desde afuera | El color va por las dos caras | `SenalesIII` |
| Con MakeUp, los haces de la entrada eran un muro blanco que tapaba a Aelyra | Con shaders se dibujan transparentes. Quedan suaves en los tres paquetes | `PincelIII`, `DibujoAelyra` |
| Hasta cuatro jaulas sonaban idénticas en el mismo tick y saturaban | Cada una lleva un tono apenas distinto (0,97 a 1,03) en aviso, cierre y estallido | `Escena` |
| El aviso del cometa podía cerrar el servidor si había un jugador puesto por otro mod o por una prueba. Es de antes del Hito 4 | Se envía solo a quien tiene el mod | `Cometa` |

`Coreografia` se borró, como venía en el parche: los clips ya duran 190, 160 y 270.

## 3. Pruebas automáticas

| Prueba | Resultado |
| --- | --- |
| Recursos regenerados con los tres programas | Idénticos a los entregados |
| Animaciones (`comprobar.cjs`) | JUICIO 190, PRISION 160, ORBITAS 270. Huesos y otros seis clips sin cambios |
| Lógica y ataques | 1.997 y 13.240.889 comprobaciones |
| Señales (`PruebaSenales`) | 12.981 comprobaciones |
| Pruebas dentro de Minecraft | 31 de 31 |
| Servidor dedicado | Cinco vueltas completas, con cortes de golpe y dieciséis ataques de la fase III |
| Recarga de recursos | Sin errores; las órbitas y la jaula se dibujan bien después |

**Conexión lenta, con 0 y 300 ms:** lo que toca en la pantalla es lo que pega en el servidor, en el mismo tick.

**Dos juegos de verdad conectados al mismo servidor, con 100 ms:**

- Cada una quedó encerrada una vez y la otra la abrió con tres golpes, sin daño para nadie.
- Las dos en la misma jaula: una salió por la abertura sin daño y la que se quedó recibió un golpe.
- Al desconectarse la encerrada, la jaula se abrió sola. Al volver no estaba presa y seguía en la pelea.
- Al desconectarse a mitad de las órbitas y volver, las vio en el tick en que iban.

Los dos juegos los manejó un programa, en una misma máquina.

## 4. Observado en el juego

Revisé fotos detenidas en el tick exacto, y video.

| Qué | Lo que se ve |
| --- | --- |
| Entrada | La luz baja al altar, recorre el centro y Aelyra aparece de a poco. El cielo pasa de rosado a violeta en la fase III |
| Juicio | Las sombras suben por las gradas de pilares y obeliscos. En el 109 el piso está oscuro, del 110 al 139 encendido y en el 140 apagado |
| Prisión | El frente del cerrojo mira hacia afuera. La abertura se entiende en los dos sentidos sin ver el cerrojo. Cada golpe apaga una luz y lo agrieta. En el 135 sigue cerrada y en el 136 estalla |
| Órbitas | En el 59 los cuerpos son transparentes y en el 60 sólidos. Los anuncios se ven en 100 y 170, los cambios en 130 y 200. En el 229 están y en el 230 no |
| Sin shaders, MakeUp, BSL y Complementary | Los tres ataques se leen en los cuatro casos |

El color del cielo con shaders lo decide cada paquete: solo se agrega una banda baja en el horizonte.

## 5. Cuadros contra aelyra.14

Mismo lugar, mismo tick, 23 cuerpos, tres vueltas alternadas de cada versión. **Es una máquina sin tarjeta gráfica:** sirve para comparar, no para saber los FPS reales.

| Escena | aelyra.14 | aelyra.15 | Peor 1 % | Diferencia |
| --- | --- | --- | --- | --- |
| Quieta, desde arriba | 32,4 ms | 32,7 ms | 45,0 → 48,2 | +1 % |
| Quieta, desde el suelo | 26,7 ms | 26,2 ms | 37,7 → 34,0 | −2 % |
| Órbitas avisando, desde arriba | 36,4 ms | 41,7 ms | 47,3 → 57,9 | **+15 %** |
| Órbitas, desde arriba | 36,2 ms | 41,3 ms | 48,9 → 54,2 | **+14 %** |
| Órbitas, desde el suelo | 30,8 ms | 36,4 ms | 41,4 → 44,9 | **+18 %** |
| Juicio, desde arriba | 36,4 ms | 36,2 ms | 48,8 → 45,3 | −1 % |
| Prisión, desde el suelo | 26,8 ms | 26,4 ms | 34,6 → 33,2 | −2 % |

Las órbitas pasan de 62.904 a 127.992 vértices, y preparar el dibujo tarda 1,6 ms más por cuadro. Se midió antes de los últimos ajustes: el velo del Juicio era entonces un disco igual, con otra mezcla.

## 6. Sonidos

Grabé lo que sale del juego a velocidad normal, con el volumen al 100 %. **Analicé la señal; no puedo juzgar si suenan bien.**

- Los quince suenan, cada uno a menos de 25 milésimas de su momento.
- **Bucles:** duran justo 2 segundos y no hay salto entre el final y el comienzo. El de las órbitas termina unos 5 dB más fuerte de lo que empieza: puede sentirse como un pulso en cada vuelta.
- **Cuatro jaulas a la vez:** el volumen promedio bajó entre 1,5 y 3,5 dB. Las muestras al tope pasaron de 31 a 14 en toda la grabación, menos de una milésima de segundo.
- Al abrir una jaula, su giro puede quedar sonando hasta 2 segundos, muy bajo.

## 7. Pendiente

1. **Derechos** de las voces, los quince efectos nuevos y el «ARISE». Sin eso no se publica.
2. **FPS en un computador normal,** sobre todo en las órbitas.
3. **Escucharlos:** los bucles, y varias jaulas juntas.
4. **Dos personas de verdad** en computadores distintos.
5. La fase IV no empieza todavía.

## 8. Para probarlo

Dentro del santuario: `/moonlight aelyra fase 3` y después `/moonlight aelyra ataque juicio`, `prision` u `orbitas`. Todos los que jueguen necesitan esta misma versión.
