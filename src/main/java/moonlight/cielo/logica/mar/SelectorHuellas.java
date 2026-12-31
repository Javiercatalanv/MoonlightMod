package moonlight.cielo.logica.mar;

import java.util.Optional;
import java.util.SplittableRandom;

/** Candidatos locales al chunk. El llamador debe comprobar terreno y reservas antes de colocar. */
public final class SelectorHuellas {
    private SelectorHuellas() {}
    public record Plan(String ruta, int giro, int x, int z, int ancho, int fondo, int alto, int cimientos) {
        /** Origen local para una plantilla con pivote (0,0,0) y rotación horaria. */
        public int origenX(){return x + ((giro==1||giro==2)?ancho-1:0);}
        public int origenZ(){return z + ((giro==2||giro==3)?fondo-1:0);}
    }
    private record Tipo(String nombre,int peso,int ancho,int fondo,int base,int[] altos){}
    private static final Tipo[] TIPOS={
        new Tipo("espadas",10,5,5,1,new int[]{7,6,3}),
        new Tipo("puente",8,5,9,1,new int[]{5,5,5}),
        new Tipo("impacto",18,7,7,2,new int[]{4,3,3}),
        new Tipo("columnas",16,7,5,1,new int[]{8,9,5}),
        new Tipo("vetas",22,5,5,1,new int[]{6,6,4}),
        new Tipo("senda",26,5,9,1,new int[]{3,3,3})
    };
    public static Optional<Plan> proponer(long semilla,int cx,int cz,boolean reservado,int unoDe){
        if(unoDe<1) throw new IllegalArgumentException("unoDe");
        if(reservado)return Optional.empty();
        long par=((long)cx<<32)|Integer.toUnsignedLong(cz);
        var r=new SplittableRandom(semilla^par^0x3504CB20417D3D67L);
        if(r.nextInt(unoDe)!=0)return Optional.empty();
        int sorteo=r.nextInt(100);
        for(var t:TIPOS){
            sorteo-=t.peso;
            if(sorteo>=0)continue;
            int v=r.nextInt(3),g=r.nextInt(4);
            int w=g%2==0?t.ancho:t.fondo,d=g%2==0?t.fondo:t.ancho;
            int x=2+r.nextInt(13-w),z=2+r.nextInt(13-d);
            String ruta="vestigios/"+t.nombre+new String[]{"","_b","_c"}[v];
            return Optional.of(new Plan(ruta,g,x,z,w,d,t.altos[v],t.base));
        }
        throw new IllegalStateException("Pesos");
    }
}
