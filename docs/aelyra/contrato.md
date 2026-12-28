# Aelyra: contrato técnico

Escrito en el hito 0 y al día con el **hito 1**, que está en la rama `feat/aelyra-juego` y no en `main`.

## 0. Cómo va

| Hito | Estado |
| --- | --- |
| 0 · Base y contrato | Listo. Javier aprobó la solución de la vida y el tajo, y mandó la base con ARISE |
| 1 · Duelo mínimo | Programado, con arena temporal y modelo provisorio. Falta que Javier lo juegue y el modelo de ChatGPT |
| 2 en adelante | Sin empezar |

La arena de ahora es solo para probar: se arma y se borra sola. El santuario definitivo, con altar, trono, pilares y obeliscos, es del hito 2.

- **Base:** `main`, commit `c7c0468`, versión 1.0.0-beta.15, que ya incluye ARISE. Las mediciones se hicieron en la beta 14. Minecraft 1.21.1, NeoForge 21.1.233, Java 21.
- **Rama:** `feat/aelyra-juego`.
- **Medido** quiere decir comprobado en un Minecraft real. **Leído** quiere decir que sale del código y no se reprodujo.

## 1. Estado de la base

| Revisión | Resultado |
| --- | --- |
| Compilación | Bien |
| Pruebas dentro de Minecraft | 13 de 13, con una que fallaba a veces (abajo) |
| Texturas y lógica sin Minecraft | 129 texturas y 1936 comprobaciones, bien |
| Servidor dedicado | Parte dos veces seguidas con el mismo mundo y carga el Mar de la Luna |
| `MeteoritosCliente` y efectos del Eclipse | Están |
| `rey_arise.ogg` | Está desde la beta 15. Es una voz de ElevenLabs |

`MoonlightMod-ARISE-Roger.zip` se comparó con `main`: solo agregaba la voz del Moon King. Quien trabaje sobre ese zip debe pasar a `feat/aelyra-juego`,
que además tiene los arreglos posteriores.

`lasCriaturasSePortanBien` fallaba según dónde cayera la prueba en el mundo: ponía la sombra a 3 bloques, a veces en un trozo vecino
que no avanza. Era un error de la prueba, no del mod. Ya está corregido en `main`.

Falta probar: Windows, dos clientes a la vez y shaders.

## 2. Lo que hay y qué se reutiliza

| Sistema | Dónde | Para Aelyra |
| --- | --- | --- |
| Acción sincronizada, y el cliente anima según ella | `MoonKing.ACCION`, `avance()` | La idea sí. Se corrige lo que falla al reconectarse (3.3) |
| Ningún golpe se salta una fase | `setHealth` con piso, en `MoonKing` y `Eclipse` | Sí, con pisos en 75, 50, 20 y 0 % |
| La orden `/kill` pasa por encima del piso | `sinPiso` | Sí |
| Dos cuerpos que se relevan | `Eclipse.guia` | No hace falta |
| Un golpe por persona en cada ataque | `AtaqueAstro.golpeados` | Sí |
| Cuentas puras compartidas por servidor y cliente | `logica/Meteorito`, `logica/Estela` | Sí: es la base de los avisos |
| Un alma por cada persona que peleó | `MoonKing.die`, `participantes` | Sí, para las recompensas |
| Textura que brilla sola | `ModelosCastillo.cuadro` | Sí. Hoy solo se ve dentro de `cliente/`: hay que hacerlo público |
| Rituales | `Ritual`, una lista en memoria | No: se pierde al reiniciar |
| Aviso de efectos por texto | `Eclipse.EFECTOS` | No: manda un texto cada 2 ticks. Aquí basta un dato por ataque |
| Meteoritos | `Cometa.lanzarA` | No: siempre deja fragmentos. Se reutilizan solo las mallas |

### El alma del rey

