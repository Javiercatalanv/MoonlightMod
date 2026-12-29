package moonlight.cielo.cliente.celestial;
import moonlight.cielo.logica.Meteorito;
import moonlight.cielo.logica.Meteorito.Punto;
import static java.lang.Math.*;
import java.io.*;

public class PruebaFX {
    static DataOutputStream out=new DataOutputStream(new BufferedOutputStream(System.out));
    static int n, total;
    static void v(double x,double y,int rgb,double f){
        if (!Double.isFinite(x+y+f)||f<0||f>1.001) throw new AssertionError();
        try {
            out.writeFloat((float)x); out.writeFloat((float)y);
            for(int i=16;i>=0;i-=8)out.writeFloat((float)(f*((rgb>>i)&255)));
        }catch(Exception e){throw new RuntimeException(e);}
        n++; total++;
    }
    static void fin()throws Exception {
        if(n%4!=0)throw new AssertionError();
        out.writeFloat(-99999); n=0;
    }
    static Punto filo(double a,double r){return new Punto(r*cos(a),r*sin(a)*.52,0);}
    public static void main(String[] args)throws Exception {
        for(int frame=0;frame<240;frame++){
            double t=frame/6.;
            double e=t-17;
            if(e<0){
                double q=-e*.5;
                Punto c=Meteorito.lugar(q);
                Filigranas.Luz l=(p,rgb,f)->v((p.x()-c.x()-.23*(p.z()-c.z()))*34+180,(c.y()-p.y())*29+181+e*3,rgb,f);
                Filigranas.fuego(l,q,4,1);
                Meteorito.roca(q,4,(x,y,z,u,w,r,g,b,a)->l.punto(new Punto(x,y,z),0xFC712A,.038+.048*r));
            }else Filigranas.incendio((p,c,f)->v(p.x()*42+180,211-45*p.y()+14*p.z(),c,f),e,4);
            fin();
            for(int i=0;i<3;i++){
                int j=i;
                double s=t%20;
                Filigranas.Luz l=(p,c,f)->v(264+47*p.z()+j*15,70+62*j-58*p.y()-7*p.z(),c,f);
                Filigranas.pluma(l,s,i,min(4.2,s*1.2),1);
                for(int h=-1;h<=1;h+=2){
                    l.punto(new Punto(0,0,-.85),0xEABFFF,.25);
                    l.punto(new Punto(0,h*.23,-.26),0xC98FFF,.32);
                    l.punto(new Punto(0,h*.15,.35),0xCE96FF,.24);
                    l.punto(new Punto(0,0,.85),0xFFF5DF,.62);
                }
            }
            fin();
            for(int j=0;j<2;j++){
                int c=j==0?0x55EDFF:0xDBACFF;
                Filigranas.Luz l=(p,r,f)->v(180+65*p.x(),135+65*p.y(),r,f);
                for(int h=0;h<30;h++){
                    double b=t-h/6., a=b*.39+j*PI, k=pow(1-h/30.,2);
                    l.punto(filo(a,1.46),c,0);l.punto(filo(a-.065,1.46),c,0);
                    l.punto(filo(a-.065,2.25),c,k*.93);l.punto(filo(a,2.25),c,k);
                    if(floor(b*1.5)!=floor((b-.1666667)*1.5))Filigranas.daga(l,filo(a,1),filo(a,2.25),b,h/6.,c);
                }
            }
            fin();
            Filigranas.gravedad((p,c,f)->v(275+33*p.x(),193-32*p.y()+14*p.z(),c,f),t/40,6);
            fin();
            boolean sube=t<20;
            Filigranas.agua((p,c,f)->v(275+133*p.x(),201-79*p.y()+36*p.z(),c,f),sube?t/20:(t-20)/10,sube,1.2);
            fin();
        }
        out.flush();System.err.println(total+" vertices");
    }
}
