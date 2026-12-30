import moonlight.cielo.cliente.celestial.LuzFinal;
public class PruebaLuz {
 static int vertices=0,n=0,mayor=0;
 static void entrada(double x,double y,double z,int rgb,double alfa) {
  if(!Double.isFinite(x+y+z+alfa)||alfa<0||alfa>1)throw new AssertionError();
  vertices++;
 }
 static void comprobar(boolean visible){
  if(vertices%4!=0||(vertices>0)!=visible)throw new AssertionError(vertices);
  mayor=Math.max(mayor,vertices);vertices=0;n++;
 }
 public static void main(String[] args){
  for(int k=0;k<=400;k++){
   double u=k/400.;
   for(int j=0;j<4;j++){
    LuzFinal.sello(PruebaLuz::entrada,j,k,u);comprobar(u<1);
   }
   for(boolean alto:new boolean[]{false,true}){
    LuzFinal.barrera(PruebaLuz::entrada,4.95,u,u,k,alto);comprobar(u>0);
    LuzFinal.onda(PruebaLuz::entrada,40*u,5,1-u,alto);comprobar(u>0&&u<1);
   }
  }
  System.out.println(n+" controles de mallas, opacidad y extremos. Máximo por llamada "+mayor+" vértices.");
 }
}
