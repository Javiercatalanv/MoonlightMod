package moonlight.cielo.cliente.celestial;

/** Coordenadas del plano tangente al cielo al norte, a 100 unidades del observador. */
public final class Orbitas {
    public static final float LADO = 54;
    public static final double ALTURA = Math.toRadians(27);
    public static final double COS = Math.cos(ALTURA), SEN = Math.sin(ALTURA);
    private static final int N = 144;
    private static final double PASO = 2 * Math.PI / N;
    // El índice acompaña a la gema en toda su órbita. Exterior: Aelyra. Interior: Vaelkor.
    private static final int[] GEMAS = {
        0xffFFF9EA /* Blanco · Verdad */,
        0xffFF9922 /* Ámbar · Justicia */,
        0xff19CFFF /* Celeste · Guía */,
        0xffFF4053 /* Escarlata · Valor */,
        0xffCDFF22 /* Lima · Vida */,
        0xffFF7CA6 /* Rosa · Amor */,
        0xffFFE625 /* Amarillo · Memoria */,
        0xff02C74D /* Esmeralda · Esperanza */,
        0xff283DAD /* Índigo · Secreto */,
        0xff47E1AF /* Menta · Perdón */,
        0xffB44BFF /* Violeta · Libertad */,
        0xff8FABB9 /* Gris perla · Refugio */,
        0xff663C88 /* Ciruela · Descanso */,
        0xff00958D /* Verde azulado · Duelo */,
        0xff547DFF /* Azul · Olvido */,
        0xffEC15BA /* Fucsia · Regreso */
    };

    public static int colorGema(int indice) {
        return GEMAS[indice];
    }

    private Orbitas() {}

    @FunctionalInterface
    public interface Punto {
        void poner(double x, double y, int argb);
    }

    public static double reloj(long tick, float parcial) {
        return (Math.floorMod(tick, 9600L) + parcial) / 20.0;
    }

    // Dos planos orbitales. Proyección ortográfica local para mantener la Luna circular.
    // El signo de profundidad se conserva en cada mitad, incluso al precesar.
    public static void dibujar(double t, boolean frente, Punto p) {
        dibujar(t, frente, indice -> 1, 0, p);
    }

    public static void dibujar(double t, boolean frente, java.util.function.IntToDoubleFunction brillo, double regreso, Punto p) {
        dibujar(t, frente, brillo, regreso, 0, p);
    }

    public static void dibujar(double t, boolean frente, java.util.function.IntToDoubleFunction brillo, double regreso, double llamada, Punto p) {
        dibujar(t,frente,brillo,regreso,llamada,null,p);
    }

    public static void eclipse(EclipseRegreso e, boolean frente, Punto p) {
        dibujar(e.reloj(),frente,e::brillo,e.pulso(),0,e,p);
    }

    private static void dibujar(double t, boolean frente, java.util.function.IntToDoubleFunction brillo,
                                double regreso, double llamada, EclipseRegreso e, Punto p) {
        // Intercalar por capas para que una cinta no atraviese una gema en un cruce.
        for (int capa = 0; capa < 2; capa++) for (int k = 0; k < 2; k++) {
            double giro = Math.toRadians((k == 0 ? 14 : -32) + 6 * Math.sin(t * Math.PI / 60 + k));
            double c = Math.cos(giro), s = Math.sin(giro);
            double radio = k == 0 ? 54 : 45;
            double inclinacion = k == 0 ? .29 : .44;
            int inicio = frente ? N / 2 : 0;
            double avance = t * (k == 0 ? 1 : -1.5);
            if (k==1 && e!=null) avance -= e.adelanto()*40/Math.PI;
            if (capa == 0) for (int i = inicio; i < inicio + N / 2; i++) {
                double a = i * PASO, b = a + PASO;
                double x = radio * Math.cos(a), y = radio * inclinacion * Math.sin(a);
                double u = radio * Math.cos(b), v = radio * inclinacion * Math.sin(b);
                double x0 = x*c-y*s, y0 = x*s+y*c, x1 = u*c-v*s, y1 = u*s+v*c;
                double pulso = Math.cos(8*a - avance * Math.PI / 5);
                cinta(p,x0,y0,x1,y1,1.18,0x28ffa045);
                cinta(p,x0,y0,x1,y1,.56,0xff995127);
                cinta(p,x0,y0,x1,y1,.35,pulso > .72 ? 0xfffff2ab : 0xffedb752);
            }
            if (capa == 1) for (int j=0;j<8;j++) {
                double a = j*Math.PI/4 + avance * Math.PI/40 + (k == 0 ? .13 : .47);
                // Cerca de los extremos, ambas mitades comparten el mismo borde.
                if ((Math.sin(a) < .085) != frente) continue;
                double x = radio*Math.cos(a), y = radio*inclinacion*Math.sin(a);
                double u = x*c-y*s, v = x*s+y*c;
                int indice = k*8+j;
                double luz = brillo.applyAsDouble(indice);
                boolean vacia = e!=null && indice==15 && e.edad()>=EclipseRegreso.ARISE && e.regresa()<.5;
                if (vacia) luz=0;
                int tono = tinte(colorGema(indice), luz);
                if (llamada>0) {
                    rombo(p,u,v,4+3.4*llamada,((int)(llamada*93)<<24)|(tono&0xffffff));
                    rombo(p,u,v,3+1.4*llamada,((int)(llamada*174)<<24)|0xffe4a3);
                }
                if (!vacia && indice==15 && regreso>0) {
                    rombo(p,u,v,5.8+regreso,((int)(regreso*52)<<24) | (tono&0xffffff));
                    rombo(p,u,v,4.6,((int)(regreso*95)<<24) | (tono&0xffffff));
                }
                rombo(p,u,v,3.85,0x50000000 | (tono & 0xffffff));
                rombo(p,u,v,2.65,0xff713b28);
                rombo(p,u,v,2.36,tinte(0xffffcf72,.6+.4*luz));
                rombo(p,u,v,1.96,vacia ? 0xff080719 : luz==0 ? 0xff252039 : tono);
                if (e!=null && luz==0) continue;
                rombo(p,u-.25,v+.36,.55+.63*llamada,tinte(0xdbffffff,luz*luz));
            }
        }
    }

    private static int tinte(int argb, double k) {
        if (k==1) return argb;
        return (argb&0xff000000) | (int)Math.round((argb>>16&255)*k)<<16 |
            (int)Math.round((argb>>8&255)*k)<<8 | (int)Math.round((argb&255)*k);
    }

    private static void cinta(Punto p,double x,double y,double u,double v,double ancho,int color) {
        double r = ancho / Math.hypot(u-x,v-y);
        double dx = (v-y)*r, dy = (x-u)*r;
        p.poner(x+dx,y+dy,color); p.poner(u+dx,v+dy,color);
        p.poner(u-dx,v-dy,color); p.poner(x-dx,y-dy,color);
    }

    private static void rombo(Punto p,double x,double y,double r,int color) {
        p.poner(x-r,y,color); p.poner(x,y+r,color);
        p.poner(x+r,y,color); p.poner(x,y-r,color);
    }
}
