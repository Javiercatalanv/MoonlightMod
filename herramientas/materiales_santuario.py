"""Modelos de la familia celestial y manifiesto para el integrador."""
import json
nombres={
 'marmol_celestial':('Mármol celestial','Celestial Marble'),
 'marmol_pulido':('Mármol pulido','Polished Marble'),
 'ladrillos_celestiales':('Ladrillos celestiales','Celestial Bricks'),
 'marmol_cincelado':('Mármol cincelado','Carved Marble'),
 'columna_celestial':('Columna celestial','Celestial Column'),
 'oro_divino':('Greca dorada','Golden Fret'),
 'piedra_firmamento':('Piedra del firmamento','Firmament Stone'),
 'incrustacion_astral':('Incrustación astral','Astral Inlay'),
 'luminaria_celestial':('Luminaria celestial','Celestial Lamp'),
 'roca_celestial_antigua':('Roca celestial antigua','Ancient Celestial Rock'),
 'cara_obelisco':('Cara de obelisco','Obelisk Face'),
 'glifo_lunar':('Glifo lunar','Lunar Glyph')}
def generar(A,T,m,pon,tabla,bolsa,cosa,sobrevive):
    def modelo(n,top=None,side=None):
        tex=lambda t:m('block/'+t)
        if not top:obj={'parent':'minecraft:block/cube_all','textures':{'all':tex(n)}}
        else:obj={'parent':'minecraft:block/cube_bottom_top','textures':{'top':tex(top),'bottom':tex(top),'side':tex(side)}}
        pon(A/f'models/block/{n}.json',obj)
        return {'model':tex(n)}
    for b,nombre in nombres.items():
        T['block.moonlight_cielo.'+b]=nombre
        # El glifo se lleva con su gema, en el componente de Minecraft para eso.
        gema=[{'function':'minecraft:copy_state','block':m(b),'properties':['gema']}] if b=='glifo_lunar' else []
        tabla(b,bolsa(cosa(b,*gema),sobrevive))
        item=b
        if b=='columna_celestial':
            item=b+'_00'
            variantes={f'arriba={str(bool(a)).lower()},abajo={str(bool(z)).lower()}':modelo(f'{b}_{a}{z}','marmol_pulido',f'{b}_{a}{z}') for a in range(2) for z in range(2)}
        elif b in ('incrustacion_astral','glifo_lunar'):
            prop='tramos' if b=='incrustacion_astral' else 'gema'
            item=b+'_0'
            variantes={f'{prop}={i}':modelo(f'{b}_{i}',f'{b}_{i}','piedra_firmamento') for i in range(16)}
        elif b=='cara_obelisco':
            item=b+'_0'
            variantes={'lit=false':modelo(item),'lit=true':modelo(b+'_1')}
        elif b in ('piedra_firmamento','marmol_celestial','roca_celestial_antigua'):
            variantes={'':[modelo(b+s) for s in ('','_1','_2')]}
        else:variantes={'':modelo(b)}
        pon(A/f'blockstates/{b}.json',{'variants':variantes})
        # Las gemas del glifo son dieciséis dibujos y un solo objeto. Sin anotar, el primero.
        cuales={'overrides':[{'predicate':{m('gema'):i/16},'model':m(f'block/{b}_{i}')} for i in range(1,16)]} if b=='glifo_lunar' else {}
        pon(A/f'models/item/{b}.json',{'parent':m('block/'+item),**cuales})
if __name__=='__main__':
    from pathlib import Path
    base=Path(__file__).resolve().parents[1]
    path=base/'docs/aelyra/entregas/2-materiales.json'
    j=json.loads(path.read_text())
    j['textos']={'block.moonlight_cielo.'+k:{'es':a,'en':b} for k,(a,b) in nombres.items()}
    path.write_text(json.dumps(j,ensure_ascii=False,indent=2)+'\n')
    p=base/'arte/lista.json'
    lista=json.loads(p.read_text())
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
