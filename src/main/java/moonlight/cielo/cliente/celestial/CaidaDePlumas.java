package moonlight.cielo.cliente.celestial;
import java.util.function.Consumer;
import static java.lang.Math.*;
/** Qué pluma se suelta en cada tick del cierre y cómo cae. Es de ChatGPT, tal como la probó: solo cuentas. La dibuja `PlumasDelCierre`. */
final class CaidaDePlumas {
    public enum Fase { RECONOCIMIENTO, PRIMERO, PAUSA, SEGUNDO, ESPERA, CAIDA, FIN }
    public record Origen(double x,double y,double z) {}
    public interface Ala { Origen punto(String hueso,double distancia); }
    public record Mota(int tipo,double x,double y,double z,double angulo,double tam,double alfa){}
    private record Evento(Fase fase,int t,int ala,int lado,int pluma,boolean extra){}
    private static final Evento[] LISTA={
        new Evento(Fase.RECONOCIMIENTO,26,3,1,6,false),new Evento(Fase.RECONOCIMIENTO,39,2,-1,5,true),
        new Evento(Fase.PRIMERO,36,2,1,7,false),new Evento(Fase.PRIMERO,41,1,-1,5,true),
        new Evento(Fase.PRIMERO,48,3,-1,8,false),new Evento(Fase.PAUSA,9,2,1,5,true),
        new Evento(Fase.SEGUNDO,33,1,1,5,false),new Evento(Fase.SEGUNDO,35,2,-1,7,false),
        new Evento(Fase.SEGUNDO,38,3,1,7,true),new Evento(Fase.SEGUNDO,41,1,-1,5,true),
        new Evento(Fase.SEGUNDO,45,2,1,6,false),new Evento(Fase.SEGUNDO,49,3,-1,8,true),
        new Evento(Fase.ESPERA,6,2,-1,6,false),new Evento(Fase.ESPERA,14,1,1,4,true),
        new Evento(Fase.ESPERA,34,3,1,7,false),new Evento(Fase.ESPERA,57,1,-1,4,true),
        new Evento(Fase.CAIDA,6,2,1,7,false),new Evento(Fase.CAIDA,11,2,-1,5,true)};
    private record Vuelo(Origen p,int lado,long inicio,int id,boolean bajo){}
    private final Vuelo[] vivos=new Vuelo[LISTA.length];
    private int serie=-1,prev=-1;
    private long ultimo=Long.MIN_VALUE;
    public void limpiar(){java.util.Arrays.fill(vivos,null);serie=prev=-1;ultimo=Long.MIN_VALUE;}
    public void paso(int s,Fase fase,int t,long ahora,boolean bajo,Ala ala){
        if(fase==Fase.FIN){limpiar();return;}
        if(s<serie||ahora<ultimo||t<0||s==serie&&t<=prev)return;
        if(s!=serie){prev=t==0?-1:t;serie=s;}
        ultimo=ahora;
        for(int i=0;i<LISTA.length;i++){
            Evento e=LISTA[i];
            if(e.fase!=fase||bajo&&e.extra||e.t<=prev||e.t>t||t-e.t>1)continue;
            String n="pluma_"+(e.ala==1?"":e.ala+"_")+(e.lado==1?"izq":"der")+"_0_"+e.pluma;
            Origen p=ala.punto(n,e.ala==1?1.8:e.ala==2?2.1:1.65);
            if(p!=null)vivos[i]=new Vuelo(p,e.lado,ahora,i,bajo);
        }
        prev=t;
    }
    public void dibujar(double ahora,double suelo,Consumer<Mota> salida){
        for(int i=0;i<vivos.length;i++){
            Vuelo v=vivos[i]; if(v==null)continue;
            double t=ahora-v.inicio;
            if(t<0||t>=46)continue;
            double u=t/46, phase=i*2.39996;
            double x=v.p.x+v.lado*(1.3*(1-exp(-t*.07))+.42*(sin(t*.17+phase)-sin(phase)));
            double y=v.p.y+.23*(1-exp(-t*.4))-.065*t+.1*sin(t*.24)*sin(phase);
            double z=v.p.z+.34*(cos(phase)-cos(phase+t*.145))-.017*t;
            double a=min(1,t/3)*min(1,(46-t)/12)*max(0,min(1,(y-suelo-.08)/.4));
            if(a<=0)continue;
            salida.accept(new Mota(0,x,y,z,v.lado*(.9+sin(t*.17+phase)*.82),.58+.07*cos(phase),a));
            if(!v.bajo)for(int j=0;j<4;j++){
                double q=(t+4*j)%16/16;
                salida.accept(new Mota(1,x+q*.48*sin(phase+j*2),y+q*.82,z+.28*q*cos(j+phase),q*.8,.11+.06*sin(PI*q),a*sin(PI*q)));
            }
        }
    }
}
