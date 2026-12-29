# Fase III: puntos de integración

**Todo el arte llegó y está unido desde aelyra.15.** Lo que pasó al unirlo está en `integracion-hito4.md`. Esto queda como referencia de tiempos y lugares. Base: rama `feat/aelyra-hito4-integracion`. Los ticks cuentan desde el inicio de la acción; 20 son un segundo. **No cambiar un tiempo sin avisar a los tres.**

## 1. Animaciones · segundo ChatGPT

Van en `aelyra_iii.json`, con el nombre exacto.

| Clip | Duración | Ticks que tienen que calzar |
| --- | --- | --- |
| `JUICIO` | 190 | 0 empieza · 90 tensión máxima · **110 descarga** · 140 se apaga · 190 reposo |
| `PRISION` | 160 | 0 levanta la mano · 22 tensión · **30 cierra** · **136 abre** · 160 reposo |
| `ORBITAS` | 270 | 0 a 60 va al centro · **60 suelta** · **120 a 140 hacia adentro** · **190 a 210 hacia afuera** · 230 se detienen · 270 reposo |

- El primer y el último cuadro son los de `REPOSO`. Se revisa en cada subida.
- El desplazamiento al centro lo hace el juego: el clip no se traslada.
- En `ORBITAS` los cuerpos **parten en el 60** y **se detienen en el 230**.

## 2. Modelo del cerrojo · segundo ChatGPT

| Tema | Dato |
| --- | --- |
| Dónde se dibuja | `DibujoCerrojo`, con tres modelos según los golpes |
| Tamaño | 0,8 × 1,6 bloques: es lo que recibe los golpes |
| Origen | En el piso, al centro. Mira hacia afuera de la jaula |
| Estados | 0, 1, 2 y 3 golpes, en `jaula().golpes()`. Con 3 se abre |
| Momentos | Aparece en 0, tenue. Se puede golpear del 30 al 135. Al abrirse quedan 16 ticks para que termine de caer |

## 3. Efectos · ChatGPT principal

| Qué | Dónde se cambia | De dónde salen las medidas |
| --- | --- | --- |
| Sombras seguras, luz y estrella | `FaseTres.juicio` y `SenalesIII` | `Juicio.sombras(cual)`: lugar, rumbo, ancho y largo de las doce |
| Cuerpos celestes | `FaseTres` y `ModeloCeleste`, con tres modelos | `Astros.cuerpo(anillo, cual, t, fase)`. Radio 2,4, exacto |
| Órbita de ahora y la que sigue | `FaseTres.orbitas` | `Astros.radio` y `Astros.sigue`, que da −1 si todavía no se anuncia |
| Barras, abertura y estallido | `DibujoCerrojo.render` | `Prision.abertura` y `Prision.pasa`: donde diga que se pasa, no puede haber barra |

- `t` lleva la fracción del cuadro: los cuerpos se mueven parejos a cualquier cantidad de FPS.
- **No escribir ninguna medida a mano.** Si el dibujo y la regla se separan, se pierde lo que se comprobó.
- Avisos del piso con `Trazos.AVISO`. Lo emisivo sale blanco en MakeUp.
- Las posiciones de las manos y el pecho, para efectos que salgan de ella, son los huesos `energia_der`, `energia_izq` y `energia_pecho`. Leerlos ya posados, no del CSV.

## 4. Sonidos · ChatGPT principal

Los 15 ya están registrados, con subtítulos en español e inglés. **Para reemplazar uno:** dejar el `.ogg` con ese nombre en `sounds/` y correr `herramientas/recursos.py`.

| Evento | Tick | Sale de | Largo máximo |
| --- | --- | --- | --- |
| `aelyra_juicio_aviso` | 0 | Aelyra | 90 |
| `aelyra_juicio_ultimo` | 90 | Aelyra | 20 |
| `aelyra_juicio_luz` | 110 | Aelyra | 60 |
| `aelyra_prision_aviso` | 0 | Cada jaula | 30 |
| `aelyra_prision_cierra` | 30 | Cada jaula | 30 |
| `aelyra_prision_gira` | 30, 70 y 110 | Cada jaula | 40, que se repita sin corte |
| `aelyra_prision_golpe` | Cada golpe, más agudo | Cerrojo | 12 |
| `aelyra_prision_abre` | Al salir alguien o abrirla | Cerrojo | 30 |
| `aelyra_prision_estalla` | 136 | Cada jaula cerrada | 40 |
| `aelyra_orbitas_aviso` | 0 | Aelyra | 60 |
| `aelyra_orbitas_parte` | 60 | Aelyra | 30 |
| `aelyra_orbitas_gira` | 60, 100, 140, 180 | Aelyra | 40, que se repita sin corte |
| `aelyra_orbitas_cambia` | 90 y 160 | Aelyra | 30 |
| `aelyra_orbitas_golpe` | Al pegar | La persona | 20 |
| `aelyra_orbitas_termina` | 230 | Aelyra | 40 |

Si se interrumpe el ataque, los que avisan y los que giran se cortan.

## 5. Pendiente

**Los derechos de voces y sonidos.** Sin eso no se publica.
