import moonlight.cielo.cliente.celestial.PanelLunar;
import moonlight.cielo.cliente.celestial.PanelLunar.Aviso;
import moonlight.cielo.cliente.celestial.PanelLunar.Datos;
import moonlight.cielo.logica.celestial.Accion;

/** Que la barra de Aelyra diga siempre lo que está pasando. Parte de la prueba de ChatGPT, con los relojes de verdad. */
public class PruebaPanel {
    static int n;

    static void ok(boolean bien, String que) {
        if (!bien) throw new AssertionError(que);
        n++;
    }

    static Datos datos(int fase, double vida, boolean intocable, int vivos, int total, Accion accion, double t) {
        return new Datos(fase, vida, intocable, vivos, total, accion, t);
    }

    public static void main(String[] args) {
        ok(PanelLunar.ver(null) == null && PanelLunar.ver(datos(4, .3, false, 0, 0, Accion.REPOSO, 0)) == null && PanelLunar.ver(datos(1, Double.NaN, false, 0, 0, Accion.REPOSO, 0)) == null, "con datos rotos queda la barra de siempre");
        var amparo = PanelLunar.ver(datos(1, .625, true, 0, 0, Accion.SERAFINES, 10));
        ok(amparo.marco().equals("amparo") && amparo.aviso() == Aviso.AMPARO && amparo.vida() == 125 && amparo.decimas() == 625, "el amparo");
        ok(PanelLunar.ver(datos(1, .7, false, 0, 0, Accion.SERAFINES, 10)).aviso() == Aviso.INVOCACION, "los llama sin estar amparada");
        for (int fase = 0; fase < 4; fase++) for (int vivos = -2; vivos <= 6; vivos++) for (int total = -2; total <= 6; total++) {
            var v = PanelLunar.ver(datos(fase, .6, false, vivos, total, Accion.REPOSO, 5));
            boolean cuenta = fase == 1 && total > 0 && total <= 5 && vivos > 0 && vivos <= total;
            ok((v.total() > 0) == cuenta && (v.aviso() == Aviso.SERAFINES) == cuenta && v.fase() == fase, "la cuenta de serafines");
        }
        for (int i = -1; i <= 1001; i++) {
            var v = PanelLunar.ver(datos(0, i / 1000., false, 0, 0, Accion.REPOSO, 0));
            ok(v.vida() >= 0 && v.vida() <= PanelLunar.VIDA && (v.vida() > 0) == (i > 0) && (v.decimas() > 0) == (i > 0), "el largo de la vida");
        }
        int antes = -1;
        for (double t = 0; t <= Accion.SUPERNOVA.dura(); t += .25) {
            var v = PanelLunar.ver(datos(3, .2, true, 0, 0, Accion.SUPERNOVA, t));
            ok(v.aviso() == (t < 78 ? Aviso.CARGANDO : Aviso.DESCARGA) && v.faltan() == (int) Math.ceil(Math.max(0, 78 - t)), "la supernova en " + t);
            ok(v.nova() >= antes && v.nova() <= PanelLunar.NOVA && v.marco().equals("amparo"), "la carga en " + t);
            antes = v.nova();
        }
        ok(antes == PanelLunar.NOVA, "la carga se llena");
        for (var accion : Accion.values()) {
            boolean intocable = accion == Accion.ARISE || accion == Accion.SELLOS || accion == Accion.SUPERNOVA;
            var v = PanelLunar.ver(datos(3, .15, intocable, 0, 0, accion, 3));
            ok(v.marco().equals(intocable ? "amparo" : "fase_4") && (v.nova() >= 0) == (accion == Accion.SUPERNOVA), "el marco en " + accion);
            ok(!v.aviso().invulnerable() || intocable || accion == Accion.SERAFINES, "dice invulnerable sin serlo en " + accion);
        }
        System.out.println(n + " casos de la barra de Aelyra correctos");
    }
}
