import java.util.Random;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

/** Genera desde cero la superficie del disco y su corona exterior en RGBA. */
public class Luna {
    static final int N=512;
    static final Random rng=new Random(72167);
    static final double[][] field=new double[N][N];
    static double mix(double a,double b,double t){return a+(b-a)*t;}
    static int ch(double x){return Math.clamp((int)x,0,255);}
    static void octave(int n,double weight){
        double[][] g=new double[n+1][n+1];
        for(var row:g)for(int j=0;j<=n;j++)row[j]=rng.nextGaussian();
        for(int y=0;y<N;y++)for(int x=0;x<N;x++){
            double a=(double)x*n/N,b=(double)y*n/N;
            int i=(int)a,j=(int)b;
            field[y][x]+=weight*mix(mix(g[i][j],g[i+1][j],a-i),mix(g[i][j+1],g[i+1][j+1],a-i),b-j);
        }
    }
    public static void main(String[] args)throws Exception{
        for(int i=0;i<7;i++)octave(5<<i,.64*Math.pow(.76,i));
        for(int j=0;j<150;j++){
            int a=rng.nextInt(120,392),b=rng.nextInt(120,392);
            int r=2+(int)(Math.pow(rng.nextDouble(),4)*18);
            for(int y=-r-2;y<=r+2;y++)for(int x=-r-2;x<=r+2;x++){
                double d=Math.hypot(x,y)/r;
                if(d<1.08)field[b+y][a+x]+=d<.78?-.75+.48*y/r:.43-.6*y/r;
            }
        }
        var image=new BufferedImage(N,N,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<N;y++)for(int x=0;x<N;x++){
            double d=Math.hypot(x-255.5,y-255.5)/132;
            int rgb;
            if(d>1){
                double glow=Math.exp(-5*(d-1))*(1-Math.min(1,Math.pow(d-1,8)));
                rgb=ch(220*glow)<<24 | ch(45+140*glow)<<16 | ch(125+105*glow)<<8 | 255;
            }else{
                double f=field[y/2*2][x/2*2];
                double v=Math.floor(12*Math.clamp(.64+.23*f+.14*(256-y)/132+.42*Math.pow(d,9),0.,1.))/12;
                if(d>.983)v=1;
                rgb=0xff000000|ch(67+181*v)<<16|ch(120+134*v)<<8|ch(199+72*v);
            }
            image.setRGB(x,y,rgb);
        }
        ImageIO.write(image,"PNG",new File(args[0]));
    }
}
