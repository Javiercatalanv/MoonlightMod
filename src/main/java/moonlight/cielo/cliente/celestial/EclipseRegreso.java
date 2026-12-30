package moonlight.cielo.cliente.celestial;

import static java.lang.Math.*;

/**
 * Tiempo sincronizado de la acción, en ticks, con fracción de cuadro. `regresa` va de 0 a 1 en el desenlace: las gemas vuelven a encenderse y el
 * anillo termina de dar la vuelta que venía adelantando, así el cielo normal sigue sin ningún salto.
 */
public record EclipseRegreso(long inicio, double edad, double regresa) {
    public EclipseRegreso(long inicio, double edad) { this(inicio, edad, 0); }
    public static final int ARISE=600, LLEGADA=652, REGRESO=15;
    private static final int[] ORDEN={14,8,1,13,3,12,10,2,11,9,4,0,6,5,7};
    private static final double VUELTA=2*PI;
    public static int gema(int paso){ return ORDEN[paso]; }
    public static int apagada(int paso){ return 36+paso*33; }
    public static double suave(double u){ u=max(0,min(1,u)); return u*u*(3-2*u); }
    public double reloj(){ return (Math.floorMod(inicio,9600L)+edad)/20; }
    public double brillo(int id) {
        for(int i=0;i<ORDEN.length;i++) if(ORDEN[i]==id) return max(1-suave((edad-apagada(i)+10)/10), suave(regresa*2-i/15.));
        return 1;
    }
    public int luces(){
        int n=1;
        for(int i=0;i<ORDEN.length;i++) if(edad<apagada(i)) n++;
        return n;
    }
    public double oscuridad(){ return suave(edad/ARISE); }
    public double pulso(){ return suave((edad-468)/40)*(.72+.28*cos((edad-ARISE)*PI/18)); }
    public static double anguloBase(double tiempo){ return 7*PI/4+.47-1.5*tiempo*PI/40; }
    public double adelanto(){
        double a=anguloBase((Math.floorMod(inicio,9600L)+ARISE)/20.)-3*PI/4;
        a-=VUELTA*floor(a/VUELTA);
        return a*suave(edad/ARISE)+(VUELTA-a)*suave(regresa);
    }
    public double angulo(){ return anguloBase(reloj())-adelanto(); }
    public double descenso(){ return suave((edad-ARISE)/(LLEGADA-ARISE)); }
    public record Punto(double x,double y,double z) {}
    /** Punto inicial sobre el mismo rayo que la gema del cielo. Coordenadas relativas al centro del santuario. */
    public Punto posicion(Punto ojo) {
        double t=(Math.floorMod(inicio,9600L)+ARISE)/20.;
        double giro=toRadians(-32+6*sin(t*PI/60+1));
        double x=45*cos(3*PI/4), y=45*.44*sin(3*PI/4);
        double u=x*cos(giro)-y*sin(giro), v=x*sin(giro)+y*cos(giro);
        double k=descenso(), s=1-k;
        if(k==1) return new Punto(0,12,-36);
        return new Punto(s*(ojo.x+u)+9*sin(PI*k),s*(ojo.y+100*Orbitas.SEN+v*Orbitas.COS)+12*k,
            s*(ojo.z-100*Orbitas.COS+v*Orbitas.SEN)-36*k);
    }
    /** Trazos decorativos hacia el portador. Desde la proyección de la gema hasta sus pies. */
    public void sombra(double x,double z,Orbitas.Punto p){
        double avance=suave((edad-LLEGADA)/30);
        if(avance<=0) return;
        double largo=hypot(x,z+36);
        if(largo<.01) return;
        double nx=-(z+36)/largo,nz=x/largo;
        for(int rama=-1;rama<=1;rama++){
            double ax=0,az=-36;
            for(int j=1;j<=32;j++){
                double u=min(avance,j/32.), d=(rama*1.35+.29*sin(81*u+rama))*sin(PI*u);
                double bx=x*u+nx*d,bz=-36+(z+36)*u+nz*d;
                double w=rama==0?.34:.09;
                int color=rama==0?0xc9130926:0x996643a4;
                p.poner(ax-nx*w,az-nz*w,color); p.poner(bx-nx*w,bz-nz*w,color);
                p.poner(bx+nx*w,bz+nz*w,color); p.poner(ax+nx*w,az+nz*w,color);
                ax=bx;az=bz;
                if(u>=avance) break;
            }
        }
    }
}