- La entrega `MoonKing.die`: una por participante, al inventario o en el suelo reservada para esa persona.
- La consumen las cuatro recetas de la armadura del rey, una cada una. No tiene otro uso.
- Presentarla sin gastarla es posible sin tocar esas recetas ni la entrega.
- Quien ya gastó sus almas tiene que volver a vencer al rey, con el ritual que ya existe.
- El corazón del Eclipse hoy solo sirve para la espada. Si la corona lo gasta, hay que vencerlo dos veces para tener ambas.

## 3. Problemas encontrados

### 3.1 La vida máxima tiene un tope de 1024 (medido)

Se pidieron 1200, 1800 y 3600, y las tres quedaron en 1024. Los 1.200 del plan no caben, ni los 600 por persona.

**Propuesta:** Aelyra tiene siempre 1000 de vida interna y 0 de armadura. El daño que recibe se multiplica por
`1000 / vida deseada`. La barra y las fases quedan exactas, y la vida deseada puede ser cualquiera.

De paso, el Moon King ya toca ese tope con 5 personas y el Eclipse con 7. No se cambió nada ahí.

### 3.2 Si todos salen o mueren, el jefe no se reinicia (medido)

El Moon King y el Eclipse se retiran tras 600 ticks sin nadie, pero esa cuenta la llevan ellos mismos. Al salir la última
persona del Mar de la Luna se descargan antes de 200 ticks y la cuenta se detiene. A los 1700 ticks, al volver, ambos
seguían ahí con el 80 % de vida que tenían. Es un comportamiento de hoy, y puede que a Javier le guste: no se tocó.

**Para Aelyra:** la pelea la lleva un controlador del servidor, que corre aunque no haya nadie en la dimensión.

### 3.3 Quien llega tarde ve la animación desde cero (leído)

El cliente mide el avance desde que se enteró de la acción. Quien se reconecta a mitad de un aviso lo ve empezar recién, y
el golpe le llega antes de lo dibujado. Además, dos acciones iguales seguidas no se distinguen.

**Para Aelyra:** se manda el tick del mundo en que empezó y un número de serie.

### 3.4 Otros

| Riesgo | Qué hacer |
| --- | --- |
| Un rey aliado hecho con `MoonKing` dejaría almas, ocuparía el trono y atacaría a las personas | Entidad propia que solo reutiliza su modelo y sus texturas |
| Los caballeros de sombra se deshacen si no hay un `MoonKing` vivo a 72 bloques, y atacan a personas | Entidad propia para los aliados |
| `ModeloRey` y `ModeloCaballero` son privados y solo aceptan su propia clase | Volverlos genéricos, sin cambiar cómo se ven |
| El Mar devuelve a la isla a quien cae bajo `y = -12` | En el santuario lo recoge antes el controlador |
| `MeteoritosCliente` solo dibuja en el mundo normal | Los del jefe llevan su propio dibujo |
| Aparecen sombras en el Mar de la Luna, también en la arena del Eclipse (medido) | Sin apariciones naturales dentro del santuario |
| Las alas miden 12 bloques y el juego deja de dibujar lo que no ve por su caja | Caja de dibujo propia, aparte de la de daño |
| Una prueba cuenta 51 recetas y 13 logros exactos | Subir los números junto con cada receta o logro |
| El orden de los capítulos del libro es el progreso de cada persona | Los nuevos van al final |
| Todos los jugadores se actualizan solos al publicar | Nada de esto se publica desde la rama. Cada publicación exige reiniciar el servidor |

## 4. Arquitectura

