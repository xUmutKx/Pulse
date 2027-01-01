import * as THREE from '../vendor/three.module.js';
import { GLTFLoader } from '../vendor/addons/loaders/GLTFLoader.js';
import { clamp, lerp } from './course.js';
import { lit } from './light.js';

// Bodies are blended capsules turned into a mesh with surface nets, so joints flow instead of overlapping.
const v3 = (a) => new THREE.Vector3(...a);
function capsule(p, a, b, ra, rb) {
  const bx = b[0] - a[0], by = b[1] - a[1], bz = b[2] - a[2], px = p[0] - a[0], py = p[1] - a[1], pz = p[2] - a[2];
  const t = clamp((px * bx + py * by + pz * bz) / (bx * bx + by * by + bz * bz + 1e-9));
  return Math.hypot(px - bx * t, py - by * t, pz - bz * t) - lerp(ra, rb, t);
}
export function blobMesh(prims, lo, hi, res, k) {
  const n = lo.map((l, i) => Math.ceil((hi[i] - l) / res) + 1), [nx, ny, nz] = n, F = new Float32Array(nx * ny * nz), id = (x, y, z) => x + nx * (y + ny * z);
  const sdf = p => { let d = 1e3; for (const q of prims) { const e = capsule(p, q.a, q.b, q.r, q.r2 ?? q.r), kk = q.k ?? k, h = clamp(0.5 + 0.5 * (d - e) / kk); d = lerp(d, e, h) - kk * h * (1 - h); } return d; };
  for (let z = 0; z < nz; z++) for (let y = 0; y < ny; y++) for (let x = 0; x < nx; x++) F[id(x, y, z)] = sdf([lo[0] + x * res, lo[1] + y * res, lo[2] + z * res]);
  const cell = new Int32Array(nx * ny * nz).fill(-1), pos = [], nor = [], col = [], idx = [];
  for (let z = 0; z < nz - 1; z++) for (let y = 0; y < ny - 1; y++) for (let x = 0; x < nx - 1; x++) {
    let c = 0, sx = 0, sy = 0, sz = 0; const f = [];
    for (let i = 0; i < 8; i++) f.push(F[id(x + (i & 1), y + ((i >> 1) & 1), z + (i >> 2))]);
    for (let i = 0; i < 8; i++) for (const b of [1, 2, 4]) if (!(i & b) && (f[i] < 0) !== (f[i | b] < 0)) {
      const t = f[i] / (f[i] - f[i | b]); c++; sx += (i & 1) + (b === 1 ? t : 0); sy += ((i >> 1) & 1) + (b === 2 ? t : 0); sz += (i >> 2) + (b === 4 ? t : 0);
    }
    if (!c) continue;
    const p = [lo[0] + (x + sx / c) * res, lo[1] + (y + sy / c) * res, lo[2] + (z + sz / c) * res], e = res * 0.5;
    cell[id(x, y, z)] = pos.length / 3; pos.push(...p);
    const g = v3([0, 1, 2].map(i => { const a = [...p], b = [...p]; a[i] += e; b[i] -= e; return sdf(a) - sdf(b); })).normalize(); nor.push(g.x, g.y, g.z);
    let w = 0, r = [0, 0, 0]; for (const q of prims) { const m = Math.exp(-Math.max(-0.01, capsule(p, q.a, q.b, q.r, q.r2 ?? q.r)) / (res * 0.35)); w += m; r = r.map((v, i) => v + q.c[i] * m); }
    col.push(...r.map(v => v / w));
  }
  const quad = (a, b, c, d, flip) => { if (a < 0 || b < 0 || c < 0 || d < 0) return; flip ? idx.push(a, c, b, a, d, c) : idx.push(a, b, c, a, c, d); };
  for (let z = 1; z < nz - 1; z++) for (let y = 1; y < ny - 1; y++) for (let x = 1; x < nx - 1; x++) {
    const i = F[id(x, y, z)] < 0;
    if (i !== F[id(x + 1, y, z)] < 0) quad(cell[id(x, y - 1, z - 1)], cell[id(x, y, z - 1)], cell[id(x, y, z)], cell[id(x, y - 1, z)], !i);
    if (i !== F[id(x, y + 1, z)] < 0) quad(cell[id(x - 1, y, z - 1)], cell[id(x - 1, y, z)], cell[id(x, y, z)], cell[id(x, y, z - 1)], !i);
    if (i !== F[id(x, y, z + 1)] < 0) quad(cell[id(x - 1, y - 1, z)], cell[id(x, y - 1, z)], cell[id(x, y, z)], cell[id(x - 1, y, z)], !i);
  }
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(nor, 3)); g.setAttribute('color', new THREE.Float32BufferAttribute(col, 3)); g.setIndex(idx);
  return g;
}
const rgb = h => { const c = new THREE.Color(h); return [c.r, c.g, c.b]; };
const UP = new THREE.Vector3(0, 1, 0);
function rod(a, b, r, mat, r2 = r) {
  const A = v3(a), B = v3(b), m = new THREE.Mesh(new THREE.CylinderGeometry(r2, r, A.distanceTo(B), 14), mat);
  m.position.copy(A).add(B).multiplyScalar(0.5); m.quaternion.setFromUnitVectors(UP, B.sub(A).normalize()); return m;
}
const tube = (pts, r, mat, seg = 40) => new THREE.Mesh(new THREE.TubeGeometry(new THREE.CatmullRomCurve3(pts.map(v3)), seg, r, 10), mat);

