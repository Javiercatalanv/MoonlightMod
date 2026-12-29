package moonlight.cielo.cliente.celestial;

import moonlight.cielo.logica.Meteorito;
import moonlight.cielo.logica.Meteorito.Punto;
import static java.lang.Math.*;

/** Geometría aditiva local, sin partículas persistentes ni reloj propio. */
final class Filigranas {
    private Filigranas() {}
    interface Luz { void punto(Punto p, int rgb, double fuerza); }
    private static final Punto X = new Punto(1,0,0), Y = new Punto(0,1,0), Z = new Punto(0,0,1);

    private static Punto polar(double a, double r, double y) {
        return new Punto(cos(a)*r, y, sin(a)*r);
    }

    // Cinta con extremos de ancho y brillo independientes.
    private static void tramo(Luz l, Punto a, Punto b, Punto u, Punto v, int rgb, double f, double g) {
        l.punto(a.resta(u), rgb, f);
        l.punto(a.suma(u), rgb, f);
        l.punto(b.suma(v), rgb, g);
        l.punto(b.resta(v), rgb, g);
    }

    private static void chispa(Luz l, Punto p, double r, int rgb, double f) {
        Punto w = Y.escala(r*.19);
        for (int lado = -1; lado <= 1; lado += 2) {
            Punto punta = p.suma(Y.escala(r*lado));
            tramo(l,p,punta,X.escala(r*.18),X.escala(.001),rgb,f,0);
            tramo(l,p,punta,Z.escala(r*.18),Z.escala(.001),rgb,f,0);
            tramo(l,p,p.suma(X.escala(r*.74*lado)),w,w.escala(.02),rgb,f,0);
            tramo(l,p,p.suma(Z.escala(r*.74*lado)),w,w.escala(.02),rgb,f,0);
        }
    }

    // Pavesas desprendidas de la superficie. La cola muestrea la misma curva que la roca.
    static void fuego(Luz l, double quedan, int id, double fuerza) {
        for (int i=0; i<12; i++) {
            double u = (i*.618034 + (Meteorito.VUELO-quedan)*.083)%1;
            double a = id*.53+i*2.39996+u*.52, t = quedan+u*4;
            Punto lado = polar(a,1,0);
            Punto p = Meteorito.lugar(t).suma(lado.escala(1.1+u*1.35));
            Punto q = Meteorito.lugar(t+.45+i%3*.23).suma(lado.escala(1.22+u*1.35));
            double k = sin(PI*u)*fuerza;
            Punto w = polar(a+PI/2,.062,0);
            tramo(l,p,q,w,w.escala(.05),0xFF6029,k,0);
            tramo(l,p,q,lado.escala(.052),lado.escala(.002),0xFFB03C,k,0);
            if (i%3==0) chispa(l,p,.19,0xFFE0A3,k);
        }
    }

    static void incendio(Luz l, double edad, int id) {
        for (int i=0; i<18; i++) {
            double u = edad/(12+i%6*2);
            if (u>=1) continue;
            double a = i*2.39996+id*.65, r=2.4+i%5*.53, h=5+i%4*2;
            double v=max(0,u-.12);
            Punto p=polar(a,r*u,.15+h*u*(1-u)), q=polar(a,r*v,.15+h*v*(1-v));
            Punto w=polar(a+PI/2,.065*(1-u),0);
            tramo(l,p,q,w,w.escala(.12),0xFF6430,1-u,0);
            if (i%2==0) chispa(l,p,.18*(1-u),0xFFCB70,1-u);
        }
    }

    // Los brillos quedan detrás del raquis, dentro del carril de la pluma.
    static void pluma(Luz l, double t, int linea, double cola, double fuerza) {
        for (int i=0; i<4; i++) {
            double u=(t*.15+i*.25+linea*.37)%1;
            double a=linea*2.4+i*PI+t*.36-u*3;
            Punto p=new Punto(cos(a)*.21,sin(a)*.21,-.51-u*cola);
            double k=sin(PI*u)*fuerza*min(1,cola);
            chispa(l,p,.10+.08*(i%2),i%2==0?0xFFE7A7:0xDFC5FF,k);
        }
    }

    static void daga(Luz l, Punto a, Punto b, double t, double edad, int rgb) {
        double k=clamp(1-edad/5,0,1);
        Punto w=b.resta(a);
        Punto p=b.suma(w.escala(.06+.04*sin(t*1.7))).suma(Y.escala(.045*edad));
        chispa(l,p,.17*k,rgb,k*.84);
    }

    // Tres corrientes curvadas. El radio exterior se repliega al centro al terminar.
    static void gravedad(Luz l, double u, double radio) {
        if (u<=0 || u>=1) return;
        double k=min(1,min(u*6,(1-u)*10));
        for (int i=0; i<3; i++) {
            Punto previo=null, ancho=null;
            double luz=0;
            for (int j=0; j<=32; j++) {
                double v=j/32., a=i*2*PI/3+u*(4+6*u)+v*4.6;
                double r=(.74+radio*(1-v)*1.23)*(1-.81*pow(u,4));
                double y=.31+v*(1.7+1.52*u)+.18*sin(a*2);
                Punto p=polar(a,r,y);
                double f=sin(PI*v)*k;
                Punto w=polar(a,.086*f,.047*f);
                if (previo!=null) {
                    tramo(l,previo,p,ancho,w,0x7651FA,.44*luz,.44*f);
                    tramo(l,previo.suma(ancho),p.suma(w),ancho.escala(.22),w.escala(.22),0xDEC6FF,.68*luz,.68*f);
                }
                if (j==21) chispa(l,p,.24,0xFFE5C0,f);
                previo=p;
                ancho=w;
                luz=f;
            }
        }
    }

    // Corona de espuma y gotas balísticas. Al disolverse, el flujo se invierte.
    static void agua(Luz l, double progreso, boolean nace, double radio) {
        if (progreso<=0 || progreso>=1) return;
        double u=nace?progreso:1-progreso, k=sin(PI*u);
        Punto anterior=null, alto=null;
        for (int j=0; j<=48; j++) {
            double a=j*PI/24+u*1.2, onda=.5+.28*sin(7*a-3*u)+.22*cos(11*a);
            double r=radio*(.41+.51*u+.08*onda);
            Punto p=polar(a,r,.09);
            Punto q=polar(a,r+.11*k,.09+k*(.14+onda*onda*1.12));
            if (j>0) {
                l.punto(anterior,0x118BDA,.035*k);
                l.punto(p,0x118BDA,.035*k);
                l.punto(q,0x3ACBEB,.33*k);
                l.punto(alto,0x3ACBEB,.33*k);
                Punto w=Y.escala(.032*k);
                tramo(l,alto,q,w,w,0xBFFFFA,.75*k,.75*k);
            }
            if (j%4==0 && j<48) {
                double v=clamp((u-.04*(j%5))*1.18,0,1);
                double f=sin(PI*v)*k;
                Punto gota=polar(a,radio*(.42+.63*v),.12+v*(1-v)*(3.7+j%7*.64));
                chispa(l,gota,.16*f,0x89F8FF,f);
            }
            anterior=p;
            alto=q;
        }
    }
}
