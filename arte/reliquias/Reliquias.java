import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import java.util.Random;
public class Reliquias {
    static final File base=new File("src/main/resources/assets/moonlight_cielo/textures");
    static int c(String s){return 0xff000000|Integer.parseInt(s,16);}
    static BufferedImage img(int h){return new BufferedImage(16,h,BufferedImage.TYPE_INT_ARGB);}
    static void save(BufferedImage im,String n)throws Exception{ImageIO.write(im,"png",new File(base,n+".png"));}
    static String[] split(String s){return s.split(" ");}
    static void crown(boolean on)throws Exception{
        var im=img(16);
        String[] pal=split(on?"21142d 78402b bf6923 f4a631 ffda63 fff7bd 211734 52306f 9350b7 831595 ec15ba ff85ef ffffff":
            "151329 45344a 6c5867 928399 c2b6c9 f5edf3 191936 343063 615580 351659 622695 a863d3 e7bbff");
        String[] rows={"........",".......5","......45",".......3",".5....45",".43...03","542..5.2","23..377n","142.3nn3","0314354a","0n5324ab",".1781abC",".1n873ab","..12314a","....1224",".......1"};
        String key="012345n78abCd";
        for(int y=0;y<16;y++)for(int x=0;x<15;x++){
            char a=rows[y].charAt(Math.min(x,14-x));
            if(a=='.')continue;
            int k=key.indexOf(a);
            if(x>7&&k>=3&&k<=5)k--;
            if(!on && (y<3||x==13&&y==4))continue;
            if(y==11&&x==7)k=12;
            im.setRGB(x,y,c(pal[k]));
        }
        if(on){
            im.setRGB(7,0,c("ffd555")); im.setRGB(7,1,c("ffffff"));
            im.setRGB(6,1,c("ffe689"));im.setRGB(8,1,c("ffe689"));
            im.setRGB(6,2,0);im.setRGB(8,2,0);im.setRGB(7,3,0);
            im.setRGB(12,1,c("fff5ab")); im.setRGB(2,2,c("ffb8f1"));
        }
        save(im,on?"item/corona_eclipse_eterno":"item/corona_dormida");
    }
    public static void main(String[] args)throws Exception{
        var r=new Random(47);
        for(boolean on:new boolean[]{false,true}){
            crown(on);
            String suffix=on?"_activo":"";
            var side=img(16);var top=img(16);
            String[] stone=split("fff5dd f6ede5 e8dfdf d6ced9 bbb1c7 9c92af");
            String[] ink=split(on?"142848 075778 14cfe9 a6ffff":"14132e 222048 49417e 7971a1");
            String[] pattern={"11111111111111","12222111122221","12111111111121","12221111112221","11111111111111"};
            for(int y=0;y<16;y++)for(int x=0;x<16;x++){
                int d=Math.min(Math.min(x,15-x),Math.min(y,15-y));
                int k=r.nextInt(3)+1;
                if((x+y/2)%9==0)k++;
                String v=stone[k];
                if(d==0)v=stone[x==0||y==0?0:4];
                if(d==2)v="c78a40";
                if(d==3)v=ink[0];
                if(d>=4)v=ink[d==4||d==6&&((x+y)%2==0)?2:1];
                top.setRGB(x,y,c(v));
                String u=stone[y==0?0:y==1?k:y==2?4:y==3?5:k];
                if(y>=5&&y<=9&&x>=1&&x<=14){
                    int ix=pattern[y-5].charAt(x-1)-48;
                    u=ink[ix==2&&x%4==1?3:ix];
                    int dist=Math.min(Math.abs(x-7),Math.abs(x-8))+Math.abs(y-7);
                    if(dist<=2)u=dist==2?"efaf43":dist==1?"9432a8":on?"ff99ff":"e76ce8";
                }
                if(y>=11)u=split("fff4a5 ffd466 eba53d b66b26 824021")[Math.min(4,y-11+(x%7==2?1:0))];
                side.setRGB(x,y,c(u));
            }
            save(side,"block/altar_talla"+suffix);save(top,"block/altar_mesa"+suffix);
        }
        var pulse=img(64);
        String[] light=split("81ecff c1ffff ffffff 9efaff");
        for(int y=0;y<64;y++)for(int x=0;x<16;x++){
            int f=y/16,j=y%16;
            String s=x>=12?light[f]:x<6?"ec15ba":"9923b9";
            if(x<12&&x+j<10)s="ff83f4";
            if(x<12&&Math.abs(x-5)+Math.abs(j-6)<new int[]{2,4,6,4}[f])s="fff4ff";
            pulse.setRGB(x,y,c(s));
        }
        save(pulse,"block/altar_pulso");
    }
}
