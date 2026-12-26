struct Globals {
    vp: mat4x4<f32>,
    eye: vec4<f32>,
    time: vec4<f32>,   // x: seconds, y: floor y, z: aspect, w: how far the disc is in the console (its light comes up)
    room: vec4<f32>,   // x: backdrop, y: shelf, z: lights, w: 1 on the light setting for weak phones
    accent: vec4<f32>,
};
@group(0) @binding(0) var<uniform> g: Globals;
@group(1) @binding(0) var tex: texture_2d<f32>;
@group(1) @binding(1) var smp: sampler;

struct VIn {
    @location(0) pos: vec3<f32>,
    @location(1) normal: vec3<f32>,
    @location(2) uv: vec2<f32>,
    @location(3) tint: vec4<f32>,   // rgb: colour factor, a: how much of the texture (1) or the flat colour (0)
};
struct VOut {
    @builtin(position) clip: vec4<f32>,
    @location(0) world: vec3<f32>,
    @location(1) normal: vec3<f32>,
    @location(2) uv: vec2<f32>,
    @location(3) tint: vec4<f32>,
};

@vertex
fn vs(v: VIn) -> VOut {
    var o: VOut;
    o.clip = g.vp * vec4<f32>(v.pos, 1.0);
    o.world = v.pos;
    o.normal = v.normal;
    o.uv = v.uv;
    o.tint = v.tint;
    return o;
}

fn hash21(p: vec2<f32>) -> f32 {
    var q = fract(p * vec2<f32>(123.34, 456.21));
    q = q + dot(q, q + 45.32);
    return fract(q.x * q.y);
}
fn noise(p: vec2<f32>) -> f32 {
    let i = floor(p); let f = fract(p); let u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash21(i), hash21(i + vec2<f32>(1.0, 0.0)), u.x), mix(hash21(i + vec2<f32>(0.0, 1.0)), hash21(i + vec2<f32>(1.0, 1.0)), u.x), u.y);
}

// What the shiny things mirror: two long lamps over the shelf and a window behind the viewer, soft at their edges.
fn studio(r: vec3<f32>) -> vec3<f32> {
    let up = max(r.y, 0.0);
    let k = 1.0 / max(r.z + 1.2, 0.15);
    let p = vec2<f32>(r.x * k, r.y * k);
    let lamp = smoothstep(0.10, 0.0, abs(p.y - 0.46 - p.x * 0.35)) * smoothstep(0.75, 0.35, abs(p.x));
    let win = smoothstep(0.17, 0.12, abs(p.x + 0.42)) * smoothstep(0.30, 0.24, abs(p.y - 0.06)) * step(0.012, abs(p.x + 0.42)) * step(0.012, abs(p.y - 0.06));
    var c = vec3<f32>(0.012, 0.014, 0.018) + vec3<f32>(0.05, 0.055, 0.065) * up;
    if (g.room.z > 1.5 && g.room.z < 2.5) { c = c + g.accent.rgb * lamp * 1.6 + vec3<f32>(0.9, 0.15, 0.6) * win * 0.22; }
    else if (g.room.z > 2.5) { c = c + vec3<f32>(1.0, 0.72, 0.42) * (lamp * 1.1 + win * 0.14); }
    else { c = c + vec3<f32>(0.92, 0.97, 1.0) * (lamp * 0.9 + win * 0.16); }
    return c;
}

