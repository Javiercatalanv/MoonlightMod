# MoonLight · Palacio lunar

Versión de prueba 1.0.0-beta.8-palacio.1 sobre fb2fc4cc0737da0ee5b7846a0c650e1bb05123fc. Minecraft 1.21.1 con NeoForge 21.1.233.

## Cómo probar

1. Extrae el ZIP del proyecto. Si ya tienes el repositorio en ese commit, puedes aplicar en su lugar el parche binario con `git apply --check Moonlight-Palacio.patch` y después `git apply Moonlight-Palacio.patch`. Usa solo una de las dos vías.
2. Con JDK 21 e Internet, en Windows abre COMPILAR-WINDOWS.bat. En Linux o macOS ejecuta `bash gradlew build runPrueba`. También puedes usar el flujo Armar del repositorio en GitHub. El JAR se genera en `build/libs`.
3. Prueba primero con una copia del mundo. Sustituye el JAR anterior en cliente y servidor. No pongas el ZIP de código en mods. Antes de volver a beta 8, recupera la copia previa del mundo para evitar perder los bloques nuevos.
4. Busca un castillo en terreno nuevo. El comando de administrador `/moonlight castillo` localiza el más próximo, que podría haberse generado ya. Las estructuras exploradas conservan su plano anterior.

## Qué cambió

- Ocho bloques con objetos y botín, dos escaleras y tres variantes visuales de ladrillo nocturno con pesos 75/20/5. Selenita en las cornisas, piedra desgastada en los zócalos, mosaicos, metal, cristales y candelabros con partículas. Los nuevos materiales se encuentran en los castillos o en creativo.
- Dos centinelas de piedra, adornos heráldicos, biblioteca occidental y panteón oriental con un capitán. El panteón ocupa el brazo oriental, sin planta subterránea independiente. El atril conserva sus coordenadas y ya no hay generadores en su radio de 16 bloques. Los guardias siguen pudiendo perseguir al lector.
- Parejas con rutas paralelas, guardianes fijos que regresan al puesto, saludo al rey, espada alzada y partículas de derrota. El capitán tiene 64 puntos de vida, 14 de armadura y el aspecto de la guardia.
- El rey se incorpora delante del trono, prepara sus ataques gradualmente, cambia el ritmo del halo y se arrodilla al morir. El trono vencido pasa de luz 8 a 15 y emite partículas. Los efectos de luz funcionan sin shaders. Se conservan las skins y texturas de brillo.
- Dos líneas delimitan el ancho del tajo. Las flechas marcan el rumbo de la carga, el anillo del rayo usa su radio de daño y la emboscada muestra un arco al emerger. Esta última comprueba la línea de visión durante el golpe. El arco anticipa la zona frente al rey, que se desplaza al atacar.
- Cada jugador que reduce la vida o absorción del rey recibe un alma. El registro de participantes se guarda con el jefe. El apoyo sin daño no cuenta. Si el jugador está muerto, desconectado o sin espacio, el alma queda reservada a su UUID en el lugar de la victoria. Si no intervienen jugadores cae una sola alma libre.
- Ocho efectos originales con subtítulos, entre ellos campanas con viento, ecos, susurros y avisos de combate. Las señales ambientales de la estructura se omiten mientras hay un rey cerca. No se silencian otros mods.

## Verificación

En esta entrega se comprobaron la sintaxis Java, los recursos, las 880 pruebas de lógica independiente y los recorridos de los tres planos. Las vistas en arte/muestras son representaciones del plano con colores aproximados. Quedan por ejecutar la compilación completa de NeoForge y las pruebas en el juego.

- Probar con dos atacantes y un observador, repetir con inventario lleno y comprobar el reencuentro tras desconexión.
- Revisar los avisos en primera persona con partículas reducidas, con y sin shaders. Probar que la columna interrumpe la emboscada.
- Vencer al rey y volver a invocarlo mediante los cuatro pedestales. Comprobar luz del trono, guardias y botín.
- Para regenerar los recursos se usan `python herramientas/recursos.py`, `java herramientas/ArtePalacio.java` y `python arte/sonidos.py`. Para el audio se necesitan NumPy y FFmpeg. `python arte/verificar.py` requiere Pillow.
