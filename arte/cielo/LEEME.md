# Aelyra · Cielo del Santuario Lunar
Entrega visual parcial del hito 2 sobre feat/aelyra-santuario, revisión 66123762396fce11ee09e80895d44303d2fcf579. El ZIP contiene solo los archivos de esta entrega. No se instala en mods.

## Para Claude Code
Integra en una rama de trabajo sobre el santuario. Compara CieloSantuario.java si cambió desde la base. Copia los archivos respetando sus rutas y combina la entrada de texturas de docs/aelyra/entregas/2.json con arte/lista.json. Si ya hay una entrega 2, conserva las demás entradas. El registro de CieloSantuario ya existe. No requiere cambios de servidor, datos de dimensión, registro de modelos ni bibliotecas adicionales.

El nuevo disco RGBA de 512 × 512 es exclusivo de la dimensión. Los dos anillos usan 144 segmentos cada uno, ocho gemas por anillo, velocidades opuestas y una inclinación aparente que oscila ±6 grados. El dibujo ordena arcos traseros, Luna y arcos delanteros. Las gemas siguen el tiempo del mundo (80 y 53⅓ s por vuelta). El patrón completo dura 480 s. Se conserva la altura de las nubes en Y=92 y la posición norte de la Luna a 27 grados. El gradiente llega al rosa en el horizonte. Las estrellas se generan con la misma semilla que la base. Se conserva el restablecimiento del estado gráfico del mod.

El MP4 es una simulación Java2D. Usa el PNG real y la geometría temporal de Orbitas.java. El fondo y las estrellas del vídeo son ilustrativos. No incluye el escenario, las nubes, el FOV ni los shaders del cliente. El eclipse de Vaelkor queda para la fase correspondiente.

## Verificación
El generador y las pruebas usan JDK 21. Desde la raíz del proyecto:

    javac -d build/cielo src/main/java/moonlight/cielo/cliente/celestial/Orbitas.java arte/cielo/*.java
    java -cp build/cielo PruebaOrbitas
    java -cp build/cielo Vista
    python3 arte/verificar.py
    ./gradlew compileJava
    ./gradlew runClient

Para reconstruir la textura de forma determinista:

    java arte/cielo/Luna.java src/main/resources/assets/moonlight_cielo/textures/environment/luna_santuario.png

Para reconstruir el vídeo en Bash con FFmpeg:

    java -cp build/cielo Vista video | ffmpeg -f rawvideo -pix_fmt bgr24 -s 1280x720 -r 20 -i - -c:v libx264 -pix_fmt yuv420p -crf 16 Cielo-Santuario.mp4

Se verificaron 9600 muestras de órbitas, la sintaxis de los 99 archivos Java de src y las 130 texturas con fusión temporal del manifiesto. Gradle no alcanzó compileJava por falta de red al descargar 9.2.1. No hay JAR nuevo. En cliente validar el encuadre desde la llegada y el altar, la ocultación de gemas tras el disco, la lectura del tajo, la vuelta al Mar de la Luna, FPS y compatibilidad con shaders. El cielo depende de que el shader permita el renderizado de la dimensión.

## Versión de las dieciséis gemas
Esta entrega reemplaza el ZIP anterior del cielo. El color depende del índice estable de cada gema. El recorrido completo con colores únicos se repite cada ocho minutos a 20 ticks por segundo. La leyenda del vídeo es explicativa y no se superpone al juego.

El integrador puede aplicar la entrada del libro desde la raíz con estos comandos.

    git apply --check arte/cielo/Libro.patch
    git apply arte/cielo/Libro.patch
    python3 herramientas/recursos.py

El parche añade GEMAS_LUNARES a Lugares, disponible sin gastar hojas, y añade la traducción a herramientas/libro_textos.py. La sección textos de 2.json documenta las mismas cadenas. Aplicar una sola vez y evitar editar archivos de idioma generados. En una copia de la base se comprobó la aplicación del parche y la coincidencia de los cinco idiomas generados con el manifiesto. El relato es una propuesta de historia sin efectos de combate.
