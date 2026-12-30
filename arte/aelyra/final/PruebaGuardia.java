import static moonlight.cielo.cliente.celestial.GuardiaRegreso.*;
public class PruebaGuardia {
 static void exige(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] a){
  int maximo=0;
  for(int n=-240;n<=720;n++){
   double t=n*.25;
   int[] puntos={0};
   suelo(t,(x,z,c)->{exige(Double.isFinite(x+z));puntos[0]++;});
   exige(puntos[0]%4==0);maximo=Math.max(puntos[0],maximo);
   for(int i=0;i<TOTAL;i++){
    var g=muestra(i,t);
    exige(g.equals(muestra(i,t)));
    exige(g.altura()>=0 && g.altura()<=1 && g.escudo()>=0 && g.escudo()<=1);
    exige(t>=inicio(i)||g.altura()==0);
    exige(t<IMPACTO||g.escudo()==1);
    exige(g.z()<0 && Math.abs(Math.hypot(g.x(),g.z())-4.2)<1e-6);
    for(int j=0;j<i;j++){
     var otro=muestra(j,t);
     exige(Math.hypot(g.x()-otro.x(),g.z()-otro.z())>1.32);
    }
   }
  }
  System.out.println("961 tiempos, 4805 poses, separación, guardia, salida y geometría. Máximo de vértices del suelo "+maximo);
 }
}
