// Usa las mismas funciones de exportar.cjs de Aelyra.13 sin regenerar los demás modelos.
const fs0=require('fs'),file=__dirname+'/exportar.cjs';
const source=fs0.readFileSync(file,'utf8'),i=source.indexOf('for (const [fase, brillo]');
if(i<0)throw Error('Revisar exportar.cjs de la rama actual');
const jobs=[['Aelyra-III','aelyra_iii'],...[0,1,2].map(i=>['cerrojo_lunar_'+i,'cerrojo_lunar_'+i])];
const code=source.slice(0,i)+'\nfor(const [nombre,id] of jobs){const m=leer(nombre);escribe(id,{bones:arbol(m,pixeles(T+(id==="aelyra_iii"?id:"cerrojo_lunar")+"_brillo.png")),animations:clips(m)});}';
require('vm').runInNewContext(code,{require,__dirname,jobs,process,console,structuredClone});
