import moonlight.cielo.logica.eclipse.*;
import static moonlight.cielo.logica.eclipse.CoronaEquilibrio.Poder.*;
import static moonlight.cielo.logica.eclipse.CoronaEquilibrio.Tipo.*;
import static moonlight.cielo.logica.eclipse.Eclipse.Arma.*;
public class PruebaCorona{
 static int n;
 static void ok(boolean b){n++;if(!b)throw new AssertionError("caso "+n);}
 static Eclipse preparar(long cd){
  var e=new Eclipse(0,cd);
  for(int i=0;i<3;i++){
   int t=i*70;boolean luz=i!=1;
   ok(e.activar(t,luz?LUZ:SOMBRA,true));
   e.recibir(t+1,luz?PROYECTIL:CUERPO,6,true,true,LUNARIS);
   ok(e.estado(t+1).cargas()==i+1);
  }
  ok(e.activar(210,UNION,true));return e;
 }
 public static void main(String[] args){
  for(int dt:new int[]{0,23,24})for(double d:new double[]{0,.5,1,4,8,30})
  for(boolean jur:new boolean[]{true,false})for(long cd:new long[]{0,210,235})
  for(var arma:Eclipse.Arma.values()){
   var e=preparar(cd); int t=210+dt;
   var g=e.recibir(t,CUERPO,d,true,jur,arma);
   ok(g.evitado()==(dt<24?Math.min(8,d):0));
   ok(e.abierto()==(dt<24&&jur&&arma!=OTRA&&cd<=t&&d>=1));
   if(e.abierto()){
    ok(!e.activar(t+75,LUZ,true));
    ok(e.impacto(t+77,ARCO,t-1,true).extraSolicitado()==0);
    ok(e.impacto(t+78,LUNARIS,t,false).extraSolicitado()==0);
    ok(e.paso(t+179,true).curacionSolicitada()==0);
    ok(e.paso(t+180,true).curacionSolicitada()==Math.min(2,d/4));
    ok(e.paso(t+181,true).curacionSolicitada()==0);
   }
  }
  for(int x=0;x<180;x++)for(var a:new Eclipse.Arma[]{LUNARIS,ARCO}){
   var e=preparar(0);e.recibir(211,PROYECTIL,12,true,true,a);
   ok(e.impacto(211+x,a,211,true).extraSolicitado()==4);
   ok(e.impacto(211+x,a,211,true).extraSolicitado()==0);
   ok(e.paso(391,true).curacionSolicitada()==0);
   ok(e.listo()==2011);
  }
  var e=preparar(0);e.recibir(211,CUERPO,6,true,true,ARCO);e.cancelar(220);
  ok(!e.abierto()&&e.listo()==2011&&e.paso(392,true).curacionSolicitada()==0);
  System.out.println(n+" comprobaciones correctas");
 }
}
