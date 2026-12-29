package moonlight.cielo.cliente.celestial;

import moonlight.cielo.logica.celestial.*;
import static java.lang.Math.*;

/**
 * Geometría local. Los centros, la dirección, el ángulo de escape y los radios
 * proceden de la simulación compartida. No selecciona objetivos ni calcula daño.
 */
final class SenalesIII {
    interface Malla { void punto(double x,double y,double z,int rgb,double alfa); }
    private static final int TINTA=0x17152F, PERLA=0xFFF4D9, ORO=0xFFBC53,
        HIELO=0x68EEFF, VIOLETA=0xAA82FF;
    private static final double VUELTA=2*PI;
    private SenalesIII() {}

    private static void polar(Malla m,double a,double r,double y,int rgb,double f) {
        m.punto(sin(a)*r,y,cos(a)*r,rgb,f);
    }
    private static void arco(Malla m,double a,double b,double r,double w,double y,int c,double f) {
        polar(m,a,r-w,y,c,f); polar(m,b,r-w,y,c,f);
        polar(m,b,r+w,y,c,f); polar(m,a,r+w,y,c,f);
    }
    private static void linea(Malla m,double x,double z,double u,double v,double w,double y,int c,double f) {
        double s=w/max(.000001,hypot(u-x,v-z)),dx=(v-z)*s,dz=(x-u)*s;
        m.punto(x-dx,y,z-dz,c,f); m.punto(x+dx,y,z+dz,c,f);
        m.punto(u+dx,y,v+dz,c,f); m.punto(u-dx,y,v-dz,c,f);
    }

    static void estrella(Malla m,double t,double dx,double dz) {
        if(t<0 || t>=Accion.JUICIO.aviso+Accion.JUICIO.ejecuta) return;
        double h=toRadians(27), k=min(1,t/Accion.JUICIO.aviso), r=1.3+3.6*k;
        Malla cielo=(x,y,z,c,f)->{
            double d=-88*cos(h)+y*sin(h);
            m.punto(dx*d+dz*x,88*sin(h)+y*cos(h),dz*d-dx*x,c,f);
        };
        for(int i=0;i<16;i++) {
            double a=i*PI/8, w=i%4==0 ? 1.9 : i%2==0 ? .94 : .55;
            int c=i%2==0 ? PERLA : ORO;
            double alto=r*w*(t>=Accion.JUICIO.aviso ? 1.18 : 1);
            polarEstrella(cielo,a-.3,r*.26,c,.93);
            polarEstrella(cielo,a,alto,c,.35);
            polarEstrella(cielo,a+.3,r*.26,c,.93);
            cielo.punto(0,0,0,c,1);
        }
        for(int i=0;i<60;i++) {
            double a=i*PI/30+t*.009,b=a+PI/30;
            if(i%5==0 && t<90) continue;
            double s=r*1.17;
            polarEstrella(cielo,a,s,ORO,1); polarEstrella(cielo,b,s,ORO,1);
            polarEstrella(cielo,b,s+.22,PERLA,.48); polarEstrella(cielo,a,s+.22,PERLA,.48);
        }
    }
    private static void polarEstrella(Malla m,double a,double r,int c,double f) {
        m.punto(cos(a)*r,sin(a)*r,0,c,f);
    }

    // Barrido en altura, con intensidad constante en toda la ventana de daño.
    static void descarga(Malla m,double t,double dx,double dz) {
        if(t<Accion.JUICIO.aviso || t>=Accion.JUICIO.aviso+Accion.JUICIO.ejecuta) return;
        double s=(t-Accion.JUICIO.aviso)/Accion.JUICIO.ejecuta;
        for(int j=-7;j<=7;j++) {
            double x=j*6.2,z=-47+94*((s+j*.618+8)%1);
            double y=5.3+1.4*cos(j*2.4);
            for(int n=0;n<4;n++){
                double a=x+(n==1||n==2?.58:-.58), b=z-(n>=2?22:0);
                m.punto(dx*b+dz*a,y+(n>=2?11.2:0),dz*b-dx*a,PERLA,n>=2?.12:.34);
            }
        }
    }

