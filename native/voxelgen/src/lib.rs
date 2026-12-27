//! VoxelCraft's land, written for this game: from a seed and a chunk's place to its blocks, the same every time and meeting its neighbours without a seam.
//! The way: wide slow noises say how far inland, how worn down and how deep a valley a place is; those give a height and how wild the rock is there;
//! a 3D density round that height makes the cliffs and overhangs; then caves, water and lava, stone kinds, ores and what lives below are put in.
//! No code or data of another game is in it. Built by scripts/voxelgen.sh, which puts the result into voxel.js.
#![allow(static_mut_refs)]

const SH: usize = 144;
const SEA: i32 = 62;
const N: usize = 256 * SH;

// ------------------------------------------------------------------ chance
fn mix(mut h: u32) -> u32 { h ^= h >> 16; h = h.wrapping_mul(0x85eb_ca6b); h ^= h >> 13; h = h.wrapping_mul(0xc2b2_ae35); h ^ (h >> 16) }
fn hash(seed: u32, x: i32, y: i32, z: i32) -> u32 {
    mix((x as u32).wrapping_mul(0x9E37_79B1) ^ mix((z as u32).wrapping_mul(0x85EB_CA77) ^ mix((y as u32).wrapping_mul(0xC2B2_AE3D) ^ seed)))
}
struct Rng(u32);
impl Rng {
    fn next(&mut self) -> u32 { self.0 = self.0.wrapping_add(0x9E37_79B9); mix(self.0) }
    fn f(&mut self) -> f32 { (self.next() >> 8) as f32 / 16_777_216.0 }
    fn to(&mut self, a: f32, b: f32) -> f32 { a + self.f() * (b - a) }
}

// ------------------------------------------------------------------ noise
struct Noise { p: [u8; 512] }
fn fade(t: f32) -> f32 { t * t * t * (t * (t * 6.0 - 15.0) + 10.0) }
fn lerp(a: f32, b: f32, t: f32) -> f32 { a + (b - a) * t }
fn smooth(a: f32, b: f32, v: f32) -> f32 { let t = ((v - a) / (b - a)).clamp(0.0, 1.0); t * t * (3.0 - 2.0 * t) }
impl Noise {
    const fn zero() -> Self { Noise { p: [0; 512] } }
    fn seed(&mut self, s: u32) {
        let mut r = Rng(s);
        for i in 0..256 { self.p[i] = i as u8; }
        for i in (1..256).rev() { let j = (r.next() % (i as u32 + 1)) as usize; self.p.swap(i, j); }
        for i in 0..256 { self.p[i + 256] = self.p[i]; }
    }
    /// -1..1, the lattice 256 wide in every direction.
    fn d2(&self, x: f32, y: f32) -> f32 {
        let (fx, fy) = (x.floor(), y.floor()); let (xi, yi) = ((fx as i32 & 255) as usize, (fy as i32 & 255) as usize); let (x, y) = (x - fx, y - fy);
        let g = |h: u8, x: f32, y: f32| -> f32 { const D: f32 = 0.707_106_77; match h & 7 { 0 => x, 1 => -x, 2 => y, 3 => -y, 4 => (x + y) * D, 5 => (x - y) * D, 6 => (y - x) * D, _ => -(x + y) * D } };
        let (u, v) = (fade(x), fade(y)); let a = self.p[xi] as usize + yi; let b = self.p[xi + 1] as usize + yi;
        1.5 * lerp(lerp(g(self.p[a & 511], x, y), g(self.p[b & 511], x - 1.0, y), u), lerp(g(self.p[(a + 1) & 511], x, y - 1.0), g(self.p[(b + 1) & 511], x - 1.0, y - 1.0), u), v)
    }
    fn d3(&self, x: f32, y: f32, z: f32) -> f32 {
        let (fx, fy, fz) = (x.floor(), y.floor(), z.floor()); let (xi, yi, zi) = ((fx as i32 & 255) as usize, (fy as i32 & 255) as usize, (fz as i32 & 255) as usize);
        let (x, y, z) = (x - fx, y - fy, z - fz); let (u, v, w) = (fade(x), fade(y), fade(z)); let p = &self.p;
        let g = |h: u8, x: f32, y: f32, z: f32| -> f32 { let h = h & 15; let a = if h < 8 { x } else { y }; let b = if h < 4 { y } else if h == 12 || h == 14 { x } else { z }; (if h & 1 == 0 { a } else { -a }) + (if h & 2 == 0 { b } else { -b }) };
        let a = p[xi] as usize + yi; let aa = p[a & 511] as usize + zi; let ab = p[(a + 1) & 511] as usize + zi;
        let b = p[xi + 1] as usize + yi; let ba = p[b & 511] as usize + zi; let bb = p[(b + 1) & 511] as usize + zi;
        lerp(lerp(lerp(g(p[aa & 511], x, y, z), g(p[ba & 511], x - 1.0, y, z), u), lerp(g(p[ab & 511], x, y - 1.0, z), g(p[bb & 511], x - 1.0, y - 1.0, z), u), v),
            lerp(lerp(g(p[(aa + 1) & 511], x, y, z - 1.0), g(p[(ba + 1) & 511], x - 1.0, y, z - 1.0), u), lerp(g(p[(ab + 1) & 511], x, y - 1.0, z - 1.0), g(p[(bb + 1) & 511], x - 1.0, y - 1.0, z - 1.0), u), v), w)
    }
    fn f2(&self, x: f32, y: f32, oct: i32) -> f32 {
        let (mut s, mut a, mut f, mut t) = (0.0, 1.0, 1.0, 0.0);
        for i in 0..oct { let o = i as f32 * 37.7; s += a * self.d2(x * f + o, y * f - o); t += a; a *= 0.5; f *= 2.03; }
        s / t
    }
}

