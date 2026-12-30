import moonlight.cielo.logica.eclipse.*;
public class PruebaLimites {
 public static void main(String[] args){
  var e=PruebaCorona.preparar(0);
  e.recibir(210,CoronaEquilibrio.Tipo.CUERPO,8,true,true,Eclipse.Arma.LUNARIS);
  for(int i=0;i<=180;i++){
   if(e.atacar(210+i,20)!=(i<180?23:20)||e.resistir(210+i,20)!=(i<180?16:20))throw new AssertionError(i);
  }
  if(e.paso(390,true).curacionSolicitada()!=2||e.paso(391,true).curacionSolicitada()!=0||e.listo()!=2010)throw new AssertionError();
  var r=new Eclipse(392,e.listo());
  if(r.abierto()||r.listo()!=2010)throw new AssertionError();
  System.out.println("OK límites de bonificación, curación única y reconstrucción de recarga");
 }
}