function wheel(R, mats) {
  const g = new THREE.Group(), tire = new THREE.Mesh(new THREE.TorusGeometry(R, 0.031, 12, 64), mats.rubber); g.add(tire);
  g.add(new THREE.Mesh(new THREE.TorusGeometry(R - 0.035, 0.011, 8, 56), mats.black));
  const knob = new THREE.InstancedMesh(new THREE.BoxGeometry(0.014, 0.012, 0.012), mats.rubber, 72 * 3), m = new THREE.Matrix4(), e = new THREE.Euler();
  for (let i = 0; i < 72 * 3; i++) { const k = i % 3 - 1, a = (i / 216) * Math.PI * 2, r = R + 0.031 - Math.abs(k) * 0.008; m.makeRotationFromEuler(e.set(0, 0, a)); m.setPosition(Math.cos(a) * r, Math.sin(a) * r, k * 0.02); knob.setMatrixAt(i, m); }
  g.add(knob);
  for (let i = 0; i < 14; i++) { const a = i / 14 * Math.PI * 2, b = a + 0.5; g.add(rod([Math.cos(a) * 0.02, Math.sin(a) * 0.02, i % 2 ? 0.025 : -0.025], [Math.cos(b) * (R - 0.04), Math.sin(b) * (R - 0.04), 0], 0.0013, mats.metal)); }
  g.add(rod([0, 0, -0.045], [0, 0, 0.045], 0.018, mats.black));
  const holder = new THREE.Group(); g.rotation.y = 0; holder.add(g); holder.rotation.y = Math.PI / 2; holder.userData.spin = g; return holder;
}
// worn finish: scratches and grime painted once, used as roughness and color
function wear() { const c = document.createElement('canvas'); c.width = c.height = 512; const k = c.getContext('2d'); k.fillStyle = '#7a7a7a'; k.fillRect(0, 0, 512, 512); for (let i = 0; i < 900; i++) { const g = 60 + Math.random() * 150 | 0, x = Math.random() * 512, y = Math.random() * 512, a = Math.random() * 6.28, l = 4 + Math.random() * 42; k.strokeStyle = `rgba(${g},${g},${g},${0.15 + Math.random() * 0.45})`; k.lineWidth = Math.random() * 1.5 + 0.3; k.beginPath(); k.moveTo(x, y); k.lineTo(x + Math.cos(a) * l, y + Math.sin(a) * l); k.stroke(); } for (let i = 0; i < 260; i++) { const g = Math.random() < 0.5 ? 40 : 215; k.fillStyle = `rgba(${g},${g},${g},0.12)`; k.beginPath(); k.arc(Math.random() * 512, Math.random() * 512, Math.random() * 26, 0, 6.3); k.fill(); } const t = new THREE.CanvasTexture(c); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.repeat.set(3, 2); return t; }
let WEAR; const materials = () => (WEAR ??= wear(), {
  black: new THREE.MeshStandardMaterial({ color: 0x24262b, roughness: 0.72, metalness: 0.5, map: WEAR, roughnessMap: WEAR, bumpMap: WEAR, bumpScale: 0.25 }),
  rubber: new THREE.MeshStandardMaterial({ color: 0x17171a, roughness: 0.92 }),
  metal: new THREE.MeshStandardMaterial({ color: 0xd2d6dc, roughness: 0.5, metalness: 0.95, roughnessMap: WEAR }),
  gold: new THREE.MeshStandardMaterial({ color: 0xb98a3c, roughness: 0.3, metalness: 0.9 }),
});

