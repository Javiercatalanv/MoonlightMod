package moonlight.cielo.cliente.dominio;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Pide rehacer secciones del terreno hasta que de verdad se rehagan. Pedirlo una vez no basta: si en ese momento la sección se estaba armando
 * por primera vez, Sodium ignora el pedido y queda con lo de antes para siempre.
 */
final class Remalla {
    private static final int CADA = 5;
    private static final Set<Long> FALTAN = ConcurrentHashMap.newKeySet();
    private static int cuenta;

    private Remalla() {}

    static void pedir(long seccion) {
        FALTAN.add(seccion);
        ensuciar(seccion);
    }

    static void olvidar() {
        FALTAN.clear();
    }

    static int faltan() {
        return FALTAN.size();
    }

    private static void ensuciar(long una) {
        Minecraft.getInstance().levelRenderer.setSectionDirty(SectionPos.x(una), SectionPos.y(una), SectionPos.z(una));
    }

    /** Se avisa al empezar a armar cada sección: desde aquí ya usa lo nuevo. */
    @SubscribeEvent
    static void empieza(AddSectionGeometryEvent evento) {
        if (!FALTAN.isEmpty()) FALTAN.remove(SectionPos.asLong(evento.getSectionOrigin()));
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post evento) {
        if (!FALTAN.isEmpty() && Minecraft.getInstance().level != null && ++cuenta % CADA == 0) FALTAN.forEach(Remalla::ensuciar);
    }
}
