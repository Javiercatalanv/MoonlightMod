# Integración de la entrega artística v4.3

Rama `feat/aelyra-fase2`, versión 1.0.0-beta.15-aelyra.10. Parte de `feat/aelyra-fase1` (`00b6b60`). Los ataques están en `hito3.md` y las reglas en `contrato.md`.

## 1. Qué se integró

| De la entrega | En el juego |
| --- | --- |
| Cuerpos I, II y III, con sus reposos y transformaciones | Los tres. Geometría, pivotes, texturas y reposos sin tocar |
| Siete ataques animados de la fase II | Seis llevados a los tiempos del contrato. `REFLEJO_LUNAR` ya duraba lo mismo y quedó igual. `GRAVEDAD` es solo de la fase I |
| Arco del plenilunio, cuerda y flecha | Sí. La cuerda se estira y la flecha está puesta mientras tensa |
| Dagas Flujo y Reflujo | Sí, con estela desde la punta real |
| Serafín Lunar | Sí, con su mecánica |
| Reflejo Lunar | Sí, con la skin de cada persona por dentro del agua |
| Diez atlas de efectos | Nueve. El de meteorito no: era un dibujo plano y pasó a ser una roca con volumen |

## 2. Lo que hubo que hacer distinto

- **Los golpes no se movieron.** Los clips del estudio tenían otros tiempos; se conservaron sus poses y se cambió cuándo ocurre cada una. `ataques.py` lee los ticks de `Accion.java`, y si un clip no dura lo del contrato el juego no abre.
- **Clips que no venían y se hicieron aquí,** para que ChatGPT los revise: el arco en la lluvia de la fase I, la gravedad con dos alas, `ATURDIDA`, y la lluvia de la fase III. El tajo, el cambio y la caída de las fases II y III son los de la fase I, que calzan hueso por hueso.
- **El atlas del arco** es el de `Arco-Tension.png`. Es idéntico al del arco, con los píxeles de la flecha montada agregados.
- **La fase III** solo aporta su cuerpo y su transformación. Sigue con el tajo y la lluvia.
- **Los meteoritos** reutilizan la malla de los cometas del mod, con las texturas llevadas a los colores del estudio (`fuego.py`). No tocan ningún bloque.

### Los serafines, según lo que aprobó Javier

- **El límite del 62,5 % se nota.** Al llegar, un escudo de placas doradas se cierra alrededor de Aelyra, la barra de vida pasa a dorado y un mensaje lo explica. Cada golpe que para lo enciende entero, suelta una onda y suena distinto. Dura los 2 segundos del aviso y se abre cuando llegan los serafines.
- **En esos 2 segundos nada la hiere.** Antes la vida quedaba detenida sin mostrar por qué. Pegarle cuenta igual como participar en la pelea.
- **Al pasar a la fase III, los serafines se deshacen.** Cada pieza de su cuerpo que desaparece sale como un cristal que viaja hasta el pecho de Aelyra mientras ella se transforma. Dura 44 ticks, 2,2 segundos, y termina con una onda. En ese rato no disparan ni reciben golpes, y ella no queda vulnerable.

## 3. Lo que se pidió comprobar

| Punto | Resultado |
| --- | --- |
| Esqueletos entre fases | 168 grupos en común de I a II y 210 de II a III, con igual padre y pivote. Se revisa en cada compilación |
| Transiciones sin saltos | El cuerpo cambia en el tick 16 de 40, donde los dos coinciden. Al empezar cualquier acción la pose se mezcla en 5 ticks, así que ya no salta desde el reposo |
| Alas sin recortes | Se dibujan mientras cualquier parte pueda verse: 6,25 bloques a cada lado y 8,25 hacia arriba. No cambia dónde se le pega |
| Armas en las manos | Revisado de frente, de lado y de espalda, y en el tajo desde cuatro rumbos |
| Arco | La mano queda a menos de 0,1 píxeles de la muesca. Los dos tramos de cuerda se juntan ahí en todo el clip |
| Estelas de las dagas | Se calculan con la posición de la guarda y de la punta cada tercio de tick, y se borran al cambiar de acción, de fase o de lugar |
| Shaders | Sección 5 |

## 4. Rendimiento

Medido dentro del juego, en la máquina de pruebas de GitHub, que no tiene tarjeta gráfica. **Sirve para comparar, no para saber los FPS:** eso falta verlo en un computador normal.

**En el juego de cada persona,** lo que tarda el procesador en preparar cada cuadro. A 60 FPS hay 16,7 ms por cuadro.