static mut SEED: u32 = 0;
/// inland, worn, valley, warm, wet, detail, rock 3D, cave rooms, tunnels a, tunnels b, below, misc
static mut NZ: [Noise; 12] = [const { Noise::zero() }; 12];
static mut OUT: [u16; N] = [0; N];
static mut COLS: [i16; 512] = [0; 512];

fn nz(i: usize) -> &'static Noise { unsafe { &NZ[i] } }
fn seed() -> u32 { unsafe { SEED } }

fn spline(v: f32, p: &[(f32, f32)]) -> f32 {
    if v <= p[0].0 { return p[0].1; }
    for w in p.windows(2) { if v < w[1].0 { let t = (v - w[0].0) / (w[1].0 - w[0].0); return lerp(w[0].1, w[1].1, t * t * (3.0 - 2.0 * t)); } }
    p[p.len() - 1].1
}

/// What a place is, before the rock is given its shape.
#[derive(Clone, Copy, Default)]
struct Spot { h: f32, wild: f32, river: f32, mount: f32, temp: f32, wet: f32 }

fn spot(x: f32, z: f32) -> Spot {
    // the lines are bent a little, or coasts and ridges would run too evenly
    let wx = x + 26.0 * nz(5).f2(x / 170.0 + 11.0, z / 170.0, 2); let wz = z + 26.0 * nz(5).f2(x / 170.0 - 70.0, z / 170.0 + 40.0, 2);
    // the first steps of a world are on land
    let near = (-(x * x + z * z) / 90_000.0).exp();
    let cont = 1.25 * nz(0).f2(wx / 640.0, wz / 640.0, 4) + 0.10 + 0.42 * near;
    let worn = 1.2 * nz(1).f2(wx / 350.0, wz / 350.0, 3) + 0.25 * near;
    let fold = nz(2).f2(wx / 300.0, wz / 300.0, 3);
    let temp = 1.25 * nz(3).f2(x / 430.0, z / 430.0, 2); let wet = 1.25 * nz(4).f2(x / 350.0, z / 350.0, 2);
    let base = spline(cont, &[(-1.0, 24.0), (-0.62, 34.0), (-0.36, 47.0), (-0.24, 57.0), (-0.17, 63.0), (-0.06, 66.0), (0.18, 70.0), (0.5, 76.0), (1.0, 82.0)]);
    let inland = smooth(-0.2, 0.06, cont);
    // mountains where the land is young: long ridges (the noise folded over) with side ridges on them
    let mount = smooth(0.14, -0.26, worn) * inland;
    let ridge = 1.0 - (fold.abs() * 2.6).min(1.0); let side = 1.0 - (nz(5).f2(wx / 92.0, wz / 92.0, 3).abs() * 2.2).min(1.0);
    let mut h = base + mount * (ridge * ridge * 54.0 + side * side * 17.0 * (0.35 + ridge) - 3.0);
    // hills between, and plains where it is worn flat
    let hill = smooth(0.42, 0.0, worn) * inland * (1.0 - 0.75 * mount);
    h += hill * (11.0 * nz(5).f2(x / 74.0 + 5.0, z / 74.0, 3) + 3.5) + (0.6 + 1.2 * hill) * nz(5).d2(x / 23.0, z / 23.0) * inland;
    // tablelands: some highlands end in steps
    let table = smooth(0.18, 0.42, nz(11).f2(x / 260.0, z / 260.0, 2)) * inland * (1.0 - mount * 0.6) * (1.0 - near);
    if table > 0.0 { let t = h + 15.0 * table; let step = 9.0; let k = (t / step).floor(); let f = t / step - k; h = lerp(h, (k + smooth(0.62, 0.95, f)) * step, table); }
    // sand blown into dunes
    let dune = smooth(0.30, 0.40, temp) * smooth(0.16, 0.06, wet) * inland * (1.0 - mount);
    if dune > 0.0 { let k = 1.0 - (nz(5).f2(x / 52.0 + 0.6 * nz(5).d2(x / 60.0, z / 60.0), z / 27.0, 2).abs() * 2.4).min(1.0); h += dune * k * k * 9.0; }
    // broken land: the rock stands in overhangs, arches and holes
    let broken = smooth(0.20, 0.42, nz(1).f2(x / 190.0 + 400.0, z / 190.0 - 400.0, 2)) * inland * (1.0 - near);
    h += broken * 9.0;
    // stone towers with trees on their heads, in their own country, one to a square of 26
    let towers = smooth(0.24, 0.34, nz(3).f2(x / 170.0 - 500.0, z / 170.0 + 300.0, 2)) * inland * (1.0 - near);
    if towers > 0.0 { let (cx, cz) = ((x / 26.0).floor() as i32, (z / 26.0).floor() as i32); let mut add = 0f32;
        for a in -1..=1 { for b in -1..=1 { let q = hash(seed() ^ 0x70, cx + a, 3, cz + b); if q & 3 == 0 { continue }
            let (px, pz) = ((cx + a) as f32 * 26.0 + 5.0 + (q >> 4 & 15) as f32, (cz + b) as f32 * 26.0 + 5.0 + (q >> 8 & 15) as f32); let rad = 3.2 + (q >> 12 & 7) as f32 * 0.75; let tall = 14.0 + (q >> 16 & 31) as f32 * 0.8;
            let d = ((x - px).powi(2) + (z - pz).powi(2)).sqrt() + 1.6 * nz(5).d2(x / 7.0, z / 7.0); add = add.max(tall * smooth(rad + 2.2, rad - 0.6, d)); } }
        h += towers * add; }
    // still lakes in low land
    let lake = smooth(0.30, 0.42, nz(4).f2(x / 120.0 + 700.0, z / 120.0 - 200.0, 2)) * inland * smooth(80.0, 72.0, h) * (1.0 - near);
    if lake > 0.0 { h = lerp(h, 56.5 + 2.0 * nz(5).d2(x / 15.0, z / 15.0), lake); }
    // rivers: a thin line of a slow noise, with a valley round it that cuts through the mountains too
    let rv = nz(11).f2(wx / 520.0 + 90.0, wz / 520.0 - 90.0, 3).abs();
    let valley = smooth(0.17, 0.03, rv) * inland; let bed = smooth(0.034, 0.012, rv) * smooth(-0.22, -0.12, cont);
    if h > 66.0 { h = lerp(h, 65.0 + (h - 65.0) * 0.22, valley * 0.9); }
    h = lerp(h, 56.0 + 1.5 * nz(5).d2(x / 17.0, z / 17.0), bed);
    let wild = (0.8 + 3.0 * hill + 15.0 * mount * (0.35 + 0.65 * ridge) + 9.0 * table + 17.0 * broken) * (1.0 - 0.94 * bed.max(lake)) * (1.0 - 0.7 * valley) * smooth(-0.24, -0.1, cont);
    Spot { h, wild, river: bed, mount, temp, wet }
}

