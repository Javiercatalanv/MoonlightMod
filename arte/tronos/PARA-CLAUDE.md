# Tronos de los soberanos · entrega 4.1 · Despertar

## Prioridad para la primera partida

Integra ambos tronos y su despertar obligatorio en la rama privada vigente. No publiques ni toques main. Omite las poses sentadas y las nuevas animaciones corporales. Mantén las apariciones ya programadas y todos los parámetros de combate. Las referencias de código de esta guía vienen de Aelyra.22. Verifica los puntos equivalentes en la versión actual.

1. Cuando el servidor acepte la invocación y termine cualquier oleada previa, reserva el encuentro y activa el trono. En el ritual de Vaelkor ocurre después de la guardia, antes de MoonKing.invocar. En Aelyra identifica el punto anterior a crear o añadir la entidad. No basta con retrasar aparecer() si el jefe ya está presente.
2. Durante 60 ticks de servidor solo se ilumina el trono. Aprovecha la espera previa a la generación si ya existe. No sumes otra pausa de 60 ticks. Mantén el brillo final hasta completar la invocación. No retrases cargas de entidades guardadas, visitas, escenas del epílogo ni apariciones espectrales.
3. Al cumplirse los 60 ticks, tras validar el encuentro, genera al jefe una sola vez en su posición habitual y ejecuta su entrada actual. El rey aparece tres bloques delante del trono en la referencia. Conserva APARICION de Aelyra. Inicia los temporizadores de combate según la lógica original a partir de la aparición efectiva. No añadas una segunda inmunidad.
4. Usa el reloj del servidor y sincroniza el inicio con quienes llegan tarde. Bloquea activaciones dobles y cobros repetidos. Al cancelar, descargar o reiniciar, recupera o cancela limpiamente según las reglas actuales del ritual. No dejes reservas huérfanas.
5. Prueba ambos rituales, activación simultánea, reconexión y victoria. Comprueba que no haya jefe durante los ticks 0 a 59 y que aparezca solo uno en el 60. La llama cruzada solo corresponde a la victoria real. Si hay incidencias de prioridad baja, documéntalas. Prioriza entregar JAR privado, código e informe breve en un ZIP. Sin vídeo ni sesiones largas de capturas.

Abrir Visor.html sin conexión. Vista.png y Con-loto.png son renders del visor con colores planos y escalas independientes. El indicador lateral representa la altura de pie de las entidades. El loto reproduce los motivos de PlanoSantuario de Aelyra.22 salvo el centro delantero que se despeja. No contiene la arena completa. Los BBModel de formato libre incluyen atlas propios, sin dependencias. 16 unidades por bloque, frente local hacia −Z, origen en la tarima. construir.py regenera los dos archivos y el visor con Python 3 y la biblioteca estándar. check.py revisa conectividad.

## Integración propuesta sobre la rama privada vigente

- Vaelkor. Centrar sobre el bloque funcional del trono del palacio en x=0, y=3, z=63, con el origen en el centro de su cara inferior. Conservar interacción, estado VENCIDO, luz, cofres ±4 y ritual. Ocultar la malla anterior solo en el palacio. El reverso acaba antes del muro en z=65. Comprobar que la antigua luna no asome duplicada. No ampliar cada trono colocado por jugadores.
- Aelyra. Centrar sobre x=0, y=3, z=−45 del plano relativo, giro de 180° hacia el centro. Conservar las gradas y los siete pétalos. Sustituir la silla anterior y el motivo azul central, despejar el plano delantero de pétalos en z=−46 para |x|≤3 como en Loto.json. Revisar las luces, los adornos de la visita y la placa. No duplicar el loto del visor en el mundo.
- Hornear la geometría estática una vez y descartar por volumen completo. Verificar oclusión, colisiones, aparición y acceso a cofres. No modificar combate ni sobrescribir construcciones existentes. Revisar migración por separado.
## Revisión 2 (ya incorporada)

Sustituye el modelo y atlas de Aelyra de la entrega 1. Las siete piezas de la flor pequeña están organizadas en grupos Loto en el modelo. Conserva también los siete pétalos grandes del santuario. No dupliques Loto.json en el mundo. El visor usa colores planos y permite activar la referencia de arquitectura. La lámina muestra perspectiva, frente, reverso y vista contextual. El nuevo modelo tiene 496 cubos. Conviene hornear la malla una vez y evaluar el coste antes de integrarla.

## Revisión 3 · geometría aprobada

