package moonlight.cielo.logica.eclipse;
import static moonlight.cielo.logica.eclipse.CoronaEquilibrio.Poder.*;
import moonlight.cielo.logica.eclipse.CoronaEquilibrio.*;
/** Estado por UUID. Todas las llamadas pertenecen al hilo del servidor. */
public final class Eclipse {
    public static final int DURACION=180, RECARGA=1800;
    public enum Arma { LUNARIS, ARCO, OTRA }
    public record Resultado(double extraSolicitado,double curacionSolicitada){}
    private static final Resultado NADA=new Resultado(0,0);
    private final CoronaEquilibrio corona;
    private long inicio=-1, listo, reloj;
    private double reserva;
    public Eclipse(long base,long guardado){
        if(guardado<0)throw new IllegalArgumentException();
        corona=new CoronaEquilibrio(base); listo=guardado;
    }
    public long inicio(){return inicio;}
    public boolean activo(long t){return abierto()&&t>=inicio&&t<inicio+DURACION;}
    public float atacar(long t,float golpe){return activo(t)?golpe*1.15F:golpe;}
    public float resistir(long t,float golpe){return activo(t)?golpe*.8F:golpe;}
    public long listo(){return listo;}
    public Estado estado(long t){avanzar(t);return corona.estado(t);}
    public boolean abierto(){return inicio>=0;}
    private void avanzar(long t){
        if(t<reloj||t>Long.MAX_VALUE-RECARGA)throw new IllegalArgumentException();
        reloj=t;
    }
    private void cerrar(){inicio=-1;reserva=0;}
    public void cancelar(long t){avanzar(t);cerrar();corona.interrumpir(t);}
    public boolean activar(long t,Poder p,boolean equipada){
        avanzar(t);
        if(!equipada){cancelar(t);return false;}
        return !abierto()&&corona.activar(t,p,true);
    }
    public Golpe recibir(long t,Tipo tipo,double dano,boolean equipada,boolean juramento,Arma mano){
        avanzar(t);
        if(!equipada)cancelar(t);
        Golpe g=corona.golpe(t,tipo,dano,equipada);
        if(!abierto()&&juramento&&t>=listo&&g.defensa()==UNION&&g.evitado()>=1
            &&(mano==Arma.LUNARIS||mano==Arma.ARCO)){
            inicio=t; listo=t+RECARGA; reserva=Math.min(4,g.evitado()/2);
        }
        return g;
    }
    /** Llamar al inicio de cada tick antes de entradas. Descontar la vida faltante. */
    public Resultado paso(long t,boolean valido){
        avanzar(t);
        if(!valido){cancelar(t);return NADA;}
        if(abierto()&&t>=inicio+DURACION){
            double cura=reserva/2;cerrar();return new Resultado(0,cura);
        }
        return NADA;
    }
    /** Un impacto directo confirmado o flecha propia. El adaptador filtra blancos y procedencia. */
    public Resultado impacto(long t,Arma arma,long disparo,boolean elegible){
        avanzar(t);
        if(!abierto()||t>=inicio+DURACION||!elegible)return NADA;
        if(arma!=Arma.LUNARIS && !(arma==Arma.ARCO&&disparo>=inicio&&disparo<=t))return NADA;
        double extra=reserva;cerrar();return new Resultado(extra,0);
    }
}
