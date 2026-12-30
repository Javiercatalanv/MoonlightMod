// El desenlace visto con los números del juego: que los clips duren lo que dice `UltimaOrden` y que las manos de los dos se junten.
const fs = require('fs'), assert = require('assert/strict'), R = __dirname + '/../../../src/main/';
const lee = n => JSON.parse(fs.readFileSync(R + 'resources/assets/moonlight_cielo/celestial/' + n + '.json'));
const java = n => fs.readFileSync(R + 'java/moonlight/cielo/' + n + '.java', 'utf8');
const orden = java('logica/celestial/UltimaOrden'), rey = java('cliente/celestial/DibujoRey'), accion = java('logica/celestial/Accion');
const de = (n, donde = orden) => {const m = donde.match(new RegExp('\\b' + n + ' = (-?[\\d.]+)')); assert(m, n); return +m[1];};
const V = lee('vaelkor'), A = lee('aelyra_iii'), C = lee('caballero_10');
const dura = (m, n, t) => assert.equal(m.animations[n].ticks, t, n);
const ataque = n => accion.match(new RegExp('\\b' + n + '\\((\\d+), (\\d+), (\\d+), (\\d+)')).slice(1).map(Number);
dura(V, 'ARISE', 110); dura(V, 'PROTECCION', 120); dura(V, 'RECONCILIACION', de('PROMESA') - 1); dura(V, 'DESCANSO', de('DESPEDIDA'));
dura(A, 'RECONCILIACION', de('PROMESA') - 1); dura(A, 'CAIDA', ataque('CAIDA')[1]); dura(A, 'RECONOCIMIENTO', ataque('RECONOCIMIENTO')[1]);
dura(A, 'SUPERNOVA', ataque('SUPERNOVA').slice(1).reduce((a, b) => a + b));
dura(C, 'FORMACION', 46); dura(C, 'BLOQUEO', 30); assert(de('EQUIPA') + C.animations.REVERENCIA.ticks <= de('ORDEN'));
assert(de('ORDEN') + C.animations.DESPEDIDA.ticks <= de('EQUILIBRIO'));

const g = Math.PI / 180, por = (a, b) => a.map((_, k) => {const i = k >> 2, j = k & 3; return [0, 1, 2, 3].reduce((s, e) => s + a[i * 4 + e] * b[e * 4 + j], 0);});
const mueve = (x, y, z) => [1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z, 0, 0, 0, 1];
const rx = a => {const c = Math.cos(a), s = Math.sin(a); return [1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0, 0, 0, 0, 1];};
const ry = a => {const c = Math.cos(a), s = Math.sin(a); return [c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0, 0, 0, 0, 1];};
const rz = a => {const c = Math.cos(a), s = Math.sin(a); return [c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1];};
const crece = (x, y, z) => [x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0, 0, 0, 0, 1];
const en = (k, t) => {let i = k.findIndex(q => q[0] >= t); if (i < 0) return k.at(-1).slice(1); if (!i) return k[0].slice(1); const a = k[i - 1], b = k[i], u = (t - a[0]) / (b[0] - a[0]); return [1, 2, 3].map(e => a[e] + (b[e] - a[e]) * u);};
function donde(m, clip, t, hueso) {
  const listos = [];
  for (const [n, b] of m.bones.entries()) {
    const v = {p: [0, 0, 0], r: [0, 0, 0], s: [1, 1, 1]};
    for (const c of m.animations[clip].channels) if (c.bone === b.name) v[c.ch] = en(c.keys, t);
    let q = b.parent < 0 ? mueve(0, 0, 0) : listos[b.parent];
    for (const x of [mueve((b.pivot[0] + v.p[0]) / 16, (b.pivot[1] - v.p[1]) / 16, (b.pivot[2] + v.p[2]) / 16), rz((b.rot[2] + v.r[2]) * g), ry((b.rot[1] + v.r[1]) * g), rx((b.rot[0] + v.r[0]) * g), crece(...v.s)]) q = por(q, x);
    listos[n] = q;
    if (b.name === hueso) return q;
  }
}
const mundo = (q, x, z, giro, s) => {const m = por(por(por(mueve(x, 0, z), ry(giro * g)), crece(-s, -s, s)), por(mueve(0, -1.5, 0), q)); return [m[3], m[7], m[11]];};
const escala = +rey.match(/REY = ([\d.]+)F/)[1];
// Donde el estudio de ChatGPT dice que se encuentran la mano izquierda del rey y la derecha de Aelyra (en su archivo, X e Y van al revés).
const PUNTO = [-0.58125, 2.13125, -4.45625];
/** A qué distancia de ese punto queda la esquina más cercana de ese modelo. */
function cerca(m, t, x, z, giro, s) {
  let mejor = 9;
  for (const b of m.bones) {
    if (!b.faces.length) continue;
    const q = donde(m, 'RECONCILIACION', t, b.name);
    for (const f of b.faces) for (let v = 0; v < 4; v++) {
      const p = mundo(por(q, mueve(f[v * 3], f[v * 3 + 1], f[v * 3 + 2])), x, z, giro, s);
      mejor = Math.min(mejor, Math.hypot(...p.map((w, i) => w - PUNTO[i])));
    }
  }
  return mejor;
}
let peor = 0;
for (const t of [de('CONTACTO_MANOS'), 143, 150]) peor = Math.max(peor, cerca(V, t, 0, 0, 0, escala), cerca(A, t, de('JUNTOS_X'), de('JUNTOS'), 180, 1));
assert(peor < .25, 'las manos no se juntan: ' + peor);
assert(cerca(V, 40, 0, 0, 0, escala) > 1, 'el rey llega antes de tiempo');
console.log('Duraciones y contacto del desenlace, bien. Las dos manos quedan a menos de', peor.toFixed(3), 'bloques del punto');
