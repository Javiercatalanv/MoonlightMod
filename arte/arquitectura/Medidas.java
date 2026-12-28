package moonlight.cielo.celestial;
import java.io.*;
import java.util.*;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.PlanoSantuario.Pieza;
import moonlight.cielo.logica.celestial.PlanoSantuario.Que;

/** Extrae las celdas del plano para la vista 3D, sin cargar clases de NeoForge. */
public final class Medidas {
    static void comprobar(boolean ok,String texto) { if(!ok)throw new AssertionError(texto); }
    static String material(Pieza p) {
        int x=p.x(),z=p.z();
        if(p.y()==-1) {
            int n=UnionesSantuario.gema(x,z);
            if(n>=0 && p.que()==Que.LUZ)return "glifo_lunar_"+n;
            int t=UnionesSantuario.tramos(x,z);
            if(t>=0)return "incrustacion_astral_"+t;
            if(p.que()==Que.MARMOL_LISO && x*x+z*z<46*46)return "piedra_firmamento";
        }
        return switch(p.que()) {
            case COLUMNA -> "columna_celestial_"+(UnionesSantuario.columna(p,1)?1:0)+(UnionesSantuario.columna(p,-1)?1:0);
            case MARMOL -> "marmol_celestial";
            case LADRILLO -> "ladrillos_celestiales";
            case CINCELADO -> "marmol_cincelado";
            case ORO -> "oro_divino";
            case NOCHE -> "piedra_firmamento";
            case LUZ -> "luminaria_celestial";
            case SELLO -> "cara_obelisco_1";
            case ROCA -> "roca_celestial_antigua";
            case CRISTAL, TURQUESA, FOLLAJE, FLOR, CADENA -> p.que().name();
            case ALTAR -> "marmol_cincelado";
            default -> "marmol_pulido";
        };
    }
    public static void main(String[] args)throws Exception {
        int sellos=0, columnas=0;
        try(var f=new PrintWriter("plano.tsv")){
            for(int i=0;i<PlanoSantuario.CELDAS;i++){
                Pieza p=PlanoSantuario.celda(i);
                if(p.que()==Que.AIRE)continue;
                if(p.que()==Que.SELLO)sellos++;
                if(p.que()==Que.COLUMNA)columnas++;
                comprobar(Math.hypot(p.x(),p.z())<=54,"Fuera del generador "+p);
                f.println(p.x()+" "+p.y()+" "+p.z()+" "+material(p)+" "+p.que()+" "+p.giro());
            }
        }
        comprobar(sellos==16,"sellos");
        for(int n=0;n<8;n++){
            var p=PlanoSantuario.pilar(n);
            for(int y=0;y<28;y++)comprobar(PlanoSantuario.que(p[0],y,p[1])!=Que.AIRE,"eje pilar");
            comprobar(PlanoSantuario.que(p[0],28,p[1])==Que.AIRE,"altura");
            comprobar(PlanoSantuario.que(p[0],24,p[1])==Que.LUZ,"estrella");
        }
        for(int n=0;n<4;n++){
            var o=PlanoSantuario.obelisco(n);
            comprobar(PlanoSantuario.que(o[0],10,o[1])==Que.LUZ,"gema");
            for(var p:PlanoSantuario.sellos(n))comprobar(PlanoSantuario.que(p[0],p[1],p[2])==Que.SELLO,"sello");
        }
        comprobar(PlanoSantuario.que(0,18,-49)==Que.ORO,"loto");
        comprobar(PlanoSantuario.que(0,1,-32)==Que.ALTAR,"altar");
        System.out.println("8 pilares, 4 obeliscos, 16 caras, trono y altar correctos. Bloques de columna de la arena: "+columnas);
    }
}
