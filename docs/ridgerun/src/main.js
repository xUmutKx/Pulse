import * as THREE from '../vendor/three.module.js';
import { LENGTH, height, trailX, clamp, lerp, smooth } from './course.js';
import { buildWorld } from './world.js';
import { SUN, shared } from './light.js';
import { cockpit, loadRival } from './models.js';
import { createPost } from './post.js';
import { createAudio } from './audio.js';

const $ = id => document.getElementById(id), query = new URLSearchParams(location.search), G = 9.81;
const touch = matchMedia('(pointer: coarse)').matches, quality = query.get('q') || (touch ? 'low' : 'high');
const renderer = new THREE.WebGLRenderer({ canvas: $('view'), powerPreference: 'high-performance' }); renderer.shadowMap.enabled = true; renderer.shadowMap.type = THREE.PCFShadowMap; renderer.autoClear = false;
const scene = new THREE.Scene(), camera = new THREE.PerspectiveCamera(74, 1, 0.3, 11000), post = createPost(renderer), audio = createAudio();
await new Promise(r => setTimeout(r, 30));
const time = shared.time, [world, red] = await Promise.all([buildWorld(scene, renderer, quality), loadRival()]); scene.add(red);
const handScene = new THREE.Scene(), handCam = new THREE.PerspectiveCamera(60, 1, 0.05, 5), bars = cockpit(); handScene.environment = world.env; handScene.environmentIntensity = 0.85; handScene.add(bars);
const handSun = new THREE.DirectionalLight(0xffd3a0, 4.4); handScene.add(handSun, handSun.target); handSun.castShadow = true; handSun.shadow.mapSize.set(1024, 1024); handSun.shadow.bias = -0.0008; handSun.shadow.normalBias = 0.002; Object.assign(handSun.shadow.camera, { left: -0.7, right: 0.7, top: 0.7, bottom: -0.7, near: 0.1, far: 4 }); bars.traverse(o => { if (o.isMesh) o.castShadow = o.receiveShadow = true; });

let ratio = Math.min(devicePixelRatio, quality === 'low' ? 1 : 1.5);
function resize() { const w = innerWidth, h = innerHeight; renderer.setPixelRatio(ratio); renderer.setSize(w, h, false); post.size(Math.floor(w * ratio), Math.floor(h * ratio)); handCam.fov = 2 * Math.atan(Math.tan(Math.PI / 6) * clamp(1.25 / (w / h), 1, 1.8)) * 180 / Math.PI; // keep both hands in view on narrow screens
  for (const c of [camera, handCam]) { c.aspect = w / h; c.updateProjectionMatrix(); } }
addEventListener('resize', resize); resize();

// ---- input
const keys = new Set(), held = { left: 0, right: 0, brake: 0, hop: 0 }; let hopQueued = false;
addEventListener('keydown', e => { if (/^(Arrow|Space)/.test(e.code)) e.preventDefault(); if (e.repeat) return; keys.add(e.code); audio.start();
  if (e.code === 'Space') hopQueued = true; if (e.code === 'KeyM') toast(audio.toggle() ? RT('Sound off','Ses kapalı') : RT('Sound on','Ses açık'));
  if (e.code === 'Escape' || e.code === 'KeyP') pause(); if (e.code === 'KeyR' && mode === 'ride') reset();
  if ((e.code === 'Enter' || e.code === 'Space') && (mode === 'title' || mode === 'done')) { hopQueued = false; begin(); } });
addEventListener('keyup', e => keys.delete(e.code)); addEventListener('blur', () => { keys.clear(); if (mode === 'ride' && !query.has('auto')) pause(true); });
$('go').onclick = () => { audio.start(); begin(); }; $('again').onclick = begin; $('resume').onclick = () => pause(); $('restart').onclick = begin;
if (touch) $('pads').hidden = false;
document.querySelector('[data-pause]').onclick = () => pause();
for (const b of document.querySelectorAll('[data-pad]')) { b.onpointerdown = e => { e.preventDefault(); audio.start(); held[b.dataset.pad] = 1; if (b.dataset.pad === 'hop') hopQueued = true; }; b.onpointerup = b.onpointercancel = b.onpointerleave = () => held[b.dataset.pad] = 0; }
let padHop = false;
function input() {
  const k = (...c) => c.some(x => keys.has(x)) ? 1 : 0; let steer = k('KeyD', 'ArrowRight') - k('KeyA', 'ArrowLeft') + held.right - held.left, pedal = touch ? 1 : k('KeyW', 'ArrowUp'), brake = Math.max(k('KeyS', 'ArrowDown'), held.brake);
  const p = [...navigator.getGamepads()].find(Boolean); if (p) { const x = p.axes[0] || 0; if (Math.abs(x) > 0.12) steer += x; pedal = Math.max(pedal, p.buttons[7]?.value || 0); brake = Math.max(brake, p.buttons[6]?.value || 0); const h = p.buttons[0]?.pressed; if (h && !padHop) hopQueued = true; padHop = h; }
  return { steer: clamp(steer, -1, 1), pedal, brake };
}