```
src/main/java/moonlight/cielo/
  celestial/                 servidor y datos. Claude Code
    Celestial.java           registros del módulo
    Aelyra.java              la entidad: cuerpo, movimiento, daño que recibe, fases
    Encuentro.java           el controlador: estados, límites, reinicio, premios
    MemoriaCelestial.java    lo que se guarda, en un archivo aparte de Memoria (hito 2)
    EstadoCelestial.java     el dato que viaja al cliente
    ArenaTemporal.java       el disco de pruebas; se va cuando exista el santuario
    Regreso.java             dónde estaba cada persona antes de entrar
    ComandosCelestiales.java los comandos de prueba
    ataque/                  un archivo por ataque, desde el hito 3; por ahora el tajo va en Aelyra
  logica/celestial/          cuentas puras, sin Minecraft: tiempos y zonas de cada ataque
    Accion.java  Tajo.java
  cliente/celestial/         solo cliente. ChatGPT, sobre la interfaz de la sección 6
    DibujoAelyra.java        dibujo y modelo; hoy un cuerpo liso provisorio que ChatGPT reemplaza
    AvisosCelestiales.java   las zonas sobre el piso
src/prueba/java/moonlight/prueba/AelyraPrueba.java
```

Reglas:

1. El módulo no cambia a `MoonKing`, `MoonKnight`, `Eclipse`, `Cometa` ni `Memoria`.
2. Lo mínimo fuera del módulo: una línea en `Registro`, los comandos, los sonidos, el libro y hacer públicas las piezas de modelo.
3. Un ataque nuevo es un archivo en `logica/celestial`, otro en `celestial/ataque` y su dibujo. No se agranda `Aelyra.java`.
4. Aelyra y todo lo que ella crea **no se guardan en el mundo**. Si el servidor se cae, no puede quedar nada suelto.

## 5. Ciclo de la pelea

En el hito 1 existen `PELEA` y su final. `ABRIENDO`, `VICTORIA`, los premios y lo que se guarda llegan con el altar, en el hito 2.

| Estado | Qué pasa | Sale cuando |
| --- | --- | --- |
| `DORMIDO` | No hay nada | Alguien abre con la corona |
| `ABRIENDO` | Entra el grupo. No se aceptan otras aperturas | Termina la aparición |
| `PELEA` | Aelyra viva. Se anotan los participantes | Muere ella o se cumple una derrota |
| `VICTORIA` | Premios, una vez por participante | Salen todos, o 3 minutos |
| `DERROTA` | Se limpia todo | Un tick |

**Derrota:** no queda nadie vivo dentro por 200 ticks (10 s), la dificultad pasa a pacífico o la entidad desaparece sin haber muerto.
En los tres casos se quitan aliados, proyectiles, zonas y barras, y vuelve a `DORMIDO` con la vida completa.

- **Al reiniciar el servidor** en `ABRIENDO` o `PELEA`, se parte en `DORMIDO`. Una pelea no sobrevive a un reinicio. Si estaba
  en `VICTORIA`, los premios ya entregados quedan anotados y no se repiten.
- **Desconexión:** quien vuelve sigue siendo participante. Si la pelea ya no existe, aparece en la salida.
- **Dos aperturas a la vez:** el servidor procesa una; la segunda encuentra `ABRIENDO` y recibe un aviso.
- **Se guarda:** estado, centro, participantes, premios entregados y a dónde vuelve cada persona.

## 6. Contrato entre servidor y cliente

### El dato

Un solo dato sincronizado de la entidad, con todo adentro, para que nunca llegue una mitad. Minecraft se lo manda completo a quien
empieza a ver a Aelyra, así que reconectarse no necesita nada especial. Viaja **una vez por acción**, no por tick.

| Campo | Tipo | Significado |
| --- | --- | --- |
| `serie` | entero | Sube en cada acción. Distingue dos iguales seguidas |
| `fase` | 0 a 3 | Fases I a IV |
| `accion` | entero | Tabla de abajo |
| `inicio` | largo | Tick del mundo (`getGameTime`) en que empezó |
| `origen` | 3 decimales | Punto fijo del ataque, en el piso |
| `rumbo` | grados | 0 es sur (+Z) y crece hacia el oeste, como `yRot` |
| `semilla` | entero | De aquí salen las posiciones al azar, iguales en ambos lados |
| `objetivos` | hasta 8 id | A quién va dirigido, si corresponde |

