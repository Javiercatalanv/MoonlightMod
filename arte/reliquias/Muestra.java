import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import javax.imageio.ImageIO;
import java.io.*;
import java.util.*;
public class Muestra {
 static BufferedImage out=new BufferedImage(1120,1010,1);
 static Graphics2D g=out.createGraphics();
 static String root="src/main/resources/assets/moonlight_cielo/textures/";
 static int cx;
 static double X(double x,double z){return cx+18*(x-8)-10*(z-8);}
 static double Y(double x,double y,double z){return 822-19*y+4*(x-8)+7.2*(z-8);}
 static void face(String[] a,int off,double x,double y,double z,double dx,double dz,double dy,int side)throws Exception{
    var tex=ImageIO.read(new File(root+a[off]+".png"));
    double u=Double.parseDouble(a[off+1]),v=Double.parseDouble(a[off+2]),w=Double.parseDouble(a[off+3])-u,h=Double.parseDouble(a[off+4])-v;
    var t=new AffineTransform();
    t.translate(X(x,z),Y(x,y,z));
    t.concatenate(new AffineTransform(side==1?10*dz:18*dx,side==1?-7.2*dz:4*dx,side==2?-10*dz:0,side==2?7.2*dz:19*dy,0,0));
    Shape p=t.createTransformedShape(new Rectangle2D.Double(0,0,1,1));
    g.setClip(p);t.scale(1/w,1/h);t.translate(-u,-v);g.drawImage(tex,t,null);
    g.setColor(new Color(12,7,35,side==1?75:side==0?16:0));g.fill(p);g.setClip(null);
 }
 static void text(String s,int y,int size,String color){
    g.setColor(Color.decode(color));g.setFont(new Font("SansSerif",Font.BOLD,size));g.drawString(s,cx-g.getFontMetrics().stringWidth(s)/2,y);
 }
 public static void main(String[] args)throws Exception{
    g.setPaint(new GradientPaint(0,0,new Color(10,13,34),0,956,new Color(31,25,64)));g.fillRect(0,0,1120,1010);
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    g.setColor(new Color(95,80,79));g.drawLine(560,90,560,976);g.drawLine(50,427,1070,427);
    cx=560;text("A E L Y R A     /     R E L I Q U I A S    D E L    S A N T U A R I O",54,18,"#e9c482");
    for(int i=0;i<2;i++){
        cx=280+i*560;
        var c=ImageIO.read(new File(root+"item/corona_"+(i==0?"dormida":"eclipse_eterno")+".png"));
        g.drawImage(c,cx-135,81,288,288,null);
        text(i==0?"Corona Dormida":"Corona del Eclipse Eterno",398,25,"#fff0d6");
        text(i==0?"Altar Celestial":"Altar abierto",970,25,"#fff0d6");
    }
    var br=new BufferedReader(new InputStreamReader(System.in));
    for(String line;(line=br.readLine())!=null;){
        var a=line.split(" ");cx=280+Integer.parseInt(a[0])*560;
        double[] d=Arrays.stream(a,1,7).mapToDouble(Double::parseDouble).toArray();
        double dx=d[3]-d[0],dy=d[4]-d[1],dz=d[5]-d[2];
        face(a,7,d[3],d[4],d[5],dx,dz,dy,1);
        face(a,7,d[0],d[4],d[5],dx,dz,dy,0);
        face(a,12,d[0],d[4],d[2],dx,dz,dy,2);
    }
    ImageIO.write(out,"png",new File("Reliquias-Aelyra.png"));
 }
}
