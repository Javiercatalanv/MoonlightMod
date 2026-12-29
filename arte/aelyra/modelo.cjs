// Aelyra | Fase I. Ejecutar con Node 20 o superior, sin paquetes externos.
const fs=require('fs'),z=require('zlib'),path=require('path');
process.chdir(__dirname);
const res='../../src/main/resources/assets/moonlight_cielo/textures/entity/', doc='../../docs/aelyra/entregas/';
fs.mkdirSync(res,{recursive:true});fs.mkdirSync(doc,{recursive:true});
const rgb={skin:'BC775D',luz:'D99070',labio:'874740',rubor:'B46557',ceja:'301D36',iris:'66D9FF',blanco:'E4FDFF',cielo:'1986DB',gema:'36CDF8',indigo:'19204B',noche:'272454',tinta:'121534',purpura:'44337B',orla:'7763BC',violeta:'6552AA',lila:'A99ADD',perla:'EDE9FF',seda:'FCF6FF',plata:'DBD4F8',sombra:'8475C2',oro:'E6A443',sol:'FFD477',bronce:'A66125',miel:'FFBC43',fuego:'FFF1A1',nacar:'C6B9ED'};
let k=0;const uid=()=>'ae170001-0000-4e57-a000-'+String(++k).padStart(12,'0');
const cubes=[],groups=[],slots=[],r=v=>+v.toFixed(4),V=(...a)=>a.map(r);
function g(parent,name,x,y,z,rx=0,ry=0,rz=0){
 let group={name,uuid:uid(),origin:V(x,y,z),rotation:V(rx,ry,rz),children:[],visibility:true,export:true,isOpen:false};
 if(parent)parent.children.push(group);groups.push(group);return group
}
// Las coordenadas de las cajas se expresan por su centro, en la pose sin rotaciones.
function c(p,n,x,y,z,w,h,d,color,glow=false){
 let a={name:n,uuid:uid(),type:'cube',from:V(x-w/2,y-h/2,z-d/2),to:V(x+w/2,y+h/2,z+d/2),origin:V(x,y,z),rotation:[0,0,0],visibility:true,export:true,autouv:0,box_uv:false,faces:{}};
 p.children.push(a.uuid);cubes.push(a);slots.push({a,w,h,d,color,glow});return a
}
function bar(p,n,x1,y1,x2,y2,z,w,d,col){
 const L=Math.hypot(x2-x1,y2-y1),deg=Math.atan2(y2-y1,x2-x1)*180/Math.PI;
 const q=g(p,n,x1,y1,z,0,0,deg);c(q,'Tramo',x1+L/2,y1,z,L+.1,w,d,col);return q
}
function joya(p,n,x,y,z,m){
 let q=g(p,n,x,y,z,0,0,45);
 for(let [i,f] of [1,.79,.63,.44].entries())c(q,'Bisel',x,y,z-i*.18,m*f,m*f,.48,['oro','sol','cielo','gema'][i],i>1);
 c(q,'Destello',x+.08*m,y+.06*m,z-.76,m*.2,m*.2,.14,'blanco',true)
}
function estrella(p,x,y,z,m){
 c(p,'Luz vertical',x,y,z,.22*m,2*m,.22,'sol',true);c(p,'Luz horizontal',x,y,z-.04,1.35*m,.2*m,.24,'sol',true);
 let a=c(p,'Centro estelar',x,y,z-.18,.49*m,.49*m,.17,'fuego',true);a.rotation[2]=45
}
const raiz=g(null,'raiz',0,0,0),torso=g(raiz,'torso',0,38,0),head=g(torso,'cabeza',0,54,0),hair=g(head,'cabello',0,65,3);
const lados=[[-1,'izq'],[1,'der']];
c(head,'Cuello',0,54,0,6,5,6,'skin');
c(head,'Rostro',0,61,0,12.6,12.4,11.3,'skin');
c(head,'Labio',0,57.1,-5.68,1.48,.21,.13,'labio');
for(let [s,l] of lados){
 let q=g(head,'mirada_'+l,s*3,60.45,-5.75,0,0,8*s);
 c(q,'Pestaña',s*3.12,61.25,-5.76,3.85,.59,.24,'ceja');
 c(q,'Lagrimal',s*3.01,60.46,-5.79,3.18,1.22,.21,'iris',true);
 c(q,'Luz sin pupila',s*3.06,60.49,-5.92,2.49,.96,.12,'blanco',true);
 c(q,'Extremo',s*4.84,61.6,-5.76,.86,.39,.28,'ceja');
 c(q,'Ceja',s*3,62.25,-5.8,3.31,.32,.24,'ceja');
 c(q,'Mejilla',s*4.16,59.19,-5.69,1.45,.19,.1,'rubor');
}
// Cabellera en tres niveles, dos guías sobre los hombros y flequillo en bisel.
c(hair,'Casquete',0,66.25,.38,13.9,3.6,12.85,'perla');
c(hair,'Volumen posterior',0,61.8,5.62,14.3,10.7,3.5,'plata');
for(let [s,l] of lados){
 c(hair,'Sien',s*6.59,61.85,-.39,1.99,9.32,10.54,'plata');
 for(let j=0;j<3;j++){
 let b=g(hair,'fleco_'+l+j,s*(1.2+j*2),65,-6,0,0,s*(14+j*9));
 c(b,'Flequillo',s*(2+j*2),63.65-j*.89,-6.2-j*.13,2.64,3.5,.95,['seda','perla','plata'][j])
 }
 let p=g(hair,'mechon_'+l,s*5.92,62.74,-5,0,0,s*3);
 for(let [j,x] of [5.97,5.79,5.02,4.6,5.1].entries()){
 c(p,'Rizo',s*x,60-j*4.11,-5.87-j*.29,1.68,4.66,1.7,['plata','perla','plata','nacar','lila'][j])
 }
}
for(let j=-3;j<=3;j++){
 let u=Math.abs(j),x=j*2.22,seg=hair,y=66-u*.7;
 for(let t=0;t<3;t++){
 let h=12.46-u*1.12;
 seg=g(seg,'melena_'+(j+3)+'_'+t,x,y,7,0,0,0);
 c(seg,'Cascada',x*(1+.2*t),y-h/2,7.59-u*.66+t*.66,3.38,h+.44,2.66,['plata','lila','violeta'][t]);
 c(seg,'Veta',x*(1+.2*t)+.5,y-h*.38,8.94-u*.66+t*.66,.92,h*.68,.34,['perla','nacar','sombra'][t]);
 y-=h;
 }
}
// Diadema ceremonial con dos cuernos de oro y zafiro en el centro.
const crown=g(head,'corona',0,65,0);
for(let [s,l] of lados){
 c(crown,'Aro',s*7.49,65.27,0,.86,1.32,13.15,'oro');
 bar(crown,'arco_'+l,s*.44,66.01,s*7.7,65,-6.76,1.43,1.18,'sol');
 for(let i=0;i<3;i++)c(crown,'Aleta',s*(7.48+i*.62),66.15+1.33*i,-4.44,1.08-i*.21,2.12,1.71-i*.24,i==0?'oro':'sol');
 c(crown,'Púa',s*8.96,69.23,-4.44,.44,2.04,.98,'sol')
}
c(crown,'Tiara trasera',0,65.3,7.1,15.7,1.31,1.2,'oro');
c(crown,'Aguja',0,68.94,-6.88,.64,6.12,.81,'sol');
c(crown,'Escalón real',0,68.1,-6.89,2.68,2.12,1.03,'oro');c(crown,'Pináculo',0,69.69,-6.9,1.5,1.72,.92,'sol');
joya(crown,'gema_corona',0,65.55,-7.39,3.68);
c(torso,'Corselete',0,45.55,0,9.9,14.7,7.3,'noche');
c(torso,'Placa blanca',0,50,0,13.55,6.24,8.14,'perla');
c(torso,'Peto de medianoche',0,49.37,-3.8,10.65,5.32,1.88,'indigo');
c(torso,'Cuello de oro',0,52.19,-4,11,1.07,1.67,'sol');
c(torso,'Filo central',0,45.31,-3.78,.55,8.1,.51,'oro');
c(torso,'Faja',0,41.22,0,10.66,1.31,7.87,'oro');
estrella(torso,0,49.9,-4.92,2.35);
c(torso,'Cintura',0,38.95,0,11.95,2.75,8.72,'indigo');
joya(torso,'gema_cinto',0,39.95,-4.83,3.38);
const skirt=g(raiz,'faldones',0,38,0);
for(let [s,l] of lados){
 let pierna=g(raiz,'pierna_'+l,s*3,36,0,s>0?-12:0,0,0);
 c(pierna,'Muslo',s*3,27.55,0,4.5,17.55,4.81,'skin');
 let lower=g(pierna,'rodilla_'+l,s*3,19,0,s>0?-12:0);
 c(lower,'Pantorrilla',s*3,11.49,0,3.88,15.4,4.21,'skin');
 let pie=g(lower,'pie_'+l,s*3,4.5,0);
 c(pie,'Calzado',s*3,1.85,-.66,4.3,3.7,6.12,'plata');
 c(pie,'Greba',s*3,5,0,4.31,5.25,4.78,'indigo');
 for(let y of [2.96,6.32])c(pie,'Aro de greba',s*3,y,0,4.64,.79,5.11,'sol');
 c(pie,'Empeine',s*3,4.65,-2.48,.94,3.75,.41,'oro');
 // Pequeña asimetría de descanso en las piernas; las plantas se ajustan al suelo al exportar.
}
// Faldones trapezoidales compuestos de paños que se solapan.
for(let j=0;j<12;j++){
 let ang=j*30,back=j==6,mid=j==0||back,night=j%2==1,len=mid?31:night?28+(j>2&&j<10?3:0):33;
 let eje=g(skirt,'pano_'+String(j).padStart(2,'0'),0,38,0,0,ang,0);
 let p=g(eje,'caida_'+j,0,38,-5.1,mid?10:night?14:18);
 for(let t=0;t<4;t++){
 let w=mid?5.66:3.77+t*1.35;
 c(p,'Brocado',0,38-(t+.5)*len/4,-5.1-t*.13,w,len/4+.16,1,night?'noche':mid?'seda':'plata');
 for(let s of [-1,1])c(p,'Galón',s*(w/2-.25),38-(t+.5)*len/4,-5.73-t*.13,.41,len/4+.14,.34,night?'oro':'sol');
 if(night)estrella(p,t%2==0?-.58:1.01,38-(t+.5)*len/4,-6.15-t*.13,t==2?1.66:.53)
 }
 c(p,'Dobladillo',0,38-len,-5.59,mid?5.64:7.84,1.05,1.13,'oro');
 if(mid){
 estrella(p,0,18.35,-6.32,2.46);
 for(let i=0;i<3;i++)c(p,'Punta',0,37.35-len-i*.68,-5.58,4.46-1.42*i,.73,1.12,i==2?'sol':'oro');
 c(p,'Sobrepaño',0,33.69,-6.21,3.39,7.54,.54,'perla');
 c(p,'Canto',0,29.83,-6.27,3.48,.79,.62,'sol')
 }
}
// Cintas sueltas en la espalda
for(let [s,l] of lados)for(let j=0;j<2;j++){
 let x=s*5.3,y=37.6,z=4.6+j*2.2;
 let q=g(skirt,'cinta_'+l+j,x,y,z,-9-6*j,0,s*(28+j*12));
 for(let t=0;t<3;t++){
  q=g(q,'lazo_'+l+j+'_'+t,x,y-t*9,z,0,0,t==1?s*16:t==2?-s*23:0);
  c(q,'Velo',x,y-4.5-t*9,z,3.14,9.16,.64,['perla','nacar','orla'][t]);
  if(t==2)for(let k of [-1,1]){
    c(q,'Meandro',x,y-26.38,z+.37*k,3.19,.66,.22,'sol');
    c(q,'Meandro',x+s*1.28,y-24.97,z+.37*k,.61,2.35,.22,'sol');
    c(q,'Meandro',x+s*.39,y-23.87,z+.37*k,1.98,.56,.22,'sol')
  }
 }
}
for(let [s,l] of lados){
 let der=s>0,x=8.57*s,pend=der?33:23,bend=der?46:14;
 let b=g(torso,'brazo_'+l,x,51.55,0,0,0,s*pend);
 c(b,'Brazo',x,46.62,0,4.41,10.75,4.61,'luz');
 for(let j=0;j<2;j++){
 let w=7.55-j*.62,py=50.32+j*2.52;
 c(b,'Hombrera',x,py,0,w,2.66,7.31-j*.42,j?'perla':'indigo');
 c(b,'Filigrana',x,py+1.06,0,w+.35,.71,7.61-j*.42,'sol');
 c(b,'Borde',x+w*s*.45,py,-.02,.73,2.55,7.48-j*.42,'oro')
 }
 let f=g(b,'codo_'+l,x,41.56,0,bend);
 c(f,'Antebrazo',x,36.91,0,4.15,9.85,4.45,'luz');
 c(f,'Brazal',x,35.57,0,5,6.34,5.06,'indigo');
 for(let y of [32.62,38.46])c(f,'Pulsera',x,y,0,5.39,.88,5.39,'sol');
 for(let k of [-1,1])c(f,'Cantonera',x+2.23*k,35.57,-2.5,.55,5.3,.51,'oro');
 c(f,'Greca',x-.5*s,35.41,-2.6,.55,3.56,.31,'sol');
 c(f,'Greca',x+.51*s,33.82,-2.6,2.2,.55,.31,'sol');
 let wrist=g(f,'muneca_'+l,x,31.96,0,der?-bend:0);
 let hand=g(wrist,'mano_'+l,x,31.96,0,0,0,der?-pend:6);
 c(hand,'Palma',x,30.27,0,3.86,3.76,3.97,'luz');
 c(hand,'Pulgar',x-s*1.52,30.58,-1.96,1.64,2.24,1.67,'skin');
 if(!der){c(hand,'Dedos',x,27.89,.18,3.61,1.49,3.14,'skin');continue}
 let weapon=g(hand,'arma',x,30.47,0,0,0,12);
 c(weapon,'Empuñadura',x,30.47,-.59,1.26,11,1.52,'indigo');
 for(let a of [-1,1]){
 let q=g(weapon,a>0?'pala_alta':'pala_baja',x,30.47+4*a,0);
 let X=[0,1.55,3.08,4.07,4.19,3.72,2.81,1.65,.25,-1.42,-3.36,-5.5];
 for(let j=0;j<X.length;j++){
 let y=30.47+(4.38+j*1.19)*a,w=j>=9?1.29:2.24;
 c(q,'Filo astral',x+X[j],y,-.54,w+1.06,1.41,1.65,'oro');
 if(j<10)for(let k of [-1,1])c(q,'Nácar lunar',x+X[j]-.26,y,-.54+k*.88,w-.18,1.24,.22,'perla');
 c(q,'Lumbre',x+X[j]+w*.5+.27,y,-.55,.45,1.42,1.84,'sol',true)
 }
 c(q,'Culata',x-6.7,30.47+17.56*a,-.54,2.3,.66,.89,'sol')
 }
 c(weapon,'Cuerda',x-7.1,30.47,-.54,.17,35.1,.17,'fuego',true);
 joya(weapon,'zafiro_arco',x,30.47,-2.69,3.13)
}
// La hoz de luz ocupa una sola articulación rigidamente separada de la cabeza.
const halo=g(torso,'halo',-3.5,58,12);
for(let t=-13;t<=13;t++){
 let outer=Math.sqrt(14*14-t*t),inner=Math.sqrt(14.3**2-t*t)-4.65;
 let a=-5.1-outer,b=-5.1-inner;
 c(halo,'Luna de oro',(a+b)/2,58+t,12,b-a,1,1.86,'miel',true);
 for(let s of [-1,1])c(halo,'Luz de la luna',(a+b)/2,58+t,12+s*.98,(b-a)*.55,1,.32,'fuego',true)
}
for(let s of [-1,1])c(halo,'Cuerno lunar',-6.36,58+s*13.75,12,5.39,.5,1.21,'sol',true);
// Una pluma es un hueso con tres escalones y una nervadura.
for(let [s,l] of lados){
 const wing=g(torso,'ala_1_'+l,s*5,48.9,4.16);
 let tip=g(wing,'carpo_'+l,s*26,57,5.74);
 for(let layer=0;layer<3;layer++){
 let row=g(tip,'fila_'+l+'_'+layer,s*25,55,6);
 for(let j=0;j<8;j++){
 let x=11.3+j*2.5,y=49.6+1.19*j+.24*layer,ang=11+3.74*j+layer*(5.4+1.18*j),L=(18+3.49338*j)*[1,.78,.49][layer],w=5.7-layer*.14;
 let z=7.85-j*.32-layer*1.84;
 let feather=g(row,'pluma_'+l+'_'+layer+'_'+j,s*x,y,z,0,0,s*ang);
 for(let t=0;t<3;t++){
 let width=w*[1,.78,.48][t],h=L*[.57,.27,.16][t];
 let start=L*[0,.57,.84][t];
 c(feather,'Vexilo',s*(x+.27*t),y-start-h/2,z,width,h+.08,1.41,
 [['nacar','lila','sombra'],['plata','nacar','lila'],['perla','plata','nacar']][layer][t]);
 }
 for(let side of [-1,1])c(feather,'Raquis',s*(x+w*.27),y-L*.32,z+side*.74,.72,L*.64,.19,['lila','plata','seda'][layer]);
 }
 }
 for(let j=0;j<2;j++){
 const a=j?19.3:5.1,b=j?27.8:19.3,y0=j?51.8:48.8,y1=j?58.3:51.8;
 let q=bar(wing,'nervio_'+l+j,s*a,y0,s*b,y1,3.6,2.56,5.25,'oro');
 c(q,'Aplique',s*a+Math.hypot(b-a,y1-y0)/2,y0+.74,.87,Math.hypot(b-a,y1-y0),.63,.39,'sol');
 }
 let brooch=g(wing,'broche_'+l,s*27.3,56.77,3.53,0,0,-s*21);
 c(brooch,'Base de oro',s*27.3,56.77,3.7,5.64,7.82,7.5,'oro');
 for(let k of [-1,1]){
 let z=3.7+3.77*k;
 c(brooch,'Esmalte',s*27.3,56.77,z,3.95,6.31,.4,'indigo');
 c(brooch,'Voluta',s*26.55,56.14,z+k*.28,1,3.92,.34,'sol');
 c(brooch,'Voluta',s*27.66,54.69,z+k*.28,2.9,.83,.34,'sol');
 }
 c(brooch,'Remate',s*29.19,60.38,3.7,9.03,1.82,8.15,'sol');
 for(let i of [2,3])g(torso,'ala_'+i+'_'+l,s*5,48.9-4*(i-1),4.16).visibility=false;
}
function rot(pt,o){
 let [x,y,z]=pt.map((v,i)=>v-o.origin[i]);
 const [a,b,c]=o.rotation.map(t=>t*Math.PI/180),C=Math.cos,S=Math.sin;
 [y,z]=[y*C(a)-z*S(a),y*S(a)+z*C(a)];[x,z]=[x*C(b)+z*S(b),-x*S(b)+z*C(b)];[x,y]=[x*C(c)-y*S(c),x*S(c)+y*C(c)];
 return [x,y,z].map((v,i)=>v+o.origin[i])
}
const map=new Map(cubes.map(c=>[c.uuid,c])),tree=[],bound={};
function envelope(q,stack=[],points=[]){
 let pts=[],direct=0;
 for(let a of q.children)if(typeof a=='string'){
 let box=map.get(a);direct++;
 for(let j=0;j<8;j++){
 let point=[0,1,2].map(i=>(j>>i&1?box.to:box.from)[i]);
 for(let tr of [box,q,...stack])point=rot(point,tr);
 pts.push(point)
 }
 }else envelope(a,[q,...stack],pts);
 if(points)points.push(...pts);
 if(pts.length)bound[q.name]=[Math.min,Math.max].map(fn=>[0,1,2].map(i=>r(fn(...pts.map(p=>p[i])))));
 tree.push({nombre:q.name,padre:stack[0]?.name??null,pivote:q.origin,rotacion:q.rotation,cubos:direct,visible:q.visibility});
}
envelope(raiz);
for(let n of ['raiz','ala_1_izq','ala_1_der','arma','cabeza','faldones','pie_izq','pie_der','halo'])console.log(n,bound[n]);
const W=512,buf=Buffer.alloc(W*W*4),emi=Buffer.alloc(buf.length),used=new Set();
let cursor=1,row=1,H=0;
const entries=slots.map(e=>{
 let [a,b,t]=[e.w,e.h,e.d].map(v=>Math.max(1,Math.ceil(v*1.13)));
 return {...e,U:a,B:b,T:t,dx:2*a+2*t,dy:b+t}
}).sort((a,b)=>b.dy-a.dy||b.dx-a.dx);
for(const {a,U:u,B:b,T:t,dx,dy,color,glow} of entries){
 if(cursor+dx>=W){cursor=1;row+=H+1;H=0}
 let X=cursor,Y=row;cursor+=dx+1;H=Math.max(H,dy);
 if(Y+dy>=W)throw Error('UV lleno '+Y);
 for(let [face,[x,y,w,h]] of Object.entries({east:[0,t,t,b],north:[t,t,u,b],west:[t+u,t,t,b],south:[2*t+u,t,u,b],up:[t,0,u,t],down:[t+u,0,u,t]})){
 x+=X;y+=Y;
 a.faces[face]={uv:[x,y,x+w,y+h],texture:0};
 for(let v=0;v<h;v++)for(let j=0;j<w;j++){
 let pos=4*((y+v)*W+x+j),salt=((X+j)*31+(v+Y)*7+v*j*3)%23,rgb0=rgb[color];
 let lum=salt<=3?-4:salt>=20?4:0;
 if(w>2&&h>2)lum+=v==0?11:v==h-1?-10:j==0?5:j==w-1?-5:0;
 if(['sol','oro','miel'].includes(color)&&(v+j)%7==0)lum+=16;
 if(['noche','indigo'].includes(color)&&w*h>40&&salt==8&&(j+v)%3==0)rgb0='AD95DB';
 if(['perla','plata','lila','violeta'].includes(color)&&j%4==1)lum+=5;
 // Acabado por material con luz en el canto y costuras de los paños.
 if(['oro','sol','miel','bronce'].includes(color))lum+=Math.round(12*Math.cos(5*(j+v*.48)/w))+(v===0?9:-2);
 if(['plata','lila','violeta','perla','nacar','seda'].includes(color))lum+=Math.round(7-16*v/h)+((j+X)%4===0?4:0);
 if(['noche','indigo'].includes(color)&&w>3&&h>4){
   if((j===1||j===w-2)&&v%3===1)rgb0='635697';
   if(salt===13&&v%3===0)rgb0='DDC894';
 }
 if(['gema','cielo','iris'].includes(color))lum+=j+v<w?17:-12;
 if(color==='skin'||color==='luz')lum+=Math.round(5-10*v/h);
 let col=rgb0.match(/../g).map(f=>Math.min(255,Math.max(0,parseInt(f,16)+lum)));
 used.add('#'+Buffer.from(col).toString('hex').toUpperCase());buf.set([...col,255],pos);
 if(glow||rgb0==='DDC894'){
   let gain=rgb0==='DDC894'?.24:color==='miel'?.42:color==='sol'?.57:color==='fuego'?.76:.92;
   emi.set([...col.map(n=>Math.round(n*gain)),255],pos);
 }
 }
 }
}
console.log('Atlas',row+H,'cubos',cubes.length,'huesos',groups.length);
function uint(n){let b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b}
function chunk(tag,b){
 let v=Buffer.concat([Buffer.from(tag),b]),crc=-1;for(let u of v){crc^=u;for(let j=0;j<8;j++)crc=(crc>>>1)^((crc&1)?0xedb88320:0)}
 return Buffer.concat([uint(b.length),v,uint(~crc)])
}
function png(data){
 let rows=[];for(let i=0;i<W;i++)rows.push(Buffer.from([0]),data.subarray(i*4*W,(i+1)*4*W));
 return Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([uint(W),uint(W),Buffer.from([8,6,0,0,0])])),chunk('IDAT',z.deflateSync(Buffer.concat(rows),{level:9})),chunk('IEND',Buffer.alloc(0))])
}
let image=png(buf);
fs.writeFileSync(res+'aelyra.png',image);fs.writeFileSync(res+'aelyra_brillo.png',png(emi));
const model={meta:{format_version:'4.10',model_format:'free',box_uv:false},name:'Aelyra · Diosa lunar · I',resolution:{width:W,height:W},elements:cubes,outliner:[raiz],animations:[],textures:[{name:'aelyra.png',id:'0',uuid:uid(),mode:'bitmap',internal:true,width:W,height:W,uv_width:W,uv_height:W,source:'data:image/png;base64,'+image.toString('base64')}]};
require('./movimiento.cjs')(model,groups,uid);
fs.writeFileSync('Aelyra.bbmodel',JSON.stringify(model));
const save=(p,obj)=>fs.writeFileSync(p,JSON.stringify(obj,null,2)+'\n');
save('medidas.json',{unidades_por_bloque:16,cubos:cubes.length,grupos:groups.length,limites:bound});
const gr=groups.map(a=>tree.find(b=>b.nombre==a.name));
save('articulaciones.json',gr);
fs.writeFileSync('pivotes.csv','articulacion,padre,x,y,z,rx,ry,rz,cubos_directos,visible\n'+gr.map(q=>[q.nombre,q.padre,...q.pivote,...q.rotacion,q.cubos,q.visible].join(',')).join('\n')+'\n');
const base='eb0d9a7abc20fcd723297a10c2e86fd93d4038b0';
const meta={tamano:[W,W],tipo:'definitiva'};
let edge=Buffer.alloc(W*W*4);
for(let y=0;y<W;y++)for(let x=0;x<W;x++){
 let t=y/(W-1),u=x/(W-1),d=Math.abs(u-.5);
 let ridge=Math.exp(-(((1-t)*9)**2)),wave=Math.cos(u*Math.PI*18)**12;
 let star=wave*Math.exp(-Math.abs(t-.76)*14),k=Math.min(1,ridge+star*.75);
 edge.set([Math.round(99+156*k),Math.round(141+110*k),255,Math.round((t**1.5*.63+.37*k)*255*(1-.25*d))],(y*W+x)*4);
}
fs.writeFileSync(res+'aelyra_fx_filo.png',png(edge));
require('./exportar.cjs')(emi);