// The light that reaches a point: x..z colour. The lamps are over the shelf, so it fades towards the ends and downwards.
fn light(p: vec3<f32>, n: vec3<f32>) -> vec3<f32> {
    let kind = g.room.z;
    if (kind < 0.5) { // even light
        let d = max(dot(n, normalize(vec3<f32>(-0.35, 0.55, 0.75))), 0.0);
        return vec3<f32>(0.55 + 0.55 * d);
    }
    let lp = vec3<f32>(-0.5, 2.6, 2.4) - p;
    let l = normalize(lp);
    let d = max(dot(n, l), 0.0);
    let pool = exp(-(p.x * p.x) * 0.55 - max(-p.z - 0.2, 0.0) * 0.55);
    let rim = pow(max(dot(n, normalize(vec3<f32>(0.95, 0.15, -0.1))), 0.0), 1.5);
    let rim2 = pow(max(dot(n, normalize(vec3<f32>(-0.95, 0.1, 0.0))), 0.0), 1.5);
    if (kind < 1.5) { return vec3<f32>(0.20, 0.22, 0.27) + vec3<f32>(1.0, 0.96, 0.90) * d * (0.25 + 0.95 * pool) + g.accent.rgb * (rim + rim2) * 0.55; } // cinema: a spot from above, blue at the edges
    if (kind < 2.5) { return vec3<f32>(0.20, 0.20, 0.28) + vec3<f32>(0.75, 0.80, 0.95) * d * (0.35 + 0.4 * pool) + g.accent.rgb * rim2 * 1.7 + vec3<f32>(1.0, 0.18, 0.65) * rim * 1.3; } // neon from both sides
    return vec3<f32>(0.30, 0.25, 0.20) + vec3<f32>(1.0, 0.80, 0.56) * d * (0.45 + 0.75 * pool); // warm lamps
}

// Materials of the furniture: the tint's alpha tells which (2 wood, 3 metal, 4 something that glows, 5 stone).
fn surface(v: VOut) -> vec3<f32> {
    let k = v.tint.a;
    let n0 = normalize(v.normal);
    let q = select(select(vec2<f32>(v.world.x, v.world.y), vec2<f32>(v.world.z, v.world.y), abs(n0.x) > 0.6), vec2<f32>(v.world.x, v.world.z), abs(n0.y) > 0.6);
    if (k < 2.5) {
        let w = q + vec2<f32>(0.0, 0.05 * noise(q * vec2<f32>(1.2, 3.0)));
        let grain = noise(w * vec2<f32>(2.2, 60.0)) * 0.55 + noise(w * vec2<f32>(5.0, 170.0)) * 0.45;
        let ring = 0.5 + 0.5 * sin((w.y + 0.12 * noise(w * vec2<f32>(0.9, 4.0))) * 46.0);
        return v.tint.rgb * (0.62 + 0.34 * grain + 0.20 * ring);
    }
    if (k < 3.5) { return v.tint.rgb * (0.86 + 0.20 * noise(q * vec2<f32>(3.0, 420.0))); }
    let m = noise(q * 3.0) * 0.6 + noise(q * 11.0) * 0.4;
    let vein = smoothstep(0.05, 0.0, abs(noise(q * vec2<f32>(1.7, 2.6)) - 0.5));
    return v.tint.rgb * (0.80 + 0.30 * m) + vec3<f32>(0.10, 0.11, 0.13) * vein;
}

fn shade(v: VOut) -> vec3<f32> {
    let t = textureSample(tex, smp, v.uv).rgb;
    if (v.tint.a > 3.8 && v.tint.a < 4.5) { return v.tint.rgb; }
    if (v.tint.a > 7.5) { // the disc: rings of colour that turn with the light
        let nd = normalize(v.normal); let ve = normalize(g.eye.xyz - v.world); let rr = length(v.uv); let an = atan2(v.uv.y, v.uv.x);
        let w = abs(dot(ve, nd)) * 5.0 + rr * 9.0 + sin(an * 2.0 + ve.x * 6.0 + v.world.y * 3.0) * 1.4;
        let ray = pow(abs(cos(an - 0.7 + ve.x * 2.0)), 24.0);
        let hue = 0.5 + 0.5 * cos(vec3<f32>(0.0, 2.1, 4.2) + w);
        return v.tint.rgb * (0.30 + 0.35 * hue) + hue * ray * 0.8 + vec3<f32>(ray * 0.35);
    }
    let own = v.tint.a > 1.5;
    var base = mix(v.tint.rgb, t, clamp(v.tint.a, 0.0, 1.0));
    if (own) { base = surface(v); }
    let n = normalize(v.normal);
    let vd = normalize(g.eye.xyz - v.world);
    let r = reflect(-vd, n);
    let fr = 0.05 + 0.95 * pow(1.0 - max(dot(n, vd), 0.0), 5.0);
    var c = base * light(v.world, n);
    // the case is under clear plastic: a sharp mirror of the lamps on top of the print, stronger at a slant
    var gloss = 0.34 + 0.9 * fr;
    if (own) { gloss = select(select(0.55, 0.9, v.tint.a < 3.5), 0.14, v.tint.a < 2.5) * (0.4 + 1.6 * fr); }
    if (g.room.w > 0.5) { let h = normalize(normalize(vec3<f32>(-0.35, 0.55, 0.75)) + vd); c = c + vec3<f32>(pow(max(dot(n, h), 0.0), 48.0) * 0.18); }
    else { c = c + studio(r) * gloss; }
    // the console's own light once the disc is in
    let dc = v.world - vec3<f32>(0.0, -0.55, 2.0);
    return c + vec3<f32>(0.10, 0.40, 1.0) * g.time.w * 0.05 * exp(-dot(dc, dc) * 1.1);
}