// ---- riders share one set of physics
const rider = (s, off) => ({ x: trailX(s) + off, z: -s, y: height(trailX(s) + off, -s), vx: 0, vz: 0, vy: 0, yaw: 0, steer: 0, lean: 0, ground: true, air: 0, pitch: 0, speed: 0, squat: 0, squatV: 0, landed: 0 });
const grad = (x, z) => [(height(x + 0.6, z) - height(x - 0.6, z)) / 1.2, (height(x, z + 0.6) - height(x, z - 0.6)) / 1.2];
function ride(r, c, dt, push = 1) {
  r.steer += (c.steer - r.steer) * (1 - Math.exp(-7 * dt)); r.landed = 0;
  let fx = Math.sin(r.yaw), fz = -Math.cos(r.yaw), v = r.vx * fx + r.vz * fz, l = r.vx * -fz + r.vz * fx;
  const [gx, gz] = grad(r.x, r.z);
  if (r.ground) {
    r.yaw += r.steer * dt * 1.25 * Math.min(1, v / 4) / (1 + v / 26);
    const up = gx * fx + gz * fz, across = gx * -fz + gz * fx, d = Math.abs(r.x - trailX(-r.z)), n = 1 + up * up;
    v += (-G * up / n + c.pedal * push * 2.6 * clamp(1 - v / 17) - 0.0033 * v * v - 0.18 - 0.55 * smooth(0.5, 1.6, d) * Math.min(1, v / 5) - Math.abs(r.steer) * v * 0.022 - c.brake * 8.5 * Math.min(1, v)) * dt; v = Math.max(0, v);
    l += -G * across / (1 + across * across) * dt; l *= Math.exp(-(Math.abs(across) > 0.55 ? 2.6 : 6) * dt);
    if (c.hop) { r.vy += 3.9; r.ground = false; r.y += 0.06; r.squatV = -1.5; }
  } else r.yaw += r.steer * dt * 0.35;
  fx = Math.sin(r.yaw); fz = -Math.cos(r.yaw); r.vx = fx * v - fz * l; r.vz = fz * v + fx * l; r.speed = v;
  r.x += r.vx * dt; r.z += r.vz * dt; const [hx, hz] = grad(r.x, r.z), g = height(r.x, r.z), gv = hx * r.vx + hz * r.vz;
  r.vy -= G * dt; r.y += r.vy * dt;
  if (r.y > g && r.ground && r.y - g < 0.045) { /* tires still touching, but free to leave the lip */ } else if (r.y <= g) { if (!r.ground && r.air > 0.12) { r.landed = gv - r.vy; r.lastAir = r.air; r.squatV += clamp(r.landed * 0.32, 0, 2.6); } r.y = g; r.vy = gv; r.ground = true; r.air = 0; } else { r.ground = false; r.air += dt; }
  const want = r.ground ? Math.atan(hx * fx + hz * fz) : Math.atan2(r.vy, Math.max(4, v)) * 0.75; r.pitch += (want - r.pitch) * (1 - Math.exp(-(r.ground ? 13 : 3) * dt));
  r.lean += (r.steer * clamp(v / 14) * 0.5 - r.lean) * (1 - Math.exp(-6 * dt));
  r.squatV += (-r.squat * 130 - r.squatV * 13) * dt; r.squat = clamp(r.squat + r.squatV * dt, -0.12, 0.3);
}
function pilot(r, off) { const s = -r.z, look = 5 + r.speed * 0.75, tx = trailX(s + look) + off, want = Math.atan2(tx - r.x, look); return { steer: clamp((want - r.yaw) * 3.5, -1, 1), pedal: 1, brake: 0 }; }