/// The biomes the game's trees and flowers know: 0 plains, 1 desert, 2 snow, 3 oak forest, 4 birch, 5 taiga, 6 badlands, 7 azalea meadow, 8 cherry, 9 old pines, 10 dark forest.
fn biome(s: &Spot, x: f32, z: f32, top: i32) -> i16 {
    // it is colder higher up
    let t = s.temp - (top - 84).max(0) as f32 * 0.012; let w = s.wet;
    if t < -0.34 { return 2; }
    if t < -0.16 { return if w > 0.06 { 9 } else { 5 }; }
    if t > 0.50 && w < 0.1 { return 6; }
    if t > 0.33 && w < 0.12 { return 1; }
    if s.mount > 0.25 && w > -0.15 && nz(11).f2(x / 190.0 + 300.0, z / 190.0, 2) > 0.05 { return 8; }
    if w > 0.34 { return 10; }
    if w > 0.17 { return if t > 0.12 { 7 } else { 3 }; }
    if w < -0.26 { return 4; }
    if nz(11).f2(x / 150.0 - 300.0, z / 150.0, 2) > 0.16 { return 3; }
    0
}

// ------------------------------------------------------------------ blocks
const STONE: u16 = 3; const DEEP: u16 = 1600; const WATER: u16 = 10; const LAVA: u16 = 37;
const GRASS: u16 = 1; const DIRT: u16 = 2; const SAND: u16 = 9; const GRAVEL: u16 = 14; const CLAY: u16 = 28; const SNOWY: u16 = 8; const SNOW: u16 = 46;
fn rock(t: u16) -> bool { matches!(t, STONE | DEEP | 81 | 98 | 1601 | 1602) }
#[inline] fn at(x: usize, y: usize, z: usize) -> usize { x | (z << 4) | (y << 8) }

