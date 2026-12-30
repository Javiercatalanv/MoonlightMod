package moonlight.cielo.cliente;

import moonlight.cielo.Red;
import net.minecraft.client.Minecraft;

public final class Pantallas {
    private Pantallas() {}

    public static void abrir(Red.Mirar dato) {
        Minecraft.getInstance().setScreen(new ObservatorioPantalla(dato));
    }

    public static void leer(Red.Leer dato) {
        Minecraft.getInstance().setScreen(new LibroPantalla(dato.hojas(), dato.santuario(), dato.vencio(), dato.gemas(), dato.ultimoPliego()));
    }
}
