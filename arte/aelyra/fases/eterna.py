"""Ejecutar junto a ataques.py sobre Aelyra.13. Ángulos locales de autor en grados."""
from ataques import Modelo, np, PchipInterpolator
from math import sin,cos,pi
m=Modelo('Aelyra-III.bbmodel')
# tick, altura adicional, cabeceo/rumbo/balanceo de torso, mirada, energía, órbita,
# brazo der e izq (azimut, apertura, flexión adicional de codo, giro de muñeca)
def quiet(t,r=0):return [t,0,0,0,0,0,0,r,0,30,0,0,0,30,0,0]
# Poses redistribuidas a mano para la propuesta aprobada. La raíz conserva la suspensión inicial.
poses={
'JUICIO':[quiet(0),
[14,1,-4,-5,2,-6,.15,9,22,38,20,6,13,35,14,6],
[32,3,1,6,-3,4,.34,28,16,70,17,-14,28,58,20,-9],
[51,5,4,3,-2,10,.58,48,16,95,12,-24,27,83,16,-18],
[71,7,6,-4,2,13,.79,65,15,124,9,-31,21,131,8,-27],
[90,9,9,0,0,15,1,76,11,151,0,-42,14,147,2,-38],
[104,9,8,1,-1,14,1,76,12,149,1,-40,13,148,3,-38],
[110,4,-5,3,-2,-6,1,76,48,93,13,17,34,104,10,10],
[114,3,-7,4,-2,-8,.95,76,51,69,14,30,45,78,9,26],
[125,3,-5,3,-1,-6,.93,74,48,73,12,26,42,79,11,20],
[139,3,-4,2,-1,-5,.93,72,46,73,10,25,39,80,12,19],
[140,2.8,-4,2,-1,-6,.91,71,46,72,10,24,39,79,12,19],
[151,0,-12,-4,4,-15,.36,41,21,22,8,9,26,30,9,12],
[162,0,-11,-5,3,-14,.18,19,12,19,5,5,14,23,7,4],
[178,0,-4,2,-1,-5,.09,4,6,27,3,-4,9,24,5,-2],quiet(190)],
'PRISION':[quiet(0),
[9,1,-2,-14,3,-3,.23,9,54,67,10,9,9,48,22,-22],
[16,2,-4,-10,3,-4,.51,31,76,86,6,16,41,114,17,-32],
[22,3,1,3,-2,-6,.82,66,80,63,21,-13,83,120,14,18],
[26,3,1,3,-2,-6,.86,73,80,64,20,-15,84,118,14,21],
[30,2,-3,5,-2,-5,1,81,85,76,21,-40,88,102,16,46],
[40,2,-2,4,-1,-5,.94,85,85,73,19,-36,87,105,17,41],
[63,2,0,-2,1,-6,.96,97,87,74,18,-34,85,104,18,39],
[86,2,-2,-4,1,-5,.91,109,86,73,19,-36,86,104,17,41],
[104,2,-1,1,0,-6,.95,121,85,74,18,-34,86,103,18,40],
[116,2,-2,2,-1,-6,.96,128,86,75,19,-36,87,103,17,42],
[133,2,-3,2,-1,-7,1,131,87,76,20,-40,87,102,18,45],
[136,1,-1,1,0,-3,.85,128,81,64,9,17,81,118,7,-15],
[145,1,1,4,0,0,.4,62,49,54,11,-13,51,76,13,14],
[153,0,1,2,0,0,.14,15,19,40,5,-4,22,46,6,5],quiet(160)],
'ORBITAS':[quiet(0),
[16,2,-2,14,-4,-1,.32,-15,23,76,7,24,51,38,27,-24],
[40,5,5,21,-6,3,.72,-56,62,119,12,-23,12,74,5,20],
[54,6,3,6,0,2,.94,-83,76,101,16,-32,69,82,19,28],
[60,5,-4,-4,-2,-3,1,-96,8,101,1,28,12,95,2,27],
[75,4,-3,-24,6,-1,.78,-118,32,48,17,20,63,109,8,-18],
[90,5,4,4,-3,3,.89,-141,9,104,7,36,82,69,16,-37],
[107,4,0,23,-6,2,.86,-165,57,134,4,-13,20,49,17,13],
[120,5,2,7,-1,3,.91,-186,10,101,5,22,14,93,7,20],
[140,4,4,0,1,-3,1,-218,85,94,19,-42,79,82,17,41],
[150,4,2,-10,3,-4,.87,-232,68,66,16,-26,81,108,14,27],
[160,5,1,-20,4,1,.86,-248,40,50,17,20,73,124,8,-18],
[176,4,3,15,-4,2,.94,-269,76,114,10,-29,35,60,19,21],
[190,5,5,2,2,5,1,-290,84,98,19,-37,78,80,18,35],
[210,4,-4,-5,-2,-4,1,-326,7,101,1,28,12,95,2,27],
[221,3,-2,-13,2,-2,.89,-347,18,84,8,16,29,113,6,-13],
[230,3,-3,-4,-1,-4,.82,-360,4,90,4,16,6,81,4,14],
[244,2,1,5,1,1,.46,-360,21,63,9,-9,10,52,6,-7],
[257,1,1,2,1,1,.19,-360,12,42,5,-7,9,38,5,-6],quiet(270,-360)]}
for name,rows in poses.items():
 # Conservar las piernas expresivas sin trasladar la entidad.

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
  key('raiz',[0,3.6,0],True)
  resp=e*sin(.152*t)
  key('torso',[x+.75*resp,y,z])
  key('cabeza',[g-.5*resp,(-.42 if O else -.72)*y,-.6*z])
  key('orbita_corona',[0,a,0]);key('orbita_corona',[0,5*suspension,-5*suspension],True)
  key('zafiro_suspendido',[0,e*(1.7+.4*cos(t*.17)),0],True)
  key('halo',[0,0,6*e],True)
  key('faldones',[0,tarde(4)[2]*.6,z*.42])
  for i in range(12):key('caida_'+str(i),[lag(3)*(3+2*sin(i*.52+t*.16)),0,0])
  for i in range(7):
   for k in range(3):key(f'melena_{i}_{k}',[-lag(k+2)*(2+1*sin(i+t*.15)),-y*.12,(i-3)*e*.65])
  for s,l,u in [(1,'der',0),(-1,'izq',4)]:
   yaw,spread,el,w=arms[u:u+4]
   if P:
    k=min(1,yaw/80); key('brazo_'+l,[.78*yaw-s*k*(14+12*suavizar(1-abs(t-23)/7)),s*k*18,s*((spread-30)*(1-k)+(.34*(spread-90)+7-30)*k)])
   else:key('brazo_'+l,[.82*yaw,s*yaw*.13,s*(spread-30)])
   key('codo_'+l,[el,0,0]);key('muneca_'+l,[-.32*el,s*w,s*(e*11)])
   # El puño se insinúa con el bloque de la mano y la muñeca del modelo aprobado.
   sello=suavizar((t-26)/4)*(1-suavizar((t-133)/3)) if P else 0
   key('mano_'+l,[-e*19+sello*(45 if s==1 else 18),s*e*14,-s*w*.29])
   key('pierna_'+l,[e*(s*5-1),0,s*e*2]);key('rodilla_'+l,[-e*(6+s*2),0,0])
   for i in range(2):key(f'cinta_{l}{i}',[-lag(4)*3,0,s*lag(3)*(3+3*sin(.15*t+i+s))])
   for i in range(6):
    phase=i*1.15+s*.65+t*.13
    key(f'fragmento_{l}{i}',[0,e*.74*sin(phase)+[0,0,4,10,0,0][i]*suspension,0],True)
    key(f'fragmento_{l}{i}',[e*6*cos(phase),0,s*e*9*sin(phase)])
   for i in range(3):
    f=lag(2*i+(s<0));v=sin(.104*t-.86*i+s*1.34)
    lift=([5,5,3] if J else [3,2,4] if P else [6,5,2.5])[i]
    fold=([-4,-3,-5] if J else [16,29,18] if P else [1,3,-10])[i]
    wave=(2.7 if i!=2 else 1.1) if O else 1.5
    # Separación en profundidad. La raíz permanece unida a la espalda.
    key(f'ala_{i+1}_{l}',[s*1.7*despeje,0,[2.3,2.1,2.25][i]*despeje],True)
    key(f'ala_{i+1}_{l}',[-.4*x,s*f*(fold+wave*v),s*f*(lift+wave*v)-z*(.75 if i==2 else .45)])
    key(('carpo_' if not i else f'carpo_{i+1}_')+l,[0,s*lag(4)*(fold*.5+3*v),s*lag(4)*(2+wave*v*.62 if i<2 else 1+v*.5)])
    for q in range(3 if not i else 2):
     key(('fila_' if not i else f'fila_{i+1}_')+l+'_'+str(q),[0,0,s*lag(4+q)*(q-1+1.6*v)])
 m.pone(name,end,channels)
m.guarda()