// First-person bars, arms and front wheel. Origin is the middle of the bar; the camera looks down -z.
export function cockpit() {
  const g = new THREE.Group(), M = materials(), add = (...o) => g.add(...o);
  add(tube([[-0.385, 0.036, 0.045], [-0.27, 0.036, 0.022], [-0.15, 0.022, 0.004], [-0.06, 0, 0], [0.06, 0, 0], [0.15, 0.022, 0.004], [0.27, 0.036, 0.022], [0.385, 0.036, 0.045]], 0.0145, M.black, 80));
  // stem, steerer, crown, fork legs
  add(rod([-0.026, 0, 0], [0.026, 0, 0], 0.025, M.black), rod([0, 0.002, 0.005], [0, 0.0, 0.052], 0.019, M.black), rod([0, -0.03, 0.052], [0, 0.026, 0.05], 0.023, M.black), rod([0, 0.026, 0.05], [0, 0.03, 0.05], 0.018, M.metal));
  for (const [x, y] of [[-0.017, 0.014], [0.017, 0.014], [-0.017, -0.014], [0.017, -0.014]]) add(rod([x, y, -0.02], [x, y, -0.029], 0.004, M.metal));
  add(rod([0, -0.03, 0.052], [0, -0.16, 0.0], 0.027, M.black));
  add(rod([-0.075, -0.16, -0.01], [0.075, -0.16, -0.01], 0.024, M.black));
  for (const x of [-0.072, 0.072]) { add(rod([x, -0.135, 0.0], [x, -0.36, -0.09], 0.018, M.gold), rod([x, -0.34, -0.08], [x, -0.72, -0.235], 0.026, M.black), rod([x, -0.137, 0.004], [x, -0.128, 0.007], 0.021, M.black)); }
  add(rod([0, -0.1, 0.03], [0, -0.21, 0.5], 0.03, M.black));
  const w = wheel(0.335, M); w.position.set(0, -0.7, -0.225); add(w); g.userData.wheel = w.userData.spin;
  // cables
  add(tube([[-0.2, 0.02, -0.02], [-0.15, 0.035, -0.09], [-0.03, 0.01, -0.12], [0.03, -0.09, -0.07], [0.05, -0.2, 0.0]], 0.0028, M.rubber));
  add(tube([[0.2, 0.02, -0.02], [0.13, 0.045, -0.1], [0.0, 0.02, -0.13], [-0.04, -0.09, -0.06], [-0.03, -0.2, 0.06]], 0.0028, M.rubber));
  add(tube([[0.17, 0.0, -0.01], [0.1, 0.01, -0.075], [0.02, -0.03, -0.08], [-0.02, -0.12, -0.01]], 0.0024, M.rubber));
  // hands
  const skin = rgb(0xb98566), tan = rgb(0xad7858), warm = rgb(0xc48468), P = [], c = (a, b, r, r2, cc = skin, k) => P.push({ a, b, r, r2, c: cc, k });
  const X = [-0.039, -0.0135, 0.0115, 0.0345], L = [1, 1.06, 1, 0.86];
  X.forEach((x, i) => {
    const kn = [x, 0.031 - (i === 3 ? 0.003 : 0), -0.015 + i * 0.002];
    c([0.008 + x * 0.55, 0.027, 0.075], kn, 0.0175, 0.0128, skin, 0.012); c(kn, [kn[0], kn[1] + 0.0015, kn[2]], 0.0128, 0.0128, warm, 0.006);
    if (i === 0) c(kn, [x - 0.001, 0.030, -0.026], 0.0112, 0.0106, skin, 0.004);
    else { const p = [x, 0.018, -0.047 * L[i]], d = [x, -0.013, -0.045 * L[i]]; c(kn, p, 0.0108, 0.0103, skin, 0.004); c(p, d, 0.0102, 0.0094, warm, 0.004); c(d, [x, -0.027, -0.018], 0.0092, 0.0084, skin, 0.004); }
  });
  c([-0.012, 0.018, 0.065], [-0.046, 0.012, 0.032], 0.02, 0.0155, skin, 0.014); c([-0.046, 0.012, 0.032], [-0.066, 0.002, 0.004], 0.0132, 0.0118, skin, 0.006); c([-0.066, 0.002, 0.004], [-0.066, -0.016, -0.016], 0.0115, 0.0095, warm, 0.006);
  c([0.022, 0.006, 0.02], [0.02, 0.008, 0.07], 0.018, 0.021, skin, 0.014);
  c([0.006, 0.024, 0.075], [0.022, 0.018, 0.115], 0.027, 0.0265, skin, 0.02); c([0.022, 0.018, 0.115], [0.075, -0.012, 0.24], 0.0265, 0.041, tan, 0.02); c([0.075, -0.012, 0.24], [0.15, -0.065, 0.42], 0.041, 0.047, tan, 0.02);
  // knuckle and wrist creases come from the skin shader; nails are separate glossy shells
  const F = [], f = (a, b, r, r2, cc = skin) => F.push({ a, b, r, r2, c: cc }); f([0, 0, 0], [-0.004, -0.004, -0.042], 0.0110, 0.0098); f([-0.004, -0.004, -0.042], [-0.004, -0.004, -0.0425], 0.0102, 0.0102, warm); f([-0.004, -0.004, -0.042], [-0.007, -0.022, -0.064], 0.0096, 0.0088); f([-0.007, -0.022, -0.064], [-0.007, -0.038, -0.058], 0.0086, 0.0078, warm);
  const fingerGeo = blobMesh(F, [-0.024, -0.052, -0.080], [0.018, 0.018, 0.018], 0.0021, 0.004), nailMat = new THREE.MeshPhysicalMaterial({ color: 0xd9a48c, roughness: 0.32, clearcoat: 0.4 }), nailGeo = new THREE.SphereGeometry(1, 14, 8);
  const nail = (x, y, z, rx, ry, rz, s = 1) => { const n = new THREE.Mesh(nailGeo, nailMat); n.scale.set(0.0062 * s, 0.0026 * s, 0.0082 * s); n.position.set(x, y, z); n.rotation.set(rx, ry, rz); return n; };
  const geo = blobMesh(P, [-0.095, -0.13, -0.1], [0.215, 0.065, 0.45], 0.0032, 0.008);
  const skinMat = new THREE.MeshPhysicalMaterial({ vertexColors: true, roughness: 0.56, sheen: 0.4, sheenRoughness: 0.5, sheenColor: new THREE.Color(0xff9a72) });
  skinMat.onBeforeCompile = s => { // pores, tendons and soft colour variation
    s.vertexShader = s.vertexShader.replace('#include <common>', '#include <common>\nvarying vec3 vO;').replace('#include <begin_vertex>', '#include <begin_vertex>\nvO=position;');
    s.fragmentShader = s.fragmentShader.replace('#include <common>', `#include <common>
varying vec3 vO; float h3(vec3 p){return fract(sin(dot(p,vec3(12.9,78.2,37.7)))*43758.5);} float n3(vec3 p){vec3 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(mix(h3(i),h3(i+vec3(1,0,0)),f.x),mix(h3(i+vec3(0,1,0)),h3(i+vec3(1,1,0)),f.x),f.y),mix(mix(h3(i+vec3(0,0,1)),h3(i+vec3(1,0,1)),f.x),mix(h3(i+vec3(0,1,1)),h3(i+vec3(1,1,1)),f.x),f.y),f.z);}`)
      .replace('#include <color_fragment>', '#include <color_fragment>\n diffuseColor.rgb*=.78+.26*n3(vO*vec3(90.,90.,45.))+.16*n3(vO*420.); float vn=n3(vec3(vO.x*70.+n3(vO*30.)*3.,vO.y*30.,vO.z*13.)); diffuseColor.rgb=mix(diffuseColor.rgb,diffuseColor.rgb*vec3(.80,.90,1.02),smoothstep(.60,.72,vn)*.5*smoothstep(.02,.06,vO.z)); float cz=n3(vec3(vO.x*60.,vO.y*60.,vO.z*620.)); diffuseColor.rgb*=1.-.22*smoothstep(.62,.8,cz)*smoothstep(.006,-.004,vO.z);')
      .replace('#include <normal_fragment_maps>', 'vec3 q=vO*vec3(700.,700.,460.),q3=vO*vec3(150.,150.,60.); normal=normalize(normal+.22*(vec3(n3(q),n3(q+9.),n3(q+21.))-.5)+.20*(vec3(n3(q3),n3(q3+5.),n3(q3+11.))-.5));');
  };
  g.userData.levers = [];
  for (const side of [-1, 1]) {
    const h = new THREE.Group(); h.position.set(0.325 * side, 0.036, 0.032); h.rotation.y = -0.15 * side; h.scale.x = side;
    h.add(new THREE.Mesh(geo, skinMat), nail(-0.0705, -0.006, -0.0115, 0.9, 0, 0.9, 1.15));
    const fin = new THREE.Group(); fin.position.set(-0.040, 0.030, -0.026); fin.add(new THREE.Mesh(fingerGeo, skinMat), nail(-0.0075, -0.0305, -0.0685, 1.75, 0, 0, 0.95)); h.add(fin);
    const lev = new THREE.Group(); lev.position.set(-0.088, -0.002, -0.050); lev.add(rod([0, 0, 0], [0.050, -0.003, -0.020], 0.0050, M.metal, 0.0056), rod([0.050, -0.003, -0.020], [0.072, -0.005, -0.016], 0.0052, M.metal, 0.0068)); h.add(lev); g.userData.levers.push([fin, lev]);
    h.add(rod([-0.185, 0.016, -0.028], [-0.098, 0.012, -0.034], 0.0098, M.metal), rod([-0.170, 0.024, -0.028], [-0.128, 0.022, -0.031], 0.0085, M.metal), rod([-0.19, 0.016, -0.028], [-0.183, 0.016, -0.0285], 0.0112, M.black), rod([-0.110, -0.022, -0.004], [-0.090, -0.034, 0.012], 0.007, M.black), rod([-0.128, 0.0, 0.0], [-0.112, 0, 0], 0.0205, M.metal));
    for (let i = 0; i < 9; i++) { const rib = new THREE.Mesh(new THREE.TorusGeometry(0.0186, 0.0012, 6, 24), M.rubber); rib.rotation.y = Math.PI / 2; rib.position.x = -0.066 + i * 0.0158; h.add(rib); }
    h.add(rod([-0.07, 0, 0], [0.062, 0, 0], 0.0185, M.rubber), rod([0.06, 0, 0], [0.068, 0, 0], 0.0205, M.black), rod([-0.078, 0, 0], [-0.068, 0, 0], 0.021, M.metal));
    h.add(rod([-0.115, 0, 0], [-0.095, 0, 0], 0.02, M.black), rod([-0.125, -0.002, -0.024], [-0.08, -0.004, -0.045], 0.0105, M.black), rod([-0.13, 0.012, -0.018], [-0.098, 0.014, -0.024], 0.012, M.black));
    add(h);
  }
  return g;
}