// ---- game
let mode = 'title', prior, me, foe, clock = 0, count = 0, crash = 0, fade = 0, best = 0, foeTime = 0, foeOff = 0, shake = 0, toastT = 0;
const record = () => { try { return +localStorage.getItem('ridge-run-best') || 0; } catch { return 0; } };
const show = id => { for (const p of ['title', 'paused', 'done']) $(p).hidden = p !== id; $('hud').hidden = id === 'title' || id === 'done'; };
function place() { me = rider(0, 0); foe = rider(11, 0); clock = crash = fade = best = foeTime = 0; foeOff = 0; post.cut(); }
function begin() { place(); mode = 'count'; count = 3.2; show(null); document.activeElement?.blur(); $('big').textContent = ''; }
function pause(force) { if (mode === 'pause' && !force) { mode = prior; show(null); post.cut(); } else if (mode === 'ride' || mode === 'count') { prior = mode; mode = 'pause'; show('paused'); } }
function reset(why) { if (crash > 0) return; crash = 1.5; audio.crash(); toast(why || RT('Back to the trail','Patikaya dön')); }
function respawn() { const s = Math.min(LENGTH - 5, Math.max(0, -me.z)), keep = rider(s, 0); keep.yaw = Math.atan2(trailX(s + 4) - trailX(s), 4); keep.vx = Math.sin(keep.yaw) * 6; keep.vz = -Math.cos(keep.yaw) * 6; me = keep; post.cut(); }
const fmt = t => `${Math.floor(t / 60)}:${(t % 60).toFixed(2).padStart(5, '0')}`;
function toast(t) { $('toast').textContent = t; $('toast').className = 'on'; toastT = 1.5; }
function finish() {
  mode = 'done'; const gap = -me.z + foe.z, won = !foeTime, old = record(), isBest = !old || clock < old; if (isBest && !query.has('auto')) try { localStorage.setItem('ridge-run-best', clock); } catch {}
  $('verdict').textContent = won ? RT('You won','Kazandın') : RT('You finished second','İkinci oldun'); $('stats').innerHTML = [[RT('Time','Süre'), fmt(clock)], [RT('Best time','En iyi süre'), isBest ? RT('New best','Yeni rekor') : fmt(old)], [won ? RT('Lead','Fark') : RT('Behind','Geride'), won ? `${Math.max(0, gap).toFixed(0)} m` : `${(clock - foeTime).toFixed(2)} ${RT('s','sn')}`], [RT('Longest air','En uzun uçuş'), `${best.toFixed(2)} ${RT('s','sn')}`]].map(([a, b]) => `<dt>${a}</dt><dd>${b}</dd>`).join(''); show('done');
}
function step(dt) {
  const auto = mode === 'title' || mode === 'done' || query.has('auto'), c = auto ? pilot(me, 0) : input(); c.hop = !auto && hopQueued && me.ground && me.speed > 2; if (c.hop || me.air > 0.5) hopQueued = false;
  if (mode === 'done' || (mode === 'title' && -me.z > LENGTH)) { c.pedal = 0; c.brake = 0.5; }
  if (crash > 0) { const b = crash; crash -= dt; if (b > 0.75 && crash <= 0.75) respawn(); if (crash > 0.75) { me.speed *= 0.97; me.vx *= 0.97; me.vz *= 0.97; me.x += me.vx * dt; me.z += me.vz * dt; me.y = Math.max(me.y, height(me.x, me.z)); } }
  if (crash <= 0.75) {
    ride(me, c, dt); const s = -me.z, d = Math.abs(me.x - trailX(s));
    if (me.landed) { audio.land(me.landed); shake = Math.min(1, me.landed * 0.1); if (me.lastAir > best) best = me.lastAir; if (me.landed > 15) reset(RT('Landed too hard','Çok sert indin')); else if (me.lastAir > 0.75 && mode === 'ride') { toast(`${me.lastAir.toFixed(2)} ${RT('s air','sn havada')}`); if (me.landed < 8) { me.vx *= 1.05; me.vz *= 1.05; } } }
    if (mode === 'ride' && crash <= 0) { if (d > 47) reset(RT('Over the edge','Kenardan düştün')); else for (const r of world.rocks) if (Math.abs(r.z - me.z) < 2 && Math.hypot(r.x - me.x, r.z - me.z) < r.r + 0.22 && me.y - height(r.x, r.z) < r.r * 0.6) { if (me.speed > 5) reset(RT('Hit a rock','Kayaya çarptın')); else { me.vx *= -0.4; me.vz *= -0.4; } break; } }
  }
  // the rider in red eases off when far ahead and digs in when passed
  const lead = me.z - foe.z, fc = pilot(foe, foeOff); foeOff += ((Math.abs(lead) < 4 ? (foe.x > me.x ? 1.3 : -1.3) : 0) - foeOff) * dt * 2;
  const hold = 14 - 30 * smooth(0.35, 0.95, -me.z / LENGTH); // the lead they try to keep, fading so a clean run wins
  fc.pedal = clamp(0.95 - (lead - hold) * 0.04, 0.1, 1.05); if (lead > 32) fc.brake = clamp((lead - 32) * 0.012, 0, 0.3); if (-foe.z > LENGTH + 40) { fc.pedal = 0; fc.brake = 0.4; } foe.pedal = fc.pedal; ride(foe, fc, dt); if (foe.landed) foe.puff = foe.landed;
  if (Math.hypot(me.x - foe.x, me.z - foe.z) < 0.9) { const p = Math.sign(me.x - foe.x || 1) * dt * 3; me.x += p; foe.x -= p; }
  if (mode === 'ride') { clock += dt; if (!foeTime && -foe.z >= LENGTH) foeTime = clock; if (-me.z >= LENGTH) finish(); }
}

