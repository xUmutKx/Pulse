import * as THREE from '../vendor/three.module.js';
import { rng, fbm, clamp } from './course.js';
import { lit } from './light.js';
// One 2x2 leaf atlas: broad leaves, small leaves, a frond, and a solid mat of leaves for the inside of crowns.
function atlas() {
  const S = 1024, h = S / 2, c = document.createElement('canvas'); c.width = c.height = S; const k = c.getContext('2d', { willReadFrequently: true }), r = rng(31);
  const leaf = (x, y, a, l, w, light) => { k.save(); k.translate(x, y); k.rotate(a); const g = 105 + light * 120; k.fillStyle = `rgb(${g * 0.62 | 0},${g | 0},${g * 0.34 | 0})`; k.beginPath(); k.moveTo(0, 0); k.quadraticCurveTo(l * 0.4, -w, l, 0); k.quadraticCurveTo(l * 0.4, w, 0, 0); k.fill(); k.strokeStyle = `rgba(230,255,170,${0.12 + light * 0.2})`; k.lineWidth = 1.2; k.beginPath(); k.moveTo(0, 0); k.lineTo(l * 0.9, 0); k.stroke(); k.restore(); };
  const clip = (i, j, f) => { k.save(); k.beginPath(); k.rect(i * h + 3, j * h + 3, h - 6, h - 6); k.clip(); k.translate(i * h, j * h); f(); k.restore(); };
  const spray = (n, L, W) => () => { for (let i = 0; i < n; i++) { const a = r() * 6.28, q = Math.sqrt(r()) * h * 0.36, x = h / 2 + Math.cos(a) * q, y = h / 2 + Math.sin(a) * q; leaf(x, y, a + (r() - 0.5) * 1.8, L * (0.6 + r() * 0.7), W * (0.7 + r() * 0.5), i / n * 0.75 + r() * 0.25); } };
  clip(0, 0, spray(150, 74, 20)); clip(1, 0, spray(420, 38, 10));
  clip(0, 1, () => { k.strokeStyle = '#7a9440'; k.lineWidth = 7; k.beginPath(); k.moveTo(h / 2, h - 4); k.lineTo(h / 2, 16); k.stroke(); for (let i = 0; i < 62; i++) { const t = i / 61, y = h - 14 - t * (h - 30), l = h * 0.46 * Math.pow(Math.sin(Math.PI * (0.12 + 0.86 * t)), 0.7); for (const s of [-1, 1]) leaf(h / 2, y, s > 0 ? -0.5 - t * 0.5 : Math.PI + 0.5 + t * 0.5, l, 7.5, 0.35 + r() * 0.5); } });
  clip(1, 1, () => { k.fillStyle = '#1b2a10'; k.fillRect(0, 0, h, h); for (let i = 0; i < 1500; i++) leaf(r() * h, r() * h, r() * 6.28, 30 + r() * 26, 9 + r() * 6, Math.pow(i / 1500, 2) * 0.8 + r() * 0.15); });
  const d = k.getImageData(0, 0, S, S), D = new Uint8Array(S * S * 4); for (let y = 0; y < S; y++) for (let x = 0; x < S; x++) { const a = (y * S + x) * 4, b = ((S - 1 - y) * S + x) * 4, A = d.data[a + 3]; if (A < 20) D.set([70, 110, 38, 0], b); else D.set([d.data[a], d.data[a + 1], d.data[a + 2], A], b); }
  const t = new THREE.DataTexture(D, S, S); t.colorSpace = THREE.SRGBColorSpace; t.generateMipmaps = true; t.minFilter = THREE.LinearMipmapLinearFilter; t.magFilter = THREE.LinearFilter; t.anisotropy = 4; t.needsUpdate = true; return t;
}
export const ATLAS = atlas();
const pack = (P, Q, U, C) => { const g = new THREE.BufferGeometry(); for (const [n, a, k] of [['position', P, 3], ['normal', Q, 3], ['uv', U, 2], ['color', C, 3]]) g.setAttribute(n, new THREE.Float32BufferAttribute(a, k)); return g; };
// lobes: rough balls of foliage; cards: leaf sprays standing out from them
function crown(seed, lobes, cards, { detail = 1, tall = 1, spread = 1.5, small = false, size = 0.62, trunk = 0 } = {}) {
  const r = rng(seed), P = [], Q = [], U = [], C = [], L = [], top = 1.9 * tall + trunk; const shade = (y, k = 1) => { const v = (0.30 + 0.80 * clamp((y - trunk) / (top - trunk))) * k; C.push(v, v, v); };
  for (let p = 0; p < lobes; p++) L.push(p ? [(r() - 0.5) * spread, trunk + (0.35 + r() * 0.95) * tall, (r() - 0.5) * spread, 0.45 + r() * 0.3] : [0, trunk + 0.65 * tall, 0, 0.82]);
  for (const [x, y, z, R] of L) { const a = new THREE.IcosahedronGeometry(1, detail).attributes.position; for (let i = 0; i < a.count; i += 3) { if (lobes === 1 && a.getY(i) + a.getY(i + 1) + a.getY(i + 2) < -1.2) continue; for (let j = i; j < i + 3; j++) { const u = a.getX(j), v = a.getY(j), w = a.getZ(j), n = R * (1 + 0.5 * fbm(u * 2.1 + x * 5 + w, v * 2.1 + w * 1.7 + z * 5, 2)); P.push(x + u * n, y + v * n * 0.9 * Math.sqrt(tall), z + w * n); Q.push(u, v + 0.3, w); U.push(0.52 + 0.46 * (Math.atan2(w, u) / 6.284 + 0.5), 0.02 + 0.46 * (v * 0.5 + 0.5)); shade(y + v * n, 0.8); } } }
  const X = new THREE.Vector3(), Y = new THREE.Vector3(), O = new THREE.Vector3();
  for (let i = 0; i < cards; i++) { const [x, y, z, R] = L[i % L.length], a = r() * 6.28, v = r() * 1.5 - 0.5, h = Math.sqrt(Math.max(0, 1 - v * v)); O.set(Math.cos(a) * h, v, Math.sin(a) * h); X.set(r() - 0.5, r() - 0.5, r() - 0.5).cross(O).normalize(); Y.copy(O).multiplyScalar(0.5).add(new THREE.Vector3().crossVectors(O, X)).normalize(); const s = size * (0.7 + r() * 0.6), cx = x + O.x * R * 1.02, cy = y + O.y * R * 0.95 * Math.sqrt(tall), cz = z + O.z * R * 1.02, u0 = small ? 0.505 : 0.005;
    for (const [e, f] of [[-1, -1], [1, -1], [1, 1], [-1, -1], [1, 1], [-1, 1]]) { P.push(cx + (X.x * e + Y.x * f) * s, cy + (X.y * e + Y.y * f) * s, cz + (X.z * e + Y.z * f) * s); Q.push(O.x, O.y + 0.35, O.z); U.push(u0 + (e + 1) * 0.245, 0.505 + (f + 1) * 0.245); shade(cy + Y.y * f * s, 1.05); } }
  if (trunk) for (let i = 0; i < 5; i++) { const a = i / 5 * 6.283, b = (i + 1) / 5 * 6.283; for (const [w, y, R] of [[a, 0, 0.11], [b, trunk + 0.5, 0.06], [b, 0, 0.11], [a, 0, 0.11], [a, trunk + 0.5, 0.06], [b, trunk + 0.5, 0.06]]) { P.push(Math.cos(w) * R, y, Math.sin(w) * R); Q.push(Math.cos(w), 0, Math.sin(w)); U.push(0.75, 0.25); C.push(0.55, 0.36, 0.3); } }
  return pack(P, Q, U, C);
}
export function frondClump(seed, n, len, lift, trunk, wide, segs = 5) { // palms, tree ferns, ground ferns
  const r = rng(seed), P = [], Q = [], U = [], C = [], bendX = trunk * 0.12;
  if (trunk) for (let i = 0; i < 6; i++) { const a = i / 6 * 6.283, b = (i + 1) / 6 * 6.283; for (const [w, y, R, o] of [[a, 0, 0.09, 0], [b, trunk, 0.055, bendX], [b, 0, 0.09, 0], [a, 0, 0.09, 0], [a, trunk, 0.055, bendX], [b, trunk, 0.055, bendX]]) { P.push(Math.cos(w) * R + o, y, Math.sin(w) * R); Q.push(Math.cos(w), 0.2, Math.sin(w)); U.push(0.75, 0.25); C.push(0.7, 0.42, 0.34); } }
  for (let i = 0; i < n; i++) { const a = i / n * 6.283 + r() * 0.5, c = Math.cos(a), s = Math.sin(a), L = len * (0.75 + r() * 0.45), up = lift * (0.6 + r() * 0.8), pt = t => [t * L * (1 - 0.18 * t), trunk + up * t * 2.1 - (up * 1.7 + L * 0.42) * t * t], k = 0.65 + r() * 0.5;
    for (let j = 0; j < segs; j++) { const A = [j / segs, -1], B = [j / segs, 1], D = [(j + 1) / segs, 1], E = [(j + 1) / segs, -1]; for (const [t, e] of [A, B, D, A, D, E]) { const [d, y] = pt(t); P.push(c * d - s * e * wide + bendX, y - Math.abs(e) * wide * 0.25, s * d + c * e * wide); Q.push(c * 0.35 * t, 1, s * 0.35 * t); U.push(0.25 + e * 0.243, 0.008 + t * 0.485); const q = k * (0.45 + 0.65 * t); C.push(q, q, q); } } }
  return pack(P, Q, U, C);
}
export const TREES = [
  { hi: crown(3, 4, 64), lo: crown(3, 1, 12, { size: 0.8 }) },
  { hi: crown(9, 5, 70, { small: true, spread: 1.9, tall: 0.8, size: 0.66 }), lo: crown(9, 1, 12, { small: true, size: 0.85, tall: 0.85 }) },
  { hi: crown(15, 4, 56, { trunk: 1.3, spread: 2.0, tall: 0.75 }), lo: crown(15, 1, 10, { trunk: 1.2, tall: 0.8, size: 0.85 }) },
  { hi: frondClump(21, 13, 1.7, 0.55, 2.3, 0.33), lo: frondClump(21, 8, 1.7, 0.55, 2.3, 0.4, 2) },
];
export const CANOPY = crown(27, 1, 0), CANOPY_FAR = crown(27, 1, 0, { detail: 0 });
export const leafMaterial = lit(new THREE.MeshStandardMaterial({ map: ATLAS, vertexColors: true, alphaTest: 0.38, side: THREE.DoubleSide, roughness: 0.72, envMapIntensity: 0.55 }), s => {
  s.vertexShader = s.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
    #ifdef USE_INSTANCING
      { vec3 ip=instanceMatrix[3].xyz; float sway=sin(time*1.7+ip.x*.13+ip.z*.09)+.5*sin(time*4.1+position.x*3.+ip.x); transformed.xz+=vec2(.028,.016)*sway*max(position.y,0.); }
    #endif`).replace('void main() {', 'uniform float time;\nvoid main() {');
  // leaves keep one normal on both faces, and glow a little when the sun is behind them
  s.fragmentShader = s.fragmentShader.replace('#include <normal_fragment_begin>', 'vec3 normal=normalize(vNormal); vec3 nonPerturbedNormal=normal;')
    .replace('#include <map_fragment>', '#include <map_fragment>\n diffuseColor.rgb*=.55+.95*texture2D(uNoise,(vWp.xz+vWp.y)*.045).g;')
    .replace('reflectedLight.directDiffuse*=sv;', 'reflectedLight.directDiffuse+=diffuseColor.rgb*vec3(1.1,.95,.35)*.55*pow(max(dot(normalize(vWp-cameraPosition),SUN),0.),3.); reflectedLight.directDiffuse*=sv;'); });
