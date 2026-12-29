# Hito 4: la fase III, programada

Rama `feat/aelyra-fase3`, versión 1.0.0-beta.15-aelyra.14. Sale de aelyra.13, que queda intacta. No se tocó `main` ni se publicó nada. La presentación sigue en 60 ticks.

**Los tres ataques funcionan enteros, con las cinco decisiones y los tiempos aprobados.** Este informe es de aelyra.14, con dibujos y sonidos provisionales. Los definitivos llegaron en aelyra.15: `integracion-hito4.md`.

## 1. Qué hace el juego

| | Juicio | Prisión | Órbita |
| --- | --- | --- | --- |
| Total | 190 | 160 | 270 |
| Daño | 22, una vez | 12, una vez | 10, cada 20 ticks como mucho |
| Escudo | No sirve | No sirve | Sirve |
| Reglas | `Juicio` | `Prision` | `Astros` |

- **Reparto,** en `Reparto`: uno o dos básicos entre dos especiales, los tres antes de repetir uno, y el mismo no vuelve hasta 500 ticks después de terminar. Nunca empieza uno con algo todavía cayendo.
- **Limpieza:** al cambiar de fase, morir ella, perder o lanzar otra cosa, las jaulas se borran en ese mismo tick. Los cuerpos y las sombras salen solo del tick del ataque: si el ataque ya no está, no existen.
- **Geometría única:** el servidor, el dibujo y la simulación llaman a la misma cuenta. No hay medidas repetidas.

## 2. Lo que se ajustó al programarlo

Nada de esto cambia tiempos, daño ni medidas aprobadas.

| Qué | Por qué |
| --- | --- |
| **La luz del Juicio viene de donde a nadie le quede lejos una sombra.** Sigue siendo una de las cuatro direcciones, y sale al azar entre las que sirven | En el peor rincón sobraba un tick. Una persona sola ahora camina 15,9 bloques como mucho, y no 19,5 |
| **Cada persona se juzga con lo que veía en su pantalla,** hasta medio segundo de atraso | Con mala conexión, la luz quemaba a quien ya estaba a la sombra. Más de medio segundo no se perdona: si no, convendría tener mala conexión |
| **La jaula respeta el turno** | Con dos personas le habría tocado siempre a la misma. Lo encontró una prueba nueva |
| Quien ya va pasando entre las barras termina de pasar | Si la abertura avanzaba justo entonces, la tiraba de vuelta hacia adentro |
| Si alguien se desconecta adentro, deja de estar preso. Al volver no queda encerrado | La jaula se abre sola cuando no queda nadie |

**Un detalle del contrato:** «siempre queda alguien libre» vale si las personas están separadas. Dos muy juntas pueden quedar en la misma jaula sin nadie afuera. Igual salen solas por la abertura, y que una salga no suelta a la otra.

## 3. Casos extremos del Juicio

Ticks que le **sobran** a quien está en el peor lugar y solo camina. Rodea pilares, obeliscos y gradas.

| Reacción | 1 persona | 2 | 4 | 8 |
| --- | --- | --- | --- | --- |
| 0,30 s | 30 | 28 | 28 | 23 |
| 0,55 s | 25 | 23 | 23 | 18 |
| 0,75 s | 21 | 19 | 19 | 14 |

- Es igual con 0, 150, 300 y 500 ms de conexión. Con 800 ms sobran seis ticks menos.
- **Lo peor que puede pasar:** gente en todos los rincones malos a la vez, y 0,75 s de reacción. Sobran 4 ticks.
- Salió de 40.000 grupos al azar por cada tamaño, sobre el plano real.

## 4. Simulaciones

La tabla completa está en `fase3/resultados.txt`. Una versión corta corre en cada subida y la detiene si algún lugar queda sin refugio o si el reparto rompe una regla.

| Prisión, adentro | 0,45 s | 0,70 s | 0,90 s |
| --- | --- | --- | --- |
| Espera en el borde | 100 % | 100 % | 99,1 % |
| Calcula por dónde salir antes | 97 % | 91 % | 87 % |
| Corre detrás de la abertura | 59 % | 59 % | 59 % |

| Órbita | Recibe algún golpe |
| --- | --- |
| Esquiva | Hasta 0,1 % |
| Esquiva sin separarse de ella | 9 % |
| Camina sin mirar | 75 % |
| Se queda quieta | 99 % |

