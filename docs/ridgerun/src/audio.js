// Wind, tires, freehub and landings, all made from filtered noise.
export function createAudio() {
  let c, out, wind, windF, tire, tireF, buf, muted = false, tick = 0;
  const loop = (type, f, q) => { const s = c.createBufferSource(), b = c.createBiquadFilter(), g = c.createGain(); s.buffer = buf; s.loop = true; b.type = type; b.frequency.value = f; b.Q.value = q; g.gain.value = 0; s.connect(b).connect(g).connect(out); s.start(0, Math.random() * 2); return [g, b]; };
  const hit = (f, len, vol, type = 'lowpass') => { if (!c) return; const s = c.createBufferSource(), b = c.createBiquadFilter(), g = c.createGain(), t = c.currentTime; s.buffer = buf; b.type = type; b.frequency.setValueAtTime(f, t); b.frequency.exponentialRampToValueAtTime(Math.max(40, f * 0.3), t + len); g.gain.setValueAtTime(vol, t); g.gain.exponentialRampToValueAtTime(0.001, t + len); s.connect(b).connect(g).connect(out); s.start(t, Math.random() * 2, len); };
  return {
    start() { if (c) { c.resume(); return; } c = new AudioContext(); out = c.createGain(); out.gain.value = muted ? 0 : 0.8; out.connect(c.destination); buf = c.createBuffer(1, c.sampleRate * 3, c.sampleRate); const d = buf.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
      [wind, windF] = loop('bandpass', 400, 0.6); [tire, tireF] = loop('lowpass', 260, 0.8); },
    toggle() { muted = !muted; if (out) out.gain.value = muted ? 0 : 0.8; return muted; },
    frame(speed, ground, pedaling, rough, dt, live) { if (!c) return; const t = c.currentTime, k = live ? Math.min(1, speed / 24) : 0; wind.gain.setTargetAtTime(k * k * (ground ? 0.4 : 0.55), t, 0.12); windF.frequency.setTargetAtTime(280 + 900 * k, t, 0.15); tire.gain.setTargetAtTime(ground ? k * (0.35 + rough * 0.4) : 0, t, 0.03); tireF.frequency.setTargetAtTime(160 + 420 * k, t, 0.1);
      if (live && !pedaling && speed > 2) { tick += speed * dt * 5; if (tick > 1) { tick %= 1; hit(5200, 0.012, 0.05, 'bandpass'); } } },
    land(p) { hit(240, 0.28, Math.min(1, 0.25 + p * 0.1)); }, crash() { hit(700, 0.7, 1); hit(150, 0.9, 1); }, beep(high) { if (!c) return; const o = c.createOscillator(), g = c.createGain(), t = c.currentTime; o.frequency.value = high ? 880 : 440; g.gain.setValueAtTime(0.18, t); g.gain.exponentialRampToValueAtTime(0.001, t + (high ? 0.5 : 0.18)); o.connect(g).connect(out); o.start(t); o.stop(t + 0.5); },
  };
}
