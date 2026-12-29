# Integración de los sonidos y las voces

Rama `feat/aelyra-audio`, versión 1.0.0-beta.15-aelyra.11. Parte de `feat/aelyra-fase2` (`ff8f05a`), la misma base del paquete `Aelyra-10-Combate-y-Voces-v2.zip`. El parche entró limpio y sin conflictos. `main` no cambió y no se publicó nada.

## 1. Las diez voces

Todas suenan por el control **Voz** de las opciones de Minecraft, salvo «DESCEND!», que viene dentro de un aviso de daño y va con las criaturas hostiles.

| Voz | Estado | Cuándo |
| --- | --- | --- |
| *You carry Vaelkor's soul.* | **Integrada** | Presentación en el santuario, medio segundo después de aparecer |
| *Then face me.* | **Integrada** | Después de la anterior. Termina en el tick 102 y el primer ataque llega en el 110. **No hizo falta alargar nada.** En una pelea sin santuario suena sola |
| *Seraphim, to my side!* | **Integrada** | Empieza a llamarlos. Termina de hablar justo cuando llegan |
| *Let the waters remember.* | **Integrada** | Empieza Reflejo Lunar. Una vez, sean una o cuatro copias |
| *DESCEND!* | **Integrada** | Dentro del aviso de los meteoritos. La toma suelta no se agregó, para que no suene dos veces |
| *I am the last light you will see.* | **Integrada** | Transformación a la fase III. Cabe limpia: termina en el tick 58 y no ataca antes del 64 |
| *One star still burns.* | Registrada, no suena | Hito 5 |
| *Vaelkor?* | Registrada, no suena | Hito 5 |
| *You kept your promise.* | Registrada, no suena | Hito 5 |
| *I never lost hope.* | Registrada, no suena | Hito 5 |

Las cuatro reservadas tienen su archivo, su nombre y sus subtítulos. `Frase.java` las marca `reservada` y `Dialogo` se niega a decirlas: el día que toque se cambia esa marca. Mientras tanto se pueden escuchar en el juego con `/playsound moonlight_cielo:aelyra_voz_regreso voice @s` (o `vaelkor`, `promesa`, `esperanza`).

El «ARISE» del Moon King no se tocó.

**Una diferencia con `LEEME-CLAUDE.md`:** decía que nueve voces seguían sin aprobar. Se siguió el mensaje de Javier, que las aprueba.

## 2. Los 28 sonidos

Los 28 están conectados y ya no queda ninguno provisorio de Minecraft en los ataques. Los cinco anteriores siguen igual. Los subtítulos están en las cuatro variantes de español y en inglés. La procedencia quedó en `entregas/3-audio-10.json`, `3-audio-10-mapa.tsv` y `3-intervenciones.json`.

Tres ajustes de tono, porque al subirlo el sonido se adelantaba al golpe:

| Sonido | Antes subía | Ahora | Por qué |
| --- | --- | --- | --- |
| Suelta del arco | 15 % por oleada | 4 % | En la última se oía 3 ticks antes de soltar |
| Aviso de plumas | 12 % | 4 % | Terminaba 4 ticks antes de que salieran |
| Aviso del giro de la danza | tono 0,7 | 0,79 | Ahora dura lo mismo que el aviso: 28 ticks |

## 3. La mezcla

- **Nunca dos frases a la vez.** Cada pelea lleva su turno (`Dialogo.java`). Si una no puede sonar en su momento se pierde, en vez de sonar tarde.
- **Mientras habla, lo demás se aparta** en dos ticks y vuelve de a poco: la música y el ambiente quedan al 35 %, el mundo al 55 % y los golpes que ya ocurrieron al 50 %. No cambia ninguna opción de volumen de la persona, y si tiene las voces en silencio no se aparta nada.
- **Los avisos de daño nunca bajan:** arco, gravedad, plumas, danza, meteoritos, rayo de serafín, brazo del reflejo, tajo, y el de «está vulnerable». Cuáles son está en `Voces.java`, en la última columna.
- **Multijugador:** la voz sale una vez del servidor y cada persona recibe una sola. Quien se reconecta no la oye de nuevo.
- **Al cortar un ataque** (cambio de fase, límite de la fase II, aturdida) se callan su aviso y su frase. Al cancelar la pelea se calla todo.
- **Impactos simultáneos:** cada uno sale con el tono apenas distinto (±5 %), para que doce flechas no suenen como un solo golpe doce veces más fuerte.

| Lo más fuerte que puede sonar, todo junto al oído | Pico |
| --- | --- |
| 12 flechas en el mismo tick | −7,1 dB. Con el tono igual eran −1,1 |
| 5 meteoritos | −4,1 dB. Con el tono igual eran −1,6 |
| Escudo, llamado, voz y 4 bloqueos por segundo | −1,2 dB. Sin apartar, +2,0: saturaba |
| Fase III con serafines y voz | −1,4 dB. Sin apartar, +0,9: saturaba |

## 4. El escudo

Antes era solo luz sumada, y cada shader multiplica esa luz a su manera: MakeUp tapaba a Aelyra y Complementary la borraba. Ahora son marcos dorados macizos y delgados, vidrio casi transparente, y muy poca luz sumada.

- Lo que queda entre la cámara y ella es más fino y casi no tiene vidrio: siempre se la ve.
- El vidrio no escribe profundidad, así que no recorta lo que se dibuja detrás: alas, avisos del piso y destellos.
- El regreso de la energía de los serafines no cambió.

| | Escudo | Golpe que para |
| --- | --- | --- |
| Sin shaders | Bien | Bien |
| BSL 10.1.10 | Bien, dorado como antes pero más fino | Bien |
| Complementary Reimagined 5.10.1 | **Se ve entero.** Antes casi no se notaba | Bien |
| MakeUp 9.6 | **Se ve a Aelyra completa.** Antes la tapaba | Bien. El filo brilla más claro |

