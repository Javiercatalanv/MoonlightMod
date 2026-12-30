# P5 · Los dominios de los soberanos

Referencia de autoría Aelyra.21, Minecraft 1.21.1 NeoForge. Integrar aparte de los trabajos de narrativa y Aelyra.22. Antes de portar, comparar con la rama integrada los IDs, planos y las clases citadas. Si hay diferencias, omitir el conjunto afectado hasta validar el mapa. No hay Java de producción en P5.

## Qué instalar

- Sustitución directa P5: ninguna. Todos los acabados dependen del contexto. Copiar el contenido de ClienteCondicionado/ a src/main/resources/ únicamente junto a la conexión visual. Hay 22 PNG de 32 × 32 y 22 modelos parciales de bloque, bajo assets/moonlight_cielo/textures/block/p5/ y assets/moonlight_cielo/models/block/p5/. No apuntar un blockstate a estos modelos. Nunca sustituir todo el modelo de un cubo por una lámina.
- ubicaciones.json es el contrato de autoría de esta entrega. Si el cliente lo consume, copiarlo a assets/moonlight_cielo/p5/ubicaciones.json y leerlo como recurso propio en recarga. No se activa automáticamente. Las rutas modelo son identificadores de recursos de modelo, sin prefijo models/ ni extensión. No registrar bloques, items o entidades.
- Editables/ contiene los modelos Java Block de Blockbench con PNG incrustado y el recorte transparente divisa_real.png. La divisa ya está bordada en ambos pendones. No añadir una segunda capa. Los JSON de ClienteCondicionado son la referencia de UV y cullface si se reexporta desde Blockbench.
- P3/ sigue como estudio previo. Para las ubicaciones de P5 prevalecen este documento y el mapa. Dominios.png es una comparación de materiales a escalas distintas. Se omiten piezas circundantes y se acercan las agujas del trono para el detalle. No es una captura dentro del juego.

## Selección local

Cada entrada lleva zona, xyz en bloques locales, cara de destino local, etiqueta del plano, ID exacto de bloque, propiedades requeridas y modelo. Las propiedades son un subconjunto que debe coincidir íntegro. Verificar además la forma visual de origen. Usar el contexto confirmado de la estructura en esa dimensión y los bloques del mundo ya cargados. No decidir por ID de bloque o por cercanía a un jugador. El cliente no debe asumir acceso a las piezas del servidor. Si no dispone de origen y orientación fiables de una instancia de V o R, dejarla desactivada. No se incluye transporte de datos ni se pide modificar generación. Sin confirmación, no buscar patrones por todo el mundo.

### V · Catedral

Marco de CastilloPieza.lugar. Posición = puerta + giro(x,y,z). Transformar también la normal horizontal por el mismo giro. Si la referencia confirmada es el trono, la dirección TronoBloque.MIRA equivale a giro(NORTH). Restar giro(0,3,63) de su posición para recuperar puerta. Verificar el trono y los grupos HIERRO, RELIEVE y PENDON en Catedral.adornos. No usar el trono por sí solo para identificar la estructura.

- Seis juegos en X ±6, Z 16, 24 y 32. En Y 6 sustituir las cuatro caras verticales expuestas del hierro por corona_hierro. Conservar el relieve lunar real en Y 5. En Y 4 usar pendon_real en los extremos y pendon_vigilia en el centro. La tapa inferior y superior permanecen originales. En Y 1 aplicar coro_taracea solo hacia el lateral exterior del respaldo, visible desde la galería. El banco queda libre.
- En Z 65, X ±2, Y 3 y 4, sustituir solo el frente local norte de obsidiana_real por trono_pie y trono_aguja. Si falta una mitad, omitir ambas de ese lado. No tocar el trono, los cofres, la luna luminosa, los vitrales, las ofrendas ni los ladrillos.
- corona_hierro contiene un rebaje máximo de 0,75 unidades de modelo (0,046875 bloques). El campo hundido deja en relieve el oro. El perímetro mantiene el plano original. La luz es la del entorno. Sin máscara emisiva.

### R · Ruinas del altar del Mar de la Luna

