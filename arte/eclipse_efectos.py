"""Texturas originales de los ataques de Eclipse, a resolución nativa.
python3 arte/eclipse_efectos.py. El renderizador usa RGBA emisivo y UV normales.
"""
from pathlib import Path
from PIL import Image
import math

T = Path(__file__).resolve().parent.parent / "src/main/resources/assets/moonlight_cielo/textures/entity"
PALETAS = {
    "eclipse": ("4B2A7B","8A5BD1","C9A2F2","E76FB0","FFFFFF"),
    "sol": ("B4471A","F0892B","E3AC2E","FFE27A","FFF6D8"),
    "luna": ("2F3E7E","4F7FD9","7FC4F5","C9F0FF","FFFFFF"),
}
PALETAS={k:[tuple(bytes.fromhex(c)) for c in v] for k,v in PALETAS.items()}

def rgba(p,i,a=255): return (*p[i],max(0,min(255,int(a))))

def marca(tipo,p):
    # Círculo de advertencia: límite exterior de 2.3 bloques en el juego.
    # Símbolos centrales distintos; sin relleno opaco que oculte el terreno.
    im=Image.new("RGBA",(64,64))
    for y in range(64):
        for x in range(64):
            dx,dy=x-31.5,y-31.5; r=math.hypot(dx,dy); a=math.atan2(dy,dx)
            color=(0,0,0,0)
            if 28.5<=r<=30.7: color=rgba(p,2,240)
            if 29.4<=r<=30.3: color=rgba(p,4,255)
            if 25.0<=r<=27.0 and abs(math.sin(a*8))>.25: color=rgba(p,1,200)
            if 21<=r<=23 and abs(math.cos(a*4))>.88: color=rgba(p,3,230)
            if tipo=="eclipse":
                q=abs(dx)+abs(dy)
                if 12<=q<=14: color=rgba(p,3,215)
                if abs(dx)<=1.5 and 6<=abs(dy)<=11: color=rgba(p,2,220)
                if r<=3: color=rgba(p,4,230)
            elif tipo=="sol":
                if 9<=r<=11: color=rgba(p,3,220)
                if 12<=r<=18 and abs(math.cos(a*4))>.91: color=rgba(p,4,230)
                if abs(dx)+abs(dy)<=4: color=rgba(p,4,235)
            else:
                q=math.hypot(dx+2,dy)
                hole=math.hypot(dx-4,dy+2)
                if 8<=q<=12 and hole>9: color=rgba(p,3,220)
                if r<3: color=rgba(p,4,210)
            if color[3]: im.putpixel((x,y),color)
    return im

def rayo(tipo,p):
    # Textura repetible en X. Núcleo fino blanco, franjas facetadas y borde semitransparente.
    im=Image.new("RGBA",(64,16))
    for x in range(64):
        f=(x%16)//4
        ancho=(4,5,4,6)[f]
        for y in range(16):
            d=abs(y-7.5)
            if d<1.2: color=rgba(p,4,255)
            elif d<2.4: color=rgba(p,3,250)
            elif d<3.5: color=rgba(p,2,225 if (x//4+y)%5 else 245)
            elif d<ancho: color=rgba(p,1,180)
            elif d<6.8 and (x//4+y)%3!=0: color=rgba(p,0,105)
            else: continue
            im.putpixel((x,y),color)
    return im

def destello(tipo,p):
    im=Image.new("RGBA",(64,64))
    for y in range(64):
        for x in range(64):
            dx,dy=x-31.5,y-31.5; r=math.hypot(dx,dy); a=math.atan2(dy,dx)
            # Deliberadamente pixelado, cuatro/octo puntas y anillo discontinuo.
            rayos=4 if tipo=="eclipse" else 8 if tipo=="sol" else 4
            punta=9+20*(abs(math.cos(a*rayos/2))**11)
            color=(0,0,0,0)
            if r<punta:
                k=r/punta
                if k<.20: color=rgba(p,4,255)
                elif k<.43: color=rgba(p,3,245)
                elif k<.73: color=rgba(p,2,190)
                else: color=rgba(p,1,110)
            if 19<r<21 and abs(math.sin(a*4))>.6: color=rgba(p,2,200)
            if color[3]: im.putpixel((x,y),color)
    return im

def onda(p):
    # X es el ángulo; Y es el grosor del frente. Cuatro escalones de luz.
    im=Image.new("RGBA",(32,16))
    for x in range(32):
        for y in range(16):
            d=abs(y-7.5)
            if d<1.5: color=rgba(p,4,255)
            elif d<3.0: color=rgba(p,2,230)
            elif d<5.5: color=rgba(p,1,180 if x%8<5 else 100)
            elif d<7.5 and (x//2+y)%3!=0: color=rgba(p,0,65)
            else: continue
            im.putpixel((x,y),color)
    return im

def estela(p):
    # X=0 es la cola desvanecida; X=63 es la punta detrás del proyectil.
    im=Image.new("RGBA",(64,16))
    for x in range(64):
        t=x/63
        ancho=.9+6*t**.65
        for y in range(16):
            d=abs(y-7.5); k=d/ancho
            if k>1: continue
            i=4 if k<.21 else 3 if k<.42 else 2 if k<.68 else 1
            a=(110+145*t)*(t**.65)*(1-.42*k)
            im.putpixel((x,y),rgba(p,i,a))
    return im

def generar_efectos():
    T.mkdir(parents=True,exist_ok=True)
    result={}
    for tipo,p in PALETAS.items():
        for clase,fn in [("marca",marca),("rayo",rayo),("destello",destello)]:
            result[f"eclipse_fx_{tipo}_{clase}"]=fn(tipo,p)
    result["eclipse_fx_onda"]=onda(PALETAS["eclipse"])
    result["eclipse_fx_sol_estela"]=estela(PALETAS["sol"])
    for name,img in result.items(): img.save(T/(name+".png"))
    return result

if __name__=="__main__":
    for nombre,img in generar_efectos().items(): print(nombre,img.size)