| Qué se dibuja | Vértices | La mitad de las veces, menos de | 9 de cada 10, menos de |
| --- | --- | --- | --- |
| Aelyra fase II, quieta | 37.024 | 0,35 ms | 0,57 ms |
| Aelyra fase III, quieta | 44.880 | 0,46 ms | 0,49 ms |
| Plumas | 44.544 | 0,52 ms | 0,77 ms |
| Meteoritos | 48.780 | 0,60 ms | 0,95 ms |
| Lluvia, el peor caso | 64.608 | 1,14 ms | 1,55 ms |
| Un serafín con su hilo de luz | 4.400 | 0,05 ms | 0,07 ms |
| Un reflejo | 492 | 0,01 ms | 0,02 ms |

Con la lluvia y cinco serafines a la vez son cerca de 1,4 ms. La pose se calcula una sola vez y sirve para el cuerpo, el brillo y las estelas.

**En el servidor,** el tick entero. Hay 50 ms disponibles.

| Situación, con cinco personas de prueba | Por tick |
| --- | --- |
| Sin pelea | 0,64 ms |
| Aelyra y cuatro reflejos | 0,42 ms |
| Aelyra y cinco serafines | 0,52 ms |

La pelea no se nota: la diferencia entre las tres es ruido. En la ronda al azar del santuario, con ocho personas de prueba y 8.400 a 10.000 ticks de pelea, el promedio fue de 0,9 a 1,1 ms.

**Descarga:** el JAR pasa de 2,5 a 4,3 MB.

## 5. Con shaders

Probado con Sodium 0.8.15 e Iris 1.8.14, y también sin nada.

| Paquete | Resultado |
| --- | --- |
| Sin shaders | Bien |
| BSL 10.1.10 | Bien. Los destellos de los serafines, muy de cerca, quedan casi blancos, y el reflejo brilla tanto que la skin apenas se distingue |
| Complementary Reimagined 5.10.1 | Bien |
| MakeUp 9.6 | Bien. **Los avisos del piso salen blancos** en todos los ataques, como ya pasaba: se distinguen por su forma |

- **El cuerpo oscuro con BSL y Complementary quedó resuelto:** Aelyra y los serafines nunca se dibujan con menos de 9 de luz. No se tocó ninguna textura.
- **El escudo del límite:** con BSL se ve dorado y claro. Con Complementary queda tenue y se nota sobre todo al recibir un golpe. Con MakeUp brilla casi blanco y tapa a Aelyra esos 2 segundos. La barra dorada y el mensaje se ven igual con todos.
- **El regreso de la luz** se ve bien con los tres.
- Photon se instaló, pero en la máquina de pruebas se ve igual que sin shaders. No cuenta como probado.

## 6. Dónde va cada sonido

**Ya están todos los definitivos:** ver `integracion-audio.md`. Lo que sigue es cómo quedó repartido.

Todo pasa por `Voces.java`: **una línea por sonido**. Hoy son sonidos de Minecraft, provisorios. Cuando llegue el ZIP se registran en `Sonidos.java` y se cambia solo esa línea. Los cinco que ya entregó ChatGPT siguen igual.

