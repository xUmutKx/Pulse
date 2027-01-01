// The course: one ridge running along -z. `s` is the distance down the course (s = -z).
// Path values are baked into arrays that the grass shader reads too, so wheels, ground and grass agree.
export const LENGTH = 2900, S0 = -120, S1 = LENGTH + 420, STEP = 0.5;
export const N = Math.round((S1 - S0) / STEP) + 1;
export const JUMPS = [
  { s: 330, h: 1.3, drop: 1.0 }, { s: 610, h: 1.7, drop: 2.2 }, { s: 905, h: 1.5, drop: 1.4 },
  { s: 1190, h: 2.0, drop: 3.2 }, { s: 1470, h: 1.5, drop: 1.6 }, { s: 1790, h: 2.1, drop: 3.4 },
  { s: 2060, h: 1.6, drop: 1.6 }, { s: 2330, h: 2.2, drop: 3.8 }, { s: 2610, h: 1.8, drop: 2.4 },
];
export const ARCHES = [1330, 2200];

export const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v));
export const lerp = (a, b, t) => a + (b - a) * t;
export const smooth = (a, b, v) => { const t = clamp((v - a) / (b - a)); return t * t * (3 - 2 * t); };
export function rng(seed) {
  return () => { seed = (seed + 0x6d2b79f5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
}
function hash(x, y) { let h = Math.imul(x, 374761393) + Math.imul(y, 668265263); h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; }
export function noise(x, y) {
  const i = Math.floor(x), j = Math.floor(y); let f = x - i, g = y - j; f = f * f * (3 - 2 * f); g = g * g * (3 - 2 * g);
  return lerp(lerp(hash(i, j), hash(i + 1, j), f), lerp(hash(i, j + 1), hash(i + 1, j + 1), f), g) * 2 - 1;
}
export function fbm(x, y, o = 4) { let a = 0.5, r = 0; for (let i = 0; i < o; i++) { r += a * noise(x, y); x = x * 2.03 + 17.1; y = y * 2.03 + 9.7; a *= 0.5; } return r; }

// path: [trail x, crest y, crest roundness, side steepness] for every STEP
export const path = new Float32Array(N * 4);
for (let i = 0; i < N; i++) {
  const s = S0 + i * STEP, on = smooth(20, 160, s) ;
  const x = on * (60 * Math.sin(s / 260) + 24 * Math.sin(s / 97 + 1) + 8 * Math.sin(s / 38 + 2) + 1.2 * Math.sin(s / 13));
  let y = 415 - 0.115 * s + 13 * Math.sin(s / 150 + 0.6) + 4.5 * Math.sin(s / 61);
  for (const j of JUMPS) {
    if (s < j.s) { const t = clamp((s - j.s + 15) / 15); y += j.h * t * t; }
    else y += lerp(j.h, -j.drop, smooth(0, 7, s - j.s));
  }
  y -= 230 * smooth(LENGTH + 190, S1 - 20, s);
  const w = 9 + 5 * Math.sin(s / 210 + 1) + 2.5 * Math.sin(s / 71) + 14 * smooth(90, 0, s) + 14 * smooth(LENGTH - 60, LENGTH + 60, s);
  path.set([x, y, w, 0.8 + 0.14 * Math.sin(s / 170)], i * 4);
}
function at(s, k) { const f = clamp((s - S0) / STEP, 0, N - 1.001), i = f | 0; return lerp(path[i * 4 + k], path[i * 4 + 4 + k], f - i); }
export const trailX = s => at(s, 0);
export const crestY = s => at(s, 1);

export function height(x, z) {
  const s = -z, d = x - at(s, 0), a = Math.abs(d), w = at(s, 2), k = at(s, 3);
  let y = at(s, 1) - k * (Math.sqrt(a * a + w * w) - w);
  y += smooth(1, 9, a) * (0.55 * Math.sin(x * 0.13 + 1) * Math.sin(s * 0.09) + 0.14 * Math.sin(x * 0.71 + s * 0.3) * Math.sin(s * 0.53 - x * 0.2));
  if (a > 48) {
    const f = smooth(48, 85, a), side = d > 0 ? 40 : 0;
    y += f * 16 * fbm(x / 45 + side, s / 45, 4);
    const c = 78 + 26 * fbm(s / 80 + side, side, 3);
    y -= 120 * smooth(c, c + 26, a) + 190 * smooth(175, 265, a);
    y += f * 7 * fbm(s / 9, a / 40 + side, 2) * smooth(c - 6, c + 8, a);
  }
  return y;
}
// GLSL twin of height() for |d| < 48, where the grass grows
export const COURSE_GLSL = `
uniform highp sampler2D uPath;
vec4 pathAt(float s){ float f=clamp((s-(${S0.toFixed(1)}))/${STEP.toFixed(2)},0.,${(N - 1.01).toFixed(2)}); int i=int(f); return mix(texelFetch(uPath,ivec2(i,0),0),texelFetch(uPath,ivec2(i+1,0),0),f-float(i)); }
float groundAt(vec2 p, vec4 q){ float s=-p.y,a=abs(p.x-q.x);
  float y=q.y-q.w*(sqrt(a*a+q.z*q.z)-q.z);
  return y+smoothstep(1.,9.,a)*(.55*sin(p.x*.13+1.)*sin(s*.09)+.14*sin(p.x*.71+s*.3)*sin(s*.53-p.x*.2)); }`;

// Land further out: plateaus to the left, mostly open sea to the right
export function farHeight(x, z) {
  const gap = Math.abs(x - trailX(-z)), open = smooth(270, 470, gap);
  if (open <= 0) return -40;
  const n = fbm(x / 620 + 3.3, z / 620 + 8.1, 5) - 0.04 - clamp((x + 100) / 1500, -0.12, 0.42) + smooth(-3700, -4600, z) * 0.22;
  const top = 150 + 170 * fbm(x / 900 + 50, z / 900, 2) + 130 * smooth(700, 2200, gap);
  const m = smooth(0, 0.07, n) * 0.62 + smooth(0.09, 0.14, n) * 0.38;
  return -40 + open * m * (top + 40 + 22 * fbm(x / 90, z / 90, 3));
}