Las duraciones no viajan: están en `logica/celestial/Accion`, que tienen los dos lados. La vida tampoco: ya la sincroniza Minecraft.

### Reglas

1. **El servidor decide** daño, objetivos, fases y tiempos. El cliente nunca avisa que alguien fue golpeado.
2. `t = getGameTime() + parcial - inicio`. La pose, el aviso y la zona son función de `(accion, t, origen, rumbo, semilla)` y de nada más.
3. El dibujo del aviso llama a la **misma cuenta** (`Tajo`) que usa el servidor para el daño. No se repiten números en el cliente ni en las texturas.
4. Si `t` pasa del final, el cliente vuelve a reposo aunque no haya llegado otra acción.
5. El aviso se ve completo sin partículas ni shaders. Las partículas son adorno.
6. Se golpea según el **centro de los pies** de la persona. El borde dibujado es el borde real.

### Acciones reservadas

El número no cambia nunca, y las nuevas van al final.

| N.º | Acción | Fase | Hito |
| --- | --- | --- | --- |
| 0 | `REPOSO` | todas | 1 |
| 1 | `APARICION` | I | 2 |
| 2 | `TAJO_CRECIENTE` | I | 1 |
| 3 | `CAMBIO_FASE` | todas | 1 |
| 4 | `CAIDA` | IV | 1 |
| 5 a 9 | `LLUVIA_LUNAR`, `GRAVEDAD`, `PLUMAS`, `DANZA`, `METEORITOS` | I y II | 3 |
| 10 | `SERAFINES` | II | 3 |
| 11 a 13 | `JUICIO`, `PRISION`, `ORBITAS` | III | 4 |
| 14 a 16 | `ARISE`, `SELLOS`, `SUPERNOVA` | IV | 5 |

### El modelo

- Pies en el origen, mirando al norte del modelo como los demás del mod. 4,5 bloques de alto, 12 de envergadura como máximo.
- **Caja de daño: 1,2 × 4,5.** Alas, halo y pelo no reciben golpes.
- Partes, con estos nombres exactos: `raiz`, `torso`, `cabeza`, `halo`, `cabello`, `brazo_izq`, `brazo_der`, `mano_izq`, `mano_der`,
  `faldones`, `arma`, y `ala_1_izq`, `ala_1_der` hasta `ala_3_der`. La fase I muestra solo el par 1.
- Animaciones con el sistema propio de Minecraft (`AnimationDefinition`, que Blockbench exporta). **Sin GeckoLib ni otra librería.**
- Una animación por acción, con la duración total de esa acción. Lo que se repite, solo en `REPOSO`.

## 7. Primer ataque: `TAJO_CRECIENTE`

![Vista desde arriba](tajo_creciente.svg)

| | Propuesta |
| --- | --- |
| Aviso, golpe, recuperación | 24, 8 y 28 ticks: 3 segundos en total |
| Rumbo | Hacia su objetivo, **fijo desde el tick 0** |
| Forma | Tres arcos de 32°, centrados en −48°, 0° y 48°. Quedan dos huecos de 16° |
| Alcance | De 1,5 a 16 bloques desde sus pies |
| Golpe | Un filo que avanza de adentro hacia afuera en los 8 ticks |
| Altura | Hasta 3 bloques sobre el piso. Saltar no lo esquiva |
| Daño | 12 antes de la armadura, como el tajo del Moon King. Un escudo lo para |
| Máximo | Un impacto por persona en cada ejecución |

`tajo_creciente.py` revisó 14.454 lugares dentro de los arcos. De todos se sale **caminando**, contando 0,3 s de reacción y 150 ms de
conexión. En el peor sobran 2,6 ticks. Los huecos sirven desde 2,2 bloques: pegado a ella hay que irse a un lado.

Falta ver en el juego si 2,6 ticks se siente justo. Si no, el aviso sube a 28.

## 8. Duelo mínimo (hito 1)

