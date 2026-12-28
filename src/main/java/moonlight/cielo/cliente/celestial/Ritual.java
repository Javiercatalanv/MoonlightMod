package moonlight.cielo.cliente.celestial;

/** Geometría en píxeles del altar. El visor de estudio llama a la misma función que el cliente. */
public final class Ritual {
    private Ritual() {}
    public interface Caja {
        void poner(double x,double y,double z,double w,double h,double fondo,double giro,int rgb,double alfa);
    }
    static double suave(double t) {
        double u=Math.max(0,Math.min(1,t));
        return u*u*(3-2*u);
    }
    public static void dibujar(double edad,double tiempo,Caja c) {
        double sube=suave(edad/14), y=7+sube;
        double pulso=.5+.5*Math.sin(tiempo*Math.PI/12);
        c.poner(8,y,8,6,1,3,0,0xf6b844,1);
        for(int lado:new int[]{-1,1}){
            oro(c,lado,y,3,1,3,1);
            oro(c,lado,y,2,2,2,1);
            oro(c,lado,y,1,3,2,2);
            oro(c,lado,y,1.5,5,1.5,1);
            oro(c,lado,y,2.5,6,1.75,1);
            oro(c,lado,y,3.75,7,1.25,1);
        }
        // Encendido sucesivo de las cuatro aristas del grabado.
        for(int i=0;i<4;i++){
            double f=suave((edad-2*i)/5);
            if(f>0){
                double a=i*Math.PI/2;
                c.poner(8+3.5*Math.sin(a),7.012,8+3.5*Math.cos(a),7*f,.045,.35,a,0xbaffff,f*(.55+.4*pulso));
            }
        }
        double s=suave((edad-3)/12);
        if(s<=0)return;
        double centro=9+s*(3.65+.45*Math.sin(tiempo*.115));
        double giro=tiempo*Math.PI/48;
        c.poner(8,7,8,.44,centro-7,.44,0,0x69faff,.85);
        for(int i=-2;i<=2;i++){
            double a=s*(i==0?4:Math.abs(i)==1?2.6:1.1);
            int color=switch(i){case -2 -> 0x791584;case -1 -> 0xb217a5;case 0 -> 0xec15ba;case 1 -> 0xff80e6;default -> 0xffd6fc;};
            c.poner(8,centro+(i-.5)*s,8,a,s,a,giro,color,1);
        }
        for(int k=0;k<4;k++){
            double a=giro+k*Math.PI/2;
            c.poner(8+2*s*Math.cos(a),centro-.27*s,8-2*s*Math.sin(a),.12*s,.54*s,.6*s,giro+k*Math.PI/2,0xffffff,.62+pulso*.35);
        }
        double haz=suave((edad-9)/7)*(1-suave((edad-23)/15));
        if(haz>0){
            for(int j=0;j<3;j++){
                double w=(1+j*1.45)*haz;
                c.poner(8,centro,8,w,74*suave((edad-9)/10),w,giro, j==0?0xe5ffff:0x53dfff,haz*(j==0?.84:.14));
            }
        }
        for(int i=0;i<6;i++){
            double a=i*Math.PI/3-tiempo*.042;
            double r=6+1.5*Math.cos(a*2);
            double w=s*(.19+.16*Math.sin(tiempo*.19+i));
            c.poner(8+r*Math.cos(a),12+3*Math.sin(a*2+tiempo*.09),8+r*Math.sin(a),w,w*1.7,w,a,i%2==0?0x88ffff:0xffdb72,.84);
        }
    }
    private static void oro(Caja c,int lado,double y,double x,double z,double ancho,double alto){
        c.poner(8+lado*(8-x-ancho*.5),y+z,8,ancho,alto,2,0,0xf5b53a,1);
    }
}
