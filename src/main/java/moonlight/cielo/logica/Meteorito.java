package moonlight.cielo.logica;

/** Trayectoria y mallas de un meteorito, en coordenadas relativas al centro del
 * bloque de destino. Compartida entre servidor, cliente y vista independiente. */
public final class Meteorito {
    public static final int VUELO = 70;
    public static final int INTERCEPCION = 18;
    public static final int EFECTO = 32;
    public static final int VOLANDO = 0, IMPACTO = 1, INTERCEPTADO = 2;

    public record Punto(double x, double y, double z) {
        public Punto suma(Punto p) { return new Punto(x+p.x,y+p.y,z+p.z); }
        public Punto escala(double f) { return new Punto(x*f,y*f,z*f); }
        public Punto resta(Punto p) { return suma(p.escala(-1)); }
        public Punto cruz(Punto p) { return new Punto(y*p.z-z*p.y,z*p.x-x*p.z,x*p.y-y*p.x); }
        public Punto unidad() { return escala(1/Math.max(1e-8,Math.sqrt(x*x+y*y+z*z))); }
    }
    private static final Punto X = new Punto(1,0,0), Y = new Punto(0,1,0), Z = new Punto(0,0,1);
    private Meteorito() {}

    public static Punto lugar(double quedan) {
        double p = Math.clamp(quedan / VUELO, 0, 1);
        double h = p*(.87+.13*p), v = p*(1.20-.20*p);
        return new Punto(49*h,133*v,77*h);
    }
    private static double suave(double t) { t=Math.clamp(t,0,1); return t*t*(3-2*t); }

    /** Bloques rocosos irregulares que giran juntos, con caras sombreadas y vetas de cristal. */
    public static void roca(double quedan, int id, Estela.Salida out) {
        Punto centro=lugar(quedan), giro=new Punto((VUELO-quedan)*.071+id*.83,
            (VUELO-quedan)*.107+id*.39,(VUELO-quedan)*.049+id*.94);
        double e = .77+.23*suave((VUELO-quedan)/16);
        caja(centro,giro,new Punto(0,0,0),new Punto(1.13,.96,1.08).escala(e),e,out);
        caja(centro,giro,new Punto(.86,.23,-.17),new Punto(.55,.61,.70).escala(e),e,out);
        caja(centro,giro,new Punto(-.78,-.28,.18),new Punto(.43,.64,.69).escala(e),e,out);
        caja(centro,giro,new Punto(.14,.83,.08),new Punto(.66,.49,.67).escala(e),e,out);
        caja(centro,giro,new Punto(-.22,.05,-.84),new Punto(.66,.64,.49).escala(e),e,out);
        caja(centro,giro,new Punto(.33,-.57,.79),new Punto(.61,.48,.52).escala(e),e,out);
    }

    /** Dos cintas cruzadas siguen las posiciones anteriores, no una línea entre dos puntos. */
    public static void cola(double quedan, int id, Estela.Salida out) {
        if (quedan>=VUELO || quedan<=0) return;
        double largo=Math.min(12.5,VUELO-quedan);
        Punto dir=lugar(quedan+1).resta(lugar(quedan)).unidad();
        Punto u=dir.cruz(Y).unidad(), v=dir.cruz(u).unidad();
        int[] colores={0xC9F0FF,0xC9A2F2,0xFFFFFF};
        for (int n=0;n<3;n++) {
            double ang=n*Math.PI/3+.12*Math.sin(quedan*.15+id);
            Punto ancho=u.escala(Math.cos(ang)).suma(v.escala(Math.sin(ang)));
            Punto lado=dir.cruz(ancho).unidad();
            for(int k=0;k<20;k++) {
                double a=k/20., b=(k+1)/20.;
                Punto ca=centroCola(quedan,largo,a,lado,id,n), cb=centroCola(quedan,largo,b,lado,id,n);
                double wa=(1.30+2.1*Math.sin(Math.PI*a))*(1-.64*a), wb=(1.30+2.1*Math.sin(Math.PI*b))*(1-.64*b);
                if(n==2){wa*=.48;wb*=.48;}
                float fa=(float)(.96*(1-a)*suave(largo/3)), fb=(float)(.96*(1-b)*suave(largo/3));
                vert(ca.resta(ancho.escala(wa)),(float)a,0,colores[n],fa,out);
                vert(ca.suma(ancho.escala(wa)),(float)a,1,colores[n],fa,out);
                vert(cb.suma(ancho.escala(wb)),(float)b,1,colores[n],fb,out);
                vert(cb.resta(ancho.escala(wb)),(float)b,0,colores[n],fb,out);
            }
        }
    }
    private static Punto centroCola(double quedan,double largo,double t,Punto lado,int id,int n){
        return lugar(quedan+largo*t).suma(lado.escala(t*Math.sin(t*9+quedan*.21+id+n*2)*.72));
    }

