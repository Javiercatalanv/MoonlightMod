import java.awt.*;
import java.awt.image.*;
import java.awt.geom.*;
import java.io.*;
import javax.imageio.ImageIO;

public class Catalogo {
    static final BufferedImage sheet=new BufferedImage(1500,1480,BufferedImage.TYPE_INT_RGB);
    static final Graphics2D g=sheet.createGraphics();
    static final Color gold=new Color(0xffda91), white=new Color(0xfaf1e4), quiet=new Color(0xbcbde1);
    static BufferedImage tex(String id)throws Exception{
        return ImageIO.read(new File("src/main/resources/assets/moonlight_cielo/textures/block/"+id+".png"));
    }
    static void text(String t,int x,int y,int pt,Color c){
        g.setColor(c);g.setFont(new Font(pt>32?"Serif":"SansSerif",Font.PLAIN,pt));
        g.drawString(t,x-g.getFontMetrics().stringWidth(t)/2,y);
    }
    static void face(String id,AffineTransform a,int shade)throws Exception{
        g.drawImage(tex(id),a,null);
        if(shade>0){
            g.setColor(new Color(13,9,52,shade));
            g.fill(a.createTransformedShape(new Rectangle(0,0,16,16)));
        }
    }
    static void block(String id,int x,int y,int k,boolean top)throws Exception{
        String side=id.startsWith("incrustacion")?"piedra_firmamento":id;
        face(side,new AffineTransform(k,k/2.,0,k,x-16*k,y-8*k),17);
        face(side,new AffineTransform(k,-k/2.,0,k,x,y),68);
        if(top)face(id.startsWith("columna")?"marmol_pulido":id,new AffineTransform(k,k/2.,-k,k/2.,x,y-16*k),0);
    }
    static void line(int y){
        g.setColor(new Color(0x51455f));g.drawLine(62,y,1438,y);
    }
    public static void main(String[] args)throws Exception{
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0,0,new Color(0x171834),0,1450,new Color(0x080c21)));g.fillRect(0,0,1500,1480);
        text("M O O N L I G H T     /     S A N T U A R I O   L U N A R",750,49,18,gold);
        text("Materiales de Aelyra",750,112,53,white);line(145);
        String[] ids={"marmol_celestial","marmol_pulido","ladrillos_celestiales","marmol_cincelado","columna_celestial_00","oro_divino","piedra_firmamento_1","incrustacion_astral_15","luminaria_celestial","roca_celestial_antigua"};
        String[] labels={"Mármol celestial","Mármol pulido","Ladrillos celestiales","Mármol cincelado","Columna celestial","Oro divino","Piedra del firmamento","Incrustación astral","Luminaria celestial","Roca celestial antigua"};
        for(int i=0;i<10;i++){
            int x=194+i%5*278,y=260+i/5*254;block(ids[i],x,y,5,true);text(labels[i],x,y+155,21,white);
        }
        line(705);text("Columnas continuas",360,764,37,gold);text("Trazos del suelo",927,764,37,gold);
        text("Obelisco",1290,764,37,gold);
        for(int k=0;k<3;k++){
            int h=1<<k,x=150+k*210;
            for(int j=0;j<h;j++)block("columna_celestial_"+(j==h-1?0:1)+(j==0?0:1),x,1015-j*48,3,j==h-1);
            text(h==1?"1 bloque":h+" bloques",x,1130,20,quiet);
        }
        int[][] tiles={{6,10,12},{5,-1,5},{3,10,9}};
        for(int j=0;j<3;j++)for(int i=0;i<3;i++){
            int n=tiles[j][i];
            g.drawImage(tex(n<0?"piedra_firmamento":"incrustacion_astral_"+n),771+i*96,805+j*96,96,96,null);
        }
        text("Unión horizontal",915,1130,20,quiet);
        for(int j=0;j<2;j++){
            g.drawImage(tex("cara_obelisco_"+j),1210,795+158*j,144,144,null);
        }
        text("Apagado y encendido",1282,1130,20,quiet);
        line(1167);text("Las dieciséis gemas",750,1220,37,gold);
        String[] names="Verdad Justicia Guía Valor Vida Amor Memoria Esperanza Secreto Perdón Libertad Refugio Descanso Duelo Olvido Regreso".split(" ");
        for(int i=0;i<16;i++){
            int x=141+174*(i%8),y=1244+116*(i/8);
            g.drawImage(tex("glifo_lunar_"+i),x-40,y,80,80,null);text(names[i],x,y+101,18,white);
        }
        ImageIO.write(sheet,"png",new File("Materiales-Aelyra.png"));
    }
}