## 5. Pruebas dentro de Minecraft

**Pasan las 31 pruebas,** cinco de ellas nuevas, y las cinco rondas del santuario.

| Prueba | Qué comprueba |
| --- | --- |
| Juicio | A 10 cm adentro del borde no quema y a 10 cm afuera sí. Volar no lo evita, el escudo tampoco. Cae en el tick 110. Salir de la sombra a mitad de la luz quema. Con 500 ms de conexión se respeta lo que se veía. Interrumpido no quema |
| Órbita | Doce personas, cuatro veces: cada golpe llega en el tick exacto en que un cuerpo las toca, y ninguno más. Ni por encima ni en el borde tranquilo |
| Prisión, dos personas | Un golpe en el tick 136. Tres golpes con la mano la abren; los de adentro, los muy seguidos y los de antes de cerrarse no cuentan. Salir sola. El turno. Mala conexión. Interrumpirla |
| Prisión, cinco personas | Cuatro jaulas y una libre. Dos juntas comparten una, y sale una sin soltar a la otra. Desconectarse adentro. Llegar tarde. Junto a un muro se corre, y rodeada no se usa |
| Red | Los datos de la jaula llegan iguales |
| Santuario | Dieciséis ataques seguidos en la arena real: reparto, enfriamiento, sin jaulas olvidadas, y ella llega al centro |

### Con un servidor y un juego separados

`herramientas/probar_red.sh` abre un servidor y un Minecraft aparte, y les pone una conexión lenta. La persona camina con las teclas de verdad.

| Qué hace | 0 ms | 300 ms |
| --- | --- | --- |
| Pisa la sombra poco antes de que caiga la luz | No la toca | No la toca |
| Llega tarde | La quema | La quema |
| Sale del círculo dos ticks antes de que se cierre | Libre | Libre |
| Empuja las barras | La detienen a 2,600 bloques, lo exacto | Igual |
| Sale cuando le pasa la abertura | Sin daño | Sin daño |
| Se queda adentro | Un golpe, en el tick 136 | Un golpe, en su tick 136 |
| Quieta en las órbitas, dos veces | Los ticks en que la tocan en su pantalla son **los mismos** en que le pegan | **Los mismos** |

### Con shaders

Fotos con Complementary, BSL y MakeUp, y sin ninguno. Los tres ataques se leen en los cuatro casos: las sombras con sus lunas, la abertura de la jaula, el borde de cada cuerpo y la órbita que sigue. En MakeUp la luz del Juicio sale blanca, pero por debajo de las sombras: no las tapa.

**No se midieron los FPS** en un computador normal: la máquina de pruebas no tiene tarjeta gráfica.

**Falta:** dos personas de verdad en computadores distintos. Con dos se probó en el servidor y en el video, donde la segunda no la mueve nadie.

## 6. Arte 07

| Qué | Cómo quedó |
| --- | --- |
| Parche acumulativo | **No se aplicó** |
| `Solo-07-desde-Arte06.patch` | Aplicado. Se comprobó antes que solo agrega los tres clips: el modelo, las texturas y los otros seis clips son idénticos |
| Reproducción | Sigue siendo el JSON con `ModeloAelyra` y `Esqueleto`. `LuzEterna.java` no se usó |
| Tiempos provisionales | El contrato no cambió. Una clase, `Coreografia`, estira cada tramo para que la descarga, el cierre y el giro caigan en su tick |

**Cuando lleguen los definitivos** no hay que tocar código: un clip que ya dura 190, 160 o 270 se usa tal cual. Las revisiones aceptan solo la duración provisional o la aprobada.

## 7. Qué era provisional en aelyra.14

- **Dibujos:** `FaseTres` (Juicio y órbitas) y `DibujoCerrojo` (jaula y cerrojo). Son figuras simples hechas en código, sin texturas. Las sombras seguras llevan **lunas** y el piso que quema lleva **soles**: se distinguen sin color.
- **Sonidos:** los 15 eventos ya existen y suenan en su momento, con archivos de otros sonidos del mod.
- **Animaciones:** las del Arte 07, estiradas.

## 8. Para probarlos

`/moonlight aelyra fase 3` y después `/moonlight aelyra ataque juicio`, `prision` u `orbitas`. Dentro del santuario usan la arena completa. En la arena del Mar de la Luna, que es chica, ella sola usa nada más que la prisión.