Marco de Ruinas.Pieza.medio, sin giro. Origen = posición del altar confirmado menos (0,1,0). Excluir las ruinas pequeñas de mar/Ruina. Solo el alzado en Z −8. Las dos bases cinceladas admiten mármol erosionado. Las columnas mantienen arriba/abajo en ese orden, 10 al pie, 11 en continuidad y 01 al capitel. Las grietas se alternan en Y 2 y 4. Frente y dorso del dintel y del oro usan la pátina. Conservar los huecos del creciente, escaleras, losas, cofre, altar, suelo y restos dependientes de la semilla. Ninguna fractura implica quitar volumen.

### A · Santuario

Solo en moonlight_cielo:santuario_lunar, sumar Santuario.CENTRO (0,128,0). Las posiciones del mapa incluyen el desplazamiento de PlanoSantuario.pilar(n). No sumarlo dos veces. Solo Y local 19 a 27, cara interior de los ocho motivos. La única excepción es la cadena vertical seca. En cada remate hay cuatro engastes de linterna marina, una luminaria, tres cadenas y acentos de perla y oro. No modificar luz de bloque, floración trasera, sellos, obeliscos, refugios, suelo o señales. Estas texturas de luminaria reciben la iluminación existente.

## Conexión recomendada en cliente

1. Cargar los modelos adicionales durante la cocción de modelos. Resolver la textura de cada piel en el atlas de bloques. Preparar un índice inmutable por dimensión, sección, posición y cara tras validar el contexto. Marcar para reconstrucción solo las secciones afectadas cuando cambie el contexto. Limpiar al descargar nivel, chunks o recursos.
2. En la creación de la malla de sección usar un adaptador de modelo que reciba posición y estado, o datos de modelo preparados para esa posición. Conservar el modelo delegado sin cambios fuera del índice. Un getQuads sin posición ni contexto no basta. No mutar listas o quads compartidos. No cambiar el render de inventario. Evitar consultas a nivel vivo desde trabajadores de mallado.
3. Para una cara horizontal candidata confirmar que existe la cara original completa, expuesta, opaca y con material esperado. Si el recurso activo tiene geometría incompatible o una pieza faltante, devolver el original. Reemplazar solo la cara delegada seleccionada. Los modelos de panel apuntan a NORTH en origen. Girar alrededor de (8,8,8) hasta la normal de destino en mundo, conservando la vertical y el dibujo sin espejo. Con el giro de bloque horario visto desde arriba, NORTH/EAST/SOUTH/WEST corresponden a 0/90/180/270 grados. Usar las UV locales de la cara sin fijarlas al mundo.
4. En la corona agrupar los quads north y los laterales sin cullface del rebaje como una sola pieza asociada a la visibilidad del frente. No devolver esos laterales además en la pasada general. Conservar iluminación de vértices, oclusión ambiental, profundidad y descarte originales. Evitar duplicar el frente, incluso con shaders. Sin offsets hacia fuera, emisión aditiva ni transparencias de pantalla.
5. Para cara=modelo sustituir exclusivamente la malla de la cadena indicada. Usar sus dos planos cruzados de doble cara, alpha cutout y sin recorte por vecino de cara completa. Mantener el eje Y, la envolvente estrecha y el estado físico original. Si está anegada o inclinada, mantener el modelo original. No acumular nuestra cadena sobre la vanilla.
6. Coste incremental de caras planas prácticamente neutro si se retira la cara anterior. Reservar el relieve para los seis hierros. Si el cliente necesita ahorro, usar solo su cara plana con el mismo PNG de corona. Cachear las cuatro orientaciones por recarga. No recorrer los 546 registros por fotograma. Sin entidades, partículas, luces ni animaciones nuevas.

## Aceptación y reversión

Probar primero una catedral con los cuatro giros, visibilidad desde pasillo y galerías, esquinas de corona y media luna intacta. Comparar después ruinas noche/día y las ocho orientaciones de pilares con niebla y shaders. Confirmar que lana, hierro, tablones, cadenas y linternas colocados fuera del mapa se ven idénticos. Probar un chunk ausente, recarga de recursos, cambio de dimensión, un bloque retirado y repetición de la batalla. Revisar mipmaps del eslabón y z-fighting en vistas rasantes. No se midieron FPS.

Reversión por zona: dejar de seleccionar sus entradas e invalidar las secciones. Para retirar todo, quitar el adaptador y referencias de carga, borrar solo los dos directorios p5 de modelos y texturas y el mapa instalado. Recargar recursos. No hay datos persistentes que migrar.
