# Sonido de Moonlight Mod

Se revisaron los 26 efectos originales. El paquete tiene 34 eventos y 38 archivos mono. Se mantuvieron los sonidos de ambiente de la catedral y los avisos de exploración. ARISE procede del audio de ElevenLabs aportado por el usuario, recortado sin reverberación adicional. Los demás efectos son síntesis original, sin grabaciones de animales. Los pasos, tajos y ladridos usan selección aleatoria de variantes. Sol usa combustión y dos impulsos breves por lanzamiento. La carga de Luna dura un segundo y el aviso de fijación se activa a ocho ticks del disparo. La señal de vulnerabilidad de Eclipse es distinta del descubrimiento de una constelación.

La grieta conserva la rotura a los 2,4 segundos. Al decodificar el archivo anterior había 1.971 muestras fuera del intervalo normalizado. El máximo anterior era +1,7 dBFS. Se redujeron la compresión y el nivel. Las mediciones son por archivo, sin atenuación espacial ni suma de voces del juego. Los picos son de muestra y RMS es la energía media expresada en dBFS.

Para regenerar los efectos se puede ejecutar `python3 arte/sonidos.py` con NumPy y FFmpeg. El script llama al generador de meteoritos y finalmente a `arte/diseno_sonoro.py`. Los nuevos registros también están en `herramientas/recursos.py`.

Actualizar servidor y clientes juntos por los nuevos eventos registrados. Para probar en un mundo de ensayo con permisos, usar `/moonlight caida` y, en el Mar, `/moonlight eclipse` y `/moonlight eclipse fase 2`. Activar subtítulos y comprobar la intensidad durante el combate multijugador. La compilación completa con NeoForge y la prueba en juego siguen pendientes.

| Archivo | Duración (s) | Pico | RMS | Estado |
|---|---:|---:|---:|---|
| boveda | 6.67 | -8.9 | -26.8 | Conservado |
| caida | 3.35 | -1.9 | -15.0 | Mezcla |
| carga | 1.15 | -1.4 | -16.4 | Conservado |
| coro | 6.13 | -8.3 | -23.2 | Conservado |
| corona | 3.43 | -1.1 | -18.1 | Conservado |
| descubrir | 2.45 | -1.7 | -17.9 | Conservado |
| desenvainar | 1.04 | -8.2 | -21.1 | Rediseño |
| eclipse | 2.78 | -4.7 | -17.0 | Rediseño |
| eclipse_cae | 5.33 | -2.4 | -16.7 | Mezcla |
| eclipse_debil | 1.66 | -6.5 | -20.0 | Nuevo |
| eclipse_onda | 1.26 | -7.1 | -20.1 | Nuevo |
| farol | 1.68 | -1.9 | -20.0 | Conservado |
| fractura | 1.56 | -1.1 | -19.9 | Conservado |
| grieta | 10.13 | -4.8 | -17.4 | Mezcla |
| hilo | 1.99 | -1.7 | -18.4 | Conservado |
| luna_carga | 1.00 | -11.1 | -23.1 | Nuevo |
| luna_fija | 0.34 | -9.0 | -21.0 | Nuevo |
| luna_haz | 0.72 | -6.8 | -19.1 | Nuevo |
| medusa | 1.85 | -12.3 | -24.0 | Rediseño |
| meteorito_cerca | 1.55 | -3.9 | -15.6 | Mezcla |
| meteorito_intercepto | 1.62 | -1.6 | -22.6 | Conservado |
| meteorito_lejos | 1.72 | -3.8 | -16.1 | Conservado |
| paso | 0.36 | -8.7 | -21.0 | Rediseño |
| paso_2 | 0.36 | -8.6 | -21.0 | Nuevo |
| paso_3 | 0.36 | -8.4 | -20.9 | Nuevo |
| portal | 3.43 | -2.0 | -15.5 | Conservado |
| rayo | 0.99 | -6.0 | -21.2 | Rediseño |
| rey | 3.63 | -2.4 | -16.0 | Mezcla |
| sol_carga | 1.40 | -9.2 | -21.1 | Nuevo |
| sol_disparo | 0.54 | -6.2 | -20.0 | Nuevo |
| sombra | 1.53 | -12.1 | -24.2 | Rediseño |
| tajo | 0.58 | -5.7 | -19.0 | Rediseño |
| tajo_2 | 0.58 | -6.0 | -19.1 | Nuevo |
| vigia | 0.85 | -4.6 | -19.2 | Rediseño |
| vigilia | 6.13 | -5.9 | -19.9 | Conservado |
| zorro | 0.81 | -9.9 | -22.0 | Rediseño |
| zorro_2 | 0.81 | -9.0 | -22.0 | Nuevo |
| rey_arise | 1.40 | -3.6 | -18.5 | Voz de invocación |
