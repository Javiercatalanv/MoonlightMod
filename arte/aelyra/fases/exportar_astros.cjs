const fs0=require('fs'),source=fs0.readFileSync(__dirname+'/exportar.cjs','utf8'),i=source.indexOf('for (const [fase, brillo]');
if(i<0)throw Error('Se requiere exportar.cjs compatible con Aelyra.13');
const jobs=['fragmento_plenilunio','astro_crepusculo','estrella_cautiva'];
const code=source.slice(0,i)+'\nfor(const id of jobs){const m=leer(id);escribe(id,{bones:arbol(m,pixeles(T+id+"_brillo.png")),animations:clips(m)});}';
require('vm').runInNewContext(code,{require,__dirname,jobs,process,console,structuredClone});
