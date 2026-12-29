# Integración de la entrega artística v4.3

Rama `feat/aelyra-fase2`, versión 1.0.0-beta.15-aelyra.9. Parte de `feat/aelyra-fase1` (`00b6b60`). Los ataques están en `hito3.md` y las reglas en `contrato.md`.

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

@RENDIMIENTO@

## 5. Con shaders

@SHADERS@

## 6. Dónde va cada sonido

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
| `SERAFIN_CARGA` | `serafin_carga` | El núcleo se carga por 1,5 segundos |
| `SERAFIN_DISPARA` | `serafin_rayo` | El rayo |
| `SERAFIN_CAE` | `serafin_cae` | Muere uno |
| `ATURDIDA` | `aelyra_vulnerable` | Ella queda vulnerable. Que se note: es el premio |
| `REFLEJO_AVISA` | `aelyra_reflejo` | Aparecen los charcos |
| `REFLEJO_SURGE` | `reflejo_surge` | Cada copia sale del agua |
| `REFLEJO_LEVANTA` | `reflejo_levanta` | Levanta el brazo, 0,7 segundos antes de pegar |
| `REFLEJO_PEGA` | `reflejo_golpe` | Pega |
| `REFLEJO_DESHACE` | `reflejo_deshace` | Se vuelve agua |

Son 24. Si los 28 traen otros nombres no importa: se conectan por el momento. OGG mono a 44,1 kHz, con su origen anotado.

## 7. Problemas pendientes

@PENDIENTES@

## 8. Lo que falta de ChatGPT

@FALTA@

## 9. Volver a exportar

```sh
python3 arte/aelyra/fases/ataques.py        # los clips de ataque, con los tiempos de Accion.java
node arte/aelyra/fases/exportar.cjs         # de los .bbmodel al juego
node arte/aelyra/fases/comprobar.cjs        # tiempos, esqueletos, cuerda y brazos
```

`ataques.py` reescribe los clips que genera. Si ChatGPT entrega uno hecho a mano, se saca de la lista al final de ese archivo.
