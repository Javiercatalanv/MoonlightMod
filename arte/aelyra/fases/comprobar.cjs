// Revisa que lo que está en el juego salga de los modelos y calce con el contrato.   node arte/aelyra/fases/comprobar.cjs
const fs = require('fs'), assert = require('assert/strict');
process.chdir(__dirname);
const R = '../../../src/main/', C = R + 'resources/assets/moonlight_cielo/celestial/', lee = f => JSON.parse(fs.readFileSync(f));
const dura = Object.fromEntries([...fs.readFileSync(R + 'java/moonlight/cielo/logica/celestial/Accion.java', 'utf8').matchAll(/([A-Z_]+)\(\d+, (\d+), (\d+), (\d+)\)/g)].map(([, n, ...d]) => [n, d.reduce((s, x) => s + +x, 0)]));
assert(dura.DANZA === 139);
const pide = {i: ['REPOSO', 'APARICION', 'TAJO_CRECIENTE', 'CAIDA', 'SALIDA_I', 'LLUVIA_LUNAR', 'GRAVEDAD'], ii: ['REPOSO', 'ENTRADA_II', 'SALIDA_II', 'TAJO_CRECIENTE', 'LLUVIA_LUNAR', 'PLUMAS', 'DANZA', 'METEORITOS', 'SERAFINES', 'REFLEJO_LUNAR', 'ATURDIDA', 'CAIDA'], iii: ['REPOSO', 'ENTRADA_III', 'TAJO_CRECIENTE', 'LLUVIA_LUNAR', 'CAMBIO_FASE', 'CAIDA', 'JUICIO', 'PRISION', 'ORBITAS']};
const historia = {RESISTENCIA_I: 60, RESPIRO: 40, RESISTENCIA_II: 60, ULTIMA_MIRADA: 100, SUPERNOVA:120, RECONOCIMIENTO:72, RECONCILIACION:150, DESPEDIDA:96};
pide.iii.push(...Object.keys(historia));
const juego = {}, arboles = {};
for (const f of ['i', 'ii', 'iii']) {
  const bb = lee('Aelyra-' + f.toUpperCase() + '.bbmodel'), j = juego[f] = lee(C + 'aelyra_' + f + '.json'), arbol = arboles[f] = {};
  (function baja(g, p) {assert(!arbol[g.name], g.name); arbol[g.name] = {p, o: g.origin}; for (const c of g.children) if (typeof c !== 'string') baja(c, g.name);})(bb.outliner[0], null);
  assert.deepEqual(j.bones.map(b => b.name), Object.keys(arbol));
  // Las caras del juego son las del modelo, menos las que no tienen textura.
  const caras = bb.elements.reduce((s, c) => s + Object.values(c.faces).filter(x => x.texture !== null).length, 0);
  assert.equal(j.bones.reduce((s, b) => s + b.faces.length, 0), caras);
  for (const b of j.bones) for (const x of b.faces) assert(x.length === 21 && x.every(Number.isFinite));
  for (const n of pide[f]) assert(j.animations[n], f + ' sin ' + n);
  for (const a of bb.animations) {
    const c = j.animations[a.name]; assert(c, a.name); assert.equal(c.ticks, Math.round(a.length * 20));
    if (dura[a.name] && a.name !== 'REPOSO') assert.equal(c.ticks, dura[a.name], a.name + ' no dura lo del contrato');
    for (const p of c.channels) for (const [k, q] of p.keys.entries()) assert(q.every(Number.isFinite) && (!k || q[0] > p.keys[k - 1][0]));
  }
  // Los clips narrativos terminan en una pose propia. Comprobar el enlace con su sucesor.
  const pose = (n, fin) => Object.fromEntries(j.animations[n].channels.map(c => [c.bone + c.ch, (fin ? c.keys.at(-1) : c.keys[0]).slice(1)]).filter(([k, v]) => !k.startsWith('flecha') && v.some(x => Math.abs(x - (k.endsWith('s') ? 1 : 0)) > 1e-3 && Math.abs(Math.abs(x) - 360) > 1e-3)));
  const reposo = pose('REPOSO');
  for (const n of Object.keys(j.animations)) {
    const parte = pose(n, false), acaba = pose(n, true);
    if (f === 'iii' && Object.hasOwn(historia, n)) {
      assert.equal(j.animations[n].ticks, historia[n], n);
      const anterior = {SUPERNOVA:'REPOSO', RECONOCIMIENTO:'SUPERNOVA', RECONCILIACION:'CAIDA', DESPEDIDA:'RECONCILIACION', RESISTENCIA_I:'RECONOCIMIENTO', RESPIRO:'RESISTENCIA_I', RESISTENCIA_II:'RESPIRO', ULTIMA_MIRADA:'RESISTENCIA_II'}[n];
      assert.deepEqual(parte, pose(anterior, true), anterior + ' no enlaza con ' + n);
      continue;
    }
    if (!n.startsWith('ENTRADA') && n !== 'APARICION') assert.deepEqual(parte, reposo, f + ' ' + n + ' no parte del reposo');
    if (!n.startsWith('SALIDA') && n !== 'CAIDA') assert.deepEqual(acaba, reposo, f + ' ' + n + ' no termina en el reposo');
  }
  console.log(f, Object.keys(arbol).length, 'grupos', caras, 'caras', Object.keys(j.animations).length, 'clips');
}
// Los esqueletos son compatibles: lo que se llama igual cuelga de lo mismo y gira en el mismo punto.
for (const [a, b] of [['i', 'ii'], ['ii', 'iii'], ['i', 'iii']]) {
  const comunes = Object.keys(arboles[a]).filter(n => arboles[b][n]);
  for (const n of comunes) {assert.equal(arboles[a][n].p, arboles[b][n].p, n); arboles[a][n].o.forEach((x, k) => assert(Math.abs(x - arboles[b][n].o[k]) < 1e-3, n));}
  console.log(a, b, comunes.length, 'grupos en común, con igual padre y pivote');
}
for (const n of ['eje_filo_der', 'eje_filo_izq', 'punta_der', 'punta_izq']) assert(arboles.ii[n], n);
for (const n of ['arma', 'cuerda_alta', 'cuerda_baja', 'flecha']) assert(arboles.i[n], n);
// La cuerda: los dos tramos se juntan en la muesca, en todos los ticks.
const lluvia = juego.i.animations.LLUVIA_LUNAR, canal = (b, c) => lluvia.channels.find(x => x.bone === b && x.ch === c).keys;
const en = (k, t) => {let i = k.findIndex(q => q[0] >= t); if (i <= 0) return k[Math.max(0, i)].slice(1); const [a, b] = [k[i - 1], k[i]], u = (t - a[0]) / (b[0] - a[0]); return a.slice(1).map((x, j) => x + (b[j + 1] - x) * u);};
let peor = 0, tensa = 0;
for (let t = 0; t <= lluvia.ticks; t += .25) {
  // El latigazo al soltar dura un tick y no lleva flecha.
  if (en(canal('flecha', 's'), t)[0] < 1) continue;
  const d = en(canal('flecha', 'p'), t)[0]; tensa = Math.max(tensa, d);
  for (const [b, s] of [['cuerda_alta', 1], ['cuerda_baja', -1]]) {
    const L = 17.55 * en(canal(b, 's'), t)[1], a = en(canal(b, 'r'), t)[2] * Math.PI / 180;
    // El tramo cuelga de la pala: su otra punta tiene que caer en (-7,1 - d, 0).
    peor = Math.max(peor, Math.hypot(Math.abs(Math.sin(a) * L) - d, 17.55 - Math.cos(a) * L));
  }
}
assert(tensa > 8.9 && peor < .06, 'la cuerda no llega a la muesca: ' + peor);
console.log('Cuerda y flecha juntas en todo el clip: a lo más', peor.toFixed(3), 'píxeles');
for (const f of ['reflejo', 'reflejo_delgado']) {const m = lee(C + f + '.json'); assert(m.bones.filter(b => b.skin).length === 6); assert(m.bones.every(b => !b.skin || b.skin.length === 12));}
const serafin = lee(C + 'serafin.json');
assert(serafin.bones.some(b => b.name === 'nucleo'));
// Sus clips duran lo que dice el juego.
const reglas = fs.readFileSync(__dirname + '/../../../src/main/java/moonlight/cielo/logica/celestial/Serafines.java', 'utf8'), de = n => +reglas.match(new RegExp('\\b' + n + ' = (\\d+)'))[1];
const apaga = +fs.readFileSync(__dirname + '/../../../src/main/java/moonlight/cielo/logica/celestial/Zona.java', 'utf8').match(/APAGA = (\d+)/)[1];
for (const [n, t] of [['CARGA', de('AVISO')], ['DISPARO', de('PEGA') + apaga], ['REGRESO', de('VUELVE')], ['CAIDA', 20]]) assert.equal(serafin.animations[n].ticks, t, 'serafín ' + n);
console.log('Serafín y las dos medidas del reflejo, bien');
