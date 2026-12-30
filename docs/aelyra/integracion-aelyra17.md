# Aelyra.17: cierre, interfaz y visitas

Versión privada **1.0.0-beta.15-aelyra.17**, rama `feat/aelyra-17`, que sale de aelyra.16 (`19d1296`). **No se publicó nada y `main` no se tocó.**

## 1. Qué cambió

| Prioridad | Resultado |
| --- | --- |
| 1 · Cierre debilitado | Hecho. Dos tajos a media fuerza, 40 ticks o más entre uno y otro, y con 5 % de vida baja los brazos |
| 2 · Interfaz de combate | Hecha, con el arte de ChatGPT. Serafines contados de verdad, y dorado solo cuando nada la hiere |
| 3 · Supernova | Revisada: un juicio por persona y por onda. Se conservan los 30 de daño |
| 4 · Recursos del ZIP | Las 92 rutas de `Seleccion` entraron, unidas por clave. Ningún conflicto |
| 5 · Corona y armadura | La corona va a la altura medida por ChatGPT. La armadura se dibuja con volumen y con sus ajustes al moverse |
| 6 · Epílogo | Hechas las visitas: faroles, cuentas, estanque, siluetas y guijarro. Falta el capítulo del libro |
| Recetas | Solo la propuesta: `recetas.md`, ya definitivas |

Las reglas exactas están en `contrato.md`, sección 21. Las habilidades experimentales (Corona, Unión, Arte 15.1 y 15.2) **no están en el JAR**.

## 2. Problemas que aparecieron

| Problema | Arreglo |
| --- | --- |
| Al agacharse, el ajuste encogía también el frente y los hombros de la pechera, y se veía la piel | Se encoge solo la espalda, donde baja el casco |
| Al caer en medio de un tajo, Aelyra quedaba mirando de lado y no calzaba con Vaelkor | Se endereza mientras cae |
| La primera foto de la armadura salió en la pantalla de carga | Se repitió con el santuario en calma |

## 3. Pruebas

### Automáticas

| Prueba | Resultado |
| --- | --- |
| Barra de combate | 2.335 casos, bien |
| Juicio de la supernova, al azar | 40.000 casos, bien |
| Texturas | 356, bien |
| Servidor dedicado | **Nueve vueltas completas.** La 8 y la 9 son nuevas |

### En un servidor de verdad, con personas simuladas

- **Cierre:** completo, esquivado, rendirse al 5 % a mitad del aviso, caer en la pausa y en pleno tajo, morir en el cierre, desconectarse y volver. Grupos de 3, 4 y 8: cada persona recibe 6, una vez.
- **Supernova:** adentro y después afuera, afuera y después adentro, en el borde, con inmunidad por otro golpe y con reconexión. Siempre un solo juicio.
- **Serafines:** la cuenta calza al llegar, al caer uno y al cambiar de fase.
- **Visitas:** nada para quien no ha vencido, nada de lejos, el estanque solo con los tres grabados, reconexión, fin al invocar, y todo recordado en la visita siguiente. No entregan nada ni cambian bloques.
- **De la aelyra.16, repetidas:** inventario lleno, premios sin repetir, dos peleas seguidas, abandono, corte del servidor, y 1, 2, 3, 4 y 8 personas.

### Con juegos reales conectados y manejados por un programa

Con 0 y 300 ms, y dos personas con 100 ms: todo igual que en la aelyra.16. Entrar a la barrera justo antes de la luz salva; tarde, no. **El cierre y las visitas no se probaron con conexión lenta.**

### Mirado en capturas

Barra en la fase II, los sellos, la supernova y el cierre; armadura de frente, de espalda y agachada; corona; farol, cuentas, orilla y guijarro. Todo sin shaders.

## 4. Sin comprobar

- Personas de verdad jugando, y si el cierre se siente bien.
- Windows, tarjeta de video y FPS. No se repitió la medición de tiempos.
- La armadura caminando, planeando y atacando, o con brazos delgados: solo se miró quieta y agachada.
- Shaders con la barra nueva y con las visitas.
- Cómo suenan los ocho efectos nuevos. Se activaron con los volúmenes de ChatGPT, sin escucharlos.
- Derechos de voces y sonidos. **Sin eso no se publica.**
