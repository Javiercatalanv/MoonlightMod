package moonlight.cielo.cliente.celestial;

import static java.lang.Math.*;
import static moonlight.cielo.cliente.celestial.EclipseRegreso.suave;

/** Solo dibujo. El llamador proporciona el origen, radio, estado y progreso del servidor.
 * Coordenadas en bloques, Y positivo arriba. Emisión por cuadriláteros. */
public final class LuzFinal {
    private LuzFinal(){}
    @FunctionalInterface public interface Malla {
        void punto(double x,double y,double z,int rgb,double opacidad);
    }
    private static final double TAU=PI*2;
    private static final int MIEL=0xFFD688, LILA=0xBC92FF, HIELO=0x8CFAFF, BLANCO=0xFFFADE;
    private static final int[] COLORES={0x83F4FE,0xFFCF70,0xD5A0FF,0xFF94BD};
    public static int color(int id){return COLORES[id];}
    private static void arco(Malla m,double x,double y,double z,double r,double w,double a,double b,int c,double f,boolean plano){
        for(int i=0;i<4;i++){
            double t=i<2?a:b,d=r+((i==1||i==2)?w:-w);
            m.punto(x+d*cos(t),y+(plano?0:d*sin(t)),z+(plano?d*sin(t):0),c,f);
        }
    }
    /** Símbolo frontal. Usar en las cuatro caras del mismo obelisco. */
    public static void sello(Malla m,int id,double t,double rotura){
        if(id<0||id>=4)throw new IllegalArgumentException();
        double u=suave(rotura), f=1-u;
        if(f<=0)return;
        int c=COLORES[id];
        for(int j=0;j<48;j++){
            double a=TAU*j/48+t*.012;
            double r=.79+.65*u;
            arco(m,0,0,.004,.25,.25,a,a+TAU/48,0x180E32,f,false);
            arco(m,0,0,0,r,.055,a,a+TAU/48,0x21132F,f,false);
            if(j%12<10)arco(m,0,0,.009,r,.023,a,a+TAU/48,c,f,false);
        }
        for(int j=0;j<4;j++) {
            double a=j*PI/2;
            arco(m,0,0,.02,.64+.87*u,.026,a,a+PI/2,MIEL,f,false);
        }
        for(int j=0;j<=id;j++){
            double x=(j-id*.5)*.221;
            for(int k=0;k<4;k++)arco(m,x,.02,.038,.055,.055,k*PI/2,(k+1)*PI/2,BLANCO,f,false);
        }
        if(u>0)for(int j=0;j<36;j++){
            double a=2.4*j+u*.37,r=.55+u*(1.3+j%7*.31);
            arco(m,0,-u*u,.1+u*(j%6)*.21,r,.13,a,a+.053,j%2==0?c:MIEL,f,false);
        }
    }
    /** Domo con costillas y borde en el suelo. Se puede omitir la trama en detalle bajo. */
    public static void barrera(Malla m,double radio,double carga,double golpe,double t,boolean detalle){
        double u=suave(carga),g=suave(golpe);
        if(u==0 || !(radio>0))return;
        int n=detalle?64:32;
        for(int i=0;i<n;i++){
            double a=TAU*i/n,b=TAU*(i+1)/n;
            arco(m,0,.045,0,radio,.095,a,b,0x271347,u,true);
            arco(m,0,.06,0,radio,.037,a,b,HIELO,u,true);
            if(i%(n/8)==0)for(int j=0;j<15;j++){
                for(int k=0;k<4;k++){
                    double h=u*PI/30*(j+(k<2?0:1)),r=radio*cos(h);
                    double w=a+(k==1||k==2?.012:-.012);
                    m.punto(r*cos(w),radio*sin(h)+.04,r*sin(w),j%5==0?MIEL:LILA,u*.85);
                }
            }
        }
        if(!detalle)return;
        for(int i=0;i<32;i++)for(int j=0;j<9;j++){
            double fuerza=u*(.09+.05*cos(i*2.4+j+t*.08)+.27*g);
            for(int k=0;k<4;k++){
                int fila=j+(k<2?0:1);
                double h=u*PI/18*fila, r=radio*.988*cos(h);
                double a=(i+fila*.5+(k==1||k==2?1:0))*TAU/32;
                m.punto(r*cos(a),radio*.988*sin(h),r*sin(a),g>.6?HIELO:0x7543D9,fuerza);
            }
        }
    }
    /** Frente de luz. Nunca determina la zona segura ni resuelve daño. */
    public static void onda(Malla m,double radio,double altura,double opacidad,boolean detalle){
        if(!(radio>0)||opacidad<=0)return;
        int n=detalle?128:64;
        double f=min(1,opacidad);
        for(int j=0;j<n;j++){
            double a=TAU*j/n,b=TAU*(j+1)/n;
            arco(m,0,.09,0,radio,min(.21,radio*.16),a,b,BLANCO,f,true);
            for(int i=0;i<4;i++){
                double h=i==1||i==2?1:0,w=i<2?a:b;
                double r=radio+h*.4;
                m.punto(r*cos(w),.10+h*altura*(1+.18*sin(w*13)),r*sin(w),MIEL,.26*f);
            }
        }
    }
}
