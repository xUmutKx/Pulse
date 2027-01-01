import * as THREE from '../vendor/three.module.js';
import { path, N, S0, S1, LENGTH, JUMPS, ARCHES, COURSE_GLSL, height, farHeight, trailX, crestY, rng, fbm, noise, smooth, clamp, lerp } from './course.js';
import { SUN, MAP, shared, lit, LIGHT_GLSL } from './light.js';
import { makeSky } from './sky.js';
import { ATLAS, TREES, CANOPY, CANOPY_FAR, leafMaterial, frondClump } from './plants.js';

let noiseData;
function noiseTexture() { // tiling fbm, four independent channels
  const n = 256, d = noiseData = new Uint8Array(n * n * 4), r = rng(5);
  for (let c = 0; c < 4; c++) {
    const v = new Float32Array(n * n); let amp = 0.5;
    for (let g = 8; g <= 128; g *= 2) {
      const L = Float32Array.from({ length: g * g }, r);
      for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) {
        let fx = x / n * g, fy = y / n * g; const i = fx | 0, j = fy | 0; fx -= i; fy -= j; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        const a = L[j * g + i], b = L[j * g + (i + 1) % g], e = L[((j + 1) % g) * g + i], f = L[((j + 1) % g) * g + (i + 1) % g];
        v[y * n + x] += amp * ((a + (b - a) * fx) * (1 - fy) + (e + (f - e) * fx) * fy);
      }
      amp *= 0.55;
    }
    let lo = 9, hi = -9; for (const q of v) { lo = Math.min(lo, q); hi = Math.max(hi, q); }
    v.forEach((q, i) => d[i * 4 + c] = (q - lo) / (hi - lo) * 255);
  }
  const t = new THREE.DataTexture(d, n, n); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.magFilter = THREE.LinearFilter; t.minFilter = THREE.LinearMipmapLinearFilter; t.generateMipmaps = true; t.anisotropy = 8; t.needsUpdate = true; return t;
}
const GRASS_COLOR = `
vec3 grassColor(vec2 p){ float a=texture2D(uNoise,p*.0045).r,b=texture2D(uNoise,p*.021).g,c=texture2D(uNoise,p*.11).b;
  vec3 g=mix(vec3(.034,.085,.014),vec3(.095,.170,.028),smoothstep(.25,.75,a*.55+b*.45)); g=mix(g,vec3(.150,.175,.045),smoothstep(.55,.88,b)*.55); return g*(.68+.55*c); }`;
const geometry = (pos, idx, extra = {}) => { const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); for (const [k, [a, n]] of Object.entries(extra)) g.setAttribute(k, new THREE.Float32BufferAttribute(a, n)); g.setIndex(idx); if (!extra.normal) g.computeVertexNormals(); return g; };
const loadTex = async (f, srgb) => { const t = await new THREE.TextureLoader().loadAsync('assets/' + f); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.anisotropy = 8; if (srgb) t.colorSpace = THREE.SRGBColorSpace; return t; };

