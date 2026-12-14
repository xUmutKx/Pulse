"use strict";
/* ============================================================================
 * VoxelCraft — biomes.js  (a SEPARATE, editable file; the game loads it right
 * after voxel.js, so you can change the world's variety here without touching
 * the engine).  It only ADDS things on top of the ground the engine already
 * made (trees, ground cover, flowers, mushrooms, little features), so it can
 * never break the terrain itself or the way two chunks meet.
 *
 * Each "region" is a wide, slow stripe of the map (like a Minecraft biome) and
 * brings its own trees and ground.  Add, remove or retune a region in REGIONS
 * below — nothing else needs to change.
 *
 * Block ids used here are the ones the engine already ships (see voxel.js B):
 *   logs/leaves  : oak 20/52, birch 112/114, spruce 20/171, cherry 220/221,
 *                  dark-oak 224/225, canopy 242/243, maple 1093/1094,
 *                  jacaranda 1095/1096, azalea 195/196, mossy-oak leaves 1097
 *   ground cover : grass 1, podzol 172, moss 1152, moss-block 140,
 *                  rough dirt 1130, coarse/rooted 193, red sand 120, snow 8
 *   plants       : flowers 1365..1379, azalea bloom 150, berry bush 1112,
 *                  red/brown/grey mushroom 28/29/1157, dead bush 55, pumpkin 102
 * ============================================================================ */
