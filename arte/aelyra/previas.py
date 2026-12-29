"""Vistas de estudio de las mallas exportadas. Python, NumPy, SciPy, Pillow, GCC y ffmpeg."""
import numpy as np,sys,json,ctypes as ct,subprocess as sp
from pathlib import Path
from scipy.spatial.transform import Rotation
from PIL import Image,ImageDraw,ImageFont,ImageFilter
here=Path(__file__).resolve().parent
path=here/'../../src/main/resources/assets/moonlight_cielo'
data=json.loads((path/'celestial/aelyra.json').read_text())
out=Path(sys.argv[1]).resolve();out.mkdir(parents=True,exist_ok=True)
sp.run(['gcc','-O3','-fPIC','-shared',str(here/'raster.c'),'-lm','-o',str(out/'raster.so')],check=True)
draw=ct.CDLL(str(out/'raster.so')).render
draw.restype=None
draw.argtypes=[ct.c_int]*3+[np.ctypeslib.ndpointer(np.float32,flags='C_CONTIGUOUS')]*6
def png(n):return np.array(Image.open(path/'textures/entity'/n).convert('RGB'),dtype='f')
tex,emi=png('aelyra.png'),png('aelyra_brillo.png')
bones=data['bones'];ids={b['name']:i for i,b in enumerate(bones)}
base=np.array([b['pivot']+b['rot'] for b in bones],float)
fac=np.array([f for b in bones for f in b['faces']])
ix=np.array([i for i,b in enumerate(bones) for f in b['faces']])
verts=fac[:,:12].reshape(-1,4,3)*16
uv=np.round(fac[:,15:19]*512)
halo=ix==ids['halo']
W,H=1200,900
small='--test' in sys.argv
def font(s,serif=False):
 return ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVu'+('Serif' if serif else 'Sans')+'.ttf',s)
def img(a):return Image.fromarray(a.clip(0,255).astype('uint8'))
y,x=np.mgrid[:H,:W]
rad=np.exp(-((x-W*.5)**2+(y-H*.45)**2)/178000.)
bg=img(np.array([8,9,26])+rad[:,:,None]*np.array([34,31,57]))
d=ImageDraw.Draw(bg);rng=np.random.default_rng(91)
for xx,yy,r in rng.random((390,3)):
 if .12<yy<.89:d.point((xx*W,yy*H),fill=(int(75+r*90),int(76+r*80),int(130+r*100)))
for i in [0,1,2]:
 w=186+i*24;d.ellipse((600-w,780-w*.12,600+w,780+w*.12),outline=['#474364','#797297','#383958'][i],width=1)
d.text((46,32),'A E L Y R A',font=font(33,True),fill='#ffdf9c')
d.line((47,91,1153,91),fill='#625979')
bg=np.array(bg,dtype='f')
names=['REPOSO','TAJO_CRECIENTE','CAMBIO_FASE','CAIDA','APARICION']
titles=['Reposo','Tajo creciente','Cambio de fase','Caída','Aparición']
def pose(clip,t):
 local=base.copy()
 for ch in clip['channels']:
  k=ch['k'];v=[np.interp(t,k[:,0],k[:,j]) for j in [1,2,3]]
  if ch['pos']:local[ids[ch['bone']],:3]+=np.array(v)*[1,-1,1]
  else:local[ids[ch['bone']],3:]+=v
 R=Rotation.from_euler('xyz',local[:,3:],degrees=True).as_matrix()
 T=local[:,:3].copy()
 for i,b in enumerate(bones):
  p=b['parent']
  if p>=0:T[i]=T[p]+R[p]@T[i];R[i]=R[p]@R[i]
 return R,T
