// De Blockbench al juego: un JSON por modelo, con caras de UV propio, cubos de medidas fraccionales y pistas lineales a 20 Hz.
//     node arte/aelyra/fases/exportar.cjs
// Sale de los .bbmodel de esta carpeta y de los PNG de emisión que ya están en el mod. No cambia ningún modelo.
const fs = require('fs'), path = require('path');
process.chdir(__dirname);
const R = '../../../src/main/resources/assets/moonlight_cielo/', out = R + 'celestial/', T = R + 'textures/entity/';
fs.mkdirSync(out, {recursive: true});
const pixeles = f => require('child_process').execFileSync('python3', ['-c', "import sys;from PIL import Image;i=Image.open(sys.argv[1]).convert('RGBA');sys.stdout.buffer.write(i.tobytes())", f], {maxBuffer: 1 << 24});
const resta = (a, b) => a.map((v, i) => v - b[i]), ejes = ([x, y, z]) => [-x, -y, z], corto = x => +x.toFixed(5) + 0;
const normal = ([x, y, z], [a, b, c]) => {const n = [y * c - z * b, z * a - x * c, x * b - y * a]; return n.map(v => v / Math.hypot(...n));};
const CARAS = {north: [3, 2, 0, 1], south: [6, 7, 5, 4], east: [7, 3, 1, 5], west: [2, 6, 4, 0], up: [7, 6, 2, 3], down: [1, 0, 4, 5]};

/** Las caras de un cubo: 4 puntos, normal, UV, si se recorre al revés y si brilla. */
function cubo(c, pivote, ancho, emite) {
  if (c.rotation && (c.rotation[0] || c.rotation[1])) throw Error('Se espera giro de cubo solo en Z: ' + c.name);
  const a = (c.rotation ? c.rotation[2] : 0) * Math.PI / 180, C = Math.cos(a), S = Math.sin(a), o = c.origin || [0, 0, 0], filas = [];
  const p = Array.from({length: 8}, (_, i) => {
    const [x, y, z] = resta([0, 1, 2].map(j => (i >> j & 1 ? c.to : c.from)[j]), o);
    return ejes(resta([x * C - y * S, x * S + y * C, z].map((v, k) => v + o[k]), pivote)).map(v => v / 16);
  });
  for (const [lado, idx] of Object.entries(CARAS)) {
    const cara = c.faces[lado];
    if (!cara || cara.texture === null) continue;
    const q = idx.map(i => p[i]);
    let n = normal(resta(q[1], q[0]), resta(q[2], q[0]));
    if (!n.every(Number.isFinite)) continue; // sin superficie
    const adentro = n.reduce((s, x, i) => s + x * (p[idx[0]][i] - p[7 - idx[0]][i]), 0) < 0;
    if (adentro) n = n.map(v => -v);
    const [u, v, r, b] = cara.uv; let luz = 0;
    if (emite) for (let y = Math.floor(v); y < b; y++) for (let x = Math.floor(u); x < r; x++) {const k = (ancho * y + x) * 4; if (emite[k + 3] && emite[k] + emite[k + 1] + emite[k + 2]) luz = 1;}
    filas.push([...q.flat(), ...n, ...[u, v, r, b].map(x => x / ancho), adentro ? 1 : 0, luz].map(corto));
  }
  return filas;
}

function leer(f) {return JSON.parse(fs.readFileSync(f + '.bbmodel'));}
function arbol(m, emite, extra) {
  const cubos = new Map(m.elements.map(c => [c.uuid, c])), huesos = [];
  const baja = (g, padre, o) => {
    const pivote = ejes(resta(g.origin, o)); if (padre < 0) pivote[1] += 24;
    const h = {name: g.name, parent: padre, pivot: pivote.map(corto), rot: ejes(g.rotation).map(corto), visible: g.visibility !== false, faces: []}, id = huesos.push(h) - 1;
    for (const e of g.children) {
      if (typeof e !== 'string') {baja(e, id, g.origin); continue;}
      const c = cubos.get(e); if (!c) throw Error('Cubo repetido o perdido'); cubos.delete(e);
      h.faces.push(...cubo(c, g.origin, m.resolution.width, emite));
      if (extra) extra(h, c, g);
    }
  };
  baja(m.outliner[0], -1, [0, 0, 0]);
  if (cubos.size) throw Error('Cubos huérfanos');
  return huesos;
}
function clips(m, solo) {
  const salen = {};
  for (const a of m.animations) {
    if (solo && !solo.includes(a.name)) continue;
    // Las manos de la escena conjunta necesitan la precisión del exportador de Arte 10.
    const decimales = ['SUPERNOVA','RECONOCIMIENTO','RECONCILIACION','DESPEDIDA','CONVERGENCIA','RESPLANDOR'].includes(a.name) ? 6 : 3;
    const canales = [];
    for (const b of Object.values(a.animators)) for (const [canal, letra] of [['position', 'p'], ['rotation', 'r'], ['scale', 's']]) {
      const claves = b.keyframes.filter(k => k.channel === canal).map(k => {
        if (k.interpolation !== 'linear' || Math.abs(k.time * 20 - Math.round(k.time * 20)) > 1e-3) throw Error('Usar claves lineales a 20 Hz: ' + a.name + ' ' + b.name);
        const {x, y, z} = k.data_points[0]; return [Math.round(k.time * 20), +(+x).toFixed(decimales), +(+y).toFixed(decimales), +(+z).toFixed(decimales)];
      }).sort((x, y) => x[0] - y[0]);
      if (claves.length) canales.push({bone: b.name, ch: letra, keys: claves});
    }
    salen[a.name] = {ticks: Math.round(a.length * 20), loop: a.loop === 'loop', channels: canales};
  }
  return salen;
}
const escribe = (n, d) => {fs.writeFileSync(out + n + '.json', JSON.stringify(d)); console.log(n, d.bones.length, 'grupos', d.bones.reduce((s, b) => s + b.faces.length, 0), 'caras', Object.entries(d.animations).map(([k, v]) => k + ' ' + v.ticks).join(', '));};

