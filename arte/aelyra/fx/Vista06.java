package moonlight.cielo.cliente.celestial;
import moonlight.cielo.logica.celestial.*;
import java.awt.*;
import java.awt.image.*;
import java.io.*;
import java.util.Random;
import javax.imageio.ImageIO;
import static java.lang.Math.*;
import static moonlight.cielo.logica.celestial.PlanoSantuario.*;
public class Vista06 {
 static int W=1280,H=720,F=505,Y=453;
 static int x(double a,double z){return (int)round(640+a*F/(36-z));}
 static int y(double b,double z){return (int)round(Y-(b-8)*F/(36-z));}
 static int[] tonos={0,0xe8e6fb,0xffffff,0xe1dfec,0xf9f1ff,0xdcd9f3,0xe5ad51,0xfff6bd,0xedebfa,0xf7f1ff,0xf7f1ff,0x483459,0xc580e9,0xffcc6d,0x212447,0x46dccc,0xa0f3ff,0xc68e49,0x9e76cc,0xe8b6e4};
 static Color color(int rgb,double k){return new Color((int)min(255,k*(rgb>>16&255)),(int)min(255,k*(rgb>>8&255)),(int)min(255,k*(rgb&255)));}
 static BufferedImage arena(){
  var m=new BufferedImage(W,H,2);var g=m.createGraphics();
  for(int z=-50;z<35;z++)for(int h=-1;h<=29;h++)for(int j=100;j>=0;j--){
   int a=j%2==0?j/2:-(j+1)/2;
   int id=que(a,h,z).ordinal();if(id==0)continue;
   int rgb=tonos[id];
   double d=z+.5,b=h+1;
   double s=.92+.05*cos(a*7+z*12+h*8);
   if(abs(a)>0 && que(a-Integer.signum(a),h,z)==Que.AIRE){
    double c=a-.5*Integer.signum(a);
    g.setColor(color(rgb,s*.68));
    g.fillPolygon(new int[]{x(c,d),x(c,d-1),x(c,d-1),x(c,d)},new int[]{y(h,d),y(h,d-1),y(b,d-1),y(b,d)},4);
   }
   g.setColor(color(rgb,s*.86));
   g.fillRect(x(a-.5,d),y(b,d),x(a+.5,d)-x(a-.5,d),y(h,d)-y(b,d));
   double r=h>=8?h:b;
   g.setColor(color(rgb,s*(h>=8?.61:1.09)));
   g.fillPolygon(new int[]{x(a-.5,d),x(a-.5,d-1),x(a+.5,d-1),x(a+.5,d)},new int[]{y(r,d),y(r,d-1),y(r,d-1),y(r,d)},4);
  }
  g.dispose();return m;
 }
 static void label(Graphics2D g,String t,int x,int y,int size,int rgb,boolean title){
  g.setColor(new Color(rgb));g.setFont(new Font(title?"Serif":"SansSerif",0,size));g.drawString(t,x,y);
 }
 static int[] xx=new int[4],yy=new int[4];static int n;
 static void quad(Graphics2D g,int x,int y,int c){
  xx[n]=x;yy[n++]=y;if(n==4){g.setColor(new Color(c,true));g.fillPolygon(xx,yy,4);n=0;}
 }
 static void validar(){
  for(int fase=0;fase<4;fase++)for(var acc:new Accion[]{Accion.APARICION,Accion.CAMBIO_FASE,Accion.CAIDA,Accion.REPOSO})
  for(int i=0;i<=240;i++){
   var l=AmbienteSantuario.muestra(fase,acc,i/4.,i*.0125);
   if(l.brillo(15)!=1)throw new AssertionError();
   for(int j=0;j<16;j++)if(!(l.brillo(j)>=.30&&l.brillo(j)<=1))throw new AssertionError();
   if(acc==Accion.CAIDA&&i>=200&&l.presencia()!=0)throw new AssertionError();
   l.pilares(i*.0125,(a,b,c,r,f)->{if(!(f>=0&&f<=1&&b>3.5&&Double.isFinite(a+b+c)))throw new AssertionError();});
  }
  System.err.println("3856 muestras válidas");
 }
 public static void main(String[] args)throws Exception{
  validar();
  if(args.length==0)return;
  var luna=ImageIO.read(new File("src/main/resources/assets/moonlight_cielo/textures/environment/luna_santuario.png"));
  var m=arena();
  float[][] cielo={{-90,.53F,.52F,.79F},{-28,.66F,.61F,.87F},{-7,.88F,.65F,.86F},{0,.92F,.56F,.75F},{6,.55F,.34F,.67F},{14,.19F,.17F,.41F},{26,.043F,.078F,.23F},{48,.018F,.046F,.16F},{90,.014F,.018F,.083F}};
  for(int frame=0;frame<300;frame++){
   double s=frame/30.,t=22+s;
   int f=s<2?0:s<6?1:2;
   double ed=(s-(f==1?2:6))*20;
   var l=AmbienteSantuario.muestra(f, f==0?Accion.REPOSO:Accion.CAMBIO_FASE,ed,t);
   var im=new BufferedImage(W,H,BufferedImage.TYPE_3BYTE_BGR);var g=im.createGraphics();
   g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
   for(int j=0;j<H;j++){
    double a=toDegrees(atan2(Y-j,F));int k=0;while(a>cielo[k+1][0])k++;
    float[] p=cielo[k],q=cielo[k+1];float u=(float)((a-p[0])/(q[0]-p[0]));
    g.setColor(new Color(l.cielo(p[1]*(1-u)+q[1]*u,1),l.cielo(p[2]*(1-u)+q[2]*u,2),l.cielo(p[3]*(1-u)+q[3]*u,3)));g.drawLine(0,j,W,j);
   }
   var rnd=new Random(421);
   for(int i=0;i<640;i++){
    int a=rnd.nextInt(W),b=rnd.nextInt(Y);double o=.6+.3*cos(i+t*1.57);
    g.setColor(new Color(215,234,255,(int)(o*l.estrellas()*210)));g.fillOval(a,b,i%8==0?2:1,i%8==0?2:1);
   }
   for(boolean frente:new boolean[]{false,true}){
    if(frente)g.drawImage(luna,367,Y-257-273,546,546,null);
    Orbitas.dibujar(t,frente,l::brillo,l.ocaso()*(.68+.32*l.pulso()),(a,b,c)->quad(g,(int)round(640+a*5.05),(int)round(Y-257-b*5.05),c));
   }
   g.drawImage(m,0,0,null);
   l.pilares(t,(a,b,c,r,h)->{
    if(c>32)c=32;
    quad(g,x(a,c),y(b,c),((int)(255*h)<<24)|(r&0xffffff));
   });
   g.setColor(new Color(6,10,28,210));g.fillRoundRect(24,23,284,82,14,14);
   label(g,"A E L Y R A     /     ARTE  06",42,49,14,0xf9d898,false);
   label(g,new String[]{"I    ·    Alba","II   ·    Marea","III  ·    Ocaso"}[f],42,84,27,0xfff7e7,true);
   g.setColor(new Color(7,12,29));g.fillRect(0,622,W,98);
   label(g,"SANTUARIO LUNAR",32,661,17,0xf6d68f,false);
   label(g,"Simulación de estudio",32,687,15,0xa3b0ce,false);
   for(int i=0;i<16;i++){
    int a=300+i*52,b=671;
    for(int z:new int[]{17,14}){
     g.setColor(z==17?new Color(0xceaa70):color(Orbitas.colorGema(i),l.brillo(i)));
     g.fillPolygon(new int[]{a-z,a,a+z,a},new int[]{b,b-z,b,b+z},4);
    }
   }
   label(g,"Regreso",1114,679,21,0xff92de,true);
   g.dispose();
   if(args.length==1 || frame==270)System.out.write(((DataBufferByte)im.getRaster().getDataBuffer()).getData());
   if(args.length>1&&frame==0){frame=269;}
  }
 }
}