// the coarse grid the 3D noises are read on: every 4 blocks across, every 4 up
const GX: usize = 5; const GY: usize = SH / 4 + 1;
type Grid = [f32; GX * GX * GY];
fn cell(g: &Grid, x: usize, y: usize, z: usize) -> f32 {
    let (a, b, c) = (x >> 2, y >> 2, z >> 2); let (u, v, w) = ((x & 3) as f32 * 0.25, (y & 3) as f32 * 0.25, (z & 3) as f32 * 0.25); let i = |a: usize, b: usize, c: usize| g[a + GX * (c + GX * b)];
    lerp(lerp(lerp(i(a, b, c), i(a + 1, b, c), u), lerp(i(a, b, c + 1), i(a + 1, b, c + 1), u), w), lerp(lerp(i(a, b + 1, c), i(a + 1, b + 1, c), u), lerp(i(a, b + 1, c + 1), i(a + 1, b + 1, c + 1), u), w), v)
}
static mut G: [Grid; 5] = [[0.0; GX * GX * GY]; 5];

struct Vein { id: u16, n: f32, y0: f32, y1: f32, r0: f32, r1: f32 }
const fn v(id: u16, n: f32, y0: f32, y1: f32, r0: f32, r1: f32) -> Vein { Vein { id, n, y0, y1, r0, r1 } }
/// Stone kinds in big lumps first, then the ores.
const VEINS: [Vein; 29] = [
    v(81, 2.4, 4.0, 110.0, 2.6, 4.8), v(1601, 2.8, 4.0, 120.0, 2.6, 4.8), v(1602, 2.4, 4.0, 120.0, 2.6, 4.6), v(DIRT, 1.6, 30.0, 120.0, 2.0, 3.6), v(GRAVEL, 1.5, 6.0, 110.0, 2.0, 3.6), v(98, 1.8, 2.0, 30.0, 2.6, 5.0), v(CLAY, 0.4, 36.0, 60.0, 1.8, 2.8),
    v(15, 9.0, 34.0, 128.0, 1.2, 2.1), v(16, 7.0, 12.0, 76.0, 1.0, 1.7), v(16, 3.0, 84.0, 130.0, 1.0, 1.7), v(26, 5.5, 28.0, 80.0, 1.1, 1.9), v(17, 3.0, 5.0, 36.0, 0.9, 1.5), v(1353, 3.2, 3.0, 24.0, 1.0, 1.6), v(18, 1.7, 3.0, 18.0, 0.8, 1.4),
    v(176, 1.3, 12.0, 48.0, 0.9, 1.5), v(175, 0.8, 6.0, 32.0, 0.9, 1.3), v(174, 0.8, 4.0, 26.0, 0.9, 1.3), v(179, 0.7, 4.0, 28.0, 0.8, 1.2), v(177, 0.6, 3.0, 20.0, 0.8, 1.2), v(178, 0.4, 3.0, 14.0, 0.8, 1.1), v(180, 0.4, 3.0, 12.0, 0.8, 1.1),
    v(188, 1.2, 40.0, 90.0, 0.8, 1.5), v(189, 0.8, 3.0, 20.0, 1.8, 2.8), v(1334, 1.6, 8.0, 56.0, 0.9, 1.4), v(1343, 0.7, 4.0, 24.0, 0.8, 1.2), v(1344, 0.7, 4.0, 24.0, 0.8, 1.2), v(25, 0.3, 4.0, 11.0, 1.2, 2.0), v(15, 2.0, 12.0, 40.0, 1.0, 1.6), v(17, 0.6, 60.0, 90.0, 0.9, 1.3),
];

