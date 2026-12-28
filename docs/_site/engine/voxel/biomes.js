"use strict";
/* VoxelCraft: what grows and what stands on the land (loaded right after voxel.js).
   modBiomeDeco: trees drawn after real ones, forest floors, rocks, for the biome a chunk lies in (the engine calls it with the chunk's own chance, so the world comes out the same every time).
   modStructs: buildings and ruins of a 64x64 region. Block numbers are the ones of the table V.B in voxel.js (not the picture numbers). */
(function (V) {
  if (!V) return;
  const R = () => Math.random(), ri = (a, b) => a + Math.floor(R() * (b - a + 1)), pk = a => a[Math.floor(R() * a.length)];
  const LEAF = new Set([5, 79, 171, 173, 221, 225, 243, 1094, 1096, 1097, 154, 196]);

  /* ---------- trees ---------- */
  function kit(g) {
    const put = (x, y, z, t) => { const o = g.get(x, y, z); if (!o || LEAF.has(o) || g.B[o] && g.B[o].cross) g.set(x, y, z, t); };
    const leaf = (x, y, z, t) => { if (!g.get(x, y, z)) g.set(x, y, z, t); };
    /* a clump of leaves, ragged at its rim */
    const clump = (cx, cy, cz, r, h, t, rag) => { for (let a = -r; a <= r; a++) for (let c = -r; c <= r; c++) for (let b = -h; b <= h; b++) {
      const d = (a * a + c * c) / (r * r + .3) + b * b / (h * h + .3); if (d > 1 || d > .6 && R() < (rag === undefined ? .3 : rag)) continue; leaf(cx + a, cy + b, cz + c, t); } };
    const limb = (x, y, z, dx, dy, dz, n, t) => { let X = x, Y = y, Z = z; for (let k = 1; k <= n; k++) { X = Math.round(x + dx * k); Y = Math.round(y + dy * k); Z = Math.round(z + dz * k); put(X, Y, Z, t); } return [X, Y, Z]; };
    const roots = (x, y, z, w, t) => { for (let a = -1; a <= w; a++) for (let c = -1; c <= w; c++) { const ex = a < 0 || a >= w, ez = c < 0 || c >= w; if (ex === ez || R() < .35) continue; for (let k = 0; k >= -3; k--) { const o = g.get(x + a, y + k, z + c); if (o && !(g.B[o] && g.B[o].cross)) break; put(x + a, y + k, z + c, t); } if (R() < .4) put(x + a, y + 1, z + c, t); } };
    const T = {
      /* a broad tree: the trunk forks into limbs, each with its own clump, and a crown over them */
      broad(x, y, z, L, F, h, s) { const w = s > 2 ? 2 : 1; for (let j = -1; j < h; j++) for (let a = 0; a < w; a++) for (let c = 0; c < w; c++) put(x + a, y + j, z + c, L); if (s > 1) roots(x, y, z, w, L);
        const n = 3 + s, a0 = R() * 6.28; for (let k = 0; k < n; k++) { const an = a0 + k * 6.28 / n + R() * .5, by = Math.floor(h * (.5 + .4 * k / n)), e = limb(x, y + by, z, Math.cos(an), .55 + R() * .3, Math.sin(an), 2 + s, L); clump(e[0], e[1] + 1, e[2], 2 + (s > 1 ? 1 : 0), 1 + (s > 2 ? 1 : 0), F); }
        clump(x, y + h + 1, z, 2 + s, 2, F); },
      /* a fir: whorls that grow narrower upwards, drooping at their ends, a bare foot */
      fir(x, y, z, L, F, h, w) { for (let j = -1; j < h; j++) for (let a = 0; a < w; a++) for (let c = 0; c < w; c++) put(x + a, y + j, z + c, L); if (w > 1) roots(x, y, z, w, L); const m = (w - 1) / 2, y0 = Math.floor(h * (w > 1 ? .35 : .18)), rm = w > 1 ? 4.6 : h > 12 ? 3.4 : 2.6;
        for (let j = y0; j <= h + 1; j++) { const t = (h + 1 - j) / (h + 1 - y0), step = ((h + 1 - j) % 3) / 3, r = Math.max(j <= h ? 1.05 : .3, .4 + rm * t * (.62 + .38 * step)), q = Math.ceil(r); for (let a = -q; a <= q + w - 1; a++) for (let c = -q; c <= q + w - 1; c++) { const d = Math.hypot(a - m, c - m); if (d > r + m || d > r + m - .8 && R() < .22) continue; leaf(x + a, y + j - (d > 2.4 && step > .6 ? 1 : 0), z + c, F); } }
        leaf(x, y + h + 2, z, F); },
      /* a birch: thin and tall, small clumps up its stem */
      birch(x, y, z, L, F, h) { for (let j = -1; j < h; j++) put(x, y + j, z, L); for (let j = Math.floor(h * .45); j <= h; j += 2) clump(x + ri(-1, 1), y + j, z + ri(-1, 1), j > h - 3 ? 1 : 2, 1, F, .4); clump(x, y + h, z, 1, 2, F, .2); },
      /* an umbrella tree of the dry grassland: leaning stem, flat crowns */
      umbrella(x, y, z, L, F, h) { const an = R() * 6.28, e = limb(x, y - 1, z, Math.cos(an) * .4, 1, Math.sin(an) * .4, h, L); clump(e[0], e[1] + 1, e[2], 4, 1, F, .15); const f = limb(x, y + (h >> 1), z, -Math.cos(an) * .8, .8, -Math.sin(an) * .8, 3, L); clump(f[0], f[1] + 1, f[2], 2, 1, F, .15); },
      /* a rain-forest giant: buttress roots, a long bare stem, crowns in two storeys and hanging green */
      giant(x, y, z, L, F, h) { for (let j = -1; j < h; j++) for (let a = 0; a < 2; a++) for (let c = 0; c < 2; c++) put(x + a, y + j, z + c, L); for (const [a, c] of [[-1, 0], [2, 1], [0, 2], [1, -1]]) for (let j = -2; j < ri(2, 4); j++) put(x + a, y + j, z + c, L);
        for (let k = 0; k < 5; k++) { const an = R() * 6.28, e = limb(x, y + Math.floor(h * (.55 + k * .09)), z, Math.cos(an), .35, Math.sin(an), ri(3, 5), L); clump(e[0], e[1] + 1, e[2], 3, 1, F); for (let q = 0; q < 5; q++) { const X = e[0] + ri(-2, 2), Z = e[2] + ri(-2, 2); for (let d = 0, n = ri(2, 6); d < n; d++) leaf(X, e[1] - 1 - d, Z, F); } }
        clump(x, y + h + 1, z, 5, 2, F); },
      /* a willow: a round head whose strands hang nearly to the ground */
      willow(x, y, z, L, F, h) { for (let j = -1; j < h; j++) put(x, y + j, z, L); clump(x, y + h, z, 4, 2, F, .15); for (let a = -4; a <= 4; a++) for (let c = -4; c <= 4; c++) { const d = Math.hypot(a, c); if (d < 2.6 || d > 4.4 || R() < .35) continue; for (let k = 0, n = ri(2, h - 1); k < n; k++) leaf(x + a, y + h - 1 - k, z + c, F); } },
      palm(x, y, z) { const an = R() * 6.28, h = ri(6, 9); let e = [x, y, z]; for (let j = -1; j < h; j++) { const b = j * j / (h * h) * 2.4; e = [Math.round(x + Math.cos(an) * b), y + j, Math.round(z + Math.sin(an) * b)]; put(e[0], e[1], e[2], 4); }
        for (let k = 0; k < 8; k++) { const a = k * .785; for (let q = 1; q <= 4; q++) leaf(Math.round(e[0] + Math.cos(a) * q), e[1] + (q < 2 ? 1 : q < 4 ? 1 - (q > 2 ? 1 : 0) : -1), Math.round(e[2] + Math.sin(a) * q), 5); } leaf(e[0], e[1] + 1, e[2], 5); },
      dead(x, y, z, L) { const h = ri(4, 7); for (let j = -1; j < h; j++) put(x, y + j, z, L); for (let k = 0; k < 3; k++) { const an = R() * 6.28; limb(x, y + ri(2, h - 1), z, Math.cos(an), .7, Math.sin(an), ri(1, 3), L); } },
      fallen(x, y, z, L) { const ax = R() < .5, n = ri(4, 7); for (let k = 0; k < n; k++) { const X = x + (ax ? k : 0), Z = z + (ax ? 0 : k), o = g.get(X, y, Z); if (o && !(g.B[o] && g.B[o].cross) || !g.get(X, y - 1, Z)) break; g.set(X, y, Z, L); if (!g.get(X, y + 1, Z) && R() < .35) g.set(X, y + 1, Z, R() < .5 ? 1157 : 31); } },
      stump(x, y, z, L) { put(x, y, z, L); if (R() < .5) put(x, y + 1, z, 31); },
      /* a rock half in the ground, mossy in the damp */
      rock(x, y, z, r, A) { for (let a = -r; a <= r; a++) for (let b = -r; b <= r; b++) for (let c = -r; c <= r; c++) { const d = Math.hypot(a, b * 1.3, c) + R() * .55; if (d <= r + .1) { const o = g.get(x + a, y + b, z + c); if (!o || g.B[o] && g.B[o].cross) g.set(x + a, y + b, z + c, pk(A)); } } }
    };
    return T;
  }

  V.modBiomeDeco = function (x0, z0) {
    try {
      if ((this.dim || "o") !== "o") return;
      const s = this, g = { B: V.B, get: (x, y, z) => s.get(x, y, z), set: (x, y, z, t) => s.set(x, y, z, t) }, T = kit(g), N = this.N, new5 = !!this.G5;
      /* a wide slow noise chooses the wood of a stretch of land; a finer one opens glades in it */
      const rn = N((x0 + 8) * .006 + 9000, (z0 + 8) * .006 - 9000), HR = this._houseR || [];
      const free = (x, z) => !HR.some(q => x >= q[0] - 2 && x <= q[2] + 2 && z >= q[1] - 2 && z <= q[3] + 2);
      const at = (x, z) => { const [h, b] = s.colH(x, z), t = s.get(x, h, z), u = s.get(x, h + 1, z); return { h, b, t, open: (t === 1 || t === 8 || t === 172 || t === 9 || t === 83 || t === 14) && (!u || V.B[u] && V.B[u].cross) && h > s.SEA }; };
      const tries = (n, fn) => { for (let k = 0; k < n; k++) { const x = x0 + ri(0, 15), z = z0 + ri(0, 15), p = at(x, z); if (!p.open || !free(x, z)) continue; if (N(x * .045 + 60, z * .045 - 60) < -.28) continue; const w = s.get(x, p.h + 1, z); if (w) s.set(x, p.h + 1, z, 0); fn(x, p.h + 1, z, p); } };
      const floor = (n, fn) => { for (let k = 0; k < n; k++) { const x = x0 + ri(0, 15), z = z0 + ri(0, 15), p = at(x, z); if (p.open && !s.get(x, p.h + 1, z) && free(x, z)) fn(x, p.h + 1, z, p); } };
      const bi = s.colH(x0 + 8, z0 + 8)[1], green = p => p.t === 1 || p.t === 172, k5 = new5 ? 1 : .5;
      if (bi === 3) { // the old wood: big oaks close together, a dark floor of ferns, moss, mushrooms and fallen stems
        tries(7 * k5, (x, y, z, p) => { if (!green(p)) return; const r = R(); r < .3 ? T.broad(x, y, z, 224, 225, ri(8, 11), 3) : r < .75 ? T.broad(x, y, z, 4, 5, ri(6, 9), 2) : r < .9 ? T.birch(x, y, z, 78, 79, ri(8, 12)) : T.fallen(x, y, z, 4); });
        floor(34, (x, y, z, p) => { if (!green(p)) return; const r = R(); if (r < .3) s.set(x, y - 1, z, 172); else if (r < .42) s.set(x, y - 1, z, 99); else s.set(x, y, z, r < .9 ? 31 : 1157); });
        if (R() < .3) tries(1, (x, y, z) => T.rock(x, y, z, ri(1, 2), [32, 32, 99, 12])); }
      else if (bi === 10) { tries(8 * k5, (x, y, z, p) => { if (!green(p)) return; const r = R(); r < .7 ? T.broad(x, y, z, 224, 225, ri(9, 13), 3) : r < .85 ? T.broad(x, y, z, 224, 225, ri(6, 8), 2) : T.fallen(x, y, z, 224); });
        floor(40, (x, y, z, p) => { if (!green(p)) return; const r = R(); if (r < .45) s.set(x, y - 1, z, 172); else s.set(x, y, z, r < .85 ? 31 : r < .95 ? 1157 : 248); }); }
      else if (bi === 9 || bi === 5) { // conifers: giants in the old forest, firs of every age beside them
        tries((bi === 9 ? 8 : 6) * k5, (x, y, z, p) => { if (!green(p)) return; const r = R(); bi === 9 && r < .32 ? T.fir(x, y, z, 51, 171, ri(22, 31), 2) : r < .8 ? T.fir(x, y, z, 51, 171, ri(10, 17), 1) : r < .93 ? T.fir(x, y, z, 51, 171, ri(5, 8), 1) : T.fallen(x, y, z, 51); });
        floor(22, (x, y, z, p) => { if (green(p)) R() < .3 ? s.set(x, y - 1, z, R() < .5 ? 172 : 99) : s.set(x, y, z, R() < .9 ? 31 : 1112); });
        if (R() < .35) tries(1, (x, y, z) => T.rock(x, y, z, ri(1, 3), [32, 32, 12, 3, 99])); }
      else if (bi === 4) { tries(6 * k5, (x, y, z, p) => { if (green(p)) R() < .92 ? T.birch(x, y, z, 78, 79, ri(9, 14)) : T.fallen(x, y, z, 78); }); floor(16, (x, y, z, p) => { if (green(p)) s.set(x, y, z, R() < .8 ? 31 : pk([1374, 1370, 1372])); }); }
      else if (bi === 7) { // the wet warm forest
        tries(7 * k5, (x, y, z, p) => { if (!green(p)) return; const r = R(); r < .34 ? T.giant(x, y, z, 242, 1097, ri(15, 23)) : r < .8 ? T.broad(x, y, z, 242, 243, ri(6, 10), 2) : T.willow(x, y, z, 4, 1097, ri(6, 8)); });
        floor(50, (x, y, z, p) => { if (!green(p)) return; const r = R(); if (r < .18) s.set(x, y - 1, z, 99); else s.set(x, y, z, r < .85 ? 31 : r < .9 ? 150 : r < .92 ? 1111 : pk([1366, 1379, 1365])); }); }
      else if (bi === 8) { if (R() < .4) tries(1, (x, y, z) => T.rock(x, y, z, ri(1, 2), [32, 12, 99])); }
      else if (bi === 2) { if (rn > .1) tries(4 * k5, (x, y, z, p) => { if (p.t === 8) T.fir(x, y, z, 51, 171, ri(7, 15), 1); });
        else if (rn < -.22 && R() < .5) tries(2, (x, y, z, p) => { if (p.t !== 8) return; const h = R() < .15 ? ri(14, 22) : ri(5, 9), w = h > 12 ? 3 : 1.6; for (let j = -2; j < h; j++) { const r = w * (1 - Math.max(0, j) / h), q = Math.ceil(r); for (let a = -q; a <= q; a++) for (let c = -q; c <= q; c++) if (Math.hypot(a, c) <= r + R() * .3) s.set(x + a, y + j, z + c, 85); } });
        if (R() < .15) tries(1, (x, y, z) => T.rock(x, y, z, 2, [3, 1601, 12])); }
      else if (bi === 1) { if (R() < .1) tries(1, (x, y, z) => T.rock(x, y, z, ri(1, 2), [41, 41, 42])); floor(1, (x, y, z, p) => { if (p.t === 9 && R() < .3) T.dead(x, y, z, 4); }); }
      else if (bi === 6) { if (R() < .3) tries(1, (x, y, z, p) => { if (p.t !== 83) return; const h = ri(5, 13); for (let j = -1; j < h; j++) { const r = 1.3 + (j > h - 3 ? .7 : 0) - (j > h * .5 && j < h - 3 ? .5 : 0); for (let a = -2; a <= 2; a++) for (let c = -2; c <= 2; c++) if (Math.hypot(a, c) <= r) s.set(x + a, y + j, z + c, [88, 89, 84, 88][(y + j) & 3]); } }); floor(1, (x, y, z) => { if (R() < .4) T.dead(x, y, z, 51); }); }
      else { // open land: what kind changes along the way
        if (rn > .3) tries(2.5, (x, y, z, p) => { if (green(p)) T.umbrella(x, y, z, 4, 1097, ri(5, 8)); });
        else if (rn > .16) { tries(4, (x, y, z, p) => { if (green(p)) T.broad(x, y, z, 1093, 1094, ri(6, 9), ri(1, 2)); }); floor(10, (x, y, z, p) => { if (green(p) && R() < .5) s.set(x, y - 1, z, 172); }); }
        else if (rn < -.3) { tries(3, (x, y, z, p) => { if (green(p)) T.broad(x, y, z, 1095, 1096, ri(6, 9), 2); }); floor(8, (x, y, z, p) => { if (green(p)) s.set(x, y, z, pk([1372, 1373, 1377])); }); }
        else if (rn < -.14) floor(60, (x, y, z, p) => { if (green(p)) s.set(x, y, z, R() < .45 ? 31 : 1365 + ri(0, 14)); });
        else { if (R() < .5) tries(1, (x, y, z, p) => { if (green(p)) T.broad(x, y, z, 4, 5, ri(6, 9), ri(1, 3)); }); floor(20, (x, y, z, p) => { if (green(p)) s.set(x, y, z, 31); }); }
        if (R() < .07) tries(1, (x, y, z) => T.rock(x, y, z, ri(1, 3), [3, 12, 1601, 32])); }
      if (new5) for (let k = 0; k < 3; k++) { // by the water: palms where it is warm, willows where it is not
        const x = x0 + ri(0, 15), z = z0 + ri(0, 15), p = at(x, z); if (!p.open || p.h > s.SEA + 2 || !free(x, z) || p.b === 2) continue;
        if ((p.b === 1 || p.b === 7 || p.b === 6) && R() < .6) T.palm(x, p.h + 1, z); else if (p.t === 1 && R() < .4) T.willow(x, p.h + 1, z, 4, 1097, ri(5, 7)); }
    } catch (e) { if (!this._bErr) { this._bErr = 1; try { console.warn("vx biomes", e); } catch (_) {} } }
  };

  /* ---------- buildings and ruins: what suits the biome, one or two to a region ---------- */
  V.modStructs = function (E) {
    if (!this.G5) return;
    const s = this, { spot, lvl, F, NF, H, S, bio } = E, set = (x, y, z, t) => s.set(x, y, z, t), get = (x, y, z) => s.get(x, y, z);
    const box = (x0, y0, z0, x1, y1, z1, f) => { for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) for (let z = z0; z <= z1; z++) { const t = typeof f === "function" ? f(x, y, z, x === x0 || x === x1 || z === z0 || z === z1) : f; if (t !== undefined) set(x, y, z, t); } };
    const loot = (x, y, z, r, L) => { F("chest", x, y, z, r, 6); NF[NF.length - 1].loot = L; }, wear = (a, b, q) => R() < (q || .3) ? b : a;
    const keep = (x, z, r) => { const L = s._houseR = s._houseR || []; L.push([x + s._ox - r, z + s._oz - r, x + s._ox + r, z + s._oz + r]); };
    const gable = (x0, z0, x1, z1, y, slab, full, wall) => { for (let k = 0, a = z0 - 1, b = z1 + 1; a <= b; k++, a++, b--) for (let x = x0 - 1; x <= x1 + 1; x++) { const q = y + (k >> 1); set(x, q, a, k & 1 ? full : slab); set(x, q, b, k & 1 ? full : slab); if ((x === x0 || x === x1) && a >= z0) for (let z = a + 1; z < b; z++) set(x, q, z, wall); } };
    const GOOD = [{ 102: 3, 101: 4 }, { 103: 2, 109: 3 }, { 104: 1, 107: 3 }, { 102: 2, 7: 8 }, { 104: 2, 103: 3 }];
    const B = {
      /* a log cabin with a porch and a stone chimney */
      cabin(P) { const { x, z } = P, y = P.h, cold = bio[x + z * S] === 2, L = pk([[4, 6, 254, 50], [51, 50, 254, 50], [224, 226, 256, 226]]); lvl(x - 5, z - 5, x + 5, z + 5, y, cold ? 8 : 1, 2); keep(x, z, 7);
        box(x - 3, y, z - 3, x + 3, y, z + 2, L[1]); box(x - 3, y + 1, z - 3, x + 3, y + 3, z + 2, (a, b, c, e) => !e ? 0 : (a === x - 3 || a === x + 3) && (c === z - 3 || c === z + 2) ? L[0] : b === y + 2 && ((a + c) & 1) === 0 ? 19 : L[0]);
        gable(x - 3, z - 3, x + 3, z + 2, y + 4, cold ? 260 : L[2], cold ? 261 : L[3], L[1]); for (let q = y + 1; q < y + 9; q++) set(x + 4, q, z - 1, 12); set(x + 4, y, z - 1, 12);
        set(x, y + 1, z + 2, 287); set(x, y + 2, z + 2, 288); box(x - 3, y, z + 3, x + 3, y, z + 4, L[1]); for (const a of [-3, 3]) { set(x + a, y + 1, z + 4, 251); set(x + a, y + 2, z + 4, 251); } for (let a = -3; a <= 3; a++) { set(x + a, y + 3, z + 3, L[2]); set(x + a, y + 3, z + 4, L[2]); }
        F("bed", x - 2, y + 1, z - 2, 0, 6); F("fireplace", x + 2, y + 1, z - 2, 0); F("table", x + 2, y + 1, z + 1, 2, 6); F("chair", x + 1, y + 1, z + 1, 1, 6); set(x - 2, y + 3, z + 1, 7); loot(x - 1, y + 1, z - 2, 0, pk(GOOD)); F("barrel", x - 3, y + 1, z + 3, 0); },
      /* a round stone watchtower, its top broken off on one side */
      tower(P) { const { x, z } = P, y = P.h, h = ri(12, 18); lvl(x - 5, z - 5, x + 5, z + 5, y, 1, 2); keep(x, z, 6);
        for (let j = 0; j <= h + 2; j++) for (let a = -4; a <= 4; a++) for (let c = -4; c <= 4; c++) { const d = Math.hypot(a, c); if (d > 4.3) continue; const Y = y + j, rim = d > 3.2; if (rim) { if (j > h - 3 && a > 1 && R() < (j - h + 4) / 6) continue; if (j === h + 2 && ((a + c) & 1)) continue; set(x + a, Y, z + c, j % 5 === 3 && (a === 0 || c === 0) ? 0 : wear(36, 32)); } else set(x + a, Y, z + c, j % 5 === 0 && j <= h ? 50 : 0); }
        for (let j = 1; j <= h; j++) { const an = j * .62, a = Math.round(Math.cos(an) * 2.3), c = Math.round(Math.sin(an) * 2.3); set(x + a, y + j, z + c, 12); for (let q = 1; q < 4; q++) set(x + a, y + j + q, z + c, 0); }
        for (const q of [1, 2]) { set(x, y + q, z + 4, 0); set(x, y + q, z + 3, 0); } set(x - 2, y + 6, z, 7); loot(x, y + h - h % 5 + 1, z, 0, pk(GOOD)); },
      /* an abbey nobody has prayed in for long: arches, a gable wall with a round window, trees of moss */
      abbey(P) { const { x, z } = P, y = P.h, m = () => wear(36, 32, .4); lvl(x - 6, z - 10, x + 6, z + 10, y, 1, 2); keep(x, z, 11); box(x - 5, y, z - 9, x + 5, y, z + 9, () => wear(12, R() < .5 ? 1 : 32, .5));
        for (const a of [-5, 5]) for (let c = -9; c <= 9; c++) { const col = (c + 9) % 3 === 0, h = col ? ri(5, 9) : ri(1, 7); for (let j = 1; j <= h; j++) if (col || j === 1 || j >= 6) set(x + a, y + j, z + c, m()); if (!col && h > 5) set(x + a, y + 5, z + c, m()); }
        for (let a = -5; a <= 5; a++) { const h = 11 - Math.abs(a) + ri(-1, 1); for (let j = 1; j <= h; j++) { const w = Math.hypot(a, j - 6) < 2.4; set(x + a, y + j, z - 9, w ? (Math.hypot(a, j - 6) < 1.2 ? 1043 : 1035) : m()); } if (Math.abs(a) > 1) for (let j = 1; j <= Math.max(1, h - 5); j++) set(x + a, y + j, z + 9, m()); }
        for (let c = -5; c <= 6; c += 3) for (const a of [-2, 2]) if (R() < .7) F("bench", x + a, y + 1, z + c, 2); box(x - 1, y + 1, z - 7, x + 1, y + 1, z - 7, 36); F("candles", x, y + 2, z - 7, 0); loot(x + 3, y + 1, z - 8, 0, pk(GOOD)); },
      /* a windmill with four sails */
      mill(P) { const { x, z } = P, y = P.h; lvl(x - 5, z - 5, x + 5, z + 5, y, 1, 2); keep(x, z, 8); for (let j = 0; j <= 12; j++) { const r = 4 - j * .14; for (let a = -4; a <= 4; a++) for (let c = -4; c <= 4; c++) { const d = Math.hypot(a, c); if (d > r + .3) continue; set(x + a, y + j, z + c, d > r - .8 ? j < 4 ? wear(36, 12) : (j === 6 || j === 9) && (a === 0 || c === 0) ? 19 : 1000 : j % 5 === 0 ? 6 : 0); } }
        for (let k = 0; k < 4; k++) for (let a = -4 + k; a <= 4 - k; a++) for (let c = -4 + k; c <= 4 - k; c++) set(x + a, y + 13 + k, z + c, 226); set(x, y + 1, z + 4, 287); set(x, y + 2, z + 4, 288);
        for (let q = -1; q <= 9; q++) for (const [a, b] of [[1, 1], [-1, 1], [1, -1], [-1, -1]]) { if (q < 1) continue; set(x + a * q, y + 10 + b * q, z + 5, 4); if (q > 2) { set(x + a * q, y + 10 + b * (q - 1), z + 5, 47); set(x + a * q, y + 10 + b * (q - 2), z + 5, 47); } } set(x, y + 10, z + 5, 224); set(x, y + 10, z + 4, 224);
        set(x - 1, y + 1, z - 2, 45); set(x, y + 1, z - 2, 45); set(x - 1, y + 2, z - 2, 45); loot(x + 1, y + 1, z - 2, 0, { 109: 4, 650: 6 });
        for (let a = 7; a <= 13; a++) for (let c = -4; c <= 4; c++) { const h = x + a < S && z + c > 0 && z + c < S ? H(x + a, z + c) : -1; if (h > s.SEA && get(x + a, h, z + c) === 1) { set(x + a, h, z + c, a === 10 ? 10 : 1195); set(x + a, h + 1, z + c, a === 10 ? 0 : 1199); } } },
      /* a small castle: four towers, a curtain wall you can walk on, a hall in the yard */
      castle(P) { const { x, z } = P, y = P.h, r = 11, m = () => wear(36, 12, .22); lvl(x - r - 2, z - r - 2, x + r + 2, z + r + 2, y, 1, 3); keep(x, z, r + 4);
        for (let k = -r; k <= r; k++) for (const [a, c, i, o] of [[k, -r, 0, 1], [k, r, 0, -1], [-r, k, 1, 0], [r, k, -1, 0]]) { for (let j = 1; j <= 6; j++) set(x + a, y + j, z + c, m()); if (k & 1) set(x + a, y + 7, z + c, 36); set(x + a + i, y + 5, z + c + o, 12); }
        for (const a of [-r, r]) for (const c of [-r, r]) for (let j = 0; j <= 12; j++) for (let i = -3; i <= 3; i++) for (let k = -3; k <= 3; k++) { const d = Math.hypot(i, k); if (d > 3.3) continue; if (j === 12) { if (d > 2.3 && ((i + k) & 1)) set(x + a + i, y + j, z + c + k, 36); continue; } set(x + a + i, y + j, z + c + k, d > 2.3 ? (j === 8 && (i === 0 || k === 0) ? 0 : m()) : j === 5 || j === 11 || j === 0 ? 50 : 0); }
        for (const a of [-r, r]) for (const c of [-r, r]) { const sx = -Math.sign(a), sz = -Math.sign(c); for (const j of [1, 2, 6, 7]) { set(x + a + sx * 3, y + j, z + c, 0); set(x + a, y + j, z + c + sz * 3, 0); } for (let j = 13; j < 17; j++) set(x + a, y + j, z + c, 291); for (let q = 1; q < 4; q++) { set(x + a + q, y + 16, z + c, 1014); set(x + a + q, y + 15, z + c, 1014); } }
        for (let a = -1; a <= 1; a++) for (let j = 1; j <= 4 - (a ? 1 : 0); j++) set(x + a, y + j, z + r, 0); for (const a of [-2, 2]) set(x + a, y + 4, z + r + 1, 7); for (let c = -r + 1; c <= r + 5; c++) for (let a = -1; a <= 1; a++) if (c > -2) set(x + a, y, z + c, 12);
        box(x - 5, y, z - 8, x + 5, y, z - 2, 36); box(x - 5, y + 1, z - 8, x + 5, y + 5, z - 2, (a, b, c, e) => !e ? 0 : (b === y + 3 || b === y + 4) && ((a + c) % 3 + 3) % 3 === 0 ? 1035 : m()); gable(x - 5, z - 8, x + 5, z - 2, y + 6, 256, 226, 36); for (const j of [1, 2]) set(x, y + j, z - 2, 0); for (let a = -3; a <= 3; a++) F(a % 2 ? "chair" : "table", x + a, y + 1, z - 5, 0, 226);
        F("armchair", x, y + 1, z - 7, 0); set(x - 4, y + 3, z - 7, 7); set(x + 4, y + 3, z - 7, 7); loot(x - 4, y + 1, z - 7, 0, { 104: 3, 103: 5, 122: 1 }); set(x + 7, y + 1, z - 6, 22); set(x + 7, y + 1, z - 5, 33); for (let j = 0; j < 4; j++) for (const [a, c] of [[6, 5], [8, 5], [6, 7], [8, 7], [7, 5], [7, 7], [6, 6], [8, 6]]) if (j < 2) set(x + a, y + j, z + c, 12); set(x + 7, y, z + 6, 10); },
      /* tents round a fire */
      camp(P) { const { x, z } = P, y = P.h; lvl(x - 5, z - 5, x + 5, z + 5, y, bio[x + z * S] === 1 ? 9 : 1, 2); keep(x, z, 6); set(x, y, z, 12); set(x, y + 1, z, 7); for (const [a, c] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) set(x + a, y, z + c, 12); for (const [a, c] of [[2, 0], [-2, 1]]) set(x + a, y + 1, z + c, 4);
        for (const [c, w] of [[-4, 48], [4, 1146]]) { const d = c < 0 ? 1 : -1; for (let q = 0; q < 3; q++) for (const a of [-2, -1, 0, 1, 2]) set(x + a, y + 3 - Math.abs(a), z + c + q * d - d, w); F("bed", x, y + 1, z + c, c < 0 ? 0 : 2, 6); } loot(x + 3, y + 1, z + 1, 3, { 107: 4, 7: 6, 101: 3 }); F("barrel", x - 3, y + 1, z - 1, 0); },
      /* the desert's stepped tomb, a shaft down to its treasure */
      pyramid(P) { const { x, z } = P, y = P.h, r = 10; lvl(x - r, z - r, x + r, z + r, y, 9, 41); keep(x, z, r); for (let k = 0; k <= r; k++) box(x - r + k, y + k, z - r + k, x + r - k, y + k, z + r - k, (a, b, c, e) => e ? wear(41, 42, .2) : k > 0 && k < 5 && Math.abs(a - x) < 5 && Math.abs(c - z) < 5 ? 0 : 41);
        for (let c = 5; c <= r; c++) for (let j = 1; j <= 3; j++) for (let a = -1; a <= 1; a++) set(x + a, y + j, z + c, 0); for (const a of [-3, 3]) for (const c of [-3, 3]) for (let j = 1; j < 5; j++) set(x + a, y + j, z + c, 42); for (const a of [-2, 2]) for (let j = 1; j <= 6; j++) set(x + a, y + j, z + r + 1, 42); set(x - 4, y + 2, z, 7); set(x + 4, y + 2, z, 7);
        for (let j = -9; j <= 0; j++) for (let a = -2; a <= 2; a++) for (let c = -2; c <= 2; c++) { const e = Math.abs(a) === 2 || Math.abs(c) === 2; set(x + a, y + j, z + c, j === -9 ? 41 : j < -5 && !e ? 0 : j >= -5 && !a && !c ? 0 : 41); } for (let j = -5; j <= 0; j++) set(x + 1, y + j, z, (j & 1) ? 262 : 41); loot(x - 1, y - 8, z - 1, 0, { 104: 4, 103: 8, 34: 2 }); loot(x + 1, y - 8, z + 1, 2, { 44: 4, 103: 4 }); set(x - 1, y - 7, z + 1, 7); },
      /* water under palms */
      oasis(P) { const { x, z } = P, y = P.h, T = kit({ B: V.B, get, set }); lvl(x - 6, z - 6, x + 6, z + 6, y, 9, 41); keep(x, z, 7); for (let a = -5; a <= 5; a++) for (let c = -5; c <= 5; c++) { const d = Math.hypot(a, c * 1.3) + R() * .5; if (d < 3) { set(x + a, y, z + c, 10); set(x + a, y - 1, z + c, 9); } else if (d < 5) { set(x + a, y, z + c, 1); if (R() < .5) set(x + a, y + 1, z + c, R() < .8 ? 31 : 29); } } for (const [a, c] of [[-4, 1], [4, -1], [1, 4], [-2, -4]]) if (R() < .9) T.palm(x + a, y + 1, z + c); },
      /* a temple the forest took back */
      jungle(P) { const { x, z } = P, y = P.h, m = () => wear(32, R() < .5 ? 99 : 36, .5); lvl(x - 7, z - 7, x + 7, z + 7, y, 1, 2); keep(x, z, 7); for (let k = 0; k < 4; k++) { const r = 7 - k; box(x - r, y + k * 2 + 1, z - r, x + r, y + k * 2 + 2, z + r, (a, b, c, e) => e || k === 3 ? m() : 0); box(x - r + 1, y + k * 2 + 2, z - r + 1, x + r - 1, y + k * 2 + 2, z + r - 1, (a, b, c) => Math.abs(a - x) < 2 && Math.abs(c - z) < 2 ? 0 : m()); }
        for (let k = 0; k < 8; k++) for (let a = -1; a <= 1; a++) { for (let j = 1; j <= k; j++) set(x + a, y + j, z + 11 - k, m()); set(x + a, y + k + 1, z + 11 - k, 285); } box(x - 2, y + 9, z - 2, x + 2, y + 12, z + 2, (a, b, c, e) => e && (Math.abs(a - x) === 2 && Math.abs(c - z) === 2 || b === y + 12) ? m() : b === y + 12 ? m() : 0); set(x, y + 9, z, 34); loot(x - 4, y + 1, z - 4, 0, { 104: 3, 103: 6, 174: 2 }); set(x + 3, y + 2, z, 7); },
      igloo(P) { const { x, z } = P, y = P.h; lvl(x - 5, z - 5, x + 5, z + 7, y, 8, 2); keep(x, z, 7); for (let a = -4; a <= 4; a++) for (let c = -4; c <= 4; c++) for (let j = 1; j <= 5; j++) { const d = Math.hypot(a, c, j * .95); if (d <= 4.5) set(x + a, y + j, z + c, d > 3.5 ? 46 : 0); } for (let c = 3; c <= 6; c++) for (let a = -1; a <= 1; a++) for (let j = 1; j <= 3; j++) set(x + a, y + j, z + c, a || j === 3 ? 46 : 0); set(x + 2, y + 2, z - 2, 7); F("bed", x - 2, y + 1, z - 1, 0, 50); set(x + 2, y + 1, z, 22); loot(x, y + 1, z - 3, 0, pk(GOOD)); },
      /* a hut on stilts with a cauldron */
      witch(P) { const { x, z } = P, y = P.h + 3; keep(x, z, 6); for (const a of [-2, 2]) for (const c of [-3, 3]) for (let q = y + 4; q > y - 12; q--) { const t = get(x + a, q, z + c); if (q < y && t && t !== 10 && !(V.B[t] && V.B[t].cross)) break; set(x + a, q, z + c, 224); } box(x - 3, y, z - 3, x + 3, y, z + 5, 50); box(x - 2, y + 1, z - 3, x + 2, y + 3, z + 3, (a, b, c, e) => !e ? 0 : Math.abs(a - x) === 2 && Math.abs(c - z) === 3 ? 224 : b === y + 2 && a !== x && c === z ? 0 : 50); gable(x - 2, z - 3, x + 2, z + 3, y + 4, 256, 226, 50); set(x, y + 1, z + 3, 0); set(x, y + 2, z + 3, 0);
        for (let k = 0; k < 10; k++) { const Z = z + 6 + k, Y = y - k; if (get(x, Y, Z) && get(x, Y, Z) !== 10) break; set(x, Y, Z, 281); } F("cauldron", x + 1, y + 1, z - 2, 0); set(x - 1, y + 1, z - 2, 23); set(x - 1, y + 2, z - 2, 23); F("candles", x - 1, y + 1, z + 1, 0); loot(x + 1, y + 1, z + 1, 3, { 28: 3, 44: 2 }); },
      /* stones of the dead under bare trees */
      graves(P) { const { x, z } = P, y = P.h, T = kit({ B: V.B, get, set }); lvl(x - 6, z - 6, x + 6, z + 6, y, 172, 2); keep(x, z, 7); for (let a = -6; a <= 6; a++) for (const c of [-6, 6]) { if (a) set(x + a, y + 1, z + c, 251); set(x + c, y + 1, z + a, 251); } for (let a = -4; a <= 4; a += 2) for (let c = -3; c <= 4; c += 3) if (R() < .8) F("grave", x + a, y + 1, z + c, 0); T.dead(x - 5, y + 1, z - 5, 51); T.dead(x + 5, y + 1, z + 4, 51); set(x + 1, y + 1, z - 5, 1215); },
      /* a cottage up in a great tree */
      treehouse(P) { const { x, z } = P, y = P.h + 1, T = kit({ B: V.B, get, set }), h = 9; keep(x, z, 7); T.broad(x, y, z, 4, 5, 17, 3); box(x - 4, y + h, z - 4, x + 5, y + h, z + 5, 6); box(x - 4, y + h + 1, z - 4, x + 5, y + h + 1, z + 5, (a, b, c, e) => e ? 251 : 0); box(x - 3, y + h + 1, z - 3, x + 3, y + h + 3, z + 3, (a, b, c, e) => (a === x || a === x + 1) && (c === z || c === z + 1) ? 4 : !e ? 0 : b === y + h + 2 && ((a + c) & 1) ? 19 : 6); box(x - 4, y + h + 4, z - 4, x + 4, y + h + 4, z + 4, 252); box(x - 2, y + h + 5, z - 2, x + 2, y + h + 5, z + 2, 252); for (const j of [1, 2]) set(x + 2, y + h + j, z + 3, 0);
        const Q = [[5, 5], [5, 6], [4, 6], [4, 7], [5, 7], [6, 7], [6, 6], [6, 5]]; for (let j = 0; j <= h; j++) { const q = Q[j % 8]; set(x + q[0], y + j, z + q[1], 6); for (let u = 1; u < 4; u++) if (get(x + q[0], y + j + u, z + q[1]) !== 6) set(x + q[0], y + j + u, z + q[1], 0); } F("bed", x - 2, y + h + 1, z - 2, 0, 6); loot(x - 2, y + h + 1, z + 2, 0, pk(GOOD)); set(x + 2, y + h + 3, z - 2, 7); }
    };
    /* a lighthouse on the shore and a stone bridge over a river, where the land allows */
    const shore = () => { for (let t = 0; t < 260; t++) { const x = ri(8, S - 9), z = ri(8, S - 9), h = H(x, z); if (h <= s.SEA || h > s.SEA + 4) continue; let w = 0; for (const [a, c] of [[7, 0], [-7, 0], [0, 7], [0, -7]]) if (H(x + a, z + c) < s.SEA - 2) w++; if (w) return { x, z, h }; } return null; };
    B.light = () => { const P = shore(); if (!P) return; const { x, z } = P, y = P.h; lvl(x - 4, z - 4, x + 4, z + 4, y, 12, 3); keep(x, z, 6); for (let j = 0; j <= 20; j++) { const r = 3.4 - j * .055; for (let a = -4; a <= 4; a++) for (let c = -4; c <= 4; c++) { const d = Math.hypot(a, c); if (d > r + .3) continue; set(x + a, y + j, z + c, d > r - .8 ? (j >> 2) & 1 ? 1014 : 1000 : 0); } } for (let j = 1; j <= 20; j++) { const an = j * .8; set(x + Math.round(Math.cos(an) * 1.3), y + j, z + Math.round(Math.sin(an) * 1.3), 12); }
      for (let a = -3; a <= 3; a++) for (let c = -3; c <= 3; c++) { if (Math.hypot(a, c) > 3.4) continue; const e = Math.hypot(a, c) > 2.4; if (e) { set(x + a, y + 21, z + c, 36); set(x + a, y + 22, z + c, 251); } if (!e && Math.max(Math.abs(a), Math.abs(c)) === 2) for (let j = 22; j < 25; j++) set(x + a, y + j, z + c, 19); set(x + a, y + 25, z + c, e ? 268 : 1014); } set(x, y + 22, z, 43); set(x, y + 23, z, 43); set(x, y + 1, z + 3, 287); set(x, y + 2, z + 3, 288); };
    B.bridge = () => { for (let t = 0; t < 400; t++) { const x = ri(4, S - 5), z = ri(4, S - 5), ax = R() < .5; if (H(x, z) > s.SEA - 3) continue; const lim = q => { for (let k = 1; k < 15; k++) { const X = x + (ax ? q * k : 0), Z = z + (ax ? 0 : q * k); if (X < 1 || Z < 1 || X > S - 2 || Z > S - 2) return 0; if (H(X, Z) > s.SEA) return k; } return 0; }, a = lim(1), b = lim(-1); if (!a || !b || a + b < 7) continue;
      const n = a + b, up = Math.min(4, 2 + (n >> 3)); for (let k = -b - 2; k <= a + 2; k++) { const u = (k + b) / n, y = s.SEA + 1 + Math.max(0, Math.round(Math.sin(Math.max(0, Math.min(1, u)) * Math.PI) * up)); for (let w = -2; w <= 2; w++) { const X = x + (ax ? k : w), Z = z + (ax ? w : k); if (X < 0 || Z < 0 || X >= S || Z >= S) continue; for (let q = 1; q < 5; q++) { const o = get(X, y + q, Z); if (o) set(X, y + q, Z, 0); } set(X, y, Z, Math.abs(w) === 2 ? 36 : wear(12, 32)); if (Math.abs(w) === 2) { set(X, y + 1, Z, 268); if ((k + b) % 5 === 0) set(X, y + 1, Z, 36); if ((k + b) % 10 === 5) { set(X, y + 1, Z, 36); set(X, y + 2, Z, 7); } }
        const pier = (k + b) % 6 === 3 || k <= -b || k >= a; for (let q = y - 1; q > 40; q--) { const o = get(X, q, Z); if (o && o !== 10) break; if (pier) set(X, q, Z, wear(36, 32)); else if (q === y - 1 && (k + b) % 6 !== 0) set(X, q, Z, 36); } } } return; } };
    /* a ship on the sea's floor */
    B.wreck = () => { for (let t = 0; t < 200; t++) { const x = ri(10, S - 11), z = ri(10, S - 11), y = H(x, z); if (y > s.SEA - 9) continue; for (let k = -8; k <= 8; k++) { const w = Math.round(3 * Math.sqrt(1 - Math.pow(k / 9, 2))); for (let c = -w; c <= w; c++) for (let j = 0; j <= 3; j++) { const e = Math.abs(c) === w || j === 0; if (e && R() > .18) set(x + k, y + j + (c > 0 ? 0 : 1), z + c, wear(51, 50, .6)); } } for (let j = 1; j < 7; j++) set(x + 1, y + j, z + Math.floor(j / 2), 51); loot(x - 4, y + 2, z, 0, { 103: 8, 104: 3, 44: 3 }); return; } };
    const mid = bio[(S >> 1) + (S >> 1) * S], L = { 0: ["cabin", "tower", "mill", "castle", "abbey", "camp", "bridge", "light"], 1: ["pyramid", "oasis", "oasis", "camp", "wreck"], 2: ["igloo", "cabin", "tower", "camp"], 3: ["treehouse", "cabin", "abbey", "camp", "graves", "bridge"], 4: ["cabin", "mill", "tower", "camp", "bridge"], 5: ["cabin", "camp", "tower", "graves", "bridge"], 6: ["camp", "tower"], 7: ["jungle", "treehouse", "witch", "bridge"], 8: ["abbey", "tower", "castle", "bridge"], 9: ["cabin", "graves", "witch", "camp"], 10: ["graves", "witch", "abbey", "treehouse"] }[mid] || ["cabin"];
    const n = E.home ? 1 : (R() < .62 ? 1 : 0) + (R() < .3 ? 1 : 0), R0 = { castle: 13, abbey: 10, pyramid: 10, jungle: 9, mill: 8, treehouse: 7 }, water = { light: 1, bridge: 1, wreck: 1 }; let wet = 0; for (let k = 0; k < 40; k++) if (H(ri(0, S - 1), ri(0, S - 1)) < s.SEA - 6) wet++;
    for (let k = 0; k < n; k++) { let w = wet > 5 && R() < .7 ? pk(["wreck", "light", "bridge"]) : pk(L); if (w === "castle" && R() < .4) w = "tower"; if (water[w]) { B[w](); continue; } const P = spot(w === "pyramid" || w === "oasis" ? 1 : w === "igloo" ? 2 : null, R0[w] || 6); if (P && P.v < (R0[w] || 6) * (R0[w] || 6) * .55) { B[w](P); (s._built = s._built || []).push([w, P.x + s._ox, P.z + s._oz, P.h]); } }
  };
})(typeof Voxel !== "undefined" ? Voxel : null);