    /** Ángulo central expresado en radianes desde +Z hacia +X. El cerrojo se dibuja aparte. */
    static void jaula(Malla m,double t,double abertura,double radio,int golpes,double anguloCerrojo) {
        if(t<0 || t>=Prision.ESTALLA) return;
        double alto=t<Prision.CIERRA ? .62+.25*t/Prision.CIERRA : 2.85;
        double inicio=abertura+toRadians(Prision.ABERTURA), paso=(VUELTA-2*toRadians(Prision.ABERTURA))/60;
        for(int j=0;j<60;j++){
            double a=inicio+j*paso, b=a+paso;
            arco(m,a,b,radio,.145,.055,TINTA,.96);
            arco(m,a,b,radio,.078,.081,t>=Prision.APURA?ORO:PERLA,.96);
            arco(m,a,b,radio,.082,alto,HIELO,t<Prision.CIERRA?.36:.78);
            if(j%3==0){
                double cen=a+paso*1.5,ancho=j==0||j==57?.041:.019;
                barra(m,cen,ancho,radio,alto,TINTA,t<Prision.CIERRA?.36:.85);
                // El color va por las dos caras: solo por dentro, quien viene a rescatar veía las barras negras.
                for(int cara=-1;cara<=1;cara+=2)
                    barra(m,cen,ancho*.5,radio+cara*.024,alto,j==0||j==57?ORO:VIOLETA,t<Prision.CIERRA?.42:.82);
                if(t>=Prision.APURA) barra(m,cen,ancho*1.35,radio+.04,alto*(t-Prision.APURA)/(Prision.ESTALLA-Prision.APURA),ORO,.82);
            }
        }
        for(int lado=-1;lado<=1;lado+=2) {
            double a=abertura+lado*toRadians(Prision.ABERTURA);
            barra(m,a+lado*.025,.025,radio,alto+.42,PERLA,.95);
            // Doble flecha hacia fuera. Sin barra ni aro a través de la salida.
            for(int i=0;i<2;i++) {
                double d=radio-.72+i*.42;
                for(int k=0;k<2;k++) {
                    double w=k==0?.12:.055;
                    linea(m,sin(abertura)*d+lado*cos(abertura)*.42,cos(abertura)*d-lado*sin(abertura)*.42,
                        sin(abertura)*(d+.34),cos(abertura)*(d+.34),w,.1+k*.012,k==0?TINTA:HIELO,1);
                }
            }
        }
        // Tres marcas exteriores fijas, independientes de la abertura.
        for(int i=-1;i<=1;i++){
            double a=anguloCerrojo+i*.105;
            arco(m,a-.043,a+.043,radio+.64,.18,.068,TINTA,1);
            if(i+1>=golpes) arco(m,a-.029,a+.029,radio+.64,.115,.091,ORO,1);
        }
    }
    private static void barra(Malla m,double a,double w,double r,double y,int c,double f) {
        polar(m,a-w,r,.1,c,f); polar(m,a+w,r,.1,c,f);
        polar(m,a+w,r,y,c,f); polar(m,a-w,r,y,c,f);
    }

    /** Solo con evento confirmado. Edad desde la liberación o rotura. */
    static void salida(Malla m,double edad,boolean estalla,double r,double duracion) {
        if(edad<0 || edad>=duracion) return;
        double u=edad/duracion;
        for(int j=0;j<28;j++){
            double a=j*VUELTA/28, d=estalla?r*(1-u):r+.95*u;
            double y=estalla?.25+(1-u)*1.3:.2+u*(1+j%5*.62);
            int c=estalla?ORO:HIELO;
            polar(m,a-.034,d,y,c,1-u);polar(m,a,d,y+.38,c,1-u);
            polar(m,a+.034,d,y,c,1-u);polar(m,a,d,y-.16,c,1-u);
        }
    }

    /** Un trazo continuo para el centro actual. Pares de guiones en el siguiente. */
    static void pista(Malla m,double t,double r,boolean siguiente) {
        if(t<0 || t>=Astros.FIN) return;
        int n=24*(int)ceil(r/4);
        for(int j=0;j<n;j++) {
            if(siguiente && (j%6==2 || j%6>=4)) continue;
            double a=VUELTA*j/n,b=VUELTA*(j+1)/n;
            arco(m,a,b,r,siguiente?.17:.098,.06,TINTA,.88);
            arco(m,a,b,r,siguiente?.095:.044,.077,siguiente?PERLA:VIOLETA,.96);
        }
    }
    static void estela(Malla m,double t,double x,double z,double previoX,double previoZ) {
        if(t<=Accion.ORBITAS.aviso || t>=Astros.FIN) return;
        // Rastro alto, estrecho y separado del aviso de suelo.
        linea(m,x,z,previoX,previoZ,.12,1.7,HIELO,.21);
        linea(m,x,z,(x+previoX)/2,(z+previoZ)/2,.045,1.71,PERLA,.36);
    }
    static void llegada(Malla m,double t) {
        if(t<0 || t>=Accion.ORBITAS.aviso) return;
        double r=1.35+3.65*(1-t/Accion.ORBITAS.aviso);
        for(int j=0;j<36;j++) if(j%3!=0)
            arco(m,j*PI/18,(j+1)*PI/18,r,.08,.24,PERLA,.72);
    }
}
