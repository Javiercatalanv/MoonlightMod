"""Atlas aditivos originales de la fractura dimensional. Ejecutar desde cualquier carpeta.
Negro = no emite luz. Texturas opacas, sin canal alfa para el shader aditivo.
"""
from pathlib import Path
from PIL import Image, ImageDraw
import math, random

DEST = Path(__file__).resolve().parent.parent / "src/main/resources/assets/moonlight_cielo/textures/environment"
N = 256
rng = random.Random(1327)
tau = math.tau
def mix(a,b,t): return tuple(int(x+(y-x)*t) for x,y in zip(a,b))
def sat(x): return max(0.,min(1.,x))
def scale(c,f): return tuple(max(0,min(255,round(x*f))) for x in c)
# Contorno con placas desiguales; alargado por la geometría (no por el mapa).
def radius(a):
    return .73 + .065*math.sin(3*a+.6) + .038*math.sin(7*a-1.4) + .023*math.sin(15*a+.8)
def polar(x,y):
    # La fisura se tuerce ligeramente y no tiene simetría de círculo perfecto.
    yy=(y+.028*math.sin(x*8))
    xx=x+.065*math.sin(y*4+.25)
    a=math.atan2(yy,xx)
    return a, math.hypot(xx,yy)/radius(a)
def save(im,name): im.save(DEST / (name+".png"), optimize=True)
inside=Image.new("RGB",(N,N)); edge=inside.copy(); pulse=inside.copy()
for y in range(N):
    for x in range(N):
        xx=(x+0.5-N/2)/(N/2); yy=(y+0.5-N/2)/(N/2)
        a,r=polar(xx,yy)
        # Filamentos de materia entre planos oscuros, resaltados por bandas escalonadas.
        if r<1.005:
            swirl=.5+.5*math.sin(13*r-3*a+1.1*math.sin(a*4)+.6*math.sin(xx*24+yy*19))
            fil=sat((swirl-.58)*2.4)
            grain=.5+.5*math.sin(xx*39+yy*31+math.sin(yy*21)*2)
            f=(.07+.19*r*r+.26*fil*r*r+.05*grain)*sat((1.005-r)*18)
            f=round(f*28)/28
            hue=mix((31,35,103),(120,66,183),.5+.5*math.sin(a+5*r))
            inside.putpixel((x,y),scale(hue,f))
        # Corona laminada: placas oscuras, venas de energía y cantos blancos rotos.
        d=r-1
        if -.19<d<.24:
            shard=.5+.5*math.sin(17*a+2.2*math.sin(a*7)+5*r)
            comb=.5+.5*math.sin(39*a+9*r+math.sin(a*8)*2)
            glow=max(0,1-abs(d)/.19)**2
            col=scale(mix((100,45,212),(67,151,235),.5+.5*math.cos(2*a+.8)),glow*.46)
            if -.11<d<.095 and shard>.38:
                col=tuple(max(v,k) for v,k in zip(col,scale(mix((101,64,191),(106,191,249),shard),(.35+.54*comb))))
            if abs(d+.016*math.sin(a*31)) < .018:
                col=mix((180,156,246),(217,248,255),comb)
            if abs(d+.085+.015*math.sin(a*22))<.013 and shard>.35:
                col=mix(col,(181,107,236),.8)
            if .115<d<.15 and shard>.77:
                col=mix(col,(104,157,235),.65)
            edge.putpixel((x,y),col)
        # Onda viajera segmentada, separada del contorno principal.
        rr=math.hypot(xx,yy)
        if .63<rr<.88:
            band=math.exp(-((rr-.76)/.035)**2)
            breaks=.25+.75*max(0,math.sin(7*math.atan2(yy,xx)+rr*17))
            pulse.putpixel((x,y),scale((128,184,255),band*breaks))