    /** Halo de plasma hueco, para no tapar las vetas del núcleo. */
    public static void halo(double quedan,int id,Estela.Salida out) {
        Punto c=lugar(quedan);
        double r=3.45+.23*Math.sin(quedan*.34+id);
        cruz(c,r,0xC9F0FF,.85F,out);
    }

    public static Punto centroImpacto(int fase) {
        return fase==INTERCEPTADO ? lugar(INTERCEPCION) : new Punto(0,1.05,0);
    }

    /** Halo breve y expansivo de impacto; la onda no es una hitbox. */
    public static void destello(int fase,double edad,Estela.Salida out) {
        if(edad<0 || edad>=EFECTO) return;
        double t=edad/EFECTO;
        cruz(centroImpacto(fase),2.9+6*suave(t*3),
            fase==INTERCEPTADO?0xC9F0FF:0xFFFFFF,(float)(.98*Math.pow(1-t,3)),out);
    }
    public static void onda(int fase,double edad,Estela.Salida out) {
        if(edad<0 || edad>=EFECTO) return;
        double t=edad/EFECTO;
        double r=1.6+(fase==INTERCEPTADO?10:13)*Math.sqrt(t);
        float a=(float)(.98*Math.pow(1-t,1.35));
        Punto c=centroImpacto(fase);
        cuadro(c,X.escala(r),Z.escala(r),0xC9A2F2,a,out);
        if(fase==INTERCEPTADO) cuadro(c,X.escala(r),Y.escala(r),0x7FC4F5,a*.75F,out);
        if(edad>=5) {
            double t2=(edad-5)/EFECTO;
            cuadro(c.suma(Y.escala(.08)),X.escala(r*.72),Z.escala(r*.72),0xC9F0FF,(float)(.5*(1-t2)*(1-t2)),out);
        }
    }
    /** Restos visuales dispersados en el choque; no son objetos ni cambian los drops. */
    public static void esquirlas(int fase,double edad,int id,Estela.Salida out) {
        if(edad<0 || edad>=EFECTO) return;
        Punto c=centroImpacto(fase);
        double f=edad/20, e=1-edad/EFECTO;
        for(int n=0;n<11;n++){
            double a=n*2.39996+id*.51, velocidad=2.7+(n%4)*1.1;
            double alza=3.6+(n%5)*.9;
            double y=alza*f-4.1*f*f;
            if(fase==IMPACTO && y<0) continue;
            Punto pos=c.suma(new Punto(Math.cos(a)*velocidad*f,y,Math.sin(a)*velocidad*f));
            Punto g=new Punto(f*4+n,f*5+n*.6,f*2+n);
            caja(pos,g,new Punto(0,0,0),new Punto(.19,.26,.18).escala(e),1,out);
        }
    }
    private static void cruz(Punto c,double r,int color,float a,Estela.Salida out) {
        cuadro(c,X.escala(r),Y.escala(r),color,a,out);
        cuadro(c,Z.escala(r),Y.escala(r),color,a,out);
        cuadro(c,X.escala(r),Z.escala(r),color,a*.65F,out);
    }
    private static void cuadro(Punto c,Punto u,Punto v,int color,float a,Estela.Salida out){
        vert(c.resta(u).resta(v),0,0,color,a,out);
        vert(c.suma(u).resta(v),1,0,color,a,out);
        vert(c.suma(u).suma(v),1,1,color,a,out);
        vert(c.resta(u).suma(v),0,1,color,a,out);
    }
    private static final int[][] CARAS={{0,1,3,2},{4,6,7,5},{0,4,5,1},{2,3,7,6},{0,2,6,4},{1,5,7,3}};
    private static final int[] TONOS={0xB9A9DA,0xB5D1FF,0xFFFFFF,0x8094C4,0xA9B9E4,0xCFCAFF};
    private static void caja(Punto centro,Punto giro,Punto pos,Punto r,double escala,Estela.Salida out){
        Punto[] pts=new Punto[8];
        for(int n=0;n<8;n++){
            Punto p=new Punto((n&1)==0?-r.x:r.x,(n&2)==0?-r.y:r.y,(n&4)==0?-r.z:r.z)
                .suma(pos.escala(escala));
            pts[n]=centro.suma(rotar(p,giro));
        }
        for(int n=0;n<6;n++)for(int k=0;k<4;k++)
            vert(pts[CARAS[n][k]],k==1||k==2?1:0,k>=2?1:0,TONOS[n],1,out);
    }
    private static Punto rotar(Punto p,Punto g){
        double c=Math.cos(g.x),s=Math.sin(g.x); p=new Punto(p.x,p.y*c-p.z*s,p.y*s+p.z*c);
        c=Math.cos(g.y);s=Math.sin(g.y); p=new Punto(p.x*c+p.z*s,p.y,p.z*c-p.x*s);
        c=Math.cos(g.z);s=Math.sin(g.z); return new Punto(p.x*c-p.y*s,p.x*s+p.y*c,p.z);
    }
    private static void vert(Punto p,float u,float v,int color,float a,Estela.Salida out){
        out.vertice((float)p.x,(float)p.y,(float)p.z,u,v,(color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F,a);
    }
}
