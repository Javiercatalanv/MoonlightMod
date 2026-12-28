"""Texturas de roca, plasma, halo y onda de meteoritos. Arte original, paleta Moonlight."""
from pathlib import Path
from PIL import Image,ImageDraw
import math,random
S=Path(__file__).resolve().parent.parent/'src/main/resources/assets/moonlight_cielo/textures/environment'
rng=random.Random(4971)
P=['#0B1026','#1B2450','#2F3E7E','#4F7FD9','#7FC4F5','#C9F0FF','#4B2A7B','#8A5BD1','#C9A2F2','#E76FB0','#FFF6D8','#FFFFFF']
C=[tuple(int(s[i:i+2],16) for i in (1,3,5)) for s in P]
def sat(v):return max(0,min(1,v))
def rgba(i,a):return (*C[i],round(255*sat(a)))
def save(im,n):im.save(S/(n+'.png'),optimize=True)
# Original angular lava-like veins. Large facets, mineral inclusions and smaller chips.
im=Image.new('RGB',(64,64),C[1]); d=ImageDraw.Draw(im)
for i in range(75):
 x,y=rng.randrange(-6,64),rng.randrange(-6,64); w,h=rng.randrange(3,15),rng.randrange(3,13)
 d.polygon([(x,y+2),(x+w//2,y),(x+w,y+3),(x+w-2,y+h),(x+2,y+h-1)],fill=C[rng.choice([0,1,1,2,2,6,7])])
for i in range(8):
 x,y=rng.randrange(2,59),rng.randrange(1,33)
 pts=[(x,y)]
 for k in range(5):
  x+=rng.choice([-5,-4,3,5,7]);y+=rng.randrange(4,10);pts.append((x,y))
 d.line(pts,fill=C[6],width=7);d.line(pts,fill=C[7],width=5);d.line(pts,fill=C[4 if i%3 else 8],width=3)
 d.line(pts[:4],fill=C[5],width=1)
 if i%2==0:d.line(pts[1:3],fill=C[11],width=2)
for i in range(85):
 x,y=rng.randrange(64),rng.randrange(64)
 d.point((x,y),fill=C[rng.choice([2,3,7,8,4])])
save(im,'meteorito_roca')
im=Image.new('RGBA',(128,32))
for y in range(32):
 for x in range(128):
  u=x/127; v=(y-15.5)/15.5
  wave=.13*math.sin(24*u)+.065*math.sin(51*u+2)
  val=sat(1-abs(v-wave))**1.15
  flick=.80+.20*math.sin(17*u+6*v)**2
  shade=11 if abs(v-wave)<.20 else 5 if abs(v-wave)<.39 else 4 if abs(v-wave)<.65 else 7
  im.putpixel((x,y),rgba(shade,val*flick*sat((1-u)*6)))
save(im,'meteorito_plasma')
for n in ('meteorito_halo','meteorito_onda','meteorito_impacto'):
 im=Image.new('RGBA',(64,64))
 for y in range(64):
  for x in range(64):
   xx=(x-31.5)/31.5; yy=(y-31.5)/31.5;r=math.hypot(xx,yy); a=math.atan2(yy,xx)
   if n.endswith('halo'):
    f=math.exp(-((r-.57-.055*math.sin(7*a))/.24)**2)*sat((.99-r)*7)
    f*=.75+.25*math.sin(a*9+r*13)**2
    im.putpixel((x,y),rgba(5 if f>.65 else 4 if f>.27 else 7,f*.95))
   elif n.endswith("impacto"):
    f=sat(1-r)**1.3
    rays=max(0,math.cos(a*9+.8*math.sin(a*5)))**5*sat(1-r)*.46
    im.putpixel((x,y),rgba(11 if r<.27 else 5 if r<.58 else 8,min(1,f+rays)))
   else:
    band=math.exp(-((r-.78-.026*math.sin(11*a))/.052)**2)
    gaps=.65+.35*math.sin(9*a+2*r)**2
    im.putpixel((x,y),rgba(5 if band>.6 else 8,band*gaps*sat((.96-r)*10)))
 save(im,n)
