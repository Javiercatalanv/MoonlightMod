// Conversión BB -> Minecraft. Los cubos pueden ser fraccionales y tener UV independientes.
module.exports=function(emi){
const fs=require('fs');
const bb=JSON.parse(fs.readFileSync('Aelyra.bbmodel'));
const out='../../src/main/resources/assets/moonlight_cielo/celestial/';
fs.mkdirSync(out,{recursive:true});
let cubes=new Map(bb.elements.map(c=>[c.uuid,c])),bones=[];
const sub=(a,b)=>a.map((v,i)=>v-b[i]), axes=([x,y,z])=>[-x,-y,z],round=x=>+x.toFixed(7);
const normal=([x,y,z],[a,b,c])=>{let n=[y*c-z*b,z*a-x*c,x*b-y*a];return n.map(v=>v/Math.hypot(...n))};
const faces={north:[3,2,0,1],south:[6,7,5,4],east:[7,3,1,5],west:[2,6,4,0],up:[7,6,2,3],down:[1,0,4,5]};
function visit(q,parent=-1,o=[0,0,0]){
 let pivot=axes(sub(q.origin,o));if(parent<0)pivot[1]+=24;
 let rows=[],id=bones.push({name:q.name,parent,pivot:pivot.map(round),rot:axes(q.rotation),visible:q.visibility,faces:rows})-1;
 for(let el of q.children){
  if(typeof el!=='string'){visit(el,id,q.origin);continue}
  let c=cubes.get(el);cubes.delete(el);
  if(c.rotation[0]||c.rotation[1])throw Error('Se espera rotación de cubo solo en Z');
  let a=c.rotation[2]*Math.PI/180,C=Math.cos(a),S=Math.sin(a);
  let pts=Array.from({length:8},(_,i)=>{
   let [x,y,z]=sub([0,1,2].map(j=>(i>>j&1?c.to:c.from)[j]),c.origin);
   return axes(sub([x*C-y*S,x*S+y*C,z].map((v,k)=>v+c.origin[k]),q.origin)).map(v=>v/16);
  });
  for(let [side,idx] of Object.entries(faces)){
   let p=idx.map(i=>pts[i]);
   let n=normal(sub(p[1],p[0]),sub(p[2],p[0]));
   let inward=n.reduce((a,x,i)=>a+x*(p[0][i]-pts[7-idx[0]][i]),0)<0;
   if(inward)n=n.map(v=>-v);
   let uv=c.faces[side].uv.map(x=>x/bb.resolution.width);
   // Orden UV fijo. La última bandera permite invertir el recorrido al dibujar.
   let [u,v,r,b]=c.faces[side].uv,light=0;for(let y=v;y<b;y++)for(let x=u;x<r;x++)if(emi[(512*y+x)*4+3])light=1;
   rows.push([...p.flat(),...n,...uv,inward?1:0,light].map(round));
  }
 }
}
visit(bb.outliner[0]);
if(cubes.size)throw Error('Cubos huérfanos');
let animations={};
for(let a of bb.animations){
 let channels=[];
 for(let b of Object.values(a.animators))for(let chan of ['position','rotation']){
  let keys=b.keyframes.filter(k=>k.channel===chan).map(k=>{
   if(b.keyframes.some(k=>k.interpolation!=="linear"||!["position","rotation"].includes(k.channel)||Math.abs(k.time*20-Math.round(k.time*20))>1e-4))throw Error("Usar claves lineales de rotación o posición a 20 Hz");
   let {x,y,z}=k.data_points[0];return [Math.round(k.time*20),+x,+y,+z];
  });
  if(keys.length)channels.push({bone:b.name,pos:chan==='position',keys});
 }
 animations[a.name]={ticks:Math.round(a.length*20),channels};
}
fs.writeFileSync(out+'aelyra.json',JSON.stringify({bones,animations}));
};
// Permite volver a exportar las pistas lineales tras editarlas en el .bbmodel del hito 1.
if(require.main===module){
 const pixels=require('child_process').execFileSync('python3',['-c',
   "from PIL import Image;import sys;sys.stdout.buffer.write(Image.open('../../src/main/resources/assets/moonlight_cielo/textures/entity/aelyra_brillo.png').convert('RGBA').tobytes())"
 ],{maxBuffer:2097152});
 module.exports(pixels);
}
