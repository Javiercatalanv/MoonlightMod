# Aelyra · Arte 06 · Santuario, efectos de combate, caídas, Serafín y Reflejo

Paquete acumulativo de arte sobre ff8f05a4bed0f306951155a1543e628318d18731 (Aelyra.10). Sustituye Arte 01 a 05. El paquete de sonido que Claude integra por separado sigue siendo necesario. No contiene JAR. Conservar los cambios propios de la rama y no publicar.

## Integración de Arte 06

Usar solo la vía que corresponda. Conservar los cambios de Claude, especialmente voces, efectos de sonido y jugabilidad. No publicar.

- Sobre Aelyra.10 sin arte previo, seguir la integración acumulativa de abajo.
- Sobre Arte 05 exacto, ejecutar git apply --check Desde-05/solo-santuario.patch y después git apply Desde-05/solo-santuario.patch. No combinarlo con arte-06.patch.
- Si la rama ha cambiado, comparar las clases AmbienteSantuario, CieloSantuario y Orbitas para el entorno. Fusionar manualmente lo pendiente si hay conflictos. Revisar también el resto de entregas si la base es anterior a Arte 05.

## Ambiente del santuario

Los nombres Alba, Marea y Ocaso son títulos del visor. La animación usa los tiempos de APARICION, CAMBIO_FASE y CAIDA. Solo dibuja en el santuario. No se colocan bloques de agua, no se cambian luces de bloques y no se añade interfaz de combate.

- Fase I. Cielo cálido y siete motas doradas por pilar.
- Fase II. Horizonte violeta y dos corrientes celeste y lila por pilar, por encima de los avisos del suelo.
- Fase III. Estrellas tenues y quince gemas que bajan gradualmente al 31 % de intensidad RGB. Esperanza se atenúa al final. Regreso conserva el color y emite un pulso fucsia que se repite en las coronas. Se respeta la oclusión de la Luna. La fase interna 3 conserva el ambiente III mientras no exista el evento del hito 5.
- La derrota devuelve la iluminación normal. Sin Aelyra se usan los colores de reposo. El eclipse completo, el ARISE y el descenso de la gema siguen reservados al hito 5.

Vista06.java valida 3856 muestras con Java 21. Compilar desde la raíz del mod con javac -d SALIDA -sourcepath src/main/java RUTA/Vista06.java y ejecutar java -cp SALIDA moonlight.cielo.cliente.celestial.Vista06 sin argumentos. El vídeo usa el plano y la Luna del proyecto, con proyección, materiales y oclusión simplificados. Los rótulos y la fila de gemas pertenecen a la demostración.

Falta compilar con NeoForge y probar en cliente. Comprobar entrada, cambio de fase, pérdida, reconexión y derrota. Verificar que las coronas no se dibujan delante de los muros y que los avisos son legibles con y sin shaders. Algunos shaders pueden sustituir el degradado de cielo. Comparar desde la entrada y el centro del santuario.

## Efectos nuevos

La clase Filigranas produce cuadriláteros con la capa de luz de Trazos. Se reutilizan atlas y geometrías existentes. No hay nuevas texturas, paquetes de red, sonidos ni cambios de combate.

- Meteoritos. Doce brasas por roca durante el vuelo y dieciocho trazas al impactar. Se atenúa el brillo según la distancia real a la roca.
- Plumas. Cuatro destellos detrás de cada pluma durante el vuelo.
- Danza. Hilo interior y destellos ligados a las puntas. Evita unir muestras separadas y repetir muestras al pausar. También se aplica al tajo de fase II que comparte el trazado.
- Gravedad. Tres espirales durante la atracción. La distorsión se sugiere con la curva, sin filtros de pantalla.
- Reflejo. Corona de espuma de 48 segmentos con gotas. El sentido se invierte al disolverse.

La vista Aelyra-FX-05.mp4 muestra las capas aisladas a un cuarto de velocidad con brillo ilustrativo y elementos de referencia simplificados. La prueba de Java 21 en Pruebas/PruebaFX.java recorre 240 fotogramas y comprueba vértices finitos, intensidades y grupos de cuatro. Compilar desde el proyecto con javac -d SALIDA -sourcepath src/main/java RUTA/PruebaFX.java y ejecutar java -cp SALIDA moonlight.cielo.cliente.celestial.PruebaFX redirigiendo stdout a un archivo binario temporal.

Falta compilar el cliente completo y comprobar dentro del juego el contraste en suelo claro y oscuro, la oclusión tras pilares, la pausa, la reconexión y los FPS con cinco meteoritos o cuatro reflejos. Comparar sin shaders y con BSL, Complementary y MakeUp. Confirmar que se leen los avisos de suelo desde primera persona.

## Integración acumulativa

En la rama de trabajo ejecutar git apply --check RUTA/arte-06.patch desde la raíz. Si pasa, ejecutar git apply RUTA/arte-06.patch una vez. No copiar encima Referencia. El parche ya incluye los recursos generados. Probar node arte/aelyra/fases/comprobar.cjs y compilar con Java 21. Probar en cliente.

