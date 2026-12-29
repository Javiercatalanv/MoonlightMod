"""Cerrojo lunar. Tres modelos alternativos comparten dos atlas. Unidades de 1/16 de bloque."""
from PIL import Image
from pathlib import Path
import json,base64,uuid,random,math
here=Path(__file__).resolve().parent
textures=here.parents[2]/'src/main/resources/assets/moonlight_cielo/textures/entity'
rng=random.Random(13)
atlas=Image.new('RGBA',(128,128));light=Image.new('RGBA',(128,128))
colors=['252046','49427b','8260b4','ac6d2c','efb855','ffe499','fff0c3','d1cce6','f4f0ff','9189bd','12629c','20bdef','9ffbff','ffffff','533050','100f2e']
for i,col in enumerate(colors):
 for y in range(32):
  for x in range(32):
   k=(.87+.16*(31-y)/31+rng.uniform(-.04,.04))
   if i in (7,8,9) and int(x*.6+y+2*math.sin(x*.37))%14==1:k-=.09
   if i in (10,11,12):k+=.11 if x<y else -.09
   if y==0 or x==0:k+=.1
   if y==31 or x==31:k-=.13
   p=(i%4*32+x,i//4*32+y)
   rgb=tuple(min(255,round(k*int(col[j:j+2],16))) for j in (0,2,4))
   atlas.putpixel(p,rgb+(255,))
   if i in (11,12,13,6):light.putpixel(p,rgb+(255,))
atlas.save(textures/'cerrojo_lunar.png');light.save(textures/'cerrojo_lunar_brillo.png')
src='data:image/png;base64,'+base64.b64encode((textures/'cerrojo_lunar.png').read_bytes()).decode()
for hit in range(3):
 name='cerrojo_lunar_'+str(hit)
 def uid(s):return str(uuid.uuid5(uuid.NAMESPACE_URL,name+'/'+s))
 def group(n,y):return dict(name=n,origin=[0,y,0],rotation=[0,0,0],visibility=True,uuid=uid(n),children=[])
 root=group('raiz',0);groups=[group(n,y) for n,y in [('cuerpo',9),('grillete',16),('cristal',9),('sellos',2)]]
 root['children']=groups;parts=[]
 def box(n,x,y,z,w,h,d,mat,angle=0,g=0):
  center=[x,y,z];dim=[w,h,d]
  faces={}
  for face in ['north','south','east','west','up','down']:
   i=mat
   if face in ('east','west','down'):i={8:7,7:9,5:4,4:3,12:11,11:10,1:0}.get(mat,mat)
   u=i%4*32;v=i//4*32
   faces[face]=dict(uv=[u,v,u+32,v+32],texture=0)
  k=uid(str(len(parts)));groups[g]['children'].append(k)
  parts.append({'name':n,'type':'cube','from':[round(a-b/2,4) for a,b in zip(center,dim)],'to':[round(a+b/2,4) for a,b in zip(center,dim)],'uuid':k,'origin':center,'rotation':[0,0,angle],'faces':faces,'visibility':True,'export':True,'autouv':0,'box_uv':False})
 # Arco escalonado. La sección derecha cede al primer golpe, la izquierda al segundo.
 for s in (-1,1):
  broken=hit>=(1 if s==1 else 2)
  box('Montante',4*s,18.8 if not broken else 17.15,0,2,7.2 if not broken else 3.9,2.8,4,g=1)
  for f in (-1,1):
   box('Veta de mármol',4*s,19 if not broken else 17.4,1.47*f,1.15,6.35 if not broken else 2.55,.16,8,g=1)
  box('Casquillo',4*s,16.45,0,2.8,1.5,3.65,5,g=1)
  if not broken:box('Codo',3.13*s,22.93,0,2.42,2.36,2.76,5,g=1)
  if broken:box('Rotura',4*s,19.34,0,1.18,.66,2.1,7,0,1)
 if hit<2:
  box('Puente',-.75*hit,24.56,0,5.2-hit*1.5,2.08,2.6,4,g=1)
  box('Remate',-.75*hit,24.6,0,3.9-hit*1.5,1.2,2.9,8,g=1)
 else:
  box('Esquirla alta',-3.9,24.9,0,1.4,1.4,1.4,5,g=1)
  box('Esquirla baja',-4.45,22.1,0,1.7,1.7,1.7,7,30,1)
 box('Núcleo de obsidiana',0,9.2,0,11.6,12.6,4,0)
 for y in (3.15,15.55):box('Marco',0,y,0,12.8,1.42,4.6,4)
 for s in (-1,1):
  box('Guarda',s*5.55,9.35,0,1.7,11.1,4.3,7)
  for y in (4.75,13.97):box('Abrazadera',s*5.54,y,0,1.72,1.9,4.7,5)
  if hit<(1 if s>0 else 2):box('Aleta',s*5.75,9.3,0,1.3,5.8,4.9,8)
 for f in (-1,1):
  def face(n,x,y,depth,w,h,d,col,ang=0,g=2):box(n,x,y,f*depth,w,h,d,col,ang,g)
  for s in (-1,1):
   for y in (5.25,13.42):
    face('Estrella',s*3.81,y,2.18,.96,.96,.23,4,45)
    face('Luz',s*3.81,y,2.32,.39,.39,.11,6,45)
   for y in (3.15,15.55):
    face('Incrustación',s*3.97,y,2.39,3.84,.5,.19,3)
    face('Filete',s*3.97,y,2.52,3.25,.19,.10,5)
  face('Florón',0,15.58,2.61,1.53,1.53,.30,3,45)
  face('Sello',0,15.58,2.82,1.04,1.04,.23,6,45)
  face('Bisel del sello',0,9.45,2.21,8.0,8.0,.40,5,45)
  face('Cámara',0,9.45,2.51,6.85,6.85,.24,1,45)
  face('Zafiro',0,9.45,2.77,5.84,5.84,.35,10,45)
  face('Talla',0,9.45,3.04,4.95,4.95,.24,11,45)
  face('Destello',-1.12,10.7,3.24,1.66,1.42,.19,12,45)
  face('Ojo de llave',0,10,3.44,2.4,2.4,.32,15,45)
  face('Canal',0,8.23,3.43,1.16,2.85,.29,15)
  for s in (-1,1):
   face('Remache',s*5.53,13.92,2.47,.74,.74,.23,0,45)
   face('Ribete',s*5.55,9.32,2.49,.54,5,.13,4)
  for j in range(hit):
   for k,(x,y,w,h) in enumerate([(3.5,9.5,2.5,.86),(2.48,10.03,.84,1.9),(1.94,10.91,1.9,.76),(1.36,11.79,.75,1.67)]):
    face('Fractura',x*(-1 if j else 1),y if not j else 18.9-y,3.66+k*.02,w,h,.1,15)
 # Tres dientes físicos. El último desaparece con la entidad tras el tercer golpe.
 for j,x in enumerate([0,-3.7,3.7]):
  if j==2 and hit>=1 or j==1 and hit>=2:continue
  box('Diente',x,1.33,0,2.58,2.66,3.32,5,g=3)
  for f in (-1,1):box('Contador',x,1.36,1.79*f,1.4,1.4,.28,12,45,3)
 model=dict(meta={'format_version':'4.10','model_format':'free','box_uv':False},name=name,resolution=dict(width=128,height=128),outliner=[root],elements=parts,animations=[],textures=[dict(name='cerrojo_lunar.png',id='0',uuid=uid('atlas'),mode='bitmap',internal=True,width=128,height=128,uv_width=128,uv_height=128,source=src)])
 (here/(name+'.bbmodel')).write_text(json.dumps(model,ensure_ascii=False,separators=(',',':')),encoding='utf8')