export async function buildWorld(scene, renderer, quality) {
  const low = quality === 'low', rand = rng(11); shared.uNoise.value = noiseTexture();
  const [cliff, cliffN, moss, trail] = await Promise.all([loadTex('cliff.jpg', true), loadTex('cliff_n.jpg'), loadTex('moss.jpg', true), loadTex('trail.jpg', true)]);
  const pt = new THREE.DataTexture(path, N, 1, THREE.RGBAFormat, THREE.FloatType); pt.needsUpdate = true; const uPath = { value: pt };
  const { env, dome } = makeSky(renderer, scene); scene.environment = env; scene.environmentIntensity = 0.85;

  const sun = new THREE.DirectionalLight(0xffd3a0, 5.2); sun.castShadow = true; sun.shadow.mapSize.set(2048, 2048);
  Object.assign(sun.shadow.camera, { left: -62, right: 62, top: 62, bottom: -62, near: 1, far: 500 }); sun.shadow.bias = -0.0006; sun.shadow.normalBias = 0.1; scene.add(sun, sun.target);

  // ---- sea stacks: fluted, ledged pillars
  const stacks = []; for (let t = 0; t < 900 && stacks.length < 100; t++) {
    const s = -100 + rand() * 4600, d = (rand() < 0.5 ? -1 : 1) * (290 + rand() * rand() * 1300), x = trailX(Math.min(s, LENGTH)) + d, r = 13 + rand() * rand() * 38;
    if (s > S1 && Math.abs(x) < 200) continue;
    if (farHeight(x, -s) > -30 || stacks.some(o => Math.hypot(o.x - x, o.z + s) < o.r + r + 25)) continue;
    stacks.push({ x, z: -s, r, h: Math.min(r * (2.8 + rand() * 4.6), 250), ph: rand() * 100, lean: (rand() - 0.5) * 0.3, waist: rand() * 0.25, near: Math.abs(d) < 650 });
  }
  const stackPoint = (o, a, v) => { // a: angle, v: 0 foot .. 1 centre of the top
    const c = Math.cos(a), q = Math.sin(a), side = v < 0.88, w = side ? v / 0.88 : 1, y = side ? w * o.h * 0.95 : o.h * (0.95 + 0.05 * Math.sin((v - 0.88) / 0.12 * 1.57));
    let k = 1.0 + 0.55 * Math.pow(1 - w, 3) - o.waist * Math.sin(w * 3.1) ; if (!side) k *= Math.cos((v - 0.88) / 0.12 * 1.57);
    const broad = 0.55 * fbm(c * 1.5 + o.ph, q * 1.5 + w * 0.7, 3), flute = Math.abs(noise(c * 5 + o.ph, q * 5 + w * 0.6)), f2 = Math.abs(noise(c * 11 + o.ph, q * 11 + w * 1.5)), L = w * o.h / 15 + 1.2 * noise(c * 2 + o.ph, q * 2), led = L - Math.floor(L);
    const R = o.r * k * (1 + broad) * (0.84 + 0.22 * Math.pow(flute, 0.6) + 0.09 * Math.pow(f2, 0.6)) + (side ? 1.9 * (led < 0.8 ? led / 0.8 : (1 - led) / 0.2) * Math.min(1, o.r / 22) : 0);
    return [o.x + c * R + o.lean * y, y + (side ? 0 : 4 * noise(c * 2 + o.ph, q * 2) * (1 - (v - 0.88) / 0.12)) - 7 * (1 - Math.min(1, w * 8)), o.z + q * R]; };

  // ---- baked light map: shade height, blurred height, shoreline, height
  const n = MAP.n, cell = MAP.size / n, H = new Float32Array(n * n), land = new Float32Array(n * n);
  for (let j = 0; j < n; j++) for (let i = 0; i < n; i++) { const x = MAP.x0 + (i + 0.5) * cell, z = MAP.z0 - (j + 0.5) * cell, s = -z; let y = farHeight(x, z); if (s > S0 && s < S1 && Math.abs(x - trailX(s)) < 265) y = Math.max(y, height(x, z)); H[j * n + i] = Math.max(-40, y); }
  for (const o of stacks) { const R = Math.ceil(o.r * 1.6 / cell), I = (o.x - MAP.x0) / cell, J = (MAP.z0 - o.z) / cell; for (let j = Math.max(0, J - R | 0); j <= Math.min(n - 1, J + R); j++) for (let i = Math.max(0, I - R | 0); i <= Math.min(n - 1, I + R); i++) { const q = Math.hypot((i + 0.5 - I) * cell, (j + 0.5 - J) * cell) / o.r; if (q < 1.35) H[j * n + i] = Math.max(H[j * n + i], q < 0.85 ? o.h : lerp(o.h * 0.8, 1, (q - 0.85) / 0.5)); } }
  const shade = new Float32Array(n * n).fill(-200), run = SUN.x / -SUN.z, fall = cell * Math.hypot(1, run) * SUN.y / Math.hypot(SUN.x, SUN.z);
  for (let j = n - 2; j >= 0; j--) for (let i = 0; i < n; i++) { const f = Math.min(n - 1.001, i + run), a = f | 0, t = f - a, k = (j + 1) * n + a; shade[j * n + i] = Math.max(lerp(H[k], H[k + 1], t), lerp(shade[k], shade[k + 1], t)) - fall; }
  const blur = (src, r, times) => { let f = src; for (let p = 0; p < times; p++) for (const d of [1, n]) { const o = new Float32Array(n * n); for (let k = 0; k < n * n; k++) { let t = 0; for (let e = -r; e <= r; e++) { const q = k + e * d; t += f[q < 0 || q >= n * n ? k : q]; } o[k] = t / (2 * r + 1); } f = o; } return f; };
  for (let k = 0; k < n * n; k++) land[k] = H[k] > 0 ? 1 : 0; const bh = blur(H, 4, 2), shore = blur(land, 2, 3), data = new Uint16Array(n * n * 4), hf = THREE.DataUtils.toHalfFloat; for (let k = 0; k < n * n; k++) { data[k * 4] = hf(shade[k]); data[k * 4 + 1] = hf(bh[k]); data[k * 4 + 2] = hf(shore[k]); data[k * 4 + 3] = hf(H[k]); }
  const lt = new THREE.DataTexture(data, n, n, THREE.RGBAFormat, THREE.HalfFloatType); lt.minFilter = lt.magFilter = THREE.LinearFilter; lt.needsUpdate = true; shared.uLand.value = lt;
  const sunlight = (x, y, z) => { const i = clamp((x - MAP.x0) / cell | 0, 0, n - 1), j = clamp((MAP.z0 - z) / cell | 0, 0, n - 1), T = shared.time.value * 0.25, w = v => ((Math.floor(v * 256) % 256) + 256) % 256, c = noiseData[(w(z * 0.00052 + 0.004 * T + 0.13) * 256 + w(x * 0.00052 + 0.011 * T + 0.13)) * 4] / 255; return smooth(-3, 5, y - shade[j * n + i]) * lerp(0.3, 1, smooth(0.36, 0.56, c)); };

  // ---- land shader, shared by the ridge, the plateaus, the stacks and the arches
  const landMat = (ridge, mossy = 0) => lit(new THREE.MeshStandardMaterial({ roughness: 0.93, envMapIntensity: 0.9 }), s => {
    Object.assign(s.uniforms, { uCliff: { value: cliff }, uCliffN: { value: cliffN }, uMoss: { value: moss }, uTrail: { value: trail } });
    s.vertexShader = `varying vec3 vN; ${ridge ? 'attribute float off; varying float vOff;' : ''}\n` + s.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>\n vN=normalize(mat3(modelMatrix)*normal); ${ridge ? 'vOff=off;' : ''}`);
    s.fragmentShader = s.fragmentShader.replace('void main() {', `varying vec3 vN; ${ridge ? 'varying float vOff;' : ''} uniform sampler2D uCliff,uCliffN,uMoss,uTrail; ${GRASS_COLOR}
      vec4 side(sampler2D t,vec2 k,float w){ return mix(texture2D(t,vWp.xy*k),texture2D(t,vWp.zy*k),w); }
      void main() {`)
      .replace('#include <color_fragment>', `
        vec3 gn=normalize(vN); float wx=pow(abs(gn.x),5.),wz=pow(abs(gn.z),5.),w=wx/(wx+wz+1e-4); float D=length(vWp-cameraPosition);
        vec3 r1=side(uCliff,vec2(1./31.),w).rgb, r2=side(uCliff,vec2(1./127.,1./97.),w).rgb, r3=side(uMoss,vec2(1./43.),w).rgb;
        float big=side(uNoise,vec2(.0052),w).b, fi=side(uNoise,vec2(.11,.07),w).g, st=side(uNoise,vec2(.030,.0032),w).r, st2=side(uNoise,vec2(.105,.013),w).a, fine=side(uNoise,vec2(.42,.30),w).r;
        vec3 rock=mix(r1,r3*.8,smoothstep(.35,.7,big)*.65)*(.35+1.5*dot(r2,vec3(.5,.35,.15))*2.); float lum=dot(rock,vec3(.3,.6,.1)); rock=mix(vec3(lum)*vec3(.96,.95,.92),rock,.45+.5*smoothstep(.48,.72,big))*1.25;
        rock*=mix(.50,1.12,smoothstep(.25,.7,st))*(.72+.5*fi);
        // vines hang in streaks; everything flat enough grows green
        float vine=smoothstep(.43,.60,st*.52+st2*.46+gn.y*.42-smoothstep(.52,.78,big)*.13+${mossy.toFixed(2)}+(fine-.5)*.30); vec3 vg=mix(vec3(.012,.034,.006),vec3(.070,.135,.022),fine*.75+st2*.35-.1); rock=mix(rock,vg,vine*.95);
        vec3 gr=${ridge ? 'grassColor(vWp.xz)*vec3(.74,1.04,.80)' : 'mix(vec3(.018,.044,.009),vec3(.060,.115,.022),fi*.6+fine*.5)'};
        float g=smoothstep(.42,.60,gn.y+(fi-.5)*.28);
        vec3 cc=mix(rock,gr,g); float wet=1.-smoothstep(2.,13.+8.*(fi-.5),vWp.y); cc=mix(cc,mix(vec3(.030,.030,.028),vec3(.23,.20,.145)*(.5+.6*fi),g*smoothstep(1.,4.,vWp.y)),wet*.9);
        float ruf=mix(.93,.38,wet*(1.-g));
        ${ridge ? `float jungle=smoothstep(36.,52.,abs(vOff)+(fi-.5)*22.); cc=mix(cc,mix(vec3(.014,.032,.007),vec3(.04,.08,.016),fine),jungle*g*.9);
        float e=(texture2D(uNoise,vWp.xz*.19).r-.5)*.62+(texture2D(uNoise,vWp.xz*.9).g-.5)*.22; float ao=abs(vOff); float t=1.-smoothstep(.10,.36,ao+e*.6); vec3 tr=texture2D(uTrail,vWp.xz*.42).rgb;
        vec3 dirt=tr*mix(.62,1.02,smoothstep(.0,.3,ao))*vec3(1.06,1.,.88); cc=mix(cc,vec3(.085,.105,.030)*(.6+.9*fine),(1.-smoothstep(.2,1.1,ao+e))*.55*(1.-t)); cc=mix(cc,dirt,t*.95);` : ''}
        diffuseColor.rgb*=cc;`)
      .replace('#include <roughnessmap_fragment>', 'float roughnessFactor=ruf;')
      .replace('#include <normal_fragment_maps>', `
        vec3 tn=side(uCliffN,vec2(1./31.),w).xyz*2.-1.; vec3 tan1=normalize(mix(vec3(1.,0.,0.),vec3(0.,0.,1.),step(.5,w))); vec3 up2=normalize(vec3(0.,1.,0.)-gn*gn.y+1e-4);
        vec3 bn=(tan1*tn.x+up2*tn.y)*1.35*(1.-g)*(1.-.5*vine)+vec3(fi-.5,0.,fine-.5)*mix(1.1*vine,.30,g)+(tan1*(st2-.5)*.9)*(1.-g);
        ${ridge ? 'float gx=vOff+e*.3; bn+=t*(vec3(gx*3.0,0.,0.)+(vec3(tr.r,0.,tr.g)-.33)*1.6);' : ''} normal=normalize(normal+(viewMatrix*vec4(bn,0.)).xyz);`); });

  // ---- the ridge, in chunks with three levels of detail
  const cols = []; for (let d = 0; d < 270; d += d < 8 ? 0.5 : d < 20 ? 1 : d < 50 ? 2.5 : d < 130 ? 4 : 9) cols.push(d);
  const off = [...cols.slice(1).reverse().map(d => -d), ...cols], W = off.length, ridgeMat = landMat(true, 0.02), chunks = [];
  for (let s0 = S0; s0 < S1; s0 += 100) {
    const rows = 101, HH = rows + 2, all = new Float32Array(W * HH * 3);
    for (let j = 0; j < HH; j++) for (let i = 0; i < W; i++) { const s = s0 + j - 1, x = trailX(s) + off[i], k = (j * W + i) * 3; all[k] = x; all[k + 1] = height(x, -s); all[k + 2] = -s; }
    const pos = all.slice(W * 3, W * 3 * (rows + 1)), nor = new Float32Array(W * rows * 3), o = new Float32Array(W * rows), idx = [], ranges = [], a = new THREE.Vector3(), b = new THREE.Vector3();
    for (let j = 0; j < rows; j++) for (let i = 0; i < W; i++) { const k = j * W + i, l = ((j + 1) * W + Math.max(0, i - 1)) * 3, r = ((j + 1) * W + Math.min(W - 1, i + 1)) * 3, u = (j * W + i) * 3, d = ((j + 2) * W + i) * 3; a.set(all[r] - all[l], all[r + 1] - all[l + 1], all[r + 2] - all[l + 2]); b.set(all[d] - all[u], all[d + 1] - all[u + 1], all[d + 2] - all[u + 2]); a.cross(b).normalize(); nor.set([a.x, a.y, a.z], k * 3); o[k] = off[i]; }
    for (const st of [1, 2, 4]) { const start = idx.length, C = []; for (let i = 0; i < W; i += st) C.push(i); if (C.at(-1) !== W - 1) C.push(W - 1); for (let j = 0; j < rows - 1; j += st) for (let c = 0; c < C.length - 1; c++) { const k = j * W + C[c], k2 = j * W + C[c + 1], w = st * W; idx.push(k, k2, k + w, k2, k2 + w, k + w); } ranges.push([start, idx.length - start]); }
    const m = new THREE.Mesh(geometry(pos, idx, { normal: [nor, 3], off: [o, 1] }), ridgeMat); m.receiveShadow = true; scene.add(m); chunks.push({ s: s0 + 50, g: m.geometry, ranges });
  }

  // ---- plateaus, stacks and arches
  const farMat = landMat(false, 0.06), stackMat = landMat(false, 0.0), X0 = -3600, X1 = 3400, Z0 = 900, Z1 = -6800, st = 16;
  { const nx = Math.floor((X1 - X0) / st), nz = Math.floor((Z0 - Z1) / st), pos = new Float32Array(nx * nz * 3), idx = [];
    for (let j = 0; j < nz; j++) for (let i = 0; i < nx; i++) { const x = X0 + i * st, z = Z0 - j * st, k = j * nx + i; pos.set([x + 10 * noise(x / 24, z / 24), farHeight(x, z), z + 10 * noise(x / 24 + 9, z / 24)], k * 3); }
    for (let j = 0; j < nz - 1; j++) for (let i = 0; i < nx - 1; i++) { const k = j * nx + i; if (Math.max(pos[k * 3 + 1], pos[k * 3 + 4], pos[(k + nx) * 3 + 1], pos[(k + nx) * 3 + 4]) > -25) idx.push(k, k + 1, k + nx, k + 1, k + nx + 1, k + nx); }
    scene.add(new THREE.Mesh(geometry(pos, idx), farMat)); }
  for (const near of [true, false]) { const A = near ? 64 : 32, B = near ? 56 : 26, pos = [], idx = []; for (const o of stacks) { if (o.near !== near) continue; const base = pos.length / 3; for (let j = 0; j <= B; j++) for (let i = 0; i <= A; i++) { pos.push(...stackPoint(o, (i % A) / A * 6.28318, j / B)); if (j < B && i < A) { const k = base + j * (A + 1) + i; idx.push(k, k + A + 1, k + 1, k + 1, k + A + 1, k + A + 2); } } } scene.add(new THREE.Mesh(geometry(pos, idx), stackMat)); }
  const plants = []; // [x, y, z, size, kind, tint, tall?]
  const arch = (x, y, z, span, rise, r, yaw, cast) => { const A = 90, B = 34, pos = [], idx = [], ph = x * 0.37 + z, cy0 = Math.cos(yaw), sy0 = Math.sin(yaw);
    const P = (t, a) => { const thick = r * (1.65 - 0.8 * Math.sin(t)), k = t * 6, n = thick * (1 + 0.6 * fbm(k * 0.5 + ph, Math.cos(a) * 1.3 + Math.sin(a) * 2, 4) + 0.22 * Math.abs(noise(k * 2.2 + ph, Math.cos(a) * 3 + 7 * Math.sin(a)))), c = Math.cos(a) * n, q = Math.sin(a) * n; return [Math.cos(t) * (span + c), Math.sin(t) * (rise + c), q]; };
    for (let i = 0; i <= A; i++) for (let j = 0; j <= B; j++) { pos.push(...P(i / A * Math.PI, (j % B) / B * 6.28318)); if (i < A && j < B) { const k = i * (B + 1) + j; idx.push(k, k + B + 1, k + 1, k + 1, k + B + 1, k + B + 2); } }
    const m = new THREE.Mesh(geometry(pos, idx), stackMat); m.position.set(x, y, z); m.rotation.y = yaw; m.castShadow = cast; m.receiveShadow = cast; scene.add(m);
    for (let i = 0; i < (cast ? 26 : 60); i++) { const t = 0.35 + rand() * 2.45, a = (rand() - 0.5) * 2.2, p = P(t, a); plants.push([x + p[0] * cy0 + p[2] * sy0, y + p[1] - 0.4, z - p[0] * sy0 + p[2] * cy0, r * (0.12 + rand() * 0.16), rand() * 2 | 0, rand()]); } };
  for (const s of ARCHES) arch(trailX(s), crestY(s) - 9, -s, 15, 21, 3.4, -Math.atan((trailX(s - 5) - trailX(s + 5)) / 10), true);
  arch(-560, -5, -2450, 95, 190, 26, 0.5, false); arch(520, -5, -1700, 60, 120, 17, -0.6, false); arch(330, -5, -3750, 85, 170, 24, 0.2, false); arch(-480, -5, -1250, 55, 125, 15, 0.9, false);

  // ---- jungle: down the ridge sides, over the stacks and along the plateau rims
  for (let c = 0; c < 17; c++) for (let i = 0, made = 0; i < 2600 && made < (low ? 300 : 620); i++) { const s = c * 200 + rand() * 200 - 60, a = 35 + Math.pow(rand(), 0.8) * 165, d = rand() < 0.5 ? -a : a, x = trailX(s) + d, y = height(x, -s);
    if (y < 4 || fbm(x / 42, s / 42, 2) + smooth(36, 66, a) * 0.75 < 0.27) continue; const sl = Math.abs(height(x + 2, -s) - height(x - 2, -s)) / 4; if (sl > 3.4 && rand() < 0.5) continue;
    const k = lerp(1.1, 3.3, smooth(38, 85, a)) * (0.65 + rand() * 0.85), q = rand(); plants.push([x, y - k * 0.3, -s, k, q < 0.4 ? 0 : q < 0.72 ? 1 : q < 0.86 ? 2 : 3, rand()]); made++; }
  for (const o of stacks) for (let i = 0, m = (o.near ? 74 : 34) * (low ? 0.5 : 1); i < m; i++) { const top = rand() < 0.42, p = stackPoint(o, rand() * 6.283, top ? 0.89 + rand() * 0.1 : Math.pow(rand(), 1.25) * 0.88); if (p[1] < 7) continue; plants.push([p[0], p[1] - 0.8, p[2], (top ? 0.10 + rand() * 0.10 : 0.06 + rand() * 0.075) * Math.min(o.r, 26) + 0.8, top && rand() < 0.2 ? 2 : rand() * 2 | 0, rand()]); }
  const bins = new Map(); for (const p of plants) { const k = `${Math.floor(-p[2] / 220)}|${p[0] < trailX(clamp(-p[2], 0, LENGTH)) ? 0 : 1}|${Math.abs(p[0] - trailX(clamp(-p[2], 0, LENGTH))) > 270 ? 1 : 0}|${p[4]}`; (bins.get(k) || bins.set(k, []).get(k)).push(p); }
  const M4 = new THREE.Matrix4(), Qt = new THREE.Quaternion(), V = new THREE.Vector3(), Sc = new THREE.Vector3(), Eu = new THREE.Euler(), col = new THREE.Color(), groves = [];
  const plant = (geo, mat, list, tint = t => [0.34 + t * 0.34, 0.42 + t * 0.24, 0.24 + t * 0.14]) => { const m = new THREE.InstancedMesh(geo, mat, list.length); list.forEach((t, i) => { const q = (t[5] * 97) % 1; m.setMatrixAt(i, M4.compose(V.set(t[0], t[1], t[2]), Qt.setFromEuler(Eu.set((q - 0.5) * 0.3, t[5] * 40, (t[5] - 0.5) * 0.3)), Sc.set(t[3], t[3] * (0.8 + q * 0.45), t[3]))); m.setColorAt(i, col.setRGB(...(t[6] || tint(q)))); }); m.computeBoundingSphere(); scene.add(m); return m; };
  for (const L of bins.values()) { const hi = plant(TREES[L[0][4]].hi, leafMaterial, L), lo = new THREE.InstancedMesh(TREES[L[0][4]].lo, leafMaterial, L.length); lo.instanceMatrix = hi.instanceMatrix; lo.instanceColor = hi.instanceColor; lo.boundingSphere = hi.boundingSphere; hi.castShadow = hi.receiveShadow = true; scene.add(lo); groves.push({ hi, lo, c: hi.boundingSphere.center, r: hi.boundingSphere.radius }); }
  for (let c = 0; c < 10; c++) { const L = []; for (let i = 0; i < 16000 && L.length < (low ? 1500 : 3300); i++) { const x = X0 + (c % 2 + rand()) * (X1 - X0) / 2, z = 500 - ((c >> 1) + rand()) * 1300, y = farHeight(x, z); if (y < 14 || fbm(x / 160, z / 160, 2) < -0.34) continue; const k = 6 + rand() * 8; L.push([x, y - k * 0.35, z, k, 0, rand()]); } for (const [g, f] of [[CANOPY, l => l[2] > -3000 && Math.abs(l[0]) < 1300], [CANOPY_FAR, l => !(l[2] > -3000 && Math.abs(l[0]) < 1300)]]) { const K = L.filter(f); if (K.length) plant(g, leafMaterial, K); } }

  // ---- boulders by the trail
  const rocks = []; { const L = []; for (let s = 90; s < LENGTH - 40; s += 9 + rand() * 13) {
      if (JUMPS.some(j => s > j.s - 24 && s < j.s + 55) || ARCHES.some(a => Math.abs(a - s) < 14)) continue;
      const d = (rand() < 0.5 ? -1 : 1) * (2.1 + rand() * rand() * 17), r = 0.28 + rand() * rand() * 1.0, x = trailX(s) + d; L.push([x, height(x, -s) - r * 0.35, -s, r * 1.1, 0, rand(), [1, 1, 1]]); rocks.push({ x, z: -s, r: r * 0.95 }); }
    const g = new THREE.IcosahedronGeometry(1, 3), p = g.attributes.position, q = g.attributes.normal; for (let i = 0; i < p.count; i++) { let x = p.getX(i), y = p.getY(i), z = p.getZ(i); for (const [a, b, c, d] of [[1, 0, 0, 0.74], [-0.7, 0.3, 0.65, 0.7], [0.2, 0.95, 0.1, 0.62], [-0.3, 0.2, -0.93, 0.72], [0.55, 0.4, 0.73, 0.78]]) { const t = x * a + y * b + z * c - d; if (t > 0) { x -= a * t * 0.9; y -= b * t * 0.9; z -= c * t * 0.9; } } const e = 1 + 0.16 * fbm(x * 3 + z, y * 3 + z * 2, 3); p.setXYZ(i, x * e, y * e, z * e); } g.computeVertexNormals();
    const m = plant(g, lit(new THREE.MeshStandardMaterial({ roughness: 0.9 }), s => { s.uniforms.uMoss = { value: moss }; s.fragmentShader = s.fragmentShader.replace('void main() {', 'uniform sampler2D uMoss;\nvoid main() {').replace('#include <color_fragment>', `vec3 a1=texture2D(uMoss,vWp.xy*.37).rgb,a2=texture2D(uMoss,vWp.zy*.37).rgb,a3=texture2D(uMoss,vWp.xz*.37).rgb; vec3 fn=abs(normalize(cross(dFdx(vWp),dFdy(vWp)))); fn/=fn.x+fn.y+fn.z; vec3 rk=a1*fn.z+a2*fn.x+a3*fn.y; diffuseColor.rgb*=mix(vec3(dot(rk,vec3(.33))),rk,.5)*1.55;`); }), L); m.castShadow = m.receiveShadow = true; }

  // ---- ground cover: plants live in a tile that wraps around the camera
  const uCentre = { value: new THREE.Vector2() }, qv = low ? 0.4 : 1;
  const cover = (count, tile, geo, kind, wide, tall) => {
    const g = new THREE.InstancedBufferGeometry(); g.setAttribute('position', geo.p); g.setIndex(geo.i || null); if (geo.uv) g.setAttribute('fuv', geo.uv); g.setAttribute('normal', geo.n || new THREE.Float32BufferAttribute(new Float32Array(geo.p.count * 3).fill(1), 3));
    const seed = new Float32Array(count * 4), r = rng(count + kind.length); for (let i = 0; i < count; i++) seed.set([r() * tile, r() * tile, r(), r()], i * 4); g.setAttribute('seed', new THREE.InstancedBufferAttribute(seed, 4)); g.instanceCount = count;
    const K = { grass: 0, flower: 1, seed: 2, fern: 3, stone: 4 }[kind], m = new THREE.MeshLambertMaterial({ side: THREE.DoubleSide });
    lit(m, s => { Object.assign(s.uniforms, { uPath, uCentre, uAtlas: { value: ATLAS } });
      s.vertexShader = s.vertexShader.replace('#include <common>', `#include <common>
        attribute vec4 seed; ${K === 3 ? 'attribute vec2 fuv; varying vec2 vF;' : ''} varying vec3 vC; varying float vTip; uniform vec2 uCentre; uniform sampler2D uNoise; uniform float time; ${COURSE_GLSL} ${GRASS_COLOR}`)
        .replace('#include <beginnormal_vertex>', `const float T=${tile.toFixed(1)}; vec2 gp=uCentre+mod(seed.xy-uCentre,T)-T*.5; vec4 q=pathAt(-gp.y); float gy=groundAt(gp,q);
          float gd=gp.x-q.x; vec3 gn=normalize(vec3(q.w*gd/sqrt(gd*gd+q.z*q.z),1.,-.115)); vec3 objectNormal=${K === 4 ? 'normalize(normal+gn*.3)' : 'gn'};`)
        .replace('#include <begin_vertex>', `
          float off=abs(gp.x-q.x), patchy=texture2D(uNoise,gp*.03).a, tuft=texture2D(uNoise,gp*.13).r, ang=seed.z*6.283;
          float k=(1.-smoothstep(T*.36,T*.5,length(gp-uCentre)))*(1.-smoothstep(42.,49.,off)); float wide=${wide.toFixed(4)}*(.7+.6*seed.z), hgt=${tall.toFixed(3)}*(.6+.7*seed.w); vTip=position.y;
          ${K === 0 ? 'k*=smoothstep(.12,.5,off+(tuft-.5)*.5+seed.w*.2); hgt=' + tall.toFixed(3) + '*(.35+.7*seed.w)*(.35+1.25*patchy*patchy+1.1*smoothstep(.55,.85,tuft))*(.5+.5*smoothstep(.2,3.,off));' : ''}
          ${K === 1 ? 'float zn=texture2D(uNoise,gp*.013).r*.55+texture2D(uNoise,gp*.07).g*.45+.14*(1.-smoothstep(150.,620.,-gp.y)); k*=step(seed.z,smoothstep(.48,.70,zn)*.95)*smoothstep(.3,.9,off);' : ''}
          ${K === 2 ? 'k*=step(seed.z,smoothstep(.42,.72,tuft*.5+patchy*.5)*.9)*smoothstep(.35,1.1,off);' : ''}
          ${K === 3 ? 'k*=step(seed.z,smoothstep(.45,.7,patchy)*.9+.35*smoothstep(12.,34.,off))*smoothstep(1.6,3.2,off);' : ''}
          ${K === 4 ? 'k*=step(off,.12+1.1*seed.z*seed.z+.1)*(.3+1.6*seed.w*seed.w*seed.w); hgt=wide*.75;' : ''}
          vec3 lp=${K === 3 ? 'position*wide' : 'vec3(position.x*wide,position.y*hgt,position.z*wide)'}*k; lp.xz=mat2(cos(ang),-sin(ang),sin(ang),cos(ang))*lp.xz;
          float gust=texture2D(uNoise,gp*.012-vec2(.05,.02)*time).g; ${K === 4 ? '' : `float bh=${K === 3 ? 'position.y*.35' : 'position.y*position.y'}; float wv=sin(time*2.6+gp.x*.35+gp.y*.22)*.4+sin(time*5.1+gp.x*1.3)*.15; lp.xz+=bh*hgt*k*(vec2(cos(ang),sin(ang))*${K === 0 ? '.55' : '.15'}+vec2(.55,.18)*(wv+gust*1.5-.4)); lp.y-=bh*hgt*k*gust*.22;`}
          vec3 transformed=vec3(gp.x,gy-${K === 4 ? '.004' : '.02'},gp.y)+lp; vec3 base=grassColor(gp);
          ${K === 0 ? 'vC=base*mix(.34,1.75,position.y)*(.72+.55*seed.z)*(.85+.4*gust); vC=mix(vC,vec3(.21,.185,.075),position.y*step(.86,seed.w)*.75); vC=mix(vC,vec3(.125,.145,.045),(1.-smoothstep(.3,1.3,off))*.4*position.y);' : ''}
          ${K === 1 ? 'float hue=texture2D(uNoise,gp*.021+.3).b+(fract(seed.w*7.3)-.5)*.22; vec3 fc=hue<.46?vec3(.115,.13,.52):hue<.58?vec3(.60,.58,.52):hue<.70?vec3(.60,.20,.045):vec3(.58,.40,.05); vC=position.y>.8?fc*(.75+.5*seed.z):base*.8;' : ''}
          ${K === 2 ? 'vC=mix(base*.9,vec3(.34,.27,.14),smoothstep(.2,.8,position.y))*(.8+.4*seed.z);' : ''}
          ${K === 3 ? 'vF=fuv; vC=vec3(.72,.95,.60)*(.35+.9*length(position.xz))*(.75+.5*seed.w);' : ''}
          ${K === 4 ? 'vC=mix(vec3(.19,.165,.13),vec3(.36,.34,.30),fract(seed.w*9.1))*(.7+.4*position.y);' : ''}`);
      s.fragmentShader = s.fragmentShader.replace('#include <common>', `#include <common>\n varying vec3 vC; varying float vTip; ${K === 3 ? 'varying vec2 vF; uniform sampler2D uAtlas;' : ''}`).replace('#include <color_fragment>', K === 3 ? 'vec4 at=texture2D(uAtlas,vF); if(at.a<.4) discard; diffuseColor.rgb=at.rgb*vC;' : 'diffuseColor.rgb=vC;').replace('#include <normal_fragment_begin>', 'vec3 normal=normalize(vNormal); vec3 nonPerturbedNormal=normal;')
        .replace('reflectedLight.directDiffuse*=sv;', `${K === 4 ? '' : 'reflectedLight.directDiffuse+=diffuseColor.rgb*vec3(1.5,1.25,.55)*(.16+1.5*pow(max(dot(normalize(vWp-cameraPosition),SUN),0.),4.))*clamp(vTip,0.,1.);'} reflectedLight.directDiffuse*=sv;`); }, 1.35);
    const mesh = new THREE.Mesh(g, m); mesh.frustumCulled = false; mesh.receiveShadow = true; scene.add(mesh); };
  const attr = (a, k) => new THREE.Float32BufferAttribute(a, k), blade = { p: attr([-1, 0, 0, 1, 0, 0, -0.75, 0.5, 0, 0.75, 0.5, 0, 0, 1, 0], 3), i: [0, 1, 3, 0, 3, 2, 2, 3, 4] };
  const head = (() => { const p = [-0.12, 0, 0, 0.12, 0, 0, 0, 0.9, 0, 0, 0.9, 0], ix = [0, 1, 2]; for (let i = 0; i < 8; i++) { const a = i / 8 * 6.283, r = i % 2 ? 0.55 : 1.05; p.push(Math.cos(a) * r, 0.93 + Math.sin(a) * r * 0.06, Math.sin(a) * r); ix.push(3, 4 + (i + 1) % 8, 4 + i); } return { p: attr(p, 3), i: ix }; })();
  const seedy = { p: attr([-0.18, 0, 0, 0.18, 0, 0, 0, 0.8, 0, -1, 0.78, 0, 0, 0.66, 0, 1, 0.8, 0, 0, 1.05, 0, 0, 0.68, -1, 0, 0.8, 1], 3), i: [0, 1, 2, 3, 4, 5, 3, 5, 6, 7, 4, 8, 7, 8, 6] }, fc = frondClump(41, 9, 1, 0.42, 0, 0.2, 3), sg = new THREE.IcosahedronGeometry(1, 0);
  cover(Math.round(48000 * qv), 13, blade, 'grass', 0.0062, 0.26); cover(Math.round(125000 * qv), 34, blade, 'grass', 0.0088, 0.40); cover(Math.round(105000 * qv), 98, blade, 'grass', 0.032, 0.42); cover(Math.round(42000 * qv), 78, head, 'flower', 0.027, 0.38); cover(Math.round(17000 * qv), 60, seedy, 'seed', 0.016, 0.62);
  cover(Math.round(3000 * qv), 96, { p: fc.attributes.position, uv: fc.attributes.uv }, 'fern', 0.62, 0.5); cover(Math.round(9000 * qv), 56, { p: sg.attributes.position, n: sg.attributes.normal }, 'stone', 0.045, 1);

  // ---- sea
  const sea = new THREE.Mesh(new THREE.PlaneGeometry(40000, 40000).rotateX(-Math.PI / 2), new THREE.ShaderMaterial({ uniforms: shared,
    vertexShader: 'varying vec3 w; void main(){ vec4 p=modelMatrix*vec4(position,1.); w=p.xyz; gl_Position=projectionMatrix*viewMatrix*p; }',
    fragmentShader: `varying vec3 w; ${LIGHT_GLSL}
      vec2 wv(vec2 p,float k,vec2 d){ vec4 a=texture2D(uNoise,p*k+d*time); return a.rg-.5; }
      void main(){ vec3 e=cameraPosition-w; float D=length(e); e/=D; vec2 p=w.xz; float fl=1./(1.+D*.0009);
        vec2 s=wv(p,.0047,vec2(.0021,.0011))*.9+wv(p.yx,.0137,vec2(-.004,.003))*.8+wv(p,.043,vec2(.008,-.006))*.6*fl+wv(p.yx,.13,vec2(-.013,.011))*.45*fl*fl; vec3 n=normalize(vec3(s.x*.62*(.3+.7*fl),1.,s.y*.62*(.3+.7*fl)));
        float sun=sunAt(vec3(p.x,1.,p.y)), c=landAt(p).b; float F=.025+.975*pow(1.-max(dot(n,e),0.),5.); vec3 R=reflect(-e,n); R.y=abs(R.y)+.02; vec3 refl=min(skyAt(normalize(R)),vec3(1.4));
        vec3 deep=mix(vec3(.004,.034,.046),vec3(.014,.125,.125),smoothstep(.01,.42,c)); deep*=.45+.75*sun; vec3 col=mix(deep,refl,F*.9); col+=vec3(1.,.74,.45)*pow(max(dot(R,SUN),0.),220.)*3.*sun;
        // surf: bands roll in and break up toward the land
        float f1=texture2D(uNoise,p*.021+time*.003).r,f2=texture2D(uNoise,p*.083-time*.008).g,f3=texture2D(uNoise,p*.31+time*.01).b; float ph=c*15.-time*.42+f1*5.; float band=pow(.5+.5*sin(ph),5.)*smoothstep(.015,.12,c)*(1.-smoothstep(.55,.8,c)*.3);
        float lace=smoothstep(.40,.78,f2*.6+f3*.45); float surf=clamp(band*1.35*lace*1.5+smoothstep(.34,.58,c+(f1-.5)*.3)*(.35+.9*lace),0.,1.); surf=max(surf,smoothstep(.80,.93,f1*.62+f2*.42)*.45*lace);
        col=mix(col,vec3(.66,.72,.75)*(.42+.75*sun),surf*.93); gl_FragColor=vec4(haze(col,w),1.); }` })); sea.frustumCulled = false; scene.add(sea);

  // ---- waterfalls down the steepest plateau walls, with spray at their feet
  const mist = [];
  { const pos = [], uv = [], idx = []; let made = 0;
    for (let t = 0; t < 60000 && made < 11; t++) { const s = 200 + rand() * 3600, sd = rand() < 0.75 ? -1 : 1, x = trailX(Math.min(s, LENGTH)) + sd * (330 + rand() * 1100), z = -s, y = farHeight(x, z); if (y < 110) continue;
      const gx = farHeight(x + 6, z) - farHeight(x - 6, z), gz = farHeight(x, z + 6) - farHeight(x, z - 6), l = Math.hypot(gx, gz); if (l < 3 || l > 14 || gx * sd < 0.6 * l) continue;
      const dx = -gx / l, dz = -gz / l; if (farHeight(x + dx * 75, z + dz * 75) > 15) continue; const b = pos.length / 3, w = 4 + rand() * 7; let top = y;
      for (let i = 0; i <= 18; i++) { const px = x + dx * (i * 5 + 5), pz = z + dz * (i * 5 + 5); top = Math.min(top, Math.max(-2, farHeight(px, pz) + 6)); const v = i / 18, ww = w * (1 + v * 0.9); for (const q of [-1, 1]) { pos.push(px + 9 * dx - dz * ww * q, top, pz + 9 * dz + dx * ww * q); uv.push(q * 0.5 + 0.5 + made * 3, top); } if (i < 18) { const k = b + i * 2; idx.push(k, k + 1, k + 2, k + 1, k + 3, k + 2); } }
      for (let i = 0; i < 3; i++) mist.push([x + dx * 105 + (rand() - 0.5) * 40, 12 + rand() * 26, z + dz * 105 + (rand() - 0.5) * 40, 26 + rand() * 24]); made++; }
    const m = new THREE.Mesh(geometry(pos, idx, { uv: [uv, 2], normal: [pos.map(() => 0), 3] }), new THREE.ShaderMaterial({ transparent: true, depthWrite: false, side: THREE.DoubleSide, uniforms: shared, vertexShader: 'varying vec2 u; varying vec3 w; void main(){ u=uv; w=position; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.); }',
      fragmentShader: `varying vec2 u; varying vec3 w; ${LIGHT_GLSL} void main(){ float x=fract(u.x); float n=texture2D(uNoise,vec2(u.x*.42,u.y*.0055+time*.085)).r*.55+texture2D(uNoise,vec2(u.x*1.3,u.y*.012+time*.15)).g*.5; float a=smoothstep(0.,.35,x+(n-.5)*.4)*smoothstep(1.,.65,x-(n-.5)*.4)*smoothstep(.28,.66,n+.1); gl_FragColor=vec4(haze(vec3(.62,.69,.74)*(.5+.65*sunAt(w))*(.75+.5*n),w),a*.92); }` })); m.renderOrder = 3; scene.add(m); }

  // ---- mist: soft where it meets the land, lit and shaded like everything else
  { const count = low ? 110 : 250; for (let i = mist.length; i < count; i++) { const t = rand(), s = 60 + rand() * 4300, S = Math.min(s, LENGTH), size = t < 0.5 ? 26 + rand() * 46 : 60 + rand() * 120, d = (rand() < 0.5 ? -1 : 1) * (t < 0.5 ? 95 + rand() * 190 : 290 + rand() * 1300), top = crestY(S); mist.push([trailX(S) + d, 8 + rand() * rand() * Math.max(12, Math.min(260, top - 85 - size * 0.7)), -s, size]); }
    mist.sort((a, b) => a[2] - b[2]); const g = new THREE.InstancedBufferGeometry(); g.setAttribute('position', attr([-1, -1, 0, 1, -1, 0, 1, 1, 0, -1, 1, 0], 3)); g.setIndex([0, 1, 2, 0, 2, 3]); g.setAttribute('c', new THREE.InstancedBufferAttribute(new Float32Array(mist.flat()), 4)); g.setAttribute('e', new THREE.InstancedBufferAttribute(Float32Array.from(mist, rand), 1)); g.instanceCount = mist.length;
    const m = new THREE.Mesh(g, new THREE.ShaderMaterial({ transparent: true, depthWrite: false, uniforms: shared,
      vertexShader: 'attribute vec4 c; attribute float e; varying vec2 u; varying float E,D; varying vec3 w; uniform float time; void main(){ u=position.xy; E=e; vec4 p=viewMatrix*vec4(c.xyz+vec3(sin(time*.03+e*9.)*24.,0.,0.),1.); p.xy+=position.xy*c.w*vec2(1.55,.85); D=-p.z; w=(inverse(viewMatrix)*p).xyz; gl_Position=projectionMatrix*p; }',
      fragmentShader: `varying vec2 u; varying float E,D; varying vec3 w; ${LIGHT_GLSL} void main(){ float r=length(u); if(r>1.) discard; vec2 q=u*vec2(1.,.62); float n=texture2D(uNoise,q*.15+E*7.+time*.0016).r*.6+texture2D(uNoise,q*.42+E*3.-time*.003).g*.32+texture2D(uNoise,q*1.1+E).b*.14; float a=smoothstep(.42,.95,n+(1.-r)*.62-.22)*smoothstep(1.,.5,r)*smoothstep(30.,170.,D)*.66;
        a*=smoothstep(0.,16.,w.y+(n-.5)*14.)*mix(.35,1.,smoothstep(0.,34.,w.y-landAt(w.xz).a)); float s=sunAt(w+vec3(0.,6.,0.)); float f=pow(max(dot(normalize(w-cameraPosition),SUN),0.),6.); vec3 c=mix(vec3(.23,.305,.37),vec3(.80,.72,.62)*(.85+.9*f),s*clamp(.45+u.y*.35+u.x*.25+(n-.5)*1.3,0.,1.)); gl_FragColor=vec4(haze(c,w),a); }` })); m.frustumCulled = false; m.renderOrder = 5; scene.add(m); }

  // ---- finish gate
  { const s = LENGTH, x = trailX(s), y = height(x, -s), red = lit(new THREE.MeshStandardMaterial({ color: 0xb5121d, roughness: 0.6 }));
    for (const d of [-4.5, 4.5]) { const h = height(x + d, -s), p = new THREE.Mesh(new THREE.CylinderGeometry(0.13, 0.16, 6 + y - h, 12), red); p.position.set(x + d, (y + 5 + h) / 2, -s); p.castShadow = true; scene.add(p); }
    const c = document.createElement('canvas'); c.width = 1024; c.height = 128; const k = c.getContext('2d'); k.fillStyle = '#b5121d'; k.fillRect(0, 0, 1024, 128); k.fillStyle = '#fff'; k.font = '900 96px system-ui'; k.textAlign = 'center'; k.textBaseline = 'middle'; k.fillText('FINISH', 512, 68); const t = new THREE.CanvasTexture(c); t.colorSpace = THREE.SRGBColorSpace;
    const b = new THREE.Mesh(new THREE.PlaneGeometry(9, 1.15), lit(new THREE.MeshStandardMaterial({ map: t, side: THREE.DoubleSide, roughness: 0.8 }), null, 1)); b.position.set(x, y + 5, -s); b.castShadow = true; scene.add(b); }

  // ---- dust and torn grass behind the wheels
  const PN = 140, pp = new Float32Array(PN * 4), pq = new Float32Array(PN * 2), parts = Array.from({ length: PN }, () => ({ life: 0 })); let next = 0;
  const pg = new THREE.InstancedBufferGeometry(); pg.setAttribute('position', attr([-1, -1, 0, 1, -1, 0, 1, 1, 0, -1, 1, 0], 3)); pg.setIndex([0, 1, 2, 0, 2, 3]); const pa = new THREE.InstancedBufferAttribute(pp, 4), qa = new THREE.InstancedBufferAttribute(pq, 2); pa.usage = qa.usage = THREE.DynamicDrawUsage; pg.setAttribute('c', pa); pg.setAttribute('q', qa); pg.instanceCount = PN;
  const pm = new THREE.Mesh(pg, new THREE.ShaderMaterial({ transparent: true, depthWrite: false, uniforms: shared, vertexShader: 'attribute vec4 c; attribute vec2 q; varying vec2 u,vq; varying vec3 w; void main(){ u=position.xy; vq=q; w=c.xyz; vec4 p=viewMatrix*vec4(c.xyz,1.); p.xy+=position.xy*c.w; gl_Position=projectionMatrix*p; }',
    fragmentShader: `varying vec2 u,vq; varying vec3 w; ${LIGHT_GLSL} void main(){ float r=length(u); float s=.45+.75*sunAt(w); if(vq.y>.5){ if(r>.8) discard; gl_FragColor=vec4((vq.y>1.5?vec3(.07,.12,.03):vec3(.16,.12,.075))*s,vq.x>.05?1.:0.); return; } float n=texture2D(uNoise,u*.13+w.xz*.05).r; gl_FragColor=vec4(vec3(.50,.42,.31)*s,smoothstep(1.,.1,r)*smoothstep(.25,.8,n+.08)*vq.x*.34); }` })); pm.frustumCulled = false; pm.renderOrder = 6; scene.add(pm);
  const kick = (x, y, z, vx, vz, count, force, dirt) => { for (let i = 0; i < count; i++) { const p = parts[next++ % PN], chunk = Math.random() < 0.4; Object.assign(p, { x: x + (Math.random() - 0.5) * 0.2, y: y + 0.06, z: z + (Math.random() - 0.5) * 0.3, vx: vx * (chunk ? 0.45 : 0.12) + (Math.random() - 0.5) * 1.6 * force, vz: vz * (chunk ? 0.45 : 0.12) + (Math.random() - 0.5) * 1.6 * force, vy: (chunk ? 1.4 + Math.random() * 2.4 : 0.3 + Math.random() * 0.7) * force, life: chunk ? 0.7 : 1.1, max: chunk ? 0.7 : 1.1, size: chunk ? 0.012 + Math.random() * 0.02 : 0.10 + Math.random() * 0.14, kind: chunk ? (dirt ? 1 : 2) : 0, a: dirt ? 1 : 0.35 }); } };

  return { env, sun, rocks, sunlight, kick, update(eye, fx, fz, focus, dt) {
    uCentre.value.set(eye.x + fx * 11, eye.z + fz * 11); dome.position.copy(eye); sun.target.position.copy(focus); sun.position.copy(focus).addScaledVector(SUN, 250);
    for (const c of chunks) { const d = Math.abs(c.s + eye.z), r = c.ranges[d < 260 ? 0 : d < 700 ? 1 : 2]; c.g.setDrawRange(r[0], r[1]); }
    for (const g of groves) { const near = g.c.distanceTo(eye) - g.r < (low ? 80 : 130); g.hi.visible = near; g.lo.visible = !near; }
    parts.forEach((p, i) => { if (p.life > 0) { p.life -= dt; if (p.kind) p.vy -= 9.8 * dt; else { p.size += dt * 0.75; p.vx *= 1 - 2 * dt; p.vz *= 1 - 2 * dt; } p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt; } const l = Math.max(0, p.life / (p.max || 1)); pp.set(p.life > 0 ? [p.x, p.y, p.z, p.size] : [0, -999, 0, 0], i * 4); pq.set([l * l * (p.a || 0), p.kind || 0], i * 2); }); pa.needsUpdate = qa.needsUpdate = true; } };
}
