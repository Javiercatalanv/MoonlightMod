"""Modelos del altar en unidades de 1/16. No requiere el paquete de arquitectura."""
from pathlib import Path
import json
def generar(A,m,pon):
    for item in ('corona_dormida','corona_eclipse_eterno'):
        pon(A/f'models/item/{item}.json',{'parent':'minecraft:item/generated','textures':{'layer0':m('item/'+item)}})
    pon(A/'textures/block/altar_pulso.png.mcmeta',{'animation':{'frametime':6,'interpolate':True}})
    for abierto in (False,True):
        suf='_activo' if abierto else ''
        tex={'t':m('block/altar_talla'+suf),'mesa':m('block/altar_mesa'+suf),'particle':'#t'}
        if abierto:tex['p']=m('block/altar_pulso')
        partes=[]
        def caja(a,b,uv,top=None):
            def cara(v):
                return {'texture':'#'+v[0],'uv':v[1:]}
            caras={k:cara(top if k=='up' and top else uv) for k in ('down','up','west','east','north','south')}
            partes.append({'from':a,'to':b,'faces':caras})
        blanco=['t',0,0,16,3]
        oro=['t',0,11,16,15]
        caja([0,0,0],[16,1.5,16],blanco)
        caja([1,1.5,1],[15,5,15],['t',1,5,15,10])
        caja([.5,5,.5],[15.5,5.75,15.5],oro)
        caja([0,5.75,0],[16,7,16],blanco,['mesa',0,0,16,16])
        y=8 if abierto else 7
        caja([5,y,6.5],[11,y+1,9.5],oro)
        for x,z,an,h in [(3,1,3,1),(2,2,2,1),(1,3,2,2),(1.5,5,1.5,1),(2.5,6,1.75,1),(3.75,7,1.25,1)]:
            for l in (x,16-x-an):
                caja([l,y+z,7],[l+an,y+z+h,9],oro)
        if abierto:
            for bajo,alto in [(7,8),(9,10)]:
                caja([7.75,bajo,7.75],[8.25,alto,8.25],['p',12,0,16,16])
            for i,w in enumerate([.5,1.25,2,1.25,.5]):
                caja([8-w,10+i,8-w],[8+w,11+i,8+w],['p',6-3*w,12-2*i,6+3*w,14-2*i])
        nombre='altar_celestial'+('_abierto' if abierto else '')
        pon(A/f'models/block/{nombre}.json',{'parent':'minecraft:block/block','ambientocclusion':False,'textures':tex,'elements':partes})
if __name__=='__main__':
    root=Path(__file__).resolve().parents[1]
    archivo=root/'arte/lista.json'
    datos=json.loads(archivo.read_text(encoding='utf8'))
    pedido=json.loads((root/'docs/aelyra/entregas/2-reliquias.json').read_text(encoding='utf8'))
    lista,j,p=datos,pedido,archivo
    for key,val in j['texturas'].items():
        if key in lista['texturas'] and lista['texturas'][key]!=val:raise ValueError(key)
    nuevas={k:v for k,v in j['texturas'].items() if k not in lista['texturas']}
    if nuevas:
        texto=p.read_text()
        import re
        inicio=re.search(r'"texturas"\s*:\s*',texto).end()
        _,largo=json.JSONDecoder().raw_decode(texto[inicio:])
        pos=inicio+largo-1
        lineas=[json.dumps(k)+': '+json.dumps(v,separators=(',',':')) for k,v in nuevas.items()]
        salida=texto[:pos].rstrip()+',\n    '+',\n    '.join(lineas)+'\n  '+texto[pos:]
        lista['texturas'].update(nuevas)
        assert json.loads(salida)==lista
        p.write_text(salida)
