from pathlib import Path
import json
root=Path(__file__).resolve().parents[2]
R=root/'src/main/resources'
A=R/'assets/moonlight_cielo'
def read(p):return json.loads(p.read_text(encoding='utf8'))
for tipo,tag,count in [('escalera','stairs',40),('losa','slabs',3)]:
    b='marmol_pulido_'+tipo
    name='moonlight_cielo:'+b
    v=read(A/f'blockstates/{b}.json')['variants']
    assert len(v)==count
    for elem in v.values():
        model=read(A/('models/'+elem['model'].split(':')[1]+'.json'))
        assert set(model['textures'].values())=={'moonlight_cielo:block/marmol_pulido'}
    for grupo in ('item','block'):
        assert name in read(R/f'data/minecraft/tags/{grupo}/{tag}.json')['values']
    assert name in read(R/'data/minecraft/tags/block/mineable/pickaxe.json')['values']
    assert read(A/f'models/item/{b}.json')['parent']=='moonlight_cielo:block/'+b
    for p in (A/'lang').glob('*.json'):assert 'block.moonlight_cielo.'+b in read(p)
    loot=read(R/f'data/moonlight_cielo/loot_table/blocks/{b}.json')
    if tipo=='losa':
        f=loot['pools'][0]['entries'][0]['functions'][0]
        assert f['count']==2 and f['conditions'][0]['properties']=={'type':'double'}
print('40 escaleras y 3 losas, botín, modelos, traducciones y etiquetas OK')
clips=read(A/'celestial/aelyra.json')['animations']
def pose(n,i):return {(c['bone'],c['pos']):c['keys'][i][1:] for c in clips[n]['channels'] if any(c['keys'][i][1:])}
assert pose('APARICION',-1)==pose('REPOSO',0)
assert clips['APARICION']['ticks']==60
print('Transición de aparición a reposo sin salto de pose')
