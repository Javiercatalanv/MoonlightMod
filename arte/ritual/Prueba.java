import moonlight.cielo.cliente.celestial.Ritual;
public class Prueba {
    public static void main(String[] a){
        for(int j=0;j<4800;j++){
            double edad=j*.125;
            int[] n={0,0};
            Ritual.dibujar(edad,edad,(x,y,z,w,h,d,r,c,alpha)->{
                if(!Double.isFinite(x+y+z+w+h+d+r+alpha)||alpha<0||alpha>1||w<=0||h<=0||d<=0||y<7||y+h>90)throw new AssertionError(edad);
                if(y+h>20)n[1]++;
                n[0]++;
            });
            if(n[0]>36||n[0]<13 || (edad>=38&&n[1]!=0) || (edad==19&&n[1]!=3))throw new AssertionError(edad);
        }
        System.out.println("4800 muestras de geometría correctas");
    }
}
