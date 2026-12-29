// Ejecutar desde arte/aelyra. Verifica y dibuja la distribución UV real.
const fs=require('node:fs'),assert=require('node:assert/strict');
const a=JSON.parse(fs.readFileSync('Aelyra.bbmodel')), m=require('./medidas.json');
const cubes=new Map(a.elements.map(e=>[e.uuid,e])),bones=new Set(), pixels=new Set();
assert.equal(cubes.size,m.cubos);assert.equal(a.animations.length,5);
assert.deepEqual(m.limites.raiz.map(v=>v.slice(0,2)),[[-56,0],[56,72]]);
const sections=['Cabeza','Cabello','Torso y brazos','Faldones','Piernas','Ala izquierda','Ala derecha','Halo','Arco'];
const colors=['#ffa387','#cccaff','#88bffd','#916cee','#97e3b9','#f8cc86','#fc8fa0','#ffed84','#5ae5ff'];
const ids={cabeza:0,cabello:1,torso:2,faldones:3,pierna_der:4,pierna_izq:4,ala_1_izq:5,ala_1_der:6,halo:7,arma:8};
let svg='<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="2048" height="2048"><rect width="512" height="512" fill="#10152c"/>';
function check(g,i){
 assert(!bones.has(g.name));bones.add(g.name);i=ids[g.name]??i;
 if(/^ala_[23]_/.test(g.name)){assert.equal(g.visibility,false);assert.equal(g.children.length,0)}
 for(const u of g.children){
 if(typeof u!=='string'){check(u,i);continue}
 const c=cubes.get(u);assert(c);cubes.delete(u);assert.equal(Object.keys(c.faces).length,6);
 assert(c.to.every((x,j)=>x>c.from[j]));
 for(const [face,f] of Object.entries(c.faces)){
 let [x,y,r,b]=f.uv; assert(f.uv.every(n=>Number.isInteger(n)&&n>=0&&n<=512));assert(x<r&&y<b);
 for(let v=y;v<b;v++)for(let t=x;t<r;t++){let p=v*512+t;assert(!pixels.has(p));pixels.add(p)}
 svg+='<rect x="'+x+'" y="'+y+'" width="'+(r-x)+'" height="'+(b-y)+'" fill="'+colors[i]+'" stroke="#14182e" stroke-width=".12"><title>'+g.name+' / '+c.name+' / '+face+' ('+x+', '+y+')</title></rect>\n';
 }
 }
}
check(a.outliner[0],2);
assert.equal(cubes.size,0);assert.equal(bones.size,m.grupos);
for(const n of 'raiz torso cabeza halo cabello brazo_izq brazo_der mano_izq mano_der faldones arma ala_1_izq ala_1_der ala_2_izq ala_2_der ala_3_izq ala_3_der'.split(' '))assert(bones.has(n),n);
svg+='<g font-family="sans-serif" fill="#fff"><text x="18" y="295" font-size="15">AELYRA   /   UV     512 × 512</text>';
sections.forEach((s,i)=>{let x=18+i%3*160,y=333+Math.floor(i/3)*31;svg+='<rect x="'+x+'" y="'+(y-9)+'" width="10" height="10" fill="'+colors[i]+'"/><text x="'+(x+15)+'" y="'+y+'" font-size="10">'+s+'</text>'});
fs.writeFileSync('Mapa-UV.svg',svg+'<text x="18" y="462" font-size="9">Guía de ubicación · La leyenda ocupa espacio libre del atlas.</text></g></svg>');
console.log(m.cubos,'cubos',bones.size,'grupos',pixels.size,'píxeles únicos');
const client=require('../../src/main/resources/assets/moonlight_cielo/celestial/aelyra.json');
const src=fs.readFileSync('../../src/main/java/moonlight/cielo/logica/celestial/Accion.java','utf8');
const durations=Object.fromEntries([...src.matchAll(/(\w+)\(\d+, (\d+), (\d+), (\d+)\)/g)].map(([_,n,...d])=>[n,d.reduce((s,x)=>s+Number(x),0)]));
for(const n of Object.keys(client.animations))assert(n in durations,n);
for(const n of 'REPOSO APARICION TAJO_CRECIENTE CAMBIO_FASE CAIDA'.split(' '))assert(n in client.animations,n);
const faltan=Object.keys(durations).filter(n=>!(n in client.animations));
if(faltan.length)console.log('Sin animación todavía, usan REPOSO:',faltan.join(', '));
assert.equal(client.bones.length,bones.size);
assert.equal(client.bones.flatMap(b=>b.faces).length,6*m.cubos);
for(let [i,b] of client.bones.entries()){
 assert(bones.has(b.name));assert(b.parent<i);
 for(let row of b.faces){
  assert(row.length===21&&row.every(Number.isFinite));
  assert(Math.abs(Math.hypot(...row.slice(12,15))-1)<1e-5);
 }
}
for(let a1 of a.animations){
 const clip=client.animations[a1.name], loop=a1.name==='REPOSO';
 assert.equal(clip.ticks,a1.length*20);
 if(!loop)assert.equal(clip.ticks,durations[a1.name]);
 assert.equal(a1.loop,loop?'loop':'once');
 let count=0;
 for(let channel of clip.channels){
  const k=channel.keys;
  assert(bones.has(channel.bone));assert.equal(k[0][0],0);
  assert.equal(k.at(-1)[0],clip.ticks);
  if(loop)assert.deepEqual(k[0].slice(1),k.at(-1).slice(1));
  let b=Object.values(a1.animators).find(x=>x.name===channel.bone);
  let keys=b.keyframes.filter(e=>e.channel===(channel.pos?'position':'rotation'));
  assert.equal(keys.length,k.length);
  for(let [i,key] of keys.entries()){
   assert(k[i].every(Number.isFinite));
   if(i)assert(k[i][0]>k[i-1][0]);
   assert.deepEqual([Math.round(key.time*20),...Object.values(key.data_points[0])],k[i]);count++;
  }
 }
 console.log(a1.name,clip.ticks,'ticks',clip.channels.length,'canales',count,'claves');
}
assert(Buffer.from(a.textures[0].source.split(',')[1],'base64').equals(fs.readFileSync('../../src/main/resources/assets/moonlight_cielo/textures/entity/aelyra.png')));
if(process.argv[2]){
 const old=JSON.parse(fs.readFileSync(process.argv[2]));
 for(let key of ['outliner','elements','resolution'])assert.deepEqual(old[key],a[key]);
 console.log('Geometría, pivotes, nombres y UV idénticos al aprobado');
}
