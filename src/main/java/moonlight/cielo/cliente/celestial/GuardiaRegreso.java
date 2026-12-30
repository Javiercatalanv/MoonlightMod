package moonlight.cielo.cliente.celestial;

import static java.lang.Math.*;
import static moonlight.cielo.cliente.celestial.EclipseRegreso.suave;

/** Propuesta visual local. Reloj relativo al ARISE, eje -Z hacia la amenaza.
 * No genera entidades ni modifica colisiones, objetivos o daño. */
public final class GuardiaRegreso {
    public static final int TOTAL=5;
    public static final int IMPACTO=105;
    private GuardiaRegreso(){}
    public record Guardia(double x,double z,double rumbo,double portal,double altura,
            double escudo,double retroceso,double luz) {}
    public static int inicio(int i) {
        if(i<0 || i>=TOTAL) throw new IllegalArgumentException("Caballero fuera de formación");
        return 7+abs(i-2)*5;
    }
    public static Guardia muestra(int i,double t) {
        double a=(i-2)*.332;
        double u=t-inicio(i);
        double onda=t-IMPACTO-abs(i-2)*2;
        double empuje=onda<0?0:sin(min(PI,onda*.18))*exp(-onda*.10);
        double arriba=suave((u-3)/21);
        return new Guardia(4.2*sin(a),-4.2*cos(a),a,
            suave(u/5)*(1-suave((u-26)/15)),arriba,suave((u-19)/13),
            empuje,onda<0?0:exp(-onda*.083));
    }
    public static double radio(double t){return 10*suave(t/29);}
    public static double onda(double t){return suave(t/3)*(1-suave((t-9)/20));}
    public static double sombra(double t){return suave((t+45)/38);}
    public static double pulso(double t){return suave((t-78)/26)*(1-suave((t-IMPACTO)/17));}
    /** El adaptador resuelve el relieve y la profundidad en el suelo. */
    public static void suelo(double t, Orbitas.Punto p) {
        double s=sombra(t);
        if(s<=0)return;
        for(int j=0;j<13;j++){
            double a=(j-6)*.107;
            double d=s*(1.7+1.2*sin(j*3.26)+2.1*suave((t+14)/20));
            double x=0,z=0;
            for(int k=1;k<=12;k++){
                double u=k/12., w=.105*(1-u*.94);
                double b=d*u, y=b*sin(a)+.068*sin(k*34+j),v=b*cos(a);
                p.poner(x-w,z,0xfb100923);p.poner(y-w,v,0xfb100923);
                p.poner(y+w,v,0xfb100923);p.poner(x+w,z,0xfb100923);
                x=y;z=v;
            }
        }
        if(onda(t)>0){
            double r=radio(t);
            cinta(p,0,0,r,.20,0x291239,onda(t));
            cinta(p,0,0,r+.14,.032,0xDCA5FF,onda(t));
        }
        for(int i=0;i<TOTAL;i++){
            Guardia g=muestra(i,t);
            double u=g.portal;
            if(u<=0) continue;
            cinta(p,g.x,g.z,.32*u,.32*u,0x0C0820,.99);
            cinta(p,g.x,g.z,.60*u,.042,0xBC69FF,u);
            cinta(p,g.x,g.z,.76*u,.013,0xFADCB3,u);
        }
    }
    private static void cinta(Orbitas.Punto p,double x,double z,double r,double w,int rgb,double a) {
        int color=rgb|((int)round(255*a)<<24);
        int n=r>1?96:32;
        for(int i=0;i<n;i++)for(int j=0;j<4;j++){
            double ang=(i+(j<2?0:1))*2*PI/n;
            double d=max(0,r+(j==1||j==2?w:-w));
            p.poner(x+d*cos(ang),z+d*sin(ang),color);
        }
    }
}