Usa Vaelkor.bbmodel y Vaelkor.png en reemplazo de ambos archivos de la edición 2. Aelyra se conserva idéntica. La corona está compuesta por una espina axial y cuatro pares de hojas escalonadas. La placa Corona-de-Vaelkor.png muestra perspectiva, frente, perfil y reverso. En el visor la placa cuadriculada bajo las bases es una referencia de escala.

Los 532 cubos del rey incluyen los brazos, las geodas, el pedestal y el reverso. Las nueve hojas ocupan cuatro planos laterales más el eje. No sustituir la lógica del bloque. Antes de integrar, comprobar el espacio del rey al levantarse y la apertura de ambos cofres. La iluminación de los cristales en el visor se representa por color, sin emisión dinámica. Probar en Blockbench y NeoForge. Los archivos no incluyen un JAR.

## Revisión 4 · efectos propuestos

Se conservan ambos BBModel de la revisión 3. ## Prioridad para la primera partida

Integra ambos tronos y su despertar obligatorio en la rama privada vigente. No publiques ni toques main. Omite las poses sentadas y las nuevas animaciones corporales. Mantén las apariciones ya programadas y todos los parámetros de combate. Las referencias de código de esta guía vienen de Aelyra.22. Verifica los puntos equivalentes en la versión actual.

1. Cuando el servidor acepte la invocación y termine cualquier oleada previa, reserva el encuentro y activa el trono. En el ritual de Vaelkor ocurre después de la guardia, antes de MoonKing.invocar. En Aelyra identifica el punto anterior a crear o añadir la entidad. No basta con retrasar aparecer() si el jefe ya está presente.
2. Durante 60 ticks de servidor solo se ilumina el trono. Aprovecha la espera previa a la generación si ya existe. No sumes otra pausa de 60 ticks. Mantén el brillo final hasta completar la invocación. No retrases cargas de entidades guardadas, visitas, escenas del epílogo ni apariciones espectrales.
3. Al cumplirse los 60 ticks, tras validar el encuentro, genera al jefe una sola vez en su posición habitual y ejecuta su entrada actual. El rey aparece tres bloques delante del trono en la referencia. Conserva APARICION de Aelyra. Inicia los temporizadores de combate según la lógica original a partir de la aparición efectiva. No añadas una segunda inmunidad.
4. Usa el reloj del servidor y sincroniza el inicio con quienes llegan tarde. Bloquea activaciones dobles y cobros repetidos. Al cancelar, descargar o reiniciar, recupera o cancela limpiamente según las reglas actuales del ritual. No dejes reservas huérfanas.
5. Prueba ambos rituales, activación simultánea, reconexión y victoria. Comprueba que no haya jefe durante los ticks 0 a 59 y que aparezca solo uno en el 60. La llama cruzada solo corresponde a la victoria real. Si hay incidencias de prioridad baja, documéntalas. Prioriza entregar JAR privado, código e informe breve en un ZIP. Sin vídeo ni sesiones largas de capturas.

Abrir Visor.html o ver Despertar.mp4. El vídeo muestra un segundo de reposo, tres de encendido, uno de luz sostenida y cuatro del epílogo. El cambio al epílogo es un corte de demostración. En juego solo debe ocurrir tras la victoria correspondiente y con el trono vacío.

Para la pasada emisiva usar la textura *_emissive.png de cada trono y filtrar por nombre exacto de cubo según inicio_por_cubo en Despertar.json. Es imprescindible aplicar ambos filtros porque las baldosas UV se comparten con zonas sin luz. Preparar los grupos al cargar. No modificar el atlas base. Mantener prueba de profundidad y descartar caras ocultas.

Duración de 60 ticks de servidor antes de la aparición. Para cada cubo calcular q = clamp((tick - inicio)/8,0,1). Intensidad = q*q*(3-2*q)*(0.66+0.34*exp(-((tick-inicio-8)^2)/25)). Reposo 0.15, epílogo 0.08. El visor aproxima el color sin shaders. No recortar ni extender los ataques.

La llama es un efecto local, sin fuego real, daño ni colisión. Su origen local y color están en el JSON. El movimiento de los fragmentos se encuentra en base.html. Usar el estado persistente de victoria existente y retirar el efecto al volver a invocar. No hay cambios Java ni poses sentadas en este paquete.

Para regenerar el visor con efectos después de construir.py ejecutar python3 luz.py. No regenerar los BBModel aprobados durante la integración. Para comprobar las mallas ejecutar python3 check.py.
