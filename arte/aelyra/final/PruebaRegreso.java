import moonlight.cielo.cliente.celestial.*;
public class PruebaRegreso{
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  double vmax=0;
  for(int i=0;i<9600;i++){
   var e=new EclipseRegreso(i,600);
   ok(Math.abs(Math.sin(e.angulo()-Math.PI*.75))<1e-12 && Math.cos(e.angulo()-.75*Math.PI)>0);
   var a=new EclipseRegreso(i,0);
   ok(a.luces()==16 && a.adelanto()==0 && e.luces()==1 && e.brillo(15)==1);
   for(int j=1;j<=600;j++){
    var b=new EclipseRegreso(i,j);
    double v=(a.angulo()-b.angulo())/(1.5*Math.PI/800);
    ok(v>.999999 && v<3.7);
    vmax=Math.max(v,vmax);
    a=b;
   }
  }
  for(int j=0;j<=760*4;j++){
   var a=new EclipseRegreso(9420,j/4.);
   int n=0;
   for(int id=0;id<16;id++) if(a.brillo(id)>0)n++;
   ok(n==a.luces());
   int[] k={0};
   Orbitas.Punto p=(x,y,c)->{ok(Double.isFinite(x+y));k[0]++;};
   Orbitas.eclipse(a,false,p);Orbitas.eclipse(a,true,p);a.sombra(-10,12,p);ok(k[0]%4==0);
   if(j>=652*4)ok(a.posicion(new EclipseRegreso.Punto(5,1,-11)).equals(new EclipseRegreso.Punto(0,12,-36)));
  }
  System.out.println("9600 inicios, 5760000 intervalos, 3041 muestras con fracciones. Velocidad máxima x"+vmax);
 }
}
