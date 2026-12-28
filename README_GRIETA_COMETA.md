# La fractura dimensional — entrada del cometa

Actualización acumulativa sobre MoonlightMod-completo-Eclipse-y-cometa-corregido.
No cambia las fases de Eclipse, sus ataques, las recompensas, la caída de los
fragmentos, la red ni el reloj del evento. Se mantiene Minecraft 1.21.1 / NeoForge.

## Secuencia visual
- 0–2,4 s: se trazan grietas y ramas escalonadas.
- 2,4–3,25 s: ruptura, fogonazo breve, onda expansiva y apertura del vacío.
- 3,25–8,5 s: el núcleo facetado emerge, aumenta de tamaño y atraviesa la boca.
  La cola crece desde el núcleo hasta la boca, sin dibujar el tramo aún oculto.
- 8,5–11 s: se desprende la cola y termina de desplegarse.
- 11–22 s: la abertura se repliega y el núcleo de plasma se mezcla con el cometa
  normal de esa noche.
- 22–34 s: solo quedan pequeñas grietas y esquirlas que se apagan.

Todas las capas comparten la posición angular del cometa y la misma línea temporal.
El mapa de la abertura mide 25 × 30 grados de extensión total (la abertura útil
ocupa aproximadamente tres cuartos de esa extensión). El contenido luminoso del
núcleo es más pequeño que su cuadro completo; su tamaño visible se ajustó con
respecto al borde útil del portal. No se modificó la trayectoria de las demás noches.

## Recursos y código
- `textures/environment/grieta_vacio.png` (256 × 256): nebulosa, campos de estrellas.
- `textures/environment/grieta_canto.png` (256 × 256): borde irregular, capas de
  cristal y filamentos violeta/cian.
- `textures/environment/grieta_onda.png` (256 × 256): onda concéntrica fragmentada.
- `textures/environment/cometa_entrada.png` (128 × 128): núcleo de plasma facetado.
- `arte/grieta.py`: generador reproducible; las texturas pueden editarse directamente.
- `Estela.java`: geometría, escalas, aparición, desplazamiento, liberación y cierre.
- `CieloCliente.java`: composición aditiva, todas las capas nuevas conservan
  las comprobaciones de VisibilidadCielo de la corrección previa.
- `herramientas/Vista.java`: render local sin Minecraft, con los mismos recursos
  y cuentas, y salida opcional de fotogramas; no simula shader packs.

## Validación
`python3 arte/verificar.py`: 124 texturas validadas.
`PruebaLogica.java`: 1725 comprobaciones pasaron, incluyendo malla, UV, escala,
  apertura, sincronización, tramo visible de la cola y ciclos de una noche.
Java 21: compiladas las clases independientes de Minecraft y la vista previa;
analizada la sintaxis Java del renderizador cliente.

La compilación NeoForge completa no pudo ejecutarse por falta de acceso a la
distribución Gradle. Tampoco se ejecutó Minecraft ni un shader pack real.

## Prueba recomendada dentro del juego
Ver el evento desde superficie despejada, en la primera noche del ciclo, desde
antes del tick `13400` al `14080` (34 segundos de juego). Comparar sin shaders
y con el shader pack utilizado por los jugadores. Probar después desde una cueva
cerrada o un pozo, verificando que no atraviese paredes. En un mundo de pruebas,
con permisos, se puede ajustar la hora cerca del inicio con `/time set 13390`
si ese día corresponde a la primera noche del ciclo.
