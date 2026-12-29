"""Incorpora las tres texturas al catálogo sin reformatearlo."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parents[2]
p=root/'arte/lista.json'
src=p.read_text(encoding='utf8')
lista=json.loads(src)
pedidas=json.loads((root/'docs/aelyra/entregas/1.json').read_text(encoding='utf8'))['texturas']
pendientes=[]
for k,v in pedidas.items():
    if k not in lista['texturas']:
        pendientes.append(json.dumps(k)+': '+json.dumps(v,separators=(',',':')))
    elif lista['texturas'][k]!=v:
        raise ValueError('Resolver a mano la textura '+k)
if pendientes:
    i=re.search(r'"texturas"\s*:\s*',src).end()
    pos=i+json.JSONDecoder().raw_decode(src[i:])[1]-1
    nuevo=src[:pos].rstrip()+',\n    '+',\n    '.join(pendientes)+'\n  '+src[pos:]
    lista['texturas'].update(pedidas)
    assert json.loads(nuevo)==lista
    p.write_text(nuevo,encoding='utf8')
