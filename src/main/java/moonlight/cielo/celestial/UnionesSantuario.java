package moonlight.cielo.celestial;

import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.PlanoSantuario.Pieza;
import moonlight.cielo.logica.celestial.PlanoSantuario.Que;
import java.util.HashSet;
import java.util.Set;

/** El generador no notifica vecinos. Consultar el plano definitivo evita depender del orden de colocación. */
final class UnionesSantuario {
    private UnionesSantuario() {}
    private record Pos(int x,int y,int z) {}
    private static final Set<Pos> RUINAS = new HashSet<>();
    private static final int[][] GLIFOS = new int[16][2];
    private static final Set<Pos> TRAZOS = new HashSet<>();
    static {
        for (var p:PlanoSantuario.ruinas()) if (p.que()==Que.COLUMNA) RUINAS.add(new Pos(p.x(),p.y(),p.z()));
        for (int i=0;i<16;i++) {
            double a=(i+.5)*Math.PI/8;
            int x=(int)Math.round(21*Math.sin(a)), z=(int)Math.round(21*Math.cos(a));
            GLIFOS[i]=new int[]{x,z};
            // Una constelación breve fuera de cada luz, con huecos para los avisos de suelo.
            int dx=Math.abs(x)>Math.abs(z)?Integer.signum(x):0, dz=dx==0?Integer.signum(z):0;
            for (int j=1;j<=4;j++) TRAZOS.add(new Pos(x+dx*j,-1,z+dz*j));
            TRAZOS.add(new Pos(x+dx*4-dz,-1,z+dz*4+dx));
        }
    }
    static boolean columna(Pieza p,int dy) {
        return PlanoSantuario.que(p.x(),p.y()+dy,p.z())==Que.COLUMNA || RUINAS.contains(new Pos(p.x(),p.y()+dy,p.z()));
    }
    static int gema(int x,int z) {
        for(int i=0;i<16;i++) if(GLIFOS[i][0]==x && GLIFOS[i][1]==z) return i;
        return -1;
    }
    static int tramos(int x,int z) {
        if(!TRAZOS.contains(new Pos(x,-1,z)))return -1;
        return (TRAZOS.contains(new Pos(x,-1,z-1))?1:0) | (TRAZOS.contains(new Pos(x+1,-1,z))?2:0)
             | (TRAZOS.contains(new Pos(x,-1,z+1))?4:0) | (TRAZOS.contains(new Pos(x-1,-1,z))?8:0);
    }
}
