import moonlight.cielo.cliente.celestial.Orbitas;
import java.util.*;
import java.nio.file.*;

// Muestreo de las líneas de visión a los centros de las gemas. Solo obstáculos de la arena.
public class Visibilidad implements Orbitas.Punto {
    final boolean[][][] mapa=new boolean[111][111][32];
    final Set<Integer> colores=new HashSet<>();
    int n, total, centro, entrada;
    double x0,y0;
    boolean tapa(double x,double y,int inicio){
        double norte=100*Orbitas.COS-y*Orbitas.SEN, altura=100*Orbitas.SEN+y*Orbitas.COS;
        for(double d=0;d<inicio+53;d+=.125){
            int h=(int)Math.floor(1.62+d*altura/norte);
            if(h>=32)break;
            int i=55+(int)Math.round(d*x/norte);
            if(i>=0 && i<111 && mapa[i][55+inicio-(int)Math.round(d)][h])return true;
        }
        return false;
    }
    public void poner(double x,double y,int color){
        int v=n++%4;
        if(!colores.contains(color))return;
        if(v==0){x0=x;y0=y;}
        if(v!=2)return;
        x=(x+x0)/2;y=(y+y0)/2;
        total++;
        if(tapa(x,y,0))centro++;
        if(tapa(x,y,38))entrada++;
    }
    public static void main(String[] args)throws Exception{
        for(String archivo:args){
            var p=new Visibilidad();
            for(var linea:Files.readAllLines(Path.of(archivo))){
                var a=linea.split(" ");
                int h=Integer.parseInt(a[1]);
                if(h>=0)p.mapa[55+Integer.parseInt(a[0])][55+Integer.parseInt(a[2])][h]=true;
            }
            for(int i=0;i<16;i++)p.colores.add(Orbitas.colorGema(i));
            for(int tick=0;tick<9600;tick+=10){
                double t=Orbitas.reloj(tick,0);
                Orbitas.dibujar(t,false,p);
                Orbitas.dibujar(t,true,p);
            }
            if(p.total!=15360)throw new AssertionError(p.total);
            System.out.printf("%s: centro %d, entrada %d de %d%n",archivo,p.centro,p.entrada,p.total);
        }
    }
}
