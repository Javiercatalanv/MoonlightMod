const fs0=require('fs'),file=__dirname+'/exportar.cjs';
const source=fs0.readFileSync(file,'utf8'),i=source.indexOf('for (const [fase, brillo]');
if(i<0)throw Error('Revisar exportar.cjs de la rama actual');
const jobs=[["Corona-del-Equilibrio","corona_equilibrio"]];
const code=source.slice(0,i)+'\nfor(const [nombre,id] of jobs){const m=leer(nombre);escribe(id,{bones:arbol(m,pixeles(T+(id)+"_brillo.png")),animations:clips(m)});}';
require('vm').runInNewContext(code,{require,__dirname,jobs,process,console,structuredClone});
