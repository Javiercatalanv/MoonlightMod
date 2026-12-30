package moonlight.cielo.cliente.celestial;
import static java.lang.Math.*;
import static moonlight.cielo.cliente.celestial.EclipseRegreso.suave;

/** Boceto visual determinista. Reloj local del montaje, sin lógica de victoria ni de inventario. */
public final class Equilibrio {
    private Equilibrio(){}
    public static final int UNION=116, CORONA=170, EQUIPAR=305, ORDEN=394, FIN=480;
    public record Punto(double x,double y,double z){}
    public record Estado(double reunir,double formar,double equipar,double disolver,double despedida){}
    public static Estado estado(double t) {
        return new Estado(suave((t-24)/92),suave((t-UNION)/54),suave((t-254)/51),
                suave((t-86)/48),suave((t-ORDEN-7)/51));
    }
    public static double saludo(double t,int i){
        return suave((t-EQUIPAR-7-abs(2-i)*5)/24);
    }
    /** Interpola entre el anclaje del personaje y el centro del broche. */
    public static Punto hilo(Punto desde,Punto hasta,double tiempo,int lado){
        double k=estado(tiempo).reunir(), r=sin(PI*k), a=k*PI*3;
        if(k==1)return hasta;
        return new Punto(desde.x+(hasta.x-desde.x)*k+lado*.56*r*cos(a),
                         desde.y+(hasta.y-desde.y)*k+r*(.63+lado*.52*sin(a)),
                         desde.z+(hasta.z-desde.z)*k+lado*.52*r*cos(a));
    }
}
