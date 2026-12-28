"""Fuente reproducible de los modelos de Eclipse, Sol y Luna.
python3 arte/eclipse_modelos.py --todo  -> Java de geometría, PNG, Blockbench.
python3 arte/eclipse_modelos.py         -> únicamente las tres texturas.
No modifica el combate. UV exactas a resolución nativa (256x128).
"""
from pathlib import Path
from dataclasses import dataclass, field
from PIL import Image
import math, json, base64, uuid, sys

BASE = Path(__file__).resolve().parent.parent
TEXT = BASE / "src/main/resources/assets/moonlight_cielo/textures/entity"
JAVA = BASE / "src/main/java/moonlight/cielo/cliente/GeometriaEclipse.java"
EDIT = BASE / "arte/eclipse"
W,H=256,128
P = {
    "n":"0B1026","m":"1B2450","a":"2F3E7E","b":"4F7FD9","c":"7FC4F5","h":"C9F0FF",
    "v":"4B2A7B","V":"8A5BD1","l":"C9A2F2","r":"E76FB0","s":"FFF6D8","w":"FFFFFF",
    "o":"F0892B","O":"B4471A","g":"E3AC2E","y":"FFE27A"
}
P={k:tuple(bytes.fromhex(v))+(255,) for k,v in P.items()}
PALETAS={
    "eclipse": "nmvVlrw",
    "eclipse_sol": "nOogysw",
    "eclipse_luna": "nmabchw",
}

@dataclass
class Caja:
    nombre:str
    pos:tuple
    dim:tuple
    material:str
    uv:tuple=(0,0)

@dataclass
class Parte:
    nombre:str
    pos:tuple=(0,0,0)
    rot:tuple=(0,0,0)  # grados, ejes Minecraft
    cajas:list=field(default_factory=list)
    hijos:list=field(default_factory=list)
    def parte(self,nombre,pos=(0,0,0),rot=(0,0,0)):
        p=Parte(nombre,pos,rot); self.hijos.append(p); return p
    def caja(self,nombre,pos,dim,material):
        self.cajas.append(Caja(nombre,pos,dim,material))
        return self

def centrada(parte,nombre,dim,material,pos=(0,0,0)):
    parte.caja(nombre,tuple(pos[i]-dim[i]/2 for i in range(3)),dim,material)
    return parte

def cristal(parte,nombre,pos,rot=(0,0,0),material="cristal", grande=True):
    p=parte.parte(nombre,pos,rot)
    if grande:
        centrada(p,"faceta", (3,6,3),material)
        centrada(p,"punta", (2,2,2),material,(0,-4,0))
        centrada(p,"base", (2,2,2),material,(0,4,0))
    else:
        centrada(p,"faceta", (2,4,2),material)
        centrada(p,"punta", (1,1,1),material,(0,-2.5,0))
        centrada(p,"base", (1,1,1),material,(0,2.5,0))
    return p

def anillo(parte,nombre,radio,rot,n,ausentes=(),mat="orbita",largo=5):
    g=parte.parte(nombre,rot=rot)
    for i in range(n):
        if i in ausentes: continue
        a=2*math.pi*i/n
        p=g.parte(f"arco{i}",(round(radio*math.sin(a),4),round(-radio*math.cos(a),4),0),(0,0,360*i/n))
        centrada(p,"segmento",(largo,2,2),mat)
        if i%2==0:
            centrada(p,"incrustacion",(2,1,3),"gema",(0,-.5,0))
    return g

def eclipse():
    g=Parte("eclipse")
    nuc=g.parte("nucleo")
    # Cuerpo alargado, escalonado y rodeado por dos placas inclinadas.
    centrada(nuc,"cuerpo",(9,12,8),"obsidiana")
    centrada(nuc,"bisel_superior",(7,3,6),"obsidiana",(0,-7.5,0))
    centrada(nuc,"bisel_inferior",(7,3,6),"obsidiana",(0,7.5,0))
    centrada(nuc,"punta_superior",(4,3,4),"gema",(0,-10.5,0))
    centrada(nuc,"punta_inferior",(4,3,4),"gema",(0,10.5,0))
    for lado in (-1,1):
        p=nuc.parte("placa_izq" if lado<0 else "placa_der",(lado*5.8,0,0),(0,0,lado*14))
        centrada(p,"escama",(3,11,5),"armadura")
        centrada(p,"filo",(1,8,4),"gema",(lado*1.9,0,0))
    # Un ojo vertical, con marco propio y pupila tallada.
    centrada(nuc,"marco_ojo",(7,9,1),"armadura",(0,0,-4.6))
    centrada(nuc,"ojo",(5,7,1),"ojo",(0,0,-5.3))
    centrada(nuc,"sello_posterior",(5,7,1),"sello",(0,0,4.5))
    anillo(g,"orbita1",13.1,(18,-23,0),12,(2,8),largo=5)
    anillo(g,"orbita2",15.8,(-35,27,15),14,(0,1,7,8),largo=6)
    sat=g.parte("fragmentos",rot=(10,0,0))
    for i,a in enumerate((38,142,218,322)):
        t=math.radians(a)
        cristal(sat,f"fragmento{i}",(round(17.8*math.sin(t),4),round(-17.8*math.cos(t),4),0),(12,25,a+20),"cristal",False)
    return g

