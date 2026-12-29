"""Modelos de autor · 16 unidades por bloque. Ejecutar con Python 3 y Pillow."""
from pathlib import Path
from PIL import Image, ImageDraw
from math import sin, cos, pi, hypot
import random,base64,uuid,json
F=Path(__file__).resolve().parent
R=F.parents[2]/'src/main/resources/assets/moonlight_cielo'
T=R/'textures/entity'
T.mkdir(parents=True,exist_ok=True)
files=['fragmento_plenilunio','astro_crepusculo','estrella_cautiva']
# 8 variantes de cada material. Bordes pintados, cráteres, estratos e inclusiones.
pal=[
['d5c9e4','f1eaff','fff8f0','aea1cd','8e82af','fffdf6'],
['b2a2c9','d5c7e4','eee3fd','9683b3','74668f','f7eaff'],
['383053','594775','746188','241e39','141229','91799c'],
['281e48','443264','59407e','1d1639','130f27','755194'],
['40365e','594980','7963a6','302747','191831','9576bf'],
['42316a','635199','8674c0','2d2754','191834','ae8be7'],
['965b21','e6a13e','ffcd63','b47428','673719','ffe6a0'],
['ffd355','ffe691','fff6c1','ffb640','e6871b','ffffee'],
['912bdb','c466ff','f2baff','803fce','4f2897','ffe0ff'],
['8154d7','a16aef','d096fd','653aae','452c8a','f2b4ff'],
['49269c','7944d1','965bfd','5333af','311d79','b991ff'],
['302b59','494479','6568a5','222349','11132d','9096ce'],
['495183','747caf','989ad4','37365e','24234a','b6c9ff'],
['2976c3','54b5f5','86e3ff','437acc','214983','cefaff'],
['78dfff','bcf7ff','e6ffff','8edaff','449ae6','ffffff'],
['fff5d6','fffdf1','ffffff','fffff8','fff2d6','ffffff']]
def rgb(s):return tuple(bytes.fromhex(s))
def tile(m,k):
 rng=random.Random(80*m+k)
 p=list(map(rgb,pal[m]))
 im=Image.new('RGB',(32,32),p[1]);d=ImageDraw.Draw(im)
 for j in range(84):
  x,y=rng.randrange(32),rng.randrange(32)
  shade=rng.choice([0,0,0,2,2,3,1,1])
  mix=.36 if shade==3 else .64
  col=tuple(round(a*mix+b*(1-mix)) for a,b in zip(p[shade],p[1]))
  d.rectangle((x,y,x+rng.randrange(1,6),y+rng.randrange(1,5)),fill=col)
 if m in [0,1,2,3,4,5,11,12]:
  for j in range(3):
   x=rng.randint(-5,28)
   for y in range(32):
    if rng.random()<.33:x+=rng.choice([1,2,-1])
    d.point((x,y),p[0 if j else 2])
  if m<=1 and k%2==0:
   for u,v,r in [(rng.randint(11,17),rng.randint(12,18),8),(25,24,3)]:
    for y in range(-r-2,r+3):
     for x in range(-r-2,r+3):
      a=hypot(x//2*2,y//2*2)
      if a<r+1:d.point((u+x,v+y),p[(3 if y<0 else 5) if a>=r-1.4 else (4 if y<-r*.45 else 3 if y<2 else 0)])
  if m in [11,12] and k%2:
   for j in range(4):
    x,y=rng.randint(5,24),rng.randint(5,25)
    d.polygon([(x,y),(x+3,y),(x+5,y-3),(x+2,y-3)],fill=rgb('82b4eb'))
 if m in [9,10,13,14]:
  d.polygon([(0,0),(9,0),(9,21),(4,30),(0,31)],p[2])
  d.polygon([(24,6),(31,2),(31,31),(16,31)],p[3])
  d.line((5,1,5,14),p[5],2)
  d.line((16,4,16,26),p[2])
 if m in [0,1,2,3,4,5,11,12] and k in [1,3]:
  x=16
  for y in range(32):
   if not y%4:x+=rng.choice([-3,-2,1,2,3])
   d.line((x-2,y,x+2,y),p[4] if m>1 else rgb('ad6b36'));d.line((x,y,x+1,y),rgb(pal[[7,8,13][kind]][1]))
   if y==13:
    for j in range(10):d.point((x+j,y-j//2),rgb(pal[[7,8,13][kind]][1]))
 d.line((0,0,31,0),p[5] if m>=6 and m<=10 else p[2]);d.line((0,0,0,31),p[2])
 d.line((1,31,31,31),p[3]);d.line((31,1,31,30),p[0])
 if m==6:
  d.line((1,2,30,2),p[5]);d.line((1,28,30,28),p[3])
 return im
def interiores():
 lookup={q['uuid']:q for q in parts}
 def walk(b):
  boxes=[lookup[k] for k in b['children'] if isinstance(k,str)]
  for sub in b['children']:
   if isinstance(sub,dict):walk(sub)
  def rot(c,q,sgn):
   a=sgn*c['rotation'][2]*pi/180;u,v,z=c['origin'];x,y=q[0]-u,q[1]-v
   return (u+x*cos(a)-y*sin(a),v+x*sin(a)+y*cos(a),q[2])
  def dentro(c,q):
   return all(lo+.0001<x<hi-.0001 for lo,x,hi in zip(c['from'],rot(c,q,-1),c['to']))
  for c in boxes:
   for axis,pair in enumerate([('west','east'),('down','up'),('north','south')]):
    for sign,side in enumerate(pair):
     points=[rot(c,[c['to' if (sign if a==axis else j>>a&1) else 'from'][a] for a in range(3)],1) for j in range(8) if not j>>axis&1]
     if any(o!=c and all(dentro(o,q) for q in points) for o in boxes):c['faces'][side]['texture']=None
 walk(root)
def uid(key):return str(uuid.uuid5(uuid.NAMESPACE_URL,'moonlight/arte08/'+name+'/'+key))
def vec(a):return [round(x,5) for x in a]
def group(label,parent=None,rot=(0,0,0),origin=(0,24,0)):
 b=dict(name=label,uuid=uid(label),origin=vec(origin),rotation=vec(rot),children=[],visibility=True,export=True)
 if parent:parent['children'].append(b)
 return b
def key(b,ch,fn,n=16):
 a=clip['animators'].setdefault(b['uuid'],dict(name=b['name'],type='bone',keyframes=[]))
 for j in range(n+1):
  tick=round(j*period/n);v=vec(fn(tick/period))
  a['keyframes'].append(dict(uuid=uid(b['name']+ch+str(j)),time=tick/20,channel=ch,interpolation='linear',data_points=[dict(zip('xyz',v))]))
def floaty(b,i,amp=1,cycles=2):
 key(b,'position',lambda f:(0,amp*sin(2*pi*cycles*f+i*1.47),0),24)
def box(b,label,x,y,z,w,h,d,m,angle=0,omit=()):
 # Pequeña variación de espesor para que las juntas de placas no dupliquen planos.
 c=[x,24+y,z];k=len(parts);faces={}
 dims=[w,h,d]
 if label in ['Mármol','Basalto','Veta','Vena','Laja','Estrato','Oro nativo','Dintel','Escarpe','Aguja','Corteza','Saliente','Cuña','Isla','Esquisto','Columna']:
  dims=[a-(k%97)*.001 for a in dims]
 for j,face in enumerate(['north','south','west','east','up','down']):
  mat=m if type(m)==int else m[0 if j<4 else j-3]
  variant=rng.randrange(8)
  if mat in [0,1] and j==4:variant=rng.randrange(4)
  if mat in [2,3,4,5,11,12] and j==5:variant=3
  variant%=4;u,v=(variant+4*(mat%2))*32,(mat//2)*32
  faces[face]=dict(uv=[u,v,u+32,v+32],texture=None if face in omit else 0)
  used.add((variant,mat))
 q=uid('cube'+str(k));b['children'].append(q)
 parts.append(dict(name=label,uuid=q,type='cube',origin=vec(c),rotation=[0,0,angle],visibility=True,export=True,autouv=0,box_uv=False,faces=faces,**{'from':vec([a-l/2 for a,l in zip(c,dims)]),'to':vec([a+l/2 for a,l in zip(c,dims)])}))
def star(b,r):
 box(b,'Azul profundo',0,0,0,12.6,12.6,12.6,13,45)
 box(b,'Hielo',0,0,0,10,10,15,14,45)
 box(b,'Lumbre',0,0,0,6.8,6.8,16.3,15,45)
 box(b,'Lumbre lateral',0,0,0,16.28,6.5,6.5,15)
 for axis in range(3):
  for length,width,m in [(1.16,7.8,13),(1.53,4.7,14),(2,2.1,14)]:
   dims=[width]*3;dims[axis]=r*length
   box(b,'Rayo',0,0,0,*dims,m)
def sigil(b,depth,color):
 box(b,'Fondo de falla',0,0,-depth+2,12,12,4,2,45)
 box(b,'Luz en la grieta',0,0,-depth-.18,5,5,.58,color,45)
 for x,y in [(1.3,12),(11,1.3)]:box(b,'Destello',0,0,-depth-.65,x,y,.47 if y>2 else .51,15)
 box(b,'Rayo fino',0,0,-depth-1,.6,14,.26,color)
def plenilunio():
 for i in range(8):
  b=group('placa_'+str(i),spin,(0,i*45,0));floaty(b,i,.77)
  offset=[0,3,-1,1,0,-3,1,2][i];w=[17,19,16,20,14,18,17,19][i]
  box(b,'Vena',0,offset,-18,w+1,2.57,22 if i%2==0 else 28,7,(-1)**i*8)
  if i%2:
   box(b,'Oro nativo',8.8,offset,-22,1.6,17,11,7)
  else:sigil(b,31.2,7)
  for j in (1,-1):
   h=rng.uniform(8,12.2);y=offset+j*(1.47+h/2)
   lateral=rng.uniform(-1.7,1.7)
   front=34+rng.uniform(-.6,1) if i%2 else 28
   mat=[1,0,2] if j<0 else [0,0,1]
   box(b,'Mármol',lateral,y,-(front+6)/2,w,h,front-6,mat,(-1)**i*8)
   if i%2:
    box(b,'Labio',-2.1,y-j*1.4,-33.91,12,h*.69,4,mat,(-1)**i*8)
   else:
    box(b,'Cuña',7,y,-30.1,5.9,h*.88,7,mat,8)
    box(b,'Saliente',-7,y+2*j,-30.5,5.7,h*.76,7.8,mat,8)
   cap=min(20,abs(y)+h/2+4)
   box(b,'Corteza',lateral*.5,j*(cap-3),-17+(i%3)*2,w-2,6.15,17,[1,0,1])
   if i%2 and (i+j)%3:box(b,'Estrato',lateral,j*(cap-4.7),-26.4,12,4.8,8,[1,0,1],-8)
 box(spin,'Magma',0,0,0,20,24,20,7)
 for j in (1,-1):
  box(spin,'Casquete',0,18.3*j,0,19,10.4,18,[1,0,1])
  box(spin,'Dintel',8.9,17*j,5,3,4.2,14,7)
def twilight():
 # Un bloque central fisurado, las agujas crecen en diagonal hacia los polos.
 box(spin,'Corazón',0,0,0,32,25,32,3)
 for i in range(8):
  b=group('basalto_'+str(i),spin,(0,i*45,0));floaty(b,i,.62)
  q=(i%2);w=17 if q else 15
  mid=[0,2,-1,-2,0,-1,0,2][i]
  box(b,'Veta',0,mid,-22,w+1,2.6,17,8)
  for j in [1,-1]:
   h=(9 if q else 7)+rng.uniform(-1,1.5)
   box(b,'Basalto',j*1.46,mid+j*(1+h/2),-21,w,h,17,[3,4,2],-7)
   if q:box(b,'Columna',-3,mid+j*6,-30,9,8,9,[4,5,3],-16)
  if not q:sigil(b,30.4,8)
  else:box(b,'Fractura',5,1,-30,2.1,18,4,8,15)
 for i in range(4):
  b=group('amatistas_'+str(i),spin,(0,90*i,0));floaty(b,i,.5)
  for j,(x,z,h,w,angle) in enumerate([(-20,-7,26,9,39),(-25,1,19,6,43),(-12,-17,18,6.5,35),(-7,-3,17,6,24)]):
   s=1 if i%2==0 else -1
   x*=s;z=z if i%2==0 else -z
   y=(23.05-h*cos(angle*pi/180)/2-w*.32-(j%2)*3)*s
   box(b,'Aguja',x,y,z,w,h,w,[9 if j%2==0 else 10,8,8],angle)
   box(b,'Punta',x-sin(angle*pi/180)*h*.48*s,y+cos(angle*pi/180)*h*.48*s,z,w*.74,2.2,w*.74,[9,8,8],angle)
 for i in range(8):
  b=group('esquirla_'+str(i),spin,(0,18+45*i,0));floaty(b,i,1.65)
  box(b,'Esquirla',0,(-1)**i*(10.5+i%3),-34.5,4,4.7,4,[10,9,3],27)
def captive():
 core=group('lucero',root)
 key(core,'rotation',lambda f:(0,-360*f,0),8)
 floaty(core,0,.62)
 star(core,17.7)
 for i in range(8):
  b=group('mineral_'+str(i),spin,(0,22.5+i*45,0))
  floaty(b,i,.98)
  s=1 if i in [1,2,5,6] else -1
  box(b,'Basalto',0,s*13,-24,13,9.8,13,[11,12,5])
  box(b,'Laja',-2,s*19.74,-23,10,5.85,10,[12,12,11])
  box(b,'Esquisto',4,s*11,-29,8.5,7.5,8.8,[11,12,5])
  box(b,'Incrustación',-4,s*12,-30.6,3.5,3.5,1,13,45)
  box(b,'Isla',-8,s*14,-20,6.2,6.5,7.5,[11,12,5],18)
  if i in [1,2,5,6]:box(b,'Satélite',-5,-5,-31.5,6.4,6.3,5.5,[11,12,5],24)
 for j in (0,1):
  ring=group('arco_'+str(j),spin,(29 if j==0 else -29,0,0))
  for i in range(12):
   b=group(f'tramo_{j}_{i}',ring,(0,i*30+15,0))
   box(b,'Filigrana',0,0,-34.5,18.6,1.4,1.45,6)
   if i%3==0:
    box(b,'Engaste',0,0,-34.6,5.3,5.3,2.3,6,45)
    box(b,'Sol',0,0,-35.9,2.8,2.8,.48,7,45)
for kind,name in enumerate(files):
 rng=random.Random(708+kind);parts=[];used=set();period=[160,120,144][kind]
 clip=dict(uuid=uid('GIRO'),name='GIRO',loop='loop',length=period/20,override=False,snapping=20,animators={})
 root=group('raiz',origin=(0,0,0))
 spin=group('giro',root)
 key(spin,'rotation',lambda f:(0,(1 if kind==1 else -1)*360*f,0),8)
 [plenilunio,twilight,captive][kind]()
 # Escala horizontal uniforme en el espacio de cada sector.
 for c in parts:
  for prop in ['from','to','origin']:
   for ax in [0,2]:c[prop][ax]=round(c[prop][ax]*[1.039,1.039,1.046][kind],5)
 interiores()
 atlas=Image.new('RGBA',(256,256));lit=Image.new('RGBA',atlas.size)
 for k,m in sorted(used):
  im=tile(m,k);pos=((k+4*(m%2))*32,(m//2)*32)
  atlas.paste(im,pos)
  if m in [7,8,13,14,15]:lit.paste(im,pos)
 color=T/(name+'.png');atlas.save(color);lit.save(T/(name+'_brillo.png'))
 src='data:image/png;base64,'+base64.b64encode(color.read_bytes()).decode()
 model=dict(meta={'format_version':'4.10','model_format':'free','box_uv':False},name=name,resolution=dict(width=256,height=256),outliner=[root],elements=parts,animations=[clip],textures=[dict(name=color.name,id='0',uuid=uid('atlas'),mode='bitmap',internal=True,width=256,height=256,uv_width=256,uv_height=256,source=src)])
 (F/(name+'.bbmodel')).write_text(json.dumps(model,ensure_ascii=False,separators=(',',':')),encoding='utf8')