@fragment
fn fs(v: VOut) -> @location(0) vec4<f32> {
    return vec4<f32>(shade(v), 1.0);
}

@fragment
fn fs_reflect(v: VOut) -> @location(0) vec4<f32> {
    let d = max(g.time.y - v.world.y, 0.0);
    // wood hardly mirrors, metal and stone do, glass and the bare floor the most
    let s = g.room.y;
    let much = select(select(select(0.38, 0.13, s > 0.5 && s < 1.5), 0.46, s > 1.5 && s < 2.5), 0.32, s > 2.5);
    // only what is seen through the top of the board is a mirror image, not what would hang under its edge
    var fade = clamp(much - d * 0.34, 0.0, much);
    if (s > 0.5) { let k = (g.eye.y - g.time.y) / max(g.eye.y - v.world.y, 0.001); if (g.eye.z + k * (v.world.z - g.eye.z) > 0.62) { fade = 0.0; } }
    return vec4<f32>(shade(v) * 0.85, fade);
}

// See-through things: panes of glass (tint alpha up to 1), and the soft shadows under the boxes (alpha from 6: the strength is what is over 6).
@fragment
fn fs_glass(v: VOut) -> @location(0) vec4<f32> {
    let t = textureSample(tex, smp, v.uv).a;
    if (v.tint.a > 5.5) {
        let q = abs(v.uv - vec2<f32>(0.5)) * 2.0;
        let e = smoothstep(1.0, 0.35, q.x) * smoothstep(1.0, 0.30, q.y);
        return vec4<f32>(v.tint.rgb, e * (v.tint.a - 6.0) * t);
    }
    let n = normalize(v.normal);
    let vd = normalize(g.eye.xyz - v.world);
    let fr = 0.05 + 0.95 * pow(1.0 - abs(dot(n, vd)), 4.0);
    let m = studio(reflect(-vd, n));
    let a = clamp(v.tint.a + fr * 0.5 + max(m.r, m.b) * 0.22, 0.0, 0.92);
    return vec4<f32>(v.tint.rgb * light(v.world, n) + m * (0.5 + fr), a);
}

struct BOut {
    @builtin(position) clip: vec4<f32>,
    @location(0) uv: vec2<f32>,
};

@vertex
fn vs_bg(@builtin(vertex_index) i: u32) -> BOut {
    var p = array<vec2<f32>, 3>(vec2<f32>(-1.0, -1.0), vec2<f32>(3.0, -1.0), vec2<f32>(-1.0, 3.0));
    var o: BOut;
    o.clip = vec4<f32>(p[i], 0.999, 1.0);
    o.uv = vec2<f32>(p[i].x * 0.5 + 0.5, 0.5 - p[i].y * 0.5);
    return o;
}

// Hexagon cells: x the distance to the nearest edge, yz the cell.
fn hexes(p: vec2<f32>) -> vec3<f32> {
    let s = vec2<f32>(1.0, 1.7320508);
    let a = (fract(p / s) - 0.5) * s; let b = (fract(p / s + 0.5) - 0.5) * s;
    let q = select(b, a, dot(a, a) < dot(b, b)); let id = floor((p - q) * vec2<f32>(2.0, 1.1547005) + 0.5);
    let u = abs(q);
    return vec3<f32>(0.5 - max(dot(u, vec2<f32>(0.5, 0.8660254)), u.x), id);
}

