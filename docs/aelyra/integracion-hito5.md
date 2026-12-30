# Integración del Hito 5: la fase IV y el desenlace

Versión de prueba **1.0.0-beta.15-aelyra.16**, rama `feat/aelyra-hito5`, que sale de `feat/aelyra-hito4-integracion` (aelyra.15). **No se publicó nada y `main` no se tocó.**

## 1. Resultado

La pelea ya se juega entera: eclipse, regreso de Vaelkor, cuatro sellos, vuelta a la barrera, supernova, duelo final y desenlace. Aelyra solo cae si alguien la vence, y los premios no dependen de la escena. Las reglas están en `contrato.md`, sección 20.

Quedan sin comprobar: **personas de verdad jugando,** cómo suena, los FPS en un computador con tarjeta de video, Windows, y los derechos de voces y sonidos.

## 2. Qué se integró

| Parte | Cómo quedó |
| --- | --- |
| Arte de ChatGPT | Los 137 archivos y 71 texturas entraron sin conflictos |
| Eclipse | Quince gemas se apagan con Esperanza al final. Regreso baja como objeto del mundo cuando Eclipse toca el piso |
| Vaelkor y su guardia | Una sola criatura por pelea; no pelea, no estorba y no se guarda. Dibuja al rey, a los cinco caballeros y todo lo demás |
| Animaciones conjuntas | Las manos se encuentran del tick 136 al 150, a menos de 0,23 bloques del punto que marcó ChatGPT |
| Sonidos | Los 20 nuevos, con subtítulos en dos idiomas. Las cuatro frases reservadas suenan una vez, en su momento |
| «Descansen» | Letrero y mensaje con el nombre de quien lleva la corona. Sin voz: no hay grabación |
| Premios | Alma de Aelyra y Corona del Equilibrio. Una sola entrega, aunque la persona esté llena, afuera o desconectada |
| Reliquias | Lunaris, arco y flecha, armadura, alas, halo y dos pedestales. Se piden con `/moonlight aelyra reliquias` |

## 3. Problemas que aparecieron y corregí

| Problema | Arreglo |
| --- | --- |
| La frase «Promesa» no sonaba nunca: ocurría en el primer tick de la escena, y ese tick se saltaba | Se recuperan los ticks saltados. Queda una prueba que la cuenta |
| Los sonidos de la jaula no se podían cortar, porque Minecraft los ponía en otro canal. **Venía de aelyra.15:** por eso el giro seguía hasta 2 segundos | Van en el canal de la pelea, y el giro se corta al abrirse la última jaula |
| La corona de la escena podía ir a quien solo vino a mirar | Primero quienes entraron por el altar |
| Con BSL, el eclipse no tapaba la Luna | La sombra se dibuja también como parte del mundo |
| La luz de la supernova se veía como una pared café contra el cielo negro | Nace fuerte en el piso y se deshace hacia arriba |
| Lunaris no encontraba su textura en la mano | Agregada a las que junta Minecraft |
| El arco se veía plano y chico | Se dibuja el modelo con volumen, con su flecha mientras se tensa |

## 4. Pruebas

### Automáticas

| Prueba | Resultado |
| --- | --- |
| Recursos y modelos regenerados | Idénticos a los guardados |
| Texturas, lógica y ataques | Bien. 296 texturas |
| Peor ruta a pie, con 1, 2, 4 y 8 personas (**simulación**) | Siempre alcanza, con 30 % de margen o más |
| Pruebas dentro de Minecraft | 35 de 35 |
| Servidor dedicado, siete vueltas | Completas |

### En un servidor de verdad, con personas simuladas

Las vueltas 6 y 7 son nuevas:

- Bajar del 20 % en medio del Juicio, la Prisión y las Órbitas: no quedan jaulas ni zonas.
- Éxito y falla. Sin barrera pega 30 una vez, también al centro; con ella, solo a quien está afuera.
- El mismo sello tocado por tres personas en el mismo tick cuenta una vez.
- No valen los toques de lejos, de un espectador, de alguien ajeno a la pelea, ni desde otra dimensión.
- Desconexión y vuelta en el eclipse, los sellos, la vuelta, la supernova, agotada, la caída y la promesa; muerte; salida a mitad de la escena.
- Abandono total en cinco momentos, orden de administrador en tres, y corte del servidor en plena fase IV: no queda rey, barra, obelisco encendido ni pelea.
- Grupos de 1, 2, 3, 4 y 8.
- Premios con inventario lleno, desconectado y en dos peleas seguidas. En la prueba al azar, 43 victorias dieron exactamente 43 almas, y 8 personas, 8 coronas.