for (const [fase, brillo] of [['I', 'aelyra_arco_v43_brillo'], ['II', 'aelyra_dagas_v43_brillo'], ['III', 'aelyra_iii_brillo']]) {
  const m = leer('Aelyra-' + fase);
  escribe('aelyra_' + fase.toLowerCase(), {bones: arbol(m, pixeles(T + brillo + '.png')), animations: clips(m)});
}
{const m = leer('Serafin-Lunar'); escribe('serafin', {bones: arbol(m, pixeles(T + 'serafin_lunar_brillo.png')), animations: clips(m)});}
{const m = leer('Flecha-Lunar'); escribe('flecha', {bones: arbol(m, pixeles(T + 'flecha_lunar_v43_brillo.png')), animations: {}});}

// El reflejo lleva dos mallas sobre los mismos huesos: el agua del modelo y, por dentro, el cuerpo que recibe la skin de cada persona.
// Los brazos delgados miden un píxel menos hacia afuera.
const PIEL = {cabeza: [[0, 0, 0], [32, 0, .5]], cuerpo: [[16, 16, 0], [16, 32, .25]], brazo_der: [[40, 16, 0], [40, 32, .25]], brazo_izq: [[32, 48, 0], [48, 48, .25]], pierna_der: [[0, 16, 0], [0, 32, .25]], pierna_izq: [[16, 48, 0], [0, 48, .25]]};
for (const delgado of [false, true]) {
  const m = leer('Reflejo-Lunar'), engorda = (c, k) => ({...c, from: c.from.map(v => v - k), to: c.to.map(v => v + k)});
  const angosta = c => {
    if (!delgado || !c.name.startsWith('brazo_')) return c;
    const q = structuredClone(c); if (q.from[0] > 0) q.to[0] -= 1; else q.from[0] += 1;
    for (const l of ['north', 'south', 'up', 'down']) q.faces[l].uv[2] -= 1;
    return q;
  };
  for (const c of m.elements) {const q = engorda(angosta(c), /filo|guarda/.test(c.name) ? 0 : c.name === 'rostro' ? .57 : .32); Object.assign(c, q);}
  const base = leer('Reflejo-Lunar'), propios = new Map(base.elements.map(c => [c.uuid, angosta(c)]));
  const huesos = arbol(m, pixeles(T + 'reflejo_lunar_brillo.png'), (h, c, g) => {
    if (/filo|guarda/.test(c.name) || !PIEL[g.name]) return;
    const q = propios.get(c.uuid), [w, a, d] = resta(q.to, q.from);
    h.skin = [];
    for (const [u, v, k] of PIEL[g.name]) {
      const uv = {up: [u + d, v, u + d + w, v + d], down: [u + d + w, v, u + d + 2 * w, v + d], east: [u, v + d, u + d, v + d + a], north: [u + d, v + d, u + d + w, v + d + a], west: [u + d + w, v + d, u + 2 * d + w, v + d + a], south: [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + a]};
      const e = engorda(q, k); e.faces = Object.fromEntries(Object.entries(uv).map(([l, r]) => [l, {uv: r, texture: 0}]));
      h.skin.push(...cubo(e, g.origin, 64, null));
    }
  });
  // La espada va en un hueso propio, para que se dibuje entera aunque el agua sea translúcida.
  const brazo = huesos.findIndex(h => h.name === 'brazo_der'), armas = m.elements.filter(c => /filo|guarda/.test(c.name)).length * 6;
  huesos.push({name: 'espada', parent: brazo, pivot: [0, 0, 0], rot: [0, 0, 0], visible: true, faces: huesos[brazo].faces.splice(-armas)});
  escribe('reflejo' + (delgado ? '_delgado' : ''), {bones: huesos, animations: clips(m)});
}
