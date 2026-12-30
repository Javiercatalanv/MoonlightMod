# Aelyra.19: consolidación y estabilidad

Versión privada **1.0.0-beta.15-aelyra.19**, rama `feat/aelyra-19`, que sale de aelyra.18 (`5170fc1`). **No se publicó nada y `main` no se tocó.**

## 1. Resultado por punto

| Punto | Resultado |
| --- | --- |
| Equipamiento | Hecho. Arco +15 %, ranura para la corona. Las tres habilidades, descartadas |
| Contenido narrativo | Hecho: gemas, novena noche, seis logros y trofeo, con los recursos que ya había |
| Progresión | Revisada. Un error grave y tres menores corregidos. Ocho puntos esperan tu decisión |
| Rendimiento | Medido. El servidor va muy liviano y los cuadros quedaron iguales a la aelyra.18 |
| Casos extremos | Probados. Tabla en la sección 3 |
| Grimorio | Documentado. No se rediseñó nada |
| Eternal Eclipse | Sin programar, como pediste |

## 2. Errores corregidos

| Problema | Arreglo | Prueba |
| --- | --- | --- |
| **El portal de vuelta del Mar se podía romper y no había otra salida** | Protegido, y se arregla solo si ya estaba roto | Vuelta 10 |
| Cerrar el servidor durante la ofrenda del Eclipse perdía cristales | Vuelven a su lugar | Vuelta 10 |
| Cerrar el servidor durante la guardia del rey dejaba caballeros sueltos | Se van, y las ofrendas quedan | Revisado en el código |
| El libro no decía cómo llegar al santuario | Un párrafo en «Despertar al rey otra vez» | Compilación |
| Ninguna receta se anunciaba en Minecraft | 46 avisos | Compilación |
| En la fase IV y las visitas, los personajes se dibujaban aunque quedaran fuera de la pantalla | Ya no | Capturas |

## 3. Casos extremos

Con personas simuladas en un servidor dedicado, y dos juegos reales manejados por un programa donde se indica.

| Caso | Qué pasa | Probado |
| --- | --- | --- |
| Muerte en el santuario | Sus cosas quedan en el altar de afuera | Sí |
| Con `keepInventory` | Se quedan con la persona, y no aparecen también en el altar | Sí |
| Mueren todos en el mismo tick | Se pierde, nadie gana y no queda nada adentro | Sí |
| **Aelyra y todos caen en el mismo tick** | **Vale la victoria, una vez,** en los dos órdenes | Sí |
| Desconexión y vuelta | Conserva su lugar un rato, y ve la pelea donde va | Sí, y con dos juegos reales |
| Abandono | Pierde el lugar cuando se acaba el margen | Sí |
| Cierre normal a media pelea | Se devuelve a la gente con sus cosas | Sí |
| Corte de golpe, sin guardar | No se pierde ni se repite nada | Sí, en las fases I y IV |
| Inventario lleno | Los premios esperan, también tras un reinicio | Sí |
| Premios repetidos | Ocho personas haciendo cualquier cosa: 66 victorias, 66 almas, 132 de oro divino, 8 coronas | Sí |
| Alas, halo y corona tras reiniciar | Siguen puestos | Sí |
| Dieciséis peleas seguidas | No queda ninguna criatura y la memoria no crece | Sí |
| Entrar y salir de la dimensión | Sin restos | Sí |

## 4. Otras pruebas

- **40 pruebas** dentro de Minecraft y **diez vueltas** en un servidor dedicado, con 1, 2, 3, 4 y 8 personas.
- **Con retraso:** una persona a 0 y 300 ms, y dos a 100 ms. Todo bien.
- **La progresión** se comprueba sola en cada compilación.
- **Mirado en capturas:** la corona con cuatro cascos distintos, alas y halo; el trofeo; las ranuras; los dos capítulos nuevos, y el rey con Aelyra.

## 5. Sin comprobar

- Personas de verdad, Windows y tarjeta de video.
- El juego completo, de punta a punta, en supervivencia.
- Cómo suenan las gemas en el libro. Suenan, pero nadie las escuchó.
- La corona nueva con shaders. Se miró sin ellos.
- La corona al nadar y al planear, desde que tiene su ranura.