### Con juegos reales conectados y manejados por un programa

| Conexión | Resultado |
| --- | --- |
| 0 y 300 ms, una persona | Tocar tres veces rompe un sello. Entrar a la barrera justo antes de la luz salva; un instante después, no. El golpe llega en el mismo tick que se ve |
| 100 ms, dos personas | Las dos tocan el mismo sello y cuenta una vez. Una se desconecta en el eclipse y en el desenlace, y vuelve al momento correcto. Un alma y una corona para cada una |

### Tiempo por cuadro contra aelyra.15

Mismo lugar, mismo tick, tres vueltas alternadas, **sin tarjeta de video**. Sirve para comparar, no para estimar FPS.

| Escena | aelyra.15 | aelyra.16 |
| --- | --- | --- |
| Arena quieta, desde el suelo | 27,1 ms | 26,8 ms |
| Órbitas, desde arriba | 42,0 ms | 42,2 ms |
| Órbitas, desde el suelo | 37,1 ms | 37,6 ms |
| Juicio, desde arriba | 36,5 ms | 37,0 ms |
| Prisión, desde el suelo | 27,2 ms | 27,0 ms |
| Eclipse / regreso, desde el suelo | | 27,5 / 28,6 ms |
| Supernova, desde el suelo | | 29,4 ms |
| Promesa / corona, de cerca | | 30,8 / 30,6 ms |

Las diferencias con aelyra.15 están dentro de lo que varía de una vuelta a otra. No hizo falta optimizar.

### Sonido, medido y no escuchado

- **Bucle de las órbitas:** el sube y baja está dentro del sonido y se repite cada segundo, no solo al volver a empezar. Su fuerza media es unos 10 dB más baja que la de los demás. No lo cambié.
- **Cuatro jaulas a la vez:** 16 muestras al tope en 107 segundos, igual que en aelyra.15.

### Shaders

Eclipse, sellos, supernova, desenlace y reliquias se ven sin shaders y con MakeUp, BSL y Complementary. Los recursos se recargaron a media pelea sin problemas.

## 5. Decisiones provisionales, para Javier

1. **Plazo de los sellos:** 56, 49, 40 o 27 segundos, según cuántos le tocan a cada persona.
2. **Vuelta a la barrera:** 13 segundos. Radio: 5,5 bloques.
3. **Supernova:** 30 de daño. Sin buena armadura mata de un golpe.
4. **Si falla,** los sellos rotos siguen rotos y se intenta otra vez, sin límite.
5. **Agotada,** Aelyra no ataca más: el último 20 % de su vida se baja sin riesgo.
6. **Eclipse:** 36 segundos sin poder herirla.
7. **Premios:** un alma por victoria y una corona por persona, para siempre.
8. **Reliquias:** cómo se consiguen, sus números, y si las alas y el halo ocupan la pechera y el casco.
9. **Heaven's Collapse y Divine Execution:** no están programadas. Falta definir cómo se avisan, dónde pegan, cómo se esquivan y cuánto quitan.

## 6. Pendientes para los demás

| Quién | Qué |
| --- | --- |
| Arte | Ajuste de la Corona del Equilibrio sobre la cabeza: es más ancha que ella. Hoy no se puede llevar junto con un casco |
| Arte | Animaciones de Lunaris y vuelo de las alas: están guardadas y no se usan, porque no hay habilidades |
| Arte | Ícono plano de la corona y los pedestales. Hoy se dibuja el modelo en el inventario |
| Sonido | Voz para «Descansen», o confirmar que se queda en texto |
| Sonido | Escuchar la mezcla de la supernova, y el bucle de las órbitas |
| Javier | Derechos de las voces y los sonidos. Sin eso no se publica |
| Javier | Jugarla en Windows con otra persona, y mirar los FPS |