// ---- drawing
const eye = new THREE.Vector3(), q1 = new THREE.Quaternion(), e1 = new THREE.Euler(0, 0, 0, 'YXZ'), inv = new THREE.Quaternion(), focus = new THREE.Vector3(); let camPitch = 0, wob = 0, drop = 0, squeeze = 0, dust = 0;
function draw(dt) {
  time.value += dt; const v = me.speed, rough = me.ground ? clamp(v / 22) : 0; wob += dt * (6 + v * 1.7); shake *= Math.exp(-5 * dt);
  const down = crash > 0.75; drop += ((down ? 0.9 : 0) - drop) * (1 - Math.exp(-7 * dt)); if (crash <= 0.75 && crash > 0) drop = 0; fade += ((down && crash < 1.05 ? 1 : 0) - fade) * (1 - Math.exp(-12 * dt));
  const bx = (Math.sin(wob * 1.3) + Math.sin(wob * 2.9 + 1)) * 0.0022 * rough, by = (Math.sin(wob * 1.9 + 2) + Math.sin(wob * 3.7)) * 0.004 * rough + Math.sin(wob * 5) * shake * 0.02;
  camPitch += (me.pitch * 0.72 - camPitch) * (1 - Math.exp(-9 * dt));
  const fx = Math.sin(me.yaw), fz = -Math.cos(me.yaw); eye.set(me.x + fx * -0.12, me.y + 1.62 - me.squat * 0.9 - drop * 1.1 + by, me.z + fz * -0.12);
  e1.set(camPitch - 0.235 + by * 0.8 - me.squat * 0.12, -me.yaw - me.steer * 0.05, -me.lean * 0.5 + bx - drop * 0.9); camera.position.copy(eye); camera.quaternion.setFromEuler(e1); camera.fov += (72 + clamp(v / 26) * 15 - camera.fov) * (1 - Math.exp(-3 * dt)); camera.updateProjectionMatrix(); camera.updateMatrixWorld();
  if (window.game?.look) { const [a, b, c, f] = game.look; camera.position.set(foe.x + a, foe.y + b, foe.z + c); camera.fov = f; camera.lookAt(foe.x, foe.y + 0.95, foe.z); camera.updateProjectionMatrix(); camera.updateMatrixWorld(); } // close-ups for checking the model
  // bars hang below the eye, turn with the steering and follow the ground more closely than the head does
  bars.position.set(-me.lean * 0.05 + bx * 2, -0.29 + me.squat * 0.55 + by * 1.6 + (me.ground ? 0 : 0.02), -0.7); bars.rotation.set(0.24 + (me.pitch - camPitch) * 0.7, -me.steer * 0.17 / (1 + v / 30) + bx * 3, -me.lean * 0.42 + bx * 4, 'YXZ'); bars.userData.wheel.rotation.z += v * dt / 0.36;
  inv.copy(camera.quaternion).invert(); handSun.position.copy(SUN).applyQuaternion(inv).multiplyScalar(2).add(bars.position); handSun.target.position.copy(bars.position); handScene.environmentRotation.setFromQuaternion(inv);
  handSun.intensity = 4.4 * world.sunlight(eye.x, eye.y, eye.z);
  const br = input().brake * (mode === 'ride' ? 1 : 0); squeeze += (br - squeeze) * (1 - Math.exp(-16 * dt)); for (const [f, l] of bars.userData.levers) { f.rotation.x = -squeeze * 0.30; l.rotation.y = -squeeze * 0.34; }
  // rider in red, with dust off the back wheel
  const g = foe; red.userData.update(g, dt, time.value, (g.pedal || 0) > 0.35 && g.speed < 15.5 && mode !== 'done');
  if (g.ground && g.speed > 5 && dt) { dust += dt * g.speed * 1.5; const gx = Math.sin(g.yaw), gz = -Math.cos(g.yaw), dirt = Math.abs(g.x - trailX(-g.z)) < 0.45; const hit = g.puff ? 12 : 0; g.puff = 0; const n = Math.floor(dust) + hit; dust %= 1; if (n) world.kick(g.x - gx * 0.6, g.y, g.z - gz * 0.6, g.vx, g.vz, n, hit ? 1.5 : 0.8, dirt); }
  focus.set(me.x + fx * 38, height(me.x + fx * 38, me.z + fz * 38), me.z + fz * 38); world.update(eye, fx, fz, focus, dt);
  post.render(scene, camera, handScene, handCam, dt, fade, SUN);
  audio.frame(v, me.ground, input().pedal > 0, clamp(Math.abs(me.x - trailX(-me.z)) / 2), dt, mode === 'ride' && crash <= 0);
  $('speed').textContent = Math.round(v * 3.6); $('time').textContent = fmt(clock); const gap = me.z - foe.z; $('gap').textContent = foeTime ? RT('Rival finished','Rakip bitirdi') : `${RT('Rival','Rakip')} ${Math.abs(gap).toFixed(0)} m ${gap > 0 ? RT('ahead','önde') : RT('behind','geride')}`;
  $('me').style.left = clamp(-me.z / LENGTH) * 100 + '%'; $('foe').style.left = clamp(-foe.z / LENGTH) * 100 + '%'; if (toastT > 0 && (toastT -= dt) <= 0) $('toast').className = '';
}
let cap = ratio, settle = 0, last = performance.now(), acc = 0, slow = 0, frames = 0; const H = 1 / 120; place();
function tick(dt) {
  if (mode === 'count') { const a = Math.ceil(count); count -= dt; const b = Math.ceil(count); $('big').textContent = b > 0 ? Math.min(3, b) : ''; if (a !== b && b > 0) audio.beep(false); if (count <= 0) { mode = 'ride'; audio.beep(true); toast(RT('Go','Başla')); } }
  else if (mode !== 'pause') { acc += dt; while (acc >= H) { step(H); acc -= H; } if (mode === 'title' && -me.z > LENGTH + 60) place(); }
  draw(mode === 'pause' ? 0 : dt);
}
function loop(now) { requestAnimationFrame(loop); const raw = (now - last) / 1000; last = now; tick(Math.min(0.05, raw)); frames++;
  // resolution follows the frame rate: down when it falls under about 55 fps, back up when there is room
  if (frames > 150 && raw < 0.1) { slow = lerp(slow || raw, raw, 0.03); settle -= raw;
    if (slow > 0.0182 && ratio > 0.8 && settle < 0) { cap = ratio * 0.97; ratio = Math.max(0.8, ratio * 0.9); settle = 1.5; slow = 0.0155; resize(); }
    else if (slow < 0.0135 && ratio < cap * 0.98 && settle < -4) { ratio = Math.min(cap, ratio * 1.08); settle = 1.5; slow = 0.0155; resize(); } } }
$('go').disabled = false; $('go').textContent = RT('Start','Başla'); if (query.has('auto')) begin(); else show('title');
window.game = { get state() { return { mode, s: -me.z, speed: me.speed, off: me.x - trailX(-me.z), clock, foe: -foe.z, foeTime, best, crash, ratio, slow, calls: renderer.info.render }; }, tick, begin, jump(s) { me = rider(s, 0); me.yaw = Math.atan2(trailX(s + 4) - trailX(s), 4); me.vx = Math.sin(me.yaw) * 14; me.vz = -Math.cos(me.yaw) * 14; foe = rider(s + 12, 0); foe.yaw = me.yaw; foe.vx = me.vx; foe.vz = me.vz; post.cut(); }, step };
if (!query.has('manual')) requestAnimationFrame(loop);