#[no_mangle] pub extern "C" fn init(s: i32) { unsafe { SEED = s as u32; for (i, n) in NZ.iter_mut().enumerate() { n.seed(mix(s as u32 ^ (i as u32 + 1).wrapping_mul(0x9E37_79B1))); } } }
#[no_mangle] pub extern "C" fn blocks() -> *const u16 { unsafe { OUT.as_ptr() } }
/// 256 heights, then 256 biomes, of the chunk made last.
#[no_mangle] pub extern "C" fn cols() -> *const i16 { unsafe { COLS.as_ptr() } }
#[no_mangle] pub extern "C" fn height() -> i32 { SH as i32 }
#[no_mangle] pub extern "C" fn sea() -> i32 { SEA }

#[no_mangle]
pub extern "C" fn chunk(cx: i32, cz: i32) {
    let c = unsafe { &mut OUT }; let cols = unsafe { &mut COLS }; let g = unsafe { &mut G };
    c.fill(0);
    let (x0, z0) = (cx * 16, cz * 16);
    // the places of this chunk and four blocks round it
    let mut sp = [Spot::default(); 24 * 24];
    for z in 0..24 { for x in 0..24 { sp[x + z * 24] = spot((x0 + x as i32 - 4) as f32, (z0 + z as i32 - 4) as f32); } }
    let s = |x: i32, z: i32| -> &Spot { &sp[(x + 4) as usize + (z + 4) as usize * 24] };

    // ---- the 3D noises
    for b in 0..GY { for k in 0..GX { for a in 0..GX {
        let (x, y, z) = ((x0 + a as i32 * 4) as f32, b as f32 * 4.0, (z0 + k as i32 * 4) as f32); let i = a + GX * (k + GX * b); let o = s(a as i32 * 4, k as i32 * 4);
        let hi = y > o.h + 34.0;
        // cliffs and overhangs: only where the rock is wild
        g[0][i] = if o.wild > 1.0 && !hi && y > o.h - 34.0 { nz(6).d3(x / 34.0, y / 25.0, z / 34.0) + 0.5 * nz(6).d3(x / 15.0 + 9.0, y / 12.0, z / 15.0) } else { 0.0 };
        if hi { for q in 1..5 { g[q][i] = 1.0; } continue }
        // great rooms, bigger the deeper
        g[1][i] = nz(7).d3(x / 62.0, y / 34.0, z / 62.0) + 0.42 * nz(7).d3(x / 25.0 + 30.0, y / 17.0, z / 25.0);
        // tunnels: where two noises are both near nothing, there runs a line
        g[2][i] = nz(8).d3(x / 58.0, y / 36.0, z / 58.0); g[3][i] = nz(9).d3(x / 58.0, y / 36.0, z / 58.0);
        // which country lies below
        g[4][i] = nz(10).d3(x / 110.0, y / 70.0, z / 110.0);
    } } }

    // ---- the rock and what lies on it
    let mut heat = [0f32; 256];
    for z in 0..16i32 { for x in 0..16i32 {
        let (ux, uz) = (x as usize, z as usize); let o = *s(x, z); let (wx, wz) = (x0 + x, z0 + z); let (fx, fz) = (wx as f32, wz as f32); let r = hash(seed() ^ 77, wx, 0, wz);
        let mut top = 0i32;
        for y in 0..SH { let yf = y as f32; let d = o.h - yf + if o.wild > 1.0 { o.wild * cell(&g[0], ux, y, uz) } else { 0.0 }; if d > 0.0 && y < SH - 6 { c[at(ux, y, uz)] = STONE; top = y as i32; } else if y as i32 <= SEA { c[at(ux, y, uz)] = WATER; } }
        let mut e = o; let j = ((r >> 16 & 255) as f32 / 255.0 - 0.5) * 0.02; e.temp += j; e.wet += j; let bio = biome(&e, fx, fz, top); heat[ux + uz * 16] = o.temp;
        let slope = ((s(x + 2, z).h - s(x - 2, z).h).abs()).max((s(x, z + 2).h - s(x, z - 2).h).abs()) / 4.0;
        let rough = nz(5).d2(fx / 11.0 + 60.0, fz / 11.0); let litter = 0.6 * nz(5).d2(fx / 5.0 + 20.0, fz / 5.0) + ((r >> 8 & 255) as f32 / 255.0 - 0.5) * 0.7;
        // each floor under open air gets its soil, ledges under an overhang too; steep and high rock stays bare
        let mut depth = 0i32; let mut y = SH as i32 - 1;
        while y > 24 {
            let i = at(ux, y as usize, uz);
            if c[i] != STONE { depth = 0; y -= 1; continue }
            if depth == 0 { depth = 1 } else { depth += 1 }
            let under = y < SEA; let first = depth == 1; let soil = 3 + (r % 2) as i32;
            let bare = (slope > 1.55 + 0.35 * rough || o.wild > 7.0 && y as f32 > 97.0 + 9.0 * rough && bio != 2) && !under && y > SEA + 5;
            let beach = y <= SEA + 1 && (o.h < 65.5 || under);
            let t = if under && !beach && first { GRAVEL } else if beach {
                if depth > soil + 1 { STONE } else if under && y < SEA - 3 { let k = nz(5).d2(fx / 19.0, fz / 19.0 + 80.0); if k > 0.38 { CLAY } else if k < -0.25 || y < 44 { GRAVEL } else if o.river > 0.3 && k < 0.1 { DIRT } else { SAND } }
                else if slope > 1.1 && y >= SEA { GRAVEL } else if bio == 6 { 83 } else if bio == 2 && y > SEA { SNOWY } else { SAND }
            } else if bio == 6 { // red sand on banded clay, the bands level across the whole land
                if first && slope < 0.9 { 83 } else if depth > 26 || y < 58 { STONE } else { let k = y + (nz(5).d2(fx / 60.0, fz / 60.0) * 2.0) as i32; [88, 89, 88, 84, 1000, 88, 89, 89, 84, 88, 1012, 88][(k.rem_euclid(12)) as usize] }
            } else if bare { if o.temp < 0.1 && first && y > 103 && slope < 2.3 { SNOW } else { STONE } }
            else if bio == 1 { if depth <= soil + 1 { SAND } else if depth <= soil + 7 { 41 } else { STONE } }
            else if depth > soil + 1 { STONE }
            else if first { if bio == 2 { if o.wild > 7.0 && y > 96 { SNOW } else { SNOWY } } else if (bio == 5 || bio == 9) && litter > (if bio == 9 { -0.12 } else { 0.2 }) { 172 } else if o.mount > 0.4 && rough > 0.45 { GRAVEL } else { GRASS } }
            else if bio == 2 && o.wild > 7.0 && y > 96 { if depth < 3 { SNOW } else { STONE } } else { DIRT };
            c[i] = t; y -= 1;
        }
        if bio == 2 { let i = at(ux, SEA as usize, uz); if c[i] == WATER { c[i] = 27; } }
        cols[ux + uz * 16 + 256] = bio;
    } }

    // ---- stone kinds and ores: lumps that may cross into the next chunk, so the neighbours' are asked too
    for nx in -1..=1 { for nzz in -1..=1 { let mut r = Rng(hash(seed() ^ 0x5151, cx + nx, 1, cz + nzz));
        for ve in VEINS.iter() { let mut n = ve.n; while n > 0.0 { let go = n >= 1.0 || r.f() < n; n -= 1.0;
            let (px, pz) = (r.to(0.0, 16.0) + nx as f32 * 16.0, r.to(0.0, 16.0) + nzz as f32 * 16.0); let py = (r.f() + r.f()) * 0.5 * (ve.y1 - ve.y0) + ve.y0; let rad = r.to(ve.r0, ve.r1); let (sx, sy, sz) = (r.to(0.75, 1.35), r.to(0.6, 1.0), r.to(0.75, 1.35)); let salt = r.next();
            if !go { continue }
            let (ax, ay, az) = (rad * sx, rad * sy, rad * sz); if px + ax < 0.0 || px - ax > 16.0 || pz + az < 0.0 || pz - az > 16.0 { continue }
            for y in ((py - ay).floor().max(1.0) as i32)..=((py + ay).ceil().min(SH as f32 - 2.0) as i32) { for z in ((pz - az).floor().max(0.0) as i32)..=((pz + az).ceil().min(15.0) as i32) { for x in ((px - ax).floor().max(0.0) as i32)..=((px + ax).ceil().min(15.0) as i32) {
                let (dx, dy, dz) = ((x as f32 + 0.5 - px) / ax, (y as f32 + 0.5 - py) / ay, (z as f32 + 0.5 - pz) / az); let q = dx * dx + dy * dy + dz * dz;
                if q > 1.0 || q > 0.55 && hash(salt, x0 + x, y, z0 + z) & 3 == 0 { continue }
                let i = at(x as usize, y as usize, z as usize); if c[i] == STONE || rad > 2.0 && rock(c[i]) { c[i] = ve.id; }
            } } }
        } }
    } }

    // ---- caves, gorges, the water and the lava in them
    for z in 0..16i32 { for x in 0..16i32 {
        let (ux, uz) = (x as usize, z as usize); let (wx, wz) = (x0 + x, z0 + z); let (fx, fz) = (wx as f32, wz as f32); let o = s(x, z);
        // the lowest ground near by: nothing is opened beside a sea or a river, their water would stand in the hole's wall
        let mut low = o.h; for (a, b) in [(-4, 0), (4, 0), (0, -4), (0, 4), (-3, -3), (3, 3), (-3, 3), (3, -3)] { low = low.min(s(x + a, z + b).h); }
        let dryness = low - SEA as f32 - 2.5; let wetland = dryness < 0.0; let roof = low - 7.0 + dryness.max(0.0) * 7.0;
        let open = nz(11).f2(fx / 120.0 + 40.0, fz / 120.0 + 7.0, 2) > -0.02; // here tunnels come out into the daylight
        // a gorge: a long crack, wide above and narrow below
        let gl = nz(11).f2(fx / 210.0 - 55.0, fz / 210.0 + 21.0, 2).abs(); let gm = smooth(0.25, 0.40, nz(0).f2(fx / 330.0 + 70.0, fz / 330.0 - 70.0, 2)); let gfloor = 20.0 + 9.0 * nz(5).d2(fx / 40.0, fz / 40.0 + 9.0);
        // water under the ground, level over its whole stretch, with a wall of rock left round it
        let aq = nz(10).f2(fx / 96.0 + 17.0, fz / 96.0, 2); let level = 38;
        let deep = 27.0 + 5.0 * nz(5).d2(fx / 21.0 + 3.0, fz / 21.0);
        let mut last = SH;
        for y in 1..SH - 6 { let i = at(ux, y, uz); let t = c[i]; if t == 0 || t == WATER || t == 27 { continue }
            last = y; let yf = y as f32; if t == STONE && yf < deep { c[i] = DEEP; }
            if yf > roof { continue }
            let cover = o.h - yf; let shut = if open { 0.0 } else { smooth(11.0, 3.0, cover) }; let dn = smooth(70.0, 14.0, yf);
            let (a, b) = (cell(&g[2], ux, y, uz), cell(&g[3], ux, y, uz)); let r2 = 0.0085 + 0.007 * dn;
            let mut air = a * a + b * b < r2 * (1.0 - shut);
            if !air && yf < 58.0 && cover > 9.0 { air = cell(&g[1], ux, y, uz) > 0.50 - 0.12 * dn + 0.25 * smooth(44.0, 58.0, yf); }
            if !air && gm > 0.0 && !wetland && yf > gfloor { let k = ((yf - gfloor) / (o.h - gfloor).max(8.0)).clamp(0.0, 1.0); air = gl < (0.007 + 0.021 * k.sqrt()) * gm * (1.0 + 0.35 * nz(5).d2(yf / 6.0, fx / 9.0 + fz / 9.0)); }
            if !air { continue }
            if y as i32 <= level + 1 && aq > 0.155 && aq < 0.205 && cover > 14.0 { continue }
            if y < 3 { continue }
            c[i] = if y <= 9 { LAVA } else if aq >= 0.205 && y as i32 <= level && cover > 14.0 { WATER } else { 0 };
        }
        c[at(ux, 0, uz)] = 13; if hash(seed(), wx, 1, wz) & 1 == 0 { c[at(ux, 1, uz)] = 13; }
        let _ = last;
        // the top that is left, as the trees and the villages will find it
        let mut top = 0usize; for y in (0..SH).rev() { let t = c[at(ux, y, uz)]; if t != 0 && t != WATER && t != 27 { top = y; break } }
        let i = at(ux, top, uz); let bio = cols[ux + uz * 16 + 256]; if c[i] == DIRT && top as i32 >= SEA && top > 50 { c[i] = if bio == 2 { SNOWY } else { GRASS }; }
        if (c[i] == SAND || c[i] == 83 || c[i] == GRAVEL) && top > 1 && c[at(ux, top - 1, uz)] == 0 { c[at(ux, top - 1, uz)] = if c[i] == 83 { 84 } else { 41 }; }
        cols[ux + uz * 16] = top as i16;
    } }

    // ---- what the walls, floors and roofs below are made of, and what grows there
    for z in 0..16usize { for x in 0..16usize {
        let (wx, wz) = (x0 + x as i32, z0 + z as i32); let ground = cols[x + z * 16] as usize; let cold = heat[x + z * 16] < -0.3; if ground < 14 { continue }
        let drip = nz(4).d2(wx as f32 / 70.0 + 200.0, wz as f32 / 70.0);
        let mut y = 4usize; while y + 6 < ground { let i = at(x, y, z); if !rock(c[i]) && c[i] != DIRT && c[i] != GRAVEL { y += 1; continue }
            let (up, dn) = (c[i + 256], c[i - 256]); let floor = up == 0 || up == WATER; let ceil = dn == 0; if !floor && !ceil { y += 1; continue }
            let h = hash(seed() ^ 31, wx, y as i32, wz); let p = (h & 1023) as f32 / 1023.0; let q = (h >> 12 & 1023) as f32 / 1023.0; let k = cell(&g[4], x, y, z); let dry = up == 0;
            let hang = |c: &mut [u16; N], id: u16, n: usize| for j in 1..=n { if y < j + 3 || c[i - 256 * j] != 0 { break } c[i - 256 * j] = id; };
            if y < 30 && k > 0.12 && drip.abs() < 0.45 { // the deep dark: black growth with a few lights
                if p < 0.12 { c[i] = 94 } else if p < 0.45 { c[i] = 1133 } if floor && dry && q < 0.012 { c[i + 256] = 161 }
            } else if y >= 26 && k > 0.24 { // green caves: moss, vines, azaleas, clay by the water
                if floor { c[i] = if !dry && p < 0.5 { CLAY } else { 99 }; if dry { if q < 0.05 { c[i + 256] = 150 } else if q < 0.20 { c[i + 256] = 31 } else if q < 0.24 { c[i + 256] = 202 } } }
                else { if p < 0.7 { c[i] = 99 } if q < 0.17 { hang(c, 152, 1 + (h >> 24) as usize % 5) } else if q < 0.185 { hang(c, 194, 1) } else if q < 0.24 { hang(c, 205, 1) } }
            } else if drip > 0.42 { // dripstone, standing and hanging
                if p < 0.72 { c[i] = 95 } if floor && dry && q < 0.16 { for j in 1..=1 + (h >> 24) as usize % 4 { if c[i + 256 * j] != 0 || c[i + 256 * (j + 1)] != 0 { break } c[i + 256 * j] = 95 } } if ceil && q > 0.78 { hang(c, 95, 1 + (h >> 24) as usize % 5) }
            } else if k < -0.42 { // crystal
                c[i] = if p < 0.72 { 97 } else { 96 }; if floor && dry && q < 0.1 { c[i + 256] = 151 }
            } else if cold && y > 30 { c[i] = if p < 0.6 { 85 } else { SNOW }; if ceil && q < 0.12 { hang(c, 85, 1 + (h >> 24) as usize % 3) } }
            else if drip < -0.5 && floor && dry { c[i] = 82; if q < 0.10 { c[i + 256] = if q < 0.05 { 28 } else { 29 } } }
            else if floor && dry && up != LAVA && c[i + 512] == 0 && q < 0.004 { c[i + 256] = 95 }
            y += 1;
        }
    } }

    // ---- springs: water, and lava lower down, that falls out of a cave's or a gorge's wall
    let mut r = Rng(hash(seed() ^ 991, cx, 2, cz));
    for n in 0..26 { let (x, z) = (2 + (r.next() % 12) as usize, 2 + (r.next() % 12) as usize); let hot = n >= 19; let y = if hot { r.to(12.0, 46.0) } else { r.to(24.0, 100.0) } as usize; let side = r.next() % 4;
        let i = at(x, y, z); let j = match side { 0 => i + 1, 1 => i - 1, 2 => i + 16, _ => i - 16 };
        if !rock(c[i]) || c[j] != 0 || !rock(c[i + 256]) || !rock(c[i - 256]) { continue }
        let mut fall = 0; while y > fall + 3 && c[j - 256 * fall] == 0 { fall += 1 } if fall < 4 { continue }
        // (a fall into lava's pool or into water just joins it)
        let t = if hot { LAVA } else { WATER }; c[i] = t; for q in 0..fall { c[j - 256 * q] = t }
        if n % 3 == 0 && n < 18 { continue } if r.f() < 0.55 { break }
    }
}
