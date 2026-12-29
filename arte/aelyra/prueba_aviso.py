"""Ensayo local del aviso sobre plano. Usa el código de dibujo, Accion y Tajo. No arranca el juego."""
from pathlib import Path
from tempfile import TemporaryDirectory
import subprocess as sp,sys
from PIL import Image,ImageDraw,ImageFont
base=Path(__file__).resolve().parents[2]
src=base/'src/main/java/moonlight/cielo'
logic=src/'logica/celestial'
avisos=(src/'cliente/celestial/AvisosCelestiales.java').read_text()
# Solo reemplazamos los imports del juego por dobles del entorno y de la salida de vértices.
imports='import moonlight.cielo.logica.celestial.*;\n'
code=imports+avisos[avisos.index('final class AvisosCelestiales'):] + r'''
record ResourceLocation(boolean filo){
 static ResourceLocation withDefaultNamespace(String s){return new ResourceLocation(false);}
}
class MoonLightCielo{static ResourceLocation id(String s){return new ResourceLocation(true);}}
class LightTexture{static int FULL_BRIGHT;}
class OverlayTexture{static int NO_OVERLAY;}
class PoseStack{
 int n;
 void pushPose(){n++;}
 void popPose(){n--;}
 void translate(double x,double y,double z){}
 Object last(){return null;}
}
class RenderType{static ResourceLocation entityTranslucentEmissive(ResourceLocation r){return r;}}
class Trazos{static final ResourceLocation AVISO=new ResourceLocation(false); static float cuerpo(float f){return f;}}
class Mth{
 static int clamp(int a,int b,int c){return Math.clamp(a,b,c);}
 static float clamp(float a,float b,float c){return Math.clamp(a,b,c);}
 static float lerp(float t,float a,float b){return a+t*(b-a);}
}
record ClipContext(Vec3 a,Vec3 b,Block c,Fluid d,Aelyra e){enum Block{COLLIDER} enum Fluid{NONE}}
class HitResult{
 enum Type{MISS}
 Type getType(){return Type.MISS;}
 boolean isInside(){return false;}
 Vec3 getLocation(){return new Vec3(0,0,0);}
}
class Vec3{
 double x,y,z;
 Vec3(double a,double b,double c){x=a;y=b;z=c;}
 Vec3 add(double a,double b,double c){return new Vec3(x+a,y+b,z+c);}
 Vec3 add(Vec3 p){return add(p.x,p.y,p.z);}
 Vec3 subtract(double a,double b,double c){return add(-a,-b,-c);}
 Vec3 subtract(Vec3 p){return add(p.scale(-1));}
 Vec3 scale(double s){return new Vec3(x*s,y*s,z*s);}
}
class Aelyra{
 float r;
 Aelyra estado(){return this;}
 float rumbo(){return r;}
 Vec3 origen(){return new Vec3(0,0,0);}
 Vec3 getPosition(float t){return origen();}
 int serie(){return (int)r;}
 int getId(){return 1;}
 Accion accion(){return Accion.TAJO_CRECIENTE;}
 boolean isAlive(){return true;}
 float tiempo(float t){return t;}
 Aelyra level(){return this;}
 HitResult clip(ClipContext c){return new HitResult();}
}
class VertexConsumer{
 boolean edge; float x,z,t,r; int hits;
 VertexConsumer addVertex(Object p,float a,float y,float b){x=a;z=b;return this;}
 VertexConsumer setColor(float a,float b,float c,float d){
  if(r==0 && (t==6||t==13||t==23||t==28))System.out.println((int)t+" "+x+" "+z+" "+a+" "+b+" "+c+" "+d+" "+(edge?1:0));
  return this;
 }
 VertexConsumer setUv(float u,float v){
  if(edge){
   double radius=Tajo.filo(t-1+v);
   if(Math.abs(Math.hypot(x,z)-radius)>0.00001)throw new AssertionError("radio");
   double angle=Tajo.diferencia(Tajo.rumbo(x,z),r);
   boolean ok=false;
   for(double center:Tajo.ARCOS)if(Math.abs(angle-center-Tajo.MEDIO*(2*u-1))<.0001)ok=true;
   if(!ok)throw new AssertionError("ángulo");
   hits++;
  }
  return this;
 }
 VertexConsumer setOverlay(int i){return this;}
 VertexConsumer setLight(int i){return this;}
 VertexConsumer setNormal(int a,int b,int c){return this;}
}
class MultiBufferSource extends VertexConsumer{
 VertexConsumer getBuffer(ResourceLocation l){edge=l.filo();return this;}
}
class Ensayo{
 public static void main(String[] args){
  var a=new Aelyra(); var p=new PoseStack();var b=new MultiBufferSource();var clip=a.accion();
  int total=0;
  for(int r:new int[]{0,37,-160,179})for(float t=0;t<=clip.dura();t+=.25f){
    b.r=a.r=r;b.t=t;b.hits=0;
    AvisosCelestiales.dibujar(a,t,p,b);
    boolean activa=t>clip.aviso&&t<=clip.aviso+clip.ejecuta;
    if(activa!=(b.hits>0)||p.n!=0)throw new AssertionError("intervalo o pila");
    total+=b.hits;
  }
  System.err.println(total+" vértices de filo comprobados");
 }
}
'''
out=Path(sys.argv[1]).resolve();out.mkdir(exist_ok=True,parents=True)
with TemporaryDirectory(dir=out) as tmp:
 p=Path(tmp)
 (p/'Ensayo.java').write_text(code)
 (p/'Compila.java').write_text('class Compila {public static void main(String...a){System.exit(javax.tools.ToolProvider.getSystemJavaCompiler().run(null,null,null,a));}}')
 sp.run(['java',str(p/'Compila.java'),'-d',tmp,str(logic/'Accion.java'),str(logic/'Tajo.java'),str(p/'Ensayo.java')],check=True)
 rows=sp.check_output(['java','-cp',tmp,'Ensayo'],text=True).splitlines()
sheet=Image.new('RGB',(1300,1660),'#11142c')
font=ImageFont.truetype('DejaVuSans.ttf',23)
for n,t in enumerate([6,13,23,28]):
 vv=[list(map(float,row.split())) for row in rows if row.startswith(str(t)+' ')]
 for side in [0,1]:
  pic=Image.new('RGB',(630,434 if not side else 300),'#eae5dc')
  d=ImageDraw.Draw(pic,'RGBA')
  def pos(x,z):
   scale=20 if not side else 20/(1+(16-z)*.05)
   return (315+scale*x,40+scale*z*(1 if not side else .71))
  for j in range(-18,19,2):
   d.line([pos(j,0),pos(j,18)],fill='#d8d2ce')
   if j>=0:d.line([pos(-18,j),pos(18,j)],fill='#d8d2ce')
  for k in range(0,len(vv),4):
   q=vv[k:k+4]
   d.polygon([pos(v[1],v[2]) for v in q],fill=tuple(round(c*255) for c in q[0][3:7]) if not q[0][7] else '#c9e9ff')
  d.ellipse((309,34,321,46),fill='#28254c')
  x,y=15+(n%2)*645,70+(n//2)*790
  sheet.paste(pic,(x,y+48+side*437))
  ImageDraw.Draw(sheet).text((x,y+8),f'Tick {t}',fill='#ffdc98',font=font)
ImageDraw.Draw(sheet).text((15,22),'TAJO CRECIENTE    /    Proyección de vértices sobre plano claro    ·    planta y frente',font=font,fill='white')
sheet.save(out/'Avisos.png')
