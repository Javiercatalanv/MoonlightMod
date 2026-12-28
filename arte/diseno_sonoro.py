"""Efectos físicos y fantásticos originales. Python 3, NumPy y FFmpeg."""
import numpy as np
from pathlib import Path
import subprocess as sp
R=44100
D=Path(__file__).resolve().parents[1]/'src/main/resources/assets/moonlight_cielo/sounds'
rng=np.random.default_rng(48021)
def tiempo(s): return np.arange(round(s*R))/R
def ruido(t,lo,hi):
    w=np.fft.rfftfreq(len(t),1/R)
    y=np.fft.irfft(np.fft.rfft(rng.normal(size=len(t)))/((1+(w/hi)**4)*(1+(lo/np.maximum(w,.1))**4)),len(t))
    return y/y.std()*.31
def fase(f): return 2*np.pi*np.cumsum(f)/R
def onda(t,a,b):return np.sin(fase(np.geomspace(a,b,len(t))))
def pulso(t,c,d):return np.exp(-((t-c)/d)**2)
def golpe(s,f):
    t=tiempo(s)
    return (ruido(t,100,4200)*np.exp(-65*t)+onda(t,f,f*.41)*np.exp(-23*t))*(1-np.exp(-1200*t))
def metal(s,f,dec):
    t=tiempo(s)
    return sum(np.sin(t*2*np.pi*f*k)*np.exp(-dec*t*k**.43)*a for k,a in [(1,.55),(1.59,.3),(2.16,.19),(3.37,.14),(4.82,.084)])*(1-np.exp(-950*t))
def mezcla(s,*partes):
    y=np.zeros(round(s*R))
    for d,p in partes:
        i=round(d*R); n=min(len(y)-i,len(p))
        if n>0:y[i:i+n]+=p[:n]
    return y
def guardar(n,y,db=-20,eco=.12):
    y=mezcla(len(y)/R,(0,y),(.043,y*eco),(.097,y*eco*.63),(.159,y*eco*.36))
    y*=np.minimum(1,np.arange(len(y))/70)*np.minimum(1,np.arange(len(y))[::-1]/1100)
    y=np.tanh(y/np.sqrt(np.mean(y*y))*.26)
    y*=min(.74/max(abs(y)),10**(db/20)/np.sqrt(np.mean(y*y)))
    sp.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(R),'-ac','1','-i','-','-c:a','libvorbis','-q:a','6',str(D/(n+'.ogg'))],input=y.astype('<f4').tobytes(),check=True)

# Suela, talón, gravilla y placas de la greba con movimiento independiente.
for i,suf in enumerate(['','_2','_3']):
    t=tiempo(.19)
    grava=ruido(t,450,3200)*np.sin(np.pi*t/.19)**1.6*(.55+.45*np.cos(t*155))
    guardar('paso'+suf,mezcla(.36,(0,golpe(.25,155+i*15)),(.042+i*.009,.48*golpe(.22,106)),
        (.024,.64*grava),(.071,.22*metal(.2,843+84*i,26)),(.103,.12*metal(.2,1522,30))),-21,.04)
# Hoja de acero rozando el brocal, roce áspero y resonancia corta al quedar libre.
t=tiempo(.42)
roce=ruido(t,1150,7100)*np.sin(np.pi*t/.42)**.8*(.48+.26*np.sin(217*t)+.2*np.sin(363*t))
guardar('desenvainar',mezcla(1.04,(0,.43*golpe(.18,315)),(.02,roce),(.028,.15*metal(.4,1150,8)),(.33,.55*metal(.7,876,5)),(.335,.24*metal(.6,1441,8))),-21)
for i,suf in enumerate(['','_2']):
    t=tiempo(.58); m=.148+.027*i
    y=ruido(t,75,480)*pulso(t,m+.012,.095)+ruido(t,670,4900)*pulso(t,m,.044)*.72
    guardar('tajo'+suf,y+.095*onda(t,540,81)*pulso(t,m,.086)+mezcla(.58,(m,.11*metal(.32,1027,12))),-19,.09)