# Estrellas del interior: polvo disperso, concentrado hacia el límite del vacío.
d=ImageDraw.Draw(inside)
for k in range(430):
    x,y=rng.randrange(12,N-12),rng.randrange(12,N-12)
    a,r=polar((x+.5-N/2)/(N/2),(y+.5-N/2)/(N/2))
    if .19<r<.91:
        b=rng.choices([.2,.38,.65,.95],[45,35,17,3])[0]
        c=scale(rng.choice([(106,164,237),(183,146,242),(226,240,255)]),b)
        d.point((x,y),fill=c)
        if b>.6:
            d.point((x-1,y),fill=scale(c,.38)); d.point((x+1,y),fill=scale(c,.38))
            d.point((x,y-1),fill=scale(c,.38)); d.point((x,y+1),fill=scale(c,.38))
# Fracturas tangenciales y astillas del borde. Puntas finas, no un aro liso.
d=ImageDraw.Draw(edge)
for n in range(25):
    a=tau*n/25+rng.uniform(-.09,.09)
    rr=radius(a)
    def pt(rad,ang):
        y=rad*math.sin(ang); x=rad*math.cos(ang)-.065*math.sin(y*4+.25)
        return (round(N/2+x*N/2),round(N/2+y*N/2))
    root=pt(rr*.97,a); joint=pt(rr*(1.10+rng.random()*.11),a+rng.uniform(-.055,.055))
    tip=pt(min(.94,rr*(1.2+rng.random()*.14)),a+rng.uniform(-.13,.13))
    d.line([root,joint,tip], fill=(108,94,201),width=2)
    d.line([root,joint],fill=(184,176,245),width=1)
    if n%3==0:
        d.line([joint,pt(min(.95,rr*1.25),a+.12)],fill=(77,110,188),width=1)
save(inside,"grieta_vacio"); save(edge,"grieta_canto"); save(pulse,"grieta_onda")

# Núcleo de entrada: cuerpo de plasma facetado, frente caliente y cola de ablación.
# El eje vertical de la imagen coincide con el eje de vuelo (el frente es v=0).
M=128
core=Image.new("RGB",(M,M))
for y in range(M):
    for x in range(M):
        xx=(x+.5-M/2)/(M/2); yy=(y+.5-M/2)/(M/2)
        # Apenas asimétrico, más compacto en el frente y más estirado hacia la cola.
        ang=math.atan2(yy+.08,xx)
        dist=math.hypot(xx/(.88+.12*sat(yy+.5)),(yy+.09)/1.18)
        bound=.48+.035*math.sin(5*ang)+.025*math.sin(9*ang+.8)
        f=math.exp(-((dist-bound)/.17)**2)
        col=scale((75,125,246),f*.80)
        haze=math.exp(-((dist-bound)/.32)**2)*sat((.96-dist)/.23)
        col=tuple(max(a,b) for a,b in zip(col,scale((101,61,188),haze*.55)))
        if dist<bound:
            heat=sat(1-dist/bound)
            streak=.5+.5*math.sin(20*xx+7*yy+1.7*math.sin(yy*15))
            facet=(math.floor((streak*.5+heat*.5)*5)/5)
            col=mix((109,168,237),(255,250,223),.44+.55*facet)
            if yy<-.15 and dist>bound*.7: col=mix(col,(225,247,255),.7)
        if yy>.03 and abs(xx)<.48:
            vein=math.exp(-((xx-.16*math.sin(yy*8))/.11)**2)*sat((.92-yy)*1.6)*sat((yy+.06)*3)
            col=tuple(max(a,b) for a,b in zip(col,scale((175,196,255),vein*.7)))
        col=scale(col, sat((1-max(abs(xx),abs(yy)))/.20)**2)
        core.putpixel((x,y),col)
d=ImageDraw.Draw(core)
for n in range(30):
    x,y=rng.randrange(22,105),rng.randrange(28,98)
    xx=(x-M/2)/(M/2); yy=(y-M/2)/(M/2)
    if .26<math.hypot(xx,yy)<.51:
        d.line([(x,y),(x+rng.choice([-2,-1,1,2]),y+rng.randrange(2,6))],fill=rng.choice([(126,174,238),(188,210,252),(245,246,229)]),width=1)
save(core,"cometa_entrada")
