# Fase III: puntos de integración y arte pendiente

Definitivos desde aelyra.14. Base: rama `feat/aelyra-fase3`. Los ticks cuentan desde el inicio de la acción; 20 son un segundo. **No cambiar un tiempo sin avisar a los tres.**

## 1. Animaciones · segundo ChatGPT

Van en `aelyra_iii.json`, con el nombre exacto. Al llegar con la duración aprobada se usan solas.

| Clip | Duración | Ticks que tienen que calzar | Estirado hoy desde |
| --- | --- | --- | --- |
| `JUICIO` | 190 | 0 empieza · 90 tensión máxima · **110 descarga** · 140 se apaga · 190 reposo | 130 |
| `PRISION` | 160 | 0 levanta la mano · 22 tensión · **30 cierra** · **136 abre** · 160 reposo | 92 |
| `ORBITAS` | 270 | 0 a 60 va al centro · **60 suelta** · **120 a 140 hacia adentro** · **190 a 210 hacia afuera** · 230 se detienen · 270 reposo | 160 |

- El primer y el último cuadro son los de `REPOSO`. Se revisa en cada subida.
- El desplazamiento al centro lo hace el juego: el clip no se traslada.
- En `ORBITAS` hoy el clip suelta en su 128. Con el contrato, los cuerpos **parten en el 60** y **se detienen en el 230**.
- Al entregar, quitar el nombre de `provisional` en `comprobar.cjs` y su línea en `Coreografia`.
- Hacer el parche sobre `feat/aelyra-fase3`. Arte 06 y 07 ya están.

## 2. Modelo del cerrojo · segundo ChatGPT

| Tema | Dato |
| --- | --- |
| Reemplaza | El método `cerrojo` de `DibujoCerrojo` |
| Tamaño | 0,8 × 1,6 bloques: es lo que recibe los golpes |
| Origen | En el piso, al centro. Mira hacia afuera de la jaula |
| Estados | 0, 1, 2 y 3 golpes, en `jaula().golpes()`. Con 3 se abre |
| Momentos | Aparece en 0, tenue. Se puede golpear del 30 al 135. Al abrirse quedan 16 ticks para que termine de caer |

## 3. Efectos · ChatGPT principal

| Qué | Dónde se cambia | De dónde salen las medidas |
| --- | --- | --- |
| Sombras seguras, luz y estrella | `FaseTres.juicio` | `Juicio.sombras(cual)`: lugar, rumbo, ancho y largo de las doce |
| Cuerpos celestes | `FaseTres.esfera` | `Astros.cuerpo(anillo, cual, t, fase)`. Radio 2,4, exacto |
| Órbita de ahora y la que sigue | `FaseTres.orbitas` | `Astros.radio` y `Astros.sigue`, que da −1 si todavía no se anuncia |
| Barras, abertura y estallido | `DibujoCerrojo.render` | `Prision.abertura` y `Prision.pasa`: donde diga que se pasa, no puede haber barra |

- `t` lleva la fracción del cuadro: los cuerpos se mueven parejos a cualquier cantidad de FPS.
- **No escribir ninguna medida a mano.** Si el dibujo y la regla se separan, se pierde lo que se comprobó.
- Avisos del piso con `Trazos.AVISO`. Lo emisivo sale blanco en MakeUp.
- Las posiciones de las manos y el pecho, para efectos que salgan de ella, son los huesos `energia_der`, `energia_izq` y `energia_pecho`. Leerlos ya posados, no del CSV.

## 4. Sonidos · ChatGPT principal

Los 15 ya están registrados, con subtítulos en español e inglés. **Para reemplazar uno:** dejar el `.ogg` con ese nombre en `sounds/`, borrar su línea de `PROVISIONAL` en `herramientas/recursos.py` y correr ese archivo.

| Evento | Tick | Sale de | Largo máximo | Suena hoy con |
| --- | --- | --- | --- | --- |
| `aelyra_juicio_aviso` | 0 | Aelyra | 90 | `altar_carga` |
| `aelyra_juicio_ultimo` | 90 | Aelyra | 20 | `luna_fija` |
| `aelyra_juicio_luz` | 110 | Aelyra | 60 | `luna_haz` |
| `aelyra_prision_aviso` | 0 | Cada jaula | 30 | `luna_carga` |
| `aelyra_prision_cierra` | 30 | Cada jaula | 30 | `altar_cierre` |
| `aelyra_prision_gira` | 30, 70 y 110 | Cada jaula | 40, que se repita sin corte | `aelyra_gravedad_tira` |
| `aelyra_prision_golpe` | Cada golpe, más agudo | Cerrojo | 12 | `aelyra_amparo_golpe` |
| `aelyra_prision_abre` | Al salir alguien o abrirla | Cerrojo | 30 | `fractura` |
| `aelyra_prision_estalla` | 136 | Cada jaula cerrada | 40 | `aelyra_gravedad_golpe` |
| `aelyra_orbitas_aviso` | 0 | Aelyra | 60 | `aelyra_gravedad` |
| `aelyra_orbitas_parte` | 60 | Aelyra | 30 | `aelyra_plumas_salen` |
| `aelyra_orbitas_gira` | 60, 100, 140, 180 | Aelyra | 40, que se repita sin corte | `aelyra_gravedad_tira` |
| `aelyra_orbitas_cambia` | 90 y 160 | Aelyra | 30 | `luna_fija` |
| `aelyra_orbitas_golpe` | Al pegar | La persona | 20 | `aelyra_meteorito_golpe` |
| `aelyra_orbitas_termina` | 230 | Aelyra | 40 | `aelyra_energia` |

Si se interrumpe el ataque, los que avisan y los que giran se cortan.

## 5. Arte pendiente

| Quién | Qué |
| --- | --- |
| Segundo ChatGPT | Los tres clips con los tiempos aprobados · anclajes regenerados · modelo del cerrojo con sus tres golpes · solapes del modelo |
| ChatGPT principal | Efectos de los tres ataques · modelos de los cuerpos celestes · 15 sonidos · entrada cinematográfica en 60 ticks · ambiente con shaders · derechos de voces y sonidos |

**Sin los derechos no se publica.**