- **Arena temporal:** Mar de la Luna, centro (2048, 180, 2048), muy por encima de las islas. Un disco claro de radio 30, con borde y pilares.
  Se arma al empezar y se borra al terminar. Si en ese lugar hay algo construido, avisa y no toca nada.
- **Contiene:** quien se sale o se cae 8 bloques vuelve al borde, sin daño. Dentro no aparecen otras criaturas.
- **Regreso:** cada persona vuelve al lugar exacto de donde vino, aunque se haya desconectado o se haya cerrado el servidor. Lo que quede botado, como
  las cosas de quien murió, aparece donde estaba la primera persona. Tras vencerla hay 10 segundos antes de volver.
- **Aelyra** se mueve hasta 14 bloques del centro. Cuentan como peleando quienes estén a 40.
- **Solo repite:** acercarse, `TAJO_CRECIENTE`, recuperarse. Sin otros ataques, y sin premios.
- **Se reinicia** si por 10 segundos no queda nadie vivo cerca, si el mundo pasa a pacífico o si se cierra el servidor.

| Comando, solo para operadores | Qué hace |
| --- | --- |
| `/moonlight aelyra probar [jugadores]` | Arma la arena, lleva a quien lo pide o a los jugadores nombrados, y empieza |
| `/moonlight aelyra aqui` | Empieza la pelea donde uno está, sin arena. Pide un lugar abierto |
| `/moonlight aelyra ataque tajo` | Lanza el tajo ya |
| `/moonlight aelyra fase <1 a 4>` | Salta a esa fase |
| `/moonlight aelyra vida <puntos>` | Cambia la vida de esa pelea |
| `/moonlight aelyra fin` | La termina, borra la arena y devuelve a todos |

**Vida:** 1.200, más 600 por persona extra. Se cambia en `serverconfig/moonlight_cielo-server.toml`, con `aelyra_vida` y `aelyra_vida_por_persona`. Con la espada
del Eclipse son unos 50 segundos de golpes seguidos en solitario; pegando un tercio del tiempo, cerca de 2 minutos y medio. Puede quedar corto para un jefe final.

**Aspecto provisorio:** un cuerpo humano liso de 4,5 bloques, con texturas de Minecraft. Los sonidos son los del Moon King. No hay ningún recurso nuevo que reemplazar.

## 9. Identificadores

Bajo `moonlight_cielo`. Ninguno choca con los actuales. **Una vez publicados no cambian**, así que no se registra ninguno hasta que se use.

| Tipo | Identificador | Hito |
| --- | --- | --- |
| Criatura | `aelyra` | 1 |
| Objeto | `corona_dormida`, `corona_eclipse_eterno` | 2 |
| Bloque | `altar_celestial` | 2 |
| Criatura | `serafin_lunar`, `pluma_lunar` | 3 |
| Criatura | `rey_espectral`, `caballero_espectral` | 5 |
| Bloque | `sello_lunar` | 5 |
| Sonidos | `aelyra_aparece`, `aelyra_aviso`, `aelyra_tajo`, `aelyra_herida`, `aelyra_fase`, `aelyra_cae`, `rey_arise` | 1 a 5 |
| Texturas | `entity/aelyra`, `entity/aelyra_brillo`, `entity/aelyra_fx_*` | 1 |
| Dimensión, si se aprueba | `santuario_lunar` | 2 |

## 10. Cómo entrega ChatGPT

**Se parte desde la rama `feat/aelyra-juego`, no desde `main`:** ahí está el dibujo provisorio que hay que reemplazar. El trabajo va en `feat/aelyra-arte`.

Archivos nuevos en su ruta definitiva. Lo que va dentro de archivos compartidos llega aparte, en `docs/aelyra/entregas/<hito>.json`, y lo fusiona Claude Code:

