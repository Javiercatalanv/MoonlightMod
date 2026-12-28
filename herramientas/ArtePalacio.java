import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Pixel art original de la catedral. Uso desde la raíz: java herramientas/ArtePalacio.java */
class ArtePalacio {
    static final int[] P = {0x0B1026,0x151935,0x1B2450,0x283463,0x2F3E7E,0x4A5E91,0x7293BD,0xA5C4E0,
        0xC9F0FF,0xDFEBFA,0xF1F7FF,0xFFFFFF,0x977146,0xDEB663,0xFFF6D8,0x7FC4F5};
    static final String[] N = {"nocturno_envejecido","nocturno_agrietado","marmol_selenita","lunar_cincelado",
        "obsidiana_real","hierro_lunar","cristal_celestial","baldosa_ceremonial","candelabro_lunar"};
    static int pixel(int n,int x,int y) {
        int u=Math.min(x,15-x), v=Math.min(y,15-y), borde=Math.min(u,v);
        int r=Math.floorMod(345*x+133*y+x*y*157+n*17,37);
        double radio=Math.hypot(x-7.5,y-7.5);
        switch(n) {
            case 0: case 1:
                int a=(x+y/4%2*4)%8;
                if(y%4==3||a==7) return 0;
                if(n==1 && y>2 && y<12 && x==new int[]{0,0,0,9,9,8,7,8,8,9,8,8}[y]) return 0;
                if(y%4==0 && a<6) return r<8 ? 3:4;
                return r<5 ? 3 : r<11 || a==6 ? 1:2;
            case 2:
                int veta=Math.floorMod(x+y*2/3+(int)(1.6*Math.sin(y*.8)),16);
                return veta==3 && r>9 ? 7 : veta==4 || r<5 ? 9 : r>32 ? 11:10;
            case 3:
                if(borde==0) return x+y<15?6:2;
                if(u+v==3) return 13;
                if(radio<5.8 && Math.hypot(x-10,y-5)>5.2) return radio>5?7:10;
                if((x==10&&y>=3&&y<=7)||(y==5&&x>=9&&x<=11)) return 14;
                return borde==1?1:r<8?4:3;
            case 4:
                if(u+v==2) return 12;
                if(borde==0) return 0;
                return (x+y)%13==0 && r<14?3:r<7?0:1;
            case 5:
                if(u==2&&v==2) return 10;
                if(u+v<=1 || borde==1) return 3;
                if(borde==0) return x+y<15?7:2;
                return (x+y)%9<2 ? 6 : r<6 ? 4:5;
            case 6:
                if(borde==0) return 6;
                if(u+v==3 || (x==6&&y>=5&&y<=9)||(y==7&&x>=5&&x<=7)) return 11;
                return (x+y)%11<2 ? 8:15;
            case 7:
                if(borde==0) return 1;
                if(u+v==8 || u+v==3) return x+y<15?13:12;
                if(u+v==9) return 0;
                if(radio<1.9 || (u==7||v==7) && radio<5) return 14;
                return u+v>9 ? 4:2;
            default: return y<3 ? 15 : y<6 ? 8 : y<9 ? 11 : y<13 ? 8:15;
        }
    }
    public static void main(String[] args) throws Exception {
        for(int i=0;i<N.length;i++){
            var imagen=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<16;y++)for(int x=0;x<16;x++){
                int c=pixel(i,x,y);
                int alfa=i!=6?255:c==15?56:c==8?120:220;
                imagen.setRGB(x,y,(alfa<<24)|P[c]);
            }
            ImageIO.write(imagen,"png",new File("src/main/resources/assets/moonlight_cielo/textures/block/"+N[i]+".png"));
        }
    }
}
