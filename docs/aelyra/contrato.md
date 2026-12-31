# Aelyra: contrato técnico

Al día con **aelyra.25**, que está en la rama `feat/aelyra-25` y no en `main`. Sale de la aelyra.24. Eternal Eclipse está en la sección 25, el último juramento en la 26, los dominios de los soberanos en la 27, sus tronos en la 28 y lo de la aelyra.25 en la 29.

## 0. Cómo va

| Hito | Estado |
| --- | --- |
| 0 · Base y contrato | Listo. Javier aprobó la solución de la vida y el tajo, y mandó la base con ARISE |
| 1 · Duelo mínimo | Listo, con el modelo definitivo de la fase I |
| 2 · Santuario Celestial | Programado y con su arte definitivo: cielo, arquitectura, materiales, coronas, altar, ritual y sonidos. Secciones 14 a 18. Falta que Javier lo juegue |
| 3 · Fases I y II | **Programadas,** con sus modelos, animaciones, sonidos y voces. Falta que Javier las juegue. Ataques en `hito3.md`, arte en `integracion-v4.3.md`, audio en `integracion-audio.md`, arte 06 en `integracion-arte06.md` |
| 4 · Fase III | **Los tres ataques, con su arte definitivo:** animaciones, cerrojo, cuerpos celestes, efectos, entrada y sonidos. Reglas en `hito4.md`, resultado en `integracion-hito4.md`. Falta que Javier los juegue y resolver los derechos de audio |
| 5 · Fase IV y desenlace | **Programado,** con su arte: eclipse, regreso de Vaelkor, sellos, barrera, supernova, desenlace, premios y reliquias. Reglas en la sección 20, resultado en `integracion-hito5.md`. En la aelyra.17: cierre debilitado, un juicio por supernova, interfaz de combate y visitas al santuario. Sección 21 y `integracion-aelyra17.md`. Falta que Javier lo juegue y resolver los derechos de audio |

La arena del Mar de la Luna sigue, solo para probar con `/moonlight aelyra probar`. La pelea de verdad ocurre en el santuario.

- **Base:** `main`, commit `c7c0468`, versión 1.0.0-beta.15, que ya incluye ARISE. Las mediciones se hicieron en la beta 14. Minecraft 1.21.1, NeoForge 21.1.233, Java 21.
- **Ramas,** cada una sale de la anterior: `feat/aelyra-juego` (hito 1), `feat/aelyra-santuario` (hito 2), `feat/aelyra-margen` (reconexión y shaders), `feat/aelyra-fase1` (modelo y fase I) y `feat/aelyra-fase2` (los tres cuerpos y la fase II).
- **Medido** quiere decir comprobado en un Minecraft real. **Leído** quiere decir que sale del código y no se reprodujo.

## 1. Estado de la base

| Revisión | Resultado |
| --- | --- |
| Compilación | Bien |
| Pruebas dentro de Minecraft | 13 de 13, con una que fallaba a veces (abajo). Con las de Aelyra son 18 |
| Texturas y lógica sin Minecraft | 189 texturas y 1986 comprobaciones, bien |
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
| El Mar devuelve a la isla a quien cae bajo `y = -12` | El santuario es otra dimensión: lo recoge `Santuario.contener` |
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
    MemoriaCelestial.java    lo que se guarda, en un archivo aparte de Memoria
    Acceso.java              las reglas del santuario: abrir, entrar, invocar, morir, volver, cerrar
    Ruinas.java              las ruinas del Mar de la Luna donde está el altar
    Santuario.java           el lugar: su dimensión, los puntos importantes, los obeliscos y la obra
    Recinto.java             lo que la pelea necesita saber del lugar donde ocurre
    Proteccion.java          nadie rompe ni pone nada ahí
    AltarCelestialBloque.java  Corona.java
    ComandosSantuario.java   los comandos para administrar
    PaletaSantuario.java     con qué bloque se hace cada material. ChatGPT
    MaterialesSantuario.java los 12 bloques del santuario. ChatGPT
    UnionesSantuario.java    cómo se unen columnas, glifos y trazos del piso. ChatGPT
    VelaAltar.java           para que el altar se pueda animar; no guarda nada. ChatGPT
    Escena.java              partículas, sonidos y letreros de cada momento. ChatGPT
    EstadoCelestial.java     el dato que viaja al cliente
    ArenaTemporal.java       el disco de pruebas
    Regreso.java             dónde estaba cada persona antes de entrar
    ComandosCelestiales.java los comandos de prueba
    ZonasCelestiales.java    las zonas del piso, el otro dato que viaja al cliente
    Compania.java            los serafines y los reflejos de una pelea: cuándo vienen, cuántos y cuándo se van
    SerafinLunar.java  ReflejoLunar.java  las dos criaturas
    Voces.java               qué suena en cada momento de los ataques, y cuáles avisan de un daño. Una línea por sonido
    Frase.java               lo que dice Aelyra, cuánto dura y cuáles están reservadas
    Dialogo.java             el turno: nunca dos frases a la vez, y una vez por momento
  logica/celestial/          cuentas puras, sin Minecraft: tiempos y zonas de cada ataque
    Accion.java  Tajo.java   qué hace y cuánto dura; el tajo
    Zona.java                un lugar del piso que avisa y después pega: círculo o pasillo
    Lluvia.java  Gravedad.java  Plumas.java  Danza.java  Meteoritos.java  dónde y cuándo nace cada zona, y sus números
    Serafines.java  Reflejo.java  cuántos, cuánta vida y todos sus tiempos
    Eleccion.java            qué ataque sigue
    PlanoSantuario.java      el plano: qué material va en cada lugar
    PlanoRuinas.java         el plano de las ruinas del altar
  cliente/celestial/         solo cliente. ChatGPT, sobre la interfaz de la sección 6
    DibujoAelyra.java        dibujo de Aelyra. `ModeloAelyra` elige cuerpo y clip; `DestellosAelyra` es de ChatGPT
    Esqueleto.java           lee un modelo exportado y lo mueve. Lo usan Aelyra, el serafín, el reflejo y la flecha
    EfectosAelyra.java  Trazos.java  lo que vuela, cae y corta, y las piezas con que se arma
    DibujoSerafin.java  DibujoReflejo.java
    AvisosCelestiales.java   el aviso del tajo
    ZonasPiso.java           el aviso de las demás zonas
    Tiron.java               lo que arrastra la gravedad, en el juego de cada persona
    CieloSantuario.java      el cielo de la dimensión, de ChatGPT
    AmbienteSantuario.java   cómo cambia con cada fase: cielo, estrellas, gemas y pilares. ChatGPT
    Filigranas.java          brasas, destellos, espirales y espuma de los ataques. ChatGPT
    Ritual.java  DibujoRitual.java  la luna, la gema y el haz del altar abierto, de ChatGPT
    Orbitas.java             los dos anillos y las dieciséis gemas, de ChatGPT
