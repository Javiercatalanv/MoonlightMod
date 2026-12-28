# Corrección de visibilidad del cometa con shaders

## Problema observado
En Minecraft 1.21.1 con NeoForge y shaders, el cometa podía aparecer como
una silueta oscura superpuesta a bloques sólidos al estar bajo tierra.
El dibujo original se enviaba en AFTER_SKY sin comprobar el cielo desde la
cámara. La combinación y profundidad del framebuffer dependen del shader pack.

## Cambios
- VisibilidadCielo.java comprueba la posición real de la cámara, el chunk
  cargado y el acceso al cielo. También comprueba físicamente la dirección
  vertical con las formas visuales de los bloques, sin depender de la
  profundidad del shader. Si no hay cielo abierto, no se envían los cuadros
  del cometa/estela/fragmentos/grieta ni las constelaciones del Overworld.
- Para la geometría del cometa y la grieta, se comprueban asimismo esquinas y
  centro de cada cuadro, con sectores angulares cacheados por render y rayos a
  128 bloques. Es una protección conservadora contra paredes/pozos cercanos
  aun cuando la columna vertical esté abierta.
- En el Mar de la Luna se conserva el domo del cielo. Se aplica el mismo
  requisito de cielo abierto a las texturas celestes, y el filtro direccional
  a la estela.
- Las fases, la caída de los fragmentos, los drops, el combate y la gestión
  del cometa no cambian. No se cambia la paleta, la textura ni su animación.
- No requiere detectar Iris, Oculus o un shader pack particular; no se agrega
  ninguna dependencia ni se cambia la versión del mod.

El filtro es deliberadamente conservador: desde una cueva sin acceso vertical
directo al cielo, los efectos del mod se ocultan incluso al mirar por una
abertura lateral. Cerca de obstáculos, puede recortar cuadros del cometa. Las
pruebas direccionales no son un reemplazo completo de la profundidad por píxel
del motor. La cueva completamente cubierta queda excluida antes de llamar al
renderizador.

## Verificación y prueba en Minecraft
- Prueba simulada de la lógica con cámara bajo techo, chunk no cargado, agua,
  techo con iluminación desactualizada, cielo abierto, pozo y cambio de techo.
- Comprobaciones de sintaxis Java y verificador del proyecto.
- No se pudo compilar con NeoForge: el entorno no puede descargar Gradle.
  Todavía hay que probar el shader específico en Minecraft.

1. Compila el código con Java 21 y `./gradlew build`.
2. Con los shaders desactivados y luego activados, observa el cometa a cielo
   abierto; debe conservar su forma.
3. Coloca un techo opaco sobre la cámara o entra en una mina cerrada y mira
   hacia donde estaba el cometa: no debe dibujarse.
4. Pruébalo desde un pozo abierto verticalmente y con una pared que tape el
   cometa; no debe superponerse a la pared cercana.
5. Sal a la superficie: el cometa debe volver a verse cuando esté despejado.
6. Repite en primera/tercera persona y durante la grieta y caída.

La corrección de este problema es del lado del cliente. Si ya usas el paquete
completo anterior que contiene las mejoras de Eclipse, el servidor no necesita
cambios específicos para esta corrección visual; los jugadores sí deben actualizar
su mod cliente. Si se actualiza desde el mod previo al rediseño de Eclipse, el
servidor y clientes deben usar una versión compatible por sus nuevos datos
sincronizados.