```json
{
  "base": "commit de feat/aelyra-juego desde el que se partió",
  "texturas": { "entity/aelyra": { "tamano": [256, 256], "tipo": "definitiva" } },
  "sonidos": { "aelyra_tajo": { "es": "Aelyra lanza un tajo", "en": "Aelyra slashes" } },
  "textos": { "entity.moonlight_cielo.aelyra": { "es": "Aelyra", "en": "Aelyra" } }
}
```

- No editar los `.json` de idiomas, `sounds.json` ni los modelos generados: los escribe `herramientas/recursos.py` y se perdería.
- Texturas en PNG. Las que no sean `definitiva` usan solo la paleta de `arte/lista.json`, o declaran sus colores en `mas`.
- Sonidos en OGG Vorbis, **mono**, 44,1 kHz. En estéreo Minecraft no los ubica en el espacio.
- Decir de dónde salió cada sonido y cada voz. El repositorio y las descargas son públicos.
- Java de cliente solo en `cliente/celestial/`.

**Para el hito 1 hace falta:** `entity/aelyra`, su brillo, el `.bbmodel`, cuatro animaciones (reposo, tajo, cambio de fase y caída) y la textura del filo. El aviso del piso
debe leerse sobre un suelo claro.

## 11. Pruebas

| Nivel | Qué se comprueba |
| --- | --- |
| Sin Minecraft (`PruebaLogica`) | Los bordes de cada zona, que haya escape desde todos los lugares y que servidor y cliente den lo mismo con la misma semilla |
| Dentro de Minecraft, en su propia tanda | El hueco no daña, el arco daña una vez, ningún golpe salta de fase, la vida pedida es la real, `/kill` termina |
| Reinicio | Muerte de todos, salida de todos, entidad borrada: vuelve a `DORMIDO` sin barras, aliados ni proyectiles |
| Memoria | Guardar y leer cada estado. Los premios no se repiten |
| Lo de siempre | Las 13 pruebas actuales siguen pasando |
| Capturas automáticas | El aviso a los ticks 6, 13, 23 y 28, desde arriba y de frente. Con `[solo aelyra]` en el mensaje del commit, la rama `vistas` hace solo esto |
| Javier | Se entiende sin explicación, se siente justo y se puede repetir |
| Dos personas | Desconectarse a mitad de un aviso, morir a la vez, activar dos coronas |

Las pruebas esperan **estados**, no cantidades de ticks: en el servidor de pruebas los ticks corren mucho más rápido que la carga del terreno.

## 12. Decisiones

| N.º | Decisión | Estado |
| --- | --- | --- |
| 1 | Base | `main` con ARISE integrado |
| 2 | Vida sobre 1024: 1000 internos y daño a escala | **Aprobada** |
| 3 | El tajo de la sección 7 | **Aprobado** |
| 4 | Arena temporal | **Hecha**, como pedía el plan |
| 5 | Lugar definitivo | Pendiente, hito 2. Recomiendo una dimensión propia, `santuario_lunar`: no choca con castillos, su cielo no afecta a otros y se limpia fácil |
| 6 | Volver a entrar tras morir | Pendiente, hito 2. Recomiendo que no, hasta que la pelea termine |
| 7 | Objetos de quien muere en el santuario | Pendiente, hito 2. Recomiendo que aparezcan junto al altar de afuera |
| 8 | La corona gasta el corazón del Eclipse | Pendiente, hito 2. Recomiendo que sí, como dice el plan |
| 9 | Casco del rey en vez del alma | Para después, como dice el plan |
| 10 | Licencia de la voz de «ARISE» | Pendiente. Revisar que el plan de ElevenLabs con que se hizo permita publicarla, y si pide nombrarlos |
| 11 | Jefes actuales que no se reinician (3.2) | Pendiente, aparte de Aelyra |

## 13. Siguiente paso

1. Javier juega el duelo: si se entiende el aviso, si se siente justo y si se puede repetir.
2. ChatGPT entrega el modelo, su textura y las cuatro animaciones de la sección 10.
3. Con eso y las decisiones 5 a 8 se empieza el hito 2.