Si la base cambió o ya se aplicó una entrega anterior, fusionar únicamente lo pendiente. Para regenerar CAIDA en modelos compatibles, copiar caidas.py al lado de ataques.py y ejecutar python3 arte/aelyra/fases/caidas.py con numpy y scipy. En ataques.py quitar CAIDA solo del bucle final que presta los clips entre fases. Conservar la ocultación de la flecha. Incorporar la atenuación en ModeloAelyra.java. Para Reflejo hay que fusionar también el cambio de tamaño de la capa de la cabeza en exportar.cjs. Ejecutar node arte/aelyra/fases/exportar.cjs y después comprobar.cjs. Evitar reemplazar modelos editados en paralelo. Los archivos de Referencia son para comparación.

## Cuatro animaciones revisadas

Si Arte 03 ya está integrado y los modelos son compatibles con la base .10, incorporar gestos.py junto a ataques.py y fusionar las dos líneas que llaman a aplicar antes de guardar los modelos en ataques.py. Ejecutar python3 arte/aelyra/fases/gestos.py para retocar los cuatro clips existentes sin recalcular el agarre del arco. Ejecutar exportar.cjs y comprobar.cjs con Node. No hace falta aplicar Arte 01, 02 ni 03 por separado. Si hay cambios en tiempos o huesos, revisar antes de regenerar.

- I · Lluvia lunar. El batido anticipa cada suelta en 10, 26, 42 y 58. Se mantienen el encaje de cuerda, la solución de brazos y el recorrido relativo de la flecha.
- I · Gravedad. Atracción tras el aviso de 30 ticks, descarga en 70. Revisar el encuadre del arco y las manos de perfil.
- II · Aturdimiento. El intento de recuperar el equilibrio en el tick 29 es visual. La vulnerabilidad sigue durante los 60 ticks.
- III · Lluvia lunar. Gestos alternos y cierre con las dos manos. Impactos en 26, 42, 58 y 74. Las alas y los extremos de las plumas se mueven con un desfase corto.

La comparación es un render de estudio sin los efectos de área del cliente. Usa una sola pista de los sonidos de combate entregados, con mezcla ilustrativa y pausa entre clips. Los puntos indican los instantes de referencia de cada animación. El vídeo de Aturdimiento no añade voces ni introduce un ataque. Revisar en Minecraft, especialmente el inicio de cada gesto al interrumpir otro clip.

## Derrotas

50 ticks por fase. En la I se pliegan las rodillas y el arco baja. En la II ceden los pares de alas con retraso y se abren las dagas hacia los lados. En la III las alas se curvan hacia delante. Se atenúa la emisión del cuerpo desde el tick 18. Sin cambios de combate, activación de muertes nuevas ni secuencia narrativa de fase IV.

Verificación local sobre Aelyra.10 con audio y en una extracción limpia. Se regeneraron los recursos y se comprobaron los esqueletos, las duraciones y las claves. Los cuatro clips nuevos mantienen las tres caídas de Arte 03. En una copia de prueba, ejecutar el generador completo de ataques conservó las tres caídas pero produjo pequeñas diferencias numéricas en LLUVIA_LUNAR de fase I. Esta entrega usa los canales de agarre originales. Para instalar las caídas no se necesita recalcular ataques.

Las vistas son simulaciones de estudio. El vídeo usa aelyra_caida.ogg de la versión .10 y reencuadra cada fase. Revisar en el cliente al morir durante otro ataque, sobre el piso del santuario y con shaders. No se ha compilado el JAR ni probado en Minecraft.

## Serafín

El reposo original es la base aditiva. CARGA dura 30 ticks. DISPARO dura 8, incluidos 4 de desvanecimiento. CAIDA dura 20 y demora el encogimiento hasta el séptimo tick. REGRESO mantiene la pose desde el tick 24 hasta el 44 mientras el cliente lleva los fragmentos al pecho de Aelyra. Se preservan los tiempos, IA, daño, recursos sonoros, texturas, pivotes y conexiones de las alas. Revisar tiempos si la rama nueva modifica Serafines o Zona.

Pruebas pendientes en juego: disparos escalonados de cinco serafines, muerte durante la carga, regreso en plena descarga y reconexión. Verificar alineación del núcleo y oclusión por pilares. El MP4 ilustra el modelo en estudio. El rayo, la dispersión y la marca de destino son referencias del visor, no capturas del motor. El audio de la muestra procede del paquete de Aelyra.10.


## Reflejo Lunar

Esta entrega sustituye Arte 01. Si el Serafín ya fue integrado, aplicar el parche con --exclude='*Serafin*' --exclude='*serafin.json' tanto en la comprobación como en la aplicación. No integra el paquete sonoro que Claude ya está trabajando. Mantener el trabajo posterior de la rama.

El atlas conserva 128 × 128 y dedica 16 × 24 a cada cara principal del torso. La espada gana una empuñadura y sube de brillo durante la preparación. La capa de agua de la cabeza queda por encima del sombrero. El modelo de brazos delgados se sigue generando con exportar.cjs. Las gotas de carrera son geometría de cliente y se limitan a cuatro por copia. No se cambian ni las estadísticas ni los tiempos.

En la prueba local pasó la regeneración de los modelos y la comprobación de las mallas y sus UV. Las referencias usan dos pieles sintéticas, simulación de mezcla de capas y efectos de estudio. Validar en partida con capas de sombrero opacas, al comenzar y detener la carrera, durante la preparación de 14 ticks, con cuatro copias, con y sin shaders. Confirmar la lectura del emblema y que no se dupliquen los sonidos de la entrega anterior. Falta compilación y prueba en Minecraft.