src/prueba/java/moonlight/prueba/AelyraPrueba.java  SantuarioPrueba.java
herramientas/probar_santuario.sh
```

Reglas:

1. El módulo no cambia a `MoonKing`, `MoonKnight`, `Eclipse`, `Cometa` ni `Memoria`.
2. Lo mínimo fuera del módulo: una línea en `Registro`, los comandos, los sonidos, el libro y hacer públicas las piezas de modelo.
3. Un ataque nuevo es un archivo en `logica/celestial` que hace zonas. `Aelyra.java` solo decide cuándo nacen y a quién le pegan.
4. Aelyra y todo lo que ella crea **no se guardan en el mundo**. Si el servidor se cae, no puede quedar nada suelto.

## 5. Ciclo de la pelea

Esto es lo que hace hoy el santuario. Lo lleva `Acceso`; la pelea misma la lleva `Encuentro`.

| Estado | Qué pasa | Sale cuando |
| --- | --- | --- |
| `DORMIDO` | No hay nada | Alguien usa la Corona del Eclipse Eterno en un altar del Mar de la Luna |
| `ABRIENDO` | Se arma o repara la estructura. Nadie entra todavía | Termina la obra: la primera vez del mundo unos segundos, después casi nada |
| `ABIERTO` | Cualquiera entra tocando ese altar, sin corona. Se puede salir | Alguien usa la corona en el altar de adentro; o pasa 1 minuto sin nadie, o 10 en total |
| `PELEA` | Pelean quienes estaban adentro. Nadie más entra, y no hay salida | Muere ella, o se pierde |
| `VICTORIA` | Se le anota a cada participante. Se puede salir | Salen todos, o 3 minutos |

Una derrota limpia todo y vuelve directo a `DORMIDO`: no hay un estado aparte.

| Situación | Qué pasa |
| --- | --- |
| **Muerte** | Reaparece en su cama. No vuelve a esta pelea, pero si los demás ganan la victoria también es suya |
| **Sus cosas** | Aparecen flotando sobre el altar de afuera, con su experiencia. Solo las toma su dueño y no desaparecen nunca. También un tridente que quedó clavado |
| **Desconexión** | Cada persona tiene **60 segundos en total por pelea**, sumando todas sus desconexiones. Mientras está adentro no corren. Al volver se le dice cuánto le queda. Cuando se acaban abandonó: no vuelve a entrar ni se le cuenta la victoria |
| **Cuándo vuelven a ser 60** | Solo al empezar un encuentro nuevo |
| **La vida de Aelyra** | Se calcula con quienes empiezan y no baja si alguien abandona |
| **Vencen mientras alguien está desconectado** | Si vuelve con el margen que le quedaba, la victoria también es suya, aunque el santuario ya se haya cerrado |
| **Irse sin desconectarse** | Por ejemplo con un comando: gasta el mismo margen. Para volver se toca el altar de afuera |
| **Derrota** | 10 segundos sin nadie en pie. Mientras a alguien vivo le quede margen para volver, se le espera. También si el mundo pasa a pacífico |
| **Se cierra el servidor** | Parte en `DORMIDO`. La gente vuelve a su lugar y lo que quedó en el piso aparece en el altar. Lo mismo si se corta de golpe |
| **Otra corona** | Hay un solo santuario: recibe un aviso y no pasa nada |
| **Caerse o salirse** | Vuelve a la plataforma, sin daño |
| **Creativo y espectador** | Quien llega con `/moonlight santuario ver` puede mirar siempre. No cuenta como participante |

**Se guarda** en `data/moonlight_cielo_celestial.dat`: estado, altar, quién abrió, participantes, caídos, victorias de cada persona y lo que falta devolver.
Se escribe al disco apenas alguien muere o cambia el estado, sin esperar el guardado de cada 5 minutos.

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

**Las zonas** van en un segundo dato, `ZONAS`: hasta 24, cada una con número, ataque, forma, lugar, rumbo, medidas, tick en que nace, ticks de aviso y ticks en que pega. Se usa cuando el lugar depende de dónde está la gente en ese momento. Viaja cuando nace o se borra alguna. El tajo no lo usa.

Las duraciones no viajan: están en `logica/celestial/Accion`, que tienen los dos lados. La vida tampoco: ya la sincroniza Minecraft.

### Reglas

1. **El servidor decide** daño, objetivos, fases y tiempos. El cliente nunca avisa que alguien fue golpeado.
2. `t = getGameTime() + parcial - inicio`. La pose, el aviso y la zona son función de `(accion, t, origen, rumbo, semilla)` y de nada más.
3. El dibujo del aviso llama a la **misma cuenta** (`Tajo`) que usa el servidor para el daño. No se repiten números en el cliente ni en las texturas.
4. Si `t` pasa del final, el cliente vuelve a reposo aunque no haya llegado otra acción.
5. El aviso se ve completo sin partículas ni shaders. Las partículas son adorno.
6. Lo que arrastra a una persona lo calcula su propio juego (`Tiron`), sin tocar su velocidad. El daño sigue siendo del servidor.
7. Se golpea según el **centro de los pies** de la persona. El borde dibujado es el borde real.
8. En la fase III el servidor juzga a cada persona con el tick que ella estaba viendo: el de aquí menos su ida y vuelta, hasta 10 ticks (`Atraso`).
9. Las barras de la Prisión las pone el juego de cada persona (`Encierro`). Quién quedó adentro, quién salió y a quién le pega lo decide el servidor.
10. En la fase IV viaja un segundo dato, `UltimaEscena`, en la entidad `rey_espectral`: acto, tick en que empezó, tick del eclipse, sellos rotos y cuándo, plazo, barrera y portador. Cambia nueve veces en toda la fase, más una por sello. Todo lo dibujado sale de ahí y del reloj del mundo.

### Acciones reservadas

El número no cambia nunca, y las nuevas van al final.

| N.º | Acción | Fase | Hito |
| --- | --- | --- | --- |
| 0 | `REPOSO` | todas | 1 |
| 1 | `APARICION` | I | 2 |
| 2 | `TAJO_CRECIENTE` | I | 1 |
| 3 | `CAMBIO_FASE` | todas | 1 |
| 4 | `CAIDA` | IV | 1 |
| 5 | `LLUVIA_LUNAR` | I y II | 3, hecho |
| 6 | `GRAVEDAD` | I | 3, hecho |
| 7 a 9 | `PLUMAS`, `DANZA`, `METEORITOS` | II | 3, hecho |
| 10 | `SERAFINES` | II | 3, hecho |
| 11 | `JUICIO`: 110, 30 y 50 ticks | III | 4, hecho |
| 12 | `PRISION`: 30, 106 y 24 ticks | III | 4, hecho |
| 13 | `ORBITAS`: 60, 170 y 40 ticks | III | 4, hecho |
| 14 | `ARISE`: el eclipse y el regreso de Vaelkor, 720 ticks | IV | 5, hecho |
| 15 | `SELLOS`: hasta que venza el plazo | IV | 5, hecho |
| 16 | `SUPERNOVA`: 78, 32 y 10 ticks | IV | 5, hecho |
| 17 | `REFLEJO_LUNAR` | II | 3, hecho |
| 18 | `ATURDIDA`, los 3 segundos vulnerable | II | 3, hecho |
| 19 | `RECONOCIMIENTO`: 72 ticks, ya se la puede herir | IV | 5, hecho |
| 20 | `AGOTADA`: sostiene esa pose hasta que alguien termina el duelo | IV | 5, hecho |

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
| `/moonlight aelyra ataque <cual>` | Lanza ese ataque ya: `tajo`, `lluvia`, `gravedad`, `plumas`, `danza`, `meteoritos`, `serafines`, `reflejo`, `juicio`, `prision` u `orbitas` |
| `/moonlight aelyra fase <1 a 4>` | Salta a esa fase |
| `/moonlight aelyra vida <puntos>` | Cambia la vida de esa pelea |
| `/moonlight aelyra fin` | La termina, borra la arena y devuelve a todos |

**Vida:** 2.000, más 1.000 por persona extra. Se cambia en `serverconfig/moonlight_cielo-server.toml`, con `aelyra_vida_base` y `aelyra_vida_extra`. Los nombres son nuevos a propósito: un mundo de pruebas anterior no se queda con los 1.200. Con la espada
del Eclipse son unos 50 segundos de golpes seguidos en solitario; pegando un tercio del tiempo, cerca de 2 minutos y medio. Puede quedar corto para un jefe final.

**Aspecto:** el modelo de la fase I de ChatGPT, con el arco del plenilunio. Desde la fase II cambia de cuerpo: cuatro alas y las dagas Flujo y Reflujo, y seis alas en la III. Todo en `integracion-v4.3.md`.

## 9. Identificadores

Bajo `moonlight_cielo`. Ninguno choca con los actuales. **Una vez publicados no cambian**, así que no se registra ninguno hasta que se use.

| Tipo | Identificador | Hito |
| --- | --- | --- |
| Criatura | `aelyra` | 1 |
| Objeto | `corona_dormida`, `corona_eclipse_eterno` | 2 |
| Bloque | `altar_celestial` | 2 |
| Criatura | `serafin_lunar`, `reflejo_lunar`. `pluma_lunar` no hizo falta | 3, hechos |
| Criatura | `cerrojo_lunar`, una por jaula. Lleva los datos de la jaula en `JaulaCelestial` | 4, hecho |
| Daño | `resplandor`: el Juicio y el estallido de la jaula. Ignora los escudos | 4, hecho |
| Sonidos | Los 15 de la fase III: `aelyra_juicio_*`, `aelyra_prision_*` y `aelyra_orbitas_*` | 4, hechos |
| Criatura | `rey_espectral`: una por pelea, no se guarda en el mundo. Dibuja también a los cinco caballeros, los sellos, la barrera y el desenlace: `caballero_espectral` y `sello_lunar` no hicieron falta | 5, hecho |
| Criatura | `flecha_celestial` | 5, hecho |
| Objeto | `alma_aelyra`, `corona_equilibrio`, `lunaris`, `arco_plenilunio`, `flecha_celestial`, `casco_`, `pechera_`, `pantalones_` y `botas_luz_eterna`, `alas_aelyra`, `halo_luz_eterna` | 5, hechos |
| Bloque | `pedestal_luz_eterna`, `pedestal_sombras`. Dibujo: `vitrina_reliquia` | 5, hechos |
| Sonidos | Los 20 de `docs/aelyra/entregas/5.json` | 5, hechos |
| Sonidos | `altar_despertar`, `altar_carga`, `altar_apertura`, `altar_entrada`, `altar_cierre` | 2 |
| Sonidos | `aelyra_aparicion`, `aelyra_aviso`, `aelyra_tajo`, `aelyra_fase`, `aelyra_caida` | 3, hechos |
| Sonidos | Los 28 de `Voces.java`: `aelyra_*`, `serafin_*`, `serafines_vuelven`, `reflejo_*` | 3, hechos |
| Voces | `aelyra_voz_alma`, `_desafio`, `_serafines`, `_reflejo`, `_juicio` | 3, hechas |
| Voces, reservadas | `aelyra_voz_regreso`, `_vaelkor`, `_promesa`, `_esperanza`. Suenan una vez, cada una en su momento | 5, hechas |
| Bloque | `marmol_pulido_escalera`, `marmol_pulido_losa` | 3, hechos |
| Bloques | `marmol_celestial`, `marmol_pulido`, `ladrillos_celestiales`, `marmol_cincelado`, `columna_celestial`, `oro_divino`, `piedra_firmamento`, `incrustacion_astral`, `luminaria_celestial`, `roca_celestial_antigua`, `cara_obelisco`, `glifo_lunar` | 2 |
| Dibujo del altar | `vela_altar` | 2 |
| Texturas | `entity/aelyra_arco_v43`, `aelyra_dagas_v43`, `aelyra_iii`, `flecha_lunar_v43`, `serafin_lunar`, `reflejo_lunar`, cada una con su `_brillo`; `aelyra_fx_*`, `aelyra_meteorito_*` | 3 |
| Dimensión | `santuario_lunar` | 2 |
| Estructura | `ruinas_celestiales` | 2 |

## 10. Cómo entrega ChatGPT

**Se parte desde la rama `feat/aelyra-fase2`, no desde `main`:** ahí está el arte ya integrado, con los tres cuerpos. Los modelos editables están en `arte/aelyra/fases/`. El trabajo va en `feat/aelyra-arte`.

Archivos nuevos en su ruta definitiva. Lo que va dentro de archivos compartidos llega aparte, en `docs/aelyra/entregas/<hito>.json`, y lo fusiona Claude Code:

```json
{
  "base": "commit de feat/aelyra-santuario desde el que se partió",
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
| 5 | Lugar definitivo | **Aprobado y hecho:** dimensión propia, `santuario_lunar` |
| 6 | Volver a entrar tras morir | **Aprobado y hecho:** no, hasta que la pelea termine |
| 7 | Objetos de quien muere en el santuario | **Aprobado y hecho:** junto al altar de afuera |
| 8 | La corona gasta el corazón del Eclipse | **Aprobado y hecho.** El alma del rey solo se muestra |
| 9 | Casco del rey en vez del alma | Para después, como dice el plan |
| 10 | Licencia de la voz de «ARISE» | Pendiente. Revisar que el plan de ElevenLabs con que se hizo permita publicarla, y si pide nombrarlos |
| 11 | Jefes actuales que no se reinician (3.2) | Pendiente, aparte de Aelyra |
| 12 | Desconexiones y recompensa | **Aprobado y hecho:** 60 segundos para volver, en total por persona y por pelea; quien abandona pierde el derecho |
| 13 | De dónde sale el altar | **Aprobado y hecho:** está en unas ruinas del Mar de la Luna. Ya no se fabrica |
| 14 | El capítulo «Las dieciséis gemas» | **Aprobado y hecho:** se abre la primera vez que cada persona entra al santuario. Antes dice «Un lugar por descubrir» |
| 15 | Mover los dos pilares del norte a (±31, −32) | **Hecho,** como propuso ChatGPT. Abre la vista a los anillos y no estorba la pelea |
| 16 | El margen no se renueva en cada desconexión | **Aprobado y hecho** |
| 18 | Vida de Aelyra cuando alguien abandona | **Aprobado:** no baja |
| 19 | Ataques, tiempos, vida de 2.000 + 1.000, serafines y turnos | **Aprobados** para las pruebas iniciales |
| 20 | `REFLEJO_LUNAR`: que exista y sus reglas | **Aprobado** |
| 21 | Los tiempos del reflejo, y que se deshaga al llegar los serafines | **Hecho** como estaba propuesto; Javier pidió integrarlo así |
| 22 | En la fase II la vida se detiene en el 62,5 % hasta que llama a los serafines | **Aprobado por Javier.** Con escudo dorado, barra dorada, mensaje y sonido propio; en esos 40 ticks nada la hiere |
| 23 | Al pasar a la fase III se van los serafines y reflejos que queden, sin los 3 segundos vulnerable | **Aprobado por Javier.** Los serafines se deshacen en 44 ticks y su luz vuelve a ella mientras se transforma |
| 24 | Las diez voces de Aelyra, y activar cinco de ellas más «DESCEND!» | **Aprobado por Javier y hecho.** Las otras cuatro esperan el hito 5 |
| 25 | Un serafín no dispara si encierra a alguien | **Hecho.** Salen los mismos rayos. `integracion-audio.md`, sección 5 |
| 27 | El santuario cambia con la fase, y quince gemas se atenúan en la III | **Hecho,** diseño de ChatGPT. Regreso conserva su color. El apagado completo y el ARISE siguen en el hito 5 |
| 26 | Derechos de las voces de VoiceCaster | Pendiente. Revisarlos antes de publicar |
| 28 | Las alas tapan la cara en la derrota de la fase III | **Decisión artística de Javier.** Se queda así |
| 29 | Los avisos del piso no son emisivos y cada ataque tiene su propia figura | **Hecho** en la aelyra.13. En MakeUp conservan color y dibujo |
| 30 | Color del cielo por fase con shaders | **Parcial.** Con shaders se dibuja una banda baja en el horizonte. El color de arriba lo decide cada paquete |
| 31 | Fase III: tiempos, daño, geometría y reparto de los tres ataques | **Aprobado y hecho.** `hito4.md` |
| 32 | Fase III: escudo solo contra las órbitas, borde tranquilo, sombra de obeliscos y tres golpes al cerrojo | **Aprobado y hecho** |
| 33 | La luz del Juicio elige su dirección según dónde está la gente, y cada persona se juzga con lo que veía | **Hecho.** No cambia tiempos ni medidas |
| 34 | Las animaciones del Arte 07 se estiran por tramos hasta que lleguen las definitivas | **Terminado.** Llegaron con 190, 160 y 270 ticks; `Coreografia` se borró |
| 35 | La entrada: la luz baja del altar y Aelyra aparece de a poco, dentro de los mismos 60 ticks | **Hecho,** diseño de ChatGPT principal. `EntradaLunar` |
| 36 | Mientras quema el Juicio, el piso sin sombra se enciende | **Hecho** por Claude: solo con los haces, desde el suelo no se notaba cuándo caía la luz |
| 37 | La fase IV como secuencia: eclipse, sellos, barrera, supernova, agotada, duelo | **Hecho** según el encargo del hito 5. Sección 20 |
| 38 | Plazo de los sellos: 1.120, 980, 800 o 540 ticks según cuántos le tocan a cada persona | **Aprobado para la versión privada de pruebas** (30 de diciembre de 2026). Sale de la peor ruta a pie (`SimulaUltimaOrden`) con 30 % de margen o más |
| 39 | 260 ticks para volver a la barrera, de radio 5,5 | **Aprobado para la versión privada de pruebas** (30 de diciembre de 2026). Desde el obelisco más lejano se tarda 167 caminando |
| 40 | Supernova: 30 de daño, una vez, solo a quien está afuera. Ningún escudo la para; la armadura sí ayuda | **Aprobado para la versión privada de pruebas** (30 de diciembre de 2026) |
| 41 | Si la barrera falla, los sellos rotos siguen rotos y se intenta de nuevo, sin límite de intentos | **Aprobado para la versión privada de pruebas** (30 de diciembre de 2026) |
| 42 | El final: dos tajos a media fuerza y después baja los brazos. Con 5 % de vida los baja de inmediato | **Aprobado y hecho** en la aelyra.17, en vez de esperar sin atacar |
| 43 | Premios: un alma de Aelyra por persona y victoria; la Corona del Equilibrio, una sola vez por persona | **Aprobado para la versión privada de pruebas** (30 de diciembre de 2026) |
| 44 | Quién recibe la corona en la escena: quien abrió el santuario; si no está, otra persona de la pelea | **Provisional.** Es solo lo que se ve: el objeto lo recibe cada participante |
| 45 | Lunaris +15 % sobre la espada del Eclipse, y la Luz Eterna 13 % sobre la del Moon King contando daño y aguante | **Aprobado y hecho** en la aelyra.18. `balance.md` |
| 46 | Alas y halo en ranuras propias, junto con la armadura completa, sin ningún poder | **Aprobado y hecho** en la aelyra.18 |
| 48 | «Descansen» en texto hasta que haya voz definitiva | **Aprobado** |
| 49 | Visitas al santuario después de vencer: grabados, estanque y la novena noche | **Hecho,** diseño de ChatGPT. Sección 21 |
| 50 | Recetas de Lunaris, arco, armadura, alas, halo y pedestales. Un alma, una sola arma | **Aprobado y hecho:** `recetas.md` |
| 52 | Oro divino: dos por persona y victoria, sin receta y sin otra fuente | **Aprobado y hecho.** El bloque de las ruinas que se llamaba igual ahora es «Greca dorada» |
| 53 | Curios | **No se integra por ahora.** Sección 22 |
| 51 | Creciente celestial, Marca lunar y Última esperanza | **Descartadas por Javier** (30 de diciembre de 2026) |
| 54 | Arco del Plenilunio: +15 % sobre un arco común | **Aprobado y hecho** en la aelyra.19. `balance.md` |
| 55 | Corona del Equilibrio en su propia ranura, sin defensa | **Aprobado y hecho** en la aelyra.19. Sección 23 |
| 56 | Trofeo de Aelyra: uno por persona, con su primera victoria. Quien ya venció lo recibe en la próxima | **Aprobado por Javier** (30 de diciembre de 2026) |
| 57 | Eternal Eclipse | **Integrado** en la aelyra.21. Balance aprobado por Javier (30 de diciembre de 2026). Sección 25 |
| 62 | Diálogo conjunto de Vaelkor y Aelyra, aura del equilibrio, desintegración de las alas, página «El último juramento» y firma en dos tintas | **Aprobado e integrado** en la aelyra.22. Sección 26 |
| 63 | Grimorio ligero de 256, criaturas renovadas y los dominios de los soberanos | **Aprobado e integrado** en la aelyra.23. Sección 27 |
| 64 | Los dos relatos, los tres logros secretos, los tronos de los soberanos, su despertar de 60 ticks y las llamas de reconciliación | **Aprobado e integrado** en la aelyra.24. Sección 28 |
| 65 | Vestigios y huellas del Mar de la Luna, telescopio nuevo, recolección del santuario por 3 minutos y acabados que se conservan al construir | **Aprobado e integrado** en la aelyra.25. Sección 29 |
| 58 | El portal de vuelta del Mar no se rompe | **Hecho,** era un error. `progresion.md` |
| 59 | Mapa a las ruinas, aviso al dormir, cristales que se gastan al vencer, corazón personal y mineral que recuerda su cometa | **Aprobado y hecho** en la aelyra.20. `progresion.md`, sección 3 |
| 60 | Tres cometas, lo que cae al vacío y la dificultad pacífica | **Se mantienen,** por decisión de Javier |
| 61 | Arte 17-20 v1.1 | **Aprobado e integrado** en la aelyra.20. `arte17-20.csv` e `integracion-aelyra20.md` |
| 47 | «Heaven's Collapse» y «Divine Execution» | **Sin programar.** Propuestas aparte, sección 20 |
| 17 | Gradas y losas del mármol del mod | **Hecho** por ChatGPT |

## 13. Siguiente paso

1. Javier juega la pelea completa en su computador, ojalá con otra persona, y dice qué se siente injusto, lento o confuso, y qué sonido molesta o falta.
2. Medir los FPS en un computador normal, sobre todo en las órbitas: son lo único que pesa más que antes.
3. Resolver los derechos de voces y sonidos. Sin eso no se publica.
4. Decidir lo que quedó abierto en `pendientes-aelyra18.md`.

## 14. El santuario (hito 2)

![Desde arriba](capturas/desde_arriba.jpg)

| Parte | Medida |
| --- | --- |
| Dimensión | `moonlight_cielo:santuario_lunar`: vacía, siempre de noche, sin criaturas. No toca ninguna otra |
| Centro de la arena | (0, 128, 0). Se camina en y = 128 |
| Arena | Disco de 101 bloques de diámetro |
| Pilares | 8, de 28 bloques de alto. Los dos del norte están en (±31, −32) |
| Obeliscos | 4, a (±25, ±25) del centro, con un diamante de cristal arriba |
| Trono y altar | Al norte. El altar está a 32 bloques del centro |
| Llegada | Al sur, a 38 bloques del centro, mirando al trono |
| Ruinas flotantes | Alrededor, entre 56 y 98 bloques. Solo adorno |

- **Siempre sale igual:** el plano es una cuenta pura (`PlanoSantuario`), sin azar del mundo. No depende de la semilla.
- **Se revisa entero cada vez que se abre:** repara lo que falte y pone al día un santuario hecho con una versión anterior. Va por partes para no detener el servidor.
- **Aelyra** se mueve hasta 34 bloques del centro. Con los 16 del tajo no sale de la plataforma. En la arena de pruebas siguen siendo 14.
- **`APARICION`** (acción 1) dura 60 ticks: está quieta y no se la puede herir. Solo ocurre en el santuario. No hay animación nueva.
- **El tajo no cambió:** ni daño, ni tiempos, ni forma. El color de su aviso sí: ahora es violeta claro con borde doble, porque el morado oscuro se perdía sobre el piso azul noche.
- **El piso** tiene los 16 glifos de las gemas a 21 bloques del centro.

### Cómo se llega

1. **Corona Dormida:** 1 corazón del Eclipse, 2 lingotes lunares, 2 selenitas y 3 bloques lunares. El corazón se gasta.
2. **Altar Celestial:** está en unas ruinas de mármol sobre una isla propia del Mar de la Luna, con una luna de oro rota sobre dos columnas. No se fabrica ni se rompe.
3. Usar la Corona Dormida en el altar con el alma del Moon King en el inventario. Despierta, y el alma no se gasta.
4. Usar la Corona del Eclipse Eterno en el altar. No se gasta nunca.
5. Cada persona toca el altar para entrar. Adentro, usar la corona en el altar frente al trono llama a Aelyra.

### Las ruinas

- Aparecen cada unos 400 bloques, desde 140 de la isla de llegada y nunca pegadas a un castillo. Cada una tiene un altar y un cofre como el de las otras ruinas.
- Son una estructura del juego: `/locate structure moonlight_cielo:ruinas_celestiales` las encuentra, y `/moonlight santuario altar` lleva a la más cercana.
- **En un mundo que ya existe solo aparecen en zonas del Mar que nadie haya visitado.**
- La forma cambia un poco en cada una: columnas, piso y escombros. El altar, el arco y la entrada al sur son siempre iguales.
- Usan los mismos materiales de `PaletaSantuario`. Cuando lleguen los bloques definitivos, las ruinas que ya existan se quedan con los de ahora.

### Lo que protege la estructura

Nadie rompe, pone, vierte ni enciende nada ahí, tampoco en creativo. Las explosiones hieren pero no rompen. El altar de afuera no se puede romper mientras está en uso.
Los comandos del juego, como `/setblock`, sí pueden: se repara al abrir.

### Los obeliscos

Cada uno tiene cuatro caras que se apagan o encienden. Para el hito 5:

| Se llama | Qué da |
| --- | --- |
| `Santuario.encender(mundo, cual, si)` | Enciende o apaga el 0 al 3 |
| `Santuario.encendido(mundo, cual)` | Cómo está |
| `Santuario.obelisco(cual)` | El punto a sus pies |

Al abrirse el santuario parten apagados.

## 15. Comandos del santuario

Solo operadores.

| `/moonlight santuario …` | Qué hace |
| --- | --- |
| `altar` | Lleva a las ruinas más cercanas del Mar de la Luna |
| `estado` | En qué va, cuántos participan, cuántos cayeron y cuántas cosas faltan por devolver |
| `abrir` | Lo abre como si uno estuviera en un altar, sin corona |
| `entrar` | Entra, si está abierto |
| `invocar` | Llama a Aelyra |
| `cerrar` | Lo cierra en cualquier momento y devuelve a todos |
| `ver` | Va a mirar sin abrirlo. En creativo o de espectador |
| `construir` | Lo arma o repara ya, y dice cuántos bloques cambió |
| `visita` | Empieza una visita de prueba, desde cero, sin haber vencido. Hay que haber entrado |
| `obelisco <1 a 4> <true o false>` | Enciende o apaga uno |
| `proteccion <true o false>` | La saca hasta reiniciar, para construir a mano. **Lo que se cambie a mano se pierde al abrir** |

Los de `/moonlight aelyra ataque`, `fase` y `vida` también sirven adentro. `fin` cuenta como derrota.

| Del hito 5, `/moonlight aelyra …` | Qué hace |
| --- | --- |
| `fase 4` | En el santuario empieza el eclipse. En la arena de pruebas no hay obeliscos, y la fase IV sigue como antes |
| `ataque sellos`, `ataque supernova`, `ataque cierre`, `ataque agotada` | Salta a ese momento de la fase IV |
| `desenlace` | Muestra solo la escena final, sin pelea ni premios |
| `reliquias` | Entrega una de cada una |

## 16. Arte del santuario

Integrado por completo. La lógica no mira nada de esto, así que se puede seguir cambiando sin tocar las reglas.

| Qué | Dónde | Cómo se cambia |
| --- | --- | --- |
| Bloques de la estructura | `PaletaSantuario`, `MaterialesSantuario` | Al abrir, los santuarios que ya existan se actualizan solos. Las ruinas del Mar no |
| Forma de pilares, trono, obeliscos y ruinas | `PlanoSantuario` | Las pruebas exigen las medidas y el espacio libre para pelear |
| Piso | `UnionesSantuario` | Los glifos y trazos. **Un piso oscuro o muy cargado tapa los avisos de los ataques:** revisar siempre con el tajo encima |
| Cielo, luna, estrellas y nubes | `CieloSantuario`, `Orbitas` | La altura de las nubes es el primer número del constructor |
| Luz y color de la niebla | `herramientas/recursos.py`, `santuario_lunar` | Mandar los números |
| Altar y su ritual | `herramientas/reliquias.py`, `Ritual`, `DibujoRitual` | El de adentro del santuario siempre está cerrado |
| Partículas, sonidos y letreros | `Escena` | Un método por momento, abajo |
| Aparición de Aelyra | Acción `APARICION` | 60 ticks, con la misma regla de tiempo de la sección 6 |

### Para dibujar en el cielo o con transparencia

1. **Todo lo del cielo lleva textura,** aunque sea una blanca. Los paquetes de shaders reemplazan por su propio cielo lo que se dibuja sin textura: así desaparecían los anillos.
2. **El shader con textura y color descarta lo que tenga menos de 10 % de opacidad.** Para un brillo que se desvanece, usar el que solo lleva textura.
3. **El degradado de fondo lo decide el paquete de shaders.** No puede llevar información.
4. **Un color que importe no puede ir solo en el cielo.** BSL pasa de noche todo el cielo a un tono. Por eso, con shaders activos, los anillos se dibujan otra vez como parte del mundo (`CieloSantuario.colorear`). La Luna sigue tomando el tono del paquete.

| Momento en `Escena` | Cuándo se llama |
| --- | --- |
| `despiertaCorona` | El alma despierta la corona |
| `empiezaAAbrir`, `altarAbierto`, `seAbre` | Se usa la corona; cada tick mientras se abre y sigue abierto; queda listo |
| `entra` | Alguien llega |
| `invoca` | Aparece Aelyra |
| `cae` | Muere una persona |
| `vence`, `derrota` | Termina la pelea |
| `seCierra`, `devuelve` | Se cierra; llegan cosas al altar |

**Todavía de Minecraft:** faroles de mar, vidrio celeste, cadenas, hojas de azalea y amatista.

## 17. Pruebas del hito 2

| Dónde | Qué se comprobó |
| --- | --- |
| Sin Minecraft | Las medidas pedidas, el piso sin hoyos, que nada estorbe donde se pelea y que las ruinas no toquen la arena |
| Las 18 de antes | Pasan todas. Solo subió el número de recetas, de 51 a 52 |
| Anillos del cielo | `PruebaOrbitas`, de ChatGPT: 9600 instantes, en cada subida |
| Un servidor de verdad con personas simuladas | `herramientas/probar_santuario.sh`, en cada subida |
| Capturas | Rama `vistas`, con `[solo santuario]` en el mensaje |

La prueba del servidor **crea el mundo con la beta 15 publicada** y lo abre con esta versión. Pasa por: encontrar las ruinas, despertar la corona, abrir, entrar, romper y poner de varias formas, una explosión,
caerse, invocar, morir, recibir las cosas, no poder volver, desconectarse y volver a tiempo, no volver a tiempo, volver después de la victoria, ganar, salir, que se cierre solo, perder todos, y cortar el servidor a media pelea. Después lo abre de nuevo y revisa que
la gente, sus cosas y las victorias estén donde corresponde.

Hay tres vueltas más: dos cortan el servidor de golpe y revisan que nada se pierda ni se repita, y la última pone a ocho personas a hacer cualquier cosa por 15.000 ticks. Cada una lleva un objeto único: al final tienen que estar los ocho.

El servidor de pruebas propio de Minecraft no carga dimensiones de mods; por eso esta va aparte.

## 18. Límites conocidos del hito 2

- **No se probó** con dos personas reales ni en Windows. Los sonidos no se escucharon dentro del juego: donde corren las pruebas no hay audio.
- **Versiones:** el servidor y todos los jugadores necesitan la misma versión del mod. Sodium 0.8.15 pide NeoForge 21.1.262 o posterior; el mod funciona con la 21.1.233 y con la 21.1.269.
- **Mods de tumbas:** quien muere adentro no deja tumba; sus cosas van al altar. Uno que vacíe el inventario antes de que el juego suelte los objetos podría dejar la tumba adentro.
- **En un jugador o en una partida abierta a la red local,** si se va quien la abrió se cierra todo, y la pelea se pierde.
- **Los premios** existen desde el hito 5. Las victorias anteriores siguen contadas, pero no dan nada hacia atrás.

## 19. Las gemas se apagan (propuesta, hecha en el hito 5)

**Hecho** en `EclipseRegreso`, casi igual a esta propuesta de ChatGPT, que queda como referencia.

Durante el eclipse las gemas se apagan una por una. Quedan quince apagadas y una sola encendida: la fucsia, **Regreso**, la promesa de Vaelkor. En ese momento grita «ARISE» y vuelve.

| Tema | Propuesta |
| --- | --- |
| Orden | Fijo, para que se aprenda. Sugiero que la penúltima sea la esmeralda, **Esperanza**: en el relato es lo último que nombra Aelyra antes de que él prometa volver |
| Qué viaja por la red | Nada nuevo: cuántas van apagadas sale del tick en que empezó la acción, como todo lo demás (sección 6). Quien se reconecta las ve bien |
| Dibujo | `Orbitas.dibujar` recibiría el brillo de cada gema, de 0 a 1. El número de la gema (0 a 15) ya la acompaña en toda su vuelta. Regreso es la 15 |
| Apagada | Se ve la montura de oro con la piedra oscura, sin destello. No desaparece: así se nota cuántas faltan |
| Si se pierde o se cierra el santuario | Vuelven a encenderse todas |

### Cómo asegurar que Regreso se vea en el ARISE

Se midió con `VisibilidadRegreso.java`, que traza la vista desde cada lugar de la arena hasta la gema, con la arquitectura definitiva.

**Si no se hace nada,** en un momento cualquiera la ve el 62 % de los lugares. El 20 % del tiempo la ve menos de la mitad, y a ratos nadie, porque está detrás de la Luna.

| Dónde está la gema | La ven, a 34 bloques del centro | En toda la arena |
| --- | --- | --- |
| Abajo del anillo, delante de la Luna | 50 a 68 % | 55 a 66 % |
| **Arriba a la izquierda, a 135° de su anillo** | **94 %** | 85 % |
| Fuera del anillo, a 60° de altura sobre el norte | 98 % | 91 % |
| **En el mundo, bajando delante del trono** | **100 %** | 93 % |

Delante de la Luna parecía lo natural, pero ahí la tapan el trono y los pilares.

**Propuesta, en tres pasos:**

1. **Durante el eclipse,** el anillo interior se adelanta de a poco para que Regreso llegue a los 135° justo en el ARISE. Nunca retrocede. Repartido en 30 segundos, lo más rápido que gira es 3,7 veces lo normal, y con el cielo oscureciéndose parece parte del evento. El cliente lo calcula con el tick de inicio, igual que todo lo demás: no viaja nada nuevo por la red.
2. **Al gritar «ARISE»,** la gema se suelta del anillo y cae hasta quedar delante del trono, ya como un objeto del mundo. Desde ahí la ven todos los que están peleando, y también quien usa un paquete de shaders que cambie el cielo. Es el punto natural para que aparezca el Moon King.
3. **Un sonido y un letrero,** para quien está mirando a otro lado. Ninguna posición sirve si la persona no mira hacia allá.

No conviene girarle la cámara a nadie en plena pelea.

**Falta resolver, en el hito 5:**

- Apagar gemas no puede ser el único aviso de un ataque: quien pelea mira a Aelyra y no el cielo.
- Hay colores parecidos entre sí, como índigo y ciruela. Si alguna vez hay que distinguirlos para jugar, hace falta algo más que el color.
- Si cambia la arquitectura, volver a correr el estudio.

## 20. La fase IV y el desenlace (hito 5)

Todos los tiempos y medidas están en `logica/celestial/UltimaOrden`. Los decide el servidor (`UltimaFase`); el juego de cada persona solo los dibuja (`DibujoRey`, `CieloSantuario`).

| Momento | Ticks | Qué pasa | Sale cuando |
| --- | --- | --- | --- |
| Eclipse (`ARISE`) | 0 a 720 | Al bajar del 20 %, Aelyra se aparta al norte. Se apagan quince gemas, una cada 33 ticks; queda Regreso. En el 600 Vaelkor grita, clava a Eclipse y salen cinco caballeros. La gema baja frente al trono | Se cumple el tiempo |
| Sellos | Según el plazo | Se encienden los cuatro obeliscos. Tocar o golpear cualquiera de sus caras rompe ese sello, en cualquier orden y entre todos | Se rompen los cuatro, o vence el plazo |
| Vuelta | 260 | Se teje la barrera alrededor de Vaelkor, en 65 ticks | Se cumple el tiempo |
| Supernova | 120 | Junta la luz desde el 26, la suelta en el 78 y el frente llega a la barrera en el 82 | Termina. Sin barrera, vuelve a los sellos |
| Cierre | 72 + dos tajos | Se reconoce vencida y levanta las armas dos veces, a media fuerza. Sección 21 | Los dos tajos, o 5 % de vida |
| Agotada | Sin límite | Nada la protege y no ataca | Alguien la vence |
| Caída | 50 | La de siempre, caminando hacia Vaelkor | Se quita la criatura: **aquí es la victoria** |
| Desenlace | 151, 104 y 480 | Se dan la mano, se despiden, se forma la corona y la guardia recibe la última orden: «Descansen» | Termina, o sale todo el mundo |

- **Nada la hiere** desde que empieza el eclipse hasta que resisten la supernova. La barra se ve dorada y cada golpe muestra un aro.
- **Sin mirar el cielo ni oír** se entiende igual: letrero, mensaje, segunda barra con lo que falta, señales en el piso y columnas de luz sobre los obeliscos.
- **Un toque vale** si quien toca es participante de la pelea, está vivo, no es espectador, está en el santuario, alcanza el bloque y el momento es el de los sellos. Cada obelisco cuenta una vez.
- **La luz juzga a cada persona** con el tick que estaba viendo, como en la fase III, y una sola vez por supernova.
- **El video no gana la pelea.** La victoria ocurre cuando ella cae; la escena viene después y no decide nada. Se puede salir en cualquier momento.
- **Desconectarse y volver** muestra el momento en que va la pelea, sin repetir voces.
- **Si se pierde, se cierra o se corta el servidor,** se van el rey, la barrera y la segunda barra, y los obeliscos se apagan.
- **`/kill` a Aelyra** antes de la supernova la termina sin desenlace. Cuenta como victoria, igual que antes.

### Premios

Se anotan al ganar, en el archivo del santuario, y se entregan cuando la persona está y le cabe. Quien mira la escena los recibe al final; quien sale antes, al salir. Con el inventario lleno se le avisa una vez y se le guardan, también si se reinicia el servidor. La Corona del Eclipse Eterno no se gasta.

### Propuestas aparte

**Heaven's Collapse** y **Divine Execution** aparecieron en conversaciones, sin reglas. No están programadas. Para cada una hace falta: qué se ve antes, cuánto dura el aviso, dónde pega, cómo se esquiva, cuánto quita y en qué momento de la fase IV entra.

## 21. Lo que agrega la aelyra.17

### El cierre

Después de resistir la supernova, Aelyra se reconoce vencida durante 72 ticks. Entonces levanta las armas **dos veces como mucho**.

| Regla | Valor |
| --- | --- |
| Ataque | El tajo de la sección 7: 24 ticks de aviso, 8 activos y 28 de descanso |
| Fuerza | La mitad: 6 en dificultad normal |
| Entre uno y otro | 40 ticks o más |
| Hacia dónde | Se fija al empezar el aviso. Después no gira |
| Con 5 % de vida o menos | Suelta lo que esté haciendo, baja los brazos y no vuelve a atacar |

No se cura al bajar los brazos, y el golpe que la mata vale en cualquier momento, también a mitad de un tajo. Si cae, termina mirando a Vaelkor para el desenlace.

### Un juicio por supernova

`JuicioDeLuz` decide una sola vez por persona y por onda, en el primer contacto: **protegida** o **alcanzada**. Quien ya fue juzgado puede entrar, salir, desconectarse o volver, y no cambia. Si en ese instante otro golpe la dejó inmune, el juicio queda pendiente y el daño entra apenas se pueda, una vez.

El servidor escribe un resumen en su registro por cada supernova y por cada ronda de sellos: tiempo sobrante, fallas, juicios y daño efectivo. Sirve para ajustar los números cuando jueguen personas.

### La barra de combate

El servidor manda con la criatura qué barra es la suya y cuántos serafines quedan (`PanelCelestial`). `PanelLunar` decide qué decir y `PanelAelyra` lo dibuja. Si algún dato falta o no tiene sentido, se ve la barra común de Minecraft.

- **Dorada** cuando de verdad nada la hiere, en cualquier fase, y también lo dice con palabras.
- **Supernova:** la carga llega a cero en el tick 78, cuando la suelta. En el 82 no hay ninguna señal de daño personal.
- **Serafines:** se cuentan los que hay. Sin serafines, no aparece.
- **La segunda barra,** la de los sellos, sigue debajo.

### Visitas

Quien ya venció y vuelve a abrir el santuario encuentra cosas que nadie más ve. No cambian bloques ni dan objetos.

| Lugar, desde el centro | Qué hay |
| --- | --- |
| (−16, 9) y (16, 9) | Los faroles de Aelyra y de Vaelkor, cada uno con su frase |
| (0, −19) | Las cuentas del trono: siete muescas y ocho |
| (0, 20) | El estanque. Aparece con los tres anteriores |

- Se tocan con clic derecho a 3,5 bloques o menos, sin nada en medio.
- La primera vez que se toca el estanque en cada visita, Aelyra y Vaelkor aparecen 140 ticks en la orilla. Al tocarlo de nuevo se lanza el guijarro: nueve rebotes, 360 ticks.
- La visita termina al salir o cuando alguien invoca a Aelyra. Desconectarse no empieza otra.
- Lo encontrado se guarda por persona en el archivo del santuario, en un campo nuevo. Un mundo anterior se lee igual.
- El mensaje de red es nuevo y la versión pasó a 6: **cliente y servidor deben tener la misma aelyra.17.**

## 22. Lo que agrega la aelyra.18

### Los gestos del cierre

`EstadoCelestial` lleva un byte más, `cierre`, que dice cuál tajo es o si es la pausa. Con eso cada juego elige el mismo gesto, también quien se reconecta. No cambia daño, tiempos, áreas ni la rendición al 5 %.

| Momento | Gesto | Suena, en el tick |
| --- | --- | --- |
| Reconocimiento | El de siempre | Alas, 22 |
| Primer tajo | `RESISTENCIA_I` | Alas, 37 |
| Pausa | `RESPIRO`. Si se alarga, queda en su última pose | Aliento, 1 |
| Segundo tajo | `RESISTENCIA_II` | Alas, 33 |
| Agotada | `ULTIMA_MIRADA`, cada 100 ticks | Suspiro, 4; se apaga, 37. Una sola vez |
| Caída | La de siempre, partiendo de la pose que tenía | Se apaga, 4 |

- **Los sonidos los manda el servidor** en el tick justo. Quien vuelve no oye lo que ya pasó, y si algo corta el momento, lo que faltaba no suena.
- **El brillo baja de a poco** y nunca salta: 0,56 al reconocerse, 0,12 en la última mirada, 0 al terminar de caer. En el desenlace vuelve en 40 ticks.
- **Las plumas** salen de su lugar real en las alas. Con partículas reducidas son la mitad y sin chispas; al mínimo, ninguna.

### Las ranuras de alas y halo

`Cosmeticos`. Son dos lugares de la persona, aparte de la armadura.

- **Se ponen** usándolas con la mano, desde el botón del inventario o con la tecla K, que se puede cambiar.
- **El servidor cuenta los objetos** igual que en un cofre. En la prueba, 4.000 clics al azar no repitieron ni perdieron ninguno.
- **Se guardan** con la persona: entre sesiones, dimensiones y al volver del End.
- **Al morir** caen con todo lo demás. Con `keepInventory` se quedan puestas. En el santuario van al altar de afuera.
- **Las de antes,** puestas en la pechera o el casco, pasan solas a su ranura.
- **Con élitros** se ven solo las alas de Aelyra y se vuela igual. La capa también se esconde. Si otro mod cambió esas partes, se esconden las alas en vez de los élitros.
- **No dan nada:** ni vuelo, ni defensa.

**Curios:** no conviene por ahora. Tener las dos cosas abre dos lugares para el mismo objeto, que es la forma más común de repetirlo, y no agrega nada que falte. Si algún día se quiere, lo seguro es que Curios reemplace a estas ranuras cuando esté instalado, no que se sumen.

### Red

La versión pasó a 7. **Cliente y servidor deben tener la misma aelyra.18.**

## 23. Lo que agrega la aelyra.19

### La ranura de la corona

- `Cosmeticos` tiene ahora **tres lugares:** alas 0, halo 1 y corona 2. Reglas iguales a las de la sección 22.
- **La corona ya no va en el casco.** Quien la tenía puesta ahí la encuentra en su ranura. No da defensa.
- **Se dibuja sobre el casco:** sube 1 con cualquiera y 3,9 con el de la Luz Eterna, que es más alto. Con la corona puesta, el halo sube también.
- Lo guardado en la aelyra.18 se lee igual.

### El trofeo

- Un bloque que se pone mirando a quien lo coloca. Se mueve apenas, en un ciclo de 100 ticks. No da nada, y al romperlo se recoge.
- Usa el registro de premios: uno por persona, y espera si no cabe.

### Logros

Seis, todos ocultos hasta conseguirlos.

| Logro | Cuándo |
| --- | --- |
| Una luz sigue encendida | Estar en el eclipse cuando ya solo queda Regreso |
| La última orden | Vencer a Aelyra. Quien ya venció lo recibe al entrar |
| La novena noche | Volver al santuario después de vencer |
| El farol apagado | Encontrar los tres grabados |
| Las cuentas del rey | Lanzar la piedra en el estanque |
| Un cielo compartido | Leer las dieciséis gemas |

### El libro

Dos capítulos que **no se nombran hasta vencer:** «La novena noche» y «Ocho noches», donde se leen y escuchan las dieciséis gemas. El detalle está en `grimorio.md`.

### Lo que sigue apagado

Los dos Juicios de la fase IV, las voces nuevas de Vaelkor y las noches, y Eternal Eclipse. No hay nada programado de la última.

### Red

La versión pasó a 8. **Cliente y servidor deben tener la misma aelyra.19.**

## 24. Lo que agrega la aelyra.20

### Progresión

- **Altar del Eclipse:** tiene un estado más, `ofrenda`. Está encendido desde que se entregan los cuatro cristales hasta que alguien vence. `vencido` ya no se borra al volver a llamarlo.
- **Premios personales:** `Acceso.premio` sirve para cualquier parte del mod. Lo usan Aelyra, el Eclipse y el mapa del Moon King.
- **Minerales puestos a mano:** `Memoria` guarda dónde y de qué cometa. Un cráter nuevo borra los de su lugar.

### El grimorio

- **Todo lo decide el servidor, igual que antes.** No cambió ningún mensaje, dato guardado ni condición.
- `GiroLibro` lleva el paso de páginas sin nada de Minecraft: un lugar confirmado, un giro andando y como mucho una orden esperando.
- `DibujoLibro` dibuja el modelo y dobla la hoja con los clips del grimorio.
- **Cerrar nunca espera:** el juego vuelve enseguida y el libro se cierra encima.
- El detalle está en `grimorio.md`.

### Arte

- **`recursos.py` ya no escribe los siete modelos de bloque de arte.** Están en `DE_ARTE`. Las láminas del libro llevan un `.mcmeta` que sí escribe él.
- **Las hombreras** traen su altura en el modelo. Se quitó el estiramiento del código. El ajuste al agacharse sigue en el código, sin cambios.
- **Al nadar** las alas usan `NADO`.
- **Ranuras:** halo en (98, 18), alas en (98, 40) y corona en (98, 62).

### Red

La versión sigue en 8, pero **cliente y servidor deben tener la misma aelyra.20:** el altar tiene un estado nuevo.

## 25. Lo que agrega la aelyra.21: Eternal Eclipse

### El secreto

- En una visita al santuario, después de vencer, lanzar la piedra en el estanque con la **Corona del Equilibrio** (puesta o guardada) y un **alma del Moon King** en el inventario. Hay que tenerlas al lanzar y en el **noveno rebote** (tick 116).
- No gasta nada. Se aprende una vez por persona y se guarda con el mundo.
- Sin el secreto, la corona sigue siendo solo para lucirla.

### Las defensas

Con la corona en su ranura. Las teclas se pueden cambiar en Controles.

| Tecla | Defensa | Contra |
| --- | --- | --- |
| Z | Velo del alba | Algo que vino volando |
| X | Guardia del ocaso | Un golpe de cerca. Devuelve hasta 3 |
| V | Unión, con tres marcas | Cualquiera de los dos |

- Cada una cubre **un golpe** durante 24 ticks y evita hasta **4**; la unión, hasta **8**. La espera es de 70 ticks para las tres. **Si llega un golpe del otro tipo, se pierde.**
- Una marca se gana al evitar al menos 1 punto alternando defensas: Z, X, Z o al revés. Las marcas duran 400 ticks desde la última.
- **Solo contra criaturas hostiles, nunca entre personas.** Se cuenta lo que queda después de armadura, encantamientos y escudo.
- **No detienen lo que cae en todo un lugar:** explosiones, magia, espinas, zonas, Órbitas, rayos de serafín ni Supernova. «De cerca» son 6 bloques desde el borde de la criatura.

### Las seis alas

- Se abren si la unión evita al menos 1 punto con **Lunaris o el Arco del Plenilunio** en la mano principal. Duran hasta 180 ticks y la recarga es de 1800, desde que se abren.
- Mientras están abiertas: **−20 %** a los golpes que las defensas podrían detener.
- Terminan de una sola forma:
  - **Deuda:** el primer golpe directo de Lunaris, o de una flecha del Plenilunio disparada con las alas abiertas, pega **+15 %** y suma la mitad de lo que evitó la unión, hasta **4**. Una vez. El barrido no cobra.
  - **Tregua:** si no se cobró, cura hasta **2** puntos de vida.
- **Se pierden sin cobrar ni curar** al morir, salir, cambiar de dimensión o quitarse la corona. El secreto y las esperas quedan guardados, también si el servidor se reinicia.
- Mientras se ven, reemplazan a las alas cosméticas, los élitros y la capa.

### Red

- **La versión pasó a 9.** Servidor y jugadores necesitan la misma aelyra.21.
- `ee_orden` (cliente a servidor): solo qué tecla. El servidor decide blanco, tiempo y daño.
- `ee_vista` (servidor a cliente): lo que se ve. Las alas y sus cierres van a todos los que miran; las marcas, esperas y sonidos, solo a su dueño. Quien llega a la mitad recibe el momento en que van.
- Se guarda en el archivo del santuario, bajo `eternal_eclipse`. Los mundos anteriores se leen igual.

### Para probar

`/moonlight santuario juramento`, con permiso de operador: da el secreto y borra las esperas de quien lo escribe.

## 26. Lo que agrega la aelyra.22: el último juramento

### El diálogo

- «My shadow… And my light… Are yours.» Se oye **una sola vez por persona y por mundo**, la primera vez que abre las seis alas desde esta versión. También a quienes ya conocían el secreto o ya las habían abierto en la aelyra.21.
- Lo oye solo esa persona, por el control de **Voces**. Con ese volumen en cero cuenta igual como oído.
- **No detiene el combate.** Si Aelyra está hablando, espera a que termine, hasta 5 segundos. Las alas se abren de inmediato.
- Mientras suena, la música y el ambiente bajan, y la Unión y el Amparo de esa apertura van a la mitad. Si llega un aviso de ataque o una frase de Aelyra, el que baja es el juramento, a un 40 %.
- **Se calla** al morir, salir, cambiar de dimensión o quitarse la corona. No se repite después.

### El aura y las alas

- Dos espirales, una dorada y una violeta, giran alrededor del cuerpo mientras las alas están abiertas.
- Al cerrarse, las alas se deshacen de la punta al hombro. Con la deuda se cierra además un sello en el pecho; con la tregua no.
- De lejos o con menos partículas se dibuja menos, y con partículas al mínimo no hay espirales. A más de 40 bloques no se dibuja nada de esto.
- Es solo dibujo: no cambia tiempos ni daños.

### El último pliego

- «La novena noche» gana dos páginas al final, «El último juramento». Hace falta **haber vencido y haber oído el juramento.** Es de la persona, no del ejemplar del libro.
- La firma es el nombre de quien lee, mitad en cada tinta. Se achica si no cabe. La tinta corre en 24 ticks cuando la hoja se asienta; con menos movimiento aparece de una vez.
- No cuenta como hoja, ni da logros ni premios.

### Red y guardado

- **La versión pasó a 10.** Servidor y jugadores necesitan la misma aelyra.22.
- `leer` lleva un dato más: si esa persona tiene el último pliego. El servidor lo manda solo si ya venció.
- En `eternal_eclipse` se agrega una marca `v` por persona, que se guarda en el momento. Los mundos anteriores se leen igual.
- `/moonlight santuario juramento` también borra esa marca, para volver a probar el estreno.

## 27. Lo que agrega la aelyra.23: los dominios de los soberanos

Todo es dibujo. **No hay bloques, objetos ni entidades nuevas,** y no cambian el mundo, su generación, las colisiones ni el combate.

### Los acabados

| Dominio | Bloques | Caras | Dónde |
| --- | --- | --- | --- |
| Catedral de Vaelkor | 22 | 58 | Seis pendones con su corona de hierro, la taracea del coro y las agujas detrás del trono |
| Ruinas lunares | 34 | 96 | El arco del norte: fustes, dintel y oro con pátina |
| Santuario de Aelyra | 392 | 392 | La cara interior de los ocho remates, entre las alturas 19 y 27 |

- **Solo dentro de su estructura.** Una lana azul, una cadena o una linterna marina en cualquier otro lugar se ven como siempre, también en el inventario.
- **Si alguien cambia un bloque, se ve lo que puso.** Si vuelve a poner el mismo bloque en el mismo lugar, vuelve el acabado. Las agujas del trono van las dos mitades o ninguna.
- Nunca se agrega una cara: solo se cambia la que ya se dibujaba. Por eso no hay nada duplicado.

### Cómo se sabe dónde están

- **Lo dice el servidor.** Cuando manda a alguien el trozo del centro de una catedral o de unas ruinas, agrega un aviso con su origen y hacia dónde mira. Sale del registro de estructuras que Minecraft guarda en cada mundo: por eso **sirve en los mundos que ya existen**.
- Una copia de la catedral hecha a mano, o con una estructura guardada, no tiene ese registro y se ve sin acabados.
- El santuario no necesita aviso: está siempre en el mismo lugar de su dimensión.
- El juego de cada persona lo olvida al salir o cambiar de dimensión, y lo recibe otra vez al volver. No se guarda nada.

### Cómo se dibuja

- `Acabados` arma un índice por posición, que se reemplaza entero. `ModeloAdornado` envuelve solo los modelos de los doce bloques que pueden llevar acabado, y consulta el índice **al armar la malla de cada sección**. No se recorre nada por cuadro.
- Al llegar un aviso se rehacen solo las secciones de esa estructura.
- Las piezas se preparan al cargar los recursos, en sus cuatro orientaciones. **Si algo falla ahí, queda un aviso en el registro y todo se ve como en la aelyra.22.**
- El mapa es `assets/moonlight_cielo/dominios.txt`. Lo escribe `herramientas/dominios.py` desde `arte/dominios/ubicaciones.json`.
- **Si cambia un plano,** `PruebaDominios` falla en la compilación hasta que el mapa vuelva a calzar.

### Las criaturas

- **Sombra:** textura nueva, la cabeza se mece apenas cuando está quieta, y brillan sus ojos y la grieta del pecho. Ese brillo no alumbra nada. No va con gráficos rápidos ni cuando es invisible.
- **Medusa Estelar:** textura nueva y tentáculos en dos tramos: la punta sigue al resto con un atraso. Invisible ya no se dibuja.
- **Zorro Lunar:** textura nueva y cola en dos tramos. Sentarse y pararse dura 12 ticks y se puede interrumpir.
- No cambian tamaños de golpe, comportamiento, vida, aparición ni lo que sueltan.

### El grimorio

- El libro en la mano usa texturas de 256 × 256. El de pantalla sigue en 1024.
- El último pliego lleva el friso de la corona en vez del objeto.

### Red

**La versión pasó a 11.** Servidor y jugadores necesitan la misma aelyra.23. Mensaje nuevo: `dominio` (servidor a cliente), con la zona, el origen y los cuartos de vuelta.

## 28. Lo que agrega la aelyra.24: los tronos de los soberanos

No hay objetos, entidades, mecánicas ni dependencias nuevas. Vida, daño, tiempos de ataque y premios son los de la aelyra.23.

### El despertar

**El trono se enciende 60 ticks de servidor y recién entonces aparece el jefe.** Durante esos 60 ticks el jefe no existe como entidad. Aparece en su lugar de siempre, con su entrada de siempre, y desde ahí corren los tiempos de la pelea.

| | Vaelkor | Aelyra |
| --- | --- | --- |
| Empieza | Al tocar su trono la primera vez, o al caer el último de su guardia | Al usar la corona en el altar del santuario |
| Espera que había antes | 50 ticks después de la guardia. **Ahora esa espera es el despertar** | Ninguna |
| Se cobra | Las cuatro ofrendas, **en el mismo tick en que aparece** | Nada: la corona no se gasta |
| Quiénes pelean | Como siempre | Quienes estén adentro cuando aparece |
| Se cancela si | El trono ya no está, se descarga, el mundo pasa a pacífico o se cierra el servidor | Se vacía o se cierra el santuario, el mundo pasa a pacífico o se cierra el servidor |

- Tocarlo o llamarla otra vez mientras se enciende no hace nada.
- **No se guarda.** Cancelar no cuesta nada, porque todavía no se cobró nada.
- `Tronos` lleva el reloj. `Ritual` y `Acceso` le preguntan si ya toca. Las visitas, el desenlace, los espectros y los jefes que ya estaban en el mundo no pasan por ahí.

### Los modelos

- Son los `.bbmodel` aprobados, sin cambiar una medida: **532 cubos el de Vaelkor y 496 el de Aelyra.** Están en `arte/tronos`, y `herramientas/tronos.py` los pasa a `assets/moonlight_cielo/tronos/*.txt`. Lo único que saca son las caras que otro cubo tapa por completo.
- **La piedra va dentro de la malla del terreno** (`DibujoTronos`, con `AddSectionGeometryEvent`). Se arma una vez, recibe la luz del lugar y se descarta como cualquier bloque. Por cuadro solo se dibujan las gemas y la llama, y solo si el trono está a la vista y a menos de 128 bloques.
- **Vaelkor:** centrado sobre el bloque de siempre, que conserva su forma, su luz, su memoria y lo que hace al tocarlo. En el palacio su dibujo anterior no se ve, y la medialuna vieja del muro se ve como el resto del arco. Los cofres quedan libres. El modelo no agrega choques: se lo puede atravesar.
- **Aelyra:** en el santuario, que se rehace al abrirse, la silla anterior y su motivo azul dejan su lugar a bloques invisibles que chocan, y sus faroles a luz sin bloque. Los siete pétalos y las gradas no cambian.

### Mundos que ya existen

- El palacio se reconoce con el mismo aviso de los dominios. **No se cambia ni un bloque.** Un trono puesto por alguien en otro lugar se ve como siempre.
- **Si alguien construyó donde va el modelo** (7 de ancho, 9 de alto y 4 de fondo), en ese palacio se ve el trono anterior. Al despejarlo aparece el nuevo.
- El santuario muestra el nuevo desde la primera vez que se abre con esta versión.

### Las llamas de reconciliación

- Solo son dibujo: no queman, no chocan y no alumbran bloques.
- **Vaelkor, celestial:** mientras su trono recuerde que lo vencieron. Se apaga al llamar a su guardia.
- **Aelyra, violeta:** desde que alguien la vence en ese mundo, y después del desenlace. Se apaga al llamarla. Es de todo el mundo, no de cada persona, igual que la de Vaelkor.

### Los relatos y los logros

- **«El farol apagado» y «Las cuentas del rey»** son dos pliegos más de «La novena noche», cada uno con su lámina. Se abren por separado: el primero al encontrar los tres grabados, el segundo con la piedra. Los dos piden haber vencido, y no estorban al último pliego.
- **Logros secretos nuevos:** `soberana` (Aelyra entra en la fase III), `serafin` (cae el último serafín en la fase II; que se retiren solos no cuenta) y `equilibrio` (se activa Eternal Eclipse). Los dos primeros solo cuentan en el santuario, para quienes estén peleando.

### Red

**La versión pasó a 12.** Servidor y jugadores necesitan la misma aelyra.24. `leer` lleva los relatos en vez del último pliego. Mensaje nuevo: `trono` (servidor a cliente), con el lugar, en qué está y desde cuándo. Va a todos los de esa dimensión cuando cambia, y a quien llega, junto con el trozo del trono.

## 29. Lo que agrega la aelyra.25: vestigios, recolección y acabados

No hay bloques, objetos, tablas de botín, jefes ni dependencias nuevas. Vida, daño, tiempos de ataque, premios y recetas son los de la aelyra.24.

### Vestigios y huellas

**Aparecen solos en el Mar de la Luna, únicamente en terreno que nunca se generó.** Son las 33 plantillas aprobadas, en los cuatro giros. No necesitan comandos ni opciones.

| | Vestigios | Huellas |
| --- | --- | --- |
| Cuáles | Campamento, jardín, observatorio, puesto y templo | Espadas, puente, impacto, columnas, vetas y senda |
| Variantes | 3 de cada uno: 15 | 3 de cada una: 18 |
| Pesos del sorteo | 32, 30, 19, 14 y 5 | 10, 8, 18, 16, 22 y 26 |
| Candidatos | Uno por cuadro de 7 × 7 trozos, separados al menos 3 | Uno de cada 12 trozos |
| Cofres | 1, 1, 2, 2 y 3, todos con `chests/ruina` | Ninguno. Tampoco minerales |

- **El lugar se decide solo con la semilla y el ruido del terreno,** sin mirar el mundo. Por eso sale igual sin importar en qué orden se explore. Si la planta no se apoya entera, ese candidato se pierde: no se busca otro lugar ni se rellena.
- **Las ruinas comparten presupuesto.** La ruina pequeña de siempre pasó de una oportunidad en 26 a una en 56, y el resto es de los vestigios. No hay más ruinas que antes: hay más distintas.
- Se alejan de las catedrales (5 trozos), de las Ruinas Celestiales (3), de la ruina pequeña y de la llegada al Mar (110 bloques).
- Un vestigio ocupa como mucho cuatro trozos, y cada trozo pone solo su parte. **Junto a terreno viejo no se pone ninguno a medias.**
- Solo quitan flores, cristales y arbustos. Lo construido no se toca, porque ahí el terreno ya existe.

### La recolección

Al vencer a Aelyra de verdad, quienes ganaron pueden llevarse materiales del santuario **por 3 600 ticks de servidor (tres minutos), que empiezan cuando termina la escena final.** Hasta ese momento todo sigue protegido.

- **Quiénes:** los que ganaron y siguen adentro. Quien se desconecta puede volver y seguir. Quien toca el altar para irse, o muere, ya no.
- **Cómo:** con la mano o la herramienta, picando un bloque a la vista. Suelta lo de siempre, con Toque de Seda y Fortuna. No sirven explosiones, máquinas, creativo ni herramientas que rompen a la redonda, y no se puede poner nada.
- **Qué:** los trece materiales del santuario y sus acabados, en los lugares abiertos. **Nunca** el altar, los obeliscos, los sellos, el trono con sus gradas, la llegada, el camino entre ellos ni lo que sostiene el piso.
- **La roca profunda** se saca en cuatro ventanas, de a un escalón, para que siempre se pueda salir a pie.
- **Una vez por victoria.** Volver a vencerla abre otra recolección: es intencional. Antes de otra pelea el santuario se rehace entero.
- **Si gana con ayuda de un comando** (`/moonlight aelyra fase`, `ataque` o `vida`), no hay recolección.
- **Cortes:** cada bloque se anota en `data/moonlight_cielo_recoleccion.txt` antes de entregarse. Tras un corte sigue donde iba, sin repetir lo entregado. Si no se puede escribir, no se entrega más. En un corte de golpe se pierde como mucho un segundo.
- `logica.celestial.Cosecha` dice qué lugares se abren y `celestial.Recoleccion` lleva la sesión.

### Acabados y glifos al construir

- **Los siete acabados del santuario viajan con su bloque:** perla lisa, perla, oro liso, nácar, luminaria, cristal y cadena. Se ven en la mano, al ponerlos y al volver a sacarlos. Los 16 glifos conservan su gema.
- **No son bloques nuevos.** El acabado es una marca en la pila (`moonlight_cielo:acabado`) y otra en el trozo del mundo (`moonlight_cielo:acabados`). Una linterna o una cadena de Minecraft sin marca se ven como siempre.
- El dibujo va en la cara que mira a quien lo puso. La cadena lo muestra solo de pie y sin agua. En el inventario la cadena se ve como la común y lo dice en su descripción.
- Si el bloque cambia por otro, la marca se borra. Un pistón se la lleva con él. Dos acabados distintos no se apilan.
- **Si se quita el mod o se vuelve a la aelyra.24,** los bloques siguen ahí y se ven comunes.

### Telescopio

Modelo de 40 piezas con 7 texturas. No cambian su receta, su choque ni lo que hace.

### Las gemas de los tronos con MakeUp

MakeUp dejaba blanco todo lo que suma luz. **Solo con ese paquete,** reconocido por su nombre, las gemas se dibujan con su propio color a plena luz. Con los demás y sin shaders el código es el de la aelyra.24. La medialuna de Vaelkor queda como está, por decisión del paquete de la aelyra.25, y su trono sigue sin chocar.

### Red

**La versión pasó a 13.** Servidor y jugadores necesitan la misma aelyra.25. Mensaje nuevo: `acabados` (servidor a cliente), con los de un trozo al empezar a verlo y después solo lo que cambia.
