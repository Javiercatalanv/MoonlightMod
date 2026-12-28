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

@@SHADERS@@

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

- **El margen de 60 segundos se renueva** en cada desconexión. Decisión 16 del contrato.
- **La vida de Aelyra no baja** si alguien se va en plena pelea.
- Falta una pelea con dos personas reales.