// The rider in red: road-riot's rigged rider, re-posed every frame so hands stay on the grips and feet on the pedals
export async function loadRival() {
  const g = new THREE.Group(), bike = new THREE.Group(), M = materials(), add = (...o) => bike.add(...o); g.add(bike);
  const frame = new THREE.MeshStandardMaterial({ color: 0x2c3a2a, roughness: 0.35, metalness: 0.5 });
  const front = wheel(0.335, M), rear = wheel(0.335, M); front.position.set(0, 0.366, -0.70); rear.position.set(0, 0.366, 0.56); add(front, rear);
  const bb = [0, 0.35, 0.06], ht = [0, 0.90, -0.40], st = [0, 0.74, 0.22];
  add(rod(bb, ht, 0.030, frame, 0.036), rod(st, ht, 0.021, frame), rod(bb, st, 0.021, frame), rod([0, 0.80, -0.375], [0, 1.02, -0.44], 0.026, M.black), rod(st, [0, 0.86, 0.265], 0.015, M.metal), rod([0, 0.47, 0.10], [0, 0.66, -0.14], 0.022, M.gold), rod([0, 0.56, -0.01], [0, 0.66, -0.14], 0.012, M.metal));
  const seat = new THREE.Mesh(new THREE.SphereGeometry(1, 18, 10), M.rubber); seat.scale.set(0.068, 0.028, 0.135); seat.position.set(0, 0.885, 0.275); add(seat);
  add(rod([-0.075, 0.86, -0.425], [0.075, 0.86, -0.425], 0.022, M.black));
  for (const x of [-0.066, 0.066]) add(rod([x, 0.88, -0.42], [x, 0.66, -0.545], 0.017, M.gold), rod([x, 0.68, -0.535], [x, 0.366, -0.70], 0.024, M.black), rod([x * 0.8, 0.35, 0.09], [x, 0.366, 0.56], 0.013, frame), rod([x * 0.6, 0.66, 0.20], [x, 0.366, 0.56], 0.010, frame));
  add(tube([[-0.39, 1.045, -0.41], [-0.16, 1.035, -0.45], [0, 1.02, -0.46], [0.16, 1.035, -0.45], [0.39, 1.045, -0.41]], 0.0145, M.black), rod([-0.39, 1.045, -0.41], [-0.27, 1.043, -0.43], 0.0185, M.rubber), rod([0.39, 1.045, -0.41], [0.27, 1.043, -0.43], 0.0185, M.rubber));
  for (const z of [-0.70, 0.56]) { const d = new THREE.Mesh(new THREE.TorusGeometry(0.085, 0.008, 6, 32), M.metal); d.position.set(-0.04, 0.366, z); d.rotation.y = Math.PI / 2; add(d); }
  const crank = new THREE.Group(); crank.position.set(...bb); const ring = new THREE.Mesh(new THREE.TorusGeometry(0.075, 0.008, 6, 32), M.black); ring.position.x = 0.05; ring.rotation.y = Math.PI / 2; crank.add(ring, rod([-0.07, 0, 0], [0.07, 0, 0], 0.017, M.metal), rod([0.07, 0, 0], [0.082, 0, -0.17], 0.011, M.black), rod([-0.07, 0, 0], [-0.082, 0, 0.17], 0.011, M.black)); add(crank);
  const pedals = [1, -1].map(s => { const p = new THREE.Mesh(new THREE.BoxGeometry(0.10, 0.018, 0.10), M.black); add(p); return p; });

  const gltf = await new GLTFLoader().loadAsync('assets/rider.glb'), man = gltf.scene, B = {}, rest = new Map(); g.add(man);
  const tint = { Jacket_Shirt: [1.25, 0.075, 0.085], Jeans: [0.42, 0.44, 0.36], Helmet: [0.035, 0.037, 0.042], Stripe: [0.5, 0.02, 0.03], RiderBoots: [0.045, 0.043, 0.042] };
  man.traverse(o => { if (o.isBone) { B[o.name.replace('.', '')] = o; rest.set(o, o.quaternion.clone()); } if (o.isMesh) { const n = o.material.name; for (const k in tint) if (n.startsWith(k)) o.material.color.setRGB(...tint[k]); o.material.envMapIntensity = 0.9; } });
  const packPrims = [[[-0.07, 1.36, 0.27], [0.07, 1.36, 0.27], 0.085], [[-0.06, 1.50, 0.18], [0.06, 1.50, 0.18], 0.075], [[-0.05, 1.27, 0.35], [0.05, 1.27, 0.35], 0.075], [[-0.05, 1.33, 0.36], [0.05, 1.33, 0.36], 0.05]].map(([a, b, r], i) => ({ a, b, r, c: i === 3 ? rgb(0x1c1a1e) : rgb(0x4a0d14) }));
  for (const s of [-1, 1]) { packPrims.push({ a: [0.10 * s, 1.52, 0.17], b: [0.13 * s, 1.55, 0.04], r: 0.018, c: rgb(0x16161a) }, { a: [0.13 * s, 1.55, 0.04], b: [0.12 * s, 1.36, 0.02], r: 0.016, c: rgb(0x16161a) }); }
  const pack = new THREE.Mesh(blobMesh(packPrims, [-0.24, 1.14, -0.05], [0.24, 1.64, 0.48], 0.012, 0.045), new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.8 }));
  // gloves closed round the grips; the model's own hands are flat, so they are folded away
  const GP = [], gc = rgb(0x1b1c20), gr = rgb(0x8c1420); [-0.036, -0.012, 0.012, 0.035].forEach((x, i) => { const k = [x, 0.034, -0.012], p = [x, 0.014, -0.040], d = [x, -0.022, -0.036]; GP.push({ a: [x * 0.7, 0.030, 0.055], b: k, r: 0.021, r2: 0.017, c: i % 2 ? gc : gr }, { a: k, b: p, r: 0.0145, c: gc, k: 0.004 }, { a: p, b: d, r: 0.0135, c: gc, k: 0.004 }, { a: d, b: [x, -0.030, -0.006], r: 0.012, c: gc, k: 0.004 }); });
  GP.push({ a: [-0.03, 0.01, 0.04], b: [-0.056, -0.020, 0.0], r: 0.018, r2: 0.013, c: gc }, { a: [0, 0.030, 0.05], b: [0.0, 0.052, 0.098], r: 0.032, r2: 0.036, c: gc });
  const gloveGeo = blobMesh(GP, [-0.085, -0.055, -0.065], [0.065, 0.10, 0.145], 0.0065, 0.010), gloveMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.75 });
  for (const s of [-1, 1]) { const m = new THREE.Mesh(gloveGeo, gloveMat); m.position.set(0.335 * s, 1.045, -0.42); m.scale.x = s; m.rotation.y = 0.16 * s; add(m); B[s > 0 ? 'handR' : 'handL'].scale.setScalar(0.02); }
  man.updateMatrixWorld(true); g.add(pack); pack.updateMatrixWorld(true); B.chest.attach(pack);
  // Alpha 0 marks pixels that move with the camera, so the motion blur leaves the rider sharp.
  g.traverse(o => { if (!o.isMesh) return; o.castShadow = o.receiveShadow = true; o.frustumCulled = false; if (!o.material.userData.lit) { o.material.userData.lit = true; lit(o.material, s => { s.fragmentShader = s.fragmentShader.replace('#include <opaque_fragment>', '#include <opaque_fragment>\n gl_FragColor.a=0.;'); }); } });

  const v = () => new THREE.Vector3(), A = v(), C = v(), T = v(), D = v(), P = v(), Mid = v(), q = new THREE.Quaternion(), q2 = new THREE.Quaternion(), X = new THREE.Vector3(1, 0, 0);
  const restWorld = {}; for (const n of ['handL', 'handR', 'footL', 'footR']) restWorld[n] = B[n].getWorldQuaternion(new THREE.Quaternion());
  const turn = (b, dq) => { b.parent.getWorldQuaternion(q2); b.getWorldQuaternion(q); q.premultiply(dq); b.quaternion.copy(q2.invert().multiply(q)); b.updateMatrixWorld(true); };
  const aim = (b, child, to) => { b.getWorldPosition(A); child.getWorldPosition(C).sub(A).normalize(); D.copy(to).sub(A).normalize(); turn(b, new THREE.Quaternion().setFromUnitVectors(C, D)); };
  const limb = (a, b, c, to, pole) => { const pa = a.getWorldPosition(v()), pb = b.getWorldPosition(v()), pc = c.getWorldPosition(v()), la = pa.distanceTo(pb), lb = pb.distanceTo(pc); T.copy(to).sub(pa); const d = Math.min(T.length(), (la + lb) * 0.998); T.normalize(); const x = (d * d + la * la - lb * lb) / (2 * d), h = Math.sqrt(Math.max(0, la * la - x * x)); P.copy(pole).addScaledVector(T, -pole.dot(T)).normalize(); Mid.copy(pa).addScaledVector(T, x).addScaledVector(P, h); aim(a, b, Mid); aim(b, c, pa.clone().addScaledVector(T, d)); };
  const fix = (b, n, tip) => { b.parent.getWorldQuaternion(q2); q.copy(man.getWorldQuaternion(new THREE.Quaternion())).multiply(new THREE.Quaternion().setFromAxisAngle(X, tip)).multiply(restWorld[n]); b.quaternion.copy(q2.invert().multiply(q)); b.updateMatrixWorld(true); };
  let angle = 0, crouch = 0, whip = 0, whipTo = 0, air = false, reach = 0;
  g.userData.update = (r, dt, t, pedaling) => {
    g.position.set(r.x, r.y, r.z);
    if (!r.ground && !air) whipTo = (Math.sin(r.z * 0.7) > 0 ? 1 : -1) * 0.95; air = !r.ground;
    const k = air && r.air > 0.12 ? clamp((r.vy + 6.5) / 5) : 0; whip += (whipTo * k - whip) * (1 - Math.exp(-(k ? 4.5 : 11) * dt)); reach += ((air ? 1 : 0) - reach) * (1 - Math.exp(-7 * dt));
    crouch += ((air ? 0.10 : pedaling ? 0.0 : 0.075) + r.squat * 0.9 - crouch) * (1 - Math.exp(-10 * dt));
    g.quaternion.setFromEuler(new THREE.Euler(r.pitch, -r.yaw, -r.lean * 0.95, 'YXZ'));
    bike.rotation.set(reach * 0.12, whip * 0.85, whip * 0.45, 'YXZ'); bike.position.set(0, 0.62, 0).sub(v().set(0, 0.62, 0).applyQuaternion(bike.quaternion)); if (air) bike.position.y += reach * 0.10;
    for (const w of [front, rear]) w.userData.spin.rotation.z += r.speed * dt / 0.366;
    if (pedaling && r.ground) angle += dt * clamp(r.speed * 0.75, 4, 9.5); else { const lv = Math.round(angle / Math.PI) * Math.PI; angle += (lv - angle) * (1 - Math.exp(-9 * dt)); }
    crank.rotation.x = -angle; const cz = Math.cos(angle) * 0.17, cy = Math.sin(angle) * 0.17; pedals[0].position.set(0.135, bb[1] + cy * -1, bb[2] - cz); pedals[1].position.set(-0.135, bb[1] + cy, bb[2] + cz);
    for (const [b, o] of rest) b.quaternion.copy(o);
    const bob = pedaling && r.ground ? Math.sin(angle * 2) * 0.014 : Math.sin(t * 17) * 0.006 * Math.min(1, r.speed / 12), sway = pedaling && r.ground ? Math.sin(angle) * 0.045 : 0;
    man.position.set(sway + whip * 0.05, 0.10 - crouch + bob, 0.02 + crouch * 0.55 + reach * 0.03); man.rotation.set(-0.10 - crouch * 0.6, whip * 0.32, sway * -0.8 + r.lean * 0.35, 'YXZ'); g.updateMatrixWorld(true);
    const side = X.clone().applyQuaternion(man.getWorldQuaternion(new THREE.Quaternion())); turn(B.spine, new THREE.Quaternion().setFromAxisAngle(side, -0.20)); turn(B.neck, new THREE.Quaternion().setFromAxisAngle(side, 0.24 + crouch * 0.7));
    const dir = (x, y, z) => v().set(x, y, z).applyQuaternion(g.quaternion);
    for (const [s, n, i] of [[1, 'R', 0], [-1, 'L', 1]]) {
      limb(B['upper_arm' + n], B['forearm' + n], B['hand' + n], bike.localToWorld(v().set(0.342 * s, 1.100, -0.325)), dir(s, -0.05, 0.45)); fix(B['hand' + n], 'hand' + n, -0.05);
      const p = pedals[i].position; limb(B['thigh' + n], B['shin' + n], B['foot' + n], bike.localToWorld(v().set(p.x + 0.01 * s, p.y + 0.115, p.z + 0.085)), dir(0.42 * s, 0.1, -1)); fix(B['foot' + n], 'foot' + n, 0.30 + (pedaling ? cy * (i ? -1 : 1) * 0.9 : 0));
    }
  };
  return g;
}
