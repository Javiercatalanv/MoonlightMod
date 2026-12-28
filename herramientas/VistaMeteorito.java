import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Random;
import javax.imageio.ImageIO;
import moonlight.cielo.logica.Estela;
import moonlight.cielo.logica.Meteorito;
import moonlight.cielo.logica.Meteorito.Punto;

/** Vista software del modelo real; ninguna dependencia de Minecraft o de shaders. */
final class VistaMeteorito {
    static final int W=960,H=540;
    static final float[] zbuf=new float[W*H];
    static final int[] pix=new int[W*H];
    static final double F=515;
    static Punto cam,frente,derecha,arriba;
    static BufferedImage roca,plasma,halo,onda,flash;
    static final int ID=17;
    static final Random RNG=new Random(494);

    static void camara(Punto p,Punto mira){
        cam=p;frente=mira.resta(p).unidad();
        derecha=frente.cruz(new Punto(0,1,0)).unidad();
        arriba=derecha.cruz(frente).unidad();
    }
    static double dot(Punto a,Punto b){return a.x()*b.x()+a.y()*b.y()+a.z()*b.z();}
    static void fondo(){
        Arrays.fill(zbuf,Float.POSITIVE_INFINITY);
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            double t=y/(double)H;
            int r=(int)(8+9*t),g=(int)(12+17*t),b=(int)(32+27*t);
            // A ground plane with coarse block colors in perspective gives scale at the impact.
            Punto ray=frente.suma(derecha.escala((x+.5-W/2)/F)).suma(arriba.escala((H/2-y-.5)/F));
            if(ray.y()<-.001){
                double z=-.63-cam.y();z/=ray.y();
                if(z>0 && z<180){
                    Punto p=cam.suma(ray.escala(z));
                    double dist=Math.hypot(p.x(),p.z());
                    int checker=(int)Math.floor(p.x()*1.2)+(int)Math.floor(p.z()*1.2);
                    double noise=.5+.5*Math.sin(Math.floor(p.x())*19.3+Math.floor(p.z())*12.3);
                    double f=Math.max(0,1-z/180);
                    int cr=dist<4.2?28:19, cg=dist<4.2?29:38, cb=dist<4.2?48:40;
                    r=(int)(r*(1-f)+(cr+4*(checker&1)+6*noise)*f);
                    g=(int)(g*(1-f)+(cg+5*(checker&1)+7*noise)*f);
                    b=(int)(b*(1-f)+(cb+3*(checker&1)+5*noise)*f);
                    zbuf[y*W+x]=(float)z;
                }
            }
            pix[y*W+x]=r<<16|g<<8|b;
        }
        Random rng=new Random(4);
        for(int n=0;n<510;n++){
            int x=rng.nextInt(W),y=rng.nextInt(H),i=y*W+x;
            if(zbuf[i]==Float.POSITIVE_INFINITY) {
                int b=60+rng.nextInt(160);pix[i]=(b*4/5)<<16|(b*9/10)<<8|b;
            }
        }
    }
    static void dibujar(double ticks,int fase){
        double quedan=Meteorito.VUELO-ticks;
        double edad=fase==Meteorito.INTERCEPTADO?ticks-(Meteorito.VUELO-Meteorito.INTERCEPCION):ticks-Meteorito.VUELO;
        boolean vuelo=fase==Meteorito.VOLANDO?quedan>0:edad<0;
        // Dolly de demostración: seguimiento de la roca y la cola; se abre hacia el punto de impacto.
        if(vuelo){
            Punto head=Meteorito.lugar(quedan);
            Punto aim=Meteorito.lugar(Math.min(Meteorito.VUELO,quedan+4.5));
            Punto offset=new Punto(20,-3,-20);
            camara(head.suma(offset),aim);
        }else{
            int efecto=fase==Meteorito.INTERCEPTADO?Meteorito.INTERCEPTADO:Meteorito.IMPACTO;
            Punto c=Meteorito.centroImpacto(efecto);
            double k=Math.min(1,Math.max(0,edad/16));
            camara(c.suma(new Punto(13+7*k,7+5*k,-15-6*k)),c.suma(new Punto(0,1.2,0)));
        }
        fondo();
        if(vuelo){
            Meteorito.roca(quedan,ID,new Trazo(roca,true));
            Meteorito.cola(quedan,ID,new Trazo(plasma,false));
            Meteorito.halo(quedan,ID,new Trazo(halo,false));
        }else{
            int efecto=fase==Meteorito.INTERCEPTADO?Meteorito.INTERCEPTADO:Meteorito.IMPACTO;
            Meteorito.esquirlas(efecto,edad,ID,new Trazo(roca,true));
            Meteorito.onda(efecto,edad,new Trazo(onda,false));
            Meteorito.destello(efecto,edad,new Trazo(flash,false));
        }
    }

    static final class Trazo implements Estela.Salida{
        final BufferedImage im; final boolean opaco; final float[][] q=new float[4][]; int n;
        Trazo(BufferedImage i,boolean o){im=i;opaco=o;}
        public void vertice(float x,float y,float z,float u,float v,float r,float g,float b,float a){
            Punto p=new Punto(x,y,z).resta(cam); double d=dot(p,frente);
            q[n++]=new float[]{(float)(W/2+F*dot(p,derecha)/d),(float)(H/2-F*dot(p,arriba)/d),u,v,r,g,b,a,(float)d};
            if(n==4){n=0;tri(q[0],q[1],q[2]);tri(q[0],q[2],q[3]);}
        }
        void tri(float[] a,float[] b,float[] c){
            if(a[8]<.1||b[8]<.1||c[8]<.1)return;
            float area=(b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);if(Math.abs(area)<1e-5)return;
            int x0=(int)Math.max(0,Math.min(a[0],Math.min(b[0],c[0]))),x1=(int)Math.min(W-1,Math.max(a[0],Math.max(b[0],c[0]))+1);
            int y0=(int)Math.max(0,Math.min(a[1],Math.min(b[1],c[1]))),y1=(int)Math.min(H-1,Math.max(a[1],Math.max(b[1],c[1]))+1);
            for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){
                float px=x+.5F,py=y+.5F;
                float wb=((px-a[0])*(c[1]-a[1])-(c[0]-a[0])*(py-a[1]))/area;
                float wc=((b[0]-a[0])*(py-a[1])-(px-a[0])*(b[1]-a[1]))/area,wa=1-wb-wc;
                if(wa<0||wb<=0||wc<0)continue;
                float ia=wa/a[8],ib=wb/b[8],ic=wc/c[8],d=1/(ia+ib+ic);int pos=y*W+x;
                if(d>zbuf[pos]+.002)continue;
                ia*=d;ib*=d;ic*=d;
                float u=a[2]*ia+b[2]*ib+c[2]*ic,v=a[3]*ia+b[3]*ib+c[3]*ic;
                int t=im.getRGB(Math.clamp((int)(u*im.getWidth()),0,im.getWidth()-1),Math.clamp((int)(v*im.getHeight()),0,im.getHeight()-1));
                float al=(t>>>24)/255F*(a[7]*ia+b[7]*ib+c[7]*ic);
                if(al<.015)continue;
                int old=pix[pos],col=0;
                for(int k=0;k<3;k++){
                    int shift=16-k*8;float m=a[4+k]*ia+b[4+k]*ib+c[4+k]*ic;
                    col|=Math.clamp(Math.round((t>>shift&255)*m*al+(old>>shift&255)*(1-al)),0,255)<<shift;
                }
                pix[pos]=col;if(opaco)zbuf[pos]=d;
            }
        }
    }
    static void guardar(String path)throws Exception{
        var i=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);i.setRGB(0,0,W,H,pix,0,W);
        new File(path).getParentFile().mkdirs();ImageIO.write(i,"png",new File(path));
    }
    public static void main(String[] args)throws Exception{
        String p="src/main/resources/assets/moonlight_cielo/textures/environment/meteorito_";
        roca=ImageIO.read(new File(p+"roca.png"));plasma=ImageIO.read(new File(p+"plasma.png"));
        halo=ImageIO.read(new File(p+"halo.png"));onda=ImageIO.read(new File(p+"onda.png"));flash=ImageIO.read(new File(p+"impacto.png"));
        String out=args.length==0?"arte/muestras/meteoritos":args[0];
        for(int n=0;n<=102;n++){dibujar(n,Meteorito.VOLANDO);guardar(String.format("%s/impacto/%03d.png",out,n));}
        for(int n=0;n<=84;n++){dibujar(n,Meteorito.INTERCEPTADO);guardar(String.format("%s/intercepcion/%03d.png",out,n));}
    }
}
