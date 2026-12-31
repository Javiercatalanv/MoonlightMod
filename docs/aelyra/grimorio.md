# El grimorio de los soberanos: cómo funciona

Al día con la **aelyra.20**, que integra el arte de Arte 17-20.

## Lo esencial

- El libro es **un ícono plano en el inventario, un modelo en volumen en las manos y una pantalla propia**. No usa el libro de Minecraft ni ninguna biblioteca.
- **El objeto no guarda nada.** Lo leído es de la persona, así que perder el libro no pierde los capítulos.
- **El servidor decide qué está abierto.** La pantalla solo lo muestra.
- Se puede cambiar toda la pantalla sin tocar capítulos, textos, desbloqueos ni mundos.

## Archivos

| Qué | Dónde |
| --- | --- |
| Objeto, hojas, atril, datos de cada persona | `src/main/java/moonlight/cielo/libro/Libro.java` |
| Lista de capítulos, secciones y qué los abre | `libro/Entrada.java` |
| Bloque del atril | `libro/AtrilBloque.java` |
| La pantalla | `cliente/LibroPantalla.java` |
| El modelo, el doblez de las hojas y el cierre | `cliente/celestial/DibujoLibro.java` |
| El paso de páginas, sin Minecraft | `logica/GiroLibro.java` |
| Quién abre la pantalla | `cliente/Pantallas.java`, método `leer` |
| Mensajes | `Red.java`: `Leer` y `Gema` |
| Textos, en español e inglés | `herramientas/libro_textos.py` |
| Modelos, receta y botín | `herramientas/recursos.py` |

Rutas de recursos, bajo `src/main/resources/assets/moonlight_cielo/`:

| Recurso | Ruta | Medida |
| --- | --- | --- |
| Ícono del libro | `textures/item/libro_moonlight.png` | 16 × 16 |
| Ícono de la hoja | `textures/item/hoja_lunar.png` | 16 × 16 |
| Tapa | `textures/gui/libro_tapa.png` | 148 × 192 |
| Dos páginas abiertas | `textures/gui/libro_paginas.png` | 296 × 192 |
| Láminas | `textures/gui/grimorio/`: `indice`, `receta`, `seccion_…` y `entrada_…` | 432 × 288, y `receta` 116 × 42 |
| Modelo de la pantalla | `celestial/grimorio.json`, `textures/entity/grimorio.png` y `_brillo` | 1024 × 1024 |
| Modelo de las manos | Los mismos nombres con `grimorio_ligero` | 1024 × 1024 |
| Íconos de las gemas | `textures/item/logros/gema_00_verdad.png` … `gema_15_regreso.png` | 64 × 64 |
| Modelo del objeto | `models/item/libro_moonlight.json`: plano en inventario, suelo y marco; en volumen en las manos | |
| Atril | `models/block/atril_lunar.json`, `textures/block/atril_lunar_paginas.png` | |
| Voces de las gemas | `sounds.json`, `Sonidos.GEMAS` | 16 |

Los JSON de modelos, recetas e idiomas **los escribe `recursos.py`**. Si se editan a mano, la próxima vez se pierden.

## Del clic a la página

1. La persona usa el libro (`Libro.DelLibro.use`).
2. El servidor manda `Red.Leer(hojas, santuario, vencio, gemas)`.
3. `Pantallas.leer` abre `LibroPantalla` con esos cuatro datos.
4. Desde ahí todo ocurre en la pantalla. Lo único que vuelve al servidor es `Red.Gema(cual)`, al leer una gema.

El servidor revisa cada `Gema`: el número va de 0 a 15, la persona ya venció y lleva el libro encima.

## Estados de la pantalla

| Estado | Condición en el código | Qué se ve |
| --- | --- | --- |
| Abriéndose | `abriendo < 14` | El modelo con su clip `ABRIR`. Un clic la salta. Después las páginas aparecen encima en 3 ticks |
| Pasando hoja | `giro.anda()` | La hoja doblada en ocho partes, 18 ticks |
| Índice | `seccion == null` | La luna, cuántas hojas lleva y las seis secciones |
| Lista | `seccion != null`, `entrada == null` | Descripción a la izquierda, capítulos a la derecha |
| Capítulo | `entrada != null` | Dibujo o criatura, título y texto, de a dos páginas |
| Las gemas | `entrada == OCHO_NOCHES` | Cuadrícula de 4 × 4, y al lado la promesa y su respuesta |

### La hoja que se dobla

1. Al empezar, los dos pliegos se dibujan una vez aparte, con el texto real, el idioma y la escala del momento.
2. Esos dibujos se reparten en ocho franjas que siguen los huesos `hoja_0` a `hoja_7` de `PASAR` o `VOLVER`.
3. Debajo quedan los pliegos de verdad: el de antes a un lado y el que sigue al otro.
4. El lugar nuevo se confirma cuando la hoja termina de caer.

| Si a mitad de una hoja… | Pasa esto |
| --- | --- |
| se pide otra | Espera una sola, y la hoja se apura al triple |
| se pide volver a donde se estaba | La misma hoja se devuelve desde donde va |
| cambia el tamaño, la escala o el idioma | Se corta y queda en lo último confirmado |
| se cierra el libro | El juego vuelve enseguida |

**Al cerrar** no hay que esperar: la pantalla se va y el libro se cierra encima del juego, bajando hacia la mano, durante 14 ticks.