(function (V) {
  if (!V) return;
  var R = function () { return Math.random(); };
  var ri = function (a, b) { return a + Math.floor(R() * (b - a + 1)); };
  var pk = function (a) { return a[Math.floor(R() * a.length)]; };

  /* a small round-crowned tree, built by hand (the engine's own tree helpers
     are private): a trunk of `log`, a leaf blob around the top */
  function tree(g, x, y, z, log, leaf, h, rx, ry) {
    for (var j = 0; j < h; j++) g.set(x, y + j, z, log);
    var top = y + h;
    for (var a = -rx; a <= rx; a++) for (var b = -ry; b <= ry + 1; b++) for (var c = -rx; c <= rx; c++) {
      var d = (a * a) / (rx * rx + 0.01) + ((b - 0.5) * (b - 0.5)) / (ry * ry + 0.5) + (c * c) / (rx * rx + 0.01);
      if (d > 1 || (d > 0.7 && R() < 0.35)) continue;
      if (!g.get(x + a, top + b - 1, z + c)) g.set(x + a, top + b - 1, z + c, leaf);
    }
  }
  /* a tall thin stalk (bamboo / sugar-cane feel) */
  function stalk(g, x, y, z, blk, h) { for (var j = 0; j < h; j++) if (!g.get(x, y + j, z)) g.set(x, y + j, z, blk); }

  /* the regions.  weight is only a comment of how common each is.  `ground`
     repaints the very top block; `fn(g,x,y,z)` adds whatever grows there. */
  var REGIONS = [
    { n: "oak woods",       fn: function (g, x, y, z) { if (R() < 0.10) tree(g, x, y + 1, z, 20, 52, ri(4, 6), 2, 2); } },
    { n: "birch grove",     fn: function (g, x, y, z) { if (R() < 0.10) tree(g, x, y + 1, z, 112, 114, ri(5, 7), 2, 2); } },
    { n: "maple forest",    ground: 172, fn: function (g, x, y, z) { if (R() < 0.12) tree(g, x, y + 1, z, 1093, 1094, ri(5, 7), 2, 2); else if (R() < 0.12) g.set(x, y + 1, z, 1157); } },
    { n: "jacaranda grove", fn: function (g, x, y, z) { if (R() < 0.10) tree(g, x, y + 1, z, 1095, 1096, ri(5, 8), 3, 2); else if (R() < 0.18) g.set(x, y + 1, z, pk([1372, 1373, 1377])); } },
    { n: "deep jungle",     ground: 140, fn: function (g, x, y, z) { if (R() < 0.16) tree(g, x, y + 1, z, 242, 1097, ri(7, 11), 3, 3); else if (R() < 0.3) g.set(x, y + 1, z, pk([39, 1152])); } },
    { n: "azalea thicket",  ground: 193, fn: function (g, x, y, z) { if (R() < 0.14) tree(g, x, y + 1, z, 195, 196, ri(4, 6), 2, 2); else if (R() < 0.25) g.set(x, y + 1, z, 150); } },
    { n: "cherry hills",    fn: function (g, x, y, z) { if (R() < 0.08) tree(g, x, y + 1, z, 220, 221, ri(4, 6), 3, 2); else if (R() < 0.22) g.set(x, y + 1, z, 223); } },
    { n: "flower meadow",   fn: function (g, x, y, z) { if (R() < 0.45 && !g.get(x, y + 1, z)) g.set(x, y + 1, z, 1365 + ri(0, 14)); } },
    { n: "berry woods",     ground: 172, fn: function (g, x, y, z) { if (R() < 0.10) tree(g, x, y + 1, z, 20, 171, ri(4, 6), 2, 2); else if (R() < 0.12) g.set(x, y + 1, z, 1112); } },
    { n: "mushroom glade",  ground: 140, fn: function (g, x, y, z) { var m = R(); if (m < 0.18) g.set(x, y + 1, z, 28); else if (m < 0.34) g.set(x, y + 1, z, 29); else if (m < 0.42) g.set(x, y + 1, z, 1157); } },
    { n: "dark forest",     ground: 172, fn: function (g, x, y, z) { if (R() < 0.16) tree(g, x, y + 1, z, 224, 225, ri(5, 7), 3, 2); } },
    { n: "bamboo stand",    fn: function (g, x, y, z) { if (R() < 0.35) stalk(g, x, y + 1, z, 171, ri(4, 8)); else if (R() < 0.12) tree(g, x, y + 1, z, 20, 52, ri(4, 5), 2, 2); } },
    { n: "savanna",         fn: function (g, x, y, z) { if (R() < 0.05) tree(g, x, y + 1, z, 20, 1097, ri(4, 6), 3, 1); else if (R() < 0.3) g.set(x, y + 1, z, 39); } },
    { n: "dry scrub",       ground: 120, fn: function (g, x, y, z) { if (R() < 0.18) g.set(x, y + 1, z, 55); } },
    { n: "pumpkin patch",   fn: function (g, x, y, z) { if (R() < 0.05 && !g.get(x, y + 1, z)) g.set(x, y + 1, z, 102); else if (R() < 0.2) g.set(x, y + 1, z, 39); } },
    { n: "snowy pines",     ground: 8, fn: function (g, x, y, z) { if (R() < 0.10) tree(g, x, y + 1, z, 20, 173, ri(6, 9), 2, 3); } }
  ];

  /* one decoration pass for a chunk whose corner is (x0,z0); the engine calls
     this from decorate(), inside its own per-chunk seeded random, so the world
     comes out the same every time. */
  V.modBiomeDeco = function (x0, z0) {
    try {
      var self = this;
      /* the region: a slow, wide noise over the map (so one region runs for
         hundreds of blocks), only in the overworld and only on land */
      if ((this.dim || "o") !== "o") return;
      var rn = this.N((x0 + 8) * 0.0025 + 9000, (z0 + 8) * 0.0025 - 9000);
      var vn = this.N((x0 + 8) * 0.006 - 4000, (z0 + 8) * 0.006 + 4000);
      var idx = Math.floor(((rn + 1) / 2) * REGIONS.length + vn * 2.2) ;
      idx = ((idx % REGIONS.length) + REGIONS.length) % REGIONS.length;
      var reg = REGIONS[idx];
      var api = { get: function (x, y, z) { return self.get(x, y, z); }, set: function (x, y, z, t) { self.set(x, y, z, t); } };
      for (var lx = 0; lx < 16; lx++) for (var lz = 0; lz < 16; lz++) {
        var x = x0 + lx, z = z0 + lz, y = this.top(x, z);
        var ground = this.get(x, y, z);
        /* only decorate natural grassy/sandy ground that is open to the sky and
           dry — never water, snow caps we didn't make, or built blocks */
        if (ground !== 1 && ground !== 2 && ground !== 18 && ground !== 120) continue;
        if (this.get(x, y + 1, z)) continue;
        if (reg.ground && R() < 0.75) this.set(x, y, z, reg.ground);
        reg.fn(api, x, y, z);
      }
    } catch (e) { if (!this._bErr) { this._bErr = 1; try { console.warn("biomes", e); } catch (_) {} } }
  };
})(typeof Voxel !== "undefined" ? Voxel : null);
