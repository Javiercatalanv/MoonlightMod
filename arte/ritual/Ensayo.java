import java.awt.*;
import java.awt.image.*;
import java.io.*;
import java.util.*;
import moonlight.cielo.cliente.celestial.Ritual;

/** Proyección de estudio. El motor de partículas y los sonidos se prueban en Minecraft. */
public class Ensayo extends Muestra {
    static int W=960,H=900;
    static double px(double x,double z){return 480+24*(x-8)-13.333*(z-8);}
    static double py(double x,double y,double z){return 710-25.333*y+5.333*(x-8)+9.6*(z-8);}
    static final int[][] caras={{4,5,7,6},{0,2,3,1},{0,4,6,2},{1,3,7,5},{2,6,7,3}};
    static final double[] tinte={1,.9,.73,.84,1};
    static void caja(double x,double y,double z,double w,double h,double f,double r,int rgb,double a){
        double[] X=new double[8],Y=new double[8];
        for(int j=0;j<8;j++){
            double u=(j%2==0?-1:1)*w/2,v=(j<4?-1:1)*f/2;
            double xx=x+Math.cos(r)*u+Math.sin(r)*v,zz=z+Math.cos(r)*v-Math.sin(r)*u;
            X[j]=px(xx,zz);Y[j]=py(xx,y+((j&2)==0?0:h),zz);
        }
        for(int i=0;i<caras.length;i++){
            Polygon p=new Polygon();double cross=0;
            for(int j=0;j<4;j++){
                int k=caras[i][j],l=caras[i][(j+1)%4];
                p.addPoint((int)Math.round(X[k]),(int)Math.round(Y[k]));
                cross+=X[k]*Y[l]-X[l]*Y[k];
            }
            if(cross>=0)continue;
            double t=tinte[i];
            g.setColor(new Color((int)((rgb>>16&255)*t),(int)((rgb>>8&255)*t),(int)((rgb&255)*t),(int)(255*a)));
            g.fillPolygon(p);
        }
    }
    static void luz(double x,double y,double z,int color,int rad,int alpha){
        int a=(int)px(x,z),b=(int)py(x,y,z);
        g.setPaint(new RadialGradientPaint(a,b,rad,new float[]{0,1},new Color[]{new Color(color|(alpha<<24),true),new Color(color,true)}));
        g.fillRect(a-rad,b-rad,rad*2,rad*2);
    }
    static void punto(double x,double y,double z,int color,double size){
        luz(x,y,z,color,18,105);
        caja(x,y,z,size,size,size,0,color,1);
    }
    public static void main(String[] args)throws Exception{
        var br=new BufferedReader(new InputStreamReader(System.in));
        var lines=br.lines().toList();
        BufferedImage[] fondo=new BufferedImage[2];
        for(int i=0;i<2;i++){
            out=fondo[i]=new BufferedImage(W,H,BufferedImage.TYPE_3BYTE_BGR);g=out.createGraphics();
            g.setPaint(new GradientPaint(0,0,new Color(5,8,28),0,H,new Color(50,36,87)));g.fillRect(0,0,W,H);
            var rnd=new Random(34);
            for(int j=0;j<370;j++){
                g.setColor(new Color(180,196,255,30+rnd.nextInt(160)));
                int n=1+rnd.nextInt(3);g.fillRect(rnd.nextInt(W),rnd.nextInt(H),n,n);
            }
            g.setColor(new Color(6,7,27,150));g.fillOval(152,624,656,197);
            g.setColor(new Color(200,173,118,110));g.drawOval(60,550,840,308);
            g.drawOval(72,555,816,298);
            g.translate(480,710);g.scale(4.0/3,4.0/3);g.translate(-280,-822);cx=280;
            for(String line:lines){
                var b=line.split(" ");if(!b[0].equals(""+i))continue;
                double[] d=Arrays.stream(b,1,7).mapToDouble(Double::parseDouble).toArray();
                double dx=d[3]-d[0],dy=d[4]-d[1],dz=d[5]-d[2];
                face(b,7,d[3],d[4],d[5],dx,dz,dy,1);
                face(b,7,d[0],d[4],d[5],dx,dz,dy,0);
                face(b,12,d[0],d[4],d[2],dx,dz,dy,2);
            }
            g.dispose();
        }
        out=new BufferedImage(W,H,BufferedImage.TYPE_3BYTE_BGR);g=out.createGraphics();cx=480;
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for(int frame=0;frame<210;frame++){
            double t=frame*2.0/3,edad=t-52;
            g.drawImage(fondo[edad>=0?1:0],0,0,null);
            if(t>=12&&t<32){
                double k=(t-12)/20;
                luz(8,14,8,0xf019bd,178,(int)(150*(1-k)));
                for(int j=0;j<12;j++){
                    double a=j*Math.PI/6;
                    punto(8+8.8*Math.cos(a),14+3*k,8+8.8*Math.sin(a),j%2==0?0xff43d2:0xffdd77,.55*(1-k));
                }
            }
            if(edad>=-12&&edad<0){
                for(int j=0;j<=edad+12;j+=2){
                    double a=j*.42,r=17.6-15.36*j/12;
                    for(int l:new int[]{-1,1})punto(8+l*r*Math.cos(a),9.6+j*.69,8+l*r*Math.sin(a),l>0?0x70fbff:0xf126ca,.45);
                }
            }
            if(edad>=0){
                luz(8,12,8,0xda46ec,128,80);
                Ritual.dibujar(edad,t,Ensayo::caja);
                if(edad<14)for(int j=0;j<16;j++){
                    double a=j*Math.PI/8;
                    punto(8+12.5*Math.cos(a),16+.15*edad,8+12.5*Math.sin(a),j%2==0?0x83ffff:0xff5bee,.42*(1-edad/14));
                }
            }
            text(t<12?"Altar Celestial":t<40?"Despertar de la corona":edad<0?"Apertura": "Paso abierto",866,22,"#fff1ca");
            System.out.write(((DataBufferByte)out.getRaster().getDataBuffer()).getData());
        }
    }
}
