package moonlight.cielo.cliente.celestial;

import static java.lang.Math.*;
import moonlight.cielo.logica.Meteorito.Punto;
import moonlight.cielo.logica.celestial.Accion;

/** Luz que responde al altar y recorre el santuario. Tiempo local de APARICION en ticks. */
final class EntradaLunar {
    private EntradaLunar() {}
    private static final Punto Y = new Punto(0,1,0);
    private static final int ORO=0xFFCC66, HIELO=0x80DAFF, PERLA=0xFFFAE9;
    private static double curva(double x) {
        x=clamp(x,0,1);
        return x*x*(3-2*x);
    }
    static double pulso(double t) { return curva(t/6)*curva((15-t)/9); }
    static double revela(double t) { return curva((t-8)/10); }

    private static Punto radial(double a,double r) { return new Punto(cos(a)*r,0,sin(a)*r); }

    private static void banda(Filigranas.Luz l,Punto p,Punto q,Punto u,Punto v,int color,double f,double g) {
        l.punto(p.resta(u),color,f); l.punto(p.suma(u),color,f);
        l.punto(q.suma(v),color,g); l.punto(q.resta(v),color,g);
    }

    static void dibujar(Filigranas.Luz l,double t,Punto altar,int detalle) {
        if (t<=0 || t>=Accion.APARICION.dura()) return;
        // Haz hueco. La punta toca la corona antes de que parta la corriente.
        double baja=curva((t-2)/6), fuerza=curva((t-2)/4)*curva((21-t)/11);
        if (fuerza>0) for(int i=0;i<16;i++) {
            double a=i*PI/8+t*.043;
            Punto p=altar.suma(Y.escala(42*(1-baja))).suma(radial(a,.48));
            Punto q=altar.suma(Y.escala(48)).suma(radial(a,2.7));
            Punto w=radial(a+PI/2,.098);
            banda(l,p,q,w,w.escala(5.6),i%4==0?ORO:HIELO,fuerza*(i%4==0?.78:.21),0);
        }
        if(t>7 && t<23) for(int i=0;i<3;i++) {
            Punto previo=null;
            double brillo=0;
            for(int j=0;j<=32;j++) {
                double u=j/32., a=2*PI*i/3+u*7-t*.35;
                double f=curva((t-7-8*u)/2)*curva((14+9*u-t)/6);
                Punto p=altar.escala(1-u).suma(new Punto(sin(a)*(.32+u),2.6*u+sin(PI*u)*(4+.65*cos(a)),0));
                if(j>0 && (f>0 || brillo>0)) {
                    Punto w=Y.escala(i==0?.112:.064);
                    banda(l,previo,p,w,w,i==0?ORO:HIELO,brillo*.81,f*.81);
                }
                previo=p;
                brillo=f;
            }
        }
        // Los haces se apartan del rostro al abrirse las alas.
        double abre=curva((t-15)/12);
        if(t>8 && t<40) for(int i=0;i<24;i++) {
            double a=i*PI/12+t*.044, r=.62+abre*3.3, k=curva((t-8)/6)*curva((40-t)/18);
            Punto p=radial(a,r).suma(Y.escala(.16+abre*3));
            Punto q=radial(a,r*1.4).suma(Y.escala(15+6*sin(i*2.4)));
            Punto w=radial(a+PI/2,r*(i%3==0?.017:.123));
            banda(l,p,q,w,w.escala(1.4),i%3==0?PERLA:HIELO,k*(i%3==0?.55:.085),0);
        }
        if (t>22 && t<48) {
            double u=(t-22)/26, r=.45+7.3*(1-pow(1-u,3));
            for(int i=0;i<48;i++) {
                double a=i*PI/24+t*.023,b=a+PI/24;
                Punto p=radial(a,r).suma(Y.escala(.32+.55*u));
                Punto q=radial(b,r).suma(Y.escala(.32+.55*u));
                double f=sin(PI*u)*.56;
                banda(l,p,q,radial(a,.046),radial(b,.046),i%3==0?HIELO:ORO,f,f);
            }
        }
        for(int i=0;i<detalle;i++) pluma(l,t,i);
    }

    private static void pluma(Filigranas.Luz l,double t,int i) {
        double u=(t-9-i%6*1.6)/(32+i%4*2);
        if(u<=0 || u>=1) return;
        double k=sin(PI*u), a=i*2.39996+u*1.8, r=2.45+.43*(i%4)+u*2.2;
        Punto p=radial(a,r).suma(Y.escala(.15+u*(4.8+.67*(i%5))));
        Punto eje=Y.escala(.58).suma(radial(a+PI/2,.52*cos(i+u*5)));
        Punto lado=radial(a+u*4,1);
        for(int j=0;j<6;j++) {
            double v=j/6., b=(j+1)/6.;
            Punto de=p.suma(eje.escala(v)), hasta=p.suma(eje.escala(b));
            banda(l,de,hasta,lado.escala(.018),lado.escala(.012),ORO,k,k);
            for(int signo=-1;signo<=1;signo+=2) {
                Punto borde=lado.escala(signo*.135*sin(PI*(v+.083)));
                Punto base=de.suma(eje.escala(.04));
                int color=signo>0?PERLA:0xB79BFF;
                l.punto(base,color,k*.85); l.punto(hasta,color,k*.85);
                l.punto(hasta.suma(borde).suma(eje.escala(.12)),color,k*.32);
                l.punto(base.suma(borde).suma(eje.escala(.1)),color,k*.48);
            }
        }
    }
}
