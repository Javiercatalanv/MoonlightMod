# Instrucciones para Gemini: el arte de MoonLight

Te encargas **solo de las texturas**. El código, los modelos y las recetas los lleva otro agente.

## Qué puedes tocar

- `src/main/resources/assets/moonlight_cielo/textures/`
- `arte/`, menos `lista.json` y `verificar.py`

No cambies nombres ni rutas, y no toques Java, JSON ni Gradle. Si algo de eso te estorba, dilo.

## Cómo es el arte

- `arte/lista.json` tiene todas las texturas, su tamaño exacto, su tipo y la paleta de 12 colores.
- Las que hay ya calzan. Mejora solo las que te pidan, conservando la silueta y el sentido.
- Pixel art al estilo de Minecraft: luz desde arriba a la izquierda, contorno oscuro, 4 a 7 colores por textura.
- Dibuja a 16x16 de verdad, con un guion de Python y Pillow que ponga cada píxel. No achiques imágenes grandes.
- Diseños originales. No copies texturas de otros mods, juegos ni películas.

| Tipo | Regla |
| --- | --- |
| `recorte` | Fondo transparente. Cada píxel es opaco o invisible, nunca a medias |
| `opaca` | Sin transparencia. Debe repetirse sin que se note el borde |
| `luz` | Grises sobre negro, sin transparencia: el juego suma esa luz y le pone el color. Esquinas casi negras |
| `libre` | Solo la paleta |

## Cuidados

- `models/armor/lunar_layer_1` y `_2`: usan el despliegue de armadura de Minecraft de 64x32. Pinta solo donde ya
  hay píxeles; fuera de ahí no se ve o sale en otra parte del cuerpo.
- Los nombres y tamaños son los de `lista.json`. No crees otra lista ni otro verificador.
- `gui/observatorio`: el panel ocupa 248x184 desde la esquina. El cielo oscuro va de (12,26) a (140,154) y debe
  quedar tranquilo, porque encima se dibujan las estrellas. A la derecha, desde x=148, van los botones.
- `cometa_estela`: a la izquierda está el núcleo y a la derecha la punta. Se desvanece arriba y abajo, no a lo largo.
- `cristal_cometa_0`, `_1` y `_2`: es el mismo cristal creciendo. Nace abajo.

## Antes de entregar

1. `python3 arte/verificar.py --muestras` tiene que decir que todas están bien.
2. **Mira** `arte/muestras/texturas.png` y corrige lo que no se entienda a tamaño chico.
3. Si tocaste el cometa, corre `Vista` como dice `LEEME.md` y mira las muestras.
4. Entrega en una rama propia, con la muestra incluida.
