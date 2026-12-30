import java.util.Random;
import java.util.UUID;
import moonlight.cielo.logica.celestial.JuicioDeLuz;
import moonlight.cielo.logica.celestial.JuicioDeLuz.Veredicto;
import moonlight.cielo.logica.celestial.UltimaOrden;

/** Un juicio por persona y por onda, haga lo que haga y con cualquier atraso. */
public class PruebaJuicioDeLuz {
    public static void main(String[] args) {
        var azar = new Random(16);
        int salvadas = 0, heridas = 0;
        for (int vez = 0; vez < 40_000; vez++) {
            boolean barrera = azar.nextInt(4) > 0;
            var juicio = new JuicioDeLuz();
            var quien = new UUID(vez, 1);
            int atraso = azar.nextInt(11), inmune = 60 + azar.nextInt(60), fuera = azar.nextInt(120), vuelve = fuera + azar.nextInt(30);
            double x = azar.nextDouble() * 24 - 12, z = azar.nextDouble() * 24 - 12;
            Boolean debe = null;
            int golpes = 0;
            for (int t = 0; t <= 140; t++) {
                // Corre para cualquier lado: entra y sale de la barrera cuando quiere, y a veces se desconecta un rato.
                x += azar.nextDouble() * 1.2 - .6;
                z += azar.nextDouble() * 1.2 - .6;
                if (t >= fuera && t < vuelve) continue;
                int u = t - atraso;
                if (debe == null && UltimaOrden.alcanza(u, x, z)) debe = !(barrera && UltimaOrden.protege(x, 0, z));
                if (!juicio.mira(quien, u, x, 0, z, barrera)) continue;
                // Mientras dura la inmunidad de otro golpe, Minecraft rechaza este.
                if (t >= inmune && t < inmune + 10) continue;
                juicio.hirio(quien, UltimaOrden.DANO);
                golpes++;
            }
            if (debe == null || golpes != (debe ? 1 : 0) || juicio.dano() != golpes * UltimaOrden.DANO || juicio.de(quien) != (debe ? Veredicto.HERIDA : Veredicto.PROTEGIDA))
                throw new AssertionError("vez " + vez + ": debía " + debe + " y recibió " + golpes + ", " + juicio.resumen());
            if (debe) heridas++;
            else salvadas++;
        }
        // El borde cuenta como adentro, y apenas más allá ya no.
        var borde = new JuicioDeLuz();
        if (borde.mira(new UUID(0, 1), 100, UltimaOrden.REFUGIO, 0, 0, true) || !borde.mira(new UUID(0, 2), 100, UltimaOrden.REFUGIO + .001, 0, 0, true)) throw new AssertionError("el borde");
        System.out.println("Un solo juicio por onda: " + salvadas + " protegidas y " + heridas + " heridas, como debía ser");
    }
}
