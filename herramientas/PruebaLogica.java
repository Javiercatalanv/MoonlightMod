import java.util.List;
import moonlight.cielo.logica.Catedral;
import moonlight.cielo.logica.Catedral.Que;
import moonlight.cielo.logica.Ciclo;
import moonlight.cielo.logica.Constelacion;
import moonlight.cielo.logica.Estela;
import moonlight.cielo.logica.Luna;

/** Lo que se puede comprobar sin Minecraft. Uso: ver LEEME. */
final class PruebaLogica {
    static int hechas;

    static void que(boolean cierto, String que) {
        if (!cierto) throw new AssertionError(que);
        hechas++;
    }

    public static void main(String[] args) {
        for (int torre = 0; torre < 3; torre++) {
            var plano = new Catedral(torre);
            que(plano.en(-20, 0, 45) == Que.ATRIL, "se conserva el atril");
            que(plano.en(0, 3, 63) == Que.TRONO, "se conserva el trono");
            que(plano.en(20, 0, 45) == Que.CAPITAN, "capitán oriental");
            int altares = 0, cerca = 0;
            for (int x = -34; x <= 34; x++) for (int z = -24; z <= 86; z++) {
                var q = plano.en(x, 0, z);
                if (q.name().startsWith("OFRENDA_")) altares++;
                if (q == Que.GENERADOR && Math.hypot(x+20, z-45) <= 16) cerca++;
            }
            que(altares == 4, "ritual intacto");
            que(cerca == 0, "zona de lectura sin generadores cercanos");
        }
        var ciclo = new Ciclo(5, 8);
        que(ciclo.noche(5 * 24000L) == 1, "parte en la noche 1");
        que(ciclo.noche(12 * 24000L + 23999) == 8, "la octava es la última");
        que(ciclo.noche(13 * 24000L) == 1 && ciclo.cometa(13 * 24000L) == 1, "vuelve a empezar con otro cometa");
        que(ciclo.noche(0) == 4 && ciclo.cometa(0) == -1, "retroceder el tiempo no lo rompe");
        que(ciclo.cayendo(12 * 24000L + 15000) && !ciclo.cayendo(12 * 24000L + 14499) && !ciclo.cayendo(11 * 24000L + 15000), "cae solo esa noche");
        for (int n = 1; n <= 8; n++) que(new Ciclo(Ciclo.inicioPara(777_777, n), 8).noche(777_777) == n, "ir a la noche " + n);
        for (int total = 1; total <= 40; total++) for (int k = 0; k < total; k++) {
            int m = Ciclo.momento(k, total);
            que(m >= Ciclo.CAIDA_DESDE && m < Ciclo.CAIDA_HASTA, "cada fragmento cae dentro de la ventana");
        }
        que(Luna.mejora(1) == 0.20F && Luna.mejora(0) == 0 && Luna.mejora(9) == 0.20F, "la luna suma entre 0 y 20 %");
        for (var c : Constelacion.values()) que(Constelacion.valida(c.estrellas), c.nombre + " cabe en el dibujo");
        que(!Constelacion.valida(List.of(-1)) && !Constelacion.valida(List.of(4096)), "no acepta estrellas fuera");
        que(!Constelacion.valida(java.util.Collections.nCopies(13, 1)), "ni más de 12");
        que(Constelacion.de(-1) == null && Constelacion.de(3) == null, "ni constelaciones que no existen");
        for (float avance = 0; avance <= 1; avance += 0.25F) for (float q = 0; q <= 1; q += 0.25F) {
            int[] n = {0};
            float a = avance, f = q;
            Estela.Salida s = (x, y, z, u, v, r, g, b, alfa) -> {
                n[0]++;
                if (Math.abs(Math.sqrt(x * x + y * y + z * z) - 100) > 0.01 || !(alfa >= 0 && alfa <= 1)) throw new AssertionError("vértice fuera del cielo");
            };
            Estela.cola(a, 16000, f, 5, 1, s);
            Estela.nucleo(a, 16000, f, 5, 1, s);
            que(n[0] % 4 == 0 && n[0] < 4000, "cuadros completos y pocos");
        }
        System.out.println(hechas + " comprobaciones pasaron");
    }
}