fn backdrop(uv: vec2<f32>) -> vec3<f32> {
    let t = g.time.x; let k = g.room.x; let ac = g.accent.rgb;
    let p = vec2<f32>((uv.x - 0.5) * g.time.z, uv.y - 0.5);
    if (k < 1.5) { // the hacker's room: black and blue, a wall of hexagon plates with light running behind some of them, a grid on the floor
        let hz = 0.18;
        var c = mix(vec3<f32>(0.0015, 0.004, 0.012), ac * 0.035, exp(-dot(p - vec2<f32>(0.0, -0.05), p - vec2<f32>(0.0, -0.05)) * 5.0));
        if (p.y < hz) {
            let h = hexes(p * 9.0 + vec2<f32>(0.0, 0.2)); let r = hash21(h.yz + 3.7);
            let edge = smoothstep(0.05, 0.0, h.x);
            let pulse = 0.5 + 0.5 * sin(t * (0.4 + r) + r * 40.0);
            let sweep = exp(-pow((h.y + h.z * 0.5) * 0.175 - (fract(t * 0.07) * 6.0 - 3.0), 2.0) * 5.0);
            c = c + ac * edge * (0.05 + 0.30 * step(0.80, r) * pulse + 0.35 * sweep) + ac * 0.05 * step(0.86, r) * pulse;
            c = c * (0.75 + 0.5 * smoothstep(0.0, 0.18, h.x));
        } else {
            let d = 0.10 / (p.y - hz + 0.012); let f = vec2<f32>(p.x * d * 9.0, d * 6.0 + t * 0.25);
            let w = fwidth(f); let e = abs(fract(f + 0.5) - 0.5) / max(w, vec2<f32>(0.001));
            let line = 1.0 - min(min(e.x, e.y), 1.0);
            c = c * 0.6 + ac * line * 0.28 * smoothstep(0.0, 0.10, p.y - hz) * exp(-abs(p.x) * 1.6);
        }
        c = c + ac * 0.55 * exp(-abs(p.y - hz) * 150.0) * exp(-p.x * p.x * 8.0);
        return c;
    }
    if (k < 2.5) { // a gallery wall under lamps, a dark stone floor
        let hz = 0.20; let warm = select(vec3<f32>(0.75, 0.86, 1.0), vec3<f32>(1.0, 0.74, 0.46), g.room.z > 2.5);
        var c = vec3<f32>(0.0);
        if (p.y < hz) {
            let pl = noise(p * 90.0) * 0.12 + noise(p * 14.0) * 0.12 + 0.82;
            var l = 0.05;
            for (var i = -1; i < 2; i = i + 1) { let q = p - vec2<f32>(f32(i) * 0.21, -0.46); let y = max(q.y, 0.0); l = l + exp(-pow(q.x / (0.018 + y * 0.20), 2.0)) * exp(-y * 2.6) * 0.30; }
            let panel = 1.0 - 0.30 * smoothstep(0.006, 0.0, abs(abs(p.x) - 0.17));
            c = vec3<f32>(0.23, 0.25, 0.29) * warm * l * pl * panel;
        } else { let y = p.y - hz; let st = noise(vec2<f32>(p.x / (0.2 + y) * 2.0, 1.0 / (0.08 + y)) * 2.0); c = vec3<f32>(0.020, 0.022, 0.026) * warm * (0.6 + 0.6 * st) + warm * 0.035 * exp(-p.x * p.x * 9.0) * smoothstep(0.0, 0.1, y); }
        return c * (1.0 - 0.75 * smoothstep(0.010, 0.0, abs(p.y - hz)));
    }
    if (k < 3.5) { // space: stars, a nebula, the edge of a planet
        var c = vec3<f32>(0.001, 0.002, 0.006);
        let n1 = noise(p * 3.0 + vec2<f32>(t * 0.010, 0.0)) * 0.6 + noise(p * 8.0 - vec2<f32>(0.0, t * 0.012)) * 0.4;
        c = c + mix(ac, vec3<f32>(0.7, 0.2, 0.8), noise(p * 2.0 + 7.0)) * pow(n1, 4.0) * 0.55;
        for (var i = 0; i < 3; i = i + 1) { let s = 26.0 + f32(i) * 22.0; let q = p * s + vec2<f32>(t * 0.05 * f32(i + 1), 0.0); let id = floor(q); let h = hash21(id + f32(i) * 17.0); let o = vec2<f32>(fract(h * 71.0), fract(h * 37.0)) * 0.6 + 0.2; c = c + vec3<f32>(0.85, 0.92, 1.0) * smoothstep(0.10, 0.0, length(fract(q) - o)) * step(0.86, h) * (0.6 + 0.4 * sin(t * 2.0 + h * 50.0)); }
        let r = length(p - vec2<f32>(0.0, 1.62)); let e = 1.30 - r;
        if (e > 0.0) { c = mix(vec3<f32>(0.004, 0.014, 0.040), vec3<f32>(0.0), smoothstep(0.0, 0.25, e)); }
        return c + ac * 0.9 * exp(-abs(e) * select(26.0, 90.0, e > 0.0)) * exp(-p.x * p.x * 5.0);
    }
    return vec3<f32>(0.0); // pure black
}

