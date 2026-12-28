import moonlight.cielo.cliente.celestial.Orbitas;

/** Recorre el periodo conjunto y comprueba los límites de las dos pasadas. */
public class PruebaOrbitas implements Orbitas.Punto {
    int total;
    final java.util.Set<Integer> paleta = new java.util.HashSet<>();
    final java.util.Set<Integer> vistas = new java.util.HashSet<>();
    double suma;
    public void poner(double x,double y,int argb){
        if(!Double.isFinite(x+y)||Math.hypot(x,y)>60 || (argb>>>24)==0)throw new AssertionError();
        if ((total%4)==0 && paleta.contains(argb) && !vistas.add(argb)) throw new AssertionError("Color duplicado");
        total++;
        suma+=x*3+y*7;
    }
    double probar(double t){
        total=0;suma=0;vistas.clear();
        Orbitas.dibujar(t,false,this);
        if(total%4!=0||total<1728)throw new AssertionError();
        Orbitas.dibujar(t,true,this);
        if(!vistas.equals(paleta))throw new AssertionError("Falta un color");
        if(total!=3776)throw new AssertionError(total);
        return suma;
    }
    public static void main(String[] args){
        var p=new PruebaOrbitas();
        for (int i=0;i<16;i++) p.paleta.add(Orbitas.colorGema(i));
        if (p.paleta.size()!=16) throw new AssertionError();
        for(int i=0;i<9600;i++){
            double t=Orbitas.reloj(i,.5F);
            if(t!=Orbitas.reloj(i+9600L,.5F))throw new AssertionError();
            p.probar(t);
        }
        if(Math.abs(p.probar(0)-p.probar(480))>.001)throw new AssertionError("Salto al reiniciar");
        System.out.println("9600 instantes correctos. 3776 vértices por fotograma de órbitas.");
    }
}