**Con «Efectos de distorsión» en 0** no hay modelo ni hojas doblándose: se ve la tapa plana de siempre y las páginas cambian directo.

**Se recuerda el último lugar** (`ultimaSeccion`, `ultimaEntrada`) hasta cerrar el juego.

## Manejo

| Entrada | Hace |
| --- | --- |
| Clic izquierdo | Toca lo que haya debajo |
| Clic derecho, Retroceso | Vuelve un nivel |
| Rueda, flechas izquierda y derecha | Pasa de a dos páginas |
| Tecla del inventario, Escape | Cierra |

No pausa el juego. No hay búsqueda, marcadores ni manejo con control. El lector de pantalla no lee los capítulos.

## Medidas

- Pantalla: 296 × 192. Margen izquierdo 20, página derecha desde 160, arriba 18.
- Texto: 116 de ancho por página, 9 por renglón. **9 renglones** en la primera página del capítulo y **16** en las demás.
- El texto se reparte solo con `font.split`. `\n\n` separa párrafos.
- Cada capítulo de una lista ocupa 23, o 21 si son siete. **Caben siete por sección.** Historia, Criaturas y Equipo ya tienen siete: uno más se saldría de la página.
- Colores: tinta `232A55`, títulos `3D2A78`, apagado `8C88AE`, marca `4F7FD9` al 19 %.

## Qué abre cada capítulo

Son 34, en `Entrada`. **El orden importa:** los que piden hoja se abren en el orden en que están escritos, y cada persona guarda solo cuántas lleva.

| Se abre con | Cuántos | Cómo se ve cerrado |
| --- | --- | --- |
| `SIEMPRE` | 12 | Siempre está abierto |
| `HOJA` | 16 | «Hoja perdida» |
| `SANTUARIO`, al entrar por primera vez | 4 | «Un lugar por descubrir» |
| `VICTORIA`, al vencer a Aelyra | 2 | **No aparece.** Ni siquiera se dice que existe |

- **El primer libro** llega solo, al entrar al mundo. Otro se hace con un libro y una esquirla de cristal, o lo entrega el atril si la persona no lleva uno.
- **Las hojas** salen en cofres del Mar: una o dos por ruina, una por castillo y dos en la sala del rey.
- **El atril** está en cada castillo. Gasta una hoja y abre el capítulo siguiente **a todos los que estén a 12 bloques**, a cada uno el suyo.

## Lo que se guarda

Son datos de la persona y se conservan al morir. **Cambiarles el nombre borra el avance de los mundos que ya existen.**

| Nombre | Tipo | Qué es |
| --- | --- | --- |
| `moonlight_cielo:hojas_libro` | Entero | Hojas agregadas, de 0 a 16 |
| `moonlight_cielo:libro_recibido` | Sí o no | Ya recibió el primero |
| `moonlight_cielo:santuario_visto` | Sí o no | Ya entró al santuario |
| `moonlight_cielo:gemas_leidas` | Entero | Un bit por gema |

Las victorias están en el archivo del santuario: `Acceso.victorias`.

## Dónde conectar lo nuevo

| Pieza | Punto de entrada |
| --- | --- |
| Capítulo nuevo | Una línea en `Entrada` y su texto en `libro_textos.py`. Si no calzan, `recursos.py` se detiene |
| Lámina de un capítulo | `textures/gui/grimorio/entrada_<nombre>.png`. Si no existe, se ve el ícono del capítulo |
| Libro sobre el atril | `AtrilBloque` no tiene `BlockEntity`. Para animarlo hay que agregársela |

Para que otras personas vean a alguien abrir el libro haría falta un mensaje nuevo. Hoy lo ven cerrado en su mano.

## El último pliego, desde la aelyra.22

Dos páginas después del final de «La novena noche», para quien venció y oyó el juramento. Las dibuja `juramentoFinal` en `LibroPantalla`. El total de pliegos sube solo para esa persona; a las demás no se les nombra. Reglas en `contrato.md`, sección 26.

## Los dos relatos, desde la aelyra.24

«El farol apagado» y «Las cuentas del rey» van después del final de «La novena noche» y antes del último pliego. Cada uno ocupa un pliego y se agrega solo para quien tiene su logro. El servidor los manda en un número: 1, 2 y 4 son el farol, las cuentas y el último pliego. Reglas en `contrato.md`, sección 28.

## Lo que no debe cambiar

- Los nombres de los datos guardados y del objeto `libro_moonlight`.
- El orden de los capítulos que piden hoja. Uno nuevo con hoja va **después de `HISTORIA_6`**.
- Que el servidor decida qué está abierto y revise cada gema.
- Que los dos capítulos de la victoria no se nombren antes de vencer.
- Las correspondencias de las dieciséis gemas.

## Cómo probarlo

- `elLibroSeCompletaConHojas` y las pruebas de las gemas en `SantuarioPrueba` cubren los desbloqueos. No dependen del dibujo.
- `PruebaLogica` aprieta 200.000 veces al azar el paso de páginas.
- La escena `grimorio` de `Vistas.java` lo abre, lo apura con 300 órdenes, cambia la escala con la hoja en el aire y lo cierra a la mitad.
- Conviene revisar todas las escalas de interfaz, español e inglés, y ventana chica. Minecraft asegura 320 × 240 como mínimo: una pantalla más grande que eso no siempre cabe.

## Sin resolver

Está en `pendientes-aelyra24.md`.