def sol():
    g=Parte("sol")
    nuc=g.parte("nucleo")
    # Disco facetado: dos escalones, núcleo blanco y un sello solar.
    centrada(nuc,"disco_vertical",(8,14,7),"solar")
    centrada(nuc,"disco_horizontal",(14,8,7),"solar")
    centrada(nuc,"cuerpo",(12,12,9),"solar")
    centrada(nuc,"placa_frontal",(9,9,2),"armadura",(0,0,-5))
    centrada(nuc,"ojo",(7,7,1),"ojo",(0,0,-6.2))
    centrada(nuc,"sello_posterior",(7,7,1),"sello",(0,0,5))
    ray=g.parte("rayos")
    for i in range(8):
        a=i*45
        p=ray.parte(f"rayo{i}",rot=(0,0,a))
        largo=5 if i%2==0 else 4
        centrada(p,"raiz",(5,3,4),"armadura",(0,-8,0))
        centrada(p,"llama",(4,largo,3),"llama",(0,-9.5-largo/2,0))
        centrada(p,"punta",(2,3,2),"gema",(0,-11-largo,0))
    aro=anillo(g,"orbita1",13.8,(22,0,22.5),8,(0,2,4,6),mat="orbita",largo=6)
    return g

def luna():
    g=Parte("luna")
    arco=g.parte("creciente")
    # Cada banda es una caja real. La silueta resulta de un disco al que se
    # sustrae otro, con escalonado intencional de dos píxeles.
    for j,y in enumerate(range(-12,12,2)):
        ys=y+1
        xs=[x for x in range(-15,13) if (x+.5+2)**2+ys**2<12.6**2 and (x+.5-4.8)**2+ys**2>11.0**2]
        if not xs: continue
        left,right=min(xs),max(xs)+1
        width=right-left
        depth=6 if width>=5 else 4 if width>=3 else 2
        arco.caja(f"banda{j}",(left,y,-depth/2),(width,2,depth),f"lunar{j}")
        # Filetes de plata en cara frontal y posterior, sobresalen solo un píxel.
        if width>=4:
            arco.caja(f"filete{j}",(left+1,y,-depth/2-.5),(1,2,1),"gema")
    # Dos puntas de cristal talladas, orientadas hacia la abertura.
    cristal(arco,"colmillo_superior",(5.3,-10.8,0),(0,15,65),"cristal",False)
    cristal(arco,"colmillo_inferior",(5.3,10.8,0),(0,-15,115),"cristal",False)
    # Foco del ataque situado en el centro del modelo y suspendido en el vacío.
    ojo=g.parte("foco",(0,0,0))
    cristal(ojo,"cristal_central",(0,0,0),(0,35,0),"cristal")
    centrada(ojo,"ojo",(5,5,1),"ojo",(0,0,-2.0))
    centrada(ojo,"sello",(3,5,1),"sello",(0,0,2))
    sat=g.parte("fragmentos",rot=(12,-14,0))
    for i,ang in enumerate((45,115,215)):
        a=math.radians(ang)
        cristal(sat,f"fragmento{i}",(round(15*math.sin(a),4),round(-15*math.cos(a),4),0),(0,25,ang+30),"cristal",False)
    anillo(g,"orbita1",15.2,(18,-12,10),12,(0,1,2,3,4,5,6,10,11),mat="orbita",largo=5)
    return g

MODELOS={"eclipse":eclipse,"eclipse_sol":sol,"eclipse_luna":luna}

def recorrer(p):
    yield from p.cajas
    for c in p.hijos: yield from recorrer(c)

def caras(u,v,w,h,d):
    return {"up":(u+d,v,w,d),"down":(u+d+w,v,w,d),
        "east":(u,v+d,d,h),"north":(u+d,v+d,w,h),
        "west":(u+d+w,v+d,d,h),"south":(u+2*d+w,v+d,w,h)}