## 5. El rayo que no se podía esquivar

**El «1 de cada 500» del informe anterior estaba mal medido:** era un solo golpe entre 504 personas simuladas. Con 40.000 personas por caso, cuatro u ocho juntas y sin lluvia, el mismo código pega a 2 de cada 40.000. En esos golpes sí había salida: la persona simulada eligió mal el rumbo.

Con la reacción de referencia, 0,3 s más 150 ms de conexión, **no apareció ningún rayo imposible** en 640.000 personas. Aun así nada lo impedía, así que se agregó la garantía.

**La regla nueva** (`Salida.java`): antes de disparar, el serafín comprueba que cada persona conserve al menos tres rumbos para salir caminando, contando todo lo que ya está anunciado en el piso. Si alguien quedaría encerrado apunta a otra persona, o espera hasta 12 ticks.

| Prueba, con la regla puesta | Resultado |
| --- | --- |
| Solo serafines, 48.000 personas caminando | 1 golpe. 220.500 rayos, ninguno perdido |
| Serafines con lluvia, 48.000 personas | 0 golpes. 151.500 rayos, ninguno perdido |
| Quien se queda quieto | Recibe lo mismo que antes: 92 a 100 % |

**La dificultad no cambia:** la regla actúa muy pocas veces, y salen los mismos rayos, con el mismo daño y los mismos tiempos.

**Lo que no resuelve:** quien tarda 0,55 s en reaccionar, en grupos de cuatro u ocho y con lluvia y rayos a la vez, recibe un golpe sin salida cerca de 1 vez en 10.000. Era igual antes. No lo causa el rayo sino la lluvia, que para esa reacción ya se esquiva justo. Arreglarlo pediría alargar el aviso de la lluvia, que está aprobado en 26 ticks; no se tocó.

## 6. Qué se comprobó y qué falta

**Comprobado, en máquinas de prueba:**

| Qué | Cómo |
| --- | --- |
| Compila y pasan las 26 pruebas dentro de Minecraft | Una es nueva: cada frase suena una vez con tres personas, una reconexión, los cambios de fase y al cancelar |
| Cinco rondas del santuario en un servidor | Cada persona recibe la presentación una vez, termina antes del primer ataque, y quien vuelve no la oye otra vez |
| **Lo que sale de verdad por el motor de sonido** | Se grabó una pelea a velocidad real, sin saturar: pico de −6,7 dB. Lo que no avisa daño baja a la mitad mientras habla y los avisos no |
| Que la voz sobresalga | Entre 6 y 12 dB por encima de lo demás, en la banda del habla |
| El escudo con tres shaders y sin ellos | Fotos en `aelyra-con-shaders.jpg`. Con el juego congelado apareció que el dorado se iba a morado en el instante del golpe: quedó corregido |
| Los ataques | 13,2 millones de comprobaciones de tiempos, formas y salidas |

**Requiere una prueba manual en el computador de Javier:**

1. **Escucharlo.** Se midió, pero nadie lo oyó. Sobre todo si las voces se entienden con música y con audífonos.
2. Si «Seraphim, to my side!» se distingue del escudo que se cierra al mismo tiempo.
3. Mover el control **Voz** y el de **Criaturas hostiles**, y activar los subtítulos en español y en inglés.
4. Dos personas reales, a distintas distancias, con una que se desconecte mientras Aelyra habla.
5. Cancelar con `/moonlight aelyra fin` a mitad de una frase: tiene que callarse.
6. FPS con tarjeta gráfica, y Windows.

**El video** se graba en cámara lenta y sin sonido. Su pista se armó después con lo que el juego anotó y las mismas reglas de volumen y distancia (`herramientas/mezcla_video.py`): los tiempos son los del juego, pero no es una grabación directa. La directa es `aelyra-audio-real.mp3`: lo que salió del motor de Minecraft a velocidad normal, con la música y todo lo demás.

## 7. Problemas pendientes

- **Derechos de las voces.** Son de VoiceCaster, de OpenAI Sound, y el paquete viene sin licencia adjunta. Hay que revisar que se puedan redistribuir **antes de publicar**. Lo mismo falta con el «ARISE» de ElevenLabs.
- La fase III sigue con tajo y lluvia desde el 50 % de vida.
- Con MakeUp, los avisos del piso siguen saliendo blancos en todos los ataques.
- Con BSL, el reflejo brilla tanto que la skin apenas se distingue.
- Los sonidos y las voces suman 0,8 MB al JAR: queda en 5,3 MB.

## 8. Tareas para ChatGPT

| Qué | Detalle |
| --- | --- |
| Licencia de las voces y los efectos | Un texto que diga de dónde salieron y que se pueden redistribuir en un mod público |
| Escuchar el video | Decir si alguna mezcla no quedó como la pensó, sobre todo el escudo con la voz y la carga del serafín, que es el aviso más suave (−25 LUFS) |
| Caída de cuatro y de seis alas | Usan la de la fase I |
| Serafín: cargar, disparar, morir y volver | Solo trae `REPOSO`. Tiempos: carga 30 ticks, dispara 4, vuelve 44 |
| La luna del pecho del reflejo | De lejos parece una sonrisa |
| Cuatro clips hechos aquí | `LLUVIA_LUNAR` y `GRAVEDAD` en `Aelyra-I`, `ATURDIDA` en `Aelyra-II`, `LLUVIA_LUNAR` en `Aelyra-III` |
| Diseño de la fase III | Ataques, tiempos y qué se ve. Aquí no se empezó nada de eso |

No se modificó ningún esqueleto, modelo ni textura.
