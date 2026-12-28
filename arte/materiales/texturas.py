"""Atlas original del santuario. Ejecutar con Pillow desde la raíz del mod."""
from pathlib import Path
from PIL import Image,ImageDraw
from random import Random
import math,json
root=Path(__file__).resolve().parents[2]
out=root/'src/main/resources/assets/moonlight_cielo/textures/block'
out.mkdir(parents=True,exist_ok=True)
r=Random(8024)
M=['#857398','#a592b8','#bcafd0','#d3c8e1','#e6dbed','#f9f1fb','#fff8ee']
O=['#733b26','#ac6029','#d58c37','#f3af4f','#ffce6d','#ffe69d','#fff6d4']
B=['#10143b','#151b4a','#1b2459','#212b65','#2c3780','#40529d','#829ceb']
A=['#083b62','#0c77ab','#25b6d7','#6de4ed','#bcfaff','#f3ffff']
mats={}
def save(n):
 im.save(out/(n+'.png'));mats['block/'+n]={'tipo':'definitiva','tamano':[16,16]}
def start(p,i):
 global im,d
 im=Image.new('RGB',(16,16));d=ImageDraw.Draw(im)
 for y in range(16):
  for x in range(16):d.point((x,y),p[i+r.choice([0]*12+[1,-1])])
def bevel(p,w=0):
 a=15-w
 d.line([(w,a),(w,w),(a,w)],p[5]);d.line([(a,w+1),(a,a),(w,a)],p[1])
def gem(x,y,c):
 d.polygon([(x-2,y),(x,y-2),(x+2,y),(x,y+2)],fill=c)
 d.point((x,y),'white')
