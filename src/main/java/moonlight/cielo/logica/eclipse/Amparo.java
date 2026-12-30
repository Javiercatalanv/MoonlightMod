package moonlight.cielo.logica.eclipse;

/** Muestreo visual sin estado. Tiempos relativos al inicio confirmado de Eclipse. */
public final class Amparo {
    public record Cuadro(double pose, double opacidad, double pulso, boolean cuerpos) {}
    private static double curva(double x) {
        x=Math.max(0,Math.min(1,x));
        return x*x*(3-2*x);
    }
    public static Cuadro ver(double t,double fin,boolean primeraPersona,boolean reducido,boolean visible) {
        // fin = +infinito mientras la elección esté abierta. Si se cancela, visible=false.
        if(!visible||!Double.isFinite(t)||t<0||t>=30||t>=fin+3||Double.isNaN(fin))
            return new Cuadro(0,0,0,false);
        double pose=Math.min(t,fin);
        double a=curva(pose/7)*(1-curva((pose-20)/10))*(1-curva((t-fin)/3));
        boolean cuerpos=!primeraPersona&&!reducido;
        double pulso=curva((pose-7)/4)*(1-curva((pose-19)/4))*a;
        return new Cuadro(pose,cuerpos?.92*a:0,pulso,cuerpos&&a>0);
    }
}
