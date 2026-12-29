package moonlight.cielo.cliente.celestial;

import moonlight.cielo.logica.celestial.*;

public class PruebaSenales {
    static int puntos, casos;
    static void punto(double x,double y,double z,int color,double alfa) {
        if (!Double.isFinite(x+y+z+alfa) || alfa < 0 || alfa > 1) throw new AssertionError(alfa);
        puntos++;
    }
    static void verificar(boolean visible) {
        if ((puntos>0)!=visible || puntos%4!=0) throw new AssertionError(puntos);
        puntos=0;
        casos++;
    }
    public static void main(String[] args) {
        for(int signo : new int[]{-1,1}) for(int i=0;i<=4*Prision.ESTALLA;i++) {
            double t=i/4., a=Prision.abertura(175,signo,t);
            SenalesIII.jaula((x,y,z,c,f)->{
                punto(x,y,z,c,f);
                if (y>.14 && Math.abs(Tajo.diferencia(Math.toDegrees(Math.atan2(-x,z)),a)) < Prision.ABERTURA-1e-6)
                    throw new AssertionError("Barra en la abertura en "+t);
            },t,-Math.toRadians(a),Prision.RADIO,i%3,-Math.toRadians(355));
            verificar(t<Prision.ESTALLA);
        }
        for(int i=0;i<=4*Accion.ORBITAS.dura();i++) {
            double t=i/4.;
            SenalesIII.descarga(PruebaSenales::punto,t,1,0);
            verificar(Juicio.quema((int)t));
            SenalesIII.estrella(PruebaSenales::punto,t,1,0);
            verificar(t<Accion.JUICIO.aviso+Accion.JUICIO.ejecuta);
            SenalesIII.llegada(PruebaSenales::punto,t);
            verificar(t<Accion.ORBITAS.aviso);
            int cuerpos=0;
            for(int n=0;n<Astros.anillos();n++){
                cuerpos+=Astros.cuerpos(n);
                SenalesIII.pista(PruebaSenales::punto,t,Astros.radio(n,t),false);
                verificar(t<Astros.FIN);
                double r=Astros.sigue(n,t);
                if(r>=0) SenalesIII.pista(PruebaSenales::punto,t,r,true);
                verificar(r>=0 && t<Astros.FIN);
            }
            if(cuerpos!=23) throw new AssertionError(cuerpos);
        }
        System.out.println(casos+" controles de geometría y tiempos correctos.");
    }
}