@fragment
fn fs_bg(b: BOut) -> @location(0) vec4<f32> {
    if (g.room.x > 0.5) { let c = backdrop(b.uv); return vec4<f32>(c + (hash21(b.clip.xy) - 0.5) * 0.004 * step(0.0005, c.b), 1.0); }
    let t = g.time.x;
    let top = vec3<f32>(0.006, 0.040, 0.052);
    let mid = vec3<f32>(0.003, 0.022, 0.032);
    let bot = vec3<f32>(0.001, 0.004, 0.008);
    let horizon = 0.64;
    var c = mix(top, mid, smoothstep(0.0, 0.55, b.uv.y));
    c = mix(c, bot, smoothstep(horizon - 0.1, 1.0, b.uv.y));
    for (var i = 0; i < 3; i = i + 1) {
        let fi = f32(i);
        let y0 = 0.16 + fi * 0.17;
        let amp = 0.05 + fi * 0.015;
        let wave = y0 + amp * sin(b.uv.x * (4.0 + fi * 1.7) + t * (0.35 + fi * 0.18) + fi * 2.0) + 0.02 * sin(b.uv.x * 11.0 - t * 0.5 + fi);
        let d = abs(b.uv.y - wave);
        let core = smoothstep(0.010, 0.0, d);
        let glow = exp(-d * 38.0) * 0.35;
        let tint = mix(vec3<f32>(0.15, 0.55, 0.62), vec3<f32>(0.30, 0.45, 0.75), fi * 0.5);
        c = c + tint * (core * 0.35 + glow * 0.28);
    }
    let beam = smoothstep(0.0, 0.5, 1.0 - b.uv.y) * (0.5 + 0.5 * sin(b.uv.x * 9.0 + t * 0.2)) * 0.035;
    c = c + vec3<f32>(0.2, 0.5, 0.55) * beam * 0.4;
    let cell = floor(vec2<f32>(b.uv.x * 14.0, (b.uv.y + t * 0.015) * 24.0));
    let h = hash21(cell);
    let ctr = vec2<f32>(fract(h * 7.0), fract(h * 13.0));
    let f2 = fract(vec2<f32>(b.uv.x * 14.0, (b.uv.y + t * 0.015) * 24.0)) - ctr;
    let speck = smoothstep(0.09, 0.0, length(f2)) * step(0.82, h) * (0.4 + 0.6 * sin(t * 1.3 + h * 40.0));
    c = c + vec3<f32>(0.4, 0.8, 0.85) * speck * 0.35 * (1.0 - smoothstep(horizon - 0.05, horizon + 0.05, b.uv.y));
    if (b.uv.y > horizon) {
        let k = smoothstep(horizon, horizon + 0.04, b.uv.y);
        let stripe = 0.5 + 0.5 * sin(b.uv.x * 90.0);
        c = c * (1.0 - 0.25 * k) + vec3<f32>(0.03, 0.07, 0.08) * stripe * 0.35 * k * (b.uv.y - horizon);
    }
    let gl = exp(-pow((b.uv.x - 0.5) * 2.0, 2.0) - pow((b.uv.y - 0.70) * 4.5, 2.0));
    c = c + vec3<f32>(0.12, 0.26, 0.28) * gl * 0.8;
    let v = length((b.uv - vec2<f32>(0.5, 0.45)) * vec2<f32>(1.0, 0.8));
    c = c * (1.0 - smoothstep(0.45, 0.95, v) * 0.45);
    return vec4<f32>(c, 1.0);
}
