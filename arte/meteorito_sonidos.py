"""Efectos no musicales, originales y reproducibles, en mono y Vorbis.
Uso: python3 arte/meteorito_sonidos.py. Requiere numpy y ffmpeg.
"""
import subprocess, tempfile, wave
from pathlib import Path
import numpy as np
S=Path(__file__).resolve().parent.parent/'src/main/resources/assets/moonlight_cielo/sounds'
R=44100
rng=np.random.default_rng(900714)
def t(s):return np.arange(round(s*R))/R
def filt(s,lo,hi):
 n=rng.standard_normal(len(t(s)));f=np.fft.rfft(n);w=np.fft.rfftfreq(len(n),1/R)
 f*=1/(1+(w/hi)**4)
 if lo>0:f*=1/(1+(lo/np.maximum(w,.001))**4)
 y=np.fft.irfft(f,len(n));return y/max(np.max(np.abs(y)),1e-8)
def sweep(s,a,b):
 x=t(s);return np.sin(2*np.pi*np.cumsum(np.geomspace(a,b,len(x)))/R)
def env(x,attack,release,duration):
 return np.clip(x/attack,0,1)**.8*np.clip((duration-x)/release,0,1)**1.2
def mix(s,*parts):
 y=np.zeros(len(t(s)))
 for delay,p in parts:
  i=round(delay*R); l=min(len(p),len(y)-i)
  if l>0:y[i:i+l]+=p[:l]
 return y
def echo(y, taps):
 return mix(len(y)/R,(0,y),*[(d,a*y) for d,a in taps])
def encode(name,y,peak):
 y=np.tanh(y*1.5); y=y/max(np.max(np.abs(y)),1e-8)*peak
 b=min(1000,len(y)//8); y[:100]*=np.linspace(0,1,100);y[-b:]*=np.linspace(1,0,b)
 with tempfile.TemporaryDirectory() as tmp:
  f=Path(tmp)/'s.wav'
  with wave.open(str(f),'wb') as w:
   w.setnchannels(1);w.setsampwidth(2);w.setframerate(R);w.writeframes((y*32767).astype('<i2').tobytes())
  subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-y','-i',str(f),'-c:a','libvorbis','-q:a','5','-map_metadata','-1',str(S/(name+'.ogg'))],check=True)
# Distant atmosphere tearing: no siren melody; band-limited wind and deep rolling rattle.
s=1.72;x=t(s)
e=env(x,.45,.28,s)*(.48+.52*np.clip(x/s,0,1))
y=e*(.65*filt(s,45,220)+.32*filt(s,180,1400)*(1+.35*np.sin(2*np.pi*11*x))+.09*sweep(s,68,132))
for d in [.4,.72,1.05,1.32]:
 y+=mix(s,(d,.21*filt(.23,600,5100)*np.exp(-t(.23)*23)))
encode('meteorito_lejos',y,.64)
# Fast plasma hiss / pass-by, accelerating rumble and pressure wave; ends around the impact.
s=1.55;x=t(s);e=env(x,.21,.24,s)
wind=filt(s,120,3700)*(.35+.65*np.clip(x/.7,0,1))
y=e*(.58*wind+.37*filt(s,38,280)*(1+.3*np.sin(x*2*np.pi*18))+.11*sweep(s,125,54)+.13*filt(s,1900,7800))
for d in [.3,.45,.68,.91,1.13]:
 y+=mix(s,(d,.11*filt(.12,1200,9000)*np.exp(-t(.12)*45)))
encode('meteorito_cerca',y,.59)
# Ground impact: dense transient, low thud, debris, uneven long rumble, echo.
s=3.35;x=t(s)
p=.90*filt(.26,70,9000)*np.exp(-t(.26)*23)
sub=(.82*sweep(s,88,25)+.55*filt(s,22,135))*np.exp(-x*1.9)*np.clip(x/.012,0,1)
crunch=filt(1.0,150,3400)*np.exp(-t(1.0)*4.3)
debris=[]
for n in range(32):
 d=.12+rng.random()**1.6*1.7; length=rng.uniform(.025,.13)
 debris.append((d,filt(length,300,6000)*np.exp(-t(length)*rng.uniform(25,70))*rng.uniform(.045,.18)*(1-d/2.1)))
y=mix(s,(0,p),(0,sub),(.035,.7*crunch),*debris)
y=echo(y,[(.11,.20),(.28,.13),(.53,.08)])*env(x,.004,.55,s)
encode('caida',y,.76)
# Interception: crisp brittle shatter in the air, less low-end than the ground collision.
s=1.62;x=t(s)
shatter=[]
for n in range(25):
 d=rng.random()**2*.48; length=rng.uniform(.045,.24)
 shatter.append((d,filt(length,rng.uniform(700,2300),8500)*np.exp(-t(length)*rng.uniform(13,36))*rng.uniform(.06,.22)))
y=mix(s,(0,.65*filt(.21,180,8000)*np.exp(-t(.21)*25)),(0,.28*sweep(.7,190,65)*np.exp(-t(.7)*7)),*shatter)
encode('meteorito_intercepto',echo(y,[(.09,.23),(.20,.12),(.33,.08)])*env(x,.004,.25,s),.86)