def frame(n,t,clip):
 R,T=pose(clip,t)
 # La primera rotación restituye la posición de pie de MobRenderer.
 view=Rotation.from_euler('yx',[[-12,-9,9,18,-12][n],3],degrees=True).as_matrix()@np.diag([1,-1,-1])
 T[:,1]-=24
 V=(verts@R[ix].transpose(0,2,1)+T[ix,None,:])@view.T
 N=(R[ix]@fac[:,12:15,None])[:,:,0]@view.T
 u=t/clip['ticks'];pulse=max(0,1-abs(u-.59)*5) if n==2 else max(0,1-abs(t-26)/12) if n==4 else 0
 mult=np.where(halo,.74*(1-u*u*(3-2*u)) if n==3 else .74+.26*pulse,.56+.44*pulse)
 # Luz cálida superior, rebote violeta y contorno frío.
 light=.58+np.maximum(0,N@[-.38,.61,.71])[:,None]*[.46,.42,.4]+np.maximum(0,N@[.74,.42,.12])[:,None]*[.23,.27,.46]
 light+=np.maximum(0,N@[.35,.77,-.39])[:,None]*[.16,.16,.22]+pulse*.15
 V=V*[7.05,-7.05,1]+[600,780,0]
 if V[:,:,1].min()<94 or V[:,:,1].max()>822 or V[:,:,0].min()<0 or V[:,:,0].max()>=W:print('revisar encuadre',n,t,V[:,:,1].min(),V[:,:,1].max())
 rows=np.ascontiguousarray(np.c_[V.reshape(-1,12),uv,light,mult][N[:,2]>0],dtype='f')
 rgb=bg.copy();dep=np.full((H,W),-999,dtype='f');shine=np.zeros_like(rgb)
 draw(W,H,len(rows),rows,tex,emi,rgb,dep,shine)
 glow=img(shine).resize((W//4,H//4)).filter(ImageFilter.GaussianBlur(2.7)).resize((W,H))
 picture=img(rgb+np.asarray(glow)*.51)
 d=ImageDraw.Draw(picture)
 d.text((1154,39),titles[n].upper(),font=font(23),fill='#e5e2ff',anchor='ra')
 labels=['LEVITACIÓN','ANTICIPACIÓN' if t<av else 'EJECUCIÓN' if t<av+ej else 'RECUPERACIÓN','PULSO LUNAR','PÉRDIDA DE SUSTENTACIÓN','DESCENSO' if t<15 else 'DESPLIEGUE' if t<35 else 'LEVITACIÓN']
 d.text((46,826),labels[n],font=font(18),fill='#c7c6ec')
 d.text((1154,826),('%04.1f  /  %d ticks'%(t,clip['ticks'])),font=font(18),fill='#dfdcf9',anchor='ra')
 d.rectangle((48,865,1152,868),fill='#353650')
 d.rectangle((48,865,48+1104*u,868),fill='#edc884')
 if n==1:
  for j in [av,av+ej]:
   xx=48+1104*j/clip['ticks'];d.line((xx,860,xx,874),fill='#ffffff',width=2)
 return picture
import re
av,ej=map(int,re.search(r'TAJO_CRECIENTE\(\d+, (\d+), (\d+),',(here/'../../src/main/java/moonlight/cielo/logica/celestial/Accion.java').read_text()).groups())
for n,name in enumerate(names):
 if '--entrada' in sys.argv and n!=4:continue
 clip=data['animations'][name]
 for ch in clip['channels']:ch['k']=np.array(ch['keys'])
 if small:
  for t in [[0,25,75],[20,24,27,30,33,44],[12,23,30],[10,32,50],[0,12,22,26,33,45,60]][n]:
   frame(n,t,clip).save(out/('%d-%02d.png'%(n,t)))
  continue
 fps=30
 p=sp.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s',f'{W}x{H}','-r',str(fps),'-i','-','-c:v','libx264','-threads','4','-crf','16','-preset','fast','-pix_fmt','yuv420p','-movflags','+faststart',str(out/(name+'.mp4'))],stdin=sp.PIPE)
 for i in range(clip['ticks']*fps//20):p.stdin.write(frame(n,i*20/fps,clip).tobytes())
 p.stdin.close();assert p.wait()==0
 print(name,flush=True)
