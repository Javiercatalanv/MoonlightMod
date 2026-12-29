# Revisión técnica: rendimiento, shaders y varias personas

## 1. Rendimiento

| Qué | Medido |
| --- | --- |
| Un tick durante la pelea, con ocho personas simuladas | 1 ms de los 50 que hay |
| Abrir el santuario por primera vez en un mundo, unos 51.000 bloques | Antes detenía el servidor 0,7 segundos en un solo paso. Ahora se reparte: 31 ticks, y el peor de 0,16 segundos |
| Abrirlo de nuevo | 3 a 5 ticks, de 12 ms |
| Dibujar el cielo, solo la parte del procesador | Cerca de 1 ms por cuadro. A 60 FPS hay 16 |

Son números de los servidores de GitHub. **Los FPS reales no se pueden medir ahí,** porque no tienen tarjeta gráfica: falta mirarlo en un computador normal.

## 2. Shaders

Probado con Sodium 0.8.15, Iris 1.8.14 y NeoForge 21.1.269. Se repite con `[shaders]` en el mensaje de un commit de la rama `vistas`.

**Se encontró y se corrigió:** los anillos y las gemas desaparecían con MakeUp y salían negros con BSL y Complementary. Se dibujaban sin textura, y los paquetes reemplazan eso por su propio cielo. Ahora llevan una textura blanca de Minecraft y se ven en los tres.

| Paquete | Luna, anillos y gemas | Fondo rosa y azul | Aviso del tajo |
| --- | --- | --- | --- |
| Sin paquete | Bien | Bien | Bien |
| MakeUp Ultra Fast 9.6b | Bien, con la Luna más brillante | Lo reemplaza | Bien. Sale casi blanco |
| BSL 10.1.10 | Bien: cada gema con su color. La Luna queda celeste | Lo reemplaza | Bien, muy visible |
| Complementary Reimagined 5.10.1 | Bien, y ahora más vivos | Lo reemplaza | Bien |
| Photon 1.4 | No se pudo probar: no arranca sin tarjeta gráfica | | |

### Por qué BSL las volvía todas iguales

BSL trae una opción, `SKY_DESATURATION`, que de noche mezcla **todo el cielo** a un solo tono. Las gemas eran cielo.

Se probaron cuatro formas de dibujarlas como parte del mundo. Una conservó los 16 colores en los tres paquetes, y además los pilares y el trono las tapan bien; las otras tres las dejaban iguales, doradas o blancas. Quedó así:

- Sin shaders no cambia nada.
- Con un paquete activo, los anillos se dibujan otra vez encima de los del cielo. Se le pregunta a Iris si hay uno; el mod no depende de él.
- Una gema que pasa por detrás de la Luna toma el tono de BSL justo mientras asoma por el borde, y ahí recupera el suyo.
- Con una distancia de visión de 6 chunks o menos, la niebla del paquete podría apagarlas. No se probó.

Que cada paquete ponga su propio fondo es normal y no se puede evitar desde el mod. Por eso el color de una gema no puede ser información que haga falta para jugar.

**Versiones:** ese Sodium no abre con un NeoForge anterior a la 21.1.262. Quien lo use tiene que actualizar NeoForge; el mod funciona igual.

## 3. Varias personas

Lo que se encontró y se corrigió:

| Caso | Qué pasaba | Ahora |
| --- | --- | --- |
| **Cerrar el servidor mientras se carga terreno** | Es un defecto de Minecraft 1.21.1: puede quedar cerrándose para siempre, sin guardar. Una muerte justo antes lo hacía probable | Antes de cerrar se deja terminar la carga. 16 de 16 cierres bien |
| **Corte de golpe después de una muerte** | Las cosas podían perderse o duplicarse | Vuelven a aparecer una sola vez |
| **Un tridente clavado al cerrarse** | Quedaba adentro | Aparece en el altar |
| **Botes** | Se podían poner, y Aelyra podía quedar atrapada en uno | No se ponen, y ella no se sube a nada |
| **Mods de tumbas** | La tumba quedaba adentro y se borraba al rearmar el santuario | Las cosas van al altar antes de que la tumba se forme |
| **Mods que evitan la muerte** | La persona quedaba marcada como caída aunque siguiera viva | Se mira al final, cuando ya es seguro |
| **Máquinas que tocan bloques** | Podían abrir el santuario | Se ignoran |
| **Volver cuando otros ya empezaron** | El aviso decía que uno había abandonado | Dice que empezaron sin uno |

Revisado y bien desde antes: dos coronas a la vez, morir todos en el mismo momento, morir junto con ella, irse con un comando, desconectarse muerto y volver, entrar por el comando de otro mod, y quedarse sin nadie.

## 4. Sin resolver

- **Cada vez que alguien se conecta** Minecraft lo protege unos segundos. Con el margen acumulativo sirve de poco para esquivar, pero existe.
- Falta una pelea con dos personas reales.
