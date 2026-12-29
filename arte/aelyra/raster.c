// Proyección ortográfica con búfer de profundidad. Cada cara es un paralelogramo UV.
#include <math.h>
#include <stdint.h>
void render(int w,int h,int count,float *rows,float *tex,float *emi,float *rgb,float *depth,float *light){
 for(int i=0;i<count;i++,rows+=20){
  float *a=rows,*b=rows+3,*c=rows+6,*d=rows+9;
  float bx=b[0]-a[0],by=b[1]-a[1],dx=d[0]-a[0],dy=d[1]-a[1],det=bx*dy-by*dx;
  if(fabsf(det)<.001)continue;
  int x0=fmaxf(0,floorf(a[0]+fminf(0,bx)+fminf(0,dx))),x1=fminf(w-1,ceilf(a[0]+fmaxf(0,bx)+fmaxf(0,dx)));
  int y0=fmaxf(0,floorf(a[1]+fminf(0,by)+fminf(0,dy))),y1=fminf(h-1,ceilf(a[1]+fmaxf(0,by)+fmaxf(0,dy)));
  float inv=1.f/det;
  for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){
   float s=x+.5f-a[0],t=y+.5f-a[1],u=(s*dy-t*dx)*inv,v=(t*bx-s*by)*inv;
   if(u<0||v<0||u>1||v>1)continue;
   int p=y*w+x;
   float z=a[2]+u*(b[2]-a[2])+v*(d[2]-a[2]);
   if(depth[p]>=z)continue;
   depth[p]=z;
   int tx=rows[12]+u*(rows[14]-rows[12]-.0002f),ty=rows[13]+v*(rows[15]-rows[13]-.0002f);
   int q=(ty*512+tx)*3;
   for(int j=0;j<3;j++){
    float l=emi[q+j]*rows[19];
    rgb[3*p+j]=tex[q+j]*rows[16+j]+l*.54f;
    light[3*p+j]=l;
   }
  }
 }
}
