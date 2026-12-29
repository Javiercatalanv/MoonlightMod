// Valores de autor en ejes de Blockbench (+Y arriba). Una sola fuente para el editor y el cliente.
const fs=require('fs');
const acciones=fs.readFileSync('../../src/main/java/moonlight/cielo/logica/celestial/Accion.java','utf8');
const conf=Object.fromEntries([...acciones.matchAll(/(\w+)\(\d+, (\d+), (\d+), (\d+)\)/g)].map(([_,n,...d])=>[n,d.map(Number)]));
const red=x=>+x.toFixed(4);
const mezcla=(a,b,t)=>a+(b-a)*t;
function curva(t,p){
 for(let i=1;i<p.length;i++)if(t<=p[i][0]){
  let [a,x]=p[i-1],[b,y]=p[i],u=Math.max(0,(t-a)/(b-a));
  return mezcla(x,y,u*u*(3-2*u));
 }
 return p.at(-1)[1];
}
module.exports=function(model,groups,uid){
 let bones=new Map(groups.map(g=>[g.name,g.uuid]));
 for(const name of ['REPOSO','APARICION','TAJO_CRECIENTE','CAMBIO_FASE','CAIDA']){
  let [av,ej,rec]=conf[name],idle=name==='REPOSO',slash=name==='TAJO_CRECIENTE',phase=name==='CAMBIO_FASE',fall=name==='CAIDA';
  let end=idle?100:av+ej+rec;
  let anim={uuid:uid(),name,loop:idle?'loop':'once',override:false,length:end/20,snapping:20,animators:{}};
  model.animations.push(anim);
  let tracks={};
  for(let t=0;t<=end;t++){
   if(t%2&&!(slash&&t>=av-3&&t<=av+ej+3)&&t!==end)continue;
   function key(b,channel,x,y,z){
    if(!bones.has(b))throw Error(b);
    let v=channel==='rotation'?[-x,-y,z]:[-x,y,z];
    (tracks[b+':'+channel]??=[]).push([t,...v.map(red)]);
   }
   const R=(b,...v)=>key(b,'rotation',...v),P=(b,...v)=>key(b,'position',...v);
   let u=t/end, tau=2*Math.PI, sin=Math.sin;
   // Descenso amortiguado. Las muñecas y el extremo de cada pluma siguen al hombro.
   if(name==='APARICION'){
    const pulso=(d=0)=>curva(t-d,[[0,0],[10,.08],[26,1],[35,.7],[49,0]]);
    const cierre=(d=0)=>1-curva(t-d,[[0,0],[9,.07],[26,1]]);
    let c=cierre(),f=pulso(),b=curva(t,[[0,0],[19,.3],[32,1],[46,-.24],[60,0]]);
    let y=curva(t,[[0,13],[9,12],[25,4.4],[33,-1.9],[46,1.1],[60,0]]);
    P('raiz',0,3.6+y,0);
    R('torso',-7*c+4*f-4*b,-11*c,0);
    R('cabeza',-15*c+9*f-3*b,9*c,1.5*c);
    R('halo',0,0,-32*c+9*f-2*b);
    P('halo',0,4*c+2*f,0);
    R('arma',-8*c+8*f,14*c-13*f,9*c-18*f);
    R('cabello',-5*c-9*pulso(5),2*c,0);
    R('faldones',0,7*c-5*pulso(6),0);
    for(const [l,q] of [['der',1],['izq',-1]]){
     const der=q===1;
     R('ala_1_'+l,5*c-4*f,q*(-47*c-10*f),q*(-28*c+22*f-5*b));
     R('carpo_'+l,0,q*(-12*cierre(2)),q*(-8*cierre(3)+9*pulso(3)));
     R('brazo_'+l,10*c+(der?13:21)*f,q*4*c,q*(7*c+(der?23:55)*pulso(2)));
     R('codo_'+l,(-12*c-13*pulso(4)),0,0);
     R('mano_'+l,5*pulso(6),0,-q*9*pulso(5));
     R('pierna_'+l,(der?-9:5)*c+q*3*f,0,0);
     R('rodilla_'+l,(der?13:5)*c,0,0);
     R('mechon_'+l,-6*pulso(4),0,q*5*pulso(7));
     for(let j=0;j<3;j++)for(let k=0;k<8;k++){
      let d=j+k*.55;
      R('pluma_'+l+'_'+j+'_'+k,0,0,q*(-4*cierre(d)+7*pulso(d+1)));
     }
     for(let j=0;j<2;j++)for(let k=0;k<3;k++){
      let a=pulso(3+j+2*k);
      R('lazo_'+l+j+'_'+k,-9*a,0,q*11*a);
     }
    }
    for(let j=0;j<7;j++)for(let k=0;k<3;k++){
     let a=pulso(2+k*2+Math.abs(3-j));
     R('melena_'+j+'_'+k,-6*a,0,(j-3)*1.6*a);
    }
    for(let j=0;j<12;j++)R('caida_'+j,5*pulso(5+Math.abs(6-j)*.65),0,0);
    continue;
   }
   // Anticipación, barrido y salida. En t=av el arma aún está en alto.
   let cargar=d=>slash?curva(t-d,[[0,0],[av*.7,.84],[av,1],[av+ej*.78,0]]):0;
   let cortar=d=>slash?curva(t-d,[[av,0],[av+ej*.82,1],[av+ej+rec*.2,.85],[end,0]]):0;
   let abrir=d=>phase?curva(t-d,[[0,0],[end*.19,-.16],[end*.55,1],[end*.7,.92],[end,0]]):0;
   let caer=d=>fall?curva(t-d,[[0,0],[end*.27,.15],[end*.76,.91],[end,1]]):0;
   let cola=(d)=>1-(fall?0:curva(t,[[end-d-2,0],[end,1]]));
   let onda=d=>idle?sin(tau*u-d)-sin(-d):0;
   let a=cargar(0),b=cortar(0),f=abrir(0),h=caer(0);
   let pulse=phase?curva(u,[[0,0],[.42,0],[.59,1],[.89,0]]):0;
   let elev=idle?1.32*onda(0):slash?2.5*a-1.75*b:phase?5*f+1.5*pulse:curva(u,[[0,0],[.2,1],[.54,-.65],[.82,-3],[1,-3.55]]);
   P('raiz',0,3.6+elev,-2.7*b);
   R('torso',5*a-12*b+5*f-14*h+.65*onda(0),-31*a+32*b,3*a-5*b+2*h);
   R('cabeza',-4*a+7*b+7*f-20*h+.9*onda(.4),23*a-25*b,-3*a+4*b-6*h);
   // La luna compensa parcialmente la inclinación y se apaga en la capa emisiva.
   P('halo',-1.6*onda(.2)-2*f,1.12*onda(.95)+3.2*f-4*h,1.7*a+2*b+4*h);
   R('halo',3*b+6*h,10*a-12*b,2.6*onda(.5)+8*f-23*h);
   R('cabello',-4*a+6*b-7*f+10*h+.7*onda(.9),3*a-3*b,0);
   R('faldones',0,-9*cargar(3)+12*cortar(3)*cola(4),.5*onda(0));
   R('arma',-14*a+24*b+6*f-6*h,-21*a+15*b,16*a-49*b+10*f+9*h);
   for(let [s,l] of [[1,'der'],[-1,'izq']]){
    let right=s===1;
    R('brazo_'+l,(right?67:12)*a+(right?33:-18)*b+13*f-6*h,
     (right?-15:14)*a+(right?38:-12)*b,s*((right?49:14)*a+(right?-37:18)*b+(right?85:95)*f-(right?13:16)*h+1.4*onda(.3)));
    R('codo_'+l,(right?-27:9)*a+(right?-28:6)*b-(right?36:8)*f-(right?11:6)*h,0,0);
    R('muneca_'+l,(right?21:0)*a+(right?25:0)*b+(right?35:0)*f+(right?12:0)*h,0,0);
    R('mano_'+l,4*a-6*b+6*f-8*h,0,s*(5*a-7*b-7*f-5*h));
    R('pierna_'+l,(right?-7:3)*a+(right?4:-3)*b-3*f+(right?12:0)*h+s*.7*onda(.6),0,0);
    R('rodilla_'+l,right?(-5*a-3*f+12*h):0,0,0);
    R('ala_1_'+l,-4*a+6*b,s*(-12*a+9*b-7*f-20*h+1.1*onda(.35)),s*(9*a-11*b+24*f-24*h+1.65*onda(.15)));
    R('carpo_'+l,0,0,s*(3*cargar(2)-4*cortar(2)*cola(2)+7*abrir(2)*cola(2)-5*caer(1)+.75*onda(.55)));
    for(let j=0;j<3;j++)for(let k=0;k<8;k++){
     let d=1+j*.65+k*.29;
     R('pluma_'+l+'_'+j+'_'+k,0,0,s*(.95*onda(.75+d*.27)+(3*cargar(d)-5*cortar(d)+6*abrir(d))*cola(5)-6*caer(d)));
    }
    R('mechon_'+l,1.1*onda(.6)+4*b+6*f-6*h,0,s*(1.6*onda(.9)+5*f+3*b));
    for(let j=0;j<2;j++)for(let k=0;k<3;k++){
     let d=k*1.6+1+j;
     R('lazo_'+l+j+'_'+k,-1.6*onda(d*.29)-5*f,0,s*(2.6*onda(d*.4)+(8*abrir(d)+4*cortar(d))*cola(6)-4*h));
    }
   }
   for(let j=0;j<7;j++)for(let k=0;k<3;k++){
    let d=1+k*1.9+Math.abs(3-j)*.5;
    R('melena_'+j+'_'+k,-1.1*onda(.26*d)-(3*cargar(d)+4*abrir(d))*cola(7)-3*h,0,(j-3)*1.3*f+1.7*onda(.26*d)+(-5*cargar(d)+7*cortar(d))*cola(7));
   }
   for(let j=0;j<12;j++){
    let d=1+Math.abs(6-j)*.51;
    R('caida_'+j,.73*onda(d*.41)+(5.4*abrir(d)+1.55*cortar(d))*cola(5)-.7*h,0,0);
   }
  }
  for(let [id,keys] of Object.entries(tracks)){
   let [n,channel]=id.split(':');
   if(keys.every(row=>row.slice(1).every(x=>x===0)))continue;
   let bone=anim.animators[bones.get(n)]??={name:n,type:'bone',keyframes:[]};
   keys.forEach(([t,x,y,z],i)=>{
    if(i&&i+1<keys.length&&keys[i-1].slice(1).every((v,j)=>v===keys[i][j+1]&&v===keys[i+1][j+1]))return;
    bone.keyframes.push({uuid:uid(),channel,time:t/20,interpolation:'linear',data_points:[{x,y,z}]});
   });
  }
 }
};