def pinta(material,forma,face,x,y,w,h):
    p=PALETAS[forma]; dark,shade,mid,lit,edge,glow,white=p
    b=min(x,w-1-x,y,h-1-y)
    dx,dy=(x+.5-w/2)/(w/2),(y+.5-h/2)/(h/2)
    noise=(x*23+y*41+(len(face)*13))%31
    if material=="ojo" and face in ("north","south"):
        # Iris vertical del Eclipse; signo solar/lunar en las otras formas.
        if forma=="eclipse":
            r=abs(dx)*.7+abs(dy)
            return P[white if abs(dx)<.26 and abs(dy)<.5 else glow if r<.78 else lit if r<1.05 else dark]
        if forma=="eclipse_sol":
            r=abs(dx)+abs(dy)
            return P[white if r<.36 else glow if r<.76 else lit if r<1.12 else shade]
        r=math.hypot(dx+.15,dy); cut=math.hypot(dx-.33,dy+.08)
        return P[white if r<.92 and cut>.70 else glow if r<1.08 and cut>.62 else dark]
    if material=="ojo": return P[edge if face=="up" else lit]
    if material=="sello":
        return P[glow if abs(dx)+abs(dy)<.65 and (abs(dx)<.34 or abs(dy)<.34) else lit if b==0 else shade]
    if material.startswith("esquirla"):
        if material=="esquirla_filo": return P[white if y<2 or x==0 and face=="north" else glow]
        if material=="esquirla_ala": return P[glow if y==0 or x==0 else lit if b==0 else edge]
        return P[white if y==0 else glow if x==0 or y==h//2 else edge if x<=w//2 else lit]
    if material=="gema":
        return P[white if (x==0 and y==0) or noise==0 else glow if face in ("up","north") or x==0 else edge]
    if material in ("cristal","llama"):
        # Paneles facetados, borde luminoso y sombra en uno de los lados.
        return P[white if y==0 or (x==0 and face!="down") else glow if x<=w//2 and noise!=7 else edge if face!="down" else lit]
    if material=="orbita":
        return P[glow if y==0 and face in ("north","south","up") and x%4 != 3 else edge if y==0 or noise==2 else mid if x%3 else lit]
    if material=="armadura":
        return P[edge if y==0 or x==0 else mid if b==0 else lit if noise in (0,18) else shade if y>=h-2 else mid]
    if material=="obsidiana":
        # Grietas oblicuas de dos tonos, sin ruido de alta frecuencia.
        crack=(x*2+y+((y//3)*2))%13
        return P[glow if crack==0 and noise<5 else lit if crack in (0,1) else mid if b==0 or (noise==0 and y>1) else shade if (x//3+y//3)%3==0 else dark]
    if material=="solar":
        r=abs(dx)+abs(dy)
        return P[glow if r<.48 else edge if r<.91 or noise==3 else lit if b>0 else mid]
    if material.startswith("lunar"):
        j=int(material[5:])
        # El exterior de plata y el interior azul dan volumen al creciente.
        # Algunas facetas oscuras evocan cráteres, sin repetir ruido en cada banda.
        if face=="up": return P[glow if j<3 else edge]
        if face=="down": return P[lit]
        if face in ("north","south"):
            if x==0: return P[glow]
            if x==w-1: return P[mid if j%3 else lit]
            if (x+j*3)%9 in (3,4) and j%4 in (1,2): return P[mid if y else lit]
            return P[glow if y==0 and x%4==1 else edge]
        return P[lit if face=="west" else edge]
    raise ValueError(material)

def atlas(forma,model):
    im=Image.new("RGBA",(W,H)); used=set(); cache={}
    def reserve(u,v,rw,rh):
        tiles={(x,y) for y in range(v,v+rh) for x in range(u,u+rw)}
        assert u>=0 and v>=0 and u+rw<=W and v+rh<=H and not tiles&used,(u,v,rw,rh)
        used.update(tiles)
    def paint(c):
        for face,(u,v,w,h) in caras(*c.uv,*c.dim).items():
            for y in range(h):
                for x in range(w): im.putpixel((u+x,v+y),pinta(c.material,forma,face,x,y,w,h))
    if forma=="eclipse_sol":
        for name,uv,d,mat in [
            ("esquirla",(100,40),(3,5,3),"esquirla_nucleo"),
            ("filo_esquirla",(116,40),(1,9,1),"esquirla_filo"),
            ("ala_horizontal",(124,40),(5,2,1),"esquirla_ala"),
            ("ala_vertical",(138,40),(1,2,5),"esquirla_ala"),
            ("casquillo",(152,40),(2,2,2),"esquirla_nucleo")]:
            c=Caja(name,(0,0,0),d,mat,uv)
            reserve(*uv,2*(d[0]+d[2]),d[1]+d[2]); paint(c)
    for c in recorrer(model):
        key=(c.material,c.dim)
        if key not in cache:
            w,h,d=c.dim; rw,rh=2*(w+d),h+d
            for v in range(H-rh+1):
                for u in range(W-rw+1):
                    if all((x,y) not in used for y in range(v,v+rh) for x in range(u,u+rw)):
                        reserve(u,v,rw,rh); cache[key]=(u,v); break
                else: continue
                break
            else: raise ValueError("Atlas lleno")
            c.uv=cache[key]; paint(c)
        else: c.uv=cache[key]
    return im

def generar_texturas():
    TEXT.mkdir(parents=True,exist_ok=True)
    result={}
    for name,fn in MODELOS.items():
        p=fn(); im=atlas(name,p); im.save(TEXT/(name+".png")); result[name]=(p,im)
    return result

def fl(n):
    return f"{float(n):.5f}".rstrip("0").rstrip(".") + "F"
def generar_java(modelos):
    lines=['''package moonlight.cielo.cliente;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometría original de las tres formas. Generada por arte/eclipse_modelos.py --todo. */
final class GeometriaEclipse {
    private GeometriaEclipse() {}

    // Las coordenadas y las UV se comparten con los proyectos editables de Blockbench.
''']
    def emitir(p,parent,counter):
        name=f"p{next(counter)}"
        b="CubeListBuilder.create()"
        for c in p.cajas:
            b+=f"\n                .texOffs({c.uv[0]}, {c.uv[1]}).addBox("+", ".join(fl(x) for x in c.pos+c.dim)+")"
        pose="PartPose.offsetAndRotation("+", ".join(fl(x) for x in p.pos+tuple(math.radians(x) for x in p.rot))+")"
        lines.append(f'        var {name} = {parent}.addOrReplaceChild("{p.nombre}", {b}, {pose});')
        for c in p.hijos: emitir(c,name,counter)
    import itertools
    for name,(p,im) in modelos.items():
        lines.append(f"    static void {p.nombre}(PartDefinition centro) {{")
        emitir(p,"centro",itertools.count())
        lines.append("    }\n")
    lines.append("}\n")
    JAVA.write_text("\n".join(lines),encoding="utf-8")

def generar_bbmodel(name,p,im):
    # Blockbench usa Y positivo hacia arriba; reflejamos Y de Minecraft,
    # convirtiendo también los signos de las rotaciones X y Z.
    def uid(k): return str(uuid.uuid5(uuid.NAMESPACE_URL,name+"/"+k))
    elements=[]
    def bbpoint(pos): return [round(pos[0],5),round(11-pos[1],5),round(pos[2],5)]
    def group(p,parent_pos=(0,0,0),path="centro"):
        pos=tuple(a+b for a,b in zip(parent_pos,p.pos)); key=path+"/"+p.nombre
        gp={"name":p.nombre,"origin":bbpoint(pos),"rotation":[-p.rot[0],p.rot[1],-p.rot[2]],"uuid":uid(key),"children":[],"isOpen":True,"export":True,"visibility":True}
        for i,c in enumerate(p.cajas):
            mn=tuple(a+b for a,b in zip(pos,c.pos)); mx=tuple(a+b for a,b in zip(mn,c.dim)); a,b=bbpoint(mn),bbpoint(mx)
            f={k:{"uv":[u,v,u+w,v+h],"texture":0} for k,(u,v,w,h) in caras(*c.uv,*c.dim).items()}
            # UV orientation is inherited from standard Java box UV.
            cube={"name":c.nombre,"type":"cube","uuid":uid(key+f"/{i}"),"from":[min(x,y) for x,y in zip(a,b)],"to":[max(x,y) for x,y in zip(a,b)],"origin":bbpoint(pos),"rotation":[0,0,0],"box_uv":True,"uv_offset":list(c.uv),"autouv":0,"faces":f,"visibility":True,"export":True}
            elements.append(cube); gp["children"].append(cube["uuid"])
        for c in p.hijos: gp["children"].append(group(c,pos,key))
        return gp
    outliner=[group(p)]
    tex={"name":name+".png","id":"0","uuid":uid("texture"),"mode":"bitmap","internal":True,"width":W,"height":H,"uv_width":W,"uv_height":H,
        "source":"data:image/png;base64,"+base64.b64encode((TEXT/(name+".png")).read_bytes()).decode("ascii")}
    obj={"meta":{"format_version":"4.10","model_format":"free","box_uv":True},"name":name,"resolution":{"width":W,"height":H},"elements":elements,"outliner":outliner,"textures":[tex]}
    (EDIT/(name+".bbmodel")).write_text(json.dumps(obj,ensure_ascii=False,separators=(",",":")),encoding="utf-8")

if __name__=="__main__":
    modelos=generar_texturas()
    if "--todo" in sys.argv:
        EDIT.mkdir(parents=True,exist_ok=True)
        generar_java(modelos)
        for n,(p,im) in modelos.items(): generar_bbmodel(n,p,im)
    for n,(p,im) in modelos.items(): print(n,len(list(recorrer(p))),"cubos",im.size)
