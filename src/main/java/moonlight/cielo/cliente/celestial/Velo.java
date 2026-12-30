package moonlight.cielo.cliente.celestial;

/** Coordenadas en píxeles relativas a los hombros. No crea entidades ni conserva historial. */
final class Velo {
    interface Vertice { void punto(double x,double y,double z,int rgb,float alfa); }
    static double s(double a){a=Math.clamp(a,0,1);return a*a*(3-2*a);}
    // Orden de los 59 huesos de los dos modelos de Arte 16 v4.1.
    static float resto(int i,double salida){
        if(salida<=0)return 1;
        int j=i>=30?i-29:i, k=(j+9)%10;
        double orden=i==0?.79:k==0?.71:k==1?.59:.075*(k-2);
        return (float)(1-s((salida-orden)/.21));
    }
    static void rombo(Vertice v,double x,double y,double z,double w,double h,double a,int c,double f){
        if(f<.012)return;
        double co=Math.cos(a),si=Math.sin(a);
        v.punto(x-h*si,y+h*co,z,c,(float)f);
        v.punto(x+w*co,y+w*si,z,c,(float)f);
        v.punto(x+h*si,y-h*co,z,c,(float)f);
        v.punto(x-w*co,y-w*si,z,c,(float)f);
    }
    static void dibuja(Vertice v,double t,double salida,boolean sello,boolean ligera,boolean minima){
        double fuerza=s((t-11)/16)*(1-s(salida*1.65));
        if(!minima&&fuerza>0)for(int lado=-1;lado<=1;lado+=2){
            int tono=lado<0?0xffc255:0xac72ff, claro=lado<0?0xfff6cb:0xecd7ff;
            int n=ligera?5:13;
            for(int i=0;i<n;i++){
                double u=(t/54.+(i+.25)/n)%1,a=u*7.3-t*.038,r=10+2*Math.cos(u*5.6);
                double x=lado*r*Math.cos(a),z=lado*r*Math.sin(a),y=23-26*u;
                double l=fuerza*Math.sin(u*Math.PI),h=.36+.43*Math.sin(i*7+t*.12);
                rombo(v,x,y,z,.42,1.3+h,lado*.56,tono,.84*l);
                if(i%3==0)rombo(v,x,y,z-.04,.93,.21,lado*.56,claro,l);
            }
            if(!ligera)for(int i=0;i<23;i++){
                double u=i/23.,a=u*7.3-t*.038,r=10+2*Math.cos(u*5.6);
                double x=lado*r*Math.cos(a),z=lado*r*Math.sin(a),y=23-26*u;
                double b=a+7.3/23,r2=10+2*Math.cos((u+1./23)*5.6);
                double xx=lado*r2*Math.cos(b),zz=lado*r2*Math.sin(b);
                double w=.09+.23*Math.sin(Math.PI*u);
                float f=(float)(fuerza*Math.sin(Math.PI*u)*.74);
                v.punto(x,y-w,z,tono,f);v.punto(xx,y-26./23-w,zz,tono,f);
                v.punto(xx,y-26./23+w,zz,tono,f);v.punto(x,y+w,z,tono,f);
            }
        }
        if(salida<=0||salida>=1||!sello)return;
        double f=s(salida*3)*(1-s((salida-.72)/.28)),r=1.8+f*.82;
        int n=minima?12:ligera?18:30;
        for(int i=0;i<n;i++){
            double a=i*2*Math.PI/n;
            rombo(v,r*Math.cos(a),5+r*Math.sin(a),-7.5,.38,r*4/n,a,i<n/2?0xb784ff:0xffda86,f);
        }
        rombo(v,0,5,-7.6,.36,2*(1-f)+.7,0,0xfff7da,f);
        rombo(v,0,5,-7.6,1.23,.23,0,0xfff7da,f);
    }
}
