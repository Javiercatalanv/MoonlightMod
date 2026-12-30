# Aelyra.23: Los dominios de los soberanos

Versión privada **1.0.0-beta.15-aelyra.23**, rama `feat/aelyra-23`, que sale de la aelyra.22 (`1b89865`). **No se publicó nada y `main` no se tocó.** Las reglas están en `contrato.md`, sección 27, y la comparación con la .22 en `rendimiento-aelyra23.md`.

## 1. Qué se integró

| Parte | Resultado |
| --- | --- |
| Grimorio ligero de 256 × 256 | Integrado. El de pantalla no cambió |
| Láminas de capítulos existentes | El friso de la corona, en «El último juramento». El paquete no trae más para capítulos que ya existan |
| Sombra, Medusa Estelar y Zorro Lunar | Texturas, tramos nuevos y animaciones |
| Catedral, ruinas y santuario | Los tres, completos: **22 modelos, 448 bloques y 546 caras** |
| Reservado en `arte/reserva` | Láminas de los dos relatos, «Orilla en paz», los tres íconos chicos de logros y la máscara de la Medusa |

No se agregaron bloques, objetos, entidades, mecánicas ni dependencias.

## 2. Conflictos y cómo se resolvieron

| Conflicto | Solución |
| --- | --- |
| El paquete parte de la aelyra.21 | Los cinco archivos que reemplaza estaban iguales en la .22: no se pisó nada |
| El mapa de P5 también es de la .21 | Se comparó con los planos de hoy: 64 variantes de catedral, 1.000 semillas de ruinas y el santuario. Calzan todos |
| El juego de cada persona no sabe dónde hay una estructura ni hacia dónde mira | Lo avisa el servidor, desde el registro que Minecraft ya guarda. Sirve en mundos existentes |
| La textura del brillo de la Sombra se sumaba a la normal y dejaba los ojos y la grieta blancos | Va a poco más de la mitad. Conserva su violeta |
| La Medusa se quemaba hasta quedar blanca con MakeUp y BSL | Con shaders se dibuja sin emisión. Se ve su dibujo con los cuatro paquetes |
| La Medusa invisible se seguía viendo. Venía de antes | Ya no se dibuja |
| La cola del zorro en dos partes necesitaba un dibujo distinto por cara | Se armó con las piezas normales de Minecraft, sin cambiar el modelo del artista |
| El friso y la corona ocupaban el mismo lugar del pliego | Va solo el friso |

## 3. Pruebas

**Automáticas:** 41 pruebas dentro de Minecraft, las pruebas de lógica y **catorce vueltas** en un servidor dedicado. Entre ellas están las de los tres combates, Eternal Eclipse, el juramento, los premios y lo que se guarda.

**La vuelta 14 es nueva,** con estructuras de verdad:

- Catedrales en los **cuatro giros:** 58 de 58 caras en cada una.
- Tres ruinas distintas: 96 de 96. El santuario: 392 de 392.
- El servidor avisa el lugar y el giro correctos de cada una.

**Dentro del juego,** contando cara por cara:

| Qué se hizo | Resultado |
| --- | --- |
| Entrar a la catedral, las ruinas y el santuario | 58, 96 y 392 caras. Ninguna de más ni repetida |
| Sacar un pendón o cambiarlo por lana roja | Se ve lo que hay. Al volver a ponerlo, vuelve |
| Poner lana azul fuera de lugar | Se ve como lana azul |
| Quitar media aguja del trono | No se dibuja ninguna de las dos mitades |
| Recargar los recursos | Todo sigue igual |
| Irse a 9.000 bloques, que se descargue todo, y volver | Vuelve completo |
| Cambiar de dimensión | No queda nada de la anterior |

- **Dos juegos conectados,** con 100 ms de atraso: las dos personas ven los acabados del santuario y de la catedral, y quien sale y vuelve a entrar ahí mismo también.
- **Criaturas:** quietas, sentándose, golpeadas, muriendo, invisibles y la cría.
- **Grimorio ligero:** en las dos manos, en tercera persona y de lejos.
- **Sodium, Iris y shaders:** los tres dominios y las criaturas con Sodium solo, MakeUp, BSL y Complementary. Con Photon también se abre, pero sin tarjeta de video dibuja casi como si no hubiera shaders: ahí falta mirarlo de verdad.

## 4. Lo que no se probó

- Ninguna tarjeta de video. **Nada de esto valida FPS reales.**
- Mods que cambian cómo se arma el mundo, aparte de Sodium e Iris.
- Texturas de otra gente que cambien la forma de esos doce bloques.
