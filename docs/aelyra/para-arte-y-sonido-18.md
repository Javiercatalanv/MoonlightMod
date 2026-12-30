# Indicaciones para arte y sonido, desde la aelyra.18

Base: rama `feat/aelyra-18`. Entregar solo archivos nuevos o cambiados, no el acumulado.

## Arte

| Qué | Medidas | Por qué |
| --- | --- | --- |
| **Ícono del oro divino** | `textures/item/lingote_divino.png`, 16 × 16, bordes sin semitransparencia | El actual lo dibujé yo y es provisional |
| Fondo de las ranuras | 176 × 166. Halo en (98, 18) y alas en (98, 40), casillas de 16 | Hoy es un panel azul liso con borde dorado, dibujado por código |
| Botón del inventario | 12 × 12, normal y señalado | Hoy muestra las alas achicadas |
| Alas al nadar | Un clip `NADO` | Uso el final de `CIERRE`, y quedan levantadas sobre la espalda |
| Hombreras | Integrar en el modelo de la pechera lo que hoy hago por código | Alto × 1,11 en las placas 08 a 13 y 21 a 26. Agachado, todas las de 08 a 31 suben 0,25 y se adelantan 0,96 |

**Al hacer una textura `_brillo`:** donde es transparente, el color tiene que ser negro. El juego suma ese color como luz aunque el alfa sea 0. Pasó en las dos del estanque, que ya están corregidas en la rama: no volver a entregar las antiguas.

## Sonido

| Qué | Detalle |
| --- | --- |
| Escuchar el cierre | `aliento`, `suspiro`, `repliegue` y `desvanecer` suenan a 3 bloques de cada persona, con las fuerzas de `eventos.json` |
| Ponerse las alas | Uso el sonido de los élitros de Minecraft, un poco más agudo |
| «Descansen» | Sigue en texto |
| Derechos | Lista de cada voz y efecto con su licencia |
