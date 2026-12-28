import moonlight.cielo.cliente.celestial.Orbitas;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import javax.imageio.*;
import java.util.Random;

/** Simulación de estudio del cielo en el plano de la Luna. No requiere el cliente. */
public class Vista {
    static final int W=2000,H=1125;
    static final double S=11.0;
    static final BufferedImage frame=new BufferedImage(W,H,BufferedImage.TYPE_3BYTE_BGR);
    static final BufferedImage fondo=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
    static BufferedImage luna;
    static class Linea implements Orbitas.Punto {
        final Graphics2D g;
        int n;
        final Path2D.Double p=new Path2D.Double();
        Linea(Graphics2D g){this.g=g;}
        public void poner(double x,double y,int color){
            if(!Double.isFinite(x+y)||Math.hypot(x,y)>60)throw new AssertionError();
            if(n%4==0){p.reset();p.moveTo(x,y);}
            else p.lineTo(x,y);
            if(++n%4==0){p.closePath();g.setColor(new Color(color,true));g.fill(p);}
        }
    }
    static void fondo(){
        Graphics2D g=fondo.createGraphics();
        g.setPaint(new LinearGradientPaint(0,0,0,H,new float[]{0,.43f,.75f,.93f,1},new Color[]{
            new Color(0x050c28),new Color(0x0b143b),new Color(0x302b69),new Color(0x814d9a),new Color(0xbb72af)}));
        g.fillRect(0,0,W,H);
        g.dispose();
    }
    static void mostrar(double t){
        Graphics2D g=frame.createGraphics();
        g.drawImage(fondo,0,0,null);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        Random r=new Random(2027);
        for(int i=0;i<490;i++){
            int x=r.nextInt(W), y=r.nextInt(H);
            double z=Math.pow(r.nextDouble(),6);
            int a=(int)((.8+.2*Math.sin(t*Math.PI/2+r.nextDouble()*6))*(110+140*z));
            g.setColor(new Color(196,226,255,a));
            g.fillOval(x,y,1+(int)(z*3),1+(int)(z*3));
            if(z>.92){g.drawLine(x+1,y-3,x+1,y+5);g.drawLine(x-3,y+1,x+5,y+1);}
        }
        g.translate(W/2,H*.50);g.scale(S,-S);
        var l=new Linea(g);
        Orbitas.dibujar(t,false,l);
        int a=(int)Orbitas.LADO;
        g.drawImage(luna,-a,a,2*a,-2*a,null);
        Orbitas.dibujar(t,true,l);
        if(l.n!=4*(288*3+16*5))throw new AssertionError(l.n);
        g.dispose();
    }
    public static void main(String[] args)throws Exception{
        luna=ImageIO.read(new File("src/main/resources/assets/moonlight_cielo/textures/environment/luna_santuario.png"));
        fondo();
        if(args.length==0){mostrar(8);ImageIO.write(frame,"png",new File("arte/arquitectura/Fondo.png"));return;}
        for(int i=0;i<360;i++){
            mostrar(Orbitas.reloj(i,0));
            System.out.write(((DataBufferByte)frame.getRaster().getDataBuffer()).getData());
        }
    }
}
