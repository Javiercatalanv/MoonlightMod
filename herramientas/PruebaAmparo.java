import moonlight.cielo.logica.eclipse.*;
public class PruebaAmparo {
 public static void main(String[] args){
  int n=0;
  for(int fin=0;fin<=180;fin++)for(int i=-1;i<=64;i++)for(int m=0;m<4;m++){
   double t=i*.5;
   var c=Amparo.ver(t,fin,(m&1)>0,(m&2)>0,true);
   if(c.opacidad()<0||c.opacidad()>.92||c.pulso()<0||c.pulso()>1||
     (m!=0&&(c.cuerpos()||c.opacidad()!=0))||
     ((t<0||t>=30||t>=fin+3)&&(c.cuerpos()||c.pulso()!=0)))throw new AssertionError();
   n++;
  }
  System.out.println(n+" muestras de tiempo y visibilidad correctas");
 }
}