# Gruñido no verbal. Pulso glótico irregular, subarmónicos, respiración y resonancias.
t=tiempo(2.78)
f=63+32*pulso(t,.43,.28)-15*t/2.78+3*np.sin(29*t)+ruido(t,1,18)*6
q=fase(f)
g=sum(np.sin(q*k)*(.6/k**.78) for k in range(1,18))+.31*np.sin(.51*q)
env=(1-np.exp(-t*9))*(.95*pulso(t,.54,.54)+.57*pulso(t,1.32,.59))
guardar('eclipse',(g*(.76+.24*np.sin(2*np.pi*18*t))+ruido(t,120,690)*.93+ruido(t,880,2450)*.26)*env,-17,.27)
t=tiempo(1.53)
guardar('sombra',(ruido(t,380,1600)*pulso(t,.54,.4)+.62*ruido(t,2700,5700)*pulso(t,.89,.27))*(.74+.26*np.sin(t*23))+.18*ruido(t,110,390)*pulso(t,.42,.26),-24,.23)
# Zorro lunar estilizado, dos llamadas con diferente inflexión y soplo.
for i,suf in enumerate(['','_2']):
    t=tiempo(.43)
    q=fase(440+390*pulso(t,.096,.066)+i*80-230*t+9*np.sin(t*115)+11*ruido(t,2,42))
    voz=(np.sin(q)+.48*np.sin(2*q)+.29*np.sin(3*q)+.22*np.sin(4*q)+.46*ruido(t,400,4700))
    y=voz*pulso(t,.118,.068)*(1-np.exp(-t*70))+.25*ruido(t,440,3500)*pulso(t,.21,.1)
    guardar('zorro'+suf,mezcla(.81,(0,y),(.25+.08*i,.54*y[::1] if i==0 else .07*y)),-22,.09)
# Medusa: burbujas en ascenso con ataques suaves.
t=tiempo(1.85)
burbujas=[]
for j in range(14):
    f=rng.uniform(300,1280); u=tiempo(.21)
    burbujas.append((rng.uniform(.15,1.46),onda(u,f,1.47*f)*u*45*np.exp(-u*36)))
guardar('medusa',mezcla(1.85,*burbujas)+.42*ruido(t,140,570)*pulso(t,.81,.51),-24,.27)
# Descarga común y disparo mecánico del vigía.
t=tiempo(.97)
guardar('rayo',mezcla(.97,(0,.7*golpe(.24,221)),(.028,.33*metal(.53,614,9)))+ruido(t,90,1300)*np.exp(-5*t)+ruido(t,1700,8400)*np.exp(-21*t)*1.05,-21,.22)
t=tiempo(.83)
guardar('vigia',mezcla(.83,(0,.44*metal(.38,510,13)),(.059,golpe(.42,218)),(.065,.38*metal(.6,1017,10)))+ruido(t,210,3700)*pulso(t,.126,.085)+.14*onda(t,500,130)*pulso(t,.19,.1),-19)
# Onda de presión e interrupción de la defensa del jefe.
t=tiempo(1.26)
guardar('eclipse_onda',(.64*onda(t,113,35)+ruido(t,42,390))*np.exp(-3.9*t)+ruido(t,320,2900)*pulso(t,.18,.13),-20,.16)
guardar('eclipse_debil',mezcla(1.66,(0,.7*golpe(.32,245)),(.015,.55*metal(1.25,419,4)),(.12,.37*metal(1.35,289,3)),*[(rng.uniform(.01,.31),.11*metal(.46,rng.uniform(1260,3260),14)) for i in range(19)]),-20,.21)
# Sol: combustión y eyección. Luna: resonancia, aviso de fijación y haz.
t=tiempo(1.4)
chispa=[(rng.uniform(.08,1.28),rng.uniform(.08,.24)*golpe(.09,780)) for i in range(34)]
guardar('sol_carga',mezcla(1.4,*chispa)+(ruido(t,80,590)+.61*ruido(t,1200,5800))*(t/1.4)**1.3,-21)
t=tiempo(.54)
guardar('sol_disparo',mezcla(.54,(0,.66*golpe(.27,298)),(.05,.41*golpe(.24,222)))+ruido(t,300,6400)*np.exp(-9*t)+.24*onda(t,570,145)*pulso(t,.08,.055),-20,.075)
t=tiempo(1.0)
guardar('luna_carga',(ruido(t,680,3900)*.53+onda(t,355,865)*.22+onda(t,358,875)*.16)*t**1.5,-23)
guardar('luna_fija',mezcla(.34,(0,metal(.32,1350,12)),(.058,.57*metal(.26,1780,14))),-21,.05)
t=tiempo(.72)
guardar('luna_haz',mezcla(.72,(0,metal(.67,801,6)),(.01,.44*golpe(.21,253)))+(.74*ruido(t,630,5500)+.24*onda(t,1075,385))*np.clip((.52-t)*18,0,1),-19,.16)
