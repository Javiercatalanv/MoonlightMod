from pathlib import Path
from PIL import Image
import json
root=Path(__file__).resolve().parents[2]
A=root/'src/main/resources/assets/moonlight_cielo'
j=lambda p: json.loads(p.read_text())
datos=j(root/'docs/aelyra/entregas/2-materiales.json')
def tex(id):
    return Image.open(A/'textures'/f"{id.split(':')[-1]}.png").convert('RGB')
def model(id):
    return j(A/'models'/f"{id.split(':')[-1]}.json")
def variants(b):
    return j(A/'blockstates'/f'{b}.json')['variants']
for key in datos['textos']:
    b=key.split('.')[-1]
    model(model('item/'+b)['parent'])
    for v in variants(b).values():
        for item in v if isinstance(v,list) else [v]:
            for id in model(item['model'])['textures'].values():assert tex(id).size in ((16,16),(32,32))
def side(up,dn):
    k=f'arriba={str(up).lower()},abajo={str(dn).lower()}'
    return tex(model(variants('columna_celestial')[k]['model'])['textures']['side'])
# Arte 20 los dibuja a 32: el mismo dibujo con el doble de detalle.
def fila(im,y):return [im.getpixel((x,y)) for x in range(im.width)]
def comprobar(stack):
    tiles={i:side(i+1 in stack,i-1 in stack) for i in stack}
    for i,im in tiles.items():
        for y in range(32):
            oro=sum(r>b for r,g,b in fila(im,y))>16
            assert oro==((i+1 not in stack and y<6) or (i-1 not in stack and y>=26))
        if i+1 in stack:assert fila(im,0)==fila(tiles[i+1],31)
for orden in ((0,1,2,3),(3,2,1,0),(1,3,0,2)):
    stack=set()
    for y in orden:stack.add(y);comprobar(stack)
    for y in (1,3,2,0):stack.remove(y);comprobar(stack)
for i in range(16):
    id=model(variants('incrustacion_astral')['tramos='+str(i)]['model'])['textures']['top']
    im=tex(id)
    for b,xy in enumerate([(15,0),(31,15),(15,31),(0,15)]):
        r,g,blue=im.getpixel(xy)
        assert (r>blue)==bool(i & (1<<b))
print('Modelos, apilado, separaciones y 16 máscaras de suelo correctos.')
