package moonlight.cielo.cliente.celestial;

import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import static java.lang.Math.*;

/** Una muestra del entorno. El único reloj es el de la acción sincronizada. */
record AmbienteSantuario(double presencia, double violeta, double ocaso, double pulso, double llamada) {
    static final AmbienteSantuario NORMAL = new AmbienteSantuario(0,0,0,0,0);
    private static final int[][] PILARES = new int[PlanoSantuario.PILARES][];
    static {
        for (int i=0;i<PILARES.length;i++) PILARES[i]=PlanoSantuario.pilar(i);
    }

    private static double suave(double t) {
        t=clamp(t,0,1);
        return t*t*(3-2*t);
    }

    static AmbienteSantuario muestra(int fase, Accion accion, double edad, double segundos) {
        double cambio=accion==Accion.CAMBIO_FASE ? edad/accion.dura() : 1;
        double fuerza=accion==Accion.APARICION ? suave(edad/accion.dura()) :
            accion==Accion.CAIDA ? 1-suave(edad/accion.dura()) : 1;
        double v=fase==0 ? 0 : fase==1 ? suave(cambio) : 1;
        double o=fase<2 ? 0 : fase==2 ? clamp(cambio,0,1) : 1;
        return new AmbienteSantuario(fuerza,v*fuerza,o*fuerza,.5+.5*sin(segundos*PI),
            accion==Accion.APARICION ? EntradaLunar.pulso(edad) : 0);
    }

    float cielo(float base, int canal) {
        double dorado=presencia-violeta, noche=suave(ocaso);
        double luz=switch (canal) {
            case 1 -> 1+.07*dorado-.26*violeta-.48*noche;
            case 2 -> 1+.04*dorado-.40*violeta-.46*noche;
            default -> 1-.035*dorado+.14*violeta-.67*noche;
        };
        return (float)clamp(base*luz*(1-.38*llamada),0,1);
    }

    float estrellas() { return (float)(1-.64*suave(ocaso)); }

    // El hito 5 controla el apagado definitivo. Aquí las gemas aún conservan color.
    double brillo(int indice) {
        if (indice==15) return 1;
        int turno=indice==7 ? 14 : indice>7 ? indice-1 : indice;
        return 1-.69*suave((ocaso*20-turno)/6);
    }

    interface Vertice { void poner(double x,double y,double z,int rgb,double alfa); }

    /** A más de cuatro bloques del suelo, sin marcas que se confundan con zonas de daño. */
    void pilares(double segundos, Vertice v) {
        if (presencia<=0) return;
        double noche=min(violeta,suave(ocaso));
        for (int i=0;i<PILARES.length;i++) {
            int x=PILARES[i][0], z=PILARES[i][1];
            double giro=i*PI/4+segundos*PI/4;
            for (int n=0;n<7;n++) {
                double u=(segundos/8+n*.618034+i*.17)%1;
                double a=giro+u*4+n*2.4;
                double r=3.64+.45*sin(PI*u);
                double px=x+r*cos(a), pz=z+r*sin(a), y=4.7+12*u;
                double f=sin(PI*u)*(.77*presencia-.38*violeta-.33*noche);
                double s=.13+.12*(n%3);
                destello(v,px,y,pz,s,0xFFDF83,f);
            }
            if (violeta<=0) continue;
            // Dos hilos con crestas que ascienden en sentidos opuestos.
            for (int lado=-1;lado<=1;lado+=2) {
                double px=0,py=0,pz=0,pf=0;
                int rgb=lado<0 ? 0x58DCFF : 0xBF89FF;
                for (int j=0;j<=28;j++) {
                    double u=j/28., a=lado*(giro+u*PI*2)+i;
                    double r=3.65+.35*sin(2*a);
                    double xx=x+cos(a)*r, zz=z+sin(a)*r;
                    double yy=5+u*11+.34*sin(3*a+segundos*PI);
                    double f=sin(PI*u)*(.76*violeta-.69*noche)*(.78+.22*cos(a*3));
                    if (j>0) {
                        v.poner(px,py,pz,rgb,pf);
                        v.poner(xx,yy,zz,rgb,f);
                        v.poner(xx,yy-.54,zz,rgb,0);
                        v.poner(px,py-.54,pz,rgb,0);
                    }
                    px=xx; py=yy; pz=zz; pf=f;
                }
            }
            // Ecos en las coronas, sin duplicar la gema orbital.
            if (noche>0) for (int lado=-1;lado<=1;lado+=2) {
                boolean lateral=abs(x)>abs(z);
                destello(v,x+(lateral ? lado*1.2 : 0),24.5,z+(lateral ? 0 : lado*1.2),
                    .74+.33*pulso,Orbitas.colorGema(15),noche*(.57+.28*pulso));
            }
        }
    }

    private static void destello(Vertice v,double x,double y,double z,double s,int rgb,double f) {
        for (int i=0;i<2;i++) {
            double dx=i==0 ? s*.54 : 0, dz=i==1 ? s*.54 : 0;
            v.poner(x-dx,y,z-dz,rgb,f*.48);
            v.poner(x,y+s*1.6,z,rgb,f);
            v.poner(x+dx,y,z+dz,rgb,f*.48);
            v.poner(x,y-s*1.6,z,rgb,f);
        }
    }
}