for v in range(3):
 suffix='' if not v else '_'+str(v)
 start(M,4)
 for j in range(16):
  x=(j+round(1.3*math.sin(j*math.pi/4))+4*v)%16
  for q,k in [(0,2),(1,3),(2,5),(9,3)]:d.point(((x+q)%16,j),M[k])
 save('marmol_celestial'+suffix)
 start(B,2)
 for _ in range(4):
  x=r.randrange(2,14);y=r.randrange(2,14)
  d.point((x,y),B[6])
  if v and _==0:
   d.line((x-1,y,x+1,y),B[5]);d.line((x,y-1,x,y+1),B[5]);d.point((x,y),A[3])
 save('piedra_firmamento'+suffix)
 start(['#494159','#625975','#716983','#837893','#a795ac'],2)
 for j in range(16):
  x=(j//3+v*3)%8
  d.point((x,j),'#3d344d');d.point((x+1,j),'#978da2')
  if j%5<3:d.line((x+1,j,x+1+j%3,j),r.choice(['#32515b','#497868','#769483']))
  if j%8==0:d.line((x,j,15,j),'#514860')
 save('roca_celestial_antigua'+suffix)
start(M,4);bevel(M)
for x in (1,14):
 for y in (1,14):d.point((x,y),O[4])
save('marmol_pulido')
start(M,4)
for y in range(0,16,4):
 d.line((0,y,15,y),M[1]);d.line((0,y+1,15,y+1),M[5])
 for x in range(y%8,16,8):d.line((x,y,x,y+3),M[1]);d.line((x+1,y+1,x+1,y+3),M[5])
save('ladrillos_celestiales')
start(M,4);bevel(M);bevel(M,1)
d.arc((2,2,13,13),0,180,O[1],3);d.arc((2,2,13,12),0,180,O[4],2)
d.polygon([(4,6),(7,5),(8,2),(9,5),(12,6),(9,7),(8,10),(7,7)],A[2]);gem(8,6,A[4])
save('marmol_cincelado')
for arriba in (0,1):
 for abajo in (0,1):
  start(M,4)
  for y in range(16):
   for x in range(16):
    color=M[[5,4,3,2,2,3,4,5][x%8]]
    if (not arriba and y<3) or (not abajo and y>=13):
     color=O[([5,3,1][y] if y<3 else [5,3,1][y-13])+int(x%8 in (0,1))]
    d.point((x,y),color)
  save('columna_celestial_'+str(arriba)+str(abajo))
start(O,3);bevel(O);bevel(O,1)
for a,c in [(1,O[5]),(0,O[1])]:
 d.line([(2,13+a),(13,13+a),(13,3+a),(3,3+a),(3,10+a),(10,10+a),(10,6+a),(6,6+a),(6,7+a)],c)
save('oro_divino')
start(M,4);bevel(M)
for i in range(2,8):d.rectangle((i,i,15-i,15-i),O[min(6,i+1)])
for x in [0,12]:
 for y in [0,12]:
  d.rectangle((x,y,x+3,y+3),O[2]);d.rectangle((x+1,y+1,x+2,y+2),O[5])
save('luminaria_celestial')
for on in range(2):
 start(B,2);bevel(O)
 for i in range(6):
  k=7-i;d.polygon([(8-k,8),(8,8-k),(8+k,8),(8,8+k)],([O[1],O[4],O[2],A[2],A[3],A[5]] if on else [O[0],O[2],O[0],B[0],B[2],B[4]])[i])
 save('cara_obelisco_'+str(on))
for mask in range(16):
 start(B,2)
 for bit,rect in enumerate([(7,0,8,7),(8,7,15,8),(7,8,8,15),(0,7,7,8)]):
  if mask&(1<<bit):d.rectangle(rect,O[3])
 for x in range(16):
  for y in range(16):
   a,b=abs(x-7.5),abs(y-7.5)
   if max(a,b)+2*min(a,b)<7:d.point((x,y),O[4 if a+b>=3 else 6])
 save('incrustacion_astral_'+str(mask))
col='FFF9EA FF9922 19CFFF FF4053 CDFF22 FF7CA6 FFE625 02C74D 283DAD 47E1AF B44BFF 8FABB9 663C88 00958D 547DFF EC15BA'.split()
# Trazados de las 8 promesas y las 8 respuestas. Cada par comparte el centro.
paths=[
'1,8 5,4 11,4 15,8 11,12 5,12 1,8',
'8,2 8,13 4,13 12,13/2,5 14,5/4,5 1,10 6,10 4,5/12,5 10,10 15,10 12,5',
'8,1 11,6 14,8 11,10 8,15 5,10 2,8 5,6 8,1',
'8,1 8,14/3,10 13,10/4,6 8,2 12,6',
'8,14 8,7 12,3 14,3 14,6 11,9 8,9 4,5 2,5 2,8 6,12 8,12',
'8,14 2,8 2,4 4,2 6,2 8,4 10,2 12,2 14,4 14,8 8,14',
'11,8 11,5 5,5 5,11 13,11 13,2 2,2 2,14 10,14',
'1,11 15,11/3,10 3,8 6,5 10,5 13,8 13,10/8,1 8,3/2,3 4,5/14,3 12,5',
'4,7 4,4 6,2 10,2 12,4 12,7/3,7 13,7 13,14 3,14 3,7',
'8,13 2,9 2,5 6,8 8,11 10,8 14,5 14,9 8,13/8,1 8,4',
'1,3 6,5 8,8 10,5 15,3 13,8 8,13 3,8 1,3',
'1,8 8,1 15,8/3,8 3,14 13,14 13,8',
'10,2 6,2 2,6 2,10 6,14 10,14 14,10 10,11 6,8 6,6 10,2',
'8,1 3,9 3,11 6,14 10,14 13,11 13,9 8,1',
'1,5 5,5 8,3 14,3/2,8 14,8/1,11 5,11 8,13 13,13',
'8,2 5,2 2,5 2,10 6,14 11,14 14,11 14,6 11,3/8,14 8,11 10,10 11,11']
for i,path in enumerate(paths):
 start(B,1)
 for section in path.split('/'):
  points=[tuple(map(int,p.split(','))) for p in section.split()]
  d.line(points,O[4],1)
 gem(8,8,'#'+col[i])
 save('glifo_lunar_'+str(i))
manifest={'base':'66123762396fce11ee09e80895d44303d2fcf579','texturas':mats,'sonidos':{},'textos':{}}
(root/'docs/aelyra/entregas/2-materiales.json').write_text(json.dumps(manifest,indent=2)+'\n')
