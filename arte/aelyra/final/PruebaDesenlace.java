import moonlight.cielo.cliente.celestial.*;
import moonlight.cielo.logica.celestial.UltimaOrden;

/** Que el dibujo de ChatGPT y las reglas del servidor cuenten lo mismo. */
public class PruebaDesenlace {
    static void igual(double a, double b, String que) {
        if (Math.abs(a - b) > 1e-9) throw new AssertionError(que + ": " + a + " y " + b);
    }

    public static void main(String[] args) {
        igual(EclipseRegreso.ARISE, UltimaOrden.GRITO, "grito");
        igual(EclipseRegreso.LLEGADA, UltimaOrden.LLEGA, "llegada de la gema");
        igual(Equilibrio.CORONA, UltimaOrden.CORONA, "corona");
        igual(Equilibrio.EQUIPAR, UltimaOrden.EQUIPA, "equipar");
        igual(Equilibrio.ORDEN, UltimaOrden.ORDEN, "orden");
        igual(Equilibrio.FIN, UltimaOrden.EQUILIBRIO, "fin");
        for (int n = 0; n < UltimaOrden.APAGADAS; n++) {
            // El sonido parte diez ticks antes de que se vea apagada, y nunca le toca a Regreso.
            igual(EclipseRegreso.apagada(n), UltimaOrden.apaga(n) + 10, "gema " + n);
            if (EclipseRegreso.gema(n) == EclipseRegreso.REGRESO) throw new AssertionError("Regreso se apaga");
        }
        for (int i = 0; i < GuardiaRegreso.TOTAL; i++) {
            var g = GuardiaRegreso.muestra(i, 60);
            if (!UltimaOrden.protege(g.x(), 0, g.z())) throw new AssertionError("un caballero quedó fuera de la barrera");
        }
        // Al terminar no queda nada dibujado.
        igual(Equilibrio.estado(Equilibrio.FIN).disolver(), 1, "se deshacen");
        System.out.println("El dibujo del desenlace calza con sus reglas");
    }
}
