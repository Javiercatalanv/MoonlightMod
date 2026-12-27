package moonlight.cielo;

import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Cada fragmento recuerda de qué cometa vino: el portal pide de tres distintos. */
public final class Fragmentos {
    private Fragmentos() {}

    public static ItemStack de(int cometa, int cuantos) {
        var objeto = new ItemStack(Registro.FRAGMENTO_COMETA.get(), cuantos);
        if (cometa > 0) objeto.set(Registro.COMETA.get(), cometa);
        return objeto;
    }

    /** El mineral no sabe de qué cometa es: lo sabe el cráter donde está. */
    @SubscribeEvent
    static void suelta(BlockDropsEvent evento) {
        if (!evento.getState().is(Registro.MINERAL_COMETA.get()) || evento.getLevel().dimension() != Level.OVERWORLD) return;
        int cometa = Memoria.de(evento.getLevel().getServer()).cometaDe(evento.getPos());
        if (cometa <= 0) return;
        for (var caido : evento.getDrops()) {
            if (caido.getItem().is(Registro.FRAGMENTO_COMETA.get())) caido.getItem().set(Registro.COMETA.get(), cometa);
        }
    }

    /** De cuántos cometas distintos lleva. Los que no recuerdan el suyo no cuentan. */
    public static TreeSet<Integer> distintos(Inventory bolsa) {
        var cometas = new TreeSet<Integer>();
        for (int n = 0; n < bolsa.getContainerSize(); n++) {
            var cometa = bolsa.getItem(n).get(Registro.COMETA.get());
            if (cometa != null && bolsa.getItem(n).is(Registro.FRAGMENTO_COMETA.get())) cometas.add(cometa);
        }
        return cometas;
    }

    /** Gasta uno de ese cometa. */
    public static void gastar(Inventory bolsa, int cometa) {
        for (int n = 0; n < bolsa.getContainerSize(); n++) {
            var objeto = bolsa.getItem(n);
            if (objeto.is(Registro.FRAGMENTO_COMETA.get()) && Integer.valueOf(cometa).equals(objeto.get(Registro.COMETA.get()))) {
                objeto.shrink(1);
                return;
            }
        }
    }

    /** Un cráter mide a lo más 6 bloques de radio. */
    static boolean cerca(BlockPos crater, BlockPos donde) {
        return crater.closerThan(donde, 10);
    }
}
