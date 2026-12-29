"""Ejecutar junto a ataques.py sobre Aelyra.11 + Arte 06. Ángulos locales de autor en grados."""
from ataques import Modelo, np, PchipInterpolator
from math import sin,cos,pi
m=Modelo('Aelyra-III.bbmodel')
# tick, altura adicional, cabeceo/rumbo/balanceo de torso, mirada, energía, órbita,
# brazo der e izq (azimut, apertura, flexión adicional de codo, giro de muñeca)
def quiet(t,r=0):return [t,0,0,0,0,0,0,r,0,30,0,0,0,30,0,0]
poses={
'JUICIO':[quiet(0),
[12,1,-5,-5,2,-8,.18,12,20,19,22,6,10,23,13,8],
[30,9,4,4,-2,10,.62,44,16,91,12,-24,27,76,16,-18],
[49,16,8,1,-1,16,.95,74,12,145,4,-37,17,139,6,-33],
[56,17,9,0,0,15,1,76,11,151,0,-42,14,147,2,-38],
[60,13,-5,3,-2,-6,1,76,48,93,13,17,34,104,10,10],
[65,10,-8,5,-3,-9,.88,76,52,54,14,30,45,64,9,26],
[78,11,-3,4,-1,-6,.76,69,45,61,9,24,36,68,10,18],
[99,10,0,2,0,-5,.69,41,36,66,7,15,30,70,8,16],
[115,3,2,-3,1,1,.22,9,12,44,4,-7,16,51,6,-5],quiet(130)],
'PRISION':[quiet(0),
[10,2,-2,-14,3,-3,.23,9,54,67,10,9,9,48,22,-22],
[20,4,-4,-10,3,-4,.51,31,76,86,6,16,41,114,17,-32],
[30,5,1,3,-2,-6,.82,66,80,63,21,-13,83,120,14,18],
[36,4,-3,5,-2,-5,1,81,85,76,21,-40,88,102,16,46],
[42,4,-2,4,-1,-5,.95,84,85,73,19,-36,87,105,17,41],
[63,5,0,-2,1,-6,.97,96,87,74,18,-34,85,104,18,39],
[68,4,-4,-3,2,-7,1,98,87,77,20,-43,87,101,18,48],
[79,2,1,4,0,0,.4,32,49,54,11,-13,51,76,13,14],quiet(92)],
'ORBITAS':[quiet(0),
[16,3,-2,14,-4,-1,.32,-15,23,76,7,24,51,38,27,-24],
[33,7,5,21,-6,3,.69,-56,62,119,12,-23,12,74,5,20],
[48,9,2,-6,4,1,.85,-108,86,87,11,-36,17,122,9,30],
[65,7,-3,-24,6,-1,.78,-173,32,48,17,20,63,109,8,-18],
[84,10,4,4,-3,3,.89,-239,9,104,7,36,82,69,16,-37],
[103,8,0,23,-6,2,.86,-297,57,134,4,-13,20,49,17,13],
[118,11,5,2,2,5,1,-344,81,98,19,-37,74,80,18,35],
[123,11,5,0,1,3,1,-354,85,94,19,-42,79,82,17,41],
[128,8,-5,-5,-2,-4,1,-360,7,101,1,28,12,95,2,27],
[137,6,-3,-4,-1,-4,.68,-360,4,90,4,16,6,81,4,14],
[149,2,1,2,1,1,.23,-360,12,51,5,-7,9,45,5,-6],quiet(160,-360)]}
for name,rows in poses.items():
 J,P,O=[name==x for x in poses]
 end=rows[-1][0]
 curve=PchipInterpolator([r[0] for r in rows],[r[1:] for r in rows])
 channels={}
 for t in sorted(set(range(0,end+1,2))|{r[0] for r in rows}):
  h,x,y,z,g,e,a,*arms=curve(t)
  # Reducir el retardo gradualmente para regresar a la pose neutra sin un salto.
  def suavizar(q):
   q=max(0,min(1,q))
   return q*q*(3-2*q)
  def tarde(k):return curve(max(0,t-k*suavizar((end-t)/16)))
  def lag(k):return tarde(k)[5]
  u=min(1,t/10,(end-t)/10)
  suspension=u*(2-u)
  despeje=suavizar(min(t,end-t)/16)
  def key(n,v,pos=False):
   channels.setdefault((n,'position' if pos else 'rotation'),[]).append((t,np.array(v)*([-1,1,1] if pos else [-1,-1,1])))
  key('raiz',[0,3.6+h,0],True)
  key('torso',[x,y,z]);key('cabeza',[g,-.72*y,-.6*z])
  key('orbita_corona',[0,a,0]);key('orbita_corona',[0,5*suspension,-5*suspension],True)
  key('zafiro_suspendido',[0,e*(1.7+.4*cos(t*.17)),0],True)
  key('halo',[0,0,6*e],True)
  key('faldones',[0,tarde(4)[2]*.6,z*.42])
  for i in range(12):key('caida_'+str(i),[lag(3)*(5+2*sin(i*.52+t*.16)),0,0])
  for i in range(7):
   for k in range(3):key(f'melena_{i}_{k}',[-lag(k+2)*(4+2*sin(i+t*.15)),-y*.12,(i-3)*e*.65])
  for s,l,u in [(1,'der',0),(-1,'izq',4)]:
   yaw,spread,el,w=arms[u:u+4]
   if P:
    k=min(1,yaw/80); key('brazo_'+l,[.78*yaw-s*k*(14+12*suavizar(1-abs(t-29)/8)),s*k*18,s*((spread-30)*(1-k)+(.34*(spread-90)+7-30)*k)])
   else:key('brazo_'+l,[.82*yaw,s*yaw*.13,s*(spread-30)])
   key('codo_'+l,[el,0,0]);key('muneca_'+l,[-.32*el,s*w,s*(e*11)])
   key('mano_'+l,[-e*19,s*e*14,-s*w*.29])
   key('pierna_'+l,[e*(s*5-1),0,s*e*2]);key('rodilla_'+l,[-e*(6+s*2),0,0])
   for i in range(2):key(f'cinta_{l}{i}',[-lag(4)*6,0,s*lag(3)*(5+3*sin(.15*t+i+s))])
   for i in range(6):
    phase=i*1.15+s*.65+t*.13
    key(f'fragmento_{l}{i}',[0,e*.74*sin(phase)+[0,0,4,10,0,0][i]*suspension,0],True)
    key(f'fragmento_{l}{i}',[e*6*cos(phase),0,s*e*9*sin(phase)])
   for i in range(3):
    f=lag(2*i+(s<0));v=sin(.104*t-.86*i+s*1.34)
    lift=([6,5,2] if J else [3,1,1] if P else [6,6,2])[i]
    fold=([-4,-3,-5] if J else [16,29,18] if P else [1,3,0])[i]
    wave=(4 if i!=2 else 2.5) if O else 1.5
    # Separación en profundidad. La raíz permanece unida a la espalda.
    key(f'ala_{i+1}_{l}',[s*1.5*despeje,0,1.75*despeje],True)
    key(f'ala_{i+1}_{l}',[-.4*x,s*f*(fold+wave*v),s*f*(lift+wave*v)-z*.45])
    key(('carpo_' if not i else f'carpo_{i+1}_')+l,[0,s*lag(4)*(fold*.5+3*v),s*lag(4)*(2+wave*v*.62)])
    for q in range(3 if not i else 2):
     key(('fila_' if not i else f'fila_{i+1}_')+l+'_'+str(q),[0,0,s*lag(4+q)*(q-1+1.6*v)])
 m.pone(name,end,channels)
m.guarda()