| Momento | Nombre reservado | Cuándo suena |
| --- | --- | --- |
| `LLUVIA_TENSA` | `aelyra_lluvia_tensa` | Empieza a tensar el arco |
| `LLUVIA_SUELTA` | `aelyra_lluvia` | Cada oleada, cuatro veces: el tono sube |
| `LLUVIA_GOLPE` | `aelyra_lluvia_golpe` | Cada flecha que cae. Suenan hasta 12 juntas: corto y suave |
| `GRAVEDAD_AVISA` | `aelyra_gravedad` | Tick 0 |
| `GRAVEDAD_TIRA` | `aelyra_gravedad_tira` | Tick 30, empieza a atraer. Dura 2 segundos |
| `GRAVEDAD_GOLPE` | `aelyra_gravedad_golpe` | Tick 70, estalla |
| `PLUMAS_AVISA` | `aelyra_plumas` | Cada abanico, tres veces |
| `PLUMAS_SALE` | `aelyra_plumas_salen` | Salen las doce plumas, 1,1 segundos después |
| `DANZA_AVISA` | `aelyra_danza` | Cada corte y el giro, más grave en el giro |
| `DANZA_CORTA` | `aelyra_danza_corte` | Cruza |
| `DANZA_GIRA` | `aelyra_danza_giro` | La vuelta final |
| `METEORITOS_AVISA` | `aelyra_descend` | La voz: «DESCEND». Tick 0, y caen en el 50 |
| `METEORITO_CAE` | `aelyra_meteorito_golpe` | Cada impacto, cinco juntos |
| `SERAFINES_AVISA` | `aelyra_serafines` | Empieza a llamarlos |
| `SERAFINES_LLEGAN` | `aelyra_serafines_llegan` | Aparecen, 2 segundos después |
| `AMPARO_EMPIEZA` | `aelyra_amparo` | **Nuevo.** Llegó al 62,5 % en la fase II y se cierra el escudo. Suena junto con `SERAFINES_AVISA` |
| `AMPARO_PARA` | `aelyra_amparo_golpe` | **Nuevo.** El escudo para un golpe. Se repite hasta 4 veces por segundo: corto |
| `SERAFINES_VUELVEN` | `serafines_vuelven` | **Nuevo.** Pasa a la fase III con serafines vivos y empiezan a deshacerse |
| `ENERGIA_LLEGA` | `aelyra_energia` | **Nuevo.** Le llega lo último de su luz, 2,2 segundos después |
| `SERAFIN_CARGA` | `serafin_carga` | El núcleo se carga por 1,5 segundos |
| `SERAFIN_DISPARA` | `serafin_rayo` | El rayo |
| `SERAFIN_CAE` | `serafin_cae` | Muere uno |
| `ATURDIDA` | `aelyra_vulnerable` | Ella queda vulnerable. Que se note: es el premio |
| `REFLEJO_AVISA` | `aelyra_reflejo` | Aparecen los charcos |
| `REFLEJO_SURGE` | `reflejo_surge` | Cada copia sale del agua |
| `REFLEJO_LEVANTA` | `reflejo_levanta` | Levanta el brazo, 0,7 segundos antes de pegar |
| `REFLEJO_PEGA` | `reflejo_golpe` | Pega |
| `REFLEJO_DESHACE` | `reflejo_deshace` | Se vuelve agua |

Son 28, cuatro de ellos nuevos en esta versión. Si los 28 traen otros nombres no importa: se conectan por el momento. OGG mono a 44,1 kHz, con su origen anotado.

## 7. Problemas pendientes

- **No se probó con dos personas reales,** ni en Windows, ni con una tarjeta gráfica. Los FPS no están medidos.
- **Los sonidos ya son los definitivos.** Falta que alguien los escuche.
- **La fase III sigue vacía** desde el 50 % de vida: tajo y lluvia.
- **El rayo que no se podía prever está resuelto,** y estaba mal medido. `integracion-audio.md`, sección 5.
- **La danza cruza hasta 14 bloques.** Si alguien está más lejos, el corte no lo alcanza. Contra un pilar o el borde se detiene antes.
- **Un serafín puede quedar detrás de un pilar.** Ahí su rayo se corta en la piedra y no pega.

## 8. Lo que falta de ChatGPT

| Qué | Para qué |
| --- | --- |
| Los sonidos y la voz | La tabla de la sección 6 |
| Revisar cuatro clips hechos aquí | `LLUVIA_LUNAR` y `GRAVEDAD` en `Aelyra-I.bbmodel`, `ATURDIDA` en `Aelyra-II.bbmodel` y `LLUVIA_LUNAR` en `Aelyra-III.bbmodel`. Se pueden rehacer con la misma duración |
| Caída de cuatro y de seis alas | Usan la de la fase I, y las alas nuevas no caen |
| Animación del serafín al cargar, disparar, morir y volver a ella | Solo trae `REPOSO`. Hoy se carga con luz, al morir se achica y al volver se deshace pieza por pieza |
| La luna del pecho del reflejo | De frente y de lejos **parece una sonrisa.** Girarla o cambiarla |
| Reflejo de espaldas y de costado mientras corre | Revisar cómo se ve sobre skins claras y oscuras |
| Ataques de la fase III | Cuando se propongan. Las energías de las manos ya están en el modelo |

## 9. Volver a exportar

```sh
python3 arte/aelyra/fases/ataques.py        # los clips de ataque, con los tiempos de Accion.java
node arte/aelyra/fases/exportar.cjs         # de los .bbmodel al juego
node arte/aelyra/fases/comprobar.cjs        # tiempos, esqueletos, cuerda y brazos
```

`ataques.py` reescribe los clips que genera. Si ChatGPT entrega uno hecho a mano, se saca de la lista al final de ese archivo.
