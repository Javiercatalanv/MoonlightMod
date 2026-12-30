from pathlib import Path
import json
A=Path('src/main/resources/assets/moonlight_cielo')
def leer(n):return json.loads((A/n).read_text())
for n in ['corona_dormida','corona_eclipse_eterno']:
    assert leer('models/item/'+n+'.json')['textures']['layer0']=='moonlight_cielo:item/'+n
for i,n in enumerate(['altar_celestial','altar_celestial_abierto']):
    modelo=leer('models/block/'+n+'.json')
    assert leer('blockstates/altar_celestial.json')['variants']['abierto='+str(bool(i)).lower()]['model']=='moonlight_cielo:block/'+n
    for b in modelo['elements']:
        assert all(0<=x<y<=16 for x,y in zip(b['from'],b['to']))
        for f in b['faces'].values():
            assert all(0<=v<=16 for v in f['uv'])
            assert (A/'textures'/(modelo['textures'][f['texture'][1:]].split(':')[1]+'.png')).is_file()
        print(i,*b['from'],*b['to'],*(v for k in ('south','up') for f in [b['faces'].get(k) or next(iter(b['faces'].values()))] for v in [modelo['textures'][f['texture'][1:]].split(':')[1],*f['uv']]))
assert leer('textures/block/altar_pulso.png.mcmeta')['animation']['frametime']==6
