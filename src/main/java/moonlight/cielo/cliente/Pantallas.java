package moonlight.cielo.cliente;

import moonlight.cielo.Red;
import net.minecraft.client.Minecraft;

public final class Pantallas {
    private Pantallas() {}

    public static void abrir(Red.Mirar dato) {
        Minecraft.getInstance().setScreen(new ObservatorioPantalla(dato));
    }

    public static void leer(int hojas) {
        Minecraft.getInstance().setScreen(new LibroPantalla(hojas));
    }
}
