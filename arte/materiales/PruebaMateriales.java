package moonlight.cielo.celestial;
import java.util.*;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.PlanoSantuario.Pieza;
import moonlight.cielo.logica.celestial.PlanoSantuario.Que;
public class PruebaMateriales {
    public static void main(String[] args) {
        Set<List<Integer>> columnas=new HashSet<>();
        var finales=new LinkedHashMap<List<Integer>,Pieza>();
        for(var p:PlanoSantuario.ruinas()){
            var q=finales.put(List.of(p.x(),p.y(),p.z()),p);
            if(q!=null && !q.equals(p))throw new AssertionError(p);
        }
        List<Pieza> piezas=new ArrayList<>(finales.values());
        for(int i=0;i<PlanoSantuario.CELDAS;i++) {
            var p=PlanoSantuario.celda(i);
            if(p.que()==Que.COLUMNA)piezas.add(p);
        }
        for(var p:piezas)if(p.que()==Que.COLUMNA) columnas.add(List.of(p.x(),p.y(),p.z()));
        int bases=0,topes=0;
        for(var p:piezas)if(p.que()==Que.COLUMNA) {
            for(int dy:new int[]{-1,1})if(UnionesSantuario.columna(p,dy)!=columnas.contains(List.of(p.x(),p.y()+dy,p.z())))
                throw new AssertionError(p);
            if(!UnionesSantuario.columna(p,1))topes++;
            if(!UnionesSantuario.columna(p,-1))bases++;
        }
        if(bases!=208 || topes!=208)throw new AssertionError();
        for(int i=0;i<8;i++) {
            var p=PlanoSantuario.pilar(i);
            for(int y=2;y<=PlanoSantuario.FIN_FUSTE;y++)if(PlanoSantuario.que(p[0]+2,y,p[1])!=Que.COLUMNA)throw new AssertionError();
        }
        Set<Integer> gemas=new HashSet<>();
        int tramos=0;
        for(int x=-50;x<=50;x++)for(int z=-50;z<=50;z++){
            int gema=UnionesSantuario.gema(x,z);
            if(gema>=0 && (PlanoSantuario.que(x,-1,z)!=Que.LUZ || !gemas.add(gema)))throw new AssertionError();
            int m=UnionesSantuario.tramos(x,z);
            if(m<0)continue;
            if(m==0 || !Set.of(Que.MARMOL_LISO,Que.LADRILLO).contains(PlanoSantuario.que(x,-1,z)))throw new AssertionError();
            tramos++;
        }
        if(gemas.size()!=16||tramos!=80)throw new AssertionError();
        System.out.printf("%d bloques de columna, %d bases, %d topes, %d glifos, %d tramos%n",columnas.size(),bases,topes,gemas.size(),tramos);
    }
}
