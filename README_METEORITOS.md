# Moonlight Mod — meteoritos

Actualización acumulativa sobre la grieta dimensional anterior. Mantiene Minecraft
1.21.1 / NeoForge. **Actualizar el servidor y todos los clientes juntos:** Red
pasa del protocolo 3 al 4 por el nuevo paquete visual `caer`.

## Cambios visuales
* En la bóveda del cielo, los cinco trozos se desprenden escalonadamente, tienen
  núcleos de plasma propios y dos hebras de estela. Son una representación
  ambiental, no cinco meteoritos físicos adicionales.
* En el mundo, un modelo de roca de seis volúmenes rota y se envuelve en plasma.
  La cola está formada por tres cintas y sigue las posiciones anteriores.
  El vuelo conserva 70 ticks (3,5 s a 20 TPS), el mismo lugar inicial y final;
  se curvó suavemente la trayectoria para aumentar la aceleración vertical.
* Se conservan los ticks de disparo e intercepción del vigía (36 y 18 ticks
  restantes), y se usa el mismo cálculo de posición en servidor y cliente.
* Al llegar: breve destello, onda sobre el terreno, esquirlas, partículas de
  polvo y humo. La onda es decorativa y no causa daño. La generación y
  protección del cráter y los objetos obtenidos siguen siendo las originales.
* La intercepción tiene un destello y ondas tridimensionales propios, sin
  impacto en tierra. La sacudida de cámara es local y respeta la opción de
  distorsión de pantalla.

## Sonido
Efectos originales de ruido filtrado, graves, viento, cristales y escombros,
sin música ni muestras ajenas, mono Vorbis a 44,1 kHz.
* `meteorito_lejos.ogg` (1,72 s) — a los 65 ticks restantes: rugido atmosférico.
* `meteorito_cerca.ogg` (1,55 s) — a los 30 ticks restantes: plasma / silbido.
* `caida.ogg` (3,35 s) — impacto principal, graves, corteza y eco.
* `meteorito_intercepto.ogg` (1,62 s) — fractura aérea, sin el golpe terrestre.
Los dos avisos se emiten en las posiciones de vuelo correspondientes; son
sonidos posicionales de una sola reproducción (no un bucle que siga al núcleo).
Se añadieron subtítulos en inglés y los cuatro archivos de español del mod.

## Arquitectura
* `Meteorito.java`: geometría y trayectoria compartida, sin APIs de Minecraft.
* `Cometa.java`: sincroniza cada 10 ticks con los jugadores próximos a 256
  bloques del destino y emite el evento final. Decisiones y recompensas
  permanecen en el servidor.
* `MeteoritosCliente.java`: mallas interpoladas, límite de 64 efectos, expiración,
  limpieza al cambiar de mundo o desconectarse, profundidad de terreno activada.
  Bajo techo se realiza además un raycast antes de pintar el efecto. Conserva
  la corrección anterior de VisibilidadCielo para la bóveda.
* `arte/meteoritos.py` y `arte/meteorito_sonidos.py`: fuentes de arte reproducibles.
* `herramientas/VistaMeteorito.java`: previsualiza ambas secuencias con geometría
  y texturas reales. No simula partículas vanilla, rayos del vigía, shader packs,
  forma final del cráter o atenuación espacial de Minecraft.
* `arte/muestras/meteorito_*.png`: fotogramas de esa vista.

## Validación y prueba
129 texturas validadas con `python3 arte/verificar.py`.
1936 comprobaciones en Java 21, incluidas trayectoria, malla, intercepción,
expiración y fragmentos distantes. Reproducción y decodificación de los OGG
verificadas con FFmpeg. Sintaxis de las nueve clases del mod modificadas analizada.
La compilación completa de NeoForge no fue posible porque el entorno no permite
descargar Gradle. No se probó en Minecraft ni con shader packs reales.

En un mundo de pruebas, con permisos de administrador, ejecutar
`/moonlight caida` y mirar el cielo (Overworld). Probar con shaders y sin ellos,
desde terreno despejado y bajo techo. Repetir cerca de un vigía cargado para ver
la intercepción, y confirmar la protección del terreno y los drops. Para el
evento natural, esperar a la Noche del Cometa.
